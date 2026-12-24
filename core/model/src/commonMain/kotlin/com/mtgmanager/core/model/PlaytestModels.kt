package com.mtgmanager.core.model

import kotlin.random.Random

/**
 * Zones available in the Cockatrice-style sandbox playtest simulator.
 */
enum class PlayZone {
    LIBRARY,
    HAND,
    BATTLEFIELD_PERMANENTS,
    BATTLEFIELD_LANDS,
    GRAVEYARD,
    EXILE,
    COMMAND_ZONE,
    SIDEBOARD,
}

/**
 * Single card or custom token instance inside a playtest session.
 */
data class PlayCardInstance(
    val instanceId: Int,
    val card: DeckCardView?,
    val customTokenName: String? = null,
    val customTokenStats: String? = null,
    val zone: PlayZone,
    val isTapped: Boolean = false,
    val isFaceDown: Boolean = false,
    val counters: Int = 0,
) {
    val displayName: String
        get() = customTokenName ?: card?.cardName ?: "Token"

    val isToken: Boolean
        get() = card == null || customTokenName != null

    val isLand: Boolean
        get() = card?.isLand == true

    val isInstantOrSorcery: Boolean
        get() {
            val frontType = card?.typeLine?.substringBefore(" // ").orEmpty()
            return frontType.contains("Instant", ignoreCase = true) ||
                frontType.contains("Sorcery", ignoreCase = true)
        }

    val isOnBattlefield: Boolean
        get() = zone == PlayZone.BATTLEFIELD_PERMANENTS || zone == PlayZone.BATTLEFIELD_LANDS

    val isFromCommanderBoard: Boolean
        get() = card?.entry?.board == DeckBoard.COMMANDER
}

/**
 * Lightweight immutable snapshot used for undo history in the playtest sandbox.
 */
data class PlaytestSnapshot(
    val turn: Int,
    val life: Int,
    val poison: Int,
    val commanderTax: Int,
    val mulliganCount: Int,
    val pendingBottomCount: Int,
    val cards: List<PlayCardInstance>,
    val nextInstanceId: Int,
)

/**
 * Complete state of a single-player Cockatrice-style playtest game.
 *
 * The relative order of instances with `zone == PlayZone.LIBRARY` inside [cards]
 * defines library order: the first matching element is the top of the library,
 * and the last matching element is the bottom.
 */
data class PlaytestState(
    val deckFormat: MtgFormat,
    val turn: Int = 1,
    val life: Int,
    val poison: Int = 0,
    val commanderTax: Int = 0,
    val mulliganCount: Int = 0,
    val pendingBottomCount: Int = 0,
    val cards: List<PlayCardInstance>,
    val nextInstanceId: Int,
    val lastRollLabel: String? = null,
    val undoStack: List<PlaytestSnapshot> = emptyList(),
) {
    fun cardsIn(zone: PlayZone): List<PlayCardInstance> =
        cards.filter { it.zone == zone }

    val libraryCount: Int
        get() = cards.count { it.zone == PlayZone.LIBRARY }

    val handCount: Int
        get() = cards.count { it.zone == PlayZone.HAND }

    val graveyardCount: Int
        get() = cards.count { it.zone == PlayZone.GRAVEYARD }

    val exileCount: Int
        get() = cards.count { it.zone == PlayZone.EXILE }

    val commandZoneCount: Int
        get() = cards.count { it.zone == PlayZone.COMMAND_ZONE }

    val sideboardCount: Int
        get() = cards.count { it.zone == PlayZone.SIDEBOARD }

    val canUndo: Boolean
        get() = undoStack.isNotEmpty()
}

/**
 * Pure state-transition engine for the sandbox deck playtest simulator.
 * No MTG rules engine is enforced — every action is explicit and reversible via [undo].
 */
object PlaytestEngine {
    private const val MAX_UNDO_STACK = 40
    private const val OPENING_HAND_SIZE = 7
    private const val MAX_MULLIGANS = 6

    fun startingLifeFor(format: MtgFormat): Int = when (format) {
        MtgFormat.COMMANDER -> 40
        MtgFormat.BRAWL -> 25
        MtgFormat.DUEL_COMMANDER -> 20
        else -> 20
    }

