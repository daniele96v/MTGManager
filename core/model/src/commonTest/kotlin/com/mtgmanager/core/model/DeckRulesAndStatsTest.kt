package com.mtgmanager.core.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class DeckRulesAndStatsTest {

    private fun sampleCard(
        id: String,
        oracleId: String = "ora-$id",
        name: String,
        board: DeckBoard = DeckBoard.MAIN,
        qty: Int = 1,
        manaCost: String? = "{1}{U}",
        cmc: Double = 2.0,
        typeLine: String = "Instant",
        identityMask: Int = ManaColor.BLUE.bit,
        legality: LegalityStatus = LegalityStatus.LEGAL,
        price: Double = 1.0,
    ): DeckCardView = DeckCardView(
        entry = DeckCardRecord(
            id = "dc-$id",
            deckId = "deck-1",
            scryfallId = "scry-$id",
            oracleId = oracleId,
            board = board,
            quantity = qty,
        ),
        cardName = name,
        manaCost = manaCost,
        cmc = cmc,
        typeLine = typeLine,
        colorsMask = identityMask,
        colorIdentityMask = identityMask,
        setCode = "TST",
        collectorNumber = "1",
        imageUriSmall = null,
        imageUriNormal = null,
        unitPrice = price,
        priceCurrency = Currency.EUR,
        legalityStatus = legality,
        ownedQuantity = 0,
    )

    @Test
    fun commanderValidatorDetectsColorIdentityAndSingletonViolations() {
        val commander = sampleCard(
            id = "cmd",
            name = "Talrand, Sky Summoner",
            board = DeckBoard.COMMANDER,
            manaCost = "{2}{U}{U}",
            cmc = 4.0,
            typeLine = "Legendary Creature — Merfolk Wizard",
            identityMask = ManaColor.BLUE.bit,
        )
        val offColorBolt = sampleCard(
            id = "bolt",
            name = "Lightning Bolt",
            manaCost = "{R}",
            cmc = 1.0,
            identityMask = ManaColor.RED.bit,
        )
        val duplicateCounterspell = sampleCard(
            id = "cs",
            name = "Counterspell",
            qty = 2,
            manaCost = "{U}{U}",
            cmc = 2.0,
            identityMask = ManaColor.BLUE.bit,
        )
        val islands = sampleCard(
            id = "island",
            name = "Island",
            qty = 96,
            manaCost = null,
            cmc = 0.0,
            typeLine = "Basic Land — Island",
            identityMask = ManaColor.BLUE.bit,
        )

        val issues = DeckRuleValidator.validate(
            MtgFormat.COMMANDER,
            listOf(commander, offColorBolt, duplicateCounterspell, islands),
        )
        val codes = issues.map { it.code }.toSet()
        assertTrue("COLOR_IDENTITY" in codes)
        assertTrue("COPY_LIMIT" in codes)
        assertTrue("DECK_SIZE" !in codes) // 1 + 1 + 2 + 96 = 100
    }

    @Test
    fun statsCalculatorComputesCurvePipsSourcesAndAverageCmc() {
        val cards = listOf(
            sampleCard("1", name = "Opt", qty = 4, manaCost = "{U}", cmc = 1.0, typeLine = "Instant", identityMask = ManaColor.BLUE.bit, price = 0.5),
            sampleCard("2", name = "Counterspell", qty = 4, manaCost = "{U}{U}", cmc = 2.0, typeLine = "Instant", identityMask = ManaColor.BLUE.bit, price = 1.5),
            sampleCard("3", name = "Island", qty = 20, manaCost = null, cmc = 0.0, typeLine = "Basic Land — Island", identityMask = ManaColor.BLUE.bit, price = 0.1),
        )
        val stats = DeckStatsCalculator.calculate(cards, Currency.EUR)
        assertEquals(28, stats.mainCount)
        assertEquals(20, stats.landCount)
        assertEquals(8, stats.nonLandCount)
        assertEquals(1.5, stats.averageCmc)
        assertEquals(4, stats.manaCurve[1])
        assertEquals(4, stats.manaCurve[2])
        assertEquals(12, stats.colorPipCounts[ManaColor.BLUE]) // 4*1 + 4*2
        assertEquals(20, stats.manaSourceCounts[ManaColor.BLUE])
        assertEquals(10.0, stats.estimatedValue) // 4*0.5 + 4*1.5 + 20*0.1
    }
}
