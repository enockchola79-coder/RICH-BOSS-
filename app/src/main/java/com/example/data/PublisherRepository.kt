package com.example.data

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Source
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID

class PublisherRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    private fun requirePublisherUser() {
        val user = auth.currentUser
            ?: throw IllegalStateException("Please sign in to access publisher controls.")
        check(PublisherAccess.isVerifiedPublisher(user.email, user.isEmailVerified)) {
            "Access restricted to the verified Ghost Line publisher account."
        }
    }

    private fun <T> Flow<T>.unwrapError(op: OperationType, path: String): Flow<T> =
        catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val root = firestoreError ?: (error as? Exception)
            if (root != null) {
                handleFirestoreError(root, op, path)
            }
            throw error
        }

    /**
     * Records the signed-in member's own unique install/open and session start silently.
     * Never throws when offline so the app stays active without interruption.
     */
    suspend fun recordSessionOpen(userId: String) {
        val uid = auth.currentUser?.uid ?: return
        if (uid.isBlank() || uid != userId) return

        try {
            val docRef = db.collection("publisherMetrics").document(uid)
            val snap = try {
                docRef.get(Source.DEFAULT).await()
            } catch (_: Exception) {
                try {
                    docRef.get(Source.CACHE).await()
                } catch (_: Exception) {
                    null
                }
            }

            if (snap != null && snap.exists()) {
                val sessions = (snap.getLong("sessionsCount") ?: 0L) + 1L
                val totalSec = (snap.getLong("totalTimeSeconds") ?: 0L).coerceAtLeast(0L)
                docRef.update(
                    mapOf(
                        "appAccessed" to true,
                        "sessionsCount" to sessions,
                        "totalTimeSeconds" to totalSec,
                        "lastActiveAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "installRecorded" to true,
                        "appAccessed" to true,
                        "sessionsCount" to 1L,
                        "totalTimeSeconds" to 0L,
                        "subscriptionTier" to SubscriptionTier.FREE.key,
                        "lastActiveAt" to FieldValue.serverTimestamp(),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.d(TAG, "Metric session open skipped/queued: ${e.message}")
        }
    }

    /**
     * Flushes foreground active duration (clamped strictly to 1..7200s) for the current member.
     */
    suspend fun recordForegroundDuration(userId: String, deltaSeconds: Long) {
        val uid = auth.currentUser?.uid ?: return
        if (uid.isBlank() || uid != userId) return
        val safeDelta = deltaSeconds.coerceIn(1L, PublisherAccess.MAX_SESSION_DELTA_SECONDS)

        try {
            val docRef = db.collection("publisherMetrics").document(uid)
            val snap = try {
                docRef.get(Source.DEFAULT).await()
            } catch (_: Exception) {
                try {
                    docRef.get(Source.CACHE).await()
                } catch (_: Exception) {
                    null
                }
            }

            if (snap != null && snap.exists()) {
                val existingTotal = (snap.getLong("totalTimeSeconds") ?: 0L).coerceAtLeast(0L)
                val existingSessions = (snap.getLong("sessionsCount") ?: 1L).coerceAtLeast(1L)
                docRef.update(
                    mapOf(
                        "appAccessed" to true,
                        "sessionsCount" to existingSessions,
                        "totalTimeSeconds" to existingTotal + safeDelta,
                        "lastActiveAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "installRecorded" to true,
                        "appAccessed" to true,
                        "sessionsCount" to 1L,
                        "totalTimeSeconds" to safeDelta,
                        "subscriptionTier" to SubscriptionTier.FREE.key,
                        "lastActiveAt" to FieldValue.serverTimestamp(),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.d(TAG, "Metric duration flush skipped/queued: ${e.message}")
        }
    }

    fun observeAllMetrics(): Flow<List<PublisherMetric>> = flow {
        requirePublisherUser()
        emitAll(
            db.collection("publisherMetrics")
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        PublisherMetric::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                    ).sortedByDescending { it.lastActiveAt?.seconds ?: 0L }
                }
                .unwrapError(OperationType.LIST, "publisherMetrics")
        )
    }

    fun observeVaultConfig(): Flow<PublisherVaultConfig> = flow {
        requirePublisherUser()
        emitAll(
            db.collection("publisherVault").document("config")
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(
                            PublisherVaultConfig::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                        ) ?: PublisherVaultConfig()
                    } else {
                        PublisherVaultConfig()
                    }
                }
                .unwrapError(OperationType.GET, "publisherVault/config")
        )
    }

    fun observePayoutAccounts(): Flow<List<PublisherPayoutAccount>> = flow {
        requirePublisherUser()
        emitAll(
            db.collection("publisherPayoutAccounts")
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        PublisherPayoutAccount::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                    ).sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .unwrapError(OperationType.LIST, "publisherPayoutAccounts")
        )
    }

    suspend fun saveVaultConfig(config: PublisherVaultConfig): Result<Unit> = try {
        requirePublisherUser()
        db.collection("publisherVault").document("config").set(
            mapOf(
                "downloadRateCents" to config.downloadRateCents.coerceIn(0L, 1_000_000L),
                "subscriptionMonthlyCents" to config.subscriptionMonthlyCents.coerceIn(0L, 10_000_000L),
                "hourlyEngagementRateCents" to config.hourlyEngagementRateCents.coerceIn(0L, 1_000_000L),
                "currency" to config.currency.uppercase().take(3),
                "playBillingStatus" to config.playBillingStatus.trim().take(80),
                "adNetworkStatus" to config.adNetworkStatus.trim().take(80),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, "publisherVault/config")
        Result.failure(e)
    }

    suspend fun addPayoutAccount(input: PublisherPayoutInput): Result<String> {
        val accountId = "pub_${UUID.randomUUID().toString().replace("-", "").take(12)}"
        val path = "publisherPayoutAccounts/$accountId"
        return try {
            requirePublisherUser()
            val provider = input.provider.trim().take(PaymentBounds.PROVIDER_MAX)
            val holder = input.accountHolder.trim().take(PaymentBounds.HOLDER_MAX)
            val masked = sanitizeMaskedPaymentRef(input.rail, input.rawRef)
            val notes = input.notes.trim().take(160)

            require(provider.length >= PaymentBounds.PROVIDER_MIN) { "Enter a mobile network, bank, or card label." }
            require(holder.length >= PaymentBounds.HOLDER_MIN) { "Enter the account holder label." }
            require(masked.length in PaymentBounds.REF_MIN..PaymentBounds.REF_MAX) {
                "Enter a valid mobile suffix, bank suffix, or card last 4 digits."
            }
            require(!Regex("[0-9]{13,}").containsMatchIn(masked)) {
                "Only safe masked references are stored — never full card numbers."
            }

            db.collection("publisherPayoutAccounts").document(accountId).set(
                mapOf(
                    "rail" to input.rail.key,
                    "provider" to provider,
                    "accountHolder" to holder,
                    "maskedRef" to masked,
                    "notes" to notes,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(accountId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deletePayoutAccount(accountId: String): Result<Unit> = try {
        requirePublisherUser()
        require(accountId.isNotBlank())
        db.collection("publisherPayoutAccounts").document(accountId).delete().await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.DELETE, "publisherPayoutAccounts/$accountId")
        Result.failure(e)
    }

    private companion object {
        const val TAG = "PublisherRepo"
    }
}
