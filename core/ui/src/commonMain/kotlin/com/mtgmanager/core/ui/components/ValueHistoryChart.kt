package com.mtgmanager.core.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.mtgmanager.core.model.Currency
import com.mtgmanager.core.model.MoneyFormatter
import com.mtgmanager.core.model.ValuationSnapshotRecord

@Composable
fun ValueHistoryChart(
    snapshots: List<ValuationSnapshotRecord>,
    currency: Currency,
    currentValue: Double? = null,
    modifier: Modifier = Modifier,
) {
    val lineColor = MaterialTheme.colorScheme.primary
    val gridColor = MaterialTheme.colorScheme.outlineVariant

    // Keep the latest point synchronized live with currentValue so edits reflect immediately (0ms lag)
    val effectiveSnapshots = when {
        snapshots.isEmpty() && currentValue != null && currentValue > 0.0 -> listOf(
            ValuationSnapshotRecord(
                id = "live-today",
                scopeType = "total",
                scopeId = null,
                snapshotDate = "Oggi",
                provider = com.mtgmanager.core.model.PriceStore.DEFAULT,
                currency = currency,
                totalValue = currentValue,
                cardCount = 0,
                pricedCardCount = 0,
            ),
        )

        snapshots.isNotEmpty() && currentValue != null -> {
            val last = snapshots.last()
            snapshots.dropLast(1) + last.copy(totalValue = currentValue)
        }

        else -> snapshots
    }

    if (effectiveSnapshots.isEmpty()) {
        Text(
            text = "Nessuno storico ancora registrato: aggiungi carte alla collezione o aggiorna i prezzi per iniziare il grafico nel tempo.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = modifier.padding(vertical = 8.dp),
        )
        return
    }

    val minVal = effectiveSnapshots.minOf { it.totalValue }
    val maxVal = effectiveSnapshots.maxOf { it.totalValue }
    val latestVal = effectiveSnapshots.last().totalValue
    val range = (maxVal - minVal).takeIf { it > 0.01 } ?: (maxVal.coerceAtLeast(1.0) * 0.2)

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                text = "Min: ${MoneyFormatter.format(minVal, currency)}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = "Attuale: ${MoneyFormatter.format(latestVal, currency)}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = "Max: ${MoneyFormatter.format(maxVal, currency)}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
            )
        }

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(120.dp),
        ) {
            val w = size.width
            val h = size.height
            val padTop = 12.dp.toPx()
            val padBottom = 12.dp.toPx()
            val usableH = (h - padTop - padBottom).coerceAtLeast(1f)

            // Subtle horizontal grid lines
            for (i in 0..2) {
                val y = padTop + usableH * (i / 2f)
                drawLine(
                    color = gridColor.copy(alpha = 0.5f),
                    start = Offset(0f, y),
                    end = Offset(w, y),
                    strokeWidth = 1.dp.toPx(),
                )
            }

            if (effectiveSnapshots.size == 1) {
                val midY = padTop + usableH * 0.5f
                val fillPath = Path().apply {
                    moveTo(0f, midY)
                    lineTo(w, midY)
                    lineTo(w, h)
                    lineTo(0f, h)
                    close()
                }
                drawPath(
                    path = fillPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(lineColor.copy(alpha = 0.20f), lineColor.copy(alpha = 0.0f)),
                    ),
                )
                drawLine(
                    color = lineColor.copy(alpha = 0.75f),
                    start = Offset(0f, midY),
                    end = Offset(w, midY),
                    strokeWidth = 2.dp.toPx(),
                    cap = StrokeCap.Round,
                )
                drawCircle(
                    color = lineColor.copy(alpha = 0.25f),
                    radius = 9.dp.toPx(),
                    center = Offset(w / 2f, midY),
                )
                drawCircle(
                    color = lineColor,
                    radius = 4.5.dp.toPx(),
                    center = Offset(w / 2f, midY),
                )
            } else {
                val points = effectiveSnapshots.mapIndexed { idx, snap ->
                    val x = (idx.toFloat() / (effectiveSnapshots.size - 1)) * w
                    val normalized = ((snap.totalValue - minVal) / range).toFloat().coerceIn(0f, 1f)
                    val y = padTop + usableH * (1f - normalized)
                    Offset(x, y)
                }

                val strokePath = Path().apply {
                    moveTo(points.first().x, points.first().y)
                    points.drop(1).forEach { pt -> lineTo(pt.x, pt.y) }
                }
                val fillPath = Path().apply {
                    addPath(strokePath)
                    lineTo(points.last().x, h)
                    lineTo(points.first().x, h)
                    close()
                }
                drawPath(
                    path = fillPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(lineColor.copy(alpha = 0.30f), lineColor.copy(alpha = 0.0f)),
                    ),
                )
                drawPath(
                    path = strokePath,
                    color = lineColor,
                    style = Stroke(
                        width = 2.5.dp.toPx(),
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round,
                    ),
                )

                points.forEachIndexed { idx, pt ->
                    if (idx == points.lastIndex) {
                        drawCircle(
                            color = lineColor.copy(alpha = 0.25f),
                            radius = 8.dp.toPx(),
                            center = pt,
                        )
                    }
                    drawCircle(
                        color = lineColor,
                        radius = 4.dp.toPx(),
                        center = pt,
                    )
                }
            }
        }

        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                text = effectiveSnapshots.first().snapshotDate,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (effectiveSnapshots.size > 1) {
                Text(
                    text = effectiveSnapshots.last().snapshotDate,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