    fun newGame(
        deckCards: List<DeckCardView>,
        format: MtgFormat,
        random: Random = Random.Default,
    ): PlaytestState {
        var nextId = 1
        val libraryCards = mutableListOf<PlayCardInstance>()
        val otherCards = mutableListOf<PlayCardInstance>()

        deckCards.forEach { view ->
            val qty = view.entry.totalQuantity
            if (qty <= 0) return@forEach
            val zone = when (view.entry.board) {
                DeckBoard.MAIN -> PlayZone.LIBRARY
                DeckBoard.COMMANDER -> PlayZone.COMMAND_ZONE
                DeckBoard.SIDEBOARD, DeckBoard.COMPANION -> PlayZone.SIDEBOARD
                DeckBoard.MAYBEBOARD -> return@forEach
            }
            repeat(qty) {
                val instance = PlayCardInstance(
                    instanceId = nextId++,
                    card = view,
                    zone = zone,
                )
                if (zone == PlayZone.LIBRARY) {
                    libraryCards += instance
                } else {
                    otherCards += instance
                }
            }
        }

        val shuffledLibrary = libraryCards.shuffled(random)
        val initialDrawCount = OPENING_HAND_SIZE.coerceAtMost(shuffledLibrary.size)
        val drawnHand = shuffledLibrary.take(initialDrawCount).map { it.copy(zone = PlayZone.HAND) }
        val remainingLibrary = shuffledLibrary.drop(initialDrawCount)

        return PlaytestState(
            deckFormat = format,
            turn = 1,
            life = startingLifeFor(format),
            poison = 0,
            commanderTax = 0,
            mulliganCount = 0,
            pendingBottomCount = 0,
            cards = remainingLibrary + drawnHand + otherCards,
            nextInstanceId = nextId,
        )
    }

    fun mulliganLondon(
        state: PlaytestState,
        random: Random = Random.Default,
    ): PlaytestState {
        val handCards = state.cards.filter { it.zone == PlayZone.HAND }
        if (handCards.isEmpty() && state.libraryCount == 0) return state
        if (state.mulliganCount >= MAX_MULLIGANS) return state

        val withUndo = pushUndo(state)
        val newMulliganCount = state.mulliganCount + 1

        val returningLibrary = withUndo.cards
            .filter { it.zone == PlayZone.LIBRARY || it.zone == PlayZone.HAND }
            .map {
                it.copy(
                    zone = PlayZone.LIBRARY,
                    isTapped = false,
                    isFaceDown = false,
                    counters = 0,
                )
            }
            .shuffled(random)

        val nonLibraryNonHand = withUndo.cards.filter {
            it.zone != PlayZone.LIBRARY && it.zone != PlayZone.HAND
        }

        val drawCount = OPENING_HAND_SIZE.coerceAtMost(returningLibrary.size)
        val drawnHand = returningLibrary.take(drawCount).map { it.copy(zone = PlayZone.HAND) }
        val remainingLibrary = returningLibrary.drop(drawCount)

        return withUndo.copy(
            mulliganCount = newMulliganCount,
            pendingBottomCount = newMulliganCount.coerceAtMost(drawnHand.size),
            cards = remainingLibrary + drawnHand + nonLibraryNonHand,
        )
    }

    fun putHandCardOnBottomForMulligan(
        state: PlaytestState,
        instanceId: Int,
    ): PlaytestState {
        if (state.pendingBottomCount <= 0) return state
        val target = state.cards.firstOrNull {
            it.instanceId == instanceId && it.zone == PlayZone.HAND
        } ?: return state

        val moved = moveCard(state, target.instanceId, PlayZone.LIBRARY, toLibraryBottom = true)
        return moved.copy(pendingBottomCount = (state.pendingBottomCount - 1).coerceAtLeast(0))
    }

    fun finishMulliganEarly(state: PlaytestState): PlaytestState {
        if (state.pendingBottomCount == 0) return state
        return pushUndo(state).copy(pendingBottomCount = 0)
    }

