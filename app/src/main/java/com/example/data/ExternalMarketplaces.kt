package com.example.data

import android.net.Uri
import java.util.Locale

enum class MarketplaceRegion(val key: String, val label: String) {
    SOCIAL_LOCAL("social_local", "Social & Local"),
    AFRICA("africa", "Africa"),
    GLOBAL("global", "Global"),
    CREATIVE_DIGITAL("creative", "Digital & Creative"),
}

data class ExternalMarketplace(
    val id: String,
    val name: String,
    val shortName: String,
    val region: MarketplaceRegion,
    val baseUrl: String,
    val searchUrlTemplate: String,
    val sellUrl: String,
    val verifiedDomains: List<String>,
    val safetyNote: String,
    val supportsBuyerProtection: Boolean,
) {
    fun buildSearchUrl(query: String): String {
        val clean = query.trim()
        if (clean.isEmpty() || !searchUrlTemplate.contains("{query}")) return baseUrl
        return searchUrlTemplate.replace("{query}", Uri.encode(clean))
    }

    fun matchesHost(host: String): Boolean {
        val normalized = host.lowercase(Locale.ROOT).removePrefix("www.").removePrefix("m.")
        return verifiedDomains.any { domain ->
            val d = domain.lowercase(Locale.ROOT)
            normalized == d || normalized.endsWith(".$d")
        }
    }
}

