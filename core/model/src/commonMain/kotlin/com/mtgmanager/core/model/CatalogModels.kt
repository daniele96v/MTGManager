package com.mtgmanager.core.model

import kotlinx.serialization.Serializable

@Serializable
data class UserSettingsModel(
    val id: String = "default",
    val priceProvider: PriceStore = PriceStore.DEFAULT,
    val priceMetric: PriceMetric = PriceMetric.TREND,
    val displayCurrency: Currency = Currency.EUR,
    val themeMode: AppThemeMode = AppThemeMode.DARK,
    val preferredLanguage: String = "en",
    val autoUpdateWifiOnly: Boolean = true,
    val legalityAlertsEnabled: Boolean = true,
    val updatedAt: Long = 0L,
    val updatedByDevice: String = "local",
)

data class SetRecord(
    val code: String,
    val name: String,
    val setType: String,
    val releasedAt: String?,
    val cardCount: Int,
    val iconSvgUri: String?,
    val parentSetCode: String?,
    val isDigital: Boolean,
)

data class CardFaceRecord(
    val scryfallId: String,
    val faceIndex: Int,
    val name: String,
    val manaCost: String?,
    val typeLine: String,
    val oracleText: String?,
    val colorsMask: Int,
    val power: String?,
    val toughness: String?,
    val loyalty: String?,
    val defense: String?,
    val imageUriSmall: String?,
    val imageUriNormal: String?,
    val imageUriLarge: String?,
)

data class CardPartRecord(
    val scryfallId: String,
    val relatedScryfallId: String,
    val component: String,
    val relatedName: String,
)

data class CardPriceRecord(
    val scryfallId: String,
    val provider: PriceStore,
    val finish: CardFinish,
    val currency: Currency,
    val pricePrimary: Double?,
    val priceLow: Double?,
    val priceAvg: Double?,
    val priceBuylist: Double?,
    val updatedAt: Long,
) {
    fun valueForMetric(metric: PriceMetric): Double? = when (metric) {
        PriceMetric.TREND -> pricePrimary ?: priceAvg ?: priceLow
        PriceMetric.LOW -> priceLow ?: pricePrimary
        PriceMetric.AVG -> priceAvg ?: pricePrimary
    }
}

data class CatalogCardImportItem(
    val scryfallId: String,
    val oracleId: String,
    val name: String,
    val printedName: String?,
    val lang: String,
    val setCode: String,
    val collectorNumber: String,
    val layout: String,
    val manaCost: String?,
    val cmc: Double,
    val typeLine: String,
    val oracleText: String?,
    val colorsMask: Int,
    val colorIdentityMask: Int,
    val keywordsCsv: String,
    val rarity: String,
    val finishesMask: Int,
    val frameEffectsCsv: String,
    val borderColor: String?,
    val artist: String?,
    val releasedAt: String?,
    val power: String?,
    val toughness: String?,
    val loyalty: String?,
    val defense: String?,
    val edhrecRank: Int?,
    val isToken: Boolean,
    val isReserved: Boolean,
    val isPromo: Boolean,
    val imageUriSmall: String?,
    val imageUriNormal: String?,
    val imageUriLarge: String?,
    val imageUriArtCrop: String?,
    val cardmarketId: Long?,
    val tcgplayerId: Long?,
    val faces: List<CardFaceRecord>,
    val parts: List<CardPartRecord>,
    val legalities: Map<String, String>,
    val basePrices: List<CardPriceRecord>,
)

data class CatalogCardSummary(
    val scryfallId: String,
    val oracleId: String,
    val name: String,
    val setCode: String,
    val setName: String,
    val collectorNumber: String,
    val manaCost: String?,
    val cmc: Double,
    val typeLine: String,
    val rarity: CardRarity,
    val layout: CardLayout,
    val colorIdentityMask: Int,
    val imageUriSmall: String?,
    val imageUriNormal: String?,
    val primaryPrice: Double?,
    val priceCurrency: Currency,
)

data class CatalogCardDetail(
    val scryfallId: String,
    val oracleId: String,
    val name: String,
    val setCode: String,
    val setName: String,
    val collectorNumber: String,
    val manaCost: String?,
    val cmc: Double,
    val typeLine: String,
    val oracleText: String?,
    val rarity: CardRarity,
    val layout: CardLayout,
    val colorIdentityMask: Int,
    val artist: String?,
    val releasedAt: String?,
    val power: String?,
    val toughness: String?,
    val loyalty: String?,
    val imageUriNormal: String?,
    val imageUriLarge: String?,
    val faces: List<CardFaceRecord>,
    val parts: List<CardPartRecord>,
    val legalities: Map<MtgFormat, LegalityStatus>,
    val prices: List<CardPriceRecord>,
)

data class CatalogStats(
    val cardCount: Long = 0L,
    val setCount: Long = 0L,
    val priceCount: Long = 0L,
    val legalityCount: Long = 0L,
    val lastCatalogSyncAt: Long? = null,
    val lastPriceSyncAt: Long? = null,
    val eurToUsdRate: Double = 1.08,
)

enum class CatalogSyncStage(val labelIt: String) {
    IDLE("Pronto"),
    CHECKING("Controllo aggiornamenti…"),
    SYNCING_SETS("Aggiornamento espansioni Scryfall…"),
    SYNCING_CATALOG("Importazione catalogo Scryfall in streaming…"),
    SYNCING_FX("Aggiornamento tassi di cambio EUR/USD…"),
    SYNCING_IDENTIFIERS("Mappatura identificatori MTGJSON…"),
    SYNCING_PRICES("Aggiornamento listini multi-negozio (MTGJSON)…"),
    COMPLETED("Aggiornamento completato"),
    ERROR("Errore durante l'aggiornamento"),
}

data class CatalogSyncProgress(
    val stage: CatalogSyncStage = CatalogSyncStage.IDLE,
    val isRunning: Boolean = false,
    val message: String = "",
    val processedItems: Long = 0L,
    val progressFraction: Float? = null,
    val errorMessage: String? = null,
    val lastCompletedAt: Long? = null,
)

data class PriceConversion(
    val amount: Double?,
    val currency: Currency,
)
