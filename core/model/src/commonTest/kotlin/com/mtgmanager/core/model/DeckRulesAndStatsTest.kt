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
        proxyQty: Int = 0,
    ): DeckCardView = DeckCardView(
        entry = DeckCardRecord(
            id = "dc-$id",
            deckId = "deck-1",
            scryfallId = "scry-$id",
            oracleId = oracleId,
            board = board,
            quantity = qty,
            isProxy = proxyQty > 0,
            proxyQuantity = proxyQty,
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

    @Test
    fun proxiesCountTowardDeckSizeAndCopyLimitsButContributeZeroToValue() {
        val cards = listOf(
            // 2 real + 2 proxy = 4 copies, plus 0 real + 1 proxy = 1 copy -> 5 copies total (violates 4-copy limit)
            sampleCard("1", oracleId = "ora-force", name = "Force of Will", qty = 2, proxyQty = 2, price = 60.0),
            sampleCard("2", oracleId = "ora-force", name = "Force of Will", qty = 0, proxyQty = 1, price = 60.0),
        )
        val stats = DeckStatsCalculator.calculate(cards, Currency.EUR)
        assertEquals(5, stats.mainCount)
        assertEquals(120.0, stats.estimatedValue) // Only 2 real copies valued (2 * 60.0), 3 proxies = 0.0

        val issues = DeckRuleValidator.validate(MtgFormat.LEGACY, cards)
        assertTrue(issues.any { it.code == "COPY_LIMIT" })
    }

    @Test
    fun reconcilerClassifiesAllFourBucketsAndIgnoresProxies() {
        val mainBinder = BinderRecord(id = "b-main", name = "Main", type = BinderType.COLLECTION)
        val otherDeckBinder = BinderRecord(id = "b-other-deck", name = "Other Deck", type = BinderType.DECK_BINDER, linkedDeckId = "deck-2")
        val thisDeckBinder = BinderRecord(id = "b-this-deck", name = "This Deck", type = BinderType.DECK_BINDER, linkedDeckId = "deck-1")

        val deckCards = listOf(
            DeckCardRecord(id = "dc-1", deckId = "deck-1", scryfallId = "scry-a1", oracleId = "ora-a", quantity = 2, proxyQuantity = 1), // 2 real + 1 proxy
            DeckCardRecord(id = "dc-2", deckId = "deck-1", scryfallId = "scry-b1", oracleId = "ora-b", quantity = 2), // 2 real
            DeckCardRecord(id = "dc-3", deckId = "deck-1", scryfallId = "scry-c1", oracleId = "ora-c", quantity = 1), // 1 real missing
        )
        val entries = listOf(
            CollectionEntryRecord(id = "e-1", binderId = "b-this-deck", scryfallId = "scry-a1", oracleId = "ora-a", quantity = 1),
            CollectionEntryRecord(id = "e-2", binderId = "b-main", scryfallId = "scry-a2", oracleId = "ora-a", quantity = 1), // oracle match!
            CollectionEntryRecord(id = "e-3", binderId = "b-other-deck", scryfallId = "scry-b1", oracleId = "ora-b", quantity = 2),
            CollectionEntryRecord(id = "e-4", binderId = "b-main", scryfallId = "scry-c1", oracleId = "ora-c", quantity = 1, isProxy = true), // proxy ignored for real need
        )

        val plan = DeckCollectionReconciler.planBuild(
            deckId = "deck-1",
            deckName = "Test Deck",
            existingDeckBinderId = "b-this-deck",
            deckCards = deckCards,
            allActiveBinders = listOf(mainBinder, otherDeckBinder, thisDeckBinder),
            allActiveEntries = entries,
            cardNamesByScryfall = mapOf("scry-a1" to "Card A", "scry-b1" to "Card B", "scry-c1" to "Card C"),
            cardNamesByOracle = mapOf("ora-a" to "Card A", "ora-b" to "Card B", "ora-c" to "Card C"),
        )

        assertEquals(6, plan.totalRequiredCards) // 2 real + 1 proxy for A, 2 real for B, 1 real for C
        assertEquals(1, plan.alreadyInDeckCount)
        assertEquals(1, plan.fromBindersCount)
        assertEquals(2, plan.fromOtherDecksCount)
        assertEquals(2, plan.missingCount) // 1 missing proxy for A + 1 missing real for C
    }

    @Test
    fun duelCommanderEnforcesBannedAsCommanderVsLegalIn99AndBanlist() {
        val urzaAsCommander = sampleCard(
            id = "u-cmd",
            oracleId = "ora-urza",
            name = "Urza, Lord High Artificer",
            board = DeckBoard.COMMANDER,
            identityMask = ManaColor.BLUE.bit,
            legality = LegalityStatus.RESTRICTED,
        )
        val solRingBanned = sampleCard(
            id = "sol",
            oracleId = "ora-sol",
            name = "Sol Ring",
            board = DeckBoard.MAIN,
            identityMask = 0,
            legality = LegalityStatus.BANNED,
        )
        val islands98 = sampleCard(
            id = "isl",
            oracleId = "ora-island",
            name = "Island",
            board = DeckBoard.MAIN,
            qty = 98,
            typeLine = "Basic Land — Island",
            identityMask = ManaColor.BLUE.bit,
        )
        val issuesInvalid = DeckRuleValidator.validate(
            MtgFormat.DUEL_COMMANDER,
            listOf(urzaAsCommander, solRingBanned, islands98),
        )
        val codes = issuesInvalid.map { it.code }.toSet()
        assertTrue("BANNED_AS_COMMANDER" in codes)
        assertTrue("BANNED" in codes)
        assertTrue("DECK_SIZE" !in codes) // 1 + 1 + 98 = 100

        // Moving Urza to the 99 with a legal Mono-Blue commander and removing Sol Ring makes it 100% valid
        val legalCommander = sampleCard(
            id = "talrand",
            oracleId = "ora-talrand",
            name = "Talrand, Sky Summoner",
            board = DeckBoard.COMMANDER,
            identityMask = ManaColor.BLUE.bit,
            legality = LegalityStatus.LEGAL,
        )
        val urzaIn99 = urzaAsCommander.copy(entry = urzaAsCommander.entry.copy(board = DeckBoard.MAIN))
        val issuesValid = DeckRuleValidator.validate(
            MtgFormat.DUEL_COMMANDER,
            listOf(legalCommander, urzaIn99, islands98),
        )
        assertEquals(emptyList(), issuesValid)
    }
}
