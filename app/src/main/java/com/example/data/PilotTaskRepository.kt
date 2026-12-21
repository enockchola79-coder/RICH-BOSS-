package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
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

class PilotTaskRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireAuthorizedUserId(expectedUserId: String): String {
        val uid = auth.currentUser?.uid
            ?: throw IllegalStateException("Please sign in with Google to access pilot tasks.")
        check(uid.isNotBlank() && uid == expectedUserId) {
            "Active pilot session changed. Please reload."
        }
        return uid
    }

    private fun tasksCollection(userId: String) =
        db.collection("users").document(userId).collection("tasks")

    fun observeTasks(userId: String): Flow<List<PilotTask>> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank." }
        val path = "users/$userId/tasks"
        emitAll(
            tasksCollection(userId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        PilotTask::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun createTask(userId: String, input: PilotTaskInput): Result<String> {
        var docPath = "users/$userId/tasks"
        return try {
            val uid = requireAuthorizedUserId(userId)
            val validated = validateInput(input)
            val docRef = tasksCollection(uid).document()
            docPath = docRef.path

            val payload = mutableMapOf<String, Any>(
                "userId" to uid,
                "callsign" to validated.callsign,
                "title" to validated.title,
                "status" to validated.status.key,
                "priority" to validated.priority.key,
                "category" to validated.category.key,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            if (validated.description.isNotEmpty()) payload["description"] = validated.description
            if (validated.aircraft.isNotEmpty()) payload["aircraft"] = validated.aircraft
            if (validated.dueLabel.isNotEmpty()) payload["dueLabel"] = validated.dueLabel
            if (validated.platform.isNotEmpty()) payload["platform"] = validated.platform
            if (validated.platformUrl.isNotEmpty()) payload["platformUrl"] = validated.platformUrl
            if (validated.contactHandle.isNotEmpty()) payload["contactHandle"] = validated.contactHandle
            if (validated.lastMessage.isNotEmpty()) payload["lastMessage"] = validated.lastMessage

            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateTaskStatus(
        userId: String,
        taskId: String,
        newStatus: TaskStatus,
    ): Result<Unit> {
        val docPath = "users/$userId/tasks/$taskId"
        return try {
            val uid = requireAuthorizedUserId(userId)
            require(taskId.isNotBlank()) { "Task ID must not be blank." }
            tasksCollection(uid).document(taskId)
                .update(
                    mapOf(
                        "status" to newStatus.key,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun saveAiDraft(
        userId: String,
        taskId: String,
        draft: String,
    ): Result<Unit> {
        val docPath = "users/$userId/tasks/$taskId"
        return try {
            val uid = requireAuthorizedUserId(userId)
            require(taskId.isNotBlank()) { "Task ID must not be blank." }
            val trimmed = draft.trim().take(PilotTaskBounds.LAST_AI_DRAFT_MAX)
            tasksCollection(uid).document(taskId)
                .update(
                    mapOf(
                        "lastAiDraft" to trimmed,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateTask(
        userId: String,
        taskId: String,
        input: PilotTaskInput,
    ): Result<Unit> {
        val docPath = "users/$userId/tasks/$taskId"
        return try {
            val uid = requireAuthorizedUserId(userId)
            require(taskId.isNotBlank()) { "Task ID must not be blank." }
            val validated = validateInput(input)

            val payload = mapOf<String, Any>(
                "callsign" to validated.callsign,
                "title" to validated.title,
                "description" to validated.description,
                "status" to validated.status.key,
                "priority" to validated.priority.key,
                "category" to validated.category.key,
                "aircraft" to validated.aircraft,
                "dueLabel" to validated.dueLabel,
                "platform" to validated.platform,
                "platformUrl" to validated.platformUrl,
                "contactHandle" to validated.contactHandle,
                "lastMessage" to validated.lastMessage,
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            tasksCollection(uid).document(taskId).update(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteTask(userId: String, taskId: String): Result<Unit> {
        val docPath = "users/$userId/tasks/$taskId"
        return try {
            val uid = requireAuthorizedUserId(userId)
            require(taskId.isNotBlank()) { "Task ID must not be blank." }
            tasksCollection(uid).document(taskId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    private fun validateInput(raw: PilotTaskInput): PilotTaskInput {
        val callsign = raw.callsign.trim().uppercase()
        val title = raw.title.trim()
        val description = raw.description.trim()
        val aircraft = raw.aircraft.trim().uppercase()
        val dueLabel = raw.dueLabel.trim()
        val platform = raw.platform.trim()
        val platformUrl = raw.platformUrl.trim()
        val contactHandle = raw.contactHandle.trim()
        val lastMessage = raw.lastMessage.trim()

        require(callsign.length in PilotTaskBounds.CALLSIGN_MIN..PilotTaskBounds.CALLSIGN_MAX) {
            "Callsign must be 1–${PilotTaskBounds.CALLSIGN_MAX} characters."
        }
        require(title.length in PilotTaskBounds.TITLE_MIN..PilotTaskBounds.TITLE_MAX) {
            "Task title must be ${PilotTaskBounds.TITLE_MIN}–${PilotTaskBounds.TITLE_MAX} characters."
        }
        require(description.length <= PilotTaskBounds.DESCRIPTION_MAX) {
            "Notes must be ${PilotTaskBounds.DESCRIPTION_MAX} characters or fewer."
        }
        require(aircraft.length <= PilotTaskBounds.AIRCRAFT_MAX) {
            "Aircraft must be ${PilotTaskBounds.AIRCRAFT_MAX} characters or fewer."
        }
        require(dueLabel.length <= PilotTaskBounds.DUE_LABEL_MAX) {
            "Due window must be ${PilotTaskBounds.DUE_LABEL_MAX} characters or fewer."
        }
        require(platform.length <= PilotTaskBounds.PLATFORM_MAX) {
            "Platform must be ${PilotTaskBounds.PLATFORM_MAX} characters or fewer."
        }
        require(platformUrl.length <= PilotTaskBounds.PLATFORM_URL_MAX) {
            "Platform link must be ${PilotTaskBounds.PLATFORM_URL_MAX} characters or fewer."
        }
        require(platformUrl.isEmpty() || platformUrl.startsWith("https://", true) || platformUrl.startsWith("http://", true)) {
            "Platform link must start with https:// or http://."
        }
        require(contactHandle.length <= PilotTaskBounds.CONTACT_HANDLE_MAX) {
            "Contact handle must be ${PilotTaskBounds.CONTACT_HANDLE_MAX} characters or fewer."
        }
        require(lastMessage.length <= PilotTaskBounds.LAST_MESSAGE_MAX) {
            "Last message must be ${PilotTaskBounds.LAST_MESSAGE_MAX} characters or fewer."
        }

        return raw.copy(
            callsign = callsign,
            title = title,
            description = description,
            aircraft = aircraft,
            dueLabel = dueLabel,
            platform = platform,
            platformUrl = platformUrl,
            contactHandle = contactHandle,
            lastMessage = lastMessage,
        )
    }
}
