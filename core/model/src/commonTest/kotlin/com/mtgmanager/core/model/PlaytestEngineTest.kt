package com.mtgmanager.core.model

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class PlaytestEngineTest {

    private fun cardView(
        id: String,
        name: String,
        typeLine: String,
        board: DeckBoard = DeckBoard.MAIN,
        qty: Int = 1,
    ): DeckCardView = DeckCardView(
        entry = DeckCardRecord(
            id = "dc-$id",
            deckId = "deck-1",
            scryfallId = "scry-$id",
            oracleId = "oracle-$id",
            board = board,
            quantity = qty,
        ),
        cardName = name,
        manaCost = if (typeLine.contains("Land")) null else "{1}",
        cmc = if (typeLine.contains("Land")) 0.0 else 1.0,
        typeLine = typeLine,
        colorsMask = 0,
        colorIdentityMask = 0,
        setCode = "TST",
        collectorNumber = "1",
        imageUriSmall = null,
        imageUriNormal = null,
        unitPrice = null,
        priceCurrency = Currency.EUR,
        legalityStatus = LegalityStatus.LEGAL,
        ownedQuantity = qty,
    )

    private fun sampleDeck(): List<DeckCardView> = listOf(
        cardView("cmd", "Atraxa, Praetors' Voice", "Legendary Creature — Phyrexian Angel Horror", DeckBoard.COMMANDER, 1),
        cardView("sb", "Rest in Peace", "Enchantment", DeckBoard.SIDEBOARD, 1),
        cardView("comp", "Jegantha, the Wellspring", "Legendary Creature — Elemental Elk", DeckBoard.COMPANION, 1),
        cardView("mb", "Ignored Card", "Sorcery", DeckBoard.MAYBEBOARD, 2),
        cardView("l1", "Plains", "Basic Land — Plains", DeckBoard.MAIN, 5),
        cardView("c1", "Llanowar Elves", "Creature — Elf Druid", DeckBoard.MAIN, 4),
        cardView("i1", "Swords to Plowshares", "Instant", DeckBoard.MAIN, 3),
        cardView("a1", "Sol Ring", "Artifact", DeckBoard.MAIN, 1),
    )

    @Test
    fun newGameExpandsZonesAndSetsStartingLifeByFormat() {
        val cmdState = PlaytestEngine.newGame(sampleDeck(), MtgFormat.COMMANDER, Random(42))
        assertEquals(40, cmdState.life)
        assertEquals(1, cmdState.turn)
        assertEquals(7, cmdState.handCount)
        assertEquals(6, cmdState.libraryCount) // 13 mainboard - 7 drawn
        assertEquals(1, cmdState.commandZoneCount)
        assertEquals(2, cmdState.sideboardCount) // sideboard + companion
        assertTrue(cmdState.cards.none { it.displayName == "Ignored Card" })

        val modernState = PlaytestEngine.newGame(sampleDeck(), MtgFormat.MODERN, Random(42))
        assertEquals(20, modernState.life)

        val brawlState = PlaytestEngine.newGame(sampleDeck(), MtgFormat.BRAWL, Random(42))
        assertEquals(25, brawlState.life)
    }

    @Test
    fun londonMulliganAndEarlyFinishWork() {
        val initial = PlaytestEngine.newGame(sampleDeck(), MtgFormat.COMMANDER, Random(7))
        val mull1 = PlaytestEngine.mulliganLondon(initial, Random(8))
        assertEquals(1, mull1.mulliganCount)
        assertEquals(1, mull1.pendingBottomCount)
        assertEquals(7, mull1.handCount)
        assertEquals(6, mull1.libraryCount)

        val chosen = mull1.cardsIn(PlayZone.HAND).first()
        val afterBottom = PlaytestEngine.putHandCardOnBottomForMulligan(mull1, chosen.instanceId)
        assertEquals(0, afterBottom.pendingBottomCount)
        assertEquals(6, afterBottom.handCount)
        assertEquals(7, afterBottom.libraryCount)
        assertEquals(chosen.instanceId, afterBottom.cardsIn(PlayZone.LIBRARY).last().instanceId)

        val mull2 = PlaytestEngine.mulliganLondon(afterBottom, Random(9))
        assertEquals(2, mull2.mulliganCount)
        assertEquals(2, mull2.pendingBottomCount)
        val keptEarly = PlaytestEngine.finishMulliganEarly(mull2)
        assertEquals(0, keptEarly.pendingBottomCount)
        assertEquals(7, keptEarly.handCount)
    }

    @Test
    fun playFromHandRoutesByTypeAndBattlefieldControlsWork() {
        val deck = listOf(
            cardView("l", "Forest", "Basic Land — Forest", DeckBoard.MAIN, 1),
            cardView("c", "Grizzly Bears", "Creature — Bear", DeckBoard.MAIN, 1),
            cardView("i", "Lightning Bolt", "Instant", DeckBoard.MAIN, 1),
        )
        var state = PlaytestEngine.newGame(deck, MtgFormat.MODERN, Random(1))
        val land = state.cardsIn(PlayZone.HAND).first { it.isLand }
        val creature = state.cardsIn(PlayZone.HAND).first { it.displayName == "Grizzly Bears" }
        val instant = state.cardsIn(PlayZone.HAND).first { it.isInstantOrSorcery }

        state = PlaytestEngine.playFromHand(state, land.instanceId)
        assertEquals(PlayZone.BATTLEFIELD_LANDS, state.cards.first { it.instanceId == land.instanceId }.zone)

        state = PlaytestEngine.playFromHand(state, creature.instanceId)
        assertEquals(PlayZone.BATTLEFIELD_PERMANENTS, state.cards.first { it.instanceId == creature.instanceId }.zone)

        state = PlaytestEngine.playFromHand(state, instant.instanceId, castToGraveyard = true)
        assertEquals(PlayZone.GRAVEYARD, state.cards.first { it.instanceId == instant.instanceId }.zone)

        state = PlaytestEngine.toggleTap(state, creature.instanceId)
        assertTrue(state.cards.first { it.instanceId == creature.instanceId }.isTapped)

        state = PlaytestEngine.adjustCounters(state, creature.instanceId, 2)
        assertEquals(2, state.cards.first { it.instanceId == creature.instanceId }.counters)

        state = PlaytestEngine.toggleFaceDown(state, creature.instanceId)
        assertTrue(state.cards.first { it.instanceId == creature.instanceId }.isFaceDown)

        state = PlaytestEngine.createToken(state, "Soldato", "1/1")
        assertEquals(2, state.cardsIn(PlayZone.BATTLEFIELD_PERMANENTS).size)

        state = PlaytestEngine.cloneCard(state, creature.instanceId)
        assertEquals(3, state.cardsIn(PlayZone.BATTLEFIELD_PERMANENTS).size)
    }

    @Test
    fun nextTurnUntapsAndDrawsOne() {
        val deck = listOf(
            cardView("l", "Island", "Basic Land — Island", DeckBoard.MAIN, 10),
        )
        var state = PlaytestEngine.newGame(deck, MtgFormat.MODERN, Random(5))
        val handCard = state.cardsIn(PlayZone.HAND).first()
        state = PlaytestEngine.playFromHand(state, handCard.instanceId)
        state = PlaytestEngine.toggleTap(state, handCard.instanceId)
        assertTrue(state.cards.first { it.instanceId == handCard.instanceId }.isTapped)

        val handBefore = state.handCount
        val libBefore = state.libraryCount
        state = PlaytestEngine.nextTurn(state)

        assertEquals(2, state.turn)
        assertEquals(handBefore + 1, state.handCount)
        assertEquals(libBefore - 1, state.libraryCount)
        assertFalse(state.cards.first { it.instanceId == handCard.instanceId }.isTapped)
    }

    @Test
    fun scryMillMoveAndUndoWorkDeterministically() {
        val deck = (1..12).map { i ->
            cardView("c$i", "Card $i", "Artifact", DeckBoard.MAIN, 1)
        }
        var state = PlaytestEngine.newGame(deck, MtgFormat.MODERN, Random(123))
        val top3 = PlaytestEngine.peekTopLibrary(state, 3)
        assertEquals(3, top3.size)

        // Put first on bottom, keep third then second on top
        state = PlaytestEngine.applyScry(
            state = state,
            keepOnTopIds = listOf(top3[2].instanceId, top3[1].instanceId),
            putOnBottomIds = listOf(top3[0].instanceId),
        )
        val afterScryLib = state.cardsIn(PlayZone.LIBRARY)
        assertEquals(top3[2].instanceId, afterScryLib[0].instanceId)
        assertEquals(top3[1].instanceId, afterScryLib[1].instanceId)
        assertEquals(top3[0].instanceId, afterScryLib.last().instanceId)

        // Mill 2 -> puts top3[2] and top3[1] in graveyard
        state = PlaytestEngine.mill(state, 2)
        assertEquals(2, state.graveyardCount)
        assertEquals(3, state.libraryCount)

        // Undo mill
        state = PlaytestEngine.undo(state)
        assertEquals(0, state.graveyardCount)
        assertEquals(5, state.libraryCount)

        // Undo scry
        state = PlaytestEngine.undo(state)
        val restoredTop3 = PlaytestEngine.peekTopLibrary(state, 3)
        assertEquals(top3.map { it.instanceId }, restoredTop3.map { it.instanceId })

        // Discard random removes one card from hand to graveyard
        val handBeforeDiscard = state.handCount
        state = PlaytestEngine.discardRandom(state, Random(4))
        assertEquals(handBeforeDiscard - 1, state.handCount)
        assertEquals(1, state.graveyardCount)

        // Dice / coin roll
        state = PlaytestEngine.rollDie(state, 20, Random(10))
        assertNotNull(state.lastRollLabel)
        assertTrue(state.lastRollLabel!!.startsWith("d20"))
    }
}