    fun draw(state: PlaytestState, count: Int = 1): PlaytestState {
        if (count <= 0) return state
        val topIds = state.cards
            .asSequence()
            .filter { it.zone == PlayZone.LIBRARY }
            .take(count)
            .map { it.instanceId }
            .toSet()
        if (topIds.isEmpty()) return state

        val withUndo = pushUndo(state)
        val updatedCards = withUndo.cards.map { instance ->
            if (instance.instanceId in topIds) {
                instance.copy(
                    zone = PlayZone.HAND,
                    isTapped = false,
                    isFaceDown = false,
                    counters = 0,
                )
            } else {
                instance
            }
        }
        return withUndo.copy(cards = updatedCards)
    }

    fun nextTurn(state: PlaytestState): PlaytestState {
        val withUndo = pushUndo(state)
        val untapped = withUndo.cards.map { instance ->
            if (instance.isOnBattlefield && instance.isTapped) {
                instance.copy(isTapped = false)
            } else {
                instance
            }
        }
        val topCardId = untapped.firstOrNull { it.zone == PlayZone.LIBRARY }?.instanceId
        val updated = if (topCardId != null) {
            untapped.map { instance ->
                if (instance.instanceId == topCardId) {
                    instance.copy(
                        zone = PlayZone.HAND,
                        isTapped = false,
                        isFaceDown = false,
                        counters = 0,
                    )
                } else {
                    instance
                }
            }
        } else {
            untapped
        }
        return withUndo.copy(
            turn = withUndo.turn + 1,
            cards = updated,
        )
    }

    fun untapAll(state: PlaytestState): PlaytestState {
        if (state.cards.none { it.isOnBattlefield && it.isTapped }) return state
        val withUndo = pushUndo(state)
        return withUndo.copy(
            cards = withUndo.cards.map { instance ->
                if (instance.isOnBattlefield && instance.isTapped) {
                    instance.copy(isTapped = false)
                } else {
                    instance
                }
            },
        )
    }

    fun shuffleLibrary(
        state: PlaytestState,
        random: Random = Random.Default,
    ): PlaytestState {
        val library = state.cards.filter { it.zone == PlayZone.LIBRARY }
        if (library.size <= 1) return state
        val withUndo = pushUndo(state)
        val nonLibrary = withUndo.cards.filter { it.zone != PlayZone.LIBRARY }
        return withUndo.copy(cards = library.shuffled(random) + nonLibrary)
    }

    fun mill(state: PlaytestState, count: Int = 1): PlaytestState {
        if (count <= 0) return state
        val topIds = state.cards
            .asSequence()
            .filter { it.zone == PlayZone.LIBRARY }
            .take(count)
            .map { it.instanceId }
            .toSet()
        if (topIds.isEmpty()) return state

        val withUndo = pushUndo(state)
        val updated = withUndo.cards.map { instance ->
            if (instance.instanceId in topIds) {
                instance.copy(
                    zone = PlayZone.GRAVEYARD,
                    isTapped = false,
                    isFaceDown = false,
                    counters = 0,
                )
            } else {
                instance
            }
        }
        return withUndo.copy(cards = updated)
    }

    fun peekTopLibrary(state: PlaytestState, count: Int): List<PlayCardInstance> {
        if (count <= 0) return emptyList()
        return state.cards.filter { it.zone == PlayZone.LIBRARY }.take(count)
    }

    fun applyScry(
        state: PlaytestState,
        keepOnTopIds: List<Int>,
        putOnBottomIds: List<Int>,
    ): PlaytestState {
        val affectedIds = (keepOnTopIds + putOnBottomIds).toSet()
        if (affectedIds.isEmpty()) return state

        val library = state.cards.filter { it.zone == PlayZone.LIBRARY }
        val byId = library.associateBy { it.instanceId }

        val topCards = keepOnTopIds.mapNotNull { byId[it] }
        val bottomCards = putOnBottomIds.mapNotNull { byId[it] }
        if (topCards.isEmpty() && bottomCards.isEmpty()) return state

        val untouchedLibrary = library.filterNot { it.instanceId in affectedIds }
        val nonLibrary = state.cards.filter { it.zone != PlayZone.LIBRARY }

        val withUndo = pushUndo(state)
        return withUndo.copy(cards = topCards + untouchedLibrary + bottomCards + nonLibrary)
    }

