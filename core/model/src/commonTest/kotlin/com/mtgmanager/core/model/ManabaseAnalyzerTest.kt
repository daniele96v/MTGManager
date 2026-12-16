package com.mtgmanager.core.model

import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ManabaseAnalyzerTest {

    private fun deckCard(
        id: String,
        name: String,
        typeLine: String,
        manaCost: String? = null,
        cmc: Double = 0.0,
        oracleText: String? = null,
        colorsMask: Int = 0,
        colorIdentityMask: Int = colorsMask,
        quantity: Int = 1,
        board: DeckBoard = DeckBoard.MAIN,
    ) = DeckCardView(
        entry = DeckCardRecord(
            id = id,
            deckId = "d1",
            scryfallId = "scry-$id",
            oracleId = "ora-$id",
            board = board,
            quantity = quantity,
        ),
        cardName = name,
        manaCost = manaCost,
        cmc = cmc,
        typeLine = typeLine,
        oracleText = oracleText,
        colorsMask = colorsMask,
        colorIdentityMask = colorIdentityMask,
        setCode = "CMM",
        collectorNumber = "1",
        imageUriSmall = null,
        imageUriNormal = null,
        unitPrice = 1.0,
        priceCurrency = Currency.EUR,
        legalityStatus = LegalityStatus.LEGAL,
        ownedQuantity = 1,
    )

    // =========================================================================
    // HypergeometricMath Exact Verification
    // =========================================================================

    @Test
    fun hypergeometricExactMatchesKnownCommanderLandDropProbabilities() {
        // Elementary exact fraction check: N=10, K=4, n=3, k=2 -> C(4,2)*C(6,1)/C(10,3) = 36/120 = 0.3
        val exactSmall = HypergeometricMath.probabilityExactly(10, 4, 3, 2)
        assertTrue(abs(exactSmall - 0.3) < 1e-12, "Expected 0.3, got $exactSmall")

        // 37 lands in a 99-card Commander library, opening hand of 7:
        // Exact P(X >= 3) = 1 - (C(62,7) + 37*C(62,6) + 666*C(62,5)) / C(99,7) = 0.52468424...
        val p3In7 = HypergeometricMath.probabilityAtLeast(
            populationSize = 99,
            successesInPopulation = 37,
            sampleSize = 7,
            minSuccesses = 3,
        )
        assertTrue(abs(p3In7 - 0.52468424) < 1e-6, "Expected 0.52468424, got $p3In7")

        // Turn 3 on the draw (10 cards seen), 37 lands in 99: exact P(X >= 3) = 0.8003800728...
        val p3In10 = HypergeometricMath.probabilityAtLeast(
            populationSize = 99,
            successesInPopulation = 37,
            sampleSize = HypergeometricMath.cardsSeenByTurn(3, onTheDraw = true),
            minSuccesses = 3,
        )
        assertTrue(abs(p3In10 - 0.8003800728) < 1e-8, "Expected 0.8003800728, got $p3In10")

        // Sum of P(X = k) over all k = 0..7 must equal 1.0
        val totalMass = (0..7).sumOf { k ->
            HypergeometricMath.probabilityExactly(99, 37, 7, k)
        }
        assertTrue(abs(totalMass - 1.0) < 1e-9, "Total probability mass must be 1.0, got $totalMass")
    }

    @Test
    fun minimumSourcesForProbabilityFindsExactThreshold() {
        // To have >= 60% chance of 1 colored source by Turn 2 (9 cards seen in 99),
        // K=10 gives P(X>=1) ≈ 0.625, K=9 gives ≈ 0.584 -> minimum must be 10.
        val minSources = HypergeometricMath.minimumSourcesForProbability(
            populationSize = 99,
            sampleSize = 9,
            minSuccesses = 1,
            targetProbability = 0.60,
        )
        assertEquals(10, minSources)
    }

    // =========================================================================
    // Land Speed Classification Tests
    // =========================================================================

    @Test
    fun classifiesUntappedConditionalAlwaysTappedFetchAndUtilityLandsCorrectly() {
        val active = listOf(ManaColor.WHITE, ManaColor.BLUE, ManaColor.BLACK)

        val island = deckCard("1", "Island", "Basic Land — Island", oracleText = "({T}: Add {U}.)", colorIdentityMask = ManaColor.BLUE.bit)
        val shock = deckCard(
            "2", "Watery Grave", "Land — Island Swamp",
            oracleText = "({T}: Add {U} or {B}.)\nAs Watery Grave enters, you may pay 2 life. If you don't, it enters tapped.",
            colorIdentityMask = ManaColor.BLUE.bit or ManaColor.BLACK.bit,
        )
        val tapland = deckCard(
            "3", "Dimir Guildgate", "Land — Gate",
            oracleText = "Dimir Guildgate enters tapped.\n{T}: Add {U} or {B}.",
            colorIdentityMask = ManaColor.BLUE.bit or ManaColor.BLACK.bit,
        )
        val fetch = deckCard(
            "4", "Polluted Delta", "Land",
            oracleText = "{T}, Pay 1 life, Sacrifice Polluted Delta: Search your library for an Island or Swamp card, put it onto the battlefield, then shuffle.",
        )
        val utility = deckCard(
            "5", "Reliquary Tower", "Land",
            oracleText = "You have no maximum hand size.\n{T}: Add {C}.",
        )

        assertEquals(LandSpeedCategory.UNTAPPED, ManabaseAnalyzer.classifyLand(island, active).category)
        assertEquals(LandSpeedCategory.CONDITIONAL_UNTAPPED, ManabaseAnalyzer.classifyLand(shock, active).category)
        assertEquals(LandSpeedCategory.ALWAYS_TAPPED, ManabaseAnalyzer.classifyLand(tapland, active).category)
        assertEquals(LandSpeedCategory.FETCH_OR_ANY_COLOR, ManabaseAnalyzer.classifyLand(fetch, active).category)
        assertEquals(LandSpeedCategory.UTILITY, ManabaseAnalyzer.classifyLand(utility, active).category)
    }

    // =========================================================================
    // Manabase Quality & On-Time Casting Comparisons
    // =========================================================================

    @Test
    fun fetchAndShockManabaseOutscoresAllTappedManabaseSignificantly() {
        val spells = (1..62).map { i ->
            deckCard(
                id = "sp-$i",
                name = "Esper Spell $i",
                typeLine = "Instant",
                manaCost = when (i % 3) {
                    0 -> "{W}{U}"
                    1 -> "{1}{U}{B}"
                    else -> "{2}{W}{B}"
                },
                cmc = when (i % 3) {
                    0 -> 2.0
                    1 -> 3.0
                    else -> 4.0
                },
                colorsMask = when (i % 3) {
                    0 -> ManaColor.WHITE.bit or ManaColor.BLUE.bit
                    1 -> ManaColor.BLUE.bit or ManaColor.BLACK.bit
                    else -> ManaColor.WHITE.bit or ManaColor.BLACK.bit
                },
            )
        }
        val commander = deckCard(
            id = "cmd",
            name = "Esper Commander",
            typeLine = "Legendary Creature",
            manaCost = "{1}{W}{U}{B}",
            cmc = 4.0,
            colorsMask = ManaColor.WHITE.bit or ManaColor.BLUE.bit or ManaColor.BLACK.bit,
            board = DeckBoard.COMMANDER,
        )

        val fastLands = listOf(
            deckCard("f1", "Command Tower", "Land", oracleText = "{T}: Add one mana of any color in your commander's color identity.", quantity = 10),
            deckCard("f2", "Watery Grave", "Land — Island Swamp", oracleText = "As Watery Grave enters, you may pay 2 life. If you don't, it enters tapped.", colorIdentityMask = ManaColor.BLUE.bit or ManaColor.BLACK.bit, quantity = 9),
            deckCard("f3", "Hallowed Fountain", "Land — Plains Island", oracleText = "As Hallowed Fountain enters, you may pay 2 life. If you don't, it enters tapped.", colorIdentityMask = ManaColor.WHITE.bit or ManaColor.BLUE.bit, quantity = 9),
            deckCard("f4", "Godless Shrine", "Land — Plains Swamp", oracleText = "As Godless Shrine enters, you may pay 2 life. If you don't, it enters tapped.", colorIdentityMask = ManaColor.WHITE.bit or ManaColor.BLACK.bit, quantity = 9),
        )
        val slowTappedLands = listOf(
            deckCard("t1", "Azorius Guildgate", "Land", oracleText = "Azorius Guildgate enters tapped.\n{T}: Add {W} or {U}.", colorIdentityMask = ManaColor.WHITE.bit or ManaColor.BLUE.bit, quantity = 13),
            deckCard("t2", "Dimir Guildgate", "Land", oracleText = "Dimir Guildgate enters tapped.\n{T}: Add {U} or {B}.", colorIdentityMask = ManaColor.BLUE.bit or ManaColor.BLACK.bit, quantity = 12),
            deckCard("t3", "Orzhov Guildgate", "Land", oracleText = "Orzhov Guildgate enters tapped.\n{T}: Add {W} or {B}.", colorIdentityMask = ManaColor.WHITE.bit or ManaColor.BLACK.bit, quantity = 12),
        )

        val fastReport = ManabaseAnalyzer.analyze(listOf(commander) + spells + fastLands)
        val slowReport = ManabaseAnalyzer.analyze(listOf(commander) + spells + slowTappedLands)

        assertEquals(37, fastReport.totalLands)
        assertEquals(37, slowReport.totalLands)
        assertTrue(
            fastReport.landQualityScore > slowReport.landQualityScore + 25,
            "Fast fetch/shock manabase (${fastReport.landQualityScore}) should heavily outscore all-tapped (${slowReport.landQualityScore})",
        )
        assertTrue(
            fastReport.overallManabaseScore > slowReport.overallManabaseScore,
            "Fast manabase overall (${fastReport.overallManabaseScore}) should beat all-tapped (${slowReport.overallManabaseScore})",
        )
    }

    @Test
    fun monocolorCleanManabaseScoresHighWhileGreedyFiveColorFlagsColorScrewRisks() {
        // 1. Clean Mono-Red deck (37 Mountains + 62 low-curve red spells)
        val monoRedDeck = listOf(
            deckCard("cmd-r", "Krenko", "Legendary Creature", "{2}{R}{R}", 4.0, colorsMask = ManaColor.RED.bit, board = DeckBoard.COMMANDER),
            deckCard("mtn", "Mountain", "Basic Land — Mountain", oracleText = "({T}: Add {R}.)", colorIdentityMask = ManaColor.RED.bit, quantity = 37),
        ) + (1..62).map { i ->
            deckCard(
                id = "r-$i",
                name = "Red Spell $i",
                typeLine = "Creature",
                manaCost = if (i % 2 == 0) "{1}{R}" else "{2}{R}",
                cmc = if (i % 2 == 0) 2.0 else 3.0,
                colorsMask = ManaColor.RED.bit,
            )
        }

        // 2. Greedy 5-color deck with only 4 Blue sources trying to cast Cryptic Command ({1}{U}{U}{U}) on T4
        val greedy5cDeck = listOf(
            deckCard(
                "cmd-5c", "Five Color Commander", "Legendary Creature", "{W}{U}{B}{R}{G}", 5.0,
                colorsMask = ManaColor.toMask(ManaColor.entries), board = DeckBoard.COMMANDER,
            ),
            deckCard("p", "Plains", "Basic Land — Plains", colorIdentityMask = ManaColor.WHITE.bit, quantity = 8),
            deckCard("u", "Island", "Basic Land — Island", colorIdentityMask = ManaColor.BLUE.bit, quantity = 4),
            deckCard("b", "Swamp", "Basic Land — Swamp", colorIdentityMask = ManaColor.BLACK.bit, quantity = 8),
            deckCard("r", "Mountain", "Basic Land — Mountain", colorIdentityMask = ManaColor.RED.bit, quantity = 8),
            deckCard("g", "Forest", "Basic Land — Forest", colorIdentityMask = ManaColor.GREEN.bit, quantity = 8),
            deckCard(
                "cryptic", "Cryptic Command", "Instant", "{1}{U}{U}{U}", 4.0,
                colorsMask = ManaColor.BLUE.bit,
            ),
        ) + (1..62).map { i ->
            val col = ManaColor.entries[i % 5]
            deckCard("sp5-$i", "Spell $i", "Sorcery", "{1}{${col.code}}{${col.code}}", 3.0, colorsMask = col.bit)
        }

        val monoReport = ManabaseAnalyzer.analyze(monoRedDeck)
        val greedyReport = ManabaseAnalyzer.analyze(greedy5cDeck)

        assertTrue(monoReport.overallManabaseScore >= 85, "Clean Mono-Red manabase should score >= 85, got ${monoReport.overallManabaseScore}")
        assertEquals(0, monoReport.colorScrewRisks.size)

        assertTrue(greedyReport.colorSupportScore < 65, "Greedy 5c basics-only should have poor color support, got ${greedyReport.colorSupportScore}")
        assertTrue(greedyReport.colorScrewRisks.any { it.card.cardName == "Cryptic Command" }, "Cryptic Command must be flagged as a color-screw risk")
        val crypticRisk = greedyReport.colorScrewRisks.first { it.card.cardName == "Cryptic Command" }
        assertEquals(ManaColor.BLUE, crypticRisk.bottleneckColor)
        assertTrue(crypticRisk.additionalSourcesNeeded >= 10, "Cryptic Command should recommend significant extra Blue sources")
        assertTrue(monoReport.overallManabaseScore > greedyReport.overallManabaseScore + 25)
    }

    @Test
    fun singleCommanderOnlyNewDeckNeverCrashesOnSmallLibrarySize() {
        val singleCommander = listOf(
            deckCard(
                id = "cmd-only",
                name = "Y'shtola, Night's Blessed",
                typeLine = "Legendary Creature — Cat Warlock",
                manaCost = "{1}{W}{U}{B}",
                cmc = 4.0,
                colorsMask = ManaColor.WHITE.bit or ManaColor.BLUE.bit or ManaColor.BLACK.bit,
                board = DeckBoard.COMMANDER,
            ),
        )
        val manabase = ManabaseAnalyzer.analyze(singleCommander)
        assertEquals(1, manabase.librarySize)
        assertEquals(0, manabase.totalLands)
        assertEquals(3, manabase.colorBreakdowns.size)

        val stats = DeckStatsCalculator.calculate(singleCommander, Currency.EUR)
        val roles = DeckRoleAnalyzer.analyze(MtgFormat.COMMANDER, singleCommander)
        val bracket = OfflineCommanderBracketEstimator.estimate(singleCommander)
        val profile = DeckPowerProfileAnalyzer.analyze(
            deckName = "Nuovo Mazzo",
            format = MtgFormat.COMMANDER,
            cards = singleCommander,
            stats = stats,
            roleAnalysis = roles,
            bracketAnalysis = bracket,
        )
        assertEquals(6, profile.radarAxes.size)
        assertTrue(profile.powerLevel in 1.0..10.0)
    }
}
