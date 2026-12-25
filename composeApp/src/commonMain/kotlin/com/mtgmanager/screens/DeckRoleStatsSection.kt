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
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.mtgmanager.core.model.DeckCardRole
import com.mtgmanager.core.model.DeckRoleAnalysis
import com.mtgmanager.core.model.DeckRoleBucket
import com.mtgmanager.core.model.DeckRoleCardRef
import com.mtgmanager.core.model.EdhrecCommanderProfile
import com.mtgmanager.core.model.RoleTargetStatus
import com.mtgmanager.core.ui.components.CardThumbnail
import com.mtgmanager.core.ui.i18n.currentAppLanguage
import com.mtgmanager.core.ui.i18n.t
import com.mtgmanager.core.ui.theme.MtgTheme
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DeckRolesAndEdhrecSection(
    roleAnalysis: DeckRoleAnalysis,
    edhrecProfile: EdhrecCommanderProfile?,
    isEdhrecLoading: Boolean,
    hasCommander: Boolean,
    onRefreshEdhrec: () -> Unit,
    onInspectDeckCard: (deckCardId: String, scryfallId: String) -> Unit,
) {
    var expandedRole by remember { mutableStateOf<DeckCardRole?>(null) }
    var showCoreCards by remember { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(16.dp), modifier = Modifier.fillMaxWidth()) {
        // 1. Functional Roles Breakdown (Archidekt / Command Zone template)
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.padding(16.dp),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = t("Ruoli Funzionali del Mazzo", "Deck Functional Roles"),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = if (roleAnalysis.format.usesCommander) {
                            t("Analisi automatica (Ramp, Pesca, Removal, Wipe, Counter, Tutori, Ricorsione) confrontata con le linee guida standard Commander. Tocca una riga per vedere le carte.", "Automatic breakdown (Ramp, Draw, Removal, Wipes, Counters, Tutors, Recursion) compared against standard Commander guidelines. Tap a row to view cards.")
                        } else {
                            val archetypeName = roleAnalysis.detectedArchetype?.localizedLabel(currentAppLanguage())
                                ?: t("Costruito", "Constructed")
                            t(
                                "Analisi automatica per mazzi ${roleAnalysis.format.displayName} (archetipo rilevato: $archetypeName). I target si adattano allo stile del mazzo. Tocca una riga per vedere le carte.",
                                "Automatic breakdown for ${roleAnalysis.format.displayName} decks (detected archetype: $archetypeName). Targets adapt to your deck style. Tap a row to view cards.",
                            )
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                roleAnalysis.buckets.forEach { bucket ->
                    val isExpanded = expandedRole == bucket.role
                    RoleProgressRow(
                        bucket = bucket,
                        expanded = isExpanded,
                        onToggle = {
                            expandedRole = if (isExpanded) null else bucket.role
                        },
                        onInspectDeckCard = onInspectDeckCard,
                    )
                }

                // Core Synergy / Plan Cards row
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(enabled = roleAnalysis.coreSynergyCards.isNotEmpty()) {
                                showCoreCards = !showCoreCards
                            }
                            .padding(vertical = 4.dp),
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = t("Piano / Sinergia del Mazzo", "Deck Core Plan / Synergy"),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                text = t("Carte non-terra dedicate alla strategia principale (fuori dalle categorie utility sopra).", "Nonland cards dedicated to your main strategy (outside the utility categories above)."),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = "${roleAnalysis.coreSynergyCount}",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                            )
                            if (roleAnalysis.coreSynergyCards.isNotEmpty()) {
                                Icon(
                                    imageVector = if (showCoreCards) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }

                    AnimatedVisibility(visible = showCoreCards) {
                        RoleCardsChipGrid(
                            cards = roleAnalysis.coreSynergyCards,
                            onInspectDeckCard = onInspectDeckCard,
                        )
                    }
                }
            }
        }

        // 2. Card Types + EDHREC Commander Benchmark Card
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.padding(16.dp),
            ) {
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
                        Icon(
                            imageVector = Icons.Outlined.Insights,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp),
                        )
                        Column {
                            Text(
                                text = if (roleAnalysis.format.usesCommander) {
                                    t("Tipi di Carta & Confronto EDHREC", "Card Types & EDHREC Comparison")
                                } else {
                                    t("Ripartizione Tipi di Carta", "Card Type Breakdown")
                                },
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                            )
                            if (edhrecProfile != null) {
                                val decksFormatted = if (edhrecProfile.numDecks >= 1000) {
                                    val k = ((edhrecProfile.numDecks / 100.0).roundToInt()) / 10.0
                                    t("${k}k mazzi", "${k}k decks")
                                } else {
                                    t("${edhrecProfile.numDecks} mazzi", "${edhrecProfile.numDecks} decks")
                                }
                                Text(
                                    text = buildString {
                                        append(t("Media EDHREC per ${edhrecProfile.commanderName} ($decksFormatted", "EDHREC average for ${edhrecProfile.commanderName} ($decksFormatted"))
                                        edhrecProfile.rank?.let { append(" · Rank #$it") }
                                        edhrecProfile.salt?.let {
                                            val s = (it * 100.0).roundToInt() / 100.0
                                            append(" · Salt $s")
                                        }
                                        append(")")
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            } else if (roleAnalysis.format.usesCommander && !hasCommander) {
                                Text(
                                    text = t("Imposta una carta come Comandante (★ Cmd) per confrontare il mazzo con la media EDHREC.", "Set a card as Commander (★ Cmd) to compare your deck against EDHREC averages."),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }

                    if (roleAnalysis.format.usesCommander && hasCommander) {
                        FilledTonalButton(
                            enabled = !isEdhrecLoading,
                            onClick = onRefreshEdhrec,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        ) {
                            if (isEdhrecLoading) {
                                CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(14.dp))
                            } else {
                                Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(15.dp))
                            }
                            Spacer(modifier = Modifier.size(4.dp))
                            Text("EDHREC", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }

                // Type Comparison Table (Your Deck vs EDHREC Average)
                val typeRows = listOf(
                    Triple(t("Creature", "Creatures"), roleAnalysis.typeCounts["Creature"] ?: 0, edhrecProfile?.avgCreature),
                    Triple(t("Istantanei", "Instants"), roleAnalysis.typeCounts["Instant"] ?: 0, edhrecProfile?.avgInstant),
                    Triple(t("Stregonerie", "Sorceries"), roleAnalysis.typeCounts["Sorcery"] ?: 0, edhrecProfile?.avgSorcery),
                    Triple(t("Artefatti", "Artifacts"), roleAnalysis.typeCounts["Artifact"] ?: 0, edhrecProfile?.avgArtifact),
                    Triple(t("Incantesimi", "Enchantments"), roleAnalysis.typeCounts["Enchantment"] ?: 0, edhrecProfile?.avgEnchantment),
                    Triple("Planeswalker", roleAnalysis.typeCounts["Planeswalker"] ?: 0, edhrecProfile?.avgPlaneswalker),
                    Triple(t("Terre Totali", "Total Lands"), roleAnalysis.typeCounts["Land"] ?: 0, edhrecProfile?.avgLand),
                    Triple(t("  ↳ Terre Base", "  ↳ Basic Lands"), roleAnalysis.typeCounts["Basic Land"] ?: 0, edhrecProfile?.avgBasicLand),
                    Triple(t("  ↳ Terre Non-Base", "  ↳ Nonbasic Lands"), roleAnalysis.typeCounts["Nonbasic Land"] ?: 0, edhrecProfile?.avgNonbasicLand),
                )

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    typeRows.forEach { (label, mine, edhrecAvg) ->
                        TypeComparisonRow(
                            label = label,
                            myCount = mine,
                            edhrecAvg = edhrecAvg,
                        )
                    }
                }

                // EDHREC Community Themes & Bracket Distribution
                if (edhrecProfile != null && edhrecProfile.topThemes.isNotEmpty()) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = t("Temi più giocati su EDHREC", "Most Played Themes on EDHREC"),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            edhrecProfile.topThemes.forEach { theme ->
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                ) {
                                    Text(
                                        text = "${theme.name} (${theme.count})",
                                        style = MaterialTheme.typography.labelSmall,
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                    )
                                }
                            }
                        }
                    }
                }

                if (edhrecProfile != null && edhrecProfile.bracketDistribution.isNotEmpty()) {
                    val totalB = edhrecProfile.bracketDistribution.values.sum().coerceAtLeast(1)
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = t("Distribuzione Bracket su EDHREC", "EDHREC Bracket Distribution"),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            edhrecProfile.bracketDistribution.entries.sortedBy { it.key }.forEach { (level, count) ->
                                val pct = ((count.toDouble() / totalB) * 100.0).roundToInt()
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                                ) {
                                    Text(
                                        text = "B$level: $pct%",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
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

@Composable
private fun RoleProgressRow(
    bucket: DeckRoleBucket,
    expanded: Boolean,
    onToggle: () -> Unit,
    onInspectDeckCard: (deckCardId: String, scryfallId: String) -> Unit,
) {
    val ext = MtgTheme.extendedColors
    val barColor = when (bucket.status) {
        RoleTargetStatus.OPTIMAL -> ext.legalFg
        RoleTargetStatus.LOW -> ext.restrictedFg
        RoleTargetStatus.HIGH -> ext.priceTrendFg
        RoleTargetStatus.INFO -> MaterialTheme.colorScheme.primary
    }
    val statusBg = when (bucket.status) {
        RoleTargetStatus.OPTIMAL -> ext.legalBg
        RoleTargetStatus.LOW -> ext.restrictedBg
        RoleTargetStatus.HIGH -> ext.priceTrendBg
        RoleTargetStatus.INFO -> MaterialTheme.colorScheme.surfaceVariant
    }

    val progressMax = (bucket.targetMax ?: 10).coerceAtLeast(bucket.count).coerceAtLeast(1)
    val fillFraction = (bucket.count.toFloat() / progressMax.toFloat()).coerceIn(0f, 1f)

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = bucket.cards.isNotEmpty(), onClick = onToggle),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                val lang = currentAppLanguage()
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = bucket.role.localizedLabel(lang),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = bucket.role.localizedDescription(lang),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    val targetLabel = if (bucket.targetMin != null && bucket.targetMax != null) {
                        "${bucket.count} / ${bucket.targetMin}–${bucket.targetMax}"
                    } else {
                        "${bucket.count}"
                    }
                    Text(
                        text = targetLabel,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                    )
                    if (bucket.status != RoleTargetStatus.INFO) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = statusBg,
                            contentColor = barColor,
                        ) {
                            Text(
                                text = bucket.status.localizedLabel(lang),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                            )
                        }
                    }
                    if (bucket.cards.isNotEmpty()) {
                        Icon(
                            imageVector = if (expanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }

            // Progress track
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant),
            ) {
                if (fillFraction > 0f) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(fillFraction)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(999.dp))
                            .background(barColor),
                    )
                }
            }

            AnimatedVisibility(visible = expanded) {
                RoleCardsChipGrid(
                    cards = bucket.cards,
                    onInspectDeckCard = onInspectDeckCard,
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RoleCardsChipGrid(
    cards: List<DeckRoleCardRef>,
    onInspectDeckCard: (deckCardId: String, scryfallId: String) -> Unit,
) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier.padding(top = 6.dp),
    ) {
        cards.forEach { card ->
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.clickable { onInspectDeckCard(card.deckCardId, card.scryfallId) },
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 5.dp),
                ) {
                    if (!card.imageUriSmall.isNullOrBlank()) {
                        CardThumbnail(
                            imageUrl = card.imageUriSmall,
                            contentDescription = card.cardName,
                            cornerRadius = 3.dp,
                            modifier = Modifier.width(20.dp),
                        )
                    }
                    Text(
                        text = if (card.quantity > 1) "${card.quantity}x ${card.cardName}" else card.cardName,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun TypeComparisonRow(
    label: String,
    myCount: Int,
    edhrecAvg: Int?,
) {
    val maxScale = maxOf(myCount, edhrecAvg ?: 0, 1).coerceAtLeast(20)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = if (label.startsWith(" ")) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.width(122.dp),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Box(
            modifier = Modifier
                .weight(1f)
                .height(8.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant),
        ) {
            if (myCount > 0) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth((myCount.toFloat() / maxScale.toFloat()).coerceIn(0f, 1f))
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(999.dp))
                        .background(MaterialTheme.colorScheme.primary),
                )
            }
        }
        Text(
            text = "$myCount",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.width(28.dp),
        )
        if (edhrecAvg != null) {
            val diff = myCount - edhrecAvg
            val ext = MtgTheme.extendedColors
            val diffColor = when {
                kotlin.math.abs(diff) <= 3 -> ext.legalFg
                diff < -3 -> ext.restrictedFg
                else -> ext.priceTrendFg
            }
            val diffText = when {
                diff > 0 -> "+$diff"
                else -> "$diff"
            }
            Text(
                text = "EDHREC $edhrecAvg ($diffText)",
                style = MaterialTheme.typography.labelSmall,
                color = diffColor,
                modifier = Modifier.width(98.dp),
            )
        }
    }
}
