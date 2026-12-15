package com.mtgmanager.core.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class CommanderSaltAnalyzerTest {

    private fun card(
        id: String,
        name: String,
        typeLine: String = "Sorcery",
        oracleText: String? = null,
        cmc: Double = 3.0,
        price: Double = 2.0,
        board: DeckBoard = DeckBoard.MAIN,
    ) = DeckCardView(
        entry = DeckCardRecord(
            id = id,
            deckId = "d1",
            scryfallId = "scry-$id",
            oracleId = "ora-$id",
            board = board,
            quantity = 1,
        ),
        cardName = name,
        manaCost = "{2}",
        cmc = cmc,
        typeLine = typeLine,
        oracleText = oracleText,
        colorsMask = ManaColor.BLUE.bit,
        colorIdentityMask = ManaColor.BLUE.bit,
        setCode = "CMM",
        collectorNumber = "1",
        imageUriSmall = null,
        imageUriNormal = null,
        unitPrice = price,
        priceCurrency = Currency.EUR,
        legalityStatus = LegalityStatus.LEGAL,
        ownedQuantity = 1,
    )

    @Test
    fun casualFriendlyDeckGetsLowSaltAndSoftAndCuddlyPersonality() {
        val deck = listOf(
            card("cmd", "Ghalta, Primal Hunger", "Legendary Creature", "Trample", cmc = 12.0, board = DeckBoard.COMMANDER),
            card("c1", "Llanowar Elves", "Creature", "{T}: Add {G}.", cmc = 1.0),
            card("c2", "Cultivate", "Sorcery", "Search your library for up to two basic land cards.", cmc = 3.0),
            card("c3", "Rampaging Baloths", "Creature", "Landfall — create a 4/4 green Beast token.", cmc = 6.0),
        )
        val report = CommanderSaltAnalyzer.analyze(deck)
        assertEquals(SaltTier.LOW, report.tier)
        assertEquals("soft_and_cuddly", report.personality.id)
        assertEquals(0.0, report.totalSaltScore)
    }

    @Test
    fun staxAndLandDenialDeckGetsHighSaltAndDetectsLoudestCard() {
        val deck = listOf(
            card("cmd", "Grand Arbiter Augustin IV", "Legendary Creature", board = DeckBoard.COMMANDER),
            card("s1", "Rhystic Study", "Enchantment"),
            card("s2", "Smothering Tithe", "Enchantment"),
            card("s3", "Drannith Magistrate", "Creature"),
            card("s4", "Winter Orb", "Artifact"),
            card("s5", "Stasis", "Enchantment"),
            card("s6", "Armageddon", "Sorcery"),
            card("s7", "Cyclonic Rift", "Instant"),
            card("s8", "Farewell", "Sorcery"),
            card("s9", "Force of Will", "Instant"),
            card("s10", "Fierce Guardianship", "Instant"),
            card("s11", "The One Ring", "Legendary Artifact", price = 95.0),
        )
        val report = CommanderSaltAnalyzer.analyze(deck)
        assertTrue(report.tier == SaltTier.HIGH || report.tier == SaltTier.EXTREME, "Expected HIGH/EXTREME, got ${report.tier}")
        assertNotNull(report.loudestCard)
        assertEquals("Stasis", report.loudestCard?.cardName)
        assertTrue(report.familyBreakdowns.any { it.family == SaltFamily.STAX_TAX })
        assertTrue(report.familyBreakdowns.any { it.family == SaltFamily.LAND_DENIAL })
        assertTrue(report.topSaltyCards.size == 5)
    }

    @Test
    fun nonCuratedCardWithInfectAndTheftOracleStillGetsDetectedOffline() {
        val deck = listOf(
            card("1", "Homebrew Poison Beast", "Creature", "Infect (This creature deals damage to creatures in the form of -1/-1 counters.)"),
            card("2", "Homebrew Mind Snatcher", "Sorcery", "Gain control of target creature an opponent controls."),
        )
        val report = CommanderSaltAnalyzer.analyze(deck)
        assertTrue(report.familyBreakdowns.any { it.family == SaltFamily.INFECT_POISON })
        assertTrue(report.familyBreakdowns.any { it.family == SaltFamily.THEFT_CONTROL })
        assertTrue(report.totalSaltScore > 2.0)
    }
}
