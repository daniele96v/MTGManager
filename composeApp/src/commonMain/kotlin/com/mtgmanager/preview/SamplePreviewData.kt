package com.mtgmanager.preview

import com.mtgmanager.core.model.CardLayout
import com.mtgmanager.core.model.CardRarity
import com.mtgmanager.core.model.Currency
import com.mtgmanager.core.model.LegalityStatus
import com.mtgmanager.core.model.ManaColor
import com.mtgmanager.core.model.MtgFormat
import com.mtgmanager.core.model.PriceStore

/**
 * Lightweight placeholder dataset shown only while `catalog.db` has not been downloaded yet.
 * Includes direct Scryfall image endpoints so HD card artwork works immediately.
 */
data class PreviewCard(
    val id: String,
    val name: String,
    val backFaceName: String? = null,
    val setCode: String,
    val setName: String,
    val collectorNumber: String,
    val manaCost: String,
    val typeLine: String,
    val backTypeLine: String? = null,
    val oracleText: String,
    val backOracleText: String? = null,
    val rarity: CardRarity,
    val layout: CardLayout,
    val colorIdentityMask: Int,
    val frontImageUrl: String,
    val backImageUrl: String? = null,
    val legalities: Map<MtgFormat, LegalityStatus>,
    val pricesByStore: Map<PriceStore, Double>,
) {
    fun priceFor(store: PriceStore, displayCurrency: Currency): Double? {
        val raw = pricesByStore[store] ?: return null
        if (store.nativeCurrency == displayCurrency || displayCurrency == Currency.TIX || store == PriceStore.CARDHOARDER) {
            return raw
        }
        return when {
            store.nativeCurrency == Currency.EUR && displayCurrency == Currency.USD -> raw * 1.08
            store.nativeCurrency == Currency.USD && displayCurrency == Currency.EUR -> raw / 1.08
            else -> raw
        }
    }
}

val Fase1PreviewCards: List<PreviewCard> = listOf(
    PreviewCard(
        id = "preview-1",
        name = "Lightning Bolt",
        setCode = "2X2",
        setName = "Double Masters 2022",
        collectorNumber = "117",
        manaCost = "{R}",
        typeLine = "Instant",
        oracleText = "Lightning Bolt deals 3 damage to any target.",
        rarity = CardRarity.UNCOMMON,
        layout = CardLayout.NORMAL,
        colorIdentityMask = ManaColor.RED.bit,
        frontImageUrl = "https://api.scryfall.com/cards/2x2/117?format=image&version=normal",
        legalities = mapOf(
            MtgFormat.COMMANDER to LegalityStatus.LEGAL,
            MtgFormat.MODERN to LegalityStatus.LEGAL,
            MtgFormat.PAUPER to LegalityStatus.LEGAL,
            MtgFormat.STANDARD to LegalityStatus.NOT_LEGAL,
        ),
        pricesByStore = mapOf(
            PriceStore.CARDMARKET to 1.45,
            PriceStore.TCGPLAYER to 1.85,
            PriceStore.CARD_KINGDOM to 2.29,
            PriceStore.CARDHOARDER to 0.35,
        ),
    ),
    PreviewCard(
        id = "preview-2",
        name = "Delver of Secrets",
        backFaceName = "Insectile Aberration",
        setCode = "ISD",
        setName = "Innistrad",
        collectorNumber = "51",
        manaCost = "{U}",
        typeLine = "Creature — Human Wizard",
        backTypeLine = "Creature — Human Insect",
        oracleText = "At the beginning of your upkeep, look at the top card of your library. You may reveal that card. If an instant or sorcery card is revealed this way, transform Delver of Secrets.",
        backOracleText = "Flying (3/2)",
        rarity = CardRarity.COMMON,
        layout = CardLayout.TRANSFORM,
        colorIdentityMask = ManaColor.BLUE.bit,
        frontImageUrl = "https://api.scryfall.com/cards/isd/51?format=image&version=normal&face=front",
        backImageUrl = "https://api.scryfall.com/cards/isd/51?format=image&version=normal&face=back",
        legalities = mapOf(
            MtgFormat.COMMANDER to LegalityStatus.LEGAL,
            MtgFormat.LEGACY to LegalityStatus.LEGAL,
            MtgFormat.PAUPER to LegalityStatus.LEGAL,
            MtgFormat.PIONEER to LegalityStatus.NOT_LEGAL,
        ),
        pricesByStore = mapOf(
            PriceStore.CARDMARKET to 0.95,
            PriceStore.TCGPLAYER to 1.25,
            PriceStore.CARD_KINGDOM to 1.49,
            PriceStore.CARDHOARDER to 0.12,
        ),
    ),
    PreviewCard(
        id = "preview-3",
        name = "The One Ring",
        setCode = "LTR",
        setName = "Tales of Middle-earth",
        collectorNumber = "246",
        manaCost = "{4}",
        typeLine = "Legendary Artifact",
        oracleText = "Indestructible. When The One Ring enters, if you cast it, you gain protection from everything until your next turn.",
        rarity = CardRarity.MYTHIC,
        layout = CardLayout.NORMAL,
        colorIdentityMask = ManaColor.COLORLESS_MASK,
        frontImageUrl = "https://api.scryfall.com/cards/ltr/246?format=image&version=normal",
        legalities = mapOf(
            MtgFormat.COMMANDER to LegalityStatus.LEGAL,
            MtgFormat.MODERN to LegalityStatus.BANNED,
            MtgFormat.LEGACY to LegalityStatus.LEGAL,
            MtgFormat.VINTAGE to LegalityStatus.LEGAL,
        ),
        pricesByStore = mapOf(
            PriceStore.CARDMARKET to 58.90,
            PriceStore.TCGPLAYER to 67.40,
            PriceStore.CARD_KINGDOM to 74.99,
            PriceStore.CARDHOARDER to 21.50,
        ),
    ),
    PreviewCard(
        id = "preview-4",
        name = "Atraxa, Grand Unifier",
        setCode = "ONE",
        setName = "Phyrexia: All Will Be One",
        collectorNumber = "196",
        manaCost = "{3}{G}{W}{U}{B}",
        typeLine = "Legendary Creature — Phyrexian Angel",
        oracleText = "Flying, vigilance, deathtouch, lifelink. When Atraxa enters, reveal the top ten cards of your library. For each card type, you may put a card of that type from among the revealed cards into your hand.",
        rarity = CardRarity.MYTHIC,
        layout = CardLayout.NORMAL,
        colorIdentityMask = ManaColor.toMask(listOf(ManaColor.WHITE, ManaColor.BLUE, ManaColor.BLACK, ManaColor.GREEN)),
        frontImageUrl = "https://api.scryfall.com/cards/one/196?format=image&version=normal",
        legalities = mapOf(
            MtgFormat.COMMANDER to LegalityStatus.LEGAL,
            MtgFormat.PIONEER to LegalityStatus.LEGAL,
            MtgFormat.MODERN to LegalityStatus.LEGAL,
            MtgFormat.LEGACY to LegalityStatus.LEGAL,
        ),
        pricesByStore = mapOf(
            PriceStore.CARDMARKET to 16.80,
            PriceStore.TCGPLAYER to 19.60,
            PriceStore.CARD_KINGDOM to 22.99,
            PriceStore.CARDHOARDER to 6.80,
        ),
    ),
)
