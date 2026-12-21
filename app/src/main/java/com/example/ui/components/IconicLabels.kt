package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessibilityNew
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Article
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Balance
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.BusinessCenter
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Checkroom
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.Copyright
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.CurrencyExchange
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Diversity3
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Handshake
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Paid
import androidx.compose.material.icons.rounded.PauseCircle
import androidx.compose.material.icons.rounded.PieChart
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Podcasts
import androidx.compose.material.icons.rounded.PriorityHigh
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.ReportProblem
import androidx.compose.material.icons.rounded.Sell
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.SmartDisplay
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material.icons.rounded.Title
import androidx.compose.material.icons.rounded.Token
import androidx.compose.material.icons.rounded.TrackChanges
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.ViewCarousel
import androidx.compose.material.icons.rounded.ViewStream
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.PrecisionManufacturing
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AdPlacement
import com.example.data.AdStatus
import com.example.data.ImprovementArea
import com.example.data.ImprovementStatus
import com.example.data.ListingCategory
import com.example.data.ListingStatus
import com.example.data.ListingType
import com.example.data.ModernTag
import com.example.data.ModernizationStatus
import com.example.data.OrderStatus
import com.example.data.PaymentRail
import com.example.data.PlatformCategory
import com.example.data.RoyaltyStatus
import com.example.data.RoyaltyWorkType
import com.example.data.SecurityReportStatus
import com.example.data.SecurityReportType
import com.example.data.SecuritySeverity

@Composable
fun IconicSectionLabel(
    icon: ImageVector,
    text: String,
    color: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = color,
            modifier = Modifier.size(15.dp),
        )
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            color = color,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun IconicBadgePill(
    icon: ImageVector,
    text: String,
    containerColor: Color,
    contentColor: Color,
    borderColor: Color? = null,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = containerColor,
        border = if (borderColor != null) BorderStroke(1.dp, borderColor) else null,
        modifier = modifier,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(13.dp),
            )
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

fun RoyaltyWorkType.icon(): ImageVector = when (this) {
    RoyaltyWorkType.MUSIC -> Icons.Rounded.MusicNote
    RoyaltyWorkType.VIDEO -> Icons.Rounded.Videocam
    RoyaltyWorkType.VISUAL_ART -> Icons.Rounded.Brush
    RoyaltyWorkType.PODCAST -> Icons.Rounded.Podcasts
    RoyaltyWorkType.BEAT_SAMPLE -> Icons.Rounded.GraphicEq
    RoyaltyWorkType.WRITING -> Icons.Rounded.Article
}

fun RoyaltyWorkType.shortLabel(): String = when (this) {
    RoyaltyWorkType.MUSIC -> "Music"
    RoyaltyWorkType.VIDEO -> "Video"
    RoyaltyWorkType.VISUAL_ART -> "Art"
    RoyaltyWorkType.PODCAST -> "Podcast"
    RoyaltyWorkType.BEAT_SAMPLE -> "Beat"
    RoyaltyWorkType.WRITING -> "Writing"
}

fun PlatformCategory.icon(): ImageVector = when (this) {
    PlatformCategory.DISTRIBUTOR -> Icons.Rounded.Storefront
    PlatformCategory.STREAMING -> Icons.Rounded.Album
    PlatformCategory.SOCIAL_MEDIA -> Icons.Rounded.Share
    PlatformCategory.CUSTOM -> Icons.Rounded.Language
}

fun RoyaltyStatus.icon(): ImageVector = when (this) {
    RoyaltyStatus.TRACKING -> Icons.Rounded.TrackChanges
    RoyaltyStatus.CLAIM_SUBMITTED -> Icons.Rounded.ReceiptLong
    RoyaltyStatus.VERIFIED -> Icons.Rounded.Verified
    RoyaltyStatus.PAID -> Icons.Rounded.Paid
}

object RoyaltyFieldIcons {
    val Title: ImageVector = Icons.Rounded.Title
    val Artist: ImageVector = Icons.Rounded.RecordVoiceOver
    val Isrc: ImageVector = Icons.Rounded.QrCode2
    val Fingerprint: ImageVector = Icons.Rounded.Fingerprint
    val Split: ImageVector = Icons.Rounded.PieChart
    val Plays: ImageVector = Icons.Rounded.PlayArrow
    val Link: ImageVector = Icons.Rounded.Link
    val Notes: ImageVector = Icons.Rounded.Description
    val Earnings: ImageVector = Icons.Rounded.Paid
    val Payout: ImageVector = Icons.Rounded.AccountBalanceWallet
}

