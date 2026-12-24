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
    fun `official game changers total exactly 59 cards across all 5 pillars`() {
        assertEquals(59, CommanderBracketKnowledge.OFFICIAL_GAME_CHANGERS.size)
        assertEquals(12, CommanderBracketKnowledge.PERMANENT_FAST_MANA_CARDS.size)
        assertEquals(4, CommanderBracketKnowledge.GAME_CHANGER_COMBO_PIECES.size)
        assertEquals(15, CommanderBracketKnowledge.GAME_CHANGER_TUTORS.size)
        assertEquals(11, CommanderBracketKnowledge.GAME_CHANGER_RESOURCE_ADVANTAGE.size)
        assertEquals(17, CommanderBracketKnowledge.GAME_CHANGER_DISRUPTION.size)
    }

    @Test
    fun `casual deck with zero game changers estimates Battlecruiser bracket 2`() {
        val deck = listOf(
            fakeCard("Ghalta, Primal Hunger", DeckBoard.COMMANDER),
            fakeCard("Sol Ring"),
            fakeCard("Llanowar Elves"),
            fakeCard("Cultivate"),
        )
        val result = OfflineCommanderBracketEstimator.estimate(deck)
        assertEquals(CommanderBracket.BATTLECRUISER, result.calculatedBracket)
        assertTrue(result.gameChangers.isEmpty())
        assertTrue(result.permanentFastMana.isEmpty())
    }

    @Test
    fun `two non-fast-mana game changers place deck in Clash bracket 3`() {
        val deck = listOf(
            fakeCard("Atraxa, Praetors' Voice", DeckBoard.COMMANDER),
            fakeCard("Rhystic Study"),
            fakeCard("Smothering Tithe"),
        )
        val result = OfflineCommanderBracketEstimator.estimate(deck)
        assertEquals(CommanderBracket.CLASH, result.calculatedBracket)
        assertEquals(listOf("Rhystic Study", "Smothering Tithe"), result.gameChangers)
    }

    @Test
    fun `single permanent fast mana card pushes deck from Clash B3 into High-Power B4`() {
        val deck = listOf(
            fakeCard("Atraxa, Praetors' Voice", DeckBoard.COMMANDER),
            fakeCard("Ancient Tomb"),
        )
        val result = OfflineCommanderBracketEstimator.estimate(deck)
        assertEquals(CommanderBracket.HIGH_POWER, result.calculatedBracket)
        assertEquals(listOf("Ancient Tomb"), result.permanentFastMana)
    }

    @Test
    fun `four to six game changers with max 3 fast mana stay in High-Power bracket 4`() {
        val deck = listOf(
            fakeCard("Atraxa, Praetors' Voice", DeckBoard.COMMANDER),
            fakeCard("Rhystic Study"),
            fakeCard("Smothering Tithe"),
            fakeCard("Cyclonic Rift"),
            fakeCard("Demonic Tutor"),
            fakeCard("Ancient Tomb"),
            fakeCard("Chrome Mox"),
        )
        val result = OfflineCommanderBracketEstimator.estimate(deck)
        assertEquals(CommanderBracket.HIGH_POWER, result.calculatedBracket)
        assertEquals(6, result.gameChangers.size)
        assertEquals(2, result.permanentFastMana.size)
    }

    @Test
    fun `seven game changers push deck into Unlimited bracket 5`() {
        val deck = listOf(
            fakeCard("Atraxa, Praetors' Voice", DeckBoard.COMMANDER),
            fakeCard("Rhystic Study"),
            fakeCard("Smothering Tithe"),
            fakeCard("Cyclonic Rift"),
            fakeCard("Demonic Tutor"),
            fakeCard("Vampiric Tutor"),
            fakeCard("Force of Will"),
            fakeCard("The One Ring"),
        )
        val result = OfflineCommanderBracketEstimator.estimate(deck)
        assertEquals(CommanderBracket.UNLIMITED, result.calculatedBracket)
        assertEquals(7, result.gameChangers.size)
    }

    @Test
    fun `four permanent fast mana cards push deck into Unlimited bracket 5`() {
        val deck = listOf(
            fakeCard("Atraxa, Praetors' Voice", DeckBoard.COMMANDER),
            fakeCard("Ancient Tomb"),
            fakeCard("Chrome Mox"),
            fakeCard("Mox Opal"),
            fakeCard("Mana Vault"),
        )
        val result = OfflineCommanderBracketEstimator.estimate(deck)
        assertEquals(CommanderBracket.UNLIMITED, result.calculatedBracket)
        assertEquals(4, result.permanentFastMana.size)
    }

    @Test
    fun `mass land denial pushes deck directly into Unlimited bracket 5`() {
        val deck = listOf(
            fakeCard("Kaalia of the Vast", DeckBoard.COMMANDER),
            fakeCard("Armageddon"),
        )
        val result = OfflineCommanderBracketEstimator.estimate(deck)
        assertEquals(CommanderBracket.UNLIMITED, result.calculatedBracket)
        assertEquals(listOf("Armageddon"), result.massLandDenial)
    }

    @Test
    fun `any two card combo even late-game pushes deck into High-Power bracket 4`() {
        val deck = listOf(
            fakeCard("Vito, Thorn of the Dusk Rose", DeckBoard.COMMANDER),
            fakeCard("Exquisite Blood"),
            fakeCard("Sanguine Bond"),
        )
        val result = OfflineCommanderBracketEstimator.estimate(deck)
        assertEquals(CommanderBracket.HIGH_POWER, result.calculatedBracket)
        assertTrue(result.twoCardCombos.isNotEmpty())
    }

    @Test
    fun `dec 2026 unbans Griselbrand and Sylvan Primordial are tracked as game changers`() {
        assertTrue(CommanderBracketKnowledge.isGameChanger("Griselbrand"))
        assertTrue(CommanderBracketKnowledge.isGameChanger("Sylvan Primordial"))
        assertTrue(CommanderBracketKnowledge.isGameChanger("Entomb"))
        assertTrue(CommanderBracketKnowledge.isGameChanger("Displacer Kitten"))
        assertTrue(CommanderBracketKnowledge.isPermanentFastMana("Mox Opal"))
        assertTrue(CommanderBracketKnowledge.isPermanentFastMana("Mox Amber"))
        assertTrue(CommanderBracketKnowledge.isPermanentFastMana("Gemstone Caverns"))
        assertFalse(CommanderBracketKnowledge.isGameChanger("Consecrated Sphinx"))
        assertFalse(CommanderBracketKnowledge.isGameChanger("Sol Ring"))
    }

    @Test
    fun `vorinclex is not MLD or game changer while gilt-leaf archdruid is MLD`() {
        assertFalse(CommanderBracketKnowledge.isMassLandDenial("Vorinclex, Voice of Hunger"))
        assertFalse(CommanderBracketKnowledge.isGameChanger("Vorinclex, Voice of Hunger"))
        assertTrue(CommanderBracketKnowledge.isMassLandDenial("Gilt-Leaf Archdruid"))

        val vorinclexDeck = listOf(
            fakeCard("Teval, the Balanced Scale", DeckBoard.COMMANDER),
            fakeCard("Vorinclex, Voice of Hunger"),
        )
        assertEquals(
            CommanderBracket.BATTLECRUISER,
            OfflineCommanderBracketEstimator.estimate(vorinclexDeck).calculatedBracket,
        )

        val archdruidDeck = listOf(
            fakeCard("Teval, the Balanced Scale", DeckBoard.COMMANDER),
            fakeCard("Gilt-Leaf Archdruid"),
        )
        val archdruidResult = OfflineCommanderBracketEstimator.estimate(archdruidDeck)
        assertEquals(CommanderBracket.UNLIMITED, archdruidResult.calculatedBracket)
        assertEquals(listOf("Gilt-Leaf Archdruid"), archdruidResult.massLandDenial)
    }

    @Test
    fun `mld and extra turn combos elevate bracket appropriately`() {
        assertEquals(
            CommanderBracket.UNLIMITED,
            OfflineCommanderBracketEstimator.evaluateBracketDec2026(
                gameChangers = emptyList(),
                permanentFastMana = emptyList(),
                massLandDenial = emptyList(),
                extraTurns = emptyList(),
                twoCardCombos = emptyList(),
                nonlandTutors = emptyList(),
                spellbookBracketTag = "C",
                hasMldCombo = true,
            ),
        )
        assertEquals(
            CommanderBracket.HIGH_POWER,
            OfflineCommanderBracketEstimator.evaluateBracketDec2026(
                gameChangers = emptyList(),
                permanentFastMana = emptyList(),
                massLandDenial = emptyList(),
                extraTurns = emptyList(),
                twoCardCombos = emptyList(),
                nonlandTutors = emptyList(),
                spellbookBracketTag = "P",
                hasExtraTurnCombo = true,
            ),
        )
    }
}
