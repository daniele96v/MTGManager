package com.mtgmanager.core.model

import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
data class BackupSettingsDto(
    val priceProvider: String,
    val priceMetric: String,
    val displayCurrency: String,
    val themeMode: String,
    val preferredLanguage: String,
    val autoUpdateWifiOnly: Boolean,
    val legalityAlertsEnabled: Boolean,
    val updatedAt: Long,
    val updatedByDevice: String,
)

@Serializable
data class BackupBinderDto(
    val id: String,
    val name: String,
    val type: String,
    val description: String? = null,
    val colorHex: String? = null,
    val iconName: String? = null,
    val sortOrder: Int = 0,
    val includeInTotalValue: Boolean = true,
    val linkedDeckId: String? = null,
    val createdAt: Long,
    val updatedAt: Long,
    val deletedAt: Long? = null,
    val updatedByDevice: String,
)

@Serializable
data class BackupCollectionEntryDto(
    val id: String,
    val binderId: String,
    val scryfallId: String,
    val oracleId: String,
    val quantity: Int = 1,
    val finish: String = "nonfoil",
    val condition: String = "NM",
    val language: String = "en",
    val isAltered: Boolean = false,
    val isSigned: Boolean = false,
    val isMisprint: Boolean = false,
    val isProxy: Boolean = false,
    val sourceBinderId: String? = null,
    val purchasePrice: Double? = null,
    val purchaseCurrency: String? = null,
    val purchasedAt: Long? = null,
    val notes: String? = null,
    val createdAt: Long,
    val updatedAt: Long,
    val deletedAt: Long? = null,
    val updatedByDevice: String,
)

@Serializable
data class BackupDeckDto(
    val id: String,
    val name: String,
    val format: String,
    val description: String? = null,
    val coverScryfallId: String? = null,
    val colorIdentityMask: Int = 0,
    val createdAt: Long,
    val updatedAt: Long,
    val deletedAt: Long? = null,
    val updatedByDevice: String,
)

@Serializable
data class BackupDeckCardDto(
    val id: String,
    val deckId: String,
    val scryfallId: String,
    val oracleId: String,
    val board: String = "main",
    val quantity: Int = 1,
    val finish: String = "nonfoil",
    val categoryTag: String? = null,
    val isProxy: Boolean = false,
    val proxyQuantity: Int = 0,
    val createdAt: Long,
    val updatedAt: Long,
    val deletedAt: Long? = null,
    val updatedByDevice: String,
)

@Serializable
data class BackupValuationSnapshotDto(
    val id: String,
    val scopeType: String,
    val scopeId: String? = null,
    val snapshotDate: String,
    val provider: String,
    val currency: String,
    val totalValue: Double,
    val cardCount: Int,
    val pricedCardCount: Int,
    val createdAt: Long,
    val updatedAt: Long,
    val deletedAt: Long? = null,
    val updatedByDevice: String,
)

@Serializable
data class LocalBackupArchive(
    val schemaVersion: Int = CURRENT_SCHEMA_VERSION,
    val appVersion: String = "1.0.0",
    val exportedAtMillis: Long,
    val settings: BackupSettingsDto? = null,
    val binders: List<BackupBinderDto> = emptyList(),
    val collectionEntries: List<BackupCollectionEntryDto> = emptyList(),
    val decks: List<BackupDeckDto> = emptyList(),
    val deckCards: List<BackupDeckCardDto> = emptyList(),
    val valuationSnapshots: List<BackupValuationSnapshotDto> = emptyList(),
) {
    val activeBindersCount: Int
        get() = binders.count { it.deletedAt == null }
    val activeCollectionEntriesCount: Int
        get() = collectionEntries.count { it.deletedAt == null }
    val activeDecksCount: Int
        get() = decks.count { it.deletedAt == null }
    val activeDeckCardsCount: Int
        get() = deckCards.count { it.deletedAt == null }

    fun summaryIt(): String = localizedSummary(ResolvedAppLanguage.IT)

    fun localizedSummary(lang: ResolvedAppLanguage = AppLocalization.current): String = tr(
        it = "$activeDecksCount mazzi ($activeDeckCardsCount righe), $activeBindersCount raccoglitori, $activeCollectionEntriesCount carte in collezione",
        en = "$activeDecksCount decks ($activeDeckCardsCount lines), $activeBindersCount binders, $activeCollectionEntriesCount collection cards",
        lang = lang,
    )

    companion object {
        const val CURRENT_SCHEMA_VERSION = 2
    }
}

data class LocalBackupRestoreResult(
    val bindersRestored: Int,
    val collectionEntriesRestored: Int,
    val decksRestored: Int,
    val deckCardsRestored: Int,
    val snapshotsRestored: Int,
) {
    fun summaryIt(): String = localizedSummary(ResolvedAppLanguage.IT)

    fun localizedSummary(lang: ResolvedAppLanguage = AppLocalization.current): String = tr(
        it = "Backup ripristinato: $decksRestored mazzi, $collectionEntriesRestored carte collezione, $bindersRestored raccoglitori",
        en = "Backup restored: $decksRestored decks, $collectionEntriesRestored collection cards, $bindersRestored binders",
        lang = lang,
    )
}

object LocalBackupCodec {
    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun encode(archive: LocalBackupArchive): String = json.encodeToString(archive)

    fun decode(rawJson: String): LocalBackupArchive {
        val archive = json.decodeFromString<LocalBackupArchive>(rawJson)
        require(archive.schemaVersion in 1..LocalBackupArchive.CURRENT_SCHEMA_VERSION) {
            tr(
                it = "Versione backup non supportata (${archive.schemaVersion}).",
                en = "Unsupported backup version (${archive.schemaVersion}).",
            )
        }
        return archive
    }
}
