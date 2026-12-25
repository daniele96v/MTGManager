package com.mtgmanager.core.model

import kotlinx.serialization.Serializable

@Serializable
data class UserSettingsModel(
    val id: String = "default",
    val priceProvider: PriceStore = PriceStore.DEFAULT,
    val priceMetric: PriceMetric = PriceMetric.TREND,
    val displayCurrency: Currency = Currency.EUR,
    val themeMode: AppThemeMode = AppThemeMode.DARK,
    val accentColor: AppAccentColor = AppAccentColor.COBALT,
    val preferredLanguage: String = AppLanguage.SYSTEM.dbKey,
    val autoUpdateWifiOnly: Boolean = true,
    val legalityAlertsEnabled: Boolean = true,
    val updatedAt: Long = 0L,
    val updatedByDevice: String = "local",
) {
    val appLanguage: AppLanguage
        get() = AppLanguage.fromDbKey(preferredLanguage)
}

enum class SavedCardViewMode(val dbKey: String) {
    STACKS("stacks"),
    GRID("grid"),
    LIST("list"),
    TABLE("table");

    companion object {
        fun fromDbKey(raw: String?, fallback: SavedCardViewMode): SavedCardViewMode =
            entries.firstOrNull { it.dbKey.equals(raw, ignoreCase = true) } ?: fallback
    }
}

enum class SavedGridSize(val dbKey: String) {
    SMALL("small"),
    MEDIUM("medium"),
    LARGE("large");

    companion object {
        fun fromDbKey(raw: String?, fallback: SavedGridSize): SavedGridSize =
            entries.firstOrNull { it.dbKey.equals(raw, ignoreCase = true) } ?: fallback
    }
}

data class LocalUiViewPrefs(
    val catalogViewMode: SavedCardViewMode = SavedCardViewMode.GRID,
    val catalogGridSize: SavedGridSize = SavedGridSize.MEDIUM,
    val collectionViewMode: SavedCardViewMode = SavedCardViewMode.GRID,
    val collectionGridSize: SavedGridSize = SavedGridSize.MEDIUM,
    val deckViewMode: SavedCardViewMode = SavedCardViewMode.GRID,
    val deckGridSize: SavedGridSize = SavedGridSize.MEDIUM,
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
    val imageUriArtCrop: String? = null,
    val primaryPrice: Double?,
    val priceCurrency: Currency,
)

data class CardPrintingSummary(
    val scryfallId: String,
    val setCode: String,
    val setName: String,
    val collectorNumber: String,
    val releasedAt: String?,
    val rarity: CardRarity,
    val frameEffects: List<String>,
    val imageUriSmall: String?,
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
    val finishesMask: Int = CardFinish.NONFOIL.bit,
    val frameEffects: List<String> = emptyList(),
    val artist: String?,
    val releasedAt: String?,
    val power: String?,
    val toughness: String?,
    val loyalty: String?,
    val defense: String? = null,
    val imageUriNormal: String?,
    val imageUriLarge: String?,
    val faces: List<CardFaceRecord>,
    val parts: List<CardPartRecord>,
    val legalities: Map<MtgFormat, LegalityStatus>,
    val prices: List<CardPriceRecord>,
    val reprints: List<CardPrintingSummary> = emptyList(),
)

enum class ColorMatchMode(val dbKey: String, val labelIt: String, val labelEn: String) {
    ANY("any", "Contiene colori", "Contains colors"),
    EXACT("exact", "Colori esatti", "Exact colors"),
    COMMANDER_IDENTITY("commander", "Identità Commander", "Commander identity"),
    COLORLESS("colorless", "Solo incolore", "Colorless only");

    fun localizedLabel(lang: ResolvedAppLanguage = AppLocalization.current): String =
        if (lang == ResolvedAppLanguage.EN) labelEn else labelIt
}

