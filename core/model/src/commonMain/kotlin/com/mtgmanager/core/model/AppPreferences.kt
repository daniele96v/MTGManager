package com.mtgmanager.core.model

import kotlinx.serialization.Serializable

@Serializable
enum class AppThemeMode(val dbKey: String, val labelIt: String, val labelEn: String) {
    DARK("dark", "Scuro", "Dark"),
    OLED("oled", "Nero OLED", "OLED Black"),
    LIGHT("light", "Chiaro", "Light"),
    SYSTEM("system", "Sistema", "System");

    fun localizedLabel(lang: ResolvedAppLanguage = AppLocalization.current): String =
        if (lang == ResolvedAppLanguage.EN) labelEn else labelIt

    companion object {
        fun fromDbKey(key: String): AppThemeMode {
            val base = key.substringBefore(':').trim().lowercase()
            return entries.firstOrNull { it.dbKey == base } ?: DARK
        }
    }
}

@Serializable
enum class AppAccentColor(
    val dbKey: String,
    val labelIt: String,
    val labelEn: String,
    val swatchArgb: Long,
) {
    COBALT("cobalt", "Blu Nativo", "Native Blue", 0xFF5B93F5),
    AMBER("amber", "Ambra", "Amber", 0xFFF5A623),
    GOLD("gold", "Oro", "Gold", 0xFFD4B56A),
    SAGE("sage", "Verde Salvia", "Sage Green", 0xFF8FC477),
    TEAL("teal", "Turchese", "Teal", 0xFF5DC4B8),
    SLATE_BLUE("slate", "Indaco", "Indigo", 0xFF849BE0),
    LAVENDER("lavender", "Lavanda", "Lavender", 0xFFB59AE8),
    CORAL("coral", "Corallo", "Coral", 0xFFE09E8E),
    MAGENTA("magenta", "Magenta", "Magenta", 0xFFF04885),
    RUBY("ruby", "Rosso", "Ruby Red", 0xFFEF5B40),
    ORANGE("orange", "Arancio", "Orange", 0xFFF28533);

    fun localizedLabel(lang: ResolvedAppLanguage = AppLocalization.current): String =
        if (lang == ResolvedAppLanguage.EN) labelEn else labelIt

    companion object {
        fun fromDbKey(key: String?): AppAccentColor {
            if (key.isNullOrBlank()) return COBALT
            val normalized = key.trim().lowercase()
            return entries.firstOrNull { it.dbKey == normalized } ?: COBALT
        }

        fun fromThemeDbKey(rawThemeMode: String): AppAccentColor {
            val suffix = rawThemeMode.substringAfter(':', "")
            return fromDbKey(suffix)
        }

        fun encodeThemeDbKey(themeMode: AppThemeMode, accentColor: AppAccentColor): String =
            if (accentColor == COBALT) themeMode.dbKey else "${themeMode.dbKey}:${accentColor.dbKey}"
    }
}

enum class AppDestination(
    val labelIt: String,
    val shortLabelIt: String,
    val labelEn: String,
    val shortLabelEn: String,
) {
    HOME("Home", "Home", "Home", "Home"),
    CATALOG("Catalogo", "Catalogo", "Catalog", "Catalog"),
    COLLECTION("Collezione", "Collezione", "Collection", "Collection"),
    DECKS("Mazzi", "Mazzi", "Decks", "Decks"),
    BRACKETS("Bracket", "Bracket", "Brackets", "Brackets"),
    SETTINGS("Impostazioni", "Impostazioni", "Settings", "Settings");

    fun localizedLabel(lang: ResolvedAppLanguage = AppLocalization.current): String =
        if (lang == ResolvedAppLanguage.EN) labelEn else labelIt

    fun localizedShortLabel(lang: ResolvedAppLanguage = AppLocalization.current): String =
        if (lang == ResolvedAppLanguage.EN) shortLabelEn else shortLabelIt
}

enum class SyncConnectionState(val labelIt: String, val labelEn: String) {
    LOCAL_ONLY("Solo locale", "Local only"),
    SYNCED("Sincronizzato", "Synced"),
    SYNCING("Sincronizzazione…", "Syncing…"),
    OFFLINE_PENDING("Offline (in coda)", "Offline (queued)"),
    ERROR("Errore sync", "Sync error");

    fun localizedLabel(lang: ResolvedAppLanguage = AppLocalization.current): String =
        if (lang == ResolvedAppLanguage.EN) labelEn else labelIt
}
