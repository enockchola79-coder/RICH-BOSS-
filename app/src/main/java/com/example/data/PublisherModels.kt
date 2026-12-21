package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties

object PublisherAccess {
    const val PUBLISHER_EMAIL = "enockchola79@gmail.com"
    const val MAX_SESSION_DELTA_SECONDS = 7200L

    fun isVerifiedPublisher(email: String?, isEmailVerified: Boolean): Boolean =
        isEmailVerified && email?.trim()?.equals(PUBLISHER_EMAIL, ignoreCase = true) == true
}

enum class SubscriptionTier(val key: String, val label: String) {
    FREE("free", "Free"),
    SUPPORTER("supporter", "Supporter"),
    PRO("pro", "Pro");

    companion object {
        fun fromKey(raw: String?): SubscriptionTier =
            entries.firstOrNull { it.key == raw?.lowercase() } ?: FREE
    }
}

@Keep
@IgnoreExtraProperties
data class PublisherMetric(
    @DocumentId val id: String = "",
    val userId: String = "",
    val installRecorded: Boolean = false,
    val appAccessed: Boolean = false,
    val sessionsCount: Long = 0L,
    val totalTimeSeconds: Long = 0L,
    val subscriptionTier: String = SubscriptionTier.FREE.key,
    val lastActiveAt: Timestamp? = null,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null,
) {
    val parsedTier: SubscriptionTier get() = SubscriptionTier.fromKey(subscriptionTier)
}

@Keep
@IgnoreExtraProperties
data class PublisherVaultConfig(
    @DocumentId val id: String = "config",
    val downloadRateCents: Long = 0L,
    val subscriptionMonthlyCents: Long = 0L,
    val hourlyEngagementRateCents: Long = 0L,
    val currency: String = "ZMW",
    val playBillingStatus: String = "Not connected (configure Google Play Console)",
    val adNetworkStatus: String = "Not connected (configure Google AdMob)",
    val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class PublisherPayoutAccount(
    @DocumentId val id: String = "",
    val rail: String = PaymentRail.MOBILE_MONEY.key,
    val provider: String = "",
    val accountHolder: String = "",
    val maskedRef: String = "",
    val notes: String = "",
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null,
) {
    val parsedRail: PaymentRail get() = PaymentRail.fromKey(rail)
}

data class PublisherSummary(
    val totalInstalls: Int = 0,
    val accessedMembers: Int = 0,
    val totalSessions: Long = 0L,
    val totalTimeSeconds: Long = 0L,
    val freeMembers: Int = 0,
    val paidSubscribers: Int = 0,
    val estimatedDownloadsCents: Long = 0L,
    val estimatedSubscriptionsCents: Long = 0L,
    val estimatedEngagementCents: Long = 0L,
) {
    val totalEstimatedCents: Long
        get() = estimatedDownloadsCents + estimatedSubscriptionsCents + estimatedEngagementCents

    val formattedDuration: String
        get() {
            val hours = totalTimeSeconds / 3600L
            val minutes = (totalTimeSeconds % 3600L) / 60L
            val seconds = totalTimeSeconds % 60L
            return when {
                hours > 0L -> "${hours}h ${minutes}m"
                minutes > 0L -> "${minutes}m ${seconds}s"
                else -> "${seconds}s"
            }
        }
}

data class PublisherPayoutInput(
    val rail: PaymentRail,
    val provider: String,
    val accountHolder: String,
    val rawRef: String,
    val notes: String,
)

fun computePublisherSummary(
    metrics: List<PublisherMetric>,
    config: PublisherVaultConfig,
): PublisherSummary {
    val installs = metrics.count { it.installRecorded }
    val accessed = metrics.count { it.appAccessed }
    val sessions = metrics.sumOf { it.sessionsCount }
    val totalSeconds = metrics.sumOf { it.totalTimeSeconds }
    val paid = metrics.count { it.parsedTier != SubscriptionTier.FREE }
    val free = metrics.size - paid

    val estDownloads = installs.toLong() * config.downloadRateCents
    val estSubs = paid.toLong() * config.subscriptionMonthlyCents
    val estEngagement = ((totalSeconds.toDouble() / 3600.0) * config.hourlyEngagementRateCents.toDouble()).toLong()

    return PublisherSummary(
        totalInstalls = installs,
        accessedMembers = accessed,
        totalSessions = sessions,
        totalTimeSeconds = totalSeconds,
        freeMembers = free,
        paidSubscribers = paid,
        estimatedDownloadsCents = estDownloads,
        estimatedSubscriptionsCents = estSubs,
        estimatedEngagementCents = estEngagement,
    )
}

fun formatMoneyMinor(cents: Long, currency: String): String {
    val symbol = when (currency.uppercase()) {
        "ZMW" -> "K"
        "USD" -> "$"
        "EUR" -> "€"
        "GBP" -> "£"
        "ZAR" -> "R"
        "KES" -> "KSh "
        "NGN" -> "₦"
        else -> "$currency "
    }
    return "$symbol${"%.2f".format(cents / 100.0)}"
}
