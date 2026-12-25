package com.mtgmanager.core.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.OpenInFull
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mtgmanager.core.model.DeckSynergyReport
import com.mtgmanager.core.model.SynergyCategory
import com.mtgmanager.core.model.SynergyGraphNode
import com.mtgmanager.core.ui.i18n.currentAppLanguage
import com.mtgmanager.core.ui.i18n.t
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.math.sqrt

val SynergyTriggerColor = Color(0xFFE05252)
val SynergyAbilityColor = Color(0xFFE6B83E)
val SynergyStaticColor = Color(0xFF4DA3E8)
val SynergyReplacementColor = Color(0xFF4CC38A)
val SynergyEnablerColor = Color(0xFFA78BFA)
val SynergyCommanderColor = Color(0xFFFFA94D)

fun synergyCategoryColor(category: SynergyCategory): Color = when (category) {
    SynergyCategory.TRIGGERS -> SynergyTriggerColor
    SynergyCategory.ABILITIES -> SynergyAbilityColor
    SynergyCategory.STATICS -> SynergyStaticColor
    SynergyCategory.REPLACEMENTS -> SynergyReplacementColor
}

data class StackedSegment(
    val label: String,
    val value: Double,
    val displayValue: String,
    val color: Color,
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CategoryStackedBar(
    title: String,
    subtitle: String?,
    segments: List<StackedSegment>,
    modifier: Modifier = Modifier,
) {
    val positive = segments.filter { it.value > 0.0 }
    val total = positive.sumOf { it.value }.coerceAtLeast(1.0)

    Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(14.dp)
                .clip(RoundedCornerShape(7.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant),
            horizontalArrangement = Arrangement.spacedBy(1.dp),
        ) {
            if (positive.isEmpty()) {
                Box(modifier = Modifier.weight(1f).fillMaxHeight())
            } else {
                positive.forEach { seg ->
                    val frac = (seg.value / total).toFloat().coerceAtLeast(0.02f)
                    Box(
                        modifier = Modifier
                            .weight(frac)
                            .fillMaxHeight()
                            .background(seg.color),
                    )
                }
            }
        }

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            segments.forEach { seg ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(9.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(seg.color),
                    )
                    Text(
                        text = seg.label.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = seg.displayValue,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
        }
    }
}

private data class LayoutPoint(var x: Float, var y: Float)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun InteractiveSynergyWebCard(
    report: DeckSynergyReport,
    onInspectDeckCard: (deckCardId: String, scryfallId: String) -> Unit,
    onOpenFullscreen: (() -> Unit)? = null,
    canvasHeightDp: Int = 340,
    modifier: Modifier = Modifier,
) {
    val lang = currentAppLanguage()
    var activeCategory by remember { mutableStateOf<SynergyCategory?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedNodeId by remember { mutableStateOf<String?>(null) }
    var zoom by remember { mutableFloatStateOf(1f) }
    var panOffset by remember { mutableStateOf(Offset.Zero) }

    val nodes = report.graphNodes
    val filteredEdges = remember(report.graphEdges, activeCategory) {
        if (activeCategory == null) report.graphEdges else report.graphEdges.filter { it.category == activeCategory }
    }

    // Deterministic force-directed layout computed once per graph snapshot
    val normalizedPositions = remember(nodes, report.graphEdges) {
        computeForceLayout(nodes, report.graphEdges.map { it.sourceCardId to it.targetCardId })
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(14.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = t("Rete Sinergica Interattiva", "Interactive Synergy Web"),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "GINI ${report.giniCoefficient} · TOP ENTRY ${report.topEntrySharePercent}% · ${nodes.size} ${t("carte", "cards")} / ${filteredEdges.size} ${t("archi", "edges")}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { zoom = (zoom - 0.25f).coerceAtLeast(0.75f) }, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Outlined.Remove, contentDescription = t("Riduci zoom", "Zoom out"), modifier = Modifier.size(18.dp))
                    }
                    IconButton(onClick = { zoom = (zoom + 0.25f).coerceAtMost(2.5f) }, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Outlined.Add, contentDescription = t("Aumenta zoom", "Zoom in"), modifier = Modifier.size(18.dp))
                    }
                    IconButton(onClick = { zoom = 1f; panOffset = Offset.Zero; selectedNodeId = null }, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Outlined.Refresh, contentDescription = t("Reset vista", "Reset view"), modifier = Modifier.size(18.dp))
                    }
                    if (onOpenFullscreen != null) {
                        IconButton(onClick = onOpenFullscreen, modifier = Modifier.size(32.dp)) {
                            Icon(Icons.Outlined.OpenInFull, contentDescription = t("Schermo intero", "Fullscreen"), modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                FilterChip(
                    selected = activeCategory == null,
                    onClick = { activeCategory = null },
                    label = { Text(t("Tutte", "All"), style = MaterialTheme.typography.labelSmall) },
                )
                SynergyCategory.entries.forEach { cat ->
                    FilterChip(
                        selected = activeCategory == cat,
                        onClick = { activeCategory = if (activeCategory == cat) null else cat },
                        label = {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Box(Modifier.size(7.dp).clip(CircleShape).background(synergyCategoryColor(cat)))
                                Text(cat.localizedLabel(lang), style = MaterialTheme.typography.labelSmall)
                            }
                        },
                    )
                }
            }

            CompactToolbarSearchField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = t("Trova carta nella rete...", "Find card in web..."),
                modifier = Modifier.fillMaxWidth(),
            )

            if (nodes.isEmpty()) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.fillMaxWidth().height(160.dp),
                ) {
                    Text(
                        text = t("Nessun collegamento sinergico sufficiente per disegnare la rete.", "Not enough synergy links to render the web."),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else {
                val textMeasurer = rememberTextMeasurer()
                val labelColor = MaterialTheme.colorScheme.onSurface
                val surfaceBg = MaterialTheme.colorScheme.surfaceContainerLowest
                val maxScore = nodes.maxOfOrNull { it.score }?.coerceAtLeast(1.0) ?: 1.0
                val queryLower = searchQuery.trim().lowercase()
                val labelStyle = TextStyle(color = labelColor, fontSize = 9.5.sp, fontWeight = FontWeight.SemiBold)

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(canvasHeightDp.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(surfaceBg)
                        .pointerInput(Unit) {
                            detectDragGestures { change, dragAmount ->
                                change.consume()
                                panOffset += dragAmount
                            }
                        }
                        .pointerInput(nodes, normalizedPositions, zoom, panOffset) {
                            detectTapGestures { tap ->
                                val w = size.width.toFloat()
                                val h = size.height.toFloat()
                                val center = Offset(w / 2f, h / 2f)
                                val hit = nodes.minByOrNull { node ->
                                    val p = normalizedPositions[node.cardId] ?: return@minByOrNull Float.MAX_VALUE
                                    val screen = toScreen(p, w, h, center, zoom, panOffset)
                                    hypot(screen.x - tap.x, screen.y - tap.y)
                                }
                                if (hit != null) {
                                    val p = normalizedPositions[hit.cardId]
                                    val dist = if (p != null) {
                                        val s = toScreen(p, w, h, center, zoom, panOffset)
                                        hypot(s.x - tap.x, s.y - tap.y)
                                    } else Float.MAX_VALUE
                                    selectedNodeId = if (dist <= 30f) {
                                        if (selectedNodeId == hit.cardId) null else hit.cardId
                                    } else {
                                        null
                                    }
                                }
                            }
                        },
                ) {
                    Canvas(modifier = Modifier.matchParentSize()) {
                        val w = size.width
                        val h = size.height
                        val center = Offset(w / 2f, h / 2f)
                        val nodeById = nodes.associateBy { it.cardId }

                        val incidentIds = if (selectedNodeId != null) {
                            buildSet {
                                add(selectedNodeId!!)
                                filteredEdges.forEach { e ->
                                    if (e.sourceCardId == selectedNodeId) add(e.targetCardId)
                                    if (e.targetCardId == selectedNodeId) add(e.sourceCardId)
                                }
                            }
                        } else {
                            emptySet()
                        }

                        // Edges
                        filteredEdges.forEach { edge ->
                            val p1 = normalizedPositions[edge.sourceCardId] ?: return@forEach
                            val p2 = normalizedPositions[edge.targetCardId] ?: return@forEach
                            val s1 = toScreen(p1, w, h, center, zoom, panOffset)
                            val s2 = toScreen(p2, w, h, center, zoom, panOffset)
                            val isHighlighted = selectedNodeId != null &&
                                (edge.sourceCardId == selectedNodeId || edge.targetCardId == selectedNodeId)
                            val alpha = when {
                                selectedNodeId == null -> 0.42f
                                isHighlighted -> 0.90f
                                else -> 0.08f
                            }
                            drawLine(
                                color = synergyCategoryColor(edge.category).copy(alpha = alpha),
                                start = s1,
                                end = s2,
                                strokeWidth = (1.1f + (edge.weight.toFloat().coerceIn(0f, 6f) * 0.35f)) * (if (isHighlighted) 1.5f else 1f),
                            )
                        }

                        // Nodes
                        nodes.forEachIndexed { idx, node ->
                            val p = normalizedPositions[node.cardId] ?: return@forEachIndexed
                            val s = toScreen(p, w, h, center, zoom, panOffset)
                            val r = (7f + ((node.score / maxScore).toFloat() * 14f) + if (node.isCommander) 4f else 0f)
                            val matchesSearch = queryLower.isNotBlank() && node.cardName.lowercase().contains(queryLower)
                            val dimmed = (selectedNodeId != null && node.cardId !in incidentIds) ||
                                (queryLower.isNotBlank() && !matchesSearch)
                            val fill = if (node.isCommander) SynergyCommanderColor else synergyCategoryColor(node.dominantCategory)

                            drawCircle(
                                color = fill.copy(alpha = if (dimmed) 0.22f else 0.92f),
                                radius = r,
                                center = s,
                            )
                            if (node.isCommander || node.cardId == selectedNodeId || matchesSearch) {
                                drawCircle(
                                    color = if (matchesSearch) labelColor else labelColor,
                                    radius = r + 2.5f,
                                    center = s,
                                    style = Stroke(width = if (node.cardId == selectedNodeId) 2.6f else 1.8f),
                                )
                            }

                            val shouldLabel = idx < 8 || node.isCommander || node.cardId == selectedNodeId || matchesSearch
                            if (shouldLabel && !dimmed) {
                                val shortName = node.cardName.substringBefore(",").take(18)
                                val measured = textMeasurer.measure(shortName, labelStyle)
                                val lx = (s.x - measured.size.width / 2f).coerceIn(6f, (w - measured.size.width - 6f).coerceAtLeast(6f))
                                val ly = (s.y + r + 4f).coerceIn(4f, (h - measured.size.height - 4f).coerceAtLeast(4f))
                                drawRoundRect(
                                    color = surfaceBg.copy(alpha = 0.88f),
                                    topLeft = Offset(lx - 4f, ly - 1.5f),
                                    size = androidx.compose.ui.geometry.Size(measured.size.width + 8f, measured.size.height + 3f),
                                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(5f, 5f),
                                )
                                drawText(
                                    textLayoutResult = measured,
                                    topLeft = Offset(lx, ly),
                                )
                            }
                        }
                    }
                }

                // Selected node detail strip
                val selectedNode = nodes.firstOrNull { it.cardId == selectedNodeId }
                if (selectedNode != null) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            CardThumbnail(
                                imageUrl = selectedNode.imageUriSmall,
                                contentDescription = selectedNode.cardName,
                                modifier = Modifier.width(30.dp),
                            )
                            Column {
                                Text(
                                    text = selectedNode.cardName,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = t(
                                        "${selectedNode.score} pts · ${selectedNode.entryCount} entry · ${selectedNode.referenceCount} riferimenti",
                                        "${selectedNode.score} pts · ${selectedNode.entryCount} entries · ${selectedNode.referenceCount} refs",
                                    ),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        TextButton(onClick = { onInspectDeckCard(selectedNode.cardId, selectedNode.scryfallId) }) {
                            Text(t("Apri carta", "Open card"))
                        }
                    }
                }
            }
        }
    }
}

