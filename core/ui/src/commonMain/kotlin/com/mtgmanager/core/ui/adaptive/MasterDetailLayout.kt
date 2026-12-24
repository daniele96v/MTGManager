package com.mtgmanager.core.ui.adaptive

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.dp

private val SavedSplitWeights = mutableMapOf<String, Float>()

/**
 * Reusable Master-Detail layout:
 * - On EXPANDED (Desktop / large tablet): side-by-side master list and detail pane
 *   with an interactive draggable divider (double-tap to reset to default [masterWeight]).
 * - On COMPACT / MEDIUM: displays detail pane when [hasSelection] is true, otherwise master pane.
 */
@Composable
fun MasterDetailLayout(
    hasSelection: Boolean,
    masterWeight: Float = 0.48f,
    minMasterWeight: Float = 0.20f,
    maxMasterWeight: Float = 0.75f,
    splitKey: String? = null,
    modifier: Modifier = Modifier,
    masterPane: @Composable () -> Unit,
    detailPane: @Composable () -> Unit,
) {
    val widthClass = LocalWindowWidthClass.current
    if (widthClass.supportsMasterDetail) {
        val clampedDefault = masterWeight.coerceIn(minMasterWeight, maxMasterWeight)
        var currentWeight by remember(splitKey, clampedDefault) {
            val initial = splitKey?.let { SavedSplitWeights[it] } ?: clampedDefault
            mutableFloatStateOf(initial.coerceIn(minMasterWeight, maxMasterWeight))
        }
        var totalWidthPx by remember { mutableFloatStateOf(0f) }
        var isDragging by remember { mutableStateOf(false) }
        val hoverInteraction = remember { MutableInteractionSource() }
        val isHovered by hoverInteraction.collectIsHoveredAsState()
        val isActive = isHovered || isDragging

        val trackColor by animateColorAsState(
            targetValue = when {
                isDragging -> MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                isHovered -> MaterialTheme.colorScheme.primary.copy(alpha = 0.08f)
                else -> Color.Transparent
            },
            label = "splitTrackColor",
        )
        val lineColor by animateColorAsState(
            targetValue = if (isActive) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.outlineVariant
            },
            label = "splitLineColor",
        )
        val pillColor by animateColorAsState(
            targetValue = if (isActive) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.9f)
            },
            label = "splitPillColor",
        )
        val pillWidth by animateDpAsState(
            targetValue = if (isActive) 4.dp else 3.dp,
            label = "splitPillWidth",
        )
        val pillHeight by animateDpAsState(
            targetValue = if (isActive) 48.dp else 34.dp,
            label = "splitPillHeight",
        )

        val draggableState = rememberDraggableState { deltaPx ->
            if (totalWidthPx > 0f) {
                val updated = (currentWeight + deltaPx / totalWidthPx)
                    .coerceIn(minMasterWeight, maxMasterWeight)
                currentWeight = updated
                if (splitKey != null) {
                    SavedSplitWeights[splitKey] = updated
                }
            }
        }

        Row(
            modifier = modifier
                .fillMaxSize()
                .onSizeChanged { totalWidthPx = it.width.toFloat() },
        ) {
            Box(
                modifier = Modifier
                    .weight(currentWeight)
                    .fillMaxHeight(),
            ) {
                masterPane()
            }
            Box(
                modifier = Modifier
                    .width(10.dp)
                    .fillMaxHeight()
                    .background(trackColor)
                    .hoverable(hoverInteraction)
                    .pointerHoverIcon(PointerIcon.Hand)
                    .pointerInput(splitKey, clampedDefault) {
                        detectTapGestures(
                            onDoubleTap = {
                                currentWeight = clampedDefault
                                if (splitKey != null) {
                                    SavedSplitWeights[splitKey] = clampedDefault
                                }
                            },
                        )
                    }
                    .draggable(
                        state = draggableState,
                        orientation = Orientation.Horizontal,
                        onDragStarted = { isDragging = true },
                        onDragStopped = { isDragging = false },
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .fillMaxHeight()
                        .background(lineColor),
                )
                Box(
                    modifier = Modifier
                        .width(pillWidth)
                        .height(pillHeight)
                        .clip(RoundedCornerShape(50))
                        .background(pillColor),
                )
            }
            Box(
                modifier = Modifier
                    .weight(1f - currentWeight)
                    .fillMaxHeight(),
            ) {
                detailPane()
            }
        }
    } else {
        Box(modifier = modifier.fillMaxSize()) {
            if (hasSelection) {
                detailPane()
            } else {
                masterPane()
            }
        }
    }
}
