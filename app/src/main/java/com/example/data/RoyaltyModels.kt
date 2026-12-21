package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import java.text.NumberFormat
import java.util.Currency
import java.util.Locale

enum class RoyaltyWorkType(val key: String, val label: String) {
    MUSIC("music", "Music"),
    VIDEO("video", "Video"),
    VISUAL_ART("visual_art", "Visual Art"),
    PODCAST("podcast", "Podcast"),
    BEAT_SAMPLE("beat_sample", "Beat / Sample"),
    WRITING("writing", "Writing");

    companion object {
        fun fromKey(raw: String?): RoyaltyWorkType =
            entries.firstOrNull { it.key == raw?.lowercase() } ?: MUSIC
    }
}

enum class RoyaltyStatus(val key: String, val label: String, val shortLabel: String) {
    TRACKING("tracking", "Tracking", "Track"),
    CLAIM_SUBMITTED("claim_submitted", "Claim Submitted", "Claimed"),
    VERIFIED("verified", "Verified", "Verified"),
    PAID("paid", "Paid Out", "Paid");

    fun next(): RoyaltyStatus = when (this) {
        TRACKING -> CLAIM_SUBMITTED
        CLAIM_SUBMITTED -> VERIFIED
        VERIFIED -> PAID
        PAID -> TRACKING
    }

    companion object {
        fun fromKey(raw: String?): RoyaltyStatus =
            entries.firstOrNull { it.key == raw?.lowercase() } ?: TRACKING
    }
}

enum class SupportedCurrency(val code: String, val symbol: String) {
    USD("USD", "$"),
    EUR("EUR", "€"),
    GBP("GBP", "£"),
    ZMW("ZMW", "ZK"),
    KES("KES", "KSh"),
    NGN("NGN", "₦"),
    ZAR("ZAR", "R");

    companion object {
        fun fromCode(raw: String?): SupportedCurrency =
            entries.firstOrNull { it.code == raw?.uppercase() } ?: USD
    }
}

fun formatMoneyCents(cents: Long, currencyCode: String): String {
    val major = cents / 100.0
    return try {
        val nf = NumberFormat.getCurrencyInstance(Locale.US)
        nf.currency = Currency.getInstance(SupportedCurrency.fromCode(currencyCode).code)
        nf.format(major)
    } catch (_: Exception) {
        val cur = SupportedCurrency.fromCode(currencyCode)
        "${cur.symbol}${"%.2f".format(Locale.US, major)}"
    }
}

fun parseAmountToCents(raw: String): Long? {
    val cleaned = raw.trim().replace(",", "").replace("$", "").replace(" ", "")
    if (cleaned.isEmpty()) return 0L
    val parsed = cleaned.toDoubleOrNull() ?: return null
    if (parsed < 0.0 || parsed > 10_000_000.0) return null
    return kotlin.math.round(parsed * 100.0).toLong()
}

enum class PlatformCategory(val key: String, val label: String, val badge: String) {
    DISTRIBUTOR("distributor", "Distributors", "DISTRIBUTOR"),
    STREAMING("streaming", "Distribution Platforms", "PLATFORM"),
    SOCIAL_MEDIA("social_media", "Social Media", "SOCIAL"),
    CUSTOM("custom", "Custom", "OTHER");
}

object DistributionPlatforms {
    val DISTRIBUTORS = listOf(
        "DistroKid",
        "TuneCore",
        "CD Baby",
        "Ditto Music",
        "UnitedMasters",
        "Amuse",
        "OneRPM",
        "RouteNote",
        "Believe",
        "Symphonic",
        "AWAL",
        "The Orchard",
        "EMPIRE",
        "Africori",
        "Mdundo",
        "Ziiki Media",
        "FreshTunes",
        "Landr",
        "Soundrop",
        "Songtrust",
        "Indiefy",
        "Vydia",
    )

    val DISTRIBUTION_PLATFORMS = listOf(
        "Spotify",
        "Apple Music",
        "YouTube Music",
        "YouTube Content ID",
        "Boomplay",
        "Audiomack",
        "Amazon Music",
        "Tidal",
        "Deezer",
        "SoundCloud",
        "Bandcamp",
        "Beatport",
        "Pandora",
        "Shazam",
        "iHeartRadio",
        "Qobuz",
        "Anghami",
        "JioSaavn",
        "Wynk Music",
        "Tencent / QQ Music",
        "NetEase Cloud",
        "Napster",
        "Audius",
        "Mixcloud",
    )

    val SOCIAL_MEDIA_PLATFORMS = listOf(
        "TikTok",
        "Instagram Reels",
        "Facebook Rights",
        "YouTube Shorts",
        "YouTube Video",
        "X / Twitter",
        "Snapchat",
        "Threads",
        "Twitch",
        "WhatsApp Channels",
        "Telegram",
        "Pinterest",
        "LinkedIn",
        "Vimeo",
        "Triller",
        "Likee",
        "Kwai",
        "Reddit",
    )

    val ALL: List<String> = (DISTRIBUTORS + DISTRIBUTION_PLATFORMS + SOCIAL_MEDIA_PLATFORMS).distinct()