fun ListingType.icon(): ImageVector = when (this) {
    ListingType.SELL -> Icons.Rounded.Sell
    ListingType.BUY_REQUEST -> Icons.Rounded.ShoppingBag
}

fun ListingCategory.icon(): ImageVector = when (this) {
    ListingCategory.ART_LICENSE -> Icons.Rounded.Description
    ListingCategory.MUSIC_BEAT -> Icons.Rounded.QueueMusic
    ListingCategory.MERCH -> Icons.Rounded.Checkroom
    ListingCategory.BRAND_SLOT -> Icons.Rounded.BusinessCenter
    ListingCategory.DIGITAL_ASSET -> Icons.Rounded.Token
    ListingCategory.SERVICE -> Icons.Rounded.SupportAgent
}

fun ListingStatus.icon(): ImageVector = when (this) {
    ListingStatus.ACTIVE -> Icons.Rounded.CheckCircle
    ListingStatus.RESERVED -> Icons.Rounded.HourglassTop
    ListingStatus.SOLD -> Icons.Rounded.TaskAlt
    ListingStatus.PAUSED -> Icons.Rounded.PauseCircle
}

fun OrderStatus.icon(): ImageVector = when (this) {
    OrderStatus.REQUESTED -> Icons.Rounded.Handshake
    OrderStatus.ESCROW_HELD -> Icons.Rounded.Lock
    OrderStatus.DELIVERED -> Icons.Rounded.LocalShipping
    OrderStatus.COMPLETED -> Icons.Rounded.VerifiedUser
    OrderStatus.DISPUTED -> Icons.Rounded.ReportProblem
    OrderStatus.CANCELLED -> Icons.Rounded.Cancel
}

fun AdPlacement.icon(): ImageVector = when (this) {
    AdPlacement.MARKETPLACE_FEED -> Icons.Rounded.ViewStream
    AdPlacement.ARTIST_SPOTLIGHT -> Icons.Rounded.Star
    AdPlacement.BANNER -> Icons.Rounded.ViewCarousel
}

fun AdStatus.icon(): ImageVector = when (this) {
    AdStatus.DRAFT -> Icons.Rounded.EditNote
    AdStatus.ACTIVE -> Icons.Rounded.PlayCircle
    AdStatus.PAUSED -> Icons.Rounded.PauseCircle
    AdStatus.COMPLETED -> Icons.Rounded.TaskAlt
}

fun SecurityReportType.icon(): ImageVector = when (this) {
    SecurityReportType.ROYALTY_DISPUTE -> Icons.Rounded.AccountBalanceWallet
    SecurityReportType.COPYRIGHT_INFRINGEMENT -> Icons.Rounded.Copyright
    SecurityReportType.MARKETPLACE_FRAUD -> Icons.Rounded.Gavel
    SecurityReportType.SUSPICIOUS_AD -> Icons.Rounded.Campaign
    SecurityReportType.ACCOUNT_SECURITY -> Icons.Rounded.Lock
}

fun SecuritySeverity.icon(): ImageVector = when (this) {
    SecuritySeverity.LOW -> Icons.Rounded.Flag
    SecuritySeverity.MEDIUM -> Icons.Rounded.WarningAmber
    SecuritySeverity.HIGH -> Icons.Rounded.PriorityHigh
    SecuritySeverity.CRITICAL -> Icons.Rounded.ErrorOutline
}

fun SecurityReportStatus.icon(): ImageVector = when (this) {
    SecurityReportStatus.OPEN -> Icons.Rounded.Radar
    SecurityReportStatus.UNDER_REVIEW -> Icons.Rounded.HourglassTop
    SecurityReportStatus.RESOLVED -> Icons.Rounded.CheckCircle
}

