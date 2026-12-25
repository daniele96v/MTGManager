package com.mtgmanager.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material.icons.automirrored.outlined.MergeType
import androidx.compose.material.icons.automirrored.outlined.RotateLeft
import androidx.compose.material.icons.automirrored.outlined.Undo
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AddBox
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.AutoFixHigh
import androidx.compose.material.icons.outlined.Casino
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Favorite
import androidx.compose.material.icons.outlined.Flip
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Shuffle
import androidx.compose.material.icons.outlined.SkipNext
import androidx.compose.material.icons.outlined.Style
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.isSecondaryPressed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.zIndex
import coil3.compose.AsyncImage
import com.mtgmanager.core.model.DeckCardView
import com.mtgmanager.core.model.MtgFormat
import com.mtgmanager.core.model.PlayCardInstance
import com.mtgmanager.core.model.PlayCardKind
import com.mtgmanager.core.model.PlayZone
import com.mtgmanager.core.model.PlaytestEngine
import com.mtgmanager.core.ui.components.MTG_CARD_ASPECT_RATIO
import com.mtgmanager.core.ui.i18n.t
import com.mtgmanager.platform.getPlatformInfo
import kotlin.math.abs
import kotlin.math.roundToInt

private enum class ZoneViewerMode {
    LIBRARY_TOP,
    LIBRARY_BOTTOM,
    GRAVEYARD,
    EXILE,
    COMMAND_ZONE,
    SIDEBOARD,
}

private enum class CountPromptKind {
    DRAW,
    SCRY,
    MILL,
}

private data class BattlefieldDropPreview(
    val snappedPosX: Float,
    val snappedPosY: Float,
    val xPx: Int,
    val yPx: Int,
    val targetZone: PlayZone,
)

private data class PlaytestDropResult(
    val instance: PlayCardInstance,
    val targetZone: PlayZone?,
    val pointerInRoot: Offset,
    val battlefieldPreview: BattlefieldDropPreview?,
)

private data class ActiveCardDrag(
    val instance: PlayCardInstance,
    val pointerInRoot: Offset,
    val grabOffsetFromCenter: Offset = Offset.Zero,
)

private class PlaytestDragController {
    var activeDrag by mutableStateOf<ActiveCardDrag?>(null)
    var rootOriginInWindow by mutableStateOf(Offset.Zero)
    var battlefieldBounds by mutableStateOf<Rect?>(null)
    var battlefieldCardSizePx by mutableStateOf(Size.Zero)
    var battlefieldPaddingPx by mutableStateOf(0f)
    private val dropBounds = mutableStateMapOf<PlayZone, Rect>()

    private val chipHitOrder = listOf(
        PlayZone.LIBRARY,
        PlayZone.GRAVEYARD,
        PlayZone.EXILE,
        PlayZone.COMMAND_ZONE,
        PlayZone.SIDEBOARD,
    )

    val hoveredZone: PlayZone?
        get() {
            val pointer = activeDrag?.pointerInRoot ?: return null
            chipHitOrder.firstOrNull { zone -> dropBounds[zone]?.contains(pointer) == true }?.let { return it }
            if (dropBounds[PlayZone.HAND]?.contains(pointer) == true) return PlayZone.HAND
            val bf = battlefieldBounds
            if (bf != null && bf.contains(pointer)) {
                val relY = ((pointer.y - bf.top) / bf.height.coerceAtLeast(1f)).coerceIn(0f, 1f)
                return if (relY >= PlaytestEngine.LAND_LANE_SPLIT_Y) {
                    PlayZone.BATTLEFIELD_LANDS
                } else {
                    PlayZone.BATTLEFIELD_PERMANENTS
                }
            }
            return null
        }

    fun computeBattlefieldDropPreview(): BattlefieldDropPreview? {
        val drag = activeDrag ?: return null
        val zone = hoveredZone
        if (zone != PlayZone.BATTLEFIELD_PERMANENTS && zone != PlayZone.BATTLEFIELD_LANDS) return null
        val bf = battlefieldBounds ?: return null
        val cardW = battlefieldCardSizePx.width
        val cardH = battlefieldCardSizePx.height
        if (cardW <= 0f || cardH <= 0f) return null

        val pad = battlefieldPaddingPx
        val maxOffsetX = (bf.width - cardW - pad * 2f).coerceAtLeast(1f)
        val maxOffsetY = (bf.height - cardH - pad * 2f).coerceAtLeast(1f)

        val desiredCenterX = (drag.pointerInRoot.x - bf.left) - drag.grabOffsetFromCenter.x
        val desiredCenterY = (drag.pointerInRoot.y - bf.top) - drag.grabOffsetFromCenter.y
        val rawNormX = ((desiredCenterX - cardW / 2f - pad) / maxOffsetX).coerceIn(0f, 1f)
        val rawNormY = ((desiredCenterY - cardH / 2f - pad) / maxOffsetY).coerceIn(0f, 1f)

        val (snappedX, snappedY) = PlaytestEngine.snapBattlefieldPosition(rawNormX, rawNormY)
        val xPx = (pad + snappedX * maxOffsetX).roundToInt()
        val yPx = (pad + snappedY * maxOffsetY).roundToInt()
        val targetZone = if (snappedY >= PlaytestEngine.LAND_LANE_SPLIT_Y) {
            PlayZone.BATTLEFIELD_LANDS
        } else {
            PlayZone.BATTLEFIELD_PERMANENTS
        }
        return BattlefieldDropPreview(
            snappedPosX = snappedX,
            snappedPosY = snappedY,
            xPx = xPx,
            yPx = yPx,
            targetZone = targetZone,
        )
    }

    fun startDrag(
        instance: PlayCardInstance,
        pointerInRoot: Offset,
        grabOffsetFromCenter: Offset = Offset.Zero,
    ) {
        activeDrag = ActiveCardDrag(instance, pointerInRoot, grabOffsetFromCenter)
    }

    fun updateDrag(delta: Offset) {
        val current = activeDrag ?: return
        activeDrag = current.copy(pointerInRoot = current.pointerInRoot + delta)
    }

    fun finishDrag(): PlaytestDropResult? {
        val current = activeDrag ?: return null
        val target = hoveredZone
        val preview = computeBattlefieldDropPreview()
        val pointer = current.pointerInRoot
        activeDrag = null
        return PlaytestDropResult(
            instance = current.instance,
            targetZone = preview?.targetZone ?: target,
            pointerInRoot = pointer,
            battlefieldPreview = preview,
        )
    }

    fun cancelDrag() {
        activeDrag = null
    }

    fun registerDropZone(zone: PlayZone, bounds: Rect) {
        dropBounds[zone] = bounds
    }

    fun unregisterDropZone(zone: PlayZone) {
        dropBounds.remove(zone)
    }
}

private fun Modifier.playtestCardDrag(
    instance: PlayCardInstance,
    isDesktop: Boolean,
    dragController: PlaytestDragController,
    allowImmediateAnyDirectionDrag: Boolean,
    onDropFinished: (PlayCardInstance, PlayZone?, Offset, BattlefieldDropPreview?) -> Unit,
    onTap: (() -> Unit)? = null,
    onLongPressMenu: (() -> Unit)? = null,
    onSecondaryClick: (() -> Unit)? = null,
): Modifier = composed {
    val haptics = LocalHapticFeedback.current
    val latestInstance by rememberUpdatedState(instance)
    val latestOnDrop by rememberUpdatedState(onDropFinished)
    val latestOnTap by rememberUpdatedState(onTap)
    val latestLongPress by rememberUpdatedState(onLongPressMenu)
    val latestSecondaryClick by rememberUpdatedState(onSecondaryClick)
    var coords by remember { mutableStateOf<LayoutCoordinates?>(null) }

    this
        .onGloballyPositioned { coords = it }
        .pointerInput(instance.instanceId) {
            awaitPointerEventScope {
                var secondaryPressedDown = false
                while (true) {
                    val event = awaitPointerEvent(PointerEventPass.Initial)
                    if (event.type == PointerEventType.Press && event.buttons.isSecondaryPressed) {
                        event.changes.forEach { it.consume() }
                        secondaryPressedDown = true
                        latestSecondaryClick?.invoke()
                    } else if (secondaryPressedDown && event.type == PointerEventType.Release) {
                        event.changes.forEach { it.consume() }
                        secondaryPressedDown = false
                    }
                }
            }
        }
        .pointerInput(instance.instanceId, isDesktop, allowImmediateAnyDirectionDrag) {
            val touchSlop = viewConfiguration.touchSlop
            val longPressTimeoutMs = viewConfiguration.longPressTimeoutMillis.coerceIn(350L, 500L)
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = true)
                if (currentEvent.buttons.isSecondaryPressed) {
                    down.consume()
                    return@awaitEachGesture
                }

                var dragStarted = false
                var longPressFired = false
                var totalDelta = Offset.Zero
                val pointerId = down.id
                val isTouchInteraction = !isDesktop || down.type == PointerType.Touch

                fun beginDrag(localPos: Offset) {
                    val c = coords
                    val rootPos = c?.localToRoot(localPos) ?: localPos
                    val grabOffset = if (allowImmediateAnyDirectionDrag && c != null) {
                        localPos - Offset(c.size.width / 2f, c.size.height / 2f)
                    } else {
                        Offset.Zero
                    }
                    dragController.startDrag(latestInstance, rootPos, grabOffset)
                    dragStarted = true
                }

                if (isTouchInteraction) {
                    if (allowImmediateAnyDirectionDrag) {
                        // On battlefield canvas: stationary hold opens action menu;
                        // moving past touchSlop in ANY direction immediately starts free drag.
                        val waitResult = withTimeoutOrNull(longPressTimeoutMs) {
                            while (!dragStarted) {
                                val event = awaitPointerEvent()
                                val change = event.changes.firstOrNull { it.id == pointerId } ?: break
                                if (!change.pressed) {
                                    if (!change.isConsumed) {
                                        change.consume()
                                        latestOnTap?.invoke()
                                    }
                                    return@withTimeoutOrNull false
                                }
                                if (change.isConsumed) return@withTimeoutOrNull false
                                totalDelta = change.position - down.position
                                if (totalDelta.getDistance() > touchSlop) {
                                    change.consume()
                                    beginDrag(change.position)
                                }
                            }
                            true
                        }
                        if (waitResult == false) return@awaitEachGesture
                        if (waitResult == null && !dragStarted) {
                            longPressFired = true
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            latestLongPress?.invoke()
                            while (true) {
                                val event = awaitPointerEvent()
                                val change = event.changes.firstOrNull { it.id == pointerId } ?: break
                                change.consume()
                                if (!change.pressed) break
                            }
                            return@awaitEachGesture
                        }
                    } else {
                        // In horizontal LazyRow (Hand): let horizontal swipes scroll smoothly;
                        // vertical pull starts drag; stationary hold opens action menu.
                        var abortedForScroll = false
                        val waitResult = withTimeoutOrNull(longPressTimeoutMs) {
                            while (!dragStarted && !abortedForScroll) {
                                val event = awaitPointerEvent()
                                val change = event.changes.firstOrNull { it.id == pointerId } ?: break
                                if (!change.pressed) {
                                    if (!change.isConsumed) {
                                        change.consume()
                                        latestOnTap?.invoke()
                                    }
                                    return@withTimeoutOrNull false
                                }
                                if (change.isConsumed) return@withTimeoutOrNull false
                                totalDelta = change.position - down.position
                                if (totalDelta.getDistance() > touchSlop) {
                                    if (abs(totalDelta.y) > abs(totalDelta.x) * 1.1f) {
                                        change.consume()
                                        beginDrag(change.position)
                                    } else {
                                        abortedForScroll = true
                                    }
                                }
                            }
                            true
                        }
                        if (waitResult == false || abortedForScroll) return@awaitEachGesture
                        if (waitResult == null && !dragStarted) {
                            longPressFired = true
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            latestLongPress?.invoke()
                            while (true) {
                                val event = awaitPointerEvent()
                                val change = event.changes.firstOrNull { it.id == pointerId } ?: break
                                change.consume()
                                if (!change.pressed) break
                            }
                            return@awaitEachGesture
                        }
                    }
                }

                while (!longPressFired) {
                    val event = awaitPointerEvent()
                    val change = event.changes.firstOrNull { it.id == pointerId } ?: break
                    if (!change.pressed) {
                        if (dragStarted) {
                            change.consume()
                            dragStarted = false
                            val result = dragController.finishDrag()
                            if (result != null) {
                                latestOnDrop(result.instance, result.targetZone, result.pointerInRoot, result.battlefieldPreview)
                            }
                        } else if (!change.isConsumed && totalDelta.getDistance() <= touchSlop) {
                            change.consume()
                            latestOnTap?.invoke()
                        }
                        break
                    }
                    val delta = change.positionChange()
                    if (!dragStarted) {
                        if (change.isConsumed) break
                        totalDelta = change.position - down.position
                        if (totalDelta.getDistance() > touchSlop) {
                            change.consume()
                            beginDrag(change.position)
                        }
                    } else if (delta != Offset.Zero) {
                        change.consume()
                        dragController.updateDrag(delta)
                    }
                }

                if (dragStarted) {
                    dragController.cancelDrag()
                }
            }
        }
}

