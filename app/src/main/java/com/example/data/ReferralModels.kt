package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import java.security.MessageDigest

object ReferralRules {
    const val REQUIRED_INVITES = 5
    const val REWARD_CENTS_ZMW = 1000L // K10.00 (1000 ngwee)
    const val REWARD_CURRENCY = "ZMW"
    const val REWARD_DISPLAY = "K10.00"
}

/**
 * Generates a deterministic uppercase share code (`GL-XXXXXX`) from the member's UID
 * so the same member always keeps one stable, collision-resistant referral code.
 */
fun generateReferralCodeForUid(uid: String): String {
    val alphabet = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789" // avoids confusing O/0/I/1
    val digest = MessageDigest.getInstance("SHA-256").digest("ghostline:$uid".toByteArray(Charsets.UTF_8))
    val sb = StringBuilder("GL-")
    for (i in 0 until 6) {
        val index = (digest[i].toInt() and 0xFF) % alphabet.length
        sb.append(alphabet[index])
    }
    return sb.toString()
}

enum class ReferralPayoutStatus(val key: String, val label: String) {
    PENDING_REVIEW("pending_review", "Pending Disbursement"),
    APPROVED("approved", "Approved"),
    PAID("paid", "Deposited"),
    REJECTED("rejected", "Needs Review");

    companion object {
        fun fromKey(raw: String?): ReferralPayoutStatus =
            entries.firstOrNull { it.key == raw?.lowercase() } ?: PENDING_REVIEW
    }
}

@Keep
@IgnoreExtraProperties
data class ReferralCode(
    @DocumentId val id: String = "",
    val code: String = "",
    val userId: String = "",
    val displayName: String = "",
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class ReferralRedemption(
    @DocumentId val id: String = "",
    val inviteeUid: String = "",
    val inviteeName: String = "",
    val referrerId: String = "",
    val code: String = "",
    val appAccessed: Boolean = false,
    val appAccessedAt: Timestamp? = null,
    val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class ReferralPayoutClaim(
    @DocumentId val id: String = "",
    val userId: String = "",
    val code: String = "",
    val inviteeUids: List<String> = emptyList(),
    val rewardCents: Long = ReferralRules.REWARD_CENTS_ZMW,
    val currency: String = ReferralRules.REWARD_CURRENCY,
    val payoutRail: String = PaymentRail.MOBILE_MONEY.key,
    val payoutProvider: String = "",
    val accountHolder: String = "",
    val maskedRef: String = "",
    val status: String = ReferralPayoutStatus.PENDING_REVIEW.key,
    val claimRef: String = "",
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null,
) {
    val parsedRail: PaymentRail get() = PaymentRail.fromKey(payoutRail)
    val parsedStatus: ReferralPayoutStatus get() = ReferralPayoutStatus.fromKey(status)
    val formattedReward: String get() = "K${"%.2f".format(rewardCents / 100.0)}"
}

data class ReferralPayoutInput(
    val payoutRail: PaymentRail, // Only MOBILE_MONEY or BANK_TRANSFER
    val payoutProvider: String,
    val accountHolder: String,
    val rawRef: String,
)