fun platformIcon(platform: String): ImageVector {
    val p = platform.lowercase()
    return when {
        "youtube" in p -> Icons.Rounded.SmartDisplay
        "tiktok" in p || "reel" in p || "short" in p || "video" in p ||
            "vimeo" in p || "triller" in p || "likee" in p || "kwai" in p || "twitch" in p -> Icons.Rounded.Videocam
        "spotify" in p || "apple" in p || "audiomack" in p || "boomplay" in p ||
            "soundcloud" in p || "amazon" in p || "tidal" in p || "deezer" in p ||
            "bandcamp" in p || "beatport" in p || "pandora" in p || "shazam" in p ||
            "qobuz" in p || "anghami" in p || "jiosaavn" in p || "wynk" in p ||
            "tencent" in p || "netease" in p || "napster" in p || "audius" in p ||
            "mixcloud" in p || "iheart" in p -> Icons.Rounded.Album
        "distro" in p || "tunecore" in p || "cd baby" in p || "ditto" in p ||
            "unitedmasters" in p || "amuse" in p || "onerpm" in p || "routenote" in p ||
            "believe" in p || "symphonic" in p || "awal" in p || "orchard" in p ||
            "empire" in p || "africori" in p || "mdundo" in p || "ziiki" in p ||
            "freshtunes" in p || "landr" in p || "soundrop" in p || "songtrust" in p ||
            "indiefy" in p || "vydia" in p || "panel" in p -> Icons.Rounded.Storefront
        "instagram" in p || "facebook" in p || "twitter" in p || p == "x" ||
            "snapchat" in p || "threads" in p || "whatsapp" in p || "telegram" in p ||
            "pinterest" in p || "linkedin" in p || "reddit" in p -> Icons.Rounded.Public
        else -> Icons.Rounded.Language
    }
}

fun currencyIcon(): ImageVector = Icons.Rounded.CurrencyExchange

fun ImprovementArea.icon(): ImageVector = when (this) {
    ImprovementArea.TASKS -> Icons.Rounded.Checklist
    ImprovementArea.ROYALTIES -> Icons.Rounded.Paid
    ImprovementArea.MARKETPLACE -> Icons.Rounded.Storefront
    ImprovementArea.ADS -> Icons.Rounded.Campaign
    ImprovementArea.SECURITY -> Icons.Rounded.Shield
    ImprovementArea.ACCESSIBILITY -> Icons.Rounded.AccessibilityNew
    ImprovementArea.PAYMENTS -> Icons.Rounded.Payments
    ImprovementArea.AI_COPILOT -> Icons.Rounded.AutoAwesome
    ImprovementArea.DESIGN -> Icons.Rounded.Palette
    ImprovementArea.COMMUNITY -> Icons.Rounded.Forum
}

fun ModernTag.icon(): ImageVector = when (this) {
    ModernTag.ACCESSIBILITY -> Icons.Rounded.AccessibilityNew
    ModernTag.MOBILE_FIRST -> Icons.Rounded.PhoneAndroid
    ModernTag.PRIVACY -> Icons.Rounded.PrivacyTip
    ModernTag.AUTOMATION -> Icons.Rounded.PrecisionManufacturing
    ModernTag.FAIR_PAY -> Icons.Rounded.Balance
    ModernTag.TRANSPARENCY -> Icons.Rounded.Visibility
    ModernTag.INCLUSIVITY -> Icons.Rounded.Diversity3
    ModernTag.SPEED -> Icons.Rounded.Bolt
}

fun ImprovementStatus.icon(): ImageVector = when (this) {
    ImprovementStatus.OPEN -> Icons.Rounded.Forum
    ImprovementStatus.PRIORITIZED -> Icons.Rounded.PriorityHigh
    ImprovementStatus.IN_PROGRESS -> Icons.Rounded.HourglassTop
    ImprovementStatus.IMPLEMENTED -> Icons.Rounded.CheckCircle
}

fun ModernizationStatus.icon(): ImageVector = when (this) {
    ModernizationStatus.PROPOSED -> Icons.Rounded.Lightbulb
    ModernizationStatus.ADOPTED -> Icons.Rounded.RocketLaunch
    ModernizationStatus.IMPLEMENTED -> Icons.Rounded.CheckCircle
}

fun PaymentRail.icon(): ImageVector = when (this) {
    PaymentRail.MOBILE_MONEY -> Icons.Rounded.PhoneAndroid
    PaymentRail.BANK_TRANSFER -> Icons.Rounded.AccountBalance
    PaymentRail.CARD -> Icons.Rounded.CreditCard
}
