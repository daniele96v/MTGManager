package com.mtgmanager.core.model

import kotlinx.serialization.Serializable

@Serializable
enum class MtgFormat(
    val dbKey: String,
    val displayName: String,
    val minDeckSize: Int,
    val maxCopies: Int,
    val isSingleton: Boolean,
    val usesCommander: Boolean,
) {
    COMMANDER("commander", "Commander / EDH", 100, 1, true, true),
    DUEL_COMMANDER("duel", "Duel Commander", 100, 1, true, true),
    STANDARD("standard", "Standard", 60, 4, false, false),
    PIONEER("pioneer", "Pioneer", 60, 4, false, false),
    MODERN("modern", "Modern", 60, 4, false, false),
    LEGACY("legacy", "Legacy", 60, 4, false, false),
    VINTAGE("vintage", "Vintage", 60, 4, false, false),
    PAUPER("pauper", "Pauper", 60, 4, false, false),
    BRAWL("brawl", "Brawl", 60, 1, true, true),
    CASUAL("casual", "Casual", 40, Int.MAX_VALUE, false, false);

    /** Only Multiplayer Commander / EDH uses the WotC 1–5 Commander Bracket system. */
    val usesCommanderBrackets: Boolean
        get() = this == COMMANDER

    companion object {
        fun fromDbKey(key: String): MtgFormat =
            entries.firstOrNull { it.dbKey == key } ?: COMMANDER
    }
}

@Serializable
enum class LegalityStatus(val dbKey: String, val labelIt: String, val labelEn: String) {
    LEGAL("legal", "Legale", "Legal"),
    NOT_LEGAL("not_legal", "Non legale", "Not legal"),
    RESTRICTED("restricted", "Limitata", "Restricted"),
    BANNED("banned", "Bandita", "Banned");

    fun localizedLabel(lang: ResolvedAppLanguage = AppLocalization.current): String =
        if (lang == ResolvedAppLanguage.EN) labelEn else labelIt

    fun labelForFormat(
        format: MtgFormat,
        lang: ResolvedAppLanguage = AppLocalization.current,
    ): String = when {
        format == MtgFormat.DUEL_COMMANDER && this == RESTRICTED ->
            tr("Bandita come Comandante", "Banned as Commander", lang)
        else -> localizedLabel(lang)
    }

    companion object {
        fun fromDbKey(key: String): LegalityStatus =
            entries.firstOrNull { it.dbKey == key } ?: NOT_LEGAL
    }
}
