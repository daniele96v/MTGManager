package com.mtgmanager.core.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class DeckSynergyAnalyzerTest {

    private fun card(
        id: String,
        name: String,
        typeLine: String,
        cmc: Double = 2.0,
        oracleText: String? = null,
        board: DeckBoard = DeckBoard.MAIN,
        qty: Int = 1,
    ) = DeckCardView(
        entry = DeckCardRecord(
            id = id,
            deckId = "d-syn",
            scryfallId = "scry-$id",
            oracleId = "ora-$id",
            board = board,
            quantity = qty,
        ),
        cardName = name,
        manaCost = null,
        cmc = cmc,
        typeLine = typeLine,
        oracleText = oracleText,
        colorsMask = ManaColor.GREEN.bit or ManaColor.BLUE.bit,
        colorIdentityMask = ManaColor.GREEN.bit or ManaColor.BLUE.bit,
        setCode = "IKO",
        collectorNumber = "1",
        imageUriSmall = null,
        imageUriNormal = null,
        unitPrice = 1.0,
        priceCurrency = Currency.EUR,
        legalityStatus = LegalityStatus.LEGAL,
        ownedQuantity = qty,
    )

    @Test
    fun emptyAndVanillaDecksReturnZeroOrSparseWithoutNaN() {
        val empty = DeckSynergyAnalyzer.analyze(emptyList())
        assertEquals(0.0, empty.totalSynergyScore)
        assertEquals(0, empty.totalEntries)
        assertEquals(SynergyWebShape.SPARSE, empty.webShape)
        assertTrue(!empty.giniCoefficient.isNaN())

        val vanilla = listOf(
            card("f1", "Forest", "Basic Land — Forest", 0.0, "({T}: Add {G}.)", qty = 10),
            card("b1", "Grizzly Bears", "Creature — Bear", 2.0, null),
            card("b2", "Runeclaw Bear", "Creature — Bear", 2.0, ""),
        )
        val vanillaReport = DeckSynergyAnalyzer.analyze(vanilla)
        assertEquals(SynergyWebShape.SPARSE, vanillaReport.webShape)
        assertTrue(!vanillaReport.giniCoefficient.isNaN())
    }

    @Test
    fun kinnanManaDorkAndUntapShellBuildsRichSynergyReport() {
        val deck = listOf(
            card(
                "cmd",
                "Kinnan, Bonder Prodigy",
                "Legendary Creature — Human Druid",
                2.0,
                "Whenever you tap a nonland permanent for mana, add one mana of any type that permanent produced.\n{5}{G}{U}: Look at the top five cards of your library.",
                board = DeckBoard.COMMANDER,
            ),
            card("d1", "Llanowar Elves", "Creature — Elf Druid", 1.0, "{T}: Add {G}."),
            card("d2", "Birds of Paradise", "Creature — Bird", 1.0, "{T}: Add one mana of any color."),
            card("r1", "Sol Ring", "Artifact", 1.0, "{T}: Add {C}{C}."),
            card("r2", "Arcane Signet", "Artifact", 2.0, "{T}: Add one mana of any color in your commander's color identity."),
            card("r3", "Basalt Monolith", "Artifact", 3.0, "{T}: Add {C}{C}{C}.\n{3}: Untap Basalt Monolith."),
            card("u1", "Seedborn Muse", "Creature — Spirit", 5.0, "Untap all permanents you control during each other player's untap step."),
            card("u2", "Freed from the Real", "Enchantment — Aura", 3.0, "{U}: Untap enchanted creature."),
            card("m1", "Nyxbloom Ancient", "Creature — Elemental", 7.0, "If you tap a permanent for mana, it produces three times as much of that mana instead."),
        )
        val report = DeckSynergyAnalyzer.analyze(deck)
        assertTrue(report.totalSynergyScore > 0.0, "Expected positive synergy score")
        assertTrue(report.normalizedScore > 0, "Expected normalized synergy score > 0")
        assertTrue(report.totalEntries >= 4, "Expected multiple synergy entries")
        assertTrue(report.coveragePercent >= 50.0, "Expected high coverage")
        assertTrue(report.giniCoefficient in 0.0..1.0, "Gini must be in [0, 1]")
        assertTrue(report.entryDensityByCategory.getValue(SynergyCategory.TRIGGERS) >= 1)
        assertTrue(report.entryDensityByCategory.getValue(SynergyCategory.REPLACEMENTS) >= 1)
        assertTrue(report.topAnchors.isNotEmpty())
        assertTrue(report.graphNodes.isNotEmpty())
        assertTrue(report.graphEdges.isNotEmpty())
    }

    @Test
    fun aristocratsShellFormsMeshWithTriggersAndEnablers() {
        val deck = listOf(
            card("cmd", "Teysa Karlov", "Legendary Creature — Human Advisor", 4.0, "If a creature dying causes a triggered ability of a permanent you control to trigger, that ability triggers an additional time.", board = DeckBoard.COMMANDER),
            card("a1", "Blood Artist", "Creature — Vampire", 2.0, "Whenever Blood Artist or another creature dies, target player loses 1 life and you gain 1 life."),
            card("a2", "Zulaport Cutthroat", "Creature — Human Rogue Ally", 2.0, "Whenever Zulaport Cutthroat or another creature you control dies, each opponent loses 1 life and you gain 1 life."),
            card("s1", "Viscera Seer", "Creature — Vampire Wizard", 1.0, "Sacrifice a creature: Scry 1."),
            card("s2", "Ashnod's Altar", "Artifact", 3.0, "Sacrifice a creature: Add {C}{C}."),
            card("t1", "Bitterblossom", "Kindred Enchantment — Faerie", 2.0, "At the beginning of your upkeep, you lose 1 life and create a 1/1 black Faerie Rogue creature token with flying."),
            card("t2", "Ophiomancer", "Creature — Human Shaman", 3.0, "At the beginning of each upkeep, if you control no Snakes, create a 1/1 black Snake creature token with deathtouch."),
            card("d1", "Mondrak, Glory Dominus", "Legendary Creature — Phyrexian Horror", 4.0, "If one or more tokens would be created under your control, twice that many of those tokens are created instead."),
        )
        val report = DeckSynergyAnalyzer.analyze(deck)
        assertTrue(report.totalEntries >= 5)
        assertTrue(report.totalSupporterLinks > 0)
        assertTrue(report.totalEnablerLinks > 0)
        assertTrue(report.topHubs.isNotEmpty())
        assertTrue(report.scoreComposition.enablersPct > 0.0)
    }
}
