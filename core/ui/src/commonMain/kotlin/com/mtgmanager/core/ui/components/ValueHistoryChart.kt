package com.mtgmanager.core.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mtgmanager.core.model.Currency
import com.mtgmanager.core.model.MoneyFormatter
import com.mtgmanager.core.model.PriceStore
import com.mtgmanager.core.model.ValuationSnapshotRecord
import com.mtgmanager.core.ui.i18n.t
import com.mtgmanager.core.ui.theme.MtgTheme
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Interactive Cardmarket-style daily portfolio trend chart:
 * - Strictly 1 point per calendar day (updates today's point in-place without adding extra dots)
 * - Touch/drag scrubbing on Android and mouse hover/drag on Desktop
 * - Floating tooltip showing exact date (`DD.MM.YYYY`), value, day-over-day delta, and card count
 */
@Composable
fun ValueHistoryChart(
    snapshots: List<ValuationSnapshotRecord>,
    currency: Currency,
    currentValue: Double? = null,
    modifier: Modifier = Modifier,
) {
    val lineColor = MaterialTheme.colorScheme.primary
    val gridColor = MaterialTheme.colorScheme.outlineVariant
    val surfaceBg = MaterialTheme.colorScheme.surface
    val ext = MtgTheme.extendedColors

    // 1. Collapse strictly to 1 point per calendar day (YYYY-MM-DD), keeping latest value per day
    val collapsedDaily = remember(snapshots) {
        snapshots
            .groupBy { it.snapshotDate.take(10) }
            .entries
            .map { (dayKey, group) ->
                val latest = group.maxWith(compareBy<ValuationSnapshotRecord>({ it.updatedAt }, { it.snapshotDate }))
                latest.copy(snapshotDate = dayKey)
            }
            .sortedBy { it.snapshotDate }
    }

    val todayLabel = t("Oggi", "Today")
    // 2. Update the latest day's point IN-PLACE if live currentValue changed ahead of DB emission (never append extra dot!)
    val rawEffectiveSnapshots = remember(collapsedDaily, currentValue, currency, todayLabel) {
        when {
            collapsedDaily.isEmpty() && currentValue != null && currentValue > 0.0 -> listOf(
                ValuationSnapshotRecord(
                    id = "live-today",
                    scopeType = "total",
                    scopeId = null,
                    snapshotDate = todayLabel,
                    provider = PriceStore.DEFAULT,
                    currency = currency,
                    totalValue = currentValue,
                    cardCount = 0,
                    pricedCardCount = 0,
                ),
            )

            collapsedDaily.isNotEmpty() && currentValue != null && abs(collapsedDaily.last().totalValue - currentValue) >= 0.005 -> {
                collapsedDaily.dropLast(1) + collapsedDaily.last().copy(totalValue = currentValue)
            }

            else -> collapsedDaily
        }
    }

    val effectiveSnapshots = remember(rawEffectiveSnapshots) {
        if (rawEffectiveSnapshots.size > 90) rawEffectiveSnapshots.takeLast(90) else rawEffectiveSnapshots
    }

    if (effectiveSnapshots.isEmpty()) {
        Text(
            text = t(
                "Nessuno storico ancora registrato: aggiungi carte alla collezione o aggiorna i prezzi per iniziare il grafico giornaliero.",
                "No history recorded yet: add cards to your collection or update prices to start the daily trend chart.",
            ),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = modifier.padding(vertical = 8.dp),
        )
        return
    }

    var selectedIndex by remember(effectiveSnapshots.size) { mutableStateOf<Int?>(null) }
    val activeIdx = selectedIndex?.coerceIn(0, effectiveSnapshots.lastIndex)

    val rawMin = effectiveSnapshots.minOf { it.totalValue }
    val rawMax = effectiveSnapshots.maxOf { it.totalValue }
    // Give clean visual headroom/footroom like Cardmarket when min == max or tight range
    val yMin = if (rawMax - rawMin < 0.01) (rawMin * 0.85).coerceAtLeast(0.0) else (rawMin - (rawMax - rawMin) * 0.08).coerceAtLeast(0.0)
    val yMax = if (rawMax - rawMin < 0.01) (rawMax * 1.15).coerceAtLeast(1.0) else rawMax + (rawMax - rawMin) * 0.08
    val yRange = (yMax - yMin).coerceAtLeast(0.01)
    val yMid = (yMin + yMax) / 2.0

    val firstVal = effectiveSnapshots.first().totalValue
    val latestVal = effectiveSnapshots.last().totalValue
    val totalDelta = latestVal - firstVal

    val inspectedSnap = activeIdx?.let { effectiveSnapshots[it] }
    val inspectedPrev = activeIdx?.takeIf { it > 0 }?.let { effectiveSnapshots[it - 1] }

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        // Header summary row (updates live to show inspected day when scrubbing!)
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                text = "Min: ${MoneyFormatter.format(rawMin, currency)}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (inspectedSnap != null) {
                val dayDelta = inspectedPrev?.let { inspectedSnap.totalValue - it.totalValue }
                val deltaStr = dayDelta?.takeIf { abs(it) >= 0.005 }?.let { d ->
                    val sign = if (d > 0) "+" else "-"
                    " ($sign${MoneyFormatter.format(abs(d), currency)})"
                }.orEmpty()
                Text(
                    text = "${formatCardmarketDate(inspectedSnap.snapshotDate)}: ${MoneyFormatter.format(inspectedSnap.totalValue, currency)}$deltaStr",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary,
                )
            } else {
                val deltaText = if (effectiveSnapshots.size >= 2 && abs(totalDelta) >= 0.005) {
                    val sign = if (totalDelta > 0) "+" else "-"
                    " ($sign${MoneyFormatter.format(abs(totalDelta), currency)})"
                } else {
                    ""
                }
                Text(
                    text = "${t("Attuale", "Current")}: ${MoneyFormatter.format(latestVal, currency)}$deltaText",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
            Text(
                text = "Max: ${MoneyFormatter.format(rawMax, currency)}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
            )
        }

        // Interactive Chart Area: Y-axis labels + scrubbable Canvas + floating Cardmarket-style tooltip
        val yAxisWidth = 54.dp
        val chartHeight = 148.dp

        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .height(chartHeight),
        ) {
            // Left Y-axis ticks (Max / Mid / Min)
            Column(
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.End,
                modifier = Modifier
                    .width(yAxisWidth)
                    .fillMaxHeight()
                    .padding(top = 6.dp, bottom = 6.dp, end = 6.dp),
            ) {
                Text(
                    text = formatCompactAxisValue(yMax, currency),
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
                Text(
                    text = formatCompactAxisValue(yMid, currency),
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
                Text(
                    text = formatCompactAxisValue(yMin, currency),
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
            }

            // Plot canvas + floating tooltip overlay
            BoxWithConstraints(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
            ) {
                val density = LocalDensity.current
                val boxWidthPx = with(density) { maxWidth.toPx() }.coerceAtLeast(1f)
                val boxHeightPx = with(density) { maxHeight.toPx() }.coerceAtLeast(1f)
                val padX = with(density) { 8.dp.toPx() }
                val padTop = with(density) { 12.dp.toPx() }
                val padBottom = with(density) { 12.dp.toPx() }
                val usableW = (boxWidthPx - padX * 2f).coerceAtLeast(1f)
                val usableH = (boxHeightPx - padTop - padBottom).coerceAtLeast(1f)

                val points = remember(effectiveSnapshots, boxWidthPx, boxHeightPx, yMin, yRange) {
                    if (effectiveSnapshots.size == 1) {
                        val norm = ((effectiveSnapshots[0].totalValue - yMin) / yRange).toFloat().coerceIn(0f, 1f)
                        listOf(Offset(padX + usableW * 0.5f, padTop + usableH * (1f - norm)))
                    } else {
                        effectiveSnapshots.mapIndexed { idx, snap ->
                            val x = padX + (idx.toFloat() / (effectiveSnapshots.size - 1)) * usableW
                            val norm = ((snap.totalValue - yMin) / yRange).toFloat().coerceIn(0f, 1f)
                            val y = padTop + usableH * (1f - norm)
                            Offset(x, y)
                        }
                    }
                }

                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(effectiveSnapshots, points) {
                            awaitPointerEventScope {
                                while (true) {
                                    val event = awaitPointerEvent()
                                    val pos = event.changes.firstOrNull()?.position
                                    when (event.type) {
                                        PointerEventType.Press, PointerEventType.Move -> {
                                            if (pos != null && points.isNotEmpty()) {
                                                val nearest = findNearestPointIndex(pos.x, points)
                                                selectedIndex = nearest
                                                if (event.type == PointerEventType.Press) {
                                                    event.changes.forEach { it.consume() }
                                                }
                                            }
                                        }

                                        PointerEventType.Exit -> {
                                            selectedIndex = null
                                        }

                                        else -> Unit
                                    }
                                }
                            }
                        },
                ) {
                    val w = size.width
                    val h = size.height

                    // Horizontal Cardmarket-style gridlines (3 levels)
                    for (i in 0..2) {
                        val y = padTop + usableH * (i / 2f)
                        drawLine(
                            color = gridColor.copy(alpha = 0.45f),
                            start = Offset(0f, y),
                            end = Offset(w, y),
                            strokeWidth = 0.75.dp.toPx(),
                        )
                    }

                    // Subtle vertical gridlines aligned to key date ticks
                    if (points.size >= 2) {
                        val vTicks = computeAxisTickIndices(points.size, maxTicks = 5)
                        vTicks.forEach { idx ->
                            val x = points[idx].x
                            drawLine(
                                color = gridColor.copy(alpha = 0.25f),
                                start = Offset(x, padTop),
                                end = Offset(x, padTop + usableH),
                                strokeWidth = 0.75.dp.toPx(),
                            )
                        }
                    }

                    if (points.size == 1) {
                        val pt = points.first()
                        val fillPath = Path().apply {
                            moveTo(padX, pt.y)
                            lineTo(w - padX, pt.y)
                            lineTo(w - padX, h - padBottom)
                            lineTo(padX, h - padBottom)
                            close()
                        }
                        drawPath(
                            path = fillPath,
                            brush = Brush.verticalGradient(
                                colors = listOf(lineColor.copy(alpha = 0.20f), Color.Transparent),
                                startY = pt.y,
                                endY = h,
                            ),
                        )
                        drawLine(
                            color = lineColor.copy(alpha = 0.75f),
                            start = Offset(padX, pt.y),
                            end = Offset(w - padX, pt.y),
                            strokeWidth = 2.dp.toPx(),
                            cap = StrokeCap.Round,
                        )
                    } else {
                        val strokePath = Path().apply {
                            moveTo(points.first().x, points.first().y)
                            points.drop(1).forEach { pt -> lineTo(pt.x, pt.y) }
                        }
                        val fillPath = Path().apply {
                            addPath(strokePath)
                            lineTo(points.last().x, h - padBottom)
                            lineTo(points.first().x, h - padBottom)
                            close()
                        }
                        drawPath(
                            path = fillPath,
                            brush = Brush.verticalGradient(
                                colors = listOf(lineColor.copy(alpha = 0.28f), Color.Transparent),
                                startY = padTop,
                                endY = h,
                            ),
                        )
                        drawPath(
                            path = strokePath,
                            color = lineColor,
                            style = Stroke(
                                width = 2.25.dp.toPx(),
                                cap = StrokeCap.Round,
                                join = StrokeJoin.Round,
                            ),
                        )
                    }

                    // Active crosshair vertical guide line when hovering/scrubbing
                    activeIdx?.let { idx ->
                        val activePt = points[idx]
                        drawLine(
                            color = lineColor.copy(alpha = 0.75f),
                            start = Offset(activePt.x, padTop),
                            end = Offset(activePt.x, h - padBottom),
                            strokeWidth = 1.25.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f),
                        )
                    }

                    // Day point markers
                    val showAllDots = points.size <= 35
                    points.forEachIndexed { idx, pt ->
                        val isActive = idx == activeIdx
                        val isLast = idx == points.lastIndex && activeIdx == null
                        if (isActive) {
                            drawCircle(
                                color = lineColor.copy(alpha = 0.28f),
                                radius = 9.5.dp.toPx(),
                                center = pt,
                            )
                            drawCircle(
                                color = lineColor,
                                radius = 5.dp.toPx(),
                                center = pt,
                            )
                            drawCircle(
                                color = surfaceBg,
                                radius = 2.dp.toPx(),
                                center = pt,
                            )
                        } else if (isLast) {
                            drawCircle(
                                color = lineColor.copy(alpha = 0.24f),
                                radius = 7.5.dp.toPx(),
                                center = pt,
                            )
                            drawCircle(
                                color = lineColor,
                                radius = 3.8.dp.toPx(),
                                center = pt,
                            )
                        } else if (showAllDots) {
                            drawCircle(
                                color = lineColor,
                                radius = 3.2.dp.toPx(),
                                center = pt,
                            )
                            drawCircle(
                                color = surfaceBg,
                                radius = 1.3.dp.toPx(),
                                center = pt,
                            )
                        }
                    }
                }

                // Floating Cardmarket-style tooltip bubble above/beside the active day point
                if (activeIdx != null && inspectedSnap != null) {
                    val activePt = points[activeIdx]
                    val tooltipWidthDp = 136.dp
                    val tooltipHeightDp = 52.dp
                    val tooltipWidthPx = with(density) { tooltipWidthDp.toPx() }
                    val tooltipHeightPx = with(density) { tooltipHeightDp.toPx() }
                    val marginPx = with(density) { 4.dp.toPx() }

                    val clampedX = (activePt.x - tooltipWidthPx / 2f)
                        .coerceIn(marginPx, (boxWidthPx - tooltipWidthPx - marginPx).coerceAtLeast(marginPx))
                    val aboveY = activePt.y - tooltipHeightPx - with(density) { 12.dp.toPx() }
                    val clampedY = if (aboveY >= marginPx) {
                        aboveY
                    } else {
                        (activePt.y + with(density) { 14.dp.toPx() })
                            .coerceAtMost((boxHeightPx - tooltipHeightPx - marginPx).coerceAtLeast(marginPx))
                    }

                    val dayDelta = inspectedPrev?.let { inspectedSnap.totalValue - it.totalValue }
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.96f),
                        border = BorderStroke(1.dp, lineColor.copy(alpha = 0.65f)),
                        shadowElevation = 4.dp,
                        modifier = Modifier
                            .offset { IntOffset(clampedX.roundToInt(), clampedY.roundToInt()) }
                            .width(tooltipWidthDp),
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                        ) {
                            Text(
                                text = formatCardmarketDate(inspectedSnap.snapshotDate),
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .background(lineColor, RoundedCornerShape(2.dp)),
                                )
                                Text(
                                    text = MoneyFormatter.format(inspectedSnap.totalValue, currency),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                )
                            }
                            val subParts = buildList {
                                if (dayDelta != null && abs(dayDelta) >= 0.005) {
                                    val sign = if (dayDelta > 0) "+" else "-"
                                    add("$sign${MoneyFormatter.format(abs(dayDelta), currency)}")
                                }
                                if (inspectedSnap.cardCount > 0) {
                                    add("${inspectedSnap.cardCount} ${t("carte", "cards")}")
                                }
                            }
                            if (subParts.isNotEmpty()) {
                                val deltaColor = when {
                                    dayDelta != null && dayDelta > 0.005 -> ext.legalFg
                                    dayDelta != null && dayDelta < -0.005 -> ext.bannedFg
                                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                                }
                                Text(
                                    text = subParts.joinToString(" · "),
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                                    color = deltaColor,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }
            }
        }

        // X-axis date labels (Cardmarket format DD.MM.YYYY, evenly spaced without overlap)
        val tickIndices = remember(effectiveSnapshots.size) {
            computeAxisTickIndices(effectiveSnapshots.size, maxTicks = 4)
        }
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = yAxisWidth),
        ) {
            tickIndices.forEachIndexed { pos, snapIdx ->
                val align = when {
                    tickIndices.size == 1 -> TextAlign.Center
                    pos == 0 -> TextAlign.Start
                    pos == tickIndices.lastIndex -> TextAlign.End
                    else -> TextAlign.Center
                }
                Text(
                    text = formatCardmarketDate(effectiveSnapshots[snapIdx].snapshotDate),
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = align,
                    maxLines = 1,
                )
            }
        }

        if (effectiveSnapshots.size >= 2 && activeIdx == null) {
            Text(
                text = t(
                    "Tocca o scorri sul grafico per vedere il valore giorno per giorno",
                    "Tap or drag along the chart to inspect day-by-day value",
                ),
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f),
                modifier = Modifier.padding(start = yAxisWidth),
            )
        }
    }
}

