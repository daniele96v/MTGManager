package com.mtgmanager.core.model

import kotlinx.serialization.Serializable

@Serializable
enum class AppThemeMode(val dbKey: String, val labelIt: String) {
    DARK("dark", "Scuro"),
    OLED("oled", "Nero OLED"),
    LIGHT("light", "Chiaro"),
    SYSTEM("system", "Sistema");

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
    val swatchArgb: Long,
) {
    COBALT("cobalt", "Blu Nativo", 0xFF5B93F5),
    AMBER("amber", "Ambra", 0xFFF5A623),
    GOLD("gold", "Oro", 0xFFD4B56A),
    SAGE("sage", "Verde Salvia", 0xFF8FC477),
    TEAL("teal", "Turchese", 0xFF5DC4B8),
    SLATE_BLUE("slate", "Indaco", 0xFF849BE0),
    LAVENDER("lavender", "Lavanda", 0xFFB59AE8),
    CORAL("coral", "Corallo", 0xFFE09E8E),
    MAGENTA("magenta", "Magenta", 0xFFF04885),
    RUBY("ruby", "Rosso", 0xFFEF5B40),
    ORANGE("orange", "Arancio", 0xFFF28533);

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

enum class AppDestination(val labelIt: String, val shortLabelIt: String) {
    CATALOG("Catalogo", "Catalogo"),
    COLLECTION("Collezione", "Collezione"),
    DECKS("Mazzi", "Mazzi"),
    SETTINGS("Impostazioni", "Impostazioni"),
}

enum class SyncConnectionState(val labelIt: String) {
    LOCAL_ONLY("Solo locale"),
    SYNCED("Sincronizzato"),
    SYNCING("Sincronizzazione…"),
    OFFLINE_PENDING("Offline (in coda)"),
    ERROR("Errore sync"),
}
