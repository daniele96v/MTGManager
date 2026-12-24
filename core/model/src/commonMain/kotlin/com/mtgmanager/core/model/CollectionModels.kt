package com.mtgmanager.core.model

import kotlinx.serialization.Serializable

@Serializable
enum class BinderType(
    val dbKey: String,
    val labelIt: String,
    val labelEn: String,
    val defaultIncludeInValue: Boolean,
) {
    COLLECTION("collection", "Collezione", "Collection", true),
    TRADE("trade", "Scambi", "Trades", true),
    WISHLIST("wishlist", "Lista / Wishlist", "List / Wishlist", false),
    CUSTOM("custom", "Raccoglitore", "Binder", true),
    DECK_BINDER("deck_binder", "Mazzo in Collezione", "Collection Deck", true);

    fun localizedLabel(lang: ResolvedAppLanguage = AppLocalization.current): String =
        if (lang == ResolvedAppLanguage.EN) labelEn else labelIt

    val isOwnedContainer: Boolean
        get() = this != WISHLIST

    val isDeckBinder: Boolean
        get() = this == DECK_BINDER

    val isList: Boolean
        get() = this == WISHLIST

    val isRegularBinder: Boolean
        get() = this == COLLECTION || this == TRADE || this == CUSTOM

    companion object {
        val userSelectableTypes: List<BinderType> = listOf(COLLECTION, TRADE, WISHLIST, CUSTOM)

        fun fromDbKey(key: String): BinderType =
            entries.firstOrNull { it.dbKey == key } ?: CUSTOM
    }
}

@Serializable
data class BinderRecord(
    val id: String,
    val name: String,
    val type: BinderType,
    val description: String? = null,
    val colorHex: String? = "#5B8DEF",
    val iconName: String? = "collections_bookmark",
    val sortOrder: Int = 0,
    val includeInTotalValue: Boolean = type.defaultIncludeInValue,
    val linkedDeckId: String? = null,
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L,
    val deletedAt: Long? = null,
    val updatedByDevice: String = "local",
) {
    val isOwnedContainer: Boolean get() = type.isOwnedContainer
    val isDeckBinder: Boolean get() = type.isDeckBinder
    val isList: Boolean get() = type.isList
    val isRegularBinder: Boolean get() = type.isRegularBinder
}

data class BinderSummary(
    val binder: BinderRecord,
    val totalCards: Int,
    val uniqueCards: Int,
    val totalValue: Double,
    val pricedCards: Int,
    val currency: Currency,
    val linkedDeckName: String? = null,
    val mismatchCount: Int = 0,
)

@Serializable
data class CollectionEntryRecord(
    val id: String,
    val binderId: String,
    val scryfallId: String,
    val oracleId: String,
    val quantity: Int = 1,
    val finish: CardFinish = CardFinish.NONFOIL,
    val condition: CardCondition = CardCondition.NEAR_MINT,
    val language: String = "en",
    val isAltered: Boolean = false,
    val isSigned: Boolean = false,
    val isMisprint: Boolean = false,
    val isProxy: Boolean = false,
    val sourceBinderId: String? = null,
    val purchasePrice: Double? = null,
    val purchaseCurrency: Currency? = null,
    val purchasedAt: Long? = null,
    val notes: String? = null,
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L,
    val deletedAt: Long? = null,
    val updatedByDevice: String = "local",
)

data class CollectionEntryView(
    val entry: CollectionEntryRecord,
    val cardName: String,
    val setCode: String,
    val setName: String,
    val collectorNumber: String,
    val typeLine: String,
    val manaCost: String? = null,
    val cmc: Double = 0.0,
    val colorsMask: Int = 0,
    val colorIdentityMask: Int,
    val rarity: CardRarity,
    val imageUriSmall: String?,
    val imageUriNormal: String?,
    val imageUriArtCrop: String? = null,
    val unitPrice: Double?,
    val priceCurrency: Currency,
    val sourceBinderName: String? = null,
) {
    val totalPrice: Double?
        get() = if (entry.isProxy) 0.0 else unitPrice?.let { it * entry.quantity }
}

data class AddToCollectionRequest(
    val binderId: String,
    val scryfallId: String,
    val oracleId: String,
    val quantity: Int = 1,
    val finish: CardFinish = CardFinish.NONFOIL,
    val condition: CardCondition = CardCondition.NEAR_MINT,
    val language: String = "en",
    val isAltered: Boolean = false,
    val isSigned: Boolean = false,
    val isMisprint: Boolean = false,
    val isProxy: Boolean = false,
    val sourceBinderId: String? = null,
    val purchasePrice: Double? = null,
    val purchaseCurrency: Currency? = null,
    val notes: String? = null,
)

@Serializable
data class ValuationSnapshotRecord(
    val id: String,
    val scopeType: String, // "total", "binder", "deck"
    val scopeId: String?,
    val snapshotDate: String, // YYYY-MM-DD
    val provider: PriceStore,
    val currency: Currency,
    val totalValue: Double,
    val cardCount: Int,
    val pricedCardCount: Int,
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L,
    val deletedAt: Long? = null,
    val updatedByDevice: String = "local",
)

data class CollectionOverview(
    val binders: List<BinderSummary> = emptyList(),
    val totalValue: Double = 0.0,
    val totalCards: Int = 0,
    val uniqueCards: Int = 0,
    val currency: Currency = Currency.EUR,
)