private fun findNearestPointIndex(x: Float, points: List<Offset>): Int {
    var bestIdx = 0
    var bestDist = Float.MAX_VALUE
    points.forEachIndexed { idx, pt ->
        val d = abs(pt.x - x)
        if (d < bestDist) {
            bestDist = d
            bestIdx = idx
        }
    }
    return bestIdx
}

private fun computeAxisTickIndices(count: Int, maxTicks: Int): List<Int> {
    if (count <= 0) return emptyList()
    if (count == 1) return listOf(0)
    if (count <= maxTicks) return (0 until count).toList()
    val steps = (maxTicks - 1).coerceAtLeast(1)
    return (0..steps).map { i -> ((i.toFloat() / steps) * (count - 1)).roundToInt() }.distinct()
}

private fun formatCardmarketDate(raw: String): String {
    // Convert "YYYY-MM-DD" (or "YYYY-MM-DD HH:MM:SS") -> "DD.MM.YYYY" like Cardmarket
    val dayPart = raw.take(10)
    val parts = dayPart.split('-')
    return if (parts.size == 3 && parts[0].length == 4) {
        "${parts[2]}.${parts[1]}.${parts[0]}"
    } else {
        raw
    }
}

private fun formatCompactAxisValue(value: Double, currency: Currency): String {
    val sym = currency.symbol
    return when {
        value >= 10_000.0 -> "$sym${((value / 100.0).roundToInt() / 10.0)}k"
        value >= 1_000.0 -> "$sym${value.roundToInt()}"
        else -> MoneyFormatter.format(value, currency)
    }
}
