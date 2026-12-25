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
        imageUrl: String? = null,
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
        imageUriSmall = imageUrl,
        imageUriNormal = imageUrl,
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
        assertTrue(cmdState.isOpeningHandPhase)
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
    fun londonMulliganKeepHandAndSerumPowderWork() {
        val initial = PlaytestEngine.newGame(sampleDeck(), MtgFormat.COMMANDER, Random(7))
        val mull1 = PlaytestEngine.mulliganLondon(initial, Random(8))
        assertEquals(1, mull1.mulliganCount)
        assertEquals(1, mull1.pendingBottomCount)
        assertTrue(mull1.isOpeningHandPhase)

        val chosen = mull1.cardsIn(PlayZone.HAND).first()
        val kept = PlaytestEngine.keepOpeningHand(mull1, listOf(chosen.instanceId))
        assertFalse(kept.isOpeningHandPhase)
        assertEquals(0, kept.pendingBottomCount)
        assertEquals(6, kept.handCount)
        assertEquals(7, kept.libraryCount)
        assertEquals(chosen.instanceId, kept.cardsIn(PlayZone.LIBRARY).last().instanceId)

        // Serum Powder exiles hand and draws same size without incrementing mulliganCount
        val powderDeck = listOf(
            cardView("sp", "Serum Powder", "Artifact", DeckBoard.MAIN, 4),
            cardView("p", "Plains", "Basic Land — Plains", DeckBoard.MAIN, 12),
        )
        var powderState = PlaytestEngine.newGame(powderDeck, MtgFormat.MODERN, Random(3))
        // Ensure at least one Serum Powder is in hand
        if (!powderState.hasSerumPowderInHand) {
            val sp = powderState.cardsIn(PlayZone.LIBRARY).first { it.displayName == "Serum Powder" }
            powderState = PlaytestEngine.moveCard(powderState, sp.instanceId, PlayZone.HAND)
        }
        val handCountBefore = powderState.handCount
        val mullBefore = powderState.mulliganCount
        val afterPowder = PlaytestEngine.useSerumPowder(powderState)
        assertEquals(handCountBefore, afterPowder.exileCount)
        assertEquals(handCountBefore, afterPowder.handCount)
        assertEquals(mullBefore, afterPowder.mulliganCount)
    }

    @Test
    fun freeFormPositioningAutoArrangeAndTransformWork() {
        val deck = listOf(
            cardView(
                "dfc",
                "Delver of Secrets // Insectile Aberration",
                "Creature — Human Wizard // Creature — Human Insect",
                DeckBoard.MAIN,
                1,
                imageUrl = "https://cards.scryfall.io/normal/front/1/2/123.jpg",
            ),
            cardView("l", "Island", "Basic Land — Island", DeckBoard.MAIN, 1),
        )
        var state = PlaytestEngine.newGame(deck, MtgFormat.MODERN, Random(1))
        val dfc = state.cardsIn(PlayZone.HAND).first { it.hasBackFace }
        val land = state.cardsIn(PlayZone.HAND).first { it.isLand }

        // Place freely on canvas
        state = PlaytestEngine.moveCardToBattlefieldPosition(state, dfc.instanceId, 0.42f, 0.22f)
        state = PlaytestEngine.moveCardToBattlefieldPosition(state, land.instanceId, 0.65f, 0.72f)
        val placedDfc = state.cards.first { it.instanceId == dfc.instanceId }
        assertEquals(PlayZone.BATTLEFIELD_PERMANENTS, placedDfc.zone)
        assertEquals(0.42f, placedDfc.posX)
        assertEquals(0.22f, placedDfc.posY)
        assertEquals(PlayZone.BATTLEFIELD_LANDS, state.cards.first { it.instanceId == land.instanceId }.zone)

        // Transform DFC -> switches activeDisplayName and /front/ -> /back/ URL
        state = PlaytestEngine.toggleTransform(state, dfc.instanceId)
        val flippedDfc = state.cards.first { it.instanceId == dfc.instanceId }
        assertTrue(flippedDfc.isTransformed)
        assertEquals("Insectile Aberration", flippedDfc.activeDisplayName)
        assertEquals("https://cards.scryfall.io/normal/back/1/2/123.jpg", flippedDfc.activeImageUrl)

        // Auto arrange resets neatly
        state = PlaytestEngine.autoArrangeBattlefield(state)
        assertEquals(0.03f, state.cards.first { it.instanceId == dfc.instanceId }.posX)
        assertEquals(0.03f, state.cards.first { it.instanceId == land.instanceId }.posX)
    }

    @Test
    fun tokensEmblemsMeldAndRemoveWork() {
        var state = PlaytestEngine.newGame(sampleDeck(), MtgFormat.COMMANDER, Random(2))
        state = PlaytestEngine.createToken(state, "Giorno", "1/1", backName = "Notte", backStats = "2/2")
        val token = state.cards.first { it.isToken }
        assertEquals("Giorno", token.activeDisplayName)
        state = PlaytestEngine.toggleTransform(state, token.instanceId)
        assertEquals("Notte", state.cards.first { it.instanceId == token.instanceId }.activeDisplayName)
        assertEquals("2/2", state.cards.first { it.instanceId == token.instanceId }.activeStats)

        state = PlaytestEngine.createEmblem(state, "Teferi", "Quando peschi, esilia un permanente bersaglio.")
        val emblem = state.cards.first { it.isEmblem }
        assertEquals(PlayZone.BATTLEFIELD_PERMANENTS, emblem.zone)

        // Meld consumes component battlefield cards into exile
        state = PlaytestEngine.createMeld(
            state = state,
            name = "Brisela, Voice of Nightmares",
            stats = "9/10",
            effectText = "Flying",
            consumeBattlefieldIds = listOf(token.instanceId),
        )
        assertTrue(state.cards.any { it.isMeld })
        assertEquals(PlayZone.EXILE, state.cards.first { it.instanceId == token.instanceId }.zone)

        // Remove generated emblem
        state = PlaytestEngine.removeGeneratedObject(state, emblem.instanceId)
        assertTrue(state.cards.none { it.instanceId == emblem.instanceId })
    }

    @Test
    fun bulkMoveShuffleIntoLibraryAndPeekBottomWork() {
        val deck = (1..12).map { i -> cardView("c$i", "Card $i", "Artifact", DeckBoard.MAIN, 1) }
        var state = PlaytestEngine.newGame(deck, MtgFormat.MODERN, Random(99))
        val handFirst2 = state.cardsIn(PlayZone.HAND).take(2).map { it.instanceId }

        state = PlaytestEngine.moveCardsBulk(state, handFirst2, PlayZone.GRAVEYARD)
        assertEquals(2, state.graveyardCount)
        assertEquals(5, state.handCount)

        val bottom2 = PlaytestEngine.peekBottomLibrary(state, 2)
        assertEquals(2, bottom2.size)
        assertEquals(state.cardsIn(PlayZone.LIBRARY).last().instanceId, bottom2.first().instanceId)

        val gyCardId = handFirst2.first()
        state = PlaytestEngine.shuffleCardIntoLibrary(state, gyCardId, Random(77))
        assertEquals(1, state.graveyardCount)
        assertEquals(6, state.libraryCount)
        assertEquals(PlayZone.LIBRARY, state.cards.first { it.instanceId == gyCardId }.zone)
    }

    @Test
    fun nextTurnUntapsAndDrawsOne() {
        val deck = listOf(cardView("l", "Island", "Basic Land — Island", DeckBoard.MAIN, 10))
        var state = PlaytestEngine.newGame(deck, MtgFormat.MODERN, Random(5))
        state = PlaytestEngine.keepOpeningHand(state)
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
        val deck = (1..12).map { i -> cardView("c$i", "Card $i", "Artifact", DeckBoard.MAIN, 1) }
        var state = PlaytestEngine.newGame(deck, MtgFormat.MODERN, Random(123))
        val top3 = PlaytestEngine.peekTopLibrary(state, 3)
        assertEquals(3, top3.size)

        state = PlaytestEngine.applyScry(
            state = state,
            keepOnTopIds = listOf(top3[2].instanceId, top3[1].instanceId),
            putOnBottomIds = listOf(top3[0].instanceId),
        )
        val afterScryLib = state.cardsIn(PlayZone.LIBRARY)
        assertEquals(top3[2].instanceId, afterScryLib[0].instanceId)
        assertEquals(top3[1].instanceId, afterScryLib[1].instanceId)
        assertEquals(top3[0].instanceId, afterScryLib.last().instanceId)

        state = PlaytestEngine.mill(state, 2)
        assertEquals(2, state.graveyardCount)
        assertEquals(3, state.libraryCount)

        state = PlaytestEngine.undo(state)
        assertEquals(0, state.graveyardCount)
        assertEquals(5, state.libraryCount)

        state = PlaytestEngine.undo(state)
        val restoredTop3 = PlaytestEngine.peekTopLibrary(state, 3)
        assertEquals(top3.map { it.instanceId }, restoredTop3.map { it.instanceId })

        val handBeforeDiscard = state.handCount
        state = PlaytestEngine.discardRandom(state, Random(4))
        assertEquals(handBeforeDiscard - 1, state.handCount)
        assertEquals(1, state.graveyardCount)

        state = PlaytestEngine.rollDie(state, 20, Random(10))
        assertNotNull(state.lastRollLabel)
        assertTrue(state.lastRollLabel!!.startsWith("d20"))
    }

    @Test
    fun snapBattlefieldPositionDiscretizesAndClampsCleanly() {
        val (sx, sy) = PlaytestEngine.snapBattlefieldPosition(0.32f, 0.51f)
        assertEquals(10f / 32f, sx) // 0.3125f
        assertEquals(8f / 16f, sy) // 0.50f

        val (cx, cy) = PlaytestEngine.snapBattlefieldPosition(-0.2f, 1.4f)
        assertEquals(0f, cx)
        assertEquals(1f, cy)

        val deck = listOf(cardView("a", "Sol Ring", "Artifact", DeckBoard.MAIN, 1))
        var state = PlaytestEngine.newGame(deck, MtgFormat.COMMANDER, Random(5))
        val ring = state.cardsIn(PlayZone.HAND).first()
        state = PlaytestEngine.moveCardToBattlefieldPosition(state, ring.instanceId, 0.32f, 0.19f, snapToGrid = true)
        val placed = state.cards.first { it.instanceId == ring.instanceId }
        assertEquals(10f / 32f, placed.posX)
        assertEquals(3f / 16f, placed.posY)
    }

    @Test
    fun playFromHandAlsoCastsFromCommandZone() {
        var state = PlaytestEngine.newGame(sampleDeck(), MtgFormat.COMMANDER, Random(7))
        val commander = state.cardsIn(PlayZone.COMMAND_ZONE).first()
        assertEquals(1, state.commandZoneCount)

        state = PlaytestEngine.playFromHand(state, commander.instanceId)
        assertEquals(0, state.commandZoneCount)
        assertEquals(
            PlayZone.BATTLEFIELD_PERMANENTS,
            state.cards.first { it.instanceId == commander.instanceId }.zone,
        )
    }
}