object ExternalMarketplaces {
    val ALL: List<ExternalMarketplace> = listOf(
        ExternalMarketplace(
            id = "facebook_marketplace",
            name = "Facebook Marketplace",
            shortName = "Facebook",
            region = MarketplaceRegion.SOCIAL_LOCAL,
            baseUrl = "https://www.facebook.com/marketplace",
            searchUrlTemplate = "https://www.facebook.com/marketplace/search/?query={query}",
            sellUrl = "https://www.facebook.com/marketplace",
            verifiedDomains = listOf("facebook.com", "fb.com"),
            safetyNote = "Meet in public, check seller profile history, and verify items before paying.",
            supportsBuyerProtection = true,
        ),
        ExternalMarketplace(
            id = "whatsapp_business",
            name = "WhatsApp Business",
            shortName = "WhatsApp",
            region = MarketplaceRegion.SOCIAL_LOCAL,
            baseUrl = "https://www.whatsapp.com/business",
            searchUrlTemplate = "https://www.whatsapp.com/business",
            sellUrl = "https://www.whatsapp.com/business",
            verifiedDomains = listOf("whatsapp.com", "wa.me"),
            safetyNote = "Verify official business badges and avoid paying unknown numbers without escrow.",
            supportsBuyerProtection = false,
        ),
        ExternalMarketplace(
            id = "instagram_shopping",
            name = "Instagram Shopping",
            shortName = "Instagram",
            region = MarketplaceRegion.SOCIAL_LOCAL,
            baseUrl = "https://www.instagram.com/",
            searchUrlTemplate = "https://www.instagram.com/explore/tags/{query}/",
            sellUrl = "https://business.instagram.com/shopping",
            verifiedDomains = listOf("instagram.com"),
            safetyNote = "Confirm verified shop links and always request tracked checkout receipts.",
            supportsBuyerProtection = true,
        ),
        ExternalMarketplace(
            id = "tiktok_shop",
            name = "TikTok Shop",
            shortName = "TikTok Shop",
            region = MarketplaceRegion.SOCIAL_LOCAL,
            baseUrl = "https://www.tiktok.com/",
            searchUrlTemplate = "https://www.tiktok.com/search?q={query}",
            sellUrl = "https://seller.tiktok.com/",
            verifiedDomains = listOf("tiktok.com"),
            safetyNote = "Complete purchases inside official TikTok checkout to keep order protection.",
            supportsBuyerProtection = true,
        ),
        ExternalMarketplace(
            id = "jiji_africa",
            name = "Jiji Africa",
            shortName = "Jiji",
            region = MarketplaceRegion.AFRICA,
            baseUrl = "https://jiji.africa",
            searchUrlTemplate = "https://jiji.africa",
            sellUrl = "https://jiji.africa",
            verifiedDomains = listOf("jiji.africa", "jiji.ng", "jiji.co.ke", "jiji.com.gh", "jiji.ug", "jiji.co.tz"),
            safetyNote = "Inspect products in person and never send prepayment before confirming delivery.",
            supportsBuyerProtection = false,
        ),
        ExternalMarketplace(
            id = "jumia",
            name = "Jumia",
            shortName = "Jumia",
            region = MarketplaceRegion.AFRICA,
            baseUrl = "https://group.jumia.com/",
            searchUrlTemplate = "https://www.jumia.co.ke/catalog/?q={query}",
            sellUrl = "https://vendorcenter.jumia.com/",
            verifiedDomains = listOf("jumia.com", "jumia.co.ke", "jumia.com.ng", "jumia.com.gh", "jumia.ug", "jumia.com.eg"),
            safetyNote = "Use official Jumia checkout and review store ratings before ordering.",
            supportsBuyerProtection = true,
        ),
        ExternalMarketplace(
            id = "takealot",
            name = "Takealot",
            shortName = "Takealot",
            region = MarketplaceRegion.AFRICA,
            baseUrl = "https://www.takealot.com/",
            searchUrlTemplate = "https://www.takealot.com/all?qsearch={query}",
            sellUrl = "https://www.takealot.com/sell",
            verifiedDomains = listOf("takealot.com"),
            safetyNote = "Order only through verified Takealot listings with return coverage.",
            supportsBuyerProtection = true,
        ),
        ExternalMarketplace(
            id = "kilimall",
            name = "Kilimall",
            shortName = "Kilimall",
            region = MarketplaceRegion.AFRICA,
            baseUrl = "https://www.kilimall.co.ke/",
            searchUrlTemplate = "https://www.kilimall.co.ke/new/commoditysearch?q={query}",
            sellUrl = "https://seller.kilimall.co.ke/",
            verifiedDomains = listOf("kilimall.co.ke", "kilimall.co.ug", "kilimall.com"),
            safetyNote = "Pay inside the official platform so buyer dispute refunds apply.",
            supportsBuyerProtection = true,
        ),
        ExternalMarketplace(
            id = "ebay",
            name = "eBay",
            shortName = "eBay",
            region = MarketplaceRegion.GLOBAL,
            baseUrl = "https://www.ebay.com/",
            searchUrlTemplate = "https://www.ebay.com/sch/i.html?_nkw={query}",
            sellUrl = "https://www.ebay.com/sl/sell",
            verifiedDomains = listOf("ebay.com", "ebay.co.uk", "ebay.de"),
            safetyNote = "Protected by eBay Money Back Guarantee when paid on-platform.",
            supportsBuyerProtection = true,
        ),
        ExternalMarketplace(
            id = "amazon",
            name = "Amazon",
            shortName = "Amazon",
            region = MarketplaceRegion.GLOBAL,
            baseUrl = "https://www.amazon.com/",
            searchUrlTemplate = "https://www.amazon.com/s?k={query}",
            sellUrl = "https://sell.amazon.com/",
            verifiedDomains = listOf("amazon.com", "amazon.co.uk", "amazon.co.za", "amzn.to"),
            safetyNote = "Covered by A-to-z Guarantee; always check seller ratings and return terms.",
            supportsBuyerProtection = true,
        ),
        ExternalMarketplace(
            id = "etsy",
            name = "Etsy",
            shortName = "Etsy",
            region = MarketplaceRegion.GLOBAL,
            baseUrl = "https://www.etsy.com/",
            searchUrlTemplate = "https://www.etsy.com/search?q={query}",
            sellUrl = "https://www.etsy.com/sell",
            verifiedDomains = listOf("etsy.com"),
            safetyNote = "Purchase Protection covers eligible handmade, vintage, and digital items.",
            supportsBuyerProtection = true,
        ),
        ExternalMarketplace(
            id = "shopify",
            name = "Shopify Stores",
            shortName = "Shopify",
            region = MarketplaceRegion.GLOBAL,
            baseUrl = "https://www.shopify.com/",
            searchUrlTemplate = "https://shop.app/search?q={query}",
            sellUrl = "https://www.shopify.com/start",
            verifiedDomains = listOf("shopify.com", "myshopify.com", "shop.app"),
            safetyNote = "Verify store contact details, refund policy, and HTTPS checkout before paying.",
            supportsBuyerProtection = true,
        ),
        ExternalMarketplace(
            id = "aliexpress",
            name = "AliExpress",
            shortName = "AliExpress",
            region = MarketplaceRegion.GLOBAL,
            baseUrl = "https://www.aliexpress.com/",
            searchUrlTemplate = "https://www.aliexpress.com/wholesale?SearchText={query}",
            sellUrl = "https://sell.aliexpress.com/",
            verifiedDomains = listOf("aliexpress.com"),
            safetyNote = "Always confirm seller score and keep payments inside Buyer Protection.",
            supportsBuyerProtection = true,
        ),
        ExternalMarketplace(
            id = "gumroad",
            name = "Gumroad",
            shortName = "Gumroad",
            region = MarketplaceRegion.CREATIVE_DIGITAL,
            baseUrl = "https://gumroad.com/",
            searchUrlTemplate = "https://gumroad.com/discover?query={query}",
            sellUrl = "https://gumroad.com/",
            verifiedDomains = listOf("gumroad.com"),
            safetyNote = "Great for digital packs, templates, art, and licenses with instant receipts.",
            supportsBuyerProtection = true,
        ),
        ExternalMarketplace(
            id = "fiverr",
            name = "Fiverr",
            shortName = "Fiverr",
            region = MarketplaceRegion.CREATIVE_DIGITAL,
            baseUrl = "https://www.fiverr.com/",
            searchUrlTemplate = "https://www.fiverr.com/search/gigs?query={query}",
            sellUrl = "https://www.fiverr.com/start_selling",
            verifiedDomains = listOf("fiverr.com"),
            safetyNote = "Keep all messages and payments inside Fiverr escrow until delivery is approved.",
            supportsBuyerProtection = true,
        ),
        ExternalMarketplace(
            id = "beatstars",
            name = "BeatStars",
            shortName = "BeatStars",
            region = MarketplaceRegion.CREATIVE_DIGITAL,
            baseUrl = "https://www.beatstars.com/",
            searchUrlTemplate = "https://www.beatstars.com/search?q={query}",
            sellUrl = "https://www.beatstars.com/",
            verifiedDomains = listOf("beatstars.com"),
            safetyNote = "Check license tier terms and stem ownership rights before completing purchase.",
            supportsBuyerProtection = true,
        ),
    )

