package com.mtgmanager.core.model

import kotlinx.serialization.Serializable

@Serializable
enum class CardFinish(val dbKey: String, val bit: Int, val label: String) {
    NONFOIL("nonfoil", 1 shl 0, "Normal"),
    FOIL("foil", 1 shl 1, "Foil"),
    ETCHED("etched", 1 shl 2, "Etched");

    companion object {
        fun fromDbKey(key: String): CardFinish =
            entries.firstOrNull { it.dbKey == key } ?: NONFOIL
    }
}

/**
 * Card condition grades following the European Cardmarket standard (Mint -> Poor).
 */
@Serializable
enum class CardCondition(val code: String, val label: String) {
    MINT("M", "Mint"),
    NEAR_MINT("NM", "Near Mint"),
    EXCELLENT("EX", "Excellent"),
    GOOD("GD", "Good"),
    LIGHT_PLAYED("LP", "Light Played"),
    PLAYED("PL", "Played"),
    POOR("PO", "Poor");

    companion object {
        fun fromCode(code: String): CardCondition =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: NEAR_MINT
    }
}

@Serializable
enum class CardRarity(val dbKey: String, val labelIt: String, val labelEn: String) {
    COMMON("common", "Comune", "Common"),
    UNCOMMON("uncommon", "Non Comune", "Uncommon"),
    RARE("rare", "Rara", "Rare"),
    MYTHIC("mythic", "Mitica", "Mythic"),
    SPECIAL("special", "Speciale", "Special"),
    BONUS("bonus", "Bonus", "Bonus");

    fun localizedLabel(lang: ResolvedAppLanguage = AppLocalization.current): String =
        if (lang == ResolvedAppLanguage.EN) labelEn else labelIt

    companion object {
        fun fromDbKey(key: String): CardRarity =
            entries.firstOrNull { it.dbKey == key } ?: COMMON
    }
}

@Serializable
enum class CardLayout(val dbKey: String, val hasMultipleFaces: Boolean) {
    NORMAL("normal", false),
    TRANSFORM("transform", true),
    MODAL_DFC("modal_dfc", true),
    SPLIT("split", true),
    ADVENTURE("adventure", true),
    FLIP("flip", true),
    MELD("meld", false),
    TOKEN("token", false),
    DOUBLE_FACED_TOKEN("double_faced_token", true),
    REVERSIBLE_CARD("reversible_card", true),
    OTHER("other", false);

    companion object {
        fun fromDbKey(key: String): CardLayout =
            entries.firstOrNull { it.dbKey == key } ?: OTHER
    }
}