    val PRESET_TOP_DISTRIBUTORS = listOf("DistroKid", "TuneCore", "CD Baby", "Africori")
    val PRESET_AFRICA_STREAMING = listOf("Boomplay", "Audiomack", "Spotify", "Apple Music", "YouTube Music")
    val PRESET_MAJOR_SOCIALS = listOf("TikTok", "Instagram Reels", "Facebook Rights", "YouTube Shorts", "YouTube Content ID")

    fun categoryOf(platform: String): PlatformCategory {
        val clean = platform.trim().lowercase()
        if (clean.isEmpty()) return PlatformCategory.CUSTOM
        return when {
            DISTRIBUTORS.any { it.equals(clean, ignoreCase = true) } ||
                listOf("distro", "tunecore", "cd baby", "ditto", "unitedmasters", "amuse", "onerpm",
                    "routenote", "believe", "symphonic", "awal", "orchard", "empire", "africori",
                    "mdundo", "ziiki", "freshtunes", "landr", "soundrop", "songtrust", "indiefy",
                    "vydia", "panel", "publisher", "pro ", "ascap", "bmi", "prs", "samro")
                    .any { it in clean } -> PlatformCategory.DISTRIBUTOR

            SOCIAL_MEDIA_PLATFORMS.any { it.equals(clean, ignoreCase = true) } ||
                listOf("tiktok", "instagram", "reel", "facebook", "shorts", "snapchat", "twitter",
                    "threads", "twitch", "whatsapp", "telegram", "pinterest", "linkedin", "vimeo",
                    "triller", "likee", "kwai", "reddit", "youtube video")
                    .any { it in clean } || clean == "x" -> PlatformCategory.SOCIAL_MEDIA

            DISTRIBUTION_PLATFORMS.any { it.equals(clean, ignoreCase = true) } ||
                listOf("spotify", "apple", "youtube music", "content id", "boomplay", "audiomack",
                    "amazon", "tidal", "deezer", "soundcloud", "bandcamp", "beatport", "pandora",
                    "shazam", "iheart", "qobuz", "anghami", "jiosaavn", "wynk", "tencent", "qq music",
                    "netease", "napster", "audius", "mixcloud", "streaming")
                    .any { it in clean } -> PlatformCategory.STREAMING

            else -> PlatformCategory.CUSTOM
        }
    }
}

object RoyaltyBounds {
    const val WORK_TITLE_MIN = 2
    const val WORK_TITLE_MAX = 120
    const val ARTIST_NAME_MAX = 80
    const val PLATFORM_MIN = 2
    const val PLATFORM_MAX = 50
    const val ISRC_MAX = 40
    const val URL_MAX = 500
    const val CLAIM_NOTES_MAX = 800
    const val CLAIM_DRAFT_MAX = 2000
    const val MIN_SPLIT = 1
    const val MAX_SPLIT = 100
    const val MAX_STREAMS = 2_000_000_000L
    const val MAX_ACCRUED_CENTS = 1_000_000_000L
}

@Keep
@IgnoreExtraProperties
data class RoyaltyEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val workTitle: String = "",
    val artistName: String = "",
    val workType: String = RoyaltyWorkType.MUSIC.key,
    val platform: String = "",
    val isrcCode: String = "",
    val distributionUrl: String = "",
    val royaltySplitPct: Int = 100,
    val streamsCount: Long = 0L,
    val accruedCents: Long = 0L,
    val currency: String = SupportedCurrency.USD.code,
    val status: String = RoyaltyStatus.TRACKING.key,
    val claimNotes: String = "",
    val lastClaimDraft: String = "",
    val payoutRail: String = "",
    val payoutProvider: String = "",
    val mediaAttachments: List<MediaAttachment> = emptyList(),
    val coverThumbBase64: String = "",
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null,
) {
    val parsedWorkType: RoyaltyWorkType
        get() = RoyaltyWorkType.fromKey(workType)

    val parsedStatus: RoyaltyStatus
        get() = RoyaltyStatus.fromKey(status)

    val formattedAccrued: String
        get() = formatMoneyCents(accruedCents, currency)

    val artistShareCents: Long
        get() = (accruedCents * royaltySplitPct.coerceIn(1, 100)) / 100L
}

data class RoyaltyInput(
    val workTitle: String,
    val artistName: String = "",
    val workType: RoyaltyWorkType = RoyaltyWorkType.MUSIC,
    val platform: String,
    val isrcCode: String = "",
    val distributionUrl: String = "",
    val royaltySplitPct: Int = 100,
    val streamsCount: Long = 0L,
    val accruedCents: Long = 0L,
    val currency: SupportedCurrency = SupportedCurrency.USD,
    val status: RoyaltyStatus = RoyaltyStatus.TRACKING,
    val claimNotes: String = "",
    val payoutRail: PaymentRail = PaymentRail.MOBILE_MONEY,
    val payoutProvider: String = "",
    val mediaAttachments: List<MediaAttachment> = emptyList(),
    val coverThumbBase64: String = "",
)
