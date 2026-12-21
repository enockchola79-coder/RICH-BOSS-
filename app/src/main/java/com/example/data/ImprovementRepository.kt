package com.example.data

import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class ImprovementRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    private fun requireAuthorizedUserId(expectedUserId: String): String {
        val uid = auth.currentUser?.uid
            ?: throw IllegalStateException("Please sign in with Google to continue.")
        check(uid.isNotBlank() && uid == expectedUserId) {
            "Active session changed. Please reload."
        }
        return uid
    }

    private fun <T> Flow<T>.unwrapFirestoreError(
        operationType: OperationType,
        path: String,
        expectedUserId: String,
    ): Flow<T> = catch { error ->
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == expectedUserId) {
            handleFirestoreError(exceptionToLog, operationType, path)
        }
        throw error
    }

    // -------------------------------------------------------------------------
    // Member Improvement Comments (/improvementComments/{commentId})
    // -------------------------------------------------------------------------
    private fun commentsCollection() = db.collection("improvementComments")

    fun observeComments(userId: String): Flow<List<ImprovementComment>> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank." }
        emitAll(
            commentsCollection()
                .whereEqualTo("visibility", "public")
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        ImprovementComment::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                    ).sortedWith(
                        compareByDescending<ImprovementComment> { it.effectiveVotes }
                            .thenByDescending { it.createdAt ?: Timestamp(0, 0) }
                    )
                }
                .unwrapFirestoreError(OperationType.LIST, "improvementComments", userId)
        )
    }

    suspend fun createComment(userId: String, input: ImprovementCommentInput): Result<String> {
        var docPath = "improvementComments"
        return try {
            val uid = requireAuthorizedUserId(userId)
            val authorName = input.authorName.trim().ifEmpty { "Community Member" }.take(ImprovementBounds.AUTHOR_NAME_MAX)
            val title = input.title.trim()
            val body = input.body.trim()

            require(title.length in ImprovementBounds.TITLE_MIN..ImprovementBounds.TITLE_MAX) {
                "Title must be 3–120 characters."
            }
            require(body.length in ImprovementBounds.BODY_MIN..ImprovementBounds.BODY_MAX) {
                "Comment must be 5–1,000 characters."
            }

            val docRef = commentsCollection().document()
            docPath = docRef.path
            val payload = mapOf<String, Any>(
                "authorId" to uid,
                "authorName" to authorName,
                "title" to title,
                "body" to body,
                "area" to input.area.key,
                "modernTag" to input.modernTag.key,
                "status" to ImprovementStatus.OPEN.key,
                "visibility" to "public",
                "voterUids" to listOf(uid),
                "supportCount" to 1,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateCommentStatus(
        userId: String,
        commentId: String,
        status: ImprovementStatus,
        improvementNote: String = "",
    ): Result<Unit> {
        val docPath = "improvementComments/$commentId"
        return try {
            requireAuthorizedUserId(userId)
            val note = improvementNote.trim().take(ImprovementBounds.NOTE_MAX)
            val updates = mutableMapOf<String, Any>(
                "status" to status.key,
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            if (note.isNotEmpty()) updates["improvementNote"] = note
            commentsCollection().document(commentId).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun toggleCommentVote(userId: String, commentId: String): Result<Boolean> {
        val docPath = "improvementComments/$commentId"
        return try {
            val uid = requireAuthorizedUserId(userId)
            val docRef = commentsCollection().document(commentId)
            val added = db.runTransaction { tx ->
                val snap = tx.get(docRef)
                val existingVoters = (snap.get("voterUids") as? List<*>)
                    ?.filterIsInstance<String>()
                    ?.distinct()
                    .orEmpty()
                val nextVoters = existingVoters.toMutableList()
                val isAdding = uid !in nextVoters
                if (isAdding) {
                    if (nextVoters.size >= ImprovementBounds.MAX_VOTERS) {
                        throw IllegalStateException("This comment has reached the maximum support limit.")
                    }
                    nextVoters.add(uid)
                } else {
                    nextVoters.remove(uid)
                }
                tx.update(
                    docRef,
                    mapOf(
                        "voterUids" to nextVoters,
                        "supportCount" to nextVoters.size,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                )
                isAdding
            }.await()
            Result.success(added)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteComment(userId: String, commentId: String): Result<Unit> {
        val docPath = "improvementComments/$commentId"
        return try {
            requireAuthorizedUserId(userId)
            commentsCollection().document(commentId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    // -------------------------------------------------------------------------
    // Modernization Actions (/modernizationActions/{actionId})
    // -------------------------------------------------------------------------
    private fun actionsCollection() = db.collection("modernizationActions")

    fun observeActions(userId: String): Flow<List<ModernizationAction>> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank." }
        emitAll(
            actionsCollection()
                .whereEqualTo("visibility", "public")
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        ModernizationAction::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                    ).sortedWith(
                        compareByDescending<ModernizationAction> { it.effectiveVotes }
                            .thenByDescending { it.createdAt ?: Timestamp(0, 0) }
                    )
                }
                .unwrapFirestoreError(OperationType.LIST, "modernizationActions", userId)
        )
    }

    suspend fun createAction(userId: String, input: ModernizationActionInput): Result<String> {
        var docPath = "modernizationActions"
        return try {
            val uid = requireAuthorizedUserId(userId)
            val authorName = input.authorName.trim().ifEmpty { "Community Member" }.take(ImprovementBounds.AUTHOR_NAME_MAX)
            val title = input.title.trim().take(ImprovementBounds.TITLE_MAX)
            val summary = input.summary.trim().take(ImprovementBounds.SUMMARY_MAX)
            val steps = input.actionSteps.map { it.trim() }.filter { it.isNotEmpty() }.take(ImprovementBounds.MAX_STEPS)
            val sourceIds = input.sourceCommentIds.map { it.trim() }.filter { it.isNotEmpty() }.distinct().take(ImprovementBounds.MAX_SOURCE_IDS)

            require(title.length >= ImprovementBounds.TITLE_MIN) { "Plan title must be at least 3 characters." }
            require(summary.length >= ImprovementBounds.SUMMARY_MIN) { "Plan summary must be at least 5 characters." }
            require(steps.isNotEmpty()) { "Include at least one improvement step." }

            val docRef = actionsCollection().document()
            docPath = docRef.path
            val payload = mutableMapOf<String, Any>(
                "authorId" to uid,
                "authorName" to authorName,
                "title" to title,
                "summary" to summary,
                "area" to input.area.key,
                "modernTag" to input.modernTag.key,
                "actionSteps" to steps,
                "basedOnCommentCount" to input.basedOnCommentCount.coerceIn(0, 1000),
                "status" to ModernizationStatus.PROPOSED.key,
                "visibility" to "public",
                "voterUids" to listOf(uid),
                "supportCount" to 1,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            if (sourceIds.isNotEmpty()) payload["sourceCommentIds"] = sourceIds

            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun toggleActionVote(userId: String, actionId: String): Result<Boolean> {
        val docPath = "modernizationActions/$actionId"
        return try {
            val uid = requireAuthorizedUserId(userId)
            val docRef = actionsCollection().document(actionId)
            val added = db.runTransaction { tx ->
                val snap = tx.get(docRef)
                val existingVoters = (snap.get("voterUids") as? List<*>)
                    ?.filterIsInstance<String>()
                    ?.distinct()
                    .orEmpty()
                val nextVoters = existingVoters.toMutableList()
                val isAdding = uid !in nextVoters
                if (isAdding) {
                    if (nextVoters.size >= ImprovementBounds.MAX_VOTERS) {
                        throw IllegalStateException("This modernization action has reached the vote limit.")
                    }
                    nextVoters.add(uid)
                } else {
                    nextVoters.remove(uid)
                }
                tx.update(
                    docRef,
                    mapOf(
                        "voterUids" to nextVoters,
                        "supportCount" to nextVoters.size,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                )
                isAdding
            }.await()
            Result.success(added)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateActionStatus(
        userId: String,
        actionId: String,
        status: ModernizationStatus,
    ): Result<Unit> {
        val docPath = "modernizationActions/$actionId"
        return try {
            requireAuthorizedUserId(userId)
            actionsCollection().document(actionId)
                .update(mapOf("status" to status.key, "updatedAt" to FieldValue.serverTimestamp()))
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteAction(userId: String, actionId: String): Result<Unit> {
        val docPath = "modernizationActions/$actionId"
        return try {
            requireAuthorizedUserId(userId)
            actionsCollection().document(actionId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }
}
