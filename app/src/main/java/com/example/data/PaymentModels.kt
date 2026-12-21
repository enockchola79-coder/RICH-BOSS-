package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties

enum class PaymentRail(val key: String, val label: String, val shortLabel: String) {
    MOBILE_MONEY("mobile_money", "Mobile Money", "MoMo"),
    BANK_TRANSFER("bank_transfer", "Bank Account", "Bank"),
    CARD("card", "Bank Card", "Card");

    companion object {
        fun fromKey(raw: String?): PaymentRail =
            entries.firstOrNull { it.key == raw?.lowercase() } ?: MOBILE_MONEY
    }
}

object PaymentProviders {
    val MOBILE_MONEY = listOf(
        "MTN MoMo",
        "Airtel Money",
        "Zamtel Kwacha",
        "M-Pesa",
        "Orange Money",
        "Tigo Pesa",
        "EcoCash",
        "Wave",
        "Other Mobile Money",
    )

    val BANKS = listOf(
        "Zanaco",
        "Stanbic Bank",
        "Absa Bank",
        "FNB",
        "Standard Chartered",
        "Access Bank",
        "Indo Zambia Bank",
        "Atlas Mara",
        "Ecobank",
        "UBA",
        "Equity Bank",
        "KCB Bank",
        "First Capital Bank",
        "Other Bank",
    )

    val CARDS = listOf(
        "Visa",
        "Mastercard",
        "Verve",
        "Amex",
        "UnionPay",
    )

    fun forRail(rail: PaymentRail): List<String> = when (rail) {
        PaymentRail.MOBILE_MONEY -> MOBILE_MONEY
        PaymentRail.BANK_TRANSFER -> BANKS
        PaymentRail.CARD -> CARDS
    }
}

object PaymentBounds {
    const val PROVIDER_MIN = 2
    const val PROVIDER_MAX = 60
    const val HOLDER_MIN = 2
    const val HOLDER_MAX = 80
    const val REF_MIN = 3
    const val REF_MAX = 40
    const val COUNTRY_MAX = 50
}

/**
 * Ensures full card numbers or long bank account numbers are masked down to a safe
 * last-4 reference before persisting to Firestore. Never stores CVV or PIN data.
 */
fun sanitizeMaskedPaymentRef(rail: PaymentRail, rawInput: String): String {
    val trimmed = rawInput.trim()
    val digitsOnly = trimmed.filter { it.isDigit() }
    return when (rail) {
        PaymentRail.CARD -> {
            val last4 = if (digitsOnly.length >= 4) digitsOnly.takeLast(4) else trimmed.takeLast(4)
            if (last4.isBlank()) "" else "•••• $last4"
        }
        PaymentRail.BANK_TRANSFER -> {
            if (digitsOnly.length >= 7) "•••• ${digitsOnly.takeLast(4)}" else trimmed.take(PaymentBounds.REF_MAX)
        }
        PaymentRail.MOBILE_MONEY -> {
            if (digitsOnly.length >= 13) "•••• ${digitsOnly.takeLast(4)}" else trimmed.take(PaymentBounds.REF_MAX)
        }
    }
}

@Keep
@IgnoreExtraProperties
data class PaymentAccount(
    @DocumentId val id: String = "",
    val userId: String = "",
    val rail: String = PaymentRail.MOBILE_MONEY.key,
    val provider: String = "",
    val accountHolder: String = "",
    val maskedRef: String = "",
    val currency: String = SupportedCurrency.ZMW.code,
    val countryLabel: String = "",
    val preferredAccount: Boolean = false,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null,
) {
    val parsedRail: PaymentRail get() = PaymentRail.fromKey(rail)
}

data class PaymentAccountInput(
    val rail: PaymentRail,
    val provider: String,
    val accountHolder: String,
    val rawRef: String,
    val currency: SupportedCurrency,
    val countryLabel: String = "",
    val preferredAccount: Boolean = false,
)