    fun playFromHand(
        state: PlaytestState,
        instanceId: Int,
        faceDown: Boolean = false,
        castToGraveyard: Boolean = false,
    ): PlaytestState {
        val target = state.cards.firstOrNull {
            it.instanceId == instanceId && it.zone == PlayZone.HAND
        } ?: return state

        val targetZone = when {
            castToGraveyard -> PlayZone.GRAVEYARD
            !faceDown && target.isLand -> PlayZone.BATTLEFIELD_LANDS
            else -> PlayZone.BATTLEFIELD_PERMANENTS
        }

        val withUndo = pushUndo(state)
        val remaining = withUndo.cards.filterNot { it.instanceId == instanceId }
        val updatedInstance = target.copy(
            zone = targetZone,
            isTapped = false,
            isFaceDown = if (targetZone == PlayZone.GRAVEYARD) false else faceDown,
            counters = 0,
        )
        return withUndo.copy(cards = remaining + updatedInstance)
    }

    fun moveCard(
        state: PlaytestState,
        instanceId: Int,
        targetZone: PlayZone,
        toLibraryBottom: Boolean = false,
    ): PlaytestState {
        val target = state.cards.firstOrNull { it.instanceId == instanceId } ?: return state
        if (target.zone == targetZone && targetZone != PlayZone.LIBRARY) return state

        val leavingBattlefield = target.isOnBattlefield &&
            targetZone != PlayZone.BATTLEFIELD_PERMANENTS &&
            targetZone != PlayZone.BATTLEFIELD_LANDS

        val updatedInstance = target.copy(
            zone = targetZone,
            isTapped = if (leavingBattlefield || targetZone == PlayZone.HAND || targetZone == PlayZone.LIBRARY || targetZone == PlayZone.GRAVEYARD || targetZone == PlayZone.EXILE || targetZone == PlayZone.COMMAND_ZONE || targetZone == PlayZone.SIDEBOARD) false else target.isTapped,
            isFaceDown = if (leavingBattlefield || targetZone != PlayZone.BATTLEFIELD_PERMANENTS && targetZone != PlayZone.BATTLEFIELD_LANDS) false else target.isFaceDown,
            counters = if (leavingBattlefield) 0 else target.counters,
        )

        val withUndo = pushUndo(state)
        val remaining = withUndo.cards.filterNot { it.instanceId == instanceId }

        val newCards = if (targetZone == PlayZone.LIBRARY) {
            if (toLibraryBottom) {
                val library = remaining.filter { it.zone == PlayZone.LIBRARY }
                val others = remaining.filter { it.zone != PlayZone.LIBRARY }
                library + updatedInstance + others
            } else {
                listOf(updatedInstance) + remaining
            }
        } else {
            remaining + updatedInstance
        }

        return withUndo.copy(cards = newCards)
    }

    fun toggleTap(state: PlaytestState, instanceId: Int): PlaytestState {
        val target = state.cards.firstOrNull { it.instanceId == instanceId } ?: return state
        if (!target.isOnBattlefield) return state

        val withUndo = pushUndo(state)
        return withUndo.copy(
            cards = withUndo.cards.map { instance ->
                if (instance.instanceId == instanceId) {
                    instance.copy(isTapped = !instance.isTapped)
                } else {
                    instance
                }
            },
        )
    }

    fun toggleFaceDown(state: PlaytestState, instanceId: Int): PlaytestState {
        val target = state.cards.firstOrNull { it.instanceId == instanceId } ?: return state
        if (!target.isOnBattlefield) return state

        val withUndo = pushUndo(state)
        return withUndo.copy(
            cards = withUndo.cards.map { instance ->
                if (instance.instanceId == instanceId) {
                    instance.copy(isFaceDown = !instance.isFaceDown)
                } else {
                    instance
                }
            },
        )
    }

    fun adjustCounters(state: PlaytestState, instanceId: Int, delta: Int): PlaytestState {
        if (delta == 0) return state
        val target = state.cards.firstOrNull { it.instanceId == instanceId } ?: return state
        if (!target.isOnBattlefield) return state

        val withUndo = pushUndo(state)
        return withUndo.copy(
            cards = withUndo.cards.map { instance ->
                if (instance.instanceId == instanceId) {
                    instance.copy(counters = instance.counters + delta)
                } else {
                    instance
                }
            },
        )
    }

