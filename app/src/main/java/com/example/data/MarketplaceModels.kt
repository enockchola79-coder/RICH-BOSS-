package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties

enum class ListingType(val key: String, val label: String) {
    SELL("sell", "For Sale"),
    BUY_REQUEST("buy_request", "Buy Request");

    companion object {
        fun fromKey(raw: String?): ListingType =
            entries.firstOrNull { it.key == raw?.lowercase() } ?: SELL
    }
}

enum class ListingCategory(val key: String, val label: String) {
    ART_LICENSE("art_license", "Art License"),
    MUSIC_BEAT("music_beat", "Music / Beat"),
    MERCH("merch", "Merchandise"),
    BRAND_SLOT("brand_slot", "Brand Deal"),
    DIGITAL_ASSET("digital_asset", "Digital Asset"),
    SERVICE("service", "Creative Service");

    companion object {
        fun fromKey(raw: String?): ListingCategory =
            entries.firstOrNull { it.key == raw?.lowercase() } ?: ART_LICENSE
    }
}

enum class ListingStatus(val key: String, val label: String) {
    ACTIVE("active", "Active"),
    RESERVED("reserved", "Reserved"),
    SOLD("sold", "Sold"),
    PAUSED("paused", "Paused");

    companion object {
        fun fromKey(raw: String?): ListingStatus =
            entries.firstOrNull { it.key == raw?.lowercase() } ?: ACTIVE
    }
}

enum class OrderStatus(val key: String, val label: String) {
    REQUESTED("requested", "Offer Sent"),
    ESCROW_HELD("escrow_held", "Escrow Verified"),
    DELIVERED("delivered", "Delivered"),
    COMPLETED("completed", "Completed"),
    DISPUTED("disputed", "Disputed"),
    CANCELLED("cancelled", "Cancelled");

    val isTerminal: Boolean
        get() = this == COMPLETED || this == CANCELLED

    companion object {
        fun fromKey(raw: String?): OrderStatus =
            entries.firstOrNull { it.key == raw?.lowercase() } ?: REQUESTED
    }
}

object MarketplaceBounds {
    const val SELLER_NAME_MAX = 80
    const val TITLE_MIN = 2
    const val TITLE_MAX = 120
    const val DESCRIPTION_MAX = 1000
    const val TERMS_MAX = 600
    const val URL_MAX = 500
    const val PLATFORM_TAG_MAX = 50
    const val NOTE_MAX = 600
    const val ESCROW_REF_MAX = 120
    const val MAX_PRICE_CENTS = 1_000_000_000L
}

@Keep
@IgnoreExtraProperties
data class MarketplaceListing(
    @DocumentId val id: String = "",
    val sellerId: String = "",
    val sellerName: String = "",
    val title: String = "",
    val description: String = "",
    val listingType: String = ListingType.SELL.key,
    val category: String = ListingCategory.ART_LICENSE.key,
    val priceCents: Long = 0L,
    val currency: String = SupportedCurrency.USD.code,
    val licenseTerms: String = "",
    val proofUrl: String = "",
    val platformTag: String = "",
    val status: String = ListingStatus.ACTIVE.key,
    val visibility: String = "public",
    val acceptedRails: List<String> = PaymentRail.entries.map { it.key },
    val mediaAttachments: List<MediaAttachment> = emptyList(),
    val coverThumbBase64: String = "",
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null,
) {
    val parsedType: ListingType get() = ListingType.fromKey(listingType)
    val parsedCategory: ListingCategory get() = ListingCategory.fromKey(category)
    val parsedStatus: ListingStatus get() = ListingStatus.fromKey(status)
    val formattedPrice: String get() = formatMoneyCents(priceCents, currency)
    val parsedAcceptedRails: List<PaymentRail>
        get() = acceptedRails.mapNotNull { key -> PaymentRail.entries.firstOrNull { it.key == key } }
            .ifEmpty { PaymentRail.entries }
}

data class MarketplaceListingInput(
    val sellerName: String,
    val title: String,
    val description: String = "",
    val listingType: ListingType = ListingType.SELL,
    val category: ListingCategory = ListingCategory.ART_LICENSE,
    val priceCents: Long = 0L,
    val currency: SupportedCurrency = SupportedCurrency.USD,
    val licenseTerms: String = "",
    val proofUrl: String = "",
    val platformTag: String = "",
    val status: ListingStatus = ListingStatus.ACTIVE,
    val isPublic: Boolean = true,
    val acceptedRails: List<PaymentRail> = PaymentRail.entries,
    val mediaAttachments: List<MediaAttachment> = emptyList(),
    val coverThumbBase64: String = "",
)

@Keep
@IgnoreExtraProperties
data class TradeOrder(
    @DocumentId val id: String = "",
    val listingId: String = "",
    val listingTitle: String = "",
    val buyerId: String = "",
    val buyerName: String = "",
    val sellerId: String = "",
    val sellerName: String = "",
    val priceCents: Long = 0L,
    val currency: String = SupportedCurrency.USD.code,
    val status: String = OrderStatus.REQUESTED.key,
    val offerNote: String = "",
    val escrowRef: String = "",
    val paymentRail: String = "",
    val paymentProvider: String = "",
    val deliveryNote: String = "",
    val disputeReason: String = "",
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null,
) {
    val parsedStatus: OrderStatus get() = OrderStatus.fromKey(status)
    val formattedPrice: String get() = formatMoneyCents(priceCents, currency)
}
