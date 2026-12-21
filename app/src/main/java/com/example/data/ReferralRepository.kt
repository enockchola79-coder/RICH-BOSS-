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
import java.util.UUID

class ReferralRepository(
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

    private fun <T> Flow<T>.unwrapError(op: OperationType, path: String, expectedUserId: String): Flow<T> =
        catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val root = firestoreError ?: (error as? Exception)
            if (root != null && auth.currentUser?.uid == expectedUserId) {
                handleFirestoreError(root, op, path)
            }
            throw error
        }

    suspend fun ensureMyReferralCode(userId: String, displayName: String): Result<String> {
        val code = generateReferralCodeForUid(userId)
        val docPath = "referralCodes/$code"
        return try {
            val uid = requireAuthorizedUserId(userId)
            val cleanName = displayName.trim().ifEmpty { "Ghost Line Member" }.take(80)
            val ref = db.collection("referralCodes").document(code)
            val existing = try { ref.get().await() } catch (_: Exception) { null }
            if (existing == null || !existing.exists()) {
                ref.set(
                    mapOf(
                        "code" to code,
                        "userId" to uid,
                        "displayName" to cleanName,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
            Result.success(code)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    fun observeIncomingRedemptions(userId: String): Flow<List<ReferralRedemption>> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank." }
        emitAll(
            db.collection("referralRedemptions")
                .whereEqualTo("referrerId", userId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        ReferralRedemption::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                    ).sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .unwrapError(OperationType.LIST, "referralRedemptions", userId)
        )
    }

    fun observeMyRedemptionStatus(userId: String): Flow<ReferralRedemption?> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank." }
        emitAll(
            db.collection("referralRedemptions")
                .whereEqualTo("inviteeUid", userId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        ReferralRedemption::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                    ).firstOrNull()
                }
                .unwrapError(OperationType.LIST, "referralRedemptions", userId)
        )
    }

    fun observeMyPayoutClaims(userId: String): Flow<List<ReferralPayoutClaim>> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank." }
        val path = "users/$userId/referralPayouts"
        emitAll(
            db.collection("users").document(userId).collection("referralPayouts")
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        ReferralPayoutClaim::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                    ).sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .unwrapError(OperationType.LIST, path, userId)
        )
    }

    private suspend fun ensureMemberProfileExists(uid: String, displayName: String) {
        val cleanName = displayName.trim().ifEmpty { "Ghost Line Member" }.take(80)
        val profileRef = db.collection("users").document(uid)
        val existingProfile = try {
            profileRef.get().await()
        } catch (_: Exception) {
            null
        }
        if (existingProfile == null || !existingProfile.exists()) {
            profileRef.set(
                mapOf(
                    "userId" to uid,
                    "displayName" to cleanName,
                    "loginCount" to 1L,
                    "firstLoginAt" to FieldValue.serverTimestamp(),
                    "lastLoginAt" to FieldValue.serverTimestamp(),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
        }
    }

    /**
     * Automatically confirms that a member who received a referral code has actually accessed
     * the Ghost Line app. Flips appAccessed from false/missing -> true once their MemberProfile exists.
     */
    suspend fun confirmMyReferralAppAccess(userId: String, displayName: String): Result<Boolean> {
        val docPath = "referralRedemptions/$userId"
        return try {
            val uid = requireAuthorizedUserId(userId)
            val redemptionRef = db.collection("referralRedemptions").document(uid)
            val snap = try {
                redemptionRef.get().await()
            } catch (_: Exception) {
                return Result.success(false)
            }
            if (!snap.exists()) return Result.success(false)
            val alreadyAccessed = snap.getBoolean("appAccessed") == true
            if (alreadyAccessed) return Result.success(false)

            ensureMemberProfileExists(uid, displayName)
            redemptionRef.update(
                mapOf(
                    "appAccessed" to true,
                    "appAccessedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(true)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun redeemReferralCode(
        userId: String,
        displayName: String,
        rawCode: String,
    ): Result<String> {
        val code = rawCode.trim().uppercase()
        val docPath = "referralRedemptions/$userId"
        return try {
            val uid = requireAuthorizedUserId(userId)
            require(code.matches(Regex("^GL-[A-Z0-9]{6}$"))) {
                "Enter a valid Ghost Line referral code (format: GL-XXXXXX)."
            }
            val codeSnap = db.collection("referralCodes").document(code).get().await()
            require(codeSnap.exists()) {
                "Referral code $code was not found. Double-check and try again."
            }
            val referrerId = codeSnap.getString("userId").orEmpty()
            require(referrerId.isNotBlank() && referrerId != uid) {
                "You cannot redeem your own referral code."
            }

            ensureMemberProfileExists(uid, displayName)

            val redemptionRef = db.collection("referralRedemptions").document(uid)
            val existing = try {
                redemptionRef.get().await()
            } catch (_: Exception) {
                null
            }
            if (existing != null && existing.exists()) {
                val alreadyAccessed = existing.getBoolean("appAccessed") == true
                if (!alreadyAccessed && existing.getString("code") == code) {
                    redemptionRef.update(
                        mapOf(
                            "appAccessed" to true,
                            "appAccessedAt" to FieldValue.serverTimestamp(),
                        )
                    ).await()
                    val referrerName = codeSnap.getString("displayName").orEmpty().ifBlank { "your friend" }
                    return Result.success("App access confirmed for code $code! Credited to $referrerName.")
                }
                throw IllegalArgumentException("You have already redeemed a referral code on this account.")
            }

            val cleanName = displayName.trim().ifEmpty { "Ghost Line Member" }.take(80)
            redemptionRef.set(
                mapOf(
                    "inviteeUid" to uid,
                    "inviteeName" to cleanName,
                    "referrerId" to referrerId,
                    "code" to code,
                    "appAccessed" to true,
                    "appAccessedAt" to FieldValue.serverTimestamp(),
                    "createdAt" to FieldValue.serverTimestamp(),
                )
            ).await()

            val referrerName = codeSnap.getString("displayName").orEmpty().ifBlank { "your friend" }
            Result.success("App access verified with $code! Credited to $referrerName.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun submitK10PayoutClaim(
        userId: String,
        code: String,
        unclaimedInviteeUids: List<String>,
        input: ReferralPayoutInput,
    ): Result<String> {
        val claimId = "k10_${UUID.randomUUID().toString().replace("-", "").take(12)}"
        val docPath = "users/$userId/referralPayouts/$claimId"
        return try {
            val uid = requireAuthorizedUserId(userId)
            val distinctBatch = unclaimedInviteeUids.filter { it != uid }.distinct().take(ReferralRules.REQUIRED_INVITES)
            require(distinctBatch.size == ReferralRules.REQUIRED_INVITES) {
                "You need 5 unique invited members who have accessed the app before claiming K10.00."
            }
            require(input.payoutRail == PaymentRail.MOBILE_MONEY || input.payoutRail == PaymentRail.BANK_TRANSFER) {
                "Choose a Mobile Money account or Bank Account for K10.00 payout."
            }
            val provider = input.payoutProvider.trim().take(PaymentBounds.PROVIDER_MAX)
            val holder = input.accountHolder.trim().take(PaymentBounds.HOLDER_MAX)
            val masked = sanitizeMaskedPaymentRef(input.payoutRail, input.rawRef)

            require(provider.length >= PaymentBounds.PROVIDER_MIN) { "Select or enter your mobile network or bank." }
            require(holder.length >= PaymentBounds.HOLDER_MIN) { "Enter the account holder name." }
            require(masked.length in PaymentBounds.REF_MIN..PaymentBounds.REF_MAX) {
                "Enter a valid mobile money number or bank account suffix."
            }
            require(!Regex("[0-9]{13,}").containsMatchIn(masked)) {
                "Only safe masked references are stored—never full card numbers."
            }

            val claimRef = "GLK10-${UUID.randomUUID().toString().take(6).uppercase()}"
            db.collection("users").document(uid).collection("referralPayouts").document(claimId).set(
                mapOf(
                    "userId" to uid,
                    "code" to code,
                    "inviteeUids" to distinctBatch,
                    "rewardCents" to ReferralRules.REWARD_CENTS_ZMW,
                    "currency" to ReferralRules.REWARD_CURRENCY,
                    "payoutRail" to input.payoutRail.key,
                    "payoutProvider" to provider,
                    "accountHolder" to holder,
                    "maskedRef" to masked,
                    "status" to ReferralPayoutStatus.PENDING_REVIEW.key,
                    "claimRef" to claimRef,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()

            Result.success(claimRef)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }
}