    val QUICK_CHIPS: List<ExternalMarketplace> = listOf(
        ALL[0], // Facebook Marketplace
        ALL[1], // WhatsApp Business
        ALL[5], // Jumia
        ALL[4], // Jiji Africa
        ALL[8], // eBay
        ALL[9], // Amazon
        ALL[10], // Etsy
        ALL[13], // Gumroad
    )

    fun byId(id: String): ExternalMarketplace? = ALL.firstOrNull { it.id == id }

    fun matchByUrl(rawUrl: String): ExternalMarketplace? {
        val host = extractHost(rawUrl) ?: return null
        return ALL.firstOrNull { it.matchesHost(host) }
    }

    fun matchByTag(tag: String): ExternalMarketplace? {
        val clean = tag.trim().lowercase(Locale.ROOT)
        if (clean.isEmpty()) return null
        return ALL.firstOrNull {
            clean.contains(it.shortName.lowercase(Locale.ROOT)) ||
                clean.contains(it.name.lowercase(Locale.ROOT))
        }
    }

    fun extractHost(rawUrl: String): String? {
        val trimmed = rawUrl.trim()
        if (trimmed.isEmpty()) return null
        return try {
            Uri.parse(trimmed).host?.lowercase(Locale.ROOT)?.takeIf { it.isNotBlank() }
        } catch (_: Exception) {
            null
        }
    }
}

