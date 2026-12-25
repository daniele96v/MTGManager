package com.mtgmanager.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.mtgmanager.core.model.DeckSynergyReport
import com.mtgmanager.core.model.SynergyCategory
import com.mtgmanager.core.model.SynergyEntry
import com.mtgmanager.core.ui.components.CardThumbnail
import com.mtgmanager.core.ui.components.CompactToolbarSearchField
import com.mtgmanager.core.ui.components.MtgEmptyState
import com.mtgmanager.core.ui.components.CategoryStackedBar
import com.mtgmanager.core.ui.components.InteractiveSynergyWebCard
import com.mtgmanager.core.ui.components.StackedSegment
import com.mtgmanager.core.ui.components.SynergyAbilityColor
import com.mtgmanager.core.ui.components.SynergyCommanderColor
import com.mtgmanager.core.ui.components.SynergyEnablerColor
import com.mtgmanager.core.ui.components.SynergyReplacementColor
import com.mtgmanager.core.ui.components.SynergyStaticColor
import com.mtgmanager.core.ui.components.SynergyTriggerColor
import com.mtgmanager.core.ui.components.synergyCategoryColor
import com.mtgmanager.core.ui.i18n.currentAppLanguage
import com.mtgmanager.core.ui.i18n.t
import com.mtgmanager.core.ui.theme.MtgTheme
import kotlin.math.roundToInt