    fun createToken(
        state: PlaytestState,
        name: String,
        stats: String? = null,
    ): PlaytestState {
        val trimmedName = name.trim().ifEmpty { "Token" }
        val trimmedStats = stats?.trim()?.takeIf { it.isNotEmpty() }
        val withUndo = pushUndo(state)
        val token = PlayCardInstance(
            instanceId = withUndo.nextInstanceId,
            card = null,
            customTokenName = trimmedName,
            customTokenStats = trimmedStats,
            zone = PlayZone.BATTLEFIELD_PERMANENTS,
        )
        return withUndo.copy(
            cards = withUndo.cards + token,
            nextInstanceId = withUndo.nextInstanceId + 1,
        )
    }

    fun cloneCard(state: PlaytestState, instanceId: Int): PlaytestState {
        val source = state.cards.firstOrNull { it.instanceId == instanceId } ?: return state
        val withUndo = pushUndo(state)
        val copy = PlayCardInstance(
            instanceId = withUndo.nextInstanceId,
            card = source.card,
            customTokenName = source.customTokenName ?: "${source.displayName} (Copy)",
            customTokenStats = source.customTokenStats,
            zone = if (source.isLand) PlayZone.BATTLEFIELD_LANDS else PlayZone.BATTLEFIELD_PERMANENTS,
            isTapped = false,
            isFaceDown = source.isFaceDown,
            counters = 0,
        )
        return withUndo.copy(
            cards = withUndo.cards + copy,
            nextInstanceId = withUndo.nextInstanceId + 1,
        )
    }

    fun discardRandom(
        state: PlaytestState,
        random: Random = Random.Default,
    ): PlaytestState {
        val hand = state.cards.filter { it.zone == PlayZone.HAND }
        if (hand.isEmpty()) return state
        val chosen = hand[random.nextInt(hand.size)]
        return moveCard(state, chosen.instanceId, PlayZone.GRAVEYARD)
    }

    fun adjustLife(state: PlaytestState, delta: Int): PlaytestState {
        if (delta == 0) return state
        return pushUndo(state).copy(life = state.life + delta)
    }

    fun adjustPoison(state: PlaytestState, delta: Int): PlaytestState {
        if (delta == 0) return state
        val next = (state.poison + delta).coerceAtLeast(0)
        if (next == state.poison) return state
        return pushUndo(state).copy(poison = next)
    }

    fun rollDie(
        state: PlaytestState,
        sides: Int,
        random: Random = Random.Default,
    ): PlaytestState {
        val safeSides = sides.coerceAtLeast(2)
        val result = random.nextInt(1, safeSides + 1)
        return state.copy(lastRollLabel = "d$safeSides → $result")
    }

    fun flipCoin(
        state: PlaytestState,
        random: Random = Random.Default,
    ): PlaytestState {
        val isHeads = random.nextBoolean()
        val label = if (AppLocalization.current == ResolvedAppLanguage.EN) {
            if (isHeads) "Coin → Heads" else "Coin → Tails"
        } else {
            if (isHeads) "Moneta → Testa" else "Moneta → Croce"
        }
        return state.copy(lastRollLabel = label)
    }

    fun undo(state: PlaytestState): PlaytestState {
        val snapshot = state.undoStack.lastOrNull() ?: return state
        return state.copy(
            turn = snapshot.turn,
            life = snapshot.life,
            poison = snapshot.poison,
            commanderTax = snapshot.commanderTax,
            mulliganCount = snapshot.mulliganCount,
            pendingBottomCount = snapshot.pendingBottomCount,
            cards = snapshot.cards,
            nextInstanceId = snapshot.nextInstanceId,
            undoStack = state.undoStack.dropLast(1),
        )
    }

    private fun pushUndo(state: PlaytestState): PlaytestState {
        val snapshot = PlaytestSnapshot(
            turn = state.turn,
            life = state.life,
            poison = state.poison,
            commanderTax = state.commanderTax,
            mulliganCount = state.mulliganCount,
            pendingBottomCount = state.pendingBottomCount,
            cards = state.cards,
            nextInstanceId = state.nextInstanceId,
        )
        val nextStack = (state.undoStack + snapshot).takeLast(MAX_UNDO_STACK)
        return state.copy(undoStack = nextStack)
    }
}
