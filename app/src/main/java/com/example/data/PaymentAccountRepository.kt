package com.example.data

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

class PaymentAccountRepository(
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

    private fun accountsCollection(userId: String) =
        db.collection("users").document(userId).collection("paymentAccounts")

    fun observePaymentAccounts(userId: String): Flow<List<PaymentAccount>> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank." }
        emitAll(
            accountsCollection(userId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        PaymentAccount::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                    ).sortedWith(
                        compareByDescending<PaymentAccount> { it.preferredAccount }
                            .thenBy { it.provider }
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, "users/$userId/paymentAccounts")
                    }
                    throw error
                }
        )
    }

    suspend fun savePaymentAccount(userId: String, input: PaymentAccountInput): Result<String> {
        var docPath = "users/$userId/paymentAccounts"
        return try {
            val uid = requireAuthorizedUserId(userId)
            val provider = input.provider.trim()
            val holder = input.accountHolder.trim()
            val masked = sanitizeMaskedPaymentRef(input.rail, input.rawRef)
            val country = input.countryLabel.trim().take(PaymentBounds.COUNTRY_MAX)

            require(provider.length in PaymentBounds.PROVIDER_MIN..PaymentBounds.PROVIDER_MAX) {
                "Provider or bank name must be 2–60 characters."
            }
            require(holder.length in PaymentBounds.HOLDER_MIN..PaymentBounds.HOLDER_MAX) {
                "Account holder name must be 2–80 characters."
            }
            require(masked.length in PaymentBounds.REF_MIN..PaymentBounds.REF_MAX) {
                "Enter a valid mobile number or last 4 digits."
            }
            require(!Regex("[0-9]{13,}").containsMatchIn(masked)) {
                "For your security, only masked last-4 references are stored."
            }

            val docRef = accountsCollection(uid).document()
            docPath = docRef.path
            val payload = mutableMapOf<String, Any>(
                "userId" to uid,
                "rail" to input.rail.key,
                "provider" to provider,
                "accountHolder" to holder,
                "maskedRef" to masked,
                "currency" to input.currency.code,
                "preferredAccount" to input.preferredAccount,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            if (country.isNotEmpty()) payload["countryLabel"] = country

            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun setPreferred(userId: String, accountId: String, preferred: Boolean): Result<Unit> {
        val docPath = "users/$userId/paymentAccounts/$accountId"
        return try {
            val uid = requireAuthorizedUserId(userId)
            accountsCollection(uid).document(accountId)
                .update(mapOf("preferredAccount" to preferred, "updatedAt" to FieldValue.serverTimestamp()))
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteAccount(userId: String, accountId: String): Result<Unit> {
        val docPath = "users/$userId/paymentAccounts/$accountId"
        return try {
            val uid = requireAuthorizedUserId(userId)
            accountsCollection(uid).document(accountId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }
}
