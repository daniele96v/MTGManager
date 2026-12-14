package com.mtgmanager.core.model

import kotlinx.serialization.Serializable
import kotlin.math.abs
import kotlin.math.roundToLong

@Serializable
enum class Currency(val code: String, val symbol: String) {
    EUR("EUR", "€"),
    USD("USD", "$"),
    TIX("TIX", "TIX");

    companion object {
        fun fromCode(code: String): Currency =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: EUR
    }
}

@Serializable
enum class PriceMetric(val dbKey: String, val label: String) {
    TREND("trend", "Trend / Market"),
    LOW("low", "Low"),
    AVG("avg", "Avg");

    companion object {
        fun fromDbKey(key: String): PriceMetric =
            entries.firstOrNull { it.dbKey == key } ?: TREND
    }
}

object PriceConverter {
    fun convert(
        amount: Double?,
        fromCurrency: Currency,
        toCurrency: Currency,
        eurToUsdRate: Double,
    ): PriceConversion {
        if (amount == null || amount.isNaN()) return PriceConversion(null, toCurrency)
        if (fromCurrency == Currency.TIX || toCurrency == Currency.TIX || fromCurrency == toCurrency) {
            return PriceConversion(amount, if (fromCurrency == Currency.TIX) Currency.TIX else toCurrency)
        }
        val safeRate = if (eurToUsdRate > 0.0) eurToUsdRate else 1.08
        val converted = when {
            fromCurrency == Currency.EUR && toCurrency == Currency.USD -> amount * safeRate
            fromCurrency == Currency.USD && toCurrency == Currency.EUR -> amount / safeRate
            else -> amount
        }
        return PriceConversion(converted, toCurrency)
    }
}

/**
 * Supported pricing marketplaces. Cardmarket (EUR) is the default store.
 */
@Serializable
enum class PriceStore(
    val dbKey: String,
    val displayName: String,
    val shortCode: String,
    val nativeCurrency: Currency,
) {
    CARDMARKET("cardmarket", "Cardmarket", "CM", Currency.EUR),
    TCGPLAYER("tcgplayer", "TCGplayer", "TCG", Currency.USD),
    CARD_KINGDOM("cardkingdom", "Card Kingdom", "CK", Currency.USD),
    CARDHOARDER("cardhoarder", "Cardhoarder", "CH", Currency.TIX);

    companion object {
        val DEFAULT: PriceStore = CARDMARKET

        fun fromDbKey(key: String): PriceStore =
            entries.firstOrNull { it.dbKey == key } ?: DEFAULT
    }
}

object MoneyFormatter {
    /**
     * Multiplatform decimal formatting without JVM-only String.format dependency.
     */
    fun format(amount: Double?, currency: Currency): String {
        if (amount == null || amount.isNaN()) return "N/D"
        val roundedCents = (amount * 100.0).roundToLong()
        val sign = if (roundedCents < 0) "-" else ""
        val absCents = abs(roundedCents)
        val whole = absCents / 100
        val frac = (absCents % 100).toString().padStart(2, '0')
        return when (currency) {
            Currency.EUR -> "$sign€$whole,$frac"
            Currency.USD -> "$sign$$whole.$frac"
            Currency.TIX -> "$sign$whole.$frac TIX"
        }
    }
}