/**
 * Commander Salt-inspired Synergy Tab:
 * - Verdict Hero + 4 KPI Tiles (Synergy Score, Entries, Avg Entry Score, Headline Entry)
 * - Entry Density by Category (Triggers / Abilities / Statics / Replacements)
 * - Score Composition breakdown
 * - Interactive Force-Directed Synergy Web (+ Fullscreen Modal)
 * - Reach, Gini, Web Shape & Commander Centricity
 * - Top Synergy Anchors & Top Hubs
 * - Filterable Top Synergies & Effect Drilldown (Supporters & Enablers)
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DeckSynergyTab(
    report: DeckSynergyReport,
    onInspectDeckCard: (deckCardId: String, scryfallId: String) -> Unit,
) {
    val lang = currentAppLanguage()
    var showFullscreenWeb by remember { mutableStateOf(false) }
    var categoryFilter by remember { mutableStateOf<SynergyCategory?>(null) }
    var commanderOnly by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var expandedEntryId by remember { mutableStateOf<String?>(null) }

    val filteredEntries = remember(report.topEntries, categoryFilter, commanderOnly, searchQuery) {
        val q = searchQuery.trim().lowercase()
        report.topEntries.filter { entry ->
            val catOk = categoryFilter == null || entry.category == categoryFilter
            val cmdOk = !commanderOnly || entry.isCommander
            val qOk = q.isBlank() ||
                entry.cardName.lowercase().contains(q) ||
                entry.abilityText.lowercase().contains(q)
            catOk && cmdOk && qOk
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // 1. Verdict Hero Card
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.padding(16.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = report.localizedVerdictLabel(lang),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = report.localizedVerdictSummary(lang),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        ) {
                            Text(
                                text = report.letterGrade.code,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                            Text(
                                text = "${report.normalizedScore}/100",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                        }
                    }
                }

                if (report.characteristicTags.isNotEmpty()) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        report.characteristicTags.forEach { (itTag, enTag) ->
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            ) {
                                Text(
                                    text = t(itTag, enTag),
                                    style = MaterialTheme.typography.labelSmall,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                )
                            }
                        }
                    }
                }
            }
        }

        // 2. 4-KPI Summary Strip (exact match to Commander Salt screenshot)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            SynergyKpiTile(
                label = t("SYNERGY SCORE", "SYNERGY SCORE"),
                value = "${report.totalSynergyScore}",
                subtitle = t("${report.normalizedScore}/100 normalizzato", "${report.normalizedScore}/100 normalized"),
                accent = MtgTheme.extendedColors.metricHighlight,
                modifier = Modifier.weight(1f),
            )
            SynergyKpiTile(
                label = t("ENTRIES", "ENTRIES"),
                value = "${report.totalEntries}",
                subtitle = t(
                    "media ${report.avgSupportersPerEntry} sup · ${report.avgEnablersPerEntry} ena",
                    "avg ${report.avgSupportersPerEntry} sup · ${report.avgEnablersPerEntry} ena",
                ),
                accent = SynergyStaticColor,
                modifier = Modifier.weight(1f),
            )
            SynergyKpiTile(
                label = t("AVG ENTRY SCORE", "AVG ENTRY SCORE"),
                value = "${report.avgEntryScore}",
                subtitle = t("media per entry", "mean score per entry"),
                accent = SynergyAbilityColor,
                modifier = Modifier.weight(1f),
            )
            SynergyKpiTile(
                label = t("HEADLINE ENTRY", "HEADLINE ENTRY"),
                value = report.headlineEntry?.score?.toString() ?: "0.0",
                subtitle = report.headlineEntry?.cardName ?: "—",
                accent = SynergyTriggerColor,
                modifier = Modifier.weight(1f),
            )
        }

        // 3. Entry Density by Category & Score Composition
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier.padding(16.dp),
            ) {
                CategoryStackedBar(
                    title = t("Densità Entry per Categoria", "Entry Density by Category"),
                    subtitle = t(
                        "Dove vivono le sinergie: trigger vs abilità attivate vs statiche vs sostituzioni",
                        "Where synergy entries live — triggered vs activated vs static vs replacement",
                    ),
                    segments = SynergyCategory.entries.map { cat ->
                        val c = report.entryDensityByCategory[cat] ?: 0
                        StackedSegment(
                            label = cat.localizedLabel(lang),
                            value = c.toDouble(),
                            displayValue = "$c",
                            color = synergyCategoryColor(cat),
                        )
                    },
                )

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                val sc = report.scoreComposition
                CategoryStackedBar(
                    title = t("Composizione del Punteggio", "Score Composition"),
                    subtitle = t(
                        "Peso percentuale delle categorie, degli enabler e del Comandante",
                        "Share of synergy score by category, enablers, and Commander",
                    ),
                    segments = listOf(
                        StackedSegment(t("Trigger", "Triggers"), sc.triggersPct, "${sc.triggersPct.roundToInt()}%", SynergyTriggerColor),
                        StackedSegment(t("Abilità", "Abilities"), sc.abilitiesPct, "${sc.abilitiesPct.roundToInt()}%", SynergyAbilityColor),
                        StackedSegment(t("Statiche", "Statics"), sc.staticsPct, "${sc.staticsPct.roundToInt()}%", SynergyStaticColor),
                        StackedSegment(t("Sostituzioni", "Replacements"), sc.replacementsPct, "${sc.replacementsPct.roundToInt()}%", SynergyReplacementColor),
                        StackedSegment(t("Enabler", "Enablers"), sc.enablersPct, "${sc.enablersPct.roundToInt()}%", SynergyEnablerColor),
                        StackedSegment(t("Comandante", "Commander"), sc.commanderPct, "${sc.commanderPct.roundToInt()}%", SynergyCommanderColor),
                    ),
                )
            }
        }

        // 4. Interactive Synergy Web
        InteractiveSynergyWebCard(
            report = report,
            onInspectDeckCard = onInspectDeckCard,
            onOpenFullscreen = { showFullscreenWeb = true },
        )

        // 5. Reach, Web Shape & Gini Stats
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(16.dp)) {
                Text(
                    text = t("Forma della Rete & Copertura", "Web Shape & Reach"),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    SmallStatChip(t("Struttura", "Web Shape"), report.webShape.localizedLabel(lang))
                    SmallStatChip(t("Copertura", "Coverage"), "${report.coveragePercent.roundToInt()}% (${report.participatingCards}/${report.totalNonLandCards})")
                    SmallStatChip(t("Orfane", "Orphans"), "${report.orphanCards}")
                    SmallStatChip("Gini", "${report.giniCoefficient}")
                    SmallStatChip(t("Top Entry", "Top Entry"), "${report.topEntrySharePercent}%")
                    SmallStatChip(t("Top 5 Carte", "Top 5 Cards"), "${report.top5CardsSharePercent}%")
                    SmallStatChip(t("Comandante", "Commander"), "${report.commanderCentricity.localizedLabel(lang)} (${report.commanderScoreSharePercent}%)")
                }
                Text(
                    text = report.webShape.localizedDescription(lang),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        // 6. Top Anchors & Top Hubs
        if (report.topAnchors.isNotEmpty() || report.topHubs.isNotEmpty()) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.padding(16.dp)) {
                    if (report.topAnchors.isNotEmpty()) {
                        Text(
                            text = t("Top Ancore Sinergiche", "Top Synergy Anchors"),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                        )
                        report.topAnchors.take(5).forEach { anchor ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(MaterialTheme.colorScheme.surfaceContainerLow)
                                    .clickable { onInspectDeckCard(anchor.deckCardId, anchor.scryfallId) }
                                    .padding(horizontal = 8.dp, vertical = 6.dp),
                            ) {
                                CardThumbnail(anchor.imageUriSmall, anchor.cardName, modifier = Modifier.width(26.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (anchor.isCommander) "CMD · ${anchor.cardName}" else anchor.cardName,
                                        style = MaterialTheme.typography.labelLarge,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = "${anchor.entryCount} ${t("entry", "entries")} · ${anchor.scoreSharePercent}% ${t("del totale", "of total")}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Text(
                                    text = "${anchor.totalScore} pts",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }
                    }

                    if (report.topHubs.isNotEmpty()) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        Text(
                            text = t("Top Hub (Carte più referenziate)", "Top Hubs (Most Referenced Cards)"),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                        )
                        report.topHubs.take(5).forEach { hub ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(MaterialTheme.colorScheme.surfaceContainerLow)
                                    .clickable { onInspectDeckCard(hub.deckCardId, hub.scryfallId) }
                                    .padding(horizontal = 8.dp, vertical = 6.dp),
                            ) {
                                CardThumbnail(hub.imageUriSmall, hub.cardName, modifier = Modifier.width(26.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(hub.cardName, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(
                                        text = "${hub.asSupporterCount} supporter · ${hub.asEnablerCount} enabler",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Text(
                                    text = "${hub.referenceCount} refs",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = SynergyStaticColor,
                                )
                            }
                        }
                    }
                }
            }
        }

        // 7. Top Synergies & Effect Drilldown
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(16.dp)) {
                Text(
                    text = t("Top Sinergie & Drilldown Effetti", "Top Synergies & Effect Drilldown"),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    FilterChip(
                        selected = categoryFilter == null,
                        onClick = { categoryFilter = null },
                        label = { Text(t("Tutte", "All"), style = MaterialTheme.typography.labelSmall) },
                    )
                    SynergyCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = categoryFilter == cat,
                            onClick = { categoryFilter = if (categoryFilter == cat) null else cat },
                            label = { Text(cat.localizedLabel(lang), style = MaterialTheme.typography.labelSmall) },
                        )
                    }
                    FilterChip(
                        selected = commanderOnly,
                        onClick = { commanderOnly = !commanderOnly },
                        label = { Text(t("Solo Comandante", "Commander Only"), style = MaterialTheme.typography.labelSmall) },
                    )
                }
                CompactToolbarSearchField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = t("Filtra per carta o testo regola...", "Filter by card or rules text..."),
                    modifier = Modifier.fillMaxWidth(),
                )

                if (filteredEntries.isEmpty()) {
                    Text(
                        text = t("Nessuna sinergia trovata con i filtri attuali.", "No synergy entries match the current filters."),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    filteredEntries.take(35).forEach { entry ->
                        SynergyEntryRow(
                            entry = entry,
                            expanded = expandedEntryId == entry.id,
                            onToggle = { expandedEntryId = if (expandedEntryId == entry.id) null else entry.id },
                            onInspectDeckCard = onInspectDeckCard,
                        )
                    }
                }
            }
        }
    }

    if (showFullscreenWeb) {
        Dialog(
            onDismissRequest = { showFullscreenWeb = false },
            properties = DialogProperties(usePlatformDefaultWidth = false),
        ) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = t("Rete Sinergica — Schermo Intero", "Synergy Web — Fullscreen"),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        IconButton(onClick = { showFullscreenWeb = false }) {
                            Icon(Icons.Outlined.Close, contentDescription = t("Chiudi", "Close"))
                        }
                    }
                    InteractiveSynergyWebCard(
                        report = report,
                        onInspectDeckCard = { id, scry ->
                            showFullscreenWeb = false
                            onInspectDeckCard(id, scry)
                        },
                        canvasHeightDp = 520,
                    )
                }
            }
        }
    }
}

@Composable
private fun SynergyKpiTile(
    label: String,
    value: String,
    subtitle: String,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold, color = accent, maxLines = 1)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun SmallStatChip(label: String, value: String) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
        ) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun SynergyEntryRow(
    entry: SynergyEntry,
    expanded: Boolean,
    onToggle: () -> Unit,
    onInspectDeckCard: (deckCardId: String, scryfallId: String) -> Unit,
) {
    val lang = currentAppLanguage()
    val catColor = synergyCategoryColor(entry.category)
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, catColor.copy(alpha = 0.3f)),
        modifier = Modifier.fillMaxWidth().clickable(onClick = onToggle),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(10.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                CardThumbnail(entry.imageUriSmall, entry.cardName, modifier = Modifier.width(30.dp))
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Surface(shape = RoundedCornerShape(4.dp), color = catColor.copy(alpha = 0.18f)) {
                            Text(
                                text = entry.category.localizedLabel(lang).uppercase(),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = catColor,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                            )
                        }
                        Text(
                            text = if (entry.isCommander) "CMD · ${entry.cardName}" else entry.cardName,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Text(
                        text = entry.abilityText,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = if (expanded) 5 else 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text("${entry.score}", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.ExtraBold, color = catColor)
                    Text("${entry.supporterCount}s / ${entry.enablerCount}e", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Icon(
                        imageVector = if (expanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            AnimatedVisibility(visible = expanded) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(top = 4.dp)) {
                    if (entry.enablers.isNotEmpty()) {
                        Text(
                            text = "${t("Enabler", "Enablers")} (${entry.enablers.size})",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = SynergyEnablerColor,
                        )
                        entry.enablers.take(8).forEach { m ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onInspectDeckCard(m.deckCardId, m.scryfallId) }
                                    .padding(vertical = 2.dp),
                            ) {
                                Text("• ${m.cardName}", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(m.matchedTags.joinToString(", "), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                    if (entry.supporters.isNotEmpty()) {
                        Text(
                            text = "${t("Carte di Supporto", "Supporting Cards")} (${entry.supporters.size})",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = SynergyStaticColor,
                        )
                        entry.supporters.take(12).forEach { m ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onInspectDeckCard(m.deckCardId, m.scryfallId) }
                                    .padding(vertical = 2.dp),
                            ) {
                                Text("• ${m.cardName}", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(m.matchedTags.joinToString(", "), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            }
        }
    }
}
