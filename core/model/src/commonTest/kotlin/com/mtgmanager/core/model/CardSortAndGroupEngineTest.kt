package com.mtgmanager.core.model

import kotlin.test.Test
import kotlin.test.assertEquals

class CardSortAndGroupEngineTest {

    private fun entry(
        id: String,
        name: String,
        cmc: Double = 2.0,
        colorsMask: Int = 0,
        typeLine: String = "Creature",
        rarity: CardRarity = CardRarity.RARE,
        price: Double? = 5.0,
        setCode: String = "LTR",
        collectorNumber: String = "10",
        qty: Int = 1,
        createdAt: Long = 100L,
        updatedAt: Long = 100L,
    ) = CollectionEntryView(
        entry = CollectionEntryRecord(
            id = id,
            binderId = "b1",
            scryfallId = "scry-$id",
            oracleId = "ora-$id",
            quantity = qty,
            createdAt = createdAt,
            updatedAt = updatedAt,
        ),
        cardName = name,
        setCode = setCode,
        setName = setCode,
        collectorNumber = collectorNumber,
        typeLine = typeLine,
        manaCost = "{2}",
        cmc = cmc,
        colorsMask = colorsMask,
        colorIdentityMask = colorsMask,
        rarity = rarity,
        imageUriSmall = null,
        imageUriNormal = null,
        unitPrice = price,
        priceCurrency = Currency.EUR,
    )

    @Test
    fun `updating quantity and updatedAt does not jump card to first position when sorted by date added`() {
        val c1 = entry(id = "e1", name = "Arwen", createdAt = 300L, updatedAt = 300L)
        val c2 = entry(id = "e2", name = "Six", createdAt = 200L, updatedAt = 9999L, qty = 3)
        val c3 = entry(id = "e3", name = "The One Ring", createdAt = 100L, updatedAt = 100L)

        val sorted = CardSortAndGroupEngine.sortCollectionEntries(
            entries = listOf(c1, c2, c3),
            sortBy = CardSortOption.DATE_ADDED,
            ascending = false,
        )
        assertEquals(listOf("Arwen", "Six", "The One Ring"), sorted.map { it.cardName })
    }

    @Test
    fun `sorts colors in canonical WUBRG then multicolor then colorless then land order`() {
        val cards = listOf(
            entry(id = "l", name = "Forest", typeLine = "Basic Land — Forest", colorsMask = 0),
            entry(id = "c", name = "Sol Ring", typeLine = "Artifact", colorsMask = 0),
            entry(id = "m", name = "Atraxa", typeLine = "Legendary Creature", colorsMask = ManaColor.WHITE.bit or ManaColor.BLUE.bit),
            entry(id = "g", name = "Llanowar Elves", colorsMask = ManaColor.GREEN.bit),
            entry(id = "r", name = "Lightning Bolt", colorsMask = ManaColor.RED.bit),
            entry(id = "b", name = "Dark Ritual", colorsMask = ManaColor.BLACK.bit),
            entry(id = "u", name = "Counterspell", colorsMask = ManaColor.BLUE.bit),
            entry(id = "w", name = "Swords to Plowshares", colorsMask = ManaColor.WHITE.bit),
        )
        val sorted = CardSortAndGroupEngine.sortCollectionEntries(cards, CardSortOption.COLOR, ascending = true)
        assertEquals(
            listOf("Swords to Plowshares", "Counterspell", "Dark Ritual", "Lightning Bolt", "Llanowar Elves", "Atraxa", "Sol Ring", "Forest"),
            sorted.map { it.cardName },
        )
    }

    @Test
    fun `sorts set and collector number numerically so 2 comes before 10`() {
        val cards = listOf(
            entry(id = "a", name = "Card 10", setCode = "CMM", collectorNumber = "10"),
            entry(id = "b", name = "Card 2", setCode = "CMM", collectorNumber = "2"),
            entry(id = "c", name = "Card 100", setCode = "CMM", collectorNumber = "100"),
        )
        val sorted = CardSortAndGroupEngine.sortCollectionEntries(cards, CardSortOption.SET_AND_NUMBER, ascending = true)
        assertEquals(listOf("Card 2", "Card 10", "Card 100"), sorted.map { it.cardName })
    }

    @Test
    fun `groups collection entries by rarity and sorts by price descending`() {
        val cards = listOf(
            entry(id = "a", name = "Cheap Rare", rarity = CardRarity.RARE, price = 1.0),
            entry(id = "b", name = "Expensive Mythic", rarity = CardRarity.MYTHIC, price = 100.0),
            entry(id = "c", name = "Pricy Rare", rarity = CardRarity.RARE, price = 25.0),
        )
        val grouped = CardSortAndGroupEngine.groupAndSortCollectionEntries(
            entries = cards,
            groupBy = CollectionGroupBy.RARITY,
            sortBy = CardSortOption.PRICE,
            ascending = false,
        )
        assertEquals(listOf("Mitica", "Rara"), grouped.map { it.first })
        assertEquals(listOf("Pricy Rare", "Cheap Rare"), grouped[1].second.map { it.cardName })
    }

    @Test
    fun `classifies artifact lands and enchantment lands as lands while keeping spell-land MDFCs by front face`() {
        assertEquals("Terre", CardSortAndGroupEngine.primaryTypeLabel("Artifact Land", ResolvedAppLanguage.IT))
        assertEquals("Lands", CardSortAndGroupEngine.primaryTypeLabel("Enchantment Land — Urza's Saga", ResolvedAppLanguage.EN))
        assertEquals(7, CardSortAndGroupEngine.primaryTypeRank("Artifact Land"))
        assertEquals("Stregonerie", CardSortAndGroupEngine.primaryTypeLabel("Sorcery // Land", ResolvedAppLanguage.IT))

        val artifactLand = DeckCardView(
            entry = DeckCardRecord(id = "al1", deckId = "d1", scryfallId = "s1", oracleId = "o1", quantity = 4),
            cardName = "Darksteel Citadel",
            manaCost = null,
            cmc = 0.0,
            typeLine = "Artifact Land",
            oracleText = "Indestructible. {T}: Add {C}.",
            colorsMask = 0,
            colorIdentityMask = 0,
            setCode = "DST",
            collectorNumber = "164",
            imageUriSmall = null,
            imageUriNormal = null,
            unitPrice = 1.0,
            priceCurrency = Currency.EUR,
            legalityStatus = LegalityStatus.LEGAL,
            ownedQuantity = 4,
        )
        val stats = DeckStatsCalculator.calculate(listOf(artifactLand), Currency.EUR)
        assertEquals(4, stats.landCount)
        assertEquals(4, stats.typeBreakdown["Land"])
        assertEquals(null, stats.typeBreakdown["Artifact"])

        val roles = DeckRoleAnalyzer.analyze(MtgFormat.PAUPER, listOf(artifactLand))
        assertEquals(4, roles.typeCounts["Land"])
        assertEquals(0, roles.typeCounts["Artifact"])
    }
}
