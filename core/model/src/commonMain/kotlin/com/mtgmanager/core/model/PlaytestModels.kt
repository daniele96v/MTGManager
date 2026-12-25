package com.mtgmanager.core.model

import kotlin.math.roundToInt
import kotlin.random.Random

/**
 * Zones available in the sandbox playtest simulator.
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
 * Kind of object living on the playtest board.
 */
enum class PlayCardKind {
    CARD,
    TOKEN,
    EMBLEM,
    MELD,
}

/**
 * Official MTG Meld pair metadata for quick one-tap generation in the simulator.
 */
data class MeldPairSpec(
    val resultName: String,
    val partA: String,
    val partB: String,
    val stats: String,
    val effectIt: String,
    val effectEn: String,
)

/**
 * Single card, custom token, emblem, or meld instance inside a playtest session.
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
    val kind: PlayCardKind = PlayCardKind.CARD,
    val customBackName: String? = null,
    val customBackStats: String? = null,
    val customEffectText: String? = null,
    val isTransformed: Boolean = false,
    val posX: Float = 0.08f,
    val posY: Float = 0.10f,
    val zOrder: Int = 0,
) {
    val displayName: String
        get() = customTokenName ?: card?.cardName ?: "Token"

    val isToken: Boolean
        get() = kind == PlayCardKind.TOKEN || (card == null && kind == PlayCardKind.CARD && customTokenName != null)

    val isEmblem: Boolean
        get() = kind == PlayCardKind.EMBLEM

    val isMeld: Boolean
        get() = kind == PlayCardKind.MELD

    val isGeneratedObject: Boolean
        get() = kind != PlayCardKind.CARD || card == null

    val hasBackFace: Boolean
        get() = !customBackName.isNullOrBlank() || (card?.cardName?.contains(" // ") == true)

    val activeDisplayName: String
        get() = if (isTransformed && hasBackFace) {
            customBackName?.takeIf { it.isNotBlank() }
                ?: card?.cardName?.substringAfter(" // ")
                ?: displayName
        } else {
            displayName
        }

    val activeStats: String?
        get() = if (isTransformed && !customBackStats.isNullOrBlank()) {
            customBackStats
        } else {
            customTokenStats
        }

    val activeImageUrl: String?
        get() {
            val view = card ?: return null
            val base = view.imageUriNormal ?: view.imageUriSmall ?: return null
            return if (isTransformed && view.cardName.contains(" // ") && base.contains("/front/")) {
                base.replace("/front/", "/back/")
            } else {
                base
            }
        }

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
    val isOpeningHandPhase: Boolean,
    val cards: List<PlayCardInstance>,
    val nextInstanceId: Int,
    val nextZOrder: Int,
)

/**
 * Complete state of a single-player sandbox playtest game.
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
    val isOpeningHandPhase: Boolean = true,
    val cards: List<PlayCardInstance>,
    val nextInstanceId: Int,
    val nextZOrder: Int = 1,
    val lastRollLabel: String? = null,
    val undoStack: List<PlaytestSnapshot> = emptyList(),
) {
    fun cardsIn(zone: PlayZone): List<PlayCardInstance> =
        cards.filter { it.zone == zone }

    val battlefieldCards: List<PlayCardInstance>
        get() = cards.filter { it.isOnBattlefield }.sortedBy { it.zOrder }

    val hasSerumPowderInHand: Boolean
        get() = cards.any {
            it.zone == PlayZone.HAND && it.displayName.equals("Serum Powder", ignoreCase = true)
        }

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
    const val LAND_LANE_SPLIT_Y = 0.54f

    val OFFICIAL_MELD_PAIRS: List<MeldPairSpec> = listOf(
        MeldPairSpec(
            resultName = "Brisela, Voice of Nightmares",
            partA = "Bruna, the Fading Light",
            partB = "Gisela, the Broken Blade",
            stats = "9/10",
            effectIt = "Volare, attacco improvviso, cautela, legame vitale. Gli avversari non possono lanciare magie con MV ≤ 3.",
            effectEn = "Flying, first strike, vigilance, lifelink. Opponents can't cast spells with MV 3 or less.",
        ),
        MeldPairSpec(
            resultName = "Chittering Host",
            partA = "Graf Rats",
            partB = "Midnight Scavengers",
            stats = "5/6",
            effectIt = "Rapidità, minacciare. Quando entra, le altre creature che controlli prendono +1/+0 e minacciare.",
            effectEn = "Haste, menace. When it enters, other creatures you control get +1/+0 and gain menace.",
        ),
        MeldPairSpec(
            resultName = "Hanweir, the Writhing Township",
            partA = "Hanweir Battlements",
            partB = "Hanweir Garrison",
            stats = "7/4",
            effectIt = "Travolgere, rapidità. Quando attacca, crea due pedine Eldrazi Orrore 3/2 incolore TAPpate e attaccanti.",
            effectEn = "Trample, haste. Whenever it attacks, create two tapped and attacking 3/2 colorless Eldrazi Horror tokens.",
        ),
        MeldPairSpec(
            resultName = "Urza, Planeswalker",
            partA = "Urza, Lord Protector",
            partB = "The Mightstone and Weakstone",
            stats = "Loyalty 7",
            effectIt = "Puoi attivare abilità di fedeltà due volte per turno.",
            effectEn = "You may activate loyalty abilities of Urza twice each turn.",
        ),
        MeldPairSpec(
            resultName = "Mishra, Lost to Phyrexia",
            partA = "Mishra, Claimed by Gix",
            partB = "Phyrexian Dragon Engine",
            stats = "9/9",
            effectIt = "Quando entra o attacca, scegli tre effetti (scarto, 3 danni, distruggi, +1/+1, creatura incolore, forza).",
            effectEn = "Whenever it enters or attacks, choose three modes.",
        ),
        MeldPairSpec(
            resultName = "Titania, Gaea Incarnate",
            partA = "Titania, Voice of Gaea",
            partB = "Argoth, Sanctum of Nature",
            stats = "*/*",
            effectIt = "Vigilance, trample, reach. F/C pari alle terre che controlli. Entra e rimette in campo le terre dal cimitero.",
            effectEn = "Vigilance, trample, reach. P/T equal to the number of lands you control. Returns all lands from graveyard.",
        ),
        MeldPairSpec(
            resultName = "Ragnarok, Divine Deliverance",
            partA = "Fang, Fearless l'Cie",
            partB = "Vanille, Cheerful l'Cie",
            stats = "7/6",
            effectIt = "Cautela, minacciare, travolgere, rapidità.",
            effectEn = "Vigilance, menace, trample, haste.",
        ),
    )

    const val BATTLEFIELD_GRID_COLS = 32
    const val BATTLEFIELD_GRID_ROWS = 16

    fun snapBattlefieldPosition(
        posX: Float,
        posY: Float,
        cols: Int = BATTLEFIELD_GRID_COLS,
        rows: Int = BATTLEFIELD_GRID_ROWS,
    ): Pair<Float, Float> {
        val clampedX = posX.coerceIn(0f, 1f)
        val clampedY = posY.coerceIn(0f, 1f)
        val snappedX = ((clampedX * cols).roundToInt().coerceIn(0, cols)).toFloat() / cols.toFloat()
        val snappedY = ((clampedY * rows).roundToInt().coerceIn(0, rows)).toFloat() / rows.toFloat()
        return snappedX to snappedY
    }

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
                    kind = PlayCardKind.CARD,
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
            isOpeningHandPhase = true,
            cards = remainingLibrary + drawnHand + otherCards,
            nextInstanceId = nextId,
            nextZOrder = 1,
        )
    }

    fun keepOpeningHand(
        state: PlaytestState,
        bottomCardIds: List<Int> = emptyList(),
    ): PlaytestState {
        val withUndo = pushUndo(state)
        var current = withUndo
        val validBottomIds = bottomCardIds.filter { id ->
            current.cards.any { it.instanceId == id && it.zone == PlayZone.HAND }
        }
        if (validBottomIds.isNotEmpty()) {
            val idSet = validBottomIds.toSet()
            val moved = validBottomIds.mapNotNull { id ->
                current.cards.firstOrNull { it.instanceId == id }?.copy(
                    zone = PlayZone.LIBRARY,
                    isTapped = false,
                    isFaceDown = false,
                    isTransformed = false,
                    counters = 0,
                )
            }
            val remaining = current.cards.filterNot { it.instanceId in idSet }
            val library = remaining.filter { it.zone == PlayZone.LIBRARY }
            val others = remaining.filter { it.zone != PlayZone.LIBRARY }
            current = current.copy(cards = library + moved + others)
        }
        return current.copy(
            pendingBottomCount = 0,
            isOpeningHandPhase = false,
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
                    isTransformed = false,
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
            isOpeningHandPhase = true,
            cards = remainingLibrary + drawnHand + nonLibraryNonHand,
        )
    }

    /**
     * Handles Serum Powder mulligan replacement: exiles the entire current hand
     * and draws that many new cards without incrementing mulliganCount.
     */
    fun useSerumPowder(state: PlaytestState): PlaytestState {
        if (!state.hasSerumPowderInHand) return state
        val hand = state.cards.filter { it.zone == PlayZone.HAND }
        if (hand.isEmpty()) return state

        val withUndo = pushUndo(state)
        val handIds = hand.map { it.instanceId }.toSet()
        val exiledHand = hand.map {
            it.copy(
                zone = PlayZone.EXILE,
                isTapped = false,
                isFaceDown = false,
                isTransformed = false,
                counters = 0,
            )
        }
        val library = withUndo.cards.filter { it.zone == PlayZone.LIBRARY }
        val others = withUndo.cards.filter { it.zone != PlayZone.LIBRARY && it.instanceId !in handIds }

        val drawCount = hand.size.coerceAtMost(library.size)
        val newHand = library.take(drawCount).map {
            it.copy(
                zone = PlayZone.HAND,
                isTapped = false,
                isFaceDown = false,
                isTransformed = false,
                counters = 0,
            )
        }
        val remainingLibrary = library.drop(drawCount)

        return withUndo.copy(
            pendingBottomCount = withUndo.pendingBottomCount.coerceAtMost(newHand.size),
            cards = remainingLibrary + newHand + others + exiledHand,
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
        if (state.pendingBottomCount == 0 && !state.isOpeningHandPhase) return state
        return pushUndo(state).copy(
            pendingBottomCount = 0,
            isOpeningHandPhase = false,
        )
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
                    isTransformed = false,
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
                        isTransformed = false,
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
            isOpeningHandPhase = false,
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

    fun shuffleCardIntoLibrary(
        state: PlaytestState,
        instanceId: Int,
        random: Random = Random.Default,
    ): PlaytestState {
        val target = state.cards.firstOrNull { it.instanceId == instanceId } ?: return state
        val withUndo = pushUndo(state)
        val updatedTarget = target.copy(
            zone = PlayZone.LIBRARY,
            isTapped = false,
            isFaceDown = false,
            isTransformed = false,
            counters = 0,
        )
        val remaining = withUndo.cards.filterNot { it.instanceId == instanceId }
        val newLibrary = (remaining.filter { it.zone == PlayZone.LIBRARY } + updatedTarget).shuffled(random)
        val others = remaining.filter { it.zone != PlayZone.LIBRARY }
        return withUndo.copy(cards = newLibrary + others)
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
                    isTransformed = false,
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

    /**
     * Returns the bottom [count] cards of the library ordered bottom-most first.
     */
    fun peekBottomLibrary(state: PlaytestState, count: Int): List<PlayCardInstance> {
        if (count <= 0) return emptyList()
        return state.cards.filter { it.zone == PlayZone.LIBRARY }.takeLast(count).reversed()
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
            it.instanceId == instanceId && (it.zone == PlayZone.HAND || it.zone == PlayZone.COMMAND_ZONE)
        } ?: return state

        val isLandTarget = !castToGraveyard && !faceDown && target.isLand
        val targetZone = when {
            castToGraveyard -> PlayZone.GRAVEYARD
            isLandTarget -> PlayZone.BATTLEFIELD_LANDS
            else -> PlayZone.BATTLEFIELD_PERMANENTS
        }

        val withUndo = pushUndo(state)
        val remaining = withUndo.cards.filterNot { it.instanceId == instanceId }
        val (slotX, slotY) = if (targetZone != PlayZone.GRAVEYARD) {
            nextAutoSlot(remaining, isLandRow = isLandTarget)
        } else {
            target.posX to target.posY
        }
        val nextZ = if (targetZone != PlayZone.GRAVEYARD) withUndo.nextZOrder + 1 else withUndo.nextZOrder

        val updatedInstance = target.copy(
            zone = targetZone,
            isTapped = false,
            isFaceDown = if (targetZone == PlayZone.GRAVEYARD) false else faceDown,
            isTransformed = false,
            counters = 0,
            posX = slotX,
            posY = slotY,
            zOrder = if (targetZone != PlayZone.GRAVEYARD) withUndo.nextZOrder else target.zOrder,
        )
        return withUndo.copy(
            cards = remaining + updatedInstance,
            nextZOrder = nextZ,
        )
    }

    fun moveCardToBattlefieldPosition(
        state: PlaytestState,
        instanceId: Int,
        posX: Float,
        posY: Float,
        snapToGrid: Boolean = false,
    ): PlaytestState {
        val target = state.cards.firstOrNull { it.instanceId == instanceId } ?: return state
        val (clampedX, clampedY) = if (snapToGrid) {
            snapBattlefieldPosition(posX, posY)
        } else {
            posX.coerceIn(0f, 1f) to posY.coerceIn(0f, 1f)
        }
        val targetZone = if (clampedY >= LAND_LANE_SPLIT_Y) {
            PlayZone.BATTLEFIELD_LANDS
        } else {
            PlayZone.BATTLEFIELD_PERMANENTS
        }

        val wasOnBattlefield = target.isOnBattlefield
        val withUndo = pushUndo(state)
        val updated = target.copy(
            zone = targetZone,
            isTapped = if (wasOnBattlefield) target.isTapped else false,
            isFaceDown = if (wasOnBattlefield) target.isFaceDown else false,
            isTransformed = if (wasOnBattlefield) target.isTransformed else false,
            counters = if (wasOnBattlefield) target.counters else 0,
            posX = clampedX,
            posY = clampedY,
            zOrder = withUndo.nextZOrder,
        )
        val remaining = withUndo.cards.filterNot { it.instanceId == instanceId }
        return withUndo.copy(
            cards = remaining + updated,
            nextZOrder = withUndo.nextZOrder + 1,
        )
    }

    fun repositionBattlefieldCard(
        state: PlaytestState,
        instanceId: Int,
        posX: Float,
        posY: Float,
    ): PlaytestState = moveCardToBattlefieldPosition(state, instanceId, posX, posY)

    fun autoArrangeBattlefield(state: PlaytestState): PlaytestState {
        val bfCards = state.cards.filter { it.isOnBattlefield }
        if (bfCards.isEmpty()) return state

        val withUndo = pushUndo(state)
        val lands = bfCards.filter { it.isLand && !it.isFaceDown }
        val permanents = bfCards.filterNot { it.isLand && !it.isFaceDown }

        val placed = mutableMapOf<Int, PlayCardInstance>()
        var z = withUndo.nextZOrder

        permanents.forEachIndexed { idx, inst ->
            val (sx, sy) = slotCoordinates(idx, isLandRow = false)
            placed[inst.instanceId] = inst.copy(
                zone = PlayZone.BATTLEFIELD_PERMANENTS,
                posX = sx,
                posY = sy,
                zOrder = z++,
            )
        }
        lands.forEachIndexed { idx, inst ->
            val (sx, sy) = slotCoordinates(idx, isLandRow = true)
            placed[inst.instanceId] = inst.copy(
                zone = PlayZone.BATTLEFIELD_LANDS,
                posX = sx,
                posY = sy,
                zOrder = z++,
            )
        }

        return withUndo.copy(
            cards = withUndo.cards.map { placed[it.instanceId] ?: it },
            nextZOrder = z,
        )
    }

    fun moveCard(
        state: PlaytestState,
        instanceId: Int,
        targetZone: PlayZone,
        toLibraryBottom: Boolean = false,
    ): PlaytestState {
        val target = state.cards.firstOrNull { it.instanceId == instanceId } ?: return state
        if (target.zone == targetZone && targetZone != PlayZone.LIBRARY) return state

        val enteringBattlefield = targetZone == PlayZone.BATTLEFIELD_PERMANENTS ||
            targetZone == PlayZone.BATTLEFIELD_LANDS
        val leavingBattlefield = target.isOnBattlefield && !enteringBattlefield

        val withUndo = pushUndo(state)
        val remaining = withUndo.cards.filterNot { it.instanceId == instanceId }

        val (slotX, slotY) = if (enteringBattlefield && !target.isOnBattlefield) {
            nextAutoSlot(remaining, isLandRow = targetZone == PlayZone.BATTLEFIELD_LANDS)
        } else {
            target.posX to target.posY
        }

        val updatedInstance = target.copy(
            zone = targetZone,
            isTapped = if (enteringBattlefield) target.isTapped && target.isOnBattlefield else false,
            isFaceDown = if (enteringBattlefield) target.isFaceDown && target.isOnBattlefield else false,
            isTransformed = if (enteringBattlefield) target.isTransformed && target.isOnBattlefield else false,
            counters = if (leavingBattlefield || !enteringBattlefield) 0 else target.counters,
            posX = slotX,
            posY = slotY,
            zOrder = if (enteringBattlefield) withUndo.nextZOrder else target.zOrder,
        )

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

        return withUndo.copy(
            cards = newCards,
            nextZOrder = if (enteringBattlefield) withUndo.nextZOrder + 1 else withUndo.nextZOrder,
        )
    }

    fun moveCardsBulk(
        state: PlaytestState,
        instanceIds: List<Int>,
        targetZone: PlayZone,
        toLibraryBottom: Boolean = false,
    ): PlaytestState {
        if (instanceIds.isEmpty()) return state
        val idSet = instanceIds.toSet()
        val byId = state.cards.associateBy { it.instanceId }
        val moving = instanceIds.mapNotNull { byId[it] }
        if (moving.isEmpty()) return state

        val withUndo = pushUndo(state)
        val remaining = withUndo.cards.filterNot { it.instanceId in idSet }.toMutableList()
        var z = withUndo.nextZOrder

        val enteringBattlefield = targetZone == PlayZone.BATTLEFIELD_PERMANENTS ||
            targetZone == PlayZone.BATTLEFIELD_LANDS

        val updatedMoving = moving.map { target ->
            val resolvedZone = if (enteringBattlefield && target.isLand) {
                PlayZone.BATTLEFIELD_LANDS
            } else if (enteringBattlefield) {
                PlayZone.BATTLEFIELD_PERMANENTS
            } else {
                targetZone
            }
            val (sx, sy) = if (enteringBattlefield) {
                nextAutoSlot(remaining, isLandRow = resolvedZone == PlayZone.BATTLEFIELD_LANDS)
            } else {
                target.posX to target.posY
            }
            val updated = target.copy(
                zone = resolvedZone,
                isTapped = false,
                isFaceDown = false,
                isTransformed = false,
                counters = 0,
                posX = sx,
                posY = sy,
                zOrder = if (enteringBattlefield) z++ else target.zOrder,
            )
            if (enteringBattlefield) {
                remaining += updated
            }
            updated
        }

        val finalCards = when {
            enteringBattlefield -> remaining
            targetZone == PlayZone.LIBRARY && toLibraryBottom -> {
                val lib = remaining.filter { it.zone == PlayZone.LIBRARY }
                val others = remaining.filter { it.zone != PlayZone.LIBRARY }
                lib + updatedMoving + others
            }
            targetZone == PlayZone.LIBRARY -> updatedMoving + remaining
            else -> remaining + updatedMoving
        }

        return withUndo.copy(cards = finalCards, nextZOrder = z)
    }

    fun toggleTap(state: PlaytestState, instanceId: Int): PlaytestState {
        val target = state.cards.firstOrNull { it.instanceId == instanceId } ?: return state
        if (!target.isOnBattlefield) return state

        val withUndo = pushUndo(state)
        return withUndo.copy(
            cards = withUndo.cards.map { instance ->
                if (instance.instanceId == instanceId) {
                    instance.copy(isTapped = !instance.isTapped, zOrder = withUndo.nextZOrder)
                } else {
                    instance
                }
            },
            nextZOrder = withUndo.nextZOrder + 1,
        )
    }

    fun toggleFaceDown(state: PlaytestState, instanceId: Int): PlaytestState {
        val target = state.cards.firstOrNull { it.instanceId == instanceId } ?: return state
        if (!target.isOnBattlefield) return state

        val withUndo = pushUndo(state)
        return withUndo.copy(
            cards = withUndo.cards.map { instance ->
                if (instance.instanceId == instanceId) {
                    instance.copy(isFaceDown = !instance.isFaceDown, zOrder = withUndo.nextZOrder)
                } else {
                    instance
                }
            },
            nextZOrder = withUndo.nextZOrder + 1,
        )
    }

    fun toggleTransform(state: PlaytestState, instanceId: Int): PlaytestState {
        val target = state.cards.firstOrNull { it.instanceId == instanceId } ?: return state
        if (!target.isOnBattlefield || !target.hasBackFace) return state

        val withUndo = pushUndo(state)
        return withUndo.copy(
            cards = withUndo.cards.map { instance ->
                if (instance.instanceId == instanceId) {
                    instance.copy(
                        isTransformed = !instance.isTransformed,
                        isFaceDown = false,
                        zOrder = withUndo.nextZOrder,
                    )
                } else {
                    instance
                }
            },
            nextZOrder = withUndo.nextZOrder + 1,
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
        backName: String? = null,
        backStats: String? = null,
    ): PlaytestState {
        val trimmedName = name.trim().ifEmpty { "Token" }
        val trimmedStats = stats?.trim()?.takeIf { it.isNotEmpty() }
        val trimmedBackName = backName?.trim()?.takeIf { it.isNotEmpty() }
        val trimmedBackStats = backStats?.trim()?.takeIf { it.isNotEmpty() }
        val withUndo = pushUndo(state)
        val (sx, sy) = nextAutoSlot(withUndo.cards, isLandRow = false)
        val token = PlayCardInstance(
            instanceId = withUndo.nextInstanceId,
            card = null,
            customTokenName = trimmedName,
            customTokenStats = trimmedStats,
            customBackName = trimmedBackName,
            customBackStats = trimmedBackStats,
            kind = PlayCardKind.TOKEN,
            zone = PlayZone.BATTLEFIELD_PERMANENTS,
            posX = sx,
            posY = sy,
            zOrder = withUndo.nextZOrder,
        )
        return withUndo.copy(
            cards = withUndo.cards + token,
            nextInstanceId = withUndo.nextInstanceId + 1,
            nextZOrder = withUndo.nextZOrder + 1,
        )
    }

    fun createEmblem(
        state: PlaytestState,
        name: String,
        effectText: String? = null,
    ): PlaytestState {
        val trimmedName = name.trim().ifEmpty { "Emblem" }
        val trimmedEffect = effectText?.trim()?.takeIf { it.isNotEmpty() }
        val withUndo = pushUndo(state)
        val (sx, sy) = nextAutoSlot(withUndo.cards, isLandRow = false)
        val emblem = PlayCardInstance(
            instanceId = withUndo.nextInstanceId,
            card = null,
            customTokenName = trimmedName,
            customEffectText = trimmedEffect,
            kind = PlayCardKind.EMBLEM,
            zone = PlayZone.BATTLEFIELD_PERMANENTS,
            posX = sx,
            posY = sy,
            zOrder = withUndo.nextZOrder,
        )
        return withUndo.copy(
            cards = withUndo.cards + emblem,
            nextInstanceId = withUndo.nextInstanceId + 1,
            nextZOrder = withUndo.nextZOrder + 1,
        )
    }

    fun createMeld(
        state: PlaytestState,
        name: String,
        stats: String? = null,
        effectText: String? = null,
        consumeBattlefieldIds: List<Int> = emptyList(),
    ): PlaytestState {
        val trimmedName = name.trim().ifEmpty { "Meld" }
        val trimmedStats = stats?.trim()?.takeIf { it.isNotEmpty() }
        val trimmedEffect = effectText?.trim()?.takeIf { it.isNotEmpty() }
        val consumeSet = consumeBattlefieldIds.toSet()

        val withUndo = pushUndo(state)
        val afterConsume = if (consumeSet.isNotEmpty()) {
            withUndo.cards.map { inst ->
                if (inst.instanceId in consumeSet) {
                    inst.copy(
                        zone = PlayZone.EXILE,
                        isTapped = false,
                        isFaceDown = false,
                        isTransformed = false,
                        counters = 0,
                    )
                } else {
                    inst
                }
            }
        } else {
            withUndo.cards
        }

        val (sx, sy) = nextAutoSlot(afterConsume, isLandRow = false)
        val meld = PlayCardInstance(
            instanceId = withUndo.nextInstanceId,
            card = null,
            customTokenName = trimmedName,
            customTokenStats = trimmedStats,
            customEffectText = trimmedEffect,
            kind = PlayCardKind.MELD,
            zone = PlayZone.BATTLEFIELD_PERMANENTS,
            posX = sx,
            posY = sy,
            zOrder = withUndo.nextZOrder,
        )
        return withUndo.copy(
            cards = afterConsume + meld,
            nextInstanceId = withUndo.nextInstanceId + 1,
            nextZOrder = withUndo.nextZOrder + 1,
        )
    }

    fun removeGeneratedObject(state: PlaytestState, instanceId: Int): PlaytestState {
        val target = state.cards.firstOrNull { it.instanceId == instanceId } ?: return state
        if (!target.isGeneratedObject) return state
        val withUndo = pushUndo(state)
        return withUndo.copy(cards = withUndo.cards.filterNot { it.instanceId == instanceId })
    }

    fun cloneCard(state: PlaytestState, instanceId: Int): PlaytestState {
        val source = state.cards.firstOrNull { it.instanceId == instanceId } ?: return state
        val withUndo = pushUndo(state)
        val isLandRow = source.isLand && !source.isFaceDown
        val (sx, sy) = nextAutoSlot(withUndo.cards, isLandRow = isLandRow)
        val copy = PlayCardInstance(
            instanceId = withUndo.nextInstanceId,
            card = source.card,
            customTokenName = source.customTokenName ?: "${source.displayName} (Copy)",
            customTokenStats = source.customTokenStats,
            customBackName = source.customBackName,
            customBackStats = source.customBackStats,
            customEffectText = source.customEffectText,
            kind = if (source.isEmblem) PlayCardKind.EMBLEM else if (source.isMeld) PlayCardKind.MELD else PlayCardKind.TOKEN,
            zone = if (isLandRow) PlayZone.BATTLEFIELD_LANDS else PlayZone.BATTLEFIELD_PERMANENTS,
            isTapped = false,
            isFaceDown = source.isFaceDown,
            isTransformed = source.isTransformed,
            counters = 0,
            posX = sx,
            posY = sy,
            zOrder = withUndo.nextZOrder,
        )
        return withUndo.copy(
            cards = withUndo.cards + copy,
            nextInstanceId = withUndo.nextInstanceId + 1,
            nextZOrder = withUndo.nextZOrder + 1,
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
            isOpeningHandPhase = snapshot.isOpeningHandPhase,
            cards = snapshot.cards,
            nextInstanceId = snapshot.nextInstanceId,
            nextZOrder = snapshot.nextZOrder,
            undoStack = state.undoStack.dropLast(1),
        )
    }

    private fun nextAutoSlot(cards: List<PlayCardInstance>, isLandRow: Boolean): Pair<Float, Float> {
        val targetZone = if (isLandRow) PlayZone.BATTLEFIELD_LANDS else PlayZone.BATTLEFIELD_PERMANENTS
        val count = cards.count { it.zone == targetZone }
        return slotCoordinates(count, isLandRow)
    }

    private fun slotCoordinates(index: Int, isLandRow: Boolean): Pair<Float, Float> {
        val colsPerRow = 7
        val col = index % colsPerRow
        val row = (index / colsPerRow) % 3
        val x = (0.03f + col * 0.132f).coerceIn(0.02f, 0.85f)
        val y = if (isLandRow) {
            (0.58f + row * 0.13f).coerceIn(0.56f, 0.80f)
        } else {
            (0.05f + row * 0.18f).coerceIn(0.03f, 0.44f)
        }
        return x to y
    }

    private fun pushUndo(state: PlaytestState): PlaytestState {
        val snapshot = PlaytestSnapshot(
            turn = state.turn,
            life = state.life,
            poison = state.poison,
            commanderTax = state.commanderTax,
            mulliganCount = state.mulliganCount,
            pendingBottomCount = state.pendingBottomCount,
            isOpeningHandPhase = state.isOpeningHandPhase,
            cards = state.cards,
            nextInstanceId = state.nextInstanceId,
            nextZOrder = state.nextZOrder,
        )
        val nextStack = (state.undoStack + snapshot).takeLast(MAX_UNDO_STACK)
        return state.copy(undoStack = nextStack)
    }
}
