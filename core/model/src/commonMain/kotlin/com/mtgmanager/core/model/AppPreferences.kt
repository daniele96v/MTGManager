package com.mtgmanager.core.model

import kotlinx.serialization.Serializable

@Serializable
enum class AppThemeMode(val dbKey: String, val labelIt: String) {
    DARK("dark", "Scuro"),
    OLED("oled", "Nero OLED"),
    LIGHT("light", "Chiaro"),
    SYSTEM("system", "Sistema");

    companion object {
        fun fromDbKey(key: String): AppThemeMode =
            entries.firstOrNull { it.dbKey == key } ?: DARK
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
