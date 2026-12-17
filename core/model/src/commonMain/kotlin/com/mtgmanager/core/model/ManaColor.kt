package com.mtgmanager.core.model

import kotlinx.serialization.Serializable

/**
 * Magic: The Gathering WUBRG mana colors encoded as bitmask flags for O(1) SQLite & domain filtering.
 */
@Serializable
enum class ManaColor(val code: String, val bit: Int, val labelIt: String, val labelEn: String) {
    WHITE("W", 1 shl 0, "Bianco", "White"),
    BLUE("U", 1 shl 1, "Blu", "Blue"),
    BLACK("B", 1 shl 2, "Nero", "Black"),
    RED("R", 1 shl 3, "Rosso", "Red"),
    GREEN("G", 1 shl 4, "Verde", "Green");

    fun localizedLabel(lang: ResolvedAppLanguage = AppLocalization.current): String =
        if (lang == ResolvedAppLanguage.EN) labelEn else labelIt

    companion object {
        const val COLORLESS_MASK: Int = 0

        fun fromCode(code: String): ManaColor? =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) }

        fun toMask(colors: Iterable<ManaColor>): Int =
            colors.fold(0) { acc, color -> acc or color.bit }

        fun fromCodes(codes: Iterable<String>): Int =
            codes.mapNotNull(::fromCode).let(::toMask)

        fun fromMask(mask: Int): List<ManaColor> =
            entries.filter { (mask and it.bit) != 0 }

        /**
         * Returns true if [cardIdentityMask] is a legal subset of [commanderIdentityMask].
         */
        fun isSubsetOfIdentity(cardIdentityMask: Int, commanderIdentityMask: Int): Boolean =
            (cardIdentityMask and commanderIdentityMask.inv()) == 0
    }
}