/**
 * Full-screen sandbox playtest simulator combining Cockatrice simplicity with
 * ManaBox simulator features (zero time limit, zero paywall):
 * - Opening Hand view with London Mulligan & Serum Powder
 * - Free-form playmat battlefield canvas with exact drag-and-drop & auto-arrange
 * - Double-faced transform, face-down, positive/negative counters, clone
 * - Custom/DFC tokens, emblems, meld generation, dice (custom N-sided) & coin
 * - Full library menu (Draw X, Top/Bottom viewer, Scry with reorder, Mill X, Shuffle)
 * - Hold/drop over library (Top / Bottom / Shuffle in)
 * - Multi-select Zone Viewer with bulk moves and Hide & Shuffle
 */
@Composable
fun DeckPlaytestDialog(
    deckName: String,
    format: MtgFormat,
    cards: List<DeckCardView>,
    onDismiss: () -> Unit,
) {
    var state by remember(deckName, format) { mutableStateOf(PlaytestEngine.newGame(cards, format)) }
    var zoneViewerMode by remember { mutableStateOf<ZoneViewerMode?>(null) }
    var scryCount by remember { mutableStateOf<Int?>(null) }
    var countPrompt by remember { mutableStateOf<CountPromptKind?>(null) }
    var showCreateTokenDialog by remember { mutableStateOf(false) }
    var showCreateEmblemDialog by remember { mutableStateOf(false) }
    var showCreateMeldDialog by remember { mutableStateOf(false) }
    var showDiceDialog by remember { mutableStateOf(false) }
    var showHelpDialog by remember { mutableStateOf(false) }
    var showRestartConfirm by remember { mutableStateOf(false) }
    var showTopOverflowMenu by remember { mutableStateOf(false) }
    var showLibraryMenu by remember { mutableStateOf(false) }
    var showLifeControls by remember { mutableStateOf(false) }
    var activeCardSheetId by remember { mutableStateOf<Int?>(null) }
    var previewCard by remember { mutableStateOf<PlayCardInstance?>(null) }
    var pendingLibraryDropCard by remember { mutableStateOf<PlayCardInstance?>(null) }

    val isDesktop = remember { getPlatformInfo().isDesktop }
    val dragController = remember { PlaytestDragController() }

    val handleCardDrop: (PlayCardInstance, PlayZone?, Offset, BattlefieldDropPreview?) -> Unit = { droppedCard, targetZone, _, preview ->
        if (targetZone != null) {
            when {
                targetZone == PlayZone.BATTLEFIELD_PERMANENTS || targetZone == PlayZone.BATTLEFIELD_LANDS -> {
                    if (preview != null) {
                        state = PlaytestEngine.moveCardToBattlefieldPosition(
                            state = state,
                            instanceId = droppedCard.instanceId,
                            posX = preview.snappedPosX,
                            posY = preview.snappedPosY,
                            snapToGrid = true,
                        )
                    } else {
                        state = PlaytestEngine.moveCard(state, droppedCard.instanceId, targetZone, toLibraryBottom = false)
                    }
                }
                targetZone == droppedCard.zone -> Unit
                targetZone == PlayZone.LIBRARY -> {
                    if (droppedCard.zone == PlayZone.HAND && state.pendingBottomCount > 0) {
                        state = PlaytestEngine.putHandCardOnBottomForMulligan(state, droppedCard.instanceId)
                    } else {
                        pendingLibraryDropCard = droppedCard
                    }
                }
                else -> {
                    state = PlaytestEngine.moveCard(state, droppedCard.instanceId, targetZone, toLibraryBottom = false)
                }
            }
        }
    }

    val battlefieldCards = state.battlefieldCards
    val permanentsCount = battlefieldCards.count { it.zone == PlayZone.BATTLEFIELD_PERMANENTS }
    val landsCount = battlefieldCards.count { it.zone == PlayZone.BATTLEFIELD_LANDS }
    val hand = state.cardsIn(PlayZone.HAND)
    val commandZoneCards = state.cardsIn(PlayZone.COMMAND_ZONE)
    val sheetInstance = activeCardSheetId?.let { id -> state.cards.firstOrNull { it.instanceId == id } }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background,
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .onGloballyPositioned { dragController.rootOriginInWindow = it.positionInRoot() },
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    // ── Top Control Bar ──────────────────────────────────────
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        tonalElevation = 2.dp,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                        ) {
                            Text(
                                text = deckName,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.widthIn(max = 170.dp),
                            )

                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.primaryContainer,
                            ) {
                                Text(
                                    text = t("Turno ${state.turn}", "Turn ${state.turn}"),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                )
                            }

                            if (!state.isOpeningHandPhase) {
                                Button(
                                    onClick = { state = PlaytestEngine.nextTurn(state) },
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                    modifier = Modifier.height(34.dp),
                                ) {
                                    Icon(Icons.Outlined.SkipNext, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(t("Prossimo Turno", "Next Turn"), style = MaterialTheme.typography.labelMedium)
                                }

                                OutlinedButton(
                                    onClick = { state = PlaytestEngine.untapAll(state) },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                    modifier = Modifier.height(34.dp),
                                ) {
                                    Icon(Icons.AutoMirrored.Outlined.RotateLeft, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(t("Stappa", "Untap"), style = MaterialTheme.typography.labelMedium)
                                }
                            }

                            // Life & Poison pill
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 2.dp),
                                ) {
                                    IconButton(
                                        onClick = { state = PlaytestEngine.adjustLife(state, -1) },
                                        modifier = Modifier.size(28.dp),
                                    ) {
                                        Icon(Icons.Outlined.Remove, contentDescription = t("Vita -1", "Life -1"), modifier = Modifier.size(15.dp))
                                    }
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .clickable { showLifeControls = true }
                                            .padding(horizontal = 6.dp, vertical = 4.dp),
                                    ) {
                                        Icon(
                                            Icons.Outlined.Favorite,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.error,
                                            modifier = Modifier.size(14.dp),
                                        )
                                        Text(
                                            text = "${state.life}",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                        )
                                        if (state.poison > 0) {
                                            Text(
                                                text = "☠${state.poison}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.tertiary,
                                                fontWeight = FontWeight.SemiBold,
                                            )
                                        }
                                    }
                                    IconButton(
                                        onClick = { state = PlaytestEngine.adjustLife(state, 1) },
                                        modifier = Modifier.size(28.dp),
                                    ) {
                                        Icon(Icons.Outlined.Add, contentDescription = t("Vita +1", "Life +1"), modifier = Modifier.size(15.dp))
                                    }
                                }
                            }

                            // Dice / Coin dialog trigger
                            OutlinedButton(
                                onClick = { showDiceDialog = true },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                modifier = Modifier.height(34.dp),
                            ) {
                                Icon(Icons.Outlined.Casino, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = state.lastRollLabel ?: t("Dado", "Dice"),
                                    style = MaterialTheme.typography.labelMedium,
                                )
                            }

                            // Undo
                            IconButton(
                                enabled = state.canUndo,
                                onClick = { state = PlaytestEngine.undo(state) },
                                modifier = Modifier.size(34.dp),
                            ) {
                                Icon(Icons.AutoMirrored.Outlined.Undo, contentDescription = t("Annulla", "Undo"), modifier = Modifier.size(18.dp))
                            }

                            // Simulator Overflow Menu (SimulatorMenuOption)
                            Box {
                                IconButton(
                                    onClick = { showTopOverflowMenu = true },
                                    modifier = Modifier.size(34.dp),
                                ) {
                                    Icon(Icons.Outlined.MoreVert, contentDescription = t("Menu simulatore", "Simulator menu"), modifier = Modifier.size(18.dp))
                                }
                                DropdownMenu(
                                    expanded = showTopOverflowMenu,
                                    onDismissRequest = { showTopOverflowMenu = false },
                                ) {
                                    DropdownMenuItem(
                                        text = { Text(t("Crea Token", "Create Token")) },
                                        leadingIcon = { Icon(Icons.Outlined.AddBox, contentDescription = null) },
                                        onClick = {
                                            showTopOverflowMenu = false
                                            showCreateTokenDialog = true
                                        },
                                    )
                                    DropdownMenuItem(
                                        text = { Text(t("Crea Emblema", "Create Emblem")) },
                                        leadingIcon = { Icon(Icons.Outlined.WorkspacePremium, contentDescription = null) },
                                        onClick = {
                                            showTopOverflowMenu = false
                                            showCreateEmblemDialog = true
                                        },
                                    )
                                    DropdownMenuItem(
                                        text = { Text(t("Genera Meld", "Generate Meld")) },
                                        leadingIcon = { Icon(Icons.AutoMirrored.Outlined.MergeType, contentDescription = null) },
                                        onClick = {
                                            showTopOverflowMenu = false
                                            showCreateMeldDialog = true
                                        },
                                    )
                                    HorizontalDivider()
                                    DropdownMenuItem(
                                        text = { Text(t("Riordina campo", "Auto-arrange battlefield")) },
                                        leadingIcon = { Icon(Icons.Outlined.GridView, contentDescription = null) },
                                        enabled = battlefieldCards.isNotEmpty(),
                                        onClick = {
                                            showTopOverflowMenu = false
                                            state = PlaytestEngine.autoArrangeBattlefield(state)
                                        },
                                    )
                                    DropdownMenuItem(
                                        text = { Text(t("Scarta a caso", "Discard randomly")) },
                                        leadingIcon = { Icon(Icons.Outlined.DeleteOutline, contentDescription = null) },
                                        enabled = hand.isNotEmpty(),
                                        onClick = {
                                            showTopOverflowMenu = false
                                            state = PlaytestEngine.discardRandom(state)
                                        },
                                    )
                                    if (state.sideboardCount > 0) {
                                        DropdownMenuItem(
                                            text = { Text(t("Sideboard (${state.sideboardCount})", "Sideboard (${state.sideboardCount})")) },
                                            leadingIcon = { Icon(Icons.Outlined.Layers, contentDescription = null) },
                                            onClick = {
                                                showTopOverflowMenu = false
                                                zoneViewerMode = ZoneViewerMode.SIDEBOARD
                                            },
                                        )
                                    }
                                    HorizontalDivider()
                                    DropdownMenuItem(
                                        text = { Text(t("Guida simulatore", "Simulator help")) },
                                        leadingIcon = { Icon(Icons.AutoMirrored.Outlined.HelpOutline, contentDescription = null) },
                                        onClick = {
                                            showTopOverflowMenu = false
                                            showHelpDialog = true
                                        },
                                    )
                                    DropdownMenuItem(
                                        text = { Text(t("Nuova partita", "Restart game")) },
                                        leadingIcon = { Icon(Icons.Outlined.Refresh, contentDescription = null) },
                                        onClick = {
                                            showTopOverflowMenu = false
                                            showRestartConfirm = true
                                        },
                                    )
                                }
                            }

                            IconButton(
                                onClick = onDismiss,
                                modifier = Modifier.size(34.dp),
                            ) {
                                Icon(Icons.Outlined.Close, contentDescription = t("Chiudi", "Close"), modifier = Modifier.size(20.dp))
                            }
                        }
                    }

                    if (state.isOpeningHandPhase) {
                        // ── Opening Hand View (London Mulligan + Serum Powder) ──
                        PlaytestOpeningHandOverlay(
                            hand = hand,
                            mulliganCount = state.mulliganCount,
                            pendingBottomCount = state.pendingBottomCount,
                            libraryCount = state.libraryCount,
                            hasSerumPowder = state.hasSerumPowderInHand,
                            onKeep = { bottomIds ->
                                state = PlaytestEngine.keepOpeningHand(state, bottomIds)
                            },
                            onKeepAllFree = {
                                state = PlaytestEngine.finishMulliganEarly(state)
                            },
                            onMulligan = {
                                state = PlaytestEngine.mulliganLondon(state)
                            },
                            onUseSerumPowder = {
                                state = PlaytestEngine.useSerumPowder(state)
                            },
                            onPreviewCard = { previewCard = it },
                            modifier = Modifier.weight(1f).fillMaxWidth(),
                        )
                    } else {
                        // ── Active Play: Free-Form Playmat Battlefield ───────
                        val activeDrag = dragController.activeDrag
                        val hoveredZone = dragController.hoveredZone
                        val battlefieldHovered = activeDrag != null &&
                            (hoveredZone == PlayZone.BATTLEFIELD_PERMANENTS || hoveredZone == PlayZone.BATTLEFIELD_LANDS)

                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (battlefieldHovered) {
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.14f)
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerLowest
                            },
                            border = BorderStroke(
                                width = if (battlefieldHovered) 2.dp else 1.dp,
                                color = if (battlefieldHovered) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
                                },
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 8.dp)
                                .onGloballyPositioned { dragController.battlefieldBounds = it.boundsInRoot() },
                        ) {
                            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                                val canvasW = constraints.maxWidth.toFloat().coerceAtLeast(1f)
                                val canvasH = constraints.maxHeight.toFloat().coerceAtLeast(1f)
                                val cardWidthDp = if (isDesktop) 96.dp else 78.dp
                                val cardHeightDp = cardWidthDp / MTG_CARD_ASPECT_RATIO
                                val density = LocalDensity.current
                                val padPx = with(density) { 8.dp.toPx() }
                                val cardWPx = with(density) { cardWidthDp.toPx() }
                                val cardHPx = with(density) { cardHeightDp.toPx() }
                                val maxOffsetX = (canvasW - cardWPx - padPx * 2f).coerceAtLeast(1f)
                                val maxOffsetY = (canvasH - cardHPx - padPx * 2f).coerceAtLeast(1f)

                                SideEffect {
                                    dragController.battlefieldCardSizePx = Size(cardWPx, cardHPx)
                                    dragController.battlefieldPaddingPx = padPx
                                }

                                val dropPreview = dragController.computeBattlefieldDropPreview()

                                // Subtle tactical grid dots shown only while dragging over the playmat
                                if (dropPreview != null) {
                                    val dotColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.24f)
                                    Canvas(modifier = Modifier.matchParentSize()) {
                                        for (col in 0..PlaytestEngine.BATTLEFIELD_GRID_COLS step 2) {
                                            val gx = padPx + (col.toFloat() / PlaytestEngine.BATTLEFIELD_GRID_COLS) * maxOffsetX + cardWPx / 2f
                                            for (row in 0..PlaytestEngine.BATTLEFIELD_GRID_ROWS step 2) {
                                                val gy = padPx + (row.toFloat() / PlaytestEngine.BATTLEFIELD_GRID_ROWS) * maxOffsetY + cardHPx / 2f
                                                drawCircle(color = dotColor, radius = 1.8f, center = Offset(gx, gy))
                                            }
                                        }
                                    }
                                }

                                // Subtle horizontal divider between Permanents and Lands
                                HorizontalDivider(
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                                    modifier = Modifier
                                        .align(Alignment.TopCenter)
                                        .offset { IntOffset(0, (canvasH * PlaytestEngine.LAND_LANE_SPLIT_Y).roundToInt()) },
                                )

                                // Subtle lane watermarks
                                Text(
                                    text = t("Permanenti ($permanentsCount)", "Permanents ($permanentsCount)"),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                                    modifier = Modifier.align(Alignment.TopStart).padding(10.dp),
                                )
                                Text(
                                    text = t("Terre ($landsCount)", "Lands ($landsCount)"),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                                    modifier = Modifier
                                        .align(Alignment.TopStart)
                                        .offset {
                                            IntOffset(
                                                x = 10,
                                                y = (canvasH * PlaytestEngine.LAND_LANE_SPLIT_Y).roundToInt() + 6,
                                            )
                                        },
                                )

                                if (battlefieldCards.isEmpty()) {
                                    Text(
                                        text = t(
                                            "Trascina carte dalla mano ovunque sul campo o tocca una carta per giocarla.",
                                            "Drag cards from hand anywhere onto the battlefield or tap a card to play it.",
                                        ),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.align(Alignment.Center).padding(horizontal = 24.dp),
                                    )
                                }

                                battlefieldCards.forEach { instance ->
                                    val xPx = (padPx + instance.posX * maxOffsetX).roundToInt()
                                    val yPx = (padPx + instance.posY * maxOffsetY).roundToInt()
                                    PlaytestBattlefieldCardTile(
                                        instance = instance,
                                        cardWidthDp = cardWidthDp,
                                        isDesktop = isDesktop,
                                        dragController = dragController,
                                        onDropFinished = handleCardDrop,
                                        onToggleTap = { state = PlaytestEngine.toggleTap(state, instance.instanceId) },
                                        onOpenSheet = { activeCardSheetId = instance.instanceId },
                                        modifier = Modifier
                                            .zIndex(instance.zOrder.toFloat())
                                            .offset { IntOffset(xPx, yPx) },
                                    )
                                }

                                // Translucent landing preview showing exact snapped drop slot on the playmat
                                if (dropPreview != null && activeDrag != null) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .zIndex(9000f)
                                            .offset { IntOffset(dropPreview.xPx, dropPreview.yPx) }
                                            .width(cardWidthDp)
                                            .aspectRatio(MTG_CARD_ASPECT_RATIO)
                                            .graphicsLayer {
                                                rotationZ = if (activeDrag.instance.isTapped) 90f else 0f
                                            }
                                            .clip(RoundedCornerShape(8.dp))
                                            .border(2.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(8.dp)),
                                    ) {
                                        PlaytestCardArtSurface(
                                            instance = activeDrag.instance,
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .alpha(0.50f),
                                        )
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)),
                                        )
                                    }
                                }
                            }
                        }

                        // ── Bottom Dock (Zones + Hand) ───────────────────────
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            tonalElevation = 3.dp,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                ) {
                                    // Library pile + full SimLibraryActionsMenu
                                    Box {
                                        val libraryHovered = dragController.hoveredZone == PlayZone.LIBRARY &&
                                            dragController.activeDrag?.instance?.zone != PlayZone.LIBRARY
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = if (libraryHovered) {
                                                MaterialTheme.colorScheme.primaryContainer
                                            } else {
                                                MaterialTheme.colorScheme.secondaryContainer
                                            },
                                            border = BorderStroke(
                                                if (libraryHovered) 2.dp else 1.dp,
                                                if (libraryHovered) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                            ),
                                            modifier = Modifier
                                                .onGloballyPositioned { dragController.registerDropZone(PlayZone.LIBRARY, it.boundsInRoot()) }
                                                .clickable { state = PlaytestEngine.draw(state, 1) },
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier.padding(start = 10.dp, end = 2.dp, top = 4.dp, bottom = 4.dp),
                                            ) {
                                                Icon(
                                                    Icons.Outlined.Layers,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                                    modifier = Modifier.size(16.dp),
                                                )
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(
                                                    text = t("Grimorio (${state.libraryCount})", "Library (${state.libraryCount})"),
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                                )
                                                IconButton(
                                                    onClick = { showLibraryMenu = true },
                                                    modifier = Modifier.size(26.dp),
                                                ) {
                                                    Icon(Icons.Outlined.MoreVert, contentDescription = t("Azioni grimorio", "Library actions"), modifier = Modifier.size(16.dp))
                                                }
                                            }
                                        }
                                        DropdownMenu(
                                            expanded = showLibraryMenu,
                                            onDismissRequest = { showLibraryMenu = false },
                                        ) {
                                            DropdownMenuItem(
                                                text = { Text(t("Pesca 1", "Draw 1")) },
                                                leadingIcon = { Icon(Icons.Outlined.Style, contentDescription = null) },
                                                enabled = state.libraryCount > 0,
                                                onClick = {
                                                    state = PlaytestEngine.draw(state, 1)
                                                    showLibraryMenu = false
                                                },
                                            )
                                            DropdownMenuItem(
                                                text = { Text(t("Pesca X...", "Draw X...")) },
                                                enabled = state.libraryCount > 0,
                                                onClick = {
                                                    countPrompt = CountPromptKind.DRAW
                                                    showLibraryMenu = false
                                                },
                                            )
                                            DropdownMenuItem(
                                                text = { Text(t("Cerca / Guarda Grimorio", "Search / View Library")) },
                                                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                                                onClick = {
                                                    zoneViewerMode = ZoneViewerMode.LIBRARY_TOP
                                                    showLibraryMenu = false
                                                },
                                            )
                                            DropdownMenuItem(
                                                text = { Text(t("Guarda fondo grimorio", "View bottom of library")) },
                                                leadingIcon = { Icon(Icons.Outlined.ArrowDownward, contentDescription = null) },
                                                enabled = state.libraryCount > 0,
                                                onClick = {
                                                    zoneViewerMode = ZoneViewerMode.LIBRARY_BOTTOM
                                                    showLibraryMenu = false
                                                },
                                            )
                                            HorizontalDivider()
                                            DropdownMenuItem(
                                                text = { Text(t("Profetizza 1 (Scry 1)", "Scry 1")) },
                                                enabled = state.libraryCount > 0,
                                                onClick = {
                                                    scryCount = 1
                                                    showLibraryMenu = false
                                                },
                                            )
                                            DropdownMenuItem(
                                                text = { Text(t("Profetizza 2 (Scry 2)", "Scry 2")) },
                                                enabled = state.libraryCount > 0,
                                                onClick = {
                                                    scryCount = 2
                                                    showLibraryMenu = false
                                                },
                                            )
                                            DropdownMenuItem(
                                                text = { Text(t("Profetizza 3 (Scry 3)", "Scry 3")) },
                                                enabled = state.libraryCount > 0,
                                                onClick = {
                                                    scryCount = 3
                                                    showLibraryMenu = false
                                                },
                                            )
                                            DropdownMenuItem(
                                                text = { Text(t("Profetizza X...", "Scry X...")) },
                                                enabled = state.libraryCount > 0,
                                                onClick = {
                                                    countPrompt = CountPromptKind.SCRY
                                                    showLibraryMenu = false
                                                },
                                            )
                                            HorizontalDivider()
                                            DropdownMenuItem(
                                                text = { Text(t("Macina 1 (Mill 1)", "Mill 1")) },
                                                enabled = state.libraryCount > 0,
                                                onClick = {
                                                    state = PlaytestEngine.mill(state, 1)
                                                    showLibraryMenu = false
                                                },
                                            )
                                            DropdownMenuItem(
                                                text = { Text(t("Macina 3 (Mill 3)", "Mill 3")) },
                                                enabled = state.libraryCount > 0,
                                                onClick = {
                                                    state = PlaytestEngine.mill(state, 3)
                                                    showLibraryMenu = false
                                                },
                                            )
                                            DropdownMenuItem(
                                                text = { Text(t("Macina X...", "Mill X...")) },
                                                enabled = state.libraryCount > 0,
                                                onClick = {
                                                    countPrompt = CountPromptKind.MILL
                                                    showLibraryMenu = false
                                                },
                                            )
                                            HorizontalDivider()
                                            DropdownMenuItem(
                                                text = { Text(t("Mescola", "Shuffle")) },
                                                leadingIcon = { Icon(Icons.Outlined.Shuffle, contentDescription = null) },
                                                enabled = state.libraryCount > 1,
                                                onClick = {
                                                    state = PlaytestEngine.shuffleLibrary(state)
                                                    showLibraryMenu = false
                                                },
                                            )
                                            DropdownMenuItem(
                                                text = { Text(t("Mulligan (London)", "Mulligan (London)")) },
                                                enabled = state.mulliganCount < 6,
                                                onClick = {
                                                    state = PlaytestEngine.mulliganLondon(state)
                                                    showLibraryMenu = false
                                                },
                                            )
                                        }
                                    }

                                    PlaytestZoneChip(
                                        zone = PlayZone.GRAVEYARD,
                                        label = t("Cimitero (${state.graveyardCount})", "Graveyard (${state.graveyardCount})"),
                                        dragController = dragController,
                                        onClick = { zoneViewerMode = ZoneViewerMode.GRAVEYARD },
                                    )
                                    PlaytestZoneChip(
                                        zone = PlayZone.EXILE,
                                        label = t("Esilio (${state.exileCount})", "Exile (${state.exileCount})"),
                                        dragController = dragController,
                                        onClick = { zoneViewerMode = ZoneViewerMode.EXILE },
                                    )
                                    if (format.usesCommander || state.commandZoneCount > 0) {
                                        DisposableEffect(Unit) {
                                            onDispose { dragController.unregisterDropZone(PlayZone.COMMAND_ZONE) }
                                        }
                                        PlaytestZoneChip(
                                            zone = PlayZone.COMMAND_ZONE,
                                            label = t("Comando (${state.commandZoneCount})", "Command (${state.commandZoneCount})"),
                                            highlighted = state.commandZoneCount > 0,
                                            dragController = dragController,
                                            onClick = { zoneViewerMode = ZoneViewerMode.COMMAND_ZONE },
                                        )
                                    }
                                    if (state.sideboardCount > 0) {
                                        DisposableEffect(Unit) {
                                            onDispose { dragController.unregisterDropZone(PlayZone.SIDEBOARD) }
                                        }
                                        PlaytestZoneChip(
                                            zone = PlayZone.SIDEBOARD,
                                            label = t("Sideboard (${state.sideboardCount})", "Sideboard (${state.sideboardCount})"),
                                            dragController = dragController,
                                            onClick = { zoneViewerMode = ZoneViewerMode.SIDEBOARD },
                                        )
                                    }
                                    if (hand.isNotEmpty()) {
                                        OutlinedButton(
                                            onClick = { state = PlaytestEngine.discardRandom(state) },
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                            modifier = Modifier.height(32.dp),
                                        ) {
                                            Icon(Icons.Outlined.DeleteOutline, contentDescription = null, modifier = Modifier.size(14.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(t("Scarta a caso", "Discard random"), style = MaterialTheme.typography.labelSmall)
                                        }
                                    }
                                }

                                val handHovered = dragController.hoveredZone == PlayZone.HAND &&
                                    dragController.activeDrag?.instance?.zone != PlayZone.HAND
                                val commanderYellow = Color(0xFFFACC15)
                                Row(
                                    verticalAlignment = Alignment.Top,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    if (commandZoneCards.isNotEmpty()) {
                                        Column(
                                            verticalArrangement = Arrangement.spacedBy(4.dp),
                                            modifier = Modifier.padding(vertical = 4.dp),
                                        ) {
                                            Surface(
                                                shape = RoundedCornerShape(6.dp),
                                                color = commanderYellow,
                                            ) {
                                                Text(
                                                    text = t("Comando", "Command"),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = Color(0xFF1A1400),
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
                                                )
                                            }
                                            Row(
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                modifier = Modifier
                                                    .widthIn(max = if (isDesktop) 260.dp else 132.dp)
                                                    .horizontalScroll(rememberScrollState())
                                                    .padding(vertical = 2.dp),
                                            ) {
                                                commandZoneCards.forEach { commander ->
                                                    PlaytestHandCardTile(
                                                        instance = commander,
                                                        isDesktop = isDesktop,
                                                        dragController = dragController,
                                                        onDropFinished = handleCardDrop,
                                                        onTapPreview = { activeCardSheetId = commander.instanceId },
                                                        highlightBorderColor = commanderYellow,
                                                        badgeLabel = "CMD",
                                                        allowAnyDirectionDrag = commandZoneCards.size <= 1,
                                                    )
                                                }
                                            }
                                        }
                                        Box(
                                            modifier = Modifier
                                                .padding(top = 22.dp)
                                                .width(1.dp)
                                                .height(112.dp)
                                                .background(commanderYellow.copy(alpha = 0.45f)),
                                        )
                                    }

                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(if (handHovered) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f) else Color.Transparent)
                                            .border(
                                                width = if (handHovered) 2.dp else 0.dp,
                                                color = if (handHovered) MaterialTheme.colorScheme.primary else Color.Transparent,
                                                shape = RoundedCornerShape(10.dp),
                                            )
                                            .onGloballyPositioned { dragController.registerDropZone(PlayZone.HAND, it.boundsInRoot()) }
                                            .padding(horizontal = 4.dp, vertical = 4.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        Text(
                                            text = t("Mano (${hand.size})", "Hand (${hand.size})"),
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                        if (hand.isEmpty()) {
                                            Box(
                                                contentAlignment = Alignment.CenterStart,
                                                modifier = Modifier.fillMaxWidth().height(72.dp),
                                            ) {
                                                Text(
                                                    text = t("Mano vuota. Tocca Grimorio per pescare.", "Empty hand. Tap Library to draw."),
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                )
                                            }
                                        } else {
                                            LazyRow(
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                contentPadding = PaddingValues(vertical = 2.dp),
                                                modifier = Modifier.fillMaxWidth(),
                                            ) {
                                                items(hand, key = { it.instanceId }) { instance ->
                                                    PlaytestHandCardTile(
                                                        instance = instance,
                                                        isDesktop = isDesktop,
                                                        dragController = dragController,
                                                        onDropFinished = handleCardDrop,
                                                        onTapPreview = { activeCardSheetId = instance.instanceId },
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // ── Floating Drag Ghost Overlay ──────────────────────────────
                val activeDrag = dragController.activeDrag
                if (activeDrag != null) {
                    val density = LocalDensity.current
                    val ghostWidthDp = 84.dp
                    val ghostHeightDp = 117.dp
                    val halfW = with(density) { (ghostWidthDp / 2).toPx() }
                    val halfH = with(density) { (ghostHeightDp / 2).toPx() }
                    val localPos = activeDrag.pointerInRoot - dragController.rootOriginInWindow
                    val targetZone = dragController.hoveredZone

                    val ghostX = (localPos.x - activeDrag.grabOffsetFromCenter.x - halfW).roundToInt()
                    val ghostY = (localPos.y - activeDrag.grabOffsetFromCenter.y - halfH).roundToInt()

                    Box(
                        modifier = Modifier
                            .zIndex(9999f)
                            .offset { IntOffset(x = ghostX, y = ghostY) },
                    ) {
                        if (targetZone != null) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.primary,
                                shadowElevation = 4.dp,
                                modifier = Modifier
                                    .align(Alignment.TopCenter)
                                    .offset(y = (-26).dp),
                            ) {
                                Text(
                                    text = "→ " + when (targetZone) {
                                        PlayZone.LIBRARY -> t("Grimorio", "Library")
                                        PlayZone.HAND -> t("Mano", "Hand")
                                        PlayZone.BATTLEFIELD_PERMANENTS -> t("Permanenti", "Permanents")
                                        PlayZone.BATTLEFIELD_LANDS -> t("Terre", "Lands")
                                        PlayZone.GRAVEYARD -> t("Cimitero", "Graveyard")
                                        PlayZone.EXILE -> t("Esilio", "Exile")
                                        PlayZone.COMMAND_ZONE -> t("Comando", "Command")
                                        PlayZone.SIDEBOARD -> t("Sideboard", "Sideboard")
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                )
                            }
                        }
                        Box(
                            modifier = Modifier
                                .width(ghostWidthDp)
                                .aspectRatio(MTG_CARD_ASPECT_RATIO)
                                .graphicsLayer {
                                    scaleX = 1.06f
                                    scaleY = 1.06f
                                }
                                .shadow(12.dp, RoundedCornerShape(8.dp)),
                        ) {
                            PlaytestCardArtSurface(instance = activeDrag.instance, modifier = Modifier.fillMaxSize())
                        }
                    }
                }
            }
        }
    }

    // ── Sub-Dialogs ──────────────────────────────────────────────────────────

    zoneViewerMode?.let { mode ->
        val viewerCards = when (mode) {
            ZoneViewerMode.LIBRARY_TOP -> state.cardsIn(PlayZone.LIBRARY)
            ZoneViewerMode.LIBRARY_BOTTOM -> PlaytestEngine.peekBottomLibrary(state, state.libraryCount)
            ZoneViewerMode.GRAVEYARD -> state.cardsIn(PlayZone.GRAVEYARD)
            ZoneViewerMode.EXILE -> state.cardsIn(PlayZone.EXILE)
            ZoneViewerMode.COMMAND_ZONE -> state.cardsIn(PlayZone.COMMAND_ZONE)
            ZoneViewerMode.SIDEBOARD -> state.cardsIn(PlayZone.SIDEBOARD)
        }
        val baseZone = when (mode) {
            ZoneViewerMode.LIBRARY_TOP, ZoneViewerMode.LIBRARY_BOTTOM -> PlayZone.LIBRARY
            ZoneViewerMode.GRAVEYARD -> PlayZone.GRAVEYARD
            ZoneViewerMode.EXILE -> PlayZone.EXILE
            ZoneViewerMode.COMMAND_ZONE -> PlayZone.COMMAND_ZONE
            ZoneViewerMode.SIDEBOARD -> PlayZone.SIDEBOARD
        }
        PlaytestZoneViewerDialog(
            mode = mode,
            zone = baseZone,
            cards = viewerCards,
            showCommanderOption = format.usesCommander || state.commandZoneCount > 0,
            onMoveBulk = { ids, targetZone, bottom ->
                state = PlaytestEngine.moveCardsBulk(state, ids, targetZone, bottom)
            },
            onHideAndShuffle = {
                state = PlaytestEngine.shuffleLibrary(state)
                zoneViewerMode = null
            },
            onPreview = { inst -> previewCard = inst },
            onOpenActions = { inst -> activeCardSheetId = inst.instanceId },
            onDismiss = { zoneViewerMode = null },
        )
    }

    scryCount?.let { count ->
        val topCards = remember(count, state.cards) { PlaytestEngine.peekTopLibrary(state, count) }
        PlaytestScryDialog(
            cards = topCards,
            onConfirm = { keepTop, putBottom ->
                state = PlaytestEngine.applyScry(state, keepTop, putBottom)
                scryCount = null
            },
            onDismiss = { scryCount = null },
        )
    }

    countPrompt?.let { kind ->
        PlaytestCountPromptDialog(
            kind = kind,
            maxCount = state.libraryCount.coerceAtLeast(1),
            onConfirm = { n ->
                when (kind) {
                    CountPromptKind.DRAW -> state = PlaytestEngine.draw(state, n)
                    CountPromptKind.SCRY -> scryCount = n
                    CountPromptKind.MILL -> state = PlaytestEngine.mill(state, n)
                }
                countPrompt = null
            },
            onDismiss = { countPrompt = null },
        )
    }

    if (showCreateTokenDialog) {
        PlaytestCreateTokenDialog(
            onCreate = { name, stats, backName, backStats ->
                state = PlaytestEngine.createToken(state, name, stats, backName, backStats)
                showCreateTokenDialog = false
            },
            onDismiss = { showCreateTokenDialog = false },
        )
    }

    if (showCreateEmblemDialog) {
        PlaytestCreateEmblemDialog(
            onCreate = { name, effect ->
                state = PlaytestEngine.createEmblem(state, name, effect)
                showCreateEmblemDialog = false
            },
            onDismiss = { showCreateEmblemDialog = false },
        )
    }

    if (showCreateMeldDialog) {
        PlaytestCreateMeldDialog(
            battlefieldCards = battlefieldCards.filterNot { it.isGeneratedObject },
            deckCardNames = remember(cards) { cards.map { it.cardName.lowercase() }.toSet() },
            onCreate = { name, stats, effect, consumeIds ->
                state = PlaytestEngine.createMeld(state, name, stats, effect, consumeIds)
                showCreateMeldDialog = false
            },
            onDismiss = { showCreateMeldDialog = false },
        )
    }

    if (showDiceDialog) {
        PlaytestDiceDialog(
            lastRollLabel = state.lastRollLabel,
            onRollDie = { sides -> state = PlaytestEngine.rollDie(state, sides) },
            onFlipCoin = { state = PlaytestEngine.flipCoin(state) },
            onDismiss = { showDiceDialog = false },
        )
    }

    if (showHelpDialog) {
        PlaytestHelpDialog(onDismiss = { showHelpDialog = false })
    }

    if (showLifeControls) {
        AlertDialog(
            onDismissRequest = { showLifeControls = false },
            title = { Text(t("Punti Vita & Veleno", "Life & Poison")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(t("Vita", "Life"), fontWeight = FontWeight.SemiBold)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            OutlinedButton(onClick = { state = PlaytestEngine.adjustLife(state, -5) }, contentPadding = PaddingValues(horizontal = 8.dp)) { Text("-5") }
                            Text("${state.life}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            OutlinedButton(onClick = { state = PlaytestEngine.adjustLife(state, 5) }, contentPadding = PaddingValues(horizontal = 8.dp)) { Text("+5") }
                        }
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(t("Segnalini Veleno", "Poison Counters"), fontWeight = FontWeight.SemiBold)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            OutlinedButton(onClick = { state = PlaytestEngine.adjustPoison(state, -1) }, contentPadding = PaddingValues(horizontal = 10.dp)) { Text("-1") }
                            Text("${state.poison}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            OutlinedButton(onClick = { state = PlaytestEngine.adjustPoison(state, 1) }, contentPadding = PaddingValues(horizontal = 10.dp)) { Text("+1") }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showLifeControls = false }) { Text(t("Chiudi", "Close")) }
            },
        )
    }

    if (showRestartConfirm) {
        AlertDialog(
            onDismissRequest = { showRestartConfirm = false },
            title = { Text(t("Riavviare la partita?", "Restart game?")) },
            text = {
                Text(
                    t(
                        "Tutte le carte verranno rimescolate nel grimorio e pescherai una nuova mano iniziale da 7.",
                        "All cards will be shuffled back into the library and you will draw a new opening hand of 7.",
                    ),
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        state = PlaytestEngine.newGame(cards, format)
                        activeCardSheetId = null
                        showRestartConfirm = false
                    },
                ) { Text(t("Riavvia", "Restart")) }
            },
            dismissButton = {
                TextButton(onClick = { showRestartConfirm = false }) { Text(t("Annulla", "Cancel")) }
            },
        )
    }

    // SimLibraryCardOverActions
    pendingLibraryDropCard?.let { inst ->
        AlertDialog(
            onDismissRequest = { pendingLibraryDropCard = null },
            title = { Text(t("Posiziona nel Grimorio", "Put in Library")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(inst.activeDisplayName, fontWeight = FontWeight.SemiBold)
                    Button(
                        onClick = {
                            state = PlaytestEngine.moveCard(state, inst.instanceId, PlayZone.LIBRARY, toLibraryBottom = false)
                            pendingLibraryDropCard = null
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(Icons.Outlined.ArrowUpward, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(t("In cima al grimorio", "On top of library"))
                    }
                    OutlinedButton(
                        onClick = {
                            state = PlaytestEngine.moveCard(state, inst.instanceId, PlayZone.LIBRARY, toLibraryBottom = true)
                            pendingLibraryDropCard = null
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(Icons.Outlined.ArrowDownward, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(t("In fondo al grimorio", "On bottom of library"))
                    }
                    OutlinedButton(
                        onClick = {
                            state = PlaytestEngine.shuffleCardIntoLibrary(state, inst.instanceId)
                            pendingLibraryDropCard = null
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(Icons.Outlined.Shuffle, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(t("Mescola nel grimorio", "Shuffle into library"))
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { pendingLibraryDropCard = null }) { Text(t("Annulla", "Cancel")) }
            },
        )
    }

    sheetInstance?.let { inst ->
        PlaytestCardActionSheetDialog(
            instance = inst,
            showCommanderOption = format.usesCommander || state.commandZoneCount > 0,
            onToggleTap = { state = PlaytestEngine.toggleTap(state, inst.instanceId) },
            onAdjustCounters = { delta -> state = PlaytestEngine.adjustCounters(state, inst.instanceId, delta) },
            onToggleTransform = { state = PlaytestEngine.toggleTransform(state, inst.instanceId) },
            onToggleFaceDown = { state = PlaytestEngine.toggleFaceDown(state, inst.instanceId) },
            onClone = { state = PlaytestEngine.cloneCard(state, inst.instanceId) },
            onPlayFromHand = { faceDown, castToGy ->
                state = PlaytestEngine.playFromHand(state, inst.instanceId, faceDown, castToGy)
                activeCardSheetId = null
            },
            onMove = { zone, bottom ->
                state = PlaytestEngine.moveCard(state, inst.instanceId, zone, bottom)
                activeCardSheetId = null
            },
            onShuffleIntoLibrary = {
                state = PlaytestEngine.shuffleCardIntoLibrary(state, inst.instanceId)
                activeCardSheetId = null
            },
            onRemoveGenerated = {
                state = PlaytestEngine.removeGeneratedObject(state, inst.instanceId)
                activeCardSheetId = null
            },
            onDismiss = { activeCardSheetId = null },
        )
    }

    previewCard?.let { inst ->
        PlaytestCardPreviewDialog(instance = inst, onDismiss = { previewCard = null })
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PlaytestOpeningHandOverlay(
    hand: List<PlayCardInstance>,
    mulliganCount: Int,
    pendingBottomCount: Int,
    libraryCount: Int,
    hasSerumPowder: Boolean,
    onKeep: (List<Int>) -> Unit,
    onKeepAllFree: () -> Unit,
    onMulligan: () -> Unit,
    onUseSerumPowder: () -> Unit,
    onPreviewCard: (PlayCardInstance) -> Unit,
    modifier: Modifier = Modifier,
) {
    var selectedBottomIds by remember(hand, pendingBottomCount) { mutableStateOf(emptySet<Int>()) }
    var serumPowderWarning by remember(hand, pendingBottomCount) { mutableStateOf(false) }
    val landsInHand = hand.count { it.isLand }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
    ) {
        Text(
            text = t("Mano Iniziale", "Opening Hand"),
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
        )
        Text(
            text = t(
                "${hand.size} carte ($landsInHand terre) · Mulligan effettuati: $mulliganCount · Grimorio: $libraryCount",
                "${hand.size} cards ($landsInHand lands) · Mulligans: $mulliganCount · Library: $libraryCount",
            ),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        if (pendingBottomCount > 0) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.tertiaryContainer,
            ) {
                Text(
                    text = t(
                        "London Mulligan: seleziona $pendingBottomCount carta/e da mettere in fondo al grimorio (${selectedBottomIds.size}/$pendingBottomCount).",
                        "London Mulligan: select $pendingBottomCount card(s) to put on the bottom of your library (${selectedBottomIds.size}/$pendingBottomCount).",
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                )
            }
        }

        if (serumPowderWarning) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.errorContainer,
            ) {
                Text(
                    text = t(
                        "Non puoi mettere Serum Powder in fondo se hai intenzione di usarlo.",
                        "You cannot move Serum Powder to the bottom if you are going to use it.",
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                )
            }
        }

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            hand.forEach { inst ->
                val isSelectedBottom = inst.instanceId in selectedBottomIds
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.width(126.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(MTG_CARD_ASPECT_RATIO)
                            .clip(RoundedCornerShape(10.dp))
                            .then(
                                if (isSelectedBottom) {
                                    Modifier.border(3.dp, MaterialTheme.colorScheme.error, RoundedCornerShape(10.dp))
                                } else {
                                    Modifier
                                },
                            )
                            .clickable {
                                if (pendingBottomCount > 0) {
                                    serumPowderWarning = false
                                    selectedBottomIds = if (isSelectedBottom) {
                                        selectedBottomIds - inst.instanceId
                                    } else if (selectedBottomIds.size < pendingBottomCount) {
                                        selectedBottomIds + inst.instanceId
                                    } else {
                                        selectedBottomIds
                                    }
                                } else {
                                    onPreviewCard(inst)
                                }
                            },
                    ) {
                        PlaytestCardArtSurface(
                            instance = inst,
                            modifier = Modifier.fillMaxSize().alpha(if (isSelectedBottom) 0.55f else 1f),
                        )
                        if (isSelectedBottom) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = MaterialTheme.colorScheme.error,
                                modifier = Modifier.align(Alignment.Center),
                            ) {
                                Text(
                                    text = t("FONDO", "BOTTOM"),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onError,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                )
                            }
                        }
                    }
                    Text(
                        text = inst.activeDisplayName,
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (pendingBottomCount > 0) {
                Button(
                    enabled = selectedBottomIds.size == pendingBottomCount,
                    onClick = { onKeep(selectedBottomIds.toList()) },
                ) {
                    Icon(Icons.Outlined.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(t("Conferma e Tieni", "Confirm & Keep"))
                }
                FilledTonalButton(onClick = onKeepAllFree) {
                    Text(t("Tieni tutte (Gratis)", "Keep all (Free)"))
                }
            } else {
                Button(onClick = { onKeep(emptyList()) }) {
                    Icon(Icons.Outlined.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(t("Tieni Mano", "Keep Hand"))
                }
            }

            OutlinedButton(
                enabled = mulliganCount < 6,
                onClick = onMulligan,
            ) {
                Icon(Icons.Outlined.Shuffle, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(t("Mulligan (London)", "Mulligan (London)"))
            }

            if (hasSerumPowder) {
                OutlinedButton(
                    onClick = {
                        val powderSelectedForBottom = hand.any {
                            it.instanceId in selectedBottomIds &&
                                it.displayName.equals("Serum Powder", ignoreCase = true)
                        }
                        if (powderSelectedForBottom) {
                            serumPowderWarning = true
                        } else {
                            serumPowderWarning = false
                            onUseSerumPowder()
                        }
                    },
                ) {
                    Icon(Icons.Outlined.AutoFixHigh, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(t("Usa Serum Powder", "Use Serum Powder"))
                }
            }
        }
    }
}

@Composable
private fun PlaytestZoneChip(
    zone: PlayZone,
    label: String,
    highlighted: Boolean = false,
    dragController: PlaytestDragController,
    onClick: () -> Unit,
) {
    val isDropHovered = dragController.hoveredZone == zone &&
        dragController.activeDrag?.instance?.zone != zone
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (isDropHovered || highlighted) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(
            if (isDropHovered) 2.dp else 1.dp,
            when {
                isDropHovered -> MaterialTheme.colorScheme.primary
                highlighted -> MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                else -> MaterialTheme.colorScheme.outlineVariant
            },
        ),
        modifier = Modifier
            .onGloballyPositioned { dragController.registerDropZone(zone, it.boundsInRoot()) }
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Medium,
            color = if (isDropHovered || highlighted) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
        )
    }
}

@Composable
private fun PlaytestBattlefieldCardTile(
    instance: PlayCardInstance,
    cardWidthDp: androidx.compose.ui.unit.Dp,
    isDesktop: Boolean,
    dragController: PlaytestDragController,
    onDropFinished: (PlayCardInstance, PlayZone?, Offset, BattlefieldDropPreview?) -> Unit,
    onToggleTap: () -> Unit,
    onOpenSheet: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val rotation by animateFloatAsState(
        targetValue = if (instance.isTapped) 90f else 0f,
        animationSpec = tween(durationMillis = 180),
        label = "playtest_card_tap",
    )
    val isBeingDragged = dragController.activeDrag?.instance?.instanceId == instance.instanceId

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .width(cardWidthDp)
            .aspectRatio(MTG_CARD_ASPECT_RATIO)
            .alpha(if (isBeingDragged) 0.25f else 1f)
            .playtestCardDrag(
                instance = instance,
                isDesktop = isDesktop,
                dragController = dragController,
                allowImmediateAnyDirectionDrag = true,
                onDropFinished = onDropFinished,
                onTap = onToggleTap,
                onLongPressMenu = onOpenSheet,
                onSecondaryClick = onOpenSheet,
            ),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { rotationZ = rotation }
                .clip(RoundedCornerShape(8.dp)),
        ) {
            PlaytestCardArtSurface(instance = instance, modifier = Modifier.fillMaxSize())
        }

        if (instance.counters != 0) {
            Surface(
                shape = CircleShape,
                color = if (instance.counters > 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                modifier = Modifier.align(Alignment.BottomStart).padding(3.dp),
            ) {
                Text(
                    text = if (instance.counters > 0) "+${instance.counters}" else "${instance.counters}",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (instance.counters > 0) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onError,
                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                )
            }
        }

        Surface(
            shape = CircleShape,
            color = Color.Black.copy(alpha = 0.65f),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(3.dp)
                .size(22.dp)
                .clip(CircleShape)
                .clickable(onClick = onOpenSheet),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    Icons.Outlined.MoreVert,
                    contentDescription = t("Azioni carta", "Card actions"),
                    tint = Color.White,
                    modifier = Modifier.size(13.dp),
                )
            }
        }
    }
}

@Composable
private fun PlaytestHandCardTile(
    instance: PlayCardInstance,
    isDesktop: Boolean,
    dragController: PlaytestDragController,
    onDropFinished: (PlayCardInstance, PlayZone?, Offset, BattlefieldDropPreview?) -> Unit,
    onTapPreview: () -> Unit,
    highlightBorderColor: Color? = null,
    badgeLabel: String? = null,
    allowAnyDirectionDrag: Boolean = false,
) {
    val isBeingDragged = dragController.activeDrag?.instance?.instanceId == instance.instanceId
    Box(
        modifier = Modifier
            .width(84.dp)
            .aspectRatio(MTG_CARD_ASPECT_RATIO)
            .alpha(if (isBeingDragged) 0.25f else 1f)
            .then(
                if (highlightBorderColor != null) {
                    Modifier.border(
                        width = 2.5.dp,
                        color = highlightBorderColor,
                        shape = RoundedCornerShape(9.dp),
                    )
                } else {
                    Modifier
                },
            )
            .clip(RoundedCornerShape(8.dp))
            .playtestCardDrag(
                instance = instance,
                isDesktop = isDesktop,
                dragController = dragController,
                allowImmediateAnyDirectionDrag = allowAnyDirectionDrag,
                onDropFinished = onDropFinished,
                onTap = onTapPreview,
                onLongPressMenu = onTapPreview,
                onSecondaryClick = onTapPreview,
            ),
    ) {
        PlaytestCardArtSurface(instance = instance, modifier = Modifier.fillMaxSize())
        if (highlightBorderColor != null && badgeLabel != null) {
            Surface(
                shape = RoundedCornerShape(4.dp),
                color = highlightBorderColor,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 3.dp),
            ) {
                Text(
                    text = badgeLabel,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color(0xFF1A1400),
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
                )
            }
        }
    }
}

@Composable
private fun PlaytestCardArtSurface(
    instance: PlayCardInstance,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(7.dp)
    when {
        instance.isFaceDown -> {
            Surface(
                shape = shape,
                color = MaterialTheme.colorScheme.secondaryContainer,
                border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outline),
                modifier = modifier,
            ) {
                Column(
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.fillMaxSize().padding(6.dp),
                ) {
                    Icon(Icons.Outlined.Layers, contentDescription = null, tint = MaterialTheme.colorScheme.onSecondaryContainer, modifier = Modifier.size(20.dp))
                    Text(t("Coperta", "Face down"), style = MaterialTheme.typography.labelSmall, textAlign = TextAlign.Center)
                }
            }
        }

        instance.isEmblem -> {
            Surface(
                shape = shape,
                color = MaterialTheme.colorScheme.secondaryContainer,
                border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.secondary),
                modifier = modifier,
            ) {
                Column(
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.fillMaxSize().padding(5.dp),
                ) {
                    Text(t("EMBLEMA", "EMBLEM"), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.75f))
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = instance.activeDisplayName,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center,
                    )
                    instance.customEffectText?.takeIf { it.isNotBlank() }?.let { eff ->
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(eff, style = MaterialTheme.typography.labelSmall, maxLines = 2, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center, modifier = Modifier.alpha(0.8f))
                    }
                }
            }
        }

        instance.isMeld -> {
            Surface(
                shape = shape,
                color = MaterialTheme.colorScheme.primaryContainer,
                border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary),
                modifier = modifier,
            ) {
                Column(
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.fillMaxSize().padding(5.dp),
                ) {
                    Text("MELD", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.75f))
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = instance.activeDisplayName,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center,
                    )
                    instance.activeStats?.takeIf { it.isNotBlank() }?.let { st ->
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(st, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        instance.isToken && instance.activeImageUrl.isNullOrBlank() -> {
            Surface(
                shape = shape,
                color = MaterialTheme.colorScheme.tertiaryContainer,
                border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.65f)),
                modifier = modifier,
            ) {
                Column(
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.fillMaxSize().padding(5.dp),
                ) {
                    Text(
                        text = if (instance.hasBackFace) t("TOKEN ⇄", "TOKEN ⇄") else "TOKEN",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.75f),
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = instance.activeDisplayName,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center,
                    )
                    instance.activeStats?.takeIf { it.isNotBlank() }?.let { st ->
                        Spacer(modifier = Modifier.height(3.dp))
                        Surface(shape = RoundedCornerShape(5.dp), color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.14f)) {
                            Text(st, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp))
                        }
                    }
                }
            }
        }

        else -> {
            val imageUrl = instance.activeImageUrl
            Box(
                contentAlignment = Alignment.Center,
                modifier = modifier
                    .clip(shape)
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f), shape),
            ) {
                if (!imageUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = imageUrl,
                        contentDescription = instance.activeDisplayName,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    Text(
                        text = instance.activeDisplayName,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Medium,
                        textAlign = TextAlign.Center,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(5.dp),
                    )
                }
                if (instance.isToken) {
                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = Color.Black.copy(alpha = 0.72f),
                        modifier = Modifier.align(Alignment.TopStart).padding(3.dp),
                    ) {
                        Text("TOKEN", style = MaterialTheme.typography.labelSmall, color = Color.White, modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp))
                    }
                }
                if (instance.isTransformed && instance.hasBackFace) {
                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = Color.Black.copy(alpha = 0.72f),
                        modifier = Modifier.align(Alignment.BottomEnd).padding(3.dp),
                    ) {
                        Text("↺", style = MaterialTheme.typography.labelSmall, color = Color.White, modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp))
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PlaytestCardActionSheetDialog(
    instance: PlayCardInstance,
    showCommanderOption: Boolean,
    onToggleTap: () -> Unit,
    onAdjustCounters: (Int) -> Unit,
    onToggleTransform: () -> Unit,
    onToggleFaceDown: () -> Unit,
    onClone: () -> Unit,
    onPlayFromHand: (faceDown: Boolean, castToGraveyard: Boolean) -> Unit,
    onMove: (PlayZone, Boolean) -> Unit,
    onShuffleIntoLibrary: () -> Unit,
    onRemoveGenerated: () -> Unit,
    onDismiss: () -> Unit,
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            modifier = Modifier.widthIn(max = 420.dp),
        ) {
            Column(
                modifier = Modifier.padding(16.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.Top) {
                    PlaytestCardArtSurface(
                        instance = instance,
                        modifier = Modifier.width(116.dp).aspectRatio(MTG_CARD_ASPECT_RATIO),
                    )
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(instance.activeDisplayName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        instance.card?.manaCost?.takeIf { it.isNotBlank() }?.let {
                            Text(it, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        instance.card?.typeLine?.takeIf { it.isNotBlank() }?.let {
                            Text(it, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        instance.activeStats?.takeIf { it.isNotBlank() }?.let {
                            Text(it, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                        }
                        val detailText = instance.customEffectText ?: instance.card?.oracleText
                        detailText?.takeIf { it.isNotBlank() }?.let {
                            Text(it, style = MaterialTheme.typography.bodySmall, maxLines = 6, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }

                HorizontalDivider()

                if (instance.isOnBattlefield) {
                    // Positive & negative counters
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(t("Segnalini", "Counters"), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                            OutlinedButton(onClick = { onAdjustCounters(-5) }, contentPadding = PaddingValues(horizontal = 6.dp), modifier = Modifier.height(32.dp)) { Text("-5") }
                            OutlinedButton(onClick = { onAdjustCounters(-1) }, contentPadding = PaddingValues(horizontal = 8.dp), modifier = Modifier.height(32.dp)) { Text("-1") }
                            Text("${instance.counters}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 6.dp))
                            OutlinedButton(onClick = { onAdjustCounters(1) }, contentPadding = PaddingValues(horizontal = 8.dp), modifier = Modifier.height(32.dp)) { Text("+1") }
                            OutlinedButton(onClick = { onAdjustCounters(5) }, contentPadding = PaddingValues(horizontal = 6.dp), modifier = Modifier.height(32.dp)) { Text("+5") }
                        }
                    }

                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilledTonalButton(onClick = onToggleTap) {
                            Icon(Icons.AutoMirrored.Outlined.RotateLeft, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(if (instance.isTapped) t("Stappa", "Untap") else t("Tappa", "Tap"))
                        }
                        if (instance.hasBackFace) {
                            FilledTonalButton(onClick = onToggleTransform) {
                                Icon(Icons.Outlined.Flip, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(t("Trasforma", "Transform"))
                            }
                        }
                        OutlinedButton(onClick = onToggleFaceDown) {
                            Icon(Icons.Outlined.Flip, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(if (instance.isFaceDown) t("Scopri", "Face up") else t("Coperta", "Face down"))
                        }
                        OutlinedButton(onClick = onClone) {
                            Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(t("Clona", "Clone"))
                        }
                    }
                } else if (instance.zone == PlayZone.HAND || instance.zone == PlayZone.COMMAND_ZONE) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (instance.isInstantOrSorcery) {
                            Button(onClick = { onPlayFromHand(false, true) }) {
                                Icon(Icons.Outlined.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(t("Lancia → Cimitero", "Cast → Graveyard"))
                            }
                        }
                        Button(onClick = { onPlayFromHand(false, false) }) {
                            Icon(Icons.Outlined.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(t("Gioca sul campo", "Play to Battlefield"))
                        }
                        OutlinedButton(onClick = { onPlayFromHand(true, false) }) {
                            Text(t("Gioca coperta", "Play face down"))
                        }
                    }
                }

                Text(t("Sposta in zona", "Move to zone"), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (instance.zone != PlayZone.HAND) {
                        AssistChip(onClick = { onMove(PlayZone.HAND, false) }, label = { Text(t("Mano", "Hand")) })
                    }
                    if (instance.zone != PlayZone.GRAVEYARD) {
                        AssistChip(onClick = { onMove(PlayZone.GRAVEYARD, false) }, label = { Text(t("Cimitero", "Graveyard")) })
                    }
                    if (instance.zone != PlayZone.EXILE) {
                        AssistChip(onClick = { onMove(PlayZone.EXILE, false) }, label = { Text(t("Esilio", "Exile")) })
                    }
                    AssistChip(onClick = { onMove(PlayZone.LIBRARY, false) }, label = { Text(t("Cima grimorio", "Library top")) })
                    AssistChip(onClick = { onMove(PlayZone.LIBRARY, true) }, label = { Text(t("Fondo grimorio", "Library bottom")) })
                    AssistChip(onClick = onShuffleIntoLibrary, label = { Text(t("Mescola nel grimorio", "Shuffle in")) })
                    if ((showCommanderOption || instance.isFromCommanderBoard) && instance.zone != PlayZone.COMMAND_ZONE) {
                        AssistChip(onClick = { onMove(PlayZone.COMMAND_ZONE, false) }, label = { Text(t("Comando", "Command")) })
                    }
                    if (instance.isGeneratedObject) {
                        AssistChip(
                            onClick = onRemoveGenerated,
                            label = { Text(t("Elimina", "Delete"), color = MaterialTheme.colorScheme.error) },
                        )
                    }
                }

                TextButton(onClick = onDismiss, modifier = Modifier.align(Alignment.End)) {
                    Text(t("Chiudi", "Close"))
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalFoundationApi::class)
@Composable
private fun PlaytestZoneViewerDialog(
    mode: ZoneViewerMode,
    zone: PlayZone,
    cards: List<PlayCardInstance>,
    showCommanderOption: Boolean,
    onMoveBulk: (List<Int>, PlayZone, Boolean) -> Unit,
    onHideAndShuffle: () -> Unit,
    onPreview: (PlayCardInstance) -> Unit,
    onOpenActions: (PlayCardInstance) -> Unit,
    onDismiss: () -> Unit,
) {
    val haptics = LocalHapticFeedback.current
    var query by remember { mutableStateOf("") }
    var selectedIds by remember { mutableStateOf(emptySet<Int>()) }

    val filtered = remember(cards, query) {
        val q = query.trim()
        if (q.isEmpty()) cards else cards.filter { it.activeDisplayName.contains(q, ignoreCase = true) }
    }
    val isLibraryMode = mode == ZoneViewerMode.LIBRARY_TOP || mode == ZoneViewerMode.LIBRARY_BOTTOM
    val zoneTitle = when (mode) {
        ZoneViewerMode.LIBRARY_TOP -> t("Grimorio (dalla cima)", "Library (top down)")
        ZoneViewerMode.LIBRARY_BOTTOM -> t("Fondo del Grimorio", "Bottom of Library")
        ZoneViewerMode.GRAVEYARD -> t("Cimitero", "Graveyard")
        ZoneViewerMode.EXILE -> t("Esilio", "Exile")
        ZoneViewerMode.COMMAND_ZONE -> t("Zona Comando", "Command Zone")
        ZoneViewerMode.SIDEBOARD -> t("Sideboard / Compagno", "Sideboard / Companion")
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("$zoneTitle (${cards.size})", style = MaterialTheme.typography.titleMedium)
                if (isLibraryMode && cards.size > 1) {
                    TextButton(onClick = onHideAndShuffle) {
                        Icon(Icons.Outlined.Shuffle, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(t("Nascondi e Mescola", "Hide & Shuffle"), style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().heightIn(max = 460.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text(t("Filtra per nome...", "Filter by name...")) },
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Text(
                    text = t("Tocca le carte per selezionarle e spostarle insieme.", "Tap cards to select and move them together."),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (filtered.isEmpty()) {
                    Text(
                        text = t("Nessuna carta in questa zona.", "No cards in this zone."),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 12.dp),
                    )
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.fillMaxWidth().weight(1f, fill = false),
                    ) {
                        itemsIndexed(filtered, key = { _, item -> item.instanceId }) { idx, inst ->
                            val isSelected = inst.instanceId in selectedIds
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLow,
                                border = if (isSelected) BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary) else null,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .pointerInput(inst.instanceId) {
                                        awaitPointerEventScope {
                                            var secondaryPressedDown = false
                                            while (true) {
                                                val event = awaitPointerEvent(PointerEventPass.Initial)
                                                if (event.type == PointerEventType.Press && event.buttons.isSecondaryPressed) {
                                                    event.changes.forEach { it.consume() }
                                                    secondaryPressedDown = true
                                                    onOpenActions(inst)
                                                } else if (secondaryPressedDown && event.type == PointerEventType.Release) {
                                                    event.changes.forEach { it.consume() }
                                                    secondaryPressedDown = false
                                                }
                                            }
                                        }
                                    }
                                    .combinedClickable(
                                        onClick = {
                                            selectedIds = if (isSelected) selectedIds - inst.instanceId else selectedIds + inst.instanceId
                                        },
                                        onLongClick = {
                                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                            onOpenActions(inst)
                                        },
                                    ),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
                                ) {
                                    Checkbox(
                                        checked = isSelected,
                                        onCheckedChange = {
                                            selectedIds = if (isSelected) selectedIds - inst.instanceId else selectedIds + inst.instanceId
                                        },
                                        modifier = Modifier.size(20.dp),
                                    )
                                    PlaytestCardArtSurface(
                                        instance = inst,
                                        modifier = Modifier.width(34.dp).aspectRatio(MTG_CARD_ASPECT_RATIO),
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        val prefix = if (mode == ZoneViewerMode.LIBRARY_BOTTOM) "#${idx + 1} ↓ " else ""
                                        Text(
                                            text = "$prefix${inst.activeDisplayName}",
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Medium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        inst.card?.typeLine?.takeIf { it.isNotBlank() }?.let {
                                            Text(it, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        }
                                    }
                                    IconButton(onClick = { onPreview(inst) }, modifier = Modifier.size(28.dp)) {
                                        Icon(Icons.Outlined.Visibility, contentDescription = t("Anteprima", "Preview"), modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                        }
                    }
                }

                if (selectedIds.isNotEmpty()) {
                    HorizontalDivider()
                    Text(
                        text = t("Sposta ${selectedIds.size} selezionata/e in:", "Move ${selectedIds.size} selected to:"),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        val moveAndClear: (PlayZone, Boolean) -> Unit = { target, bottom ->
                            onMoveBulk(selectedIds.toList(), target, bottom)
                            selectedIds = emptySet()
                        }
                        AssistChip(onClick = { moveAndClear(PlayZone.BATTLEFIELD_PERMANENTS, false) }, label = { Text(t("Campo", "Battlefield")) })
                        AssistChip(onClick = { moveAndClear(PlayZone.HAND, false) }, label = { Text(t("Mano", "Hand")) })
                        if (zone != PlayZone.GRAVEYARD) {
                            AssistChip(onClick = { moveAndClear(PlayZone.GRAVEYARD, false) }, label = { Text(t("Cimitero", "Graveyard")) })
                        }
                        if (zone != PlayZone.EXILE) {
                            AssistChip(onClick = { moveAndClear(PlayZone.EXILE, false) }, label = { Text(t("Esilio", "Exile")) })
                        }
                        AssistChip(onClick = { moveAndClear(PlayZone.LIBRARY, false) }, label = { Text(t("Cima", "Top")) })
                        AssistChip(onClick = { moveAndClear(PlayZone.LIBRARY, true) }, label = { Text(t("Fondo", "Bottom")) })
                        if (showCommanderOption && zone != PlayZone.COMMAND_ZONE) {
                            AssistChip(onClick = { moveAndClear(PlayZone.COMMAND_ZONE, false) }, label = { Text(t("Comando", "Command")) })
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(t("Chiudi", "Close")) }
        },
    )
}

@Composable
private fun PlaytestScryDialog(
    cards: List<PlayCardInstance>,
    onConfirm: (keepOnTopIds: List<Int>, putOnBottomIds: List<Int>) -> Unit,
    onDismiss: () -> Unit,
) {
    var topList by remember(cards) { mutableStateOf(cards) }
    var bottomList by remember(cards) { mutableStateOf<List<PlayCardInstance>>(emptyList()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(t("Profetizza (Scry ${cards.size})", "Scry ${cards.size}")) },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().heightIn(max = 420.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(t("Cima (${topList.size})", "Top (${topList.size})"), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                topList.forEachIndexed { idx, inst ->
                    Surface(shape = RoundedCornerShape(10.dp), color = MaterialTheme.colorScheme.surfaceContainerLow, modifier = Modifier.fillMaxWidth()) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(6.dp)) {
                            PlaytestCardArtSurface(instance = inst, modifier = Modifier.width(36.dp).aspectRatio(MTG_CARD_ASPECT_RATIO))
                            Text(inst.activeDisplayName, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium, maxLines = 2, modifier = Modifier.weight(1f))
                            IconButton(
                                enabled = idx > 0,
                                onClick = {
                                    val m = topList.toMutableList()
                                    val tmp = m[idx - 1]; m[idx - 1] = m[idx]; m[idx] = tmp
                                    topList = m
                                },
                                modifier = Modifier.size(28.dp),
                            ) { Icon(Icons.Outlined.ArrowUpward, contentDescription = null, modifier = Modifier.size(16.dp)) }
                            IconButton(
                                enabled = idx < topList.lastIndex,
                                onClick = {
                                    val m = topList.toMutableList()
                                    val tmp = m[idx + 1]; m[idx + 1] = m[idx]; m[idx] = tmp
                                    topList = m
                                },
                                modifier = Modifier.size(28.dp),
                            ) { Icon(Icons.Outlined.ArrowDownward, contentDescription = null, modifier = Modifier.size(16.dp)) }
                            TextButton(
                                onClick = {
                                    topList = topList.filterNot { it.instanceId == inst.instanceId }
                                    bottomList = bottomList + inst
                                },
                                contentPadding = PaddingValues(horizontal = 6.dp),
                            ) { Text(t("Fondo", "Bottom"), style = MaterialTheme.typography.labelSmall) }
                        }
                    }
                }

                HorizontalDivider()
                Text(t("Fondo (${bottomList.size})", "Bottom (${bottomList.size})"), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                bottomList.forEach { inst ->
                    Surface(shape = RoundedCornerShape(10.dp), color = MaterialTheme.colorScheme.surfaceContainerLow, modifier = Modifier.fillMaxWidth()) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(6.dp)) {
                            PlaytestCardArtSurface(instance = inst, modifier = Modifier.width(36.dp).aspectRatio(MTG_CARD_ASPECT_RATIO))
                            Text(inst.activeDisplayName, style = MaterialTheme.typography.bodySmall, maxLines = 2, modifier = Modifier.weight(1f))
                            TextButton(
                                onClick = {
                                    bottomList = bottomList.filterNot { it.instanceId == inst.instanceId }
                                    topList = topList + inst
                                },
                                contentPadding = PaddingValues(horizontal = 6.dp),
                            ) { Text(t("Cima", "Top"), style = MaterialTheme.typography.labelSmall) }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = { onConfirm(topList.map { it.instanceId }, bottomList.map { it.instanceId }) }) {
                Text(t("Conferma", "Confirm"))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(t("Annulla", "Cancel")) }
        },
    )
}

@Composable
private fun PlaytestCountPromptDialog(
    kind: CountPromptKind,
    maxCount: Int,
    onConfirm: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    var input by remember { mutableStateOf("4") }
    val title = when (kind) {
        CountPromptKind.DRAW -> t("Pesca X carte", "Draw X cards")
        CountPromptKind.SCRY -> t("Profetizza X (Scry X)", "Scry X")
        CountPromptKind.MILL -> t("Macina X (Mill X)", "Mill X")
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            OutlinedTextField(
                value = input,
                onValueChange = { s -> input = s.filter { it.isDigit() } },
                label = { Text(t("Quantità (max $maxCount)", "Amount (max $maxCount)")) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
        },
        confirmButton = {
            val parsed = input.toIntOrNull()?.coerceIn(1, maxCount)
            Button(enabled = parsed != null, onClick = { parsed?.let(onConfirm) }) {
                Text(t("Conferma", "Confirm"))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(t("Annulla", "Cancel")) }
        },
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PlaytestCreateTokenDialog(
    onCreate: (name: String, stats: String?, backName: String?, backStats: String?) -> Unit,
    onDismiss: () -> Unit,
) {
    var name by remember { mutableStateOf("") }
    var stats by remember { mutableStateOf("") }
    var isDoubleFaced by remember { mutableStateOf(false) }
    var backName by remember { mutableStateOf("") }
    var backStats by remember { mutableStateOf("") }

    val presets = listOf(
        t("Soldato", "Soldier") to "1/1",
        "Zombie" to "2/2",
        t("Spirito", "Spirit") to "1/1",
        t("Tesoro", "Treasure") to "",
        t("Indizio", "Clue") to "",
        t("Cibo", "Food") to "",
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(t("Crea Token", "Create Token")) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.verticalScroll(rememberScrollState())) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    presets.forEach { (presetName, presetStats) ->
                        AssistChip(
                            onClick = { onCreate(presetName, presetStats.ifEmpty { null }, null, null) },
                            label = { Text(if (presetStats.isNotEmpty()) "$presetStats $presetName" else presetName, style = MaterialTheme.typography.labelSmall) },
                        )
                    }
                }
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text(t("Nome token", "Token name")) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = stats, onValueChange = { stats = it }, label = { Text(t("Forza/Costituzione (opz.)", "P/T (optional)")) }, placeholder = { Text("1/1") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Text(t("Token bifronte", "Double-faced token"), style = MaterialTheme.typography.bodySmall)
                    Switch(checked = isDoubleFaced, onCheckedChange = { isDoubleFaced = it })
                }
                if (isDoubleFaced) {
                    OutlinedTextField(value = backName, onValueChange = { backName = it }, label = { Text(t("Nome retro", "Back face name")) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = backStats, onValueChange = { backStats = it }, label = { Text(t("F/C retro (opz.)", "Back P/T (optional)")) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
            }
        },
        confirmButton = {
            Button(
                enabled = name.isNotBlank(),
                onClick = {
                    onCreate(
                        name,
                        stats.ifBlank { null },
                        if (isDoubleFaced) backName.ifBlank { null } else null,
                        if (isDoubleFaced) backStats.ifBlank { null } else null,
                    )
                },
            ) { Text(t("Crea", "Create")) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(t("Annulla", "Cancel")) }
        },
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PlaytestCreateEmblemDialog(
    onCreate: (name: String, effect: String?) -> Unit,
    onDismiss: () -> Unit,
) {
    var name by remember { mutableStateOf("") }
    var effect by remember { mutableStateOf("") }
    val presets = listOf(
        "Teferi, Hero of Dominaria" to t("Quando peschi, esilia un permanente.", "Whenever you draw, exile target permanent."),
        "Elspeth, Knight-Errant" to t("I tuoi permanenti hanno Indistruttibile.", "Artifacts, creatures, enchantments, and lands have indestructible."),
        "Chandra, Torch of Defiance" to t("Quando lanci una magia, infliggi 5 danni.", "Whenever you cast a spell, deal 5 damage."),
    )
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(t("Crea Emblema", "Create Emblem")) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    presets.forEach { (pName, pEff) ->
                        AssistChip(onClick = { onCreate(pName, pEff) }, label = { Text(pName, style = MaterialTheme.typography.labelSmall) })
                    }
                }
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text(t("Nome / Planeswalker", "Name / Planeswalker")) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = effect, onValueChange = { effect = it }, label = { Text(t("Effetto (opz.)", "Effect text (optional)")) }, maxLines = 3, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(enabled = name.isNotBlank(), onClick = { onCreate(name, effect.ifBlank { null }) }) { Text(t("Crea", "Create")) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(t("Annulla", "Cancel")) }
        },
    )
}

@Composable
private fun PlaytestCreateMeldDialog(
    battlefieldCards: List<PlayCardInstance>,
    deckCardNames: Set<String>,
    onCreate: (name: String, stats: String?, effect: String?, consumeIds: List<Int>) -> Unit,
    onDismiss: () -> Unit,
) {
    var customName by remember { mutableStateOf("") }
    var customStats by remember { mutableStateOf("") }
    var customEffect by remember { mutableStateOf("") }
    var consumeSelected by remember { mutableStateOf(emptySet<Int>()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(t("Genera Meld", "Generate Meld")) },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().heightIn(max = 420.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(t("Coppie Meld ufficiali", "Official Meld pairs"), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                PlaytestEngine.OFFICIAL_MELD_PAIRS.forEach { spec ->
                    val inDeck = spec.partA.lowercase() in deckCardNames || spec.partB.lowercase() in deckCardNames
                    val localizedEffect = t(spec.effectIt, spec.effectEn)
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (inDeck) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable {
                                val matchingBfIds = battlefieldCards.filter {
                                    it.displayName.equals(spec.partA, ignoreCase = true) ||
                                        it.displayName.equals(spec.partB, ignoreCase = true)
                                }.map { it.instanceId }
                                onCreate(spec.resultName, spec.stats, localizedEffect, matchingBfIds)
                            },
                    ) {
                        Column(modifier = Modifier.padding(8.dp)) {
                            Text("${spec.resultName} (${spec.stats})", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                            Text("${spec.partA} + ${spec.partB}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
                HorizontalDivider()
                Text(t("Meld personalizzato", "Custom Meld"), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                OutlinedTextField(value = customName, onValueChange = { customName = it }, label = { Text(t("Nome", "Name")) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = customStats, onValueChange = { customStats = it }, label = { Text(t("F/C o Fedeltà (opz.)", "P/T or Loyalty (opt.)")) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = customEffect, onValueChange = { customEffect = it }, label = { Text(t("Effetto (opz.)", "Effect (opt.)")) }, maxLines = 2, modifier = Modifier.fillMaxWidth())
                if (battlefieldCards.isNotEmpty()) {
                    Text(t("Esilia dal campo come componenti (opz.):", "Exile from battlefield as parts (opt.):"), style = MaterialTheme.typography.labelSmall)
                    battlefieldCards.take(8).forEach { inst ->
                        val checked = inst.instanceId in consumeSelected
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth().clickable {
                                consumeSelected = if (checked) consumeSelected - inst.instanceId else consumeSelected + inst.instanceId
                            },
                        ) {
                            Checkbox(checked = checked, onCheckedChange = {
                                consumeSelected = if (checked) consumeSelected - inst.instanceId else consumeSelected + inst.instanceId
                            })
                            Text(inst.displayName, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = customName.isNotBlank(),
                onClick = { onCreate(customName, customStats.ifBlank { null }, customEffect.ifBlank { null }, consumeSelected.toList()) },
            ) { Text(t("Crea", "Create")) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(t("Annulla", "Cancel")) }
        },
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PlaytestDiceDialog(
    lastRollLabel: String?,
    onRollDie: (Int) -> Unit,
    onFlipCoin: () -> Unit,
    onDismiss: () -> Unit,
) {
    var customSides by remember { mutableStateOf("100") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(t("Dadi & Moneta", "Dice & Coin")) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                lastRollLabel?.let {
                    Surface(shape = RoundedCornerShape(10.dp), color = MaterialTheme.colorScheme.primaryContainer, modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = it,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(12.dp),
                        )
                    }
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(4, 6, 8, 10, 12, 20, 100).forEach { sides ->
                        FilledTonalButton(onClick = { onRollDie(sides) }) { Text("d$sides") }
                    }
                    Button(onClick = onFlipCoin) { Text(t("Moneta", "Coin")) }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = customSides,
                        onValueChange = { s -> customSides = s.filter { it.isDigit() } },
                        label = { Text(t("Facce custom", "Custom sides")) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedButton(
                        enabled = (customSides.toIntOrNull() ?: 0) >= 2,
                        onClick = { customSides.toIntOrNull()?.let(onRollDie) },
                    ) { Text(t("Lancia", "Roll")) }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(t("Chiudi", "Close")) }
        },
    )
}

@Composable
private fun PlaytestHelpDialog(onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(t("Guida Simulatore", "Simulator Help")) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.verticalScroll(rememberScrollState())) {
                Text(t("• Trascina le carte ovunque sul campo o sopra le zone (Grimorio, Cimitero, Esilio, Comando, Sideboard, Mano).", "• Drag cards anywhere on the battlefield or onto any zone (Library, Graveyard, Exile, Command, Sideboard, Hand)."), style = MaterialTheme.typography.bodySmall)
                Text(t("• Tap su una carta in campo: tappa/stappa. Pressione prolungata, tasto destro o icona ⋮: anteprima, segnalini (+/-), trasforma, coperta, clona, sposta.", "• Tap a battlefield card to tap/untap. Long press, right-click, or ⋮: preview, counters (+/-), transform, face down, clone, move."), style = MaterialTheme.typography.bodySmall)
                Text(t("• Tap su una carta in mano: anteprima e azioni rapide (gioca, lancia → cimitero, scarta, esilia).", "• Tap a card in hand for preview and quick actions (play, cast → graveyard, discard, exile)."), style = MaterialTheme.typography.bodySmall)
                Text(t("• Rilascia una carta sul Grimorio per scegliere tra cima, fondo o mescolarla nel grimorio.", "• Drop a card on the Library to choose top, bottom, or shuffle it in."), style = MaterialTheme.typography.bodySmall)
                Text(t("• Dal menu ⋮ del Grimorio: Pesca X, Cerca, Guarda fondo, Scry con riordino, Mill X, Mescola, Mulligan London.", "• Library ⋮ menu: Draw X, Search, View bottom, Scry with reorder, Mill X, Shuffle, London Mulligan."), style = MaterialTheme.typography.bodySmall)
                Text(t("• Dal menu ⋮ in alto: Token (anche bifronte), Emblemi, Meld, Riordina campo, Scarta a caso.", "• Top ⋮ menu: Tokens (incl. double-faced), Emblems, Meld, Auto-arrange, Discard randomly."), style = MaterialTheme.typography.bodySmall)
                Text(t("• Nessun limite di tempo: puoi simulare liberamente quanto vuoi.", "• No time limit: playtest freely with no restrictions."), style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(t("Chiudi", "Close")) }
        },
    )
}

@Composable
private fun PlaytestCardPreviewDialog(
    instance: PlayCardInstance,
    onDismiss: () -> Unit,
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            modifier = Modifier.widthIn(max = 360.dp),
        ) {
            Column(
                modifier = Modifier.padding(16.dp).verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                PlaytestCardArtSurface(
                    instance = instance,
                    modifier = Modifier.fillMaxWidth(0.85f).aspectRatio(MTG_CARD_ASPECT_RATIO),
                )
                Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(instance.activeDisplayName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    instance.card?.manaCost?.takeIf { it.isNotBlank() }?.let {
                        Text(it, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    instance.card?.typeLine?.takeIf { it.isNotBlank() }?.let {
                        Text(it, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    (instance.customEffectText ?: instance.card?.oracleText)?.takeIf { it.isNotBlank() }?.let {
                        HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                        Text(it, style = MaterialTheme.typography.bodySmall)
                    }
                }
                TextButton(onClick = onDismiss, modifier = Modifier.align(Alignment.End)) {
                    Text(t("Chiudi", "Close"))
                }
            }
        }
    }
}
