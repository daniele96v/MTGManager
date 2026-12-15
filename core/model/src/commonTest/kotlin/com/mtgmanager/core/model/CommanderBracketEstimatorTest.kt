package com.mtgmanager.core.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class CommanderBracketEstimatorTest {

    private fun fakeCard(
        name: String,
        board: DeckBoard = DeckBoard.MAIN,
        legality: LegalityStatus = LegalityStatus.LEGAL,
    ): DeckCardView = DeckCardView(
        entry = DeckCardRecord(
            id = "dc-$name",
            deckId = "deck-1",
            scryfallId = "scry-$name",
            oracleId = "ora-$name",
            board = board,
            quantity = 1,
        ),
        cardName = name,
        manaCost = "{1}",
        cmc = 1.0,
        typeLine = "Instant",
        colorsMask = 0,
        colorIdentityMask = 0,
        setCode = "CMM",
        collectorNumber = "1",
        imageUriSmall = null,
        imageUriNormal = null,
        unitPrice = 1.0,
        priceCurrency = Currency.EUR,
        legalityStatus = legality,
        ownedQuantity = 1,
    )

    @Test
    fun `casual deck with zero game changers estimates Core bracket 2`() {
        val deck = listOf(
            fakeCard("Ghalta, Primal Hunger", DeckBoard.COMMANDER),
            fakeCard("Sol Ring"),
            fakeCard("Llanowar Elves"),
            fakeCard("Cultivate"),
        )
        val result = OfflineCommanderBracketEstimator.estimate(deck)
        assertEquals(CommanderBracket.CORE, result.calculatedBracket)
        assertTrue(result.gameChangers.isEmpty())
        assertTrue(result.includedCombos.isEmpty())
    }

    @Test
    fun `two game changers elevate deck to Upgraded bracket 3`() {
        val deck = listOf(
            fakeCard("Atraxa, Praetors' Voice", DeckBoard.COMMANDER),
            fakeCard("Rhystic Study"),
            fakeCard("Smothering Tithe"),
        )
        val result = OfflineCommanderBracketEstimator.estimate(deck)
        assertEquals(CommanderBracket.UPGRADED, result.calculatedBracket)
        assertEquals(listOf("Rhystic Study", "Smothering Tithe"), result.gameChangers)
    }

    @Test
    fun `four game changers elevate deck to Optimized bracket 4`() {
        val deck = listOf(
            fakeCard("Atraxa, Praetors' Voice", DeckBoard.COMMANDER),
            fakeCard("Rhystic Study"),
            fakeCard("Smothering Tithe"),
            fakeCard("Cyclonic Rift"),
            fakeCard("Demonic Tutor"),
        )
        val result = OfflineCommanderBracketEstimator.estimate(deck)
        assertEquals(CommanderBracket.OPTIMIZED, result.calculatedBracket)
        assertEquals(4, result.gameChangers.size)
        assertEquals(listOf("Demonic Tutor"), result.nonlandTutors)
    }

    @Test
    fun `mass land denial elevates deck to Optimized bracket 4`() {
        val deck = listOf(
            fakeCard("Kaalia of the Vast", DeckBoard.COMMANDER),
            fakeCard("Armageddon"),
        )
        val result = OfflineCommanderBracketEstimator.estimate(deck)
        assertEquals(CommanderBracket.OPTIMIZED, result.calculatedBracket)
        assertEquals(listOf("Armageddon"), result.massLandDenial)
    }

    @Test
    fun `offline estimator detects iconic two card combos and almost included`() {
        val deck = listOf(
            fakeCard("Y'shtola, Night's Blessed", DeckBoard.COMMANDER),
            fakeCard("Thassa's Oracle"),
            fakeCard("Demonic Consultation"),
            fakeCard("Exquisite Blood"),
        )
        val result = OfflineCommanderBracketEstimator.estimate(deck)
        assertEquals(CommanderBracket.OPTIMIZED, result.calculatedBracket)
        assertEquals(1, result.includedCombos.size)
        assertTrue(result.includedCombos.first().isTwoCard)
        assertTrue(result.almostIncludedCombos.any { "Sanguine Bond" in it.missingCardNames })
    }

    @Test
    fun `spellbook bracket tags map accurately to WotC brackets`() {
        assertEquals(CommanderBracket.EXHIBITION, CommanderBracket.fromSpellbookTag("E"))
        assertEquals(CommanderBracket.CORE, CommanderBracket.fromSpellbookTag("C"))
        assertEquals(CommanderBracket.CORE, CommanderBracket.fromSpellbookTag("O"))
        assertEquals(CommanderBracket.UPGRADED, CommanderBracket.fromSpellbookTag("P"))
        assertEquals(CommanderBracket.UPGRADED, CommanderBracket.fromSpellbookTag("S"))
        assertEquals(CommanderBracket.OPTIMIZED, CommanderBracket.fromSpellbookTag("R"))
        assertEquals(CommanderBracket.OPTIMIZED, CommanderBracket.fromSpellbookTag("B"))
    }

    @Test
    fun `game changer helper matches both full DFC name and front face`() {
        assertTrue(CommanderBracketKnowledge.isGameChanger("Tergrid, God of Fright // Tergrid's Lantern"))
        assertTrue(CommanderBracketKnowledge.isGameChanger("Tergrid, God of Fright"))
        assertTrue(CommanderBracketKnowledge.isGameChanger("Rhystic Study"))
        assertFalse(CommanderBracketKnowledge.isGameChanger("Sol Ring"))
    }
}
