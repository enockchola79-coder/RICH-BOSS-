package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties

enum class AdPlacement(val key: String, val label: String) {
    MARKETPLACE_FEED("marketplace_feed", "Marketplace Feed"),
    ARTIST_SPOTLIGHT("artist_spotlight", "Artist Spotlight"),
    BANNER("banner", "Top Banner");

    companion object {
        fun fromKey(raw: String?): AdPlacement =
            entries.firstOrNull { it.key == raw?.lowercase() } ?: MARKETPLACE_FEED
    }
}

enum class AdStatus(val key: String, val label: String) {
    DRAFT("draft", "Draft"),
    ACTIVE("active", "Active"),
    PAUSED("paused", "Paused"),
    COMPLETED("completed", "Completed");

    companion object {
        fun fromKey(raw: String?): AdStatus =
            entries.firstOrNull { it.key == raw?.lowercase() } ?: DRAFT
    }
}

object AdBounds {
    const val ADVERTISER_NAME_MAX = 80
    const val HEADLINE_MIN = 3
    const val HEADLINE_MAX = 90
    const val BODY_MIN = 5
    const val BODY_MAX = 400
    const val AUDIENCE_MIN = 2
    const val AUDIENCE_MAX = 100
    const val CTA_MIN = 2
    const val CTA_MAX = 30
    const val URL_MAX = 500
    const val MAX_BUDGET_CENTS = 1_000_000_000L
}

@Keep
@IgnoreExtraProperties
data class AdCampaign(
    @DocumentId val id: String = "",
    val advertiserId: String = "",
    val advertiserName: String = "",
    val headline: String = "",
    val bodyCopy: String = "",
    val targetAudience: String = "",
    val placement: String = AdPlacement.MARKETPLACE_FEED.key,
    val budgetCents: Long = 0L,
    val currency: String = SupportedCurrency.USD.code,
    val ctaLabel: String = "Learn More",
    val ctaUrl: String = "",
    val status: String = AdStatus.DRAFT.key,
    val visibility: String = "private",
    val impressionsCount: Long = 0L,
    val clicksCount: Long = 0L,
    val fundingRail: String = "",
    val fundingProvider: String = "",
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null,
) {
    val parsedPlacement: AdPlacement get() = AdPlacement.fromKey(placement)
    val parsedStatus: AdStatus get() = AdStatus.fromKey(status)
    val formattedBudget: String get() = formatMoneyCents(budgetCents, currency)
}

data class AdCampaignInput(
    val advertiserName: String,
    val headline: String,
    val bodyCopy: String,
    val targetAudience: String,
    val placement: AdPlacement = AdPlacement.MARKETPLACE_FEED,
    val budgetCents: Long = 0L,
    val currency: SupportedCurrency = SupportedCurrency.USD,
    val ctaLabel: String = "Learn More",
    val ctaUrl: String = "",
    val status: AdStatus = AdStatus.ACTIVE,
    val fundingRail: PaymentRail = PaymentRail.MOBILE_MONEY,
    val fundingProvider: String = "",
)

enum class SecurityReportType(val key: String, val label: String) {
    ROYALTY_DISPUTE("royalty_dispute", "Royalty Dispute"),
    COPYRIGHT_INFRINGEMENT("copyright_infringement", "Copyright Claim"),
    MARKETPLACE_FRAUD("marketplace_fraud", "Trade Fraud"),
    SUSPICIOUS_AD("suspicious_ad", "Suspicious Ad"),
    ACCOUNT_SECURITY("account_security", "Account Security");

    companion object {
        fun fromKey(raw: String?): SecurityReportType =
            entries.firstOrNull { it.key == raw?.lowercase() } ?: ROYALTY_DISPUTE
    }
}

enum class SecuritySeverity(val key: String, val label: String) {
    LOW("low", "Low"),
    MEDIUM("medium", "Medium"),
    HIGH("high", "High"),
    CRITICAL("critical", "Critical");

    companion object {
        fun fromKey(raw: String?): SecuritySeverity =
            entries.firstOrNull { it.key == raw?.lowercase() } ?: MEDIUM
    }
}

enum class SecurityReportStatus(val key: String, val label: String) {
    OPEN("open", "Open"),
    UNDER_REVIEW("under_review", "Under Review"),
    RESOLVED("resolved", "Resolved");

    companion object {
        fun fromKey(raw: String?): SecurityReportStatus =
            entries.firstOrNull { it.key == raw?.lowercase() } ?: OPEN
    }
}

object ReportBounds {
    const val SUBJECT_MIN = 3
    const val SUBJECT_MAX = 120
    const val DETAILS_MIN = 10
    const val DETAILS_MAX = 1500
    const val REF_MAX = 120
    const val URL_MAX = 500
}

@Keep
@IgnoreExtraProperties
data class SecurityReport(
    @DocumentId val id: String = "",
    val userId: String = "",
    val subject: String = "",
    val reportType: String = SecurityReportType.ROYALTY_DISPUTE.key,
    val severity: String = SecuritySeverity.MEDIUM.key,
    val details: String = "",
    val referenceId: String = "",
    val evidenceUrl: String = "",
    val status: String = SecurityReportStatus.OPEN.key,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null,
) {
    val parsedType: SecurityReportType get() = SecurityReportType.fromKey(reportType)
    val parsedSeverity: SecuritySeverity get() = SecuritySeverity.fromKey(severity)
    val parsedStatus: SecurityReportStatus get() = SecurityReportStatus.fromKey(status)
}

data class SecurityReportInput(
    val subject: String,
    val reportType: SecurityReportType = SecurityReportType.ROYALTY_DISPUTE,
    val severity: SecuritySeverity = SecuritySeverity.MEDIUM,
    val details: String,
    val referenceId: String = "",
    val evidenceUrl: String = "",
)