enum class LinkSecurityStatus {
    EMPTY,
    VERIFIED_HTTPS,
    UNVERIFIED_HTTPS,
    INSECURE_HTTP,
    INVALID,
}

data class LinkSecurityReport(
    val status: LinkSecurityStatus,
    val label: String,
    val detail: String,
    val host: String = "",
    val matchedPlatform: ExternalMarketplace? = null,
)

fun inspectListingLink(rawUrl: String): LinkSecurityReport {
    val trimmed = rawUrl.trim()
    if (trimmed.isEmpty()) {
        return LinkSecurityReport(
            status = LinkSecurityStatus.EMPTY,
            label = "No external link",
            detail = "Add an https:// link from Facebook Marketplace or another trusted store.",
        )
    }

    val uri = try {
        Uri.parse(trimmed)
    } catch (_: Exception) {
        return LinkSecurityReport(
            status = LinkSecurityStatus.INVALID,
            label = "Invalid link",
            detail = "Enter a valid web address starting with https://",
        )
    }

    val scheme = uri.scheme?.lowercase(Locale.ROOT)
    val host = uri.host?.lowercase(Locale.ROOT).orEmpty()

    if (scheme != "https" && scheme != "http") {
        return LinkSecurityReport(
            status = LinkSecurityStatus.INVALID,
            label = "Blocked scheme",
            detail = "Only https:// or http:// links are allowed for buyer safety.",
        )
    }
    if (host.isBlank() || !host.contains('.')) {
        return LinkSecurityReport(
            status = LinkSecurityStatus.INVALID,
            label = "Incomplete URL",
            detail = "Check that the link includes a full domain (e.g., https://www.facebook.com/marketplace).",
        )
    }

    val matched = ExternalMarketplaces.ALL.firstOrNull { it.matchesHost(host) }

    return when {
        scheme == "http" -> LinkSecurityReport(
            status = LinkSecurityStatus.INSECURE_HTTP,
            label = "Insecure HTTP",
            detail = "This link is unencrypted. Confirm the seller and avoid entering card details.",
            host = host,
            matchedPlatform = matched,
        )
        matched != null -> LinkSecurityReport(
            status = LinkSecurityStatus.VERIFIED_HTTPS,
            label = "Verified SSL · ${matched.shortName}",
            detail = matched.safetyNote,
            host = host,
            matchedPlatform = matched,
        )
        else -> LinkSecurityReport(
            status = LinkSecurityStatus.UNVERIFIED_HTTPS,
            label = "HTTPS · Verify Seller",
            detail = "Encrypted link on $host. Outside known official marketplaces — verify reviews before paying.",
            host = host,
        )
    }
}

fun buildCrossPostListingText(listing: MarketplaceListing): String = buildString {
    append(listing.parsedType.label.uppercase(Locale.ROOT))
    append(" · ")
    append(listing.title.trim())
    append("\nPrice: ")
    append(listing.formattedPrice)
    append(" (")
    append(listing.parsedCategory.label)
    append(")")
    if (listing.description.isNotBlank()) {
        append("\n")
        append(listing.description.trim())
    }
    val rails = listing.parsedAcceptedRails.joinToString(", ") { it.shortLabel }
    append("\nAccepted: ")
    append(rails)
    if (listing.platformTag.isNotBlank()) {
        append("\nChannel: ")
        append(listing.platformTag.trim())
    }
    if (listing.proofUrl.isNotBlank()) {
        append("\nLink: ")
        append(listing.proofUrl.trim())
    }
    append("\nShared via Ghost Line Marketplace")
}