enum class CatalogSortOption(val dbKey: String, val labelIt: String, val labelEn: String) {
    RELEVANCE("relevance", "Rilevanza / Popolarità", "Relevance / Popularity"),
    NAME_ASC("name_asc", "Nome (A–Z)", "Name (A–Z)"),
    PRICE_DESC("price_desc", "Prezzo decrescente", "Price: High to Low"),
    PRICE_ASC("price_asc", "Prezzo crescente", "Price: Low to High"),
    RELEASED_DESC("released_desc", "Più recenti", "Newest first"),
    CMC_ASC("cmc_asc", "Mana Value (CMC)", "Mana Value (CMC)");

    fun localizedLabel(lang: ResolvedAppLanguage = AppLocalization.current): String =
        if (lang == ResolvedAppLanguage.EN) labelEn else labelIt
}

enum class CatalogSearchScope(val dbKey: String, val labelIt: String, val labelEn: String) {
    NAME("name", "Nome", "Name"),
    TEXT_KEYWORDS("text_keywords", "Testo & Keyword", "Text & Keywords"),
    ALL("all", "Tutto", "All");

    fun localizedLabel(lang: ResolvedAppLanguage = AppLocalization.current): String =
        if (lang == ResolvedAppLanguage.EN) labelEn else labelIt
}

data class CatalogSearchFilter(
    val query: String = "",
    val searchScope: CatalogSearchScope = CatalogSearchScope.NAME,
    val selectedColorsMask: Int = 0,
    val colorMatchMode: ColorMatchMode = ColorMatchMode.ANY,
    val minCmc: Double? = null,
    val maxCmc: Double? = null,
    val rarity: CardRarity? = null,
    val typeContains: String = "",
    val setCode: String? = null,
    val artist: String? = null,
    val legalFormat: MtgFormat? = null,
    val minPrice: Double? = null,
    val maxPrice: Double? = null,
    val includeTokens: Boolean = false,
    val sortBy: CatalogSortOption = CatalogSortOption.RELEVANCE,
) {
    val activeFilterCount: Int
        get() {
            var count = 0
            if (selectedColorsMask != 0 || colorMatchMode == ColorMatchMode.COLORLESS) count++
            if (minCmc != null || maxCmc != null) count++
            if (rarity != null) count++
            if (typeContains.isNotBlank()) count++
            if (!setCode.isNullOrBlank()) count++
            if (!artist.isNullOrBlank()) count++
            if (legalFormat != null) count++
            if (minPrice != null || maxPrice != null) count++
            if (includeTokens) count++
            return count
        }

    val isDefault: Boolean
        get() = query.isBlank() && activeFilterCount == 0 && sortBy == CatalogSortOption.RELEVANCE
}

data class CatalogStats(
    val cardCount: Long = 0L,
    val setCount: Long = 0L,
    val priceCount: Long = 0L,
    val legalityCount: Long = 0L,
    val lastCatalogSyncAt: Long? = null,
    val lastPriceSyncAt: Long? = null,
    val lastLegalitySyncAt: Long? = null,
    val eurToUsdRate: Double = 1.08,
)

enum class CatalogSyncStage(val labelIt: String, val labelEn: String) {
    IDLE("Pronto", "Ready"),
    CHECKING("Controllo aggiornamenti…", "Checking for updates…"),
    SYNCING_SETS("Aggiornamento espansioni Scryfall…", "Updating Scryfall sets…"),
    SYNCING_CATALOG("Importazione catalogo Scryfall in streaming…", "Streaming Scryfall catalog import…"),
    SYNCING_FX("Aggiornamento tassi di cambio EUR/USD…", "Updating EUR/USD exchange rates…"),
    SYNCING_IDENTIFIERS("Mappatura identificatori MTGJSON…", "Mapping MTGJSON identifiers…"),
    SYNCING_PRICES("Aggiornamento listini multi-negozio (MTGJSON)…", "Updating multi-store price lists (MTGJSON)…"),
    SYNCING_LEGALITIES("Aggiornamento legalità da Scryfall…", "Updating legalities from Scryfall…"),
    COMPLETED("Aggiornamento completato", "Update complete"),
    ERROR("Errore durante l'aggiornamento", "Update failed");

    fun localizedLabel(lang: ResolvedAppLanguage = AppLocalization.current): String =
        if (lang == ResolvedAppLanguage.EN) labelEn else labelIt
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