private fun toScreen(
    normalized: Offset,
    w: Float,
    h: Float,
    center: Offset,
    zoom: Float,
    pan: Offset,
): Offset {
    val base = Offset(normalized.x * w, normalized.y * h)
    return Offset(
        x = center.x + (base.x - center.x) * zoom + pan.x,
        y = center.y + (base.y - center.y) * zoom + pan.y,
    )
}

private fun computeForceLayout(
    nodes: List<SynergyGraphNode>,
    edges: List<Pair<String, String>>,
): Map<String, Offset> {
    if (nodes.isEmpty()) return emptyMap()
    val pts = mutableMapOf<String, LayoutPoint>()
    val count = nodes.size.coerceAtLeast(1)

    nodes.forEachIndexed { idx, node ->
        if (node.isCommander && idx == 0) {
            pts[node.cardId] = LayoutPoint(0.5f, 0.5f)
        } else {
            val angle = (2.0 * PI * idx) / count.toDouble()
            val radius = 0.22f + (idx % 3) * 0.11f
            pts[node.cardId] = LayoutPoint(
                x = (0.5f + (radius * cos(angle)).toFloat()).coerceIn(0.08f, 0.92f),
                y = (0.5f + (radius * sin(angle)).toFloat()).coerceIn(0.08f, 0.92f),
            )
        }
    }

    val ids = nodes.map { it.cardId }
    val repulsion = 0.0022f
    val attraction = 0.035f
    val iterations = 55

    repeat(iterations) { iter ->
        val disp = ids.associateWith { LayoutPoint(0f, 0f) }
        val cooling = 0.95f * (1f - iter.toFloat() / (iterations + 5f))

        // Pairwise repulsion
        for (i in ids.indices) {
            val a = pts[ids[i]] ?: continue
            val da = disp[ids[i]] ?: continue
            for (j in i + 1 until ids.size) {
                val b = pts[ids[j]] ?: continue
                val db = disp[ids[j]] ?: continue
                val dx = a.x - b.x
                val dy = a.y - b.y
                val distSq = (dx * dx + dy * dy).coerceAtLeast(0.0004f)
                val dist = sqrt(distSq)
                val f = repulsion / distSq
                val fx = (dx / dist) * f
                val fy = (dy / dist) * f
                da.x += fx
                da.y += fy
                db.x -= fx
                db.y -= fy
            }
        }

        // Edge attraction
        edges.forEach { (src, dst) ->
            val a = pts[src] ?: return@forEach
            val b = pts[dst] ?: return@forEach
            val da = disp[src] ?: return@forEach
            val db = disp[dst] ?: return@forEach
            val dx = b.x - a.x
            val dy = b.y - a.y
            da.x += dx * attraction
            da.y += dy * attraction
            db.x -= dx * attraction
            db.y -= dy * attraction
        }

        // Gentle pull to center + clamp
        nodes.forEach { node ->
            val p = pts[node.cardId] ?: return@forEach
            val d = disp[node.cardId] ?: return@forEach
            if (node.isCommander) {
                p.x += (0.5f - p.x) * 0.25f
                p.y += (0.5f - p.y) * 0.25f
            } else {
                d.x += (0.5f - p.x) * 0.015f
                d.y += (0.5f - p.y) * 0.015f
                val step = hypot(d.x, d.y).coerceAtLeast(0.0001f)
                val clamped = step.coerceAtMost(0.045f * cooling)
                p.x = (p.x + (d.x / step) * clamped).coerceIn(0.09f, 0.91f)
                p.y = (p.y + (d.y / step) * clamped).coerceIn(0.09f, 0.91f)
            }
        }
    }

    return pts.mapValues { Offset(it.value.x, it.value.y) }
}
