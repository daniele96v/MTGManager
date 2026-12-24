package com.mtgmanager.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircleOutline
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.mtgmanager.core.model.BracketReferenceCard
import com.mtgmanager.core.model.BracketReferenceSnapshot
import com.mtgmanager.core.model.BracketRuleDefinition
import com.mtgmanager.core.model.CommanderBracket
import com.mtgmanager.core.model.CommanderBracketKnowledge
import com.mtgmanager.core.model.GameChangerPillar
import com.mtgmanager.core.ui.components.CardThumbnail
import com.mtgmanager.core.ui.components.ManaCostRow
import com.mtgmanager.core.ui.i18n.currentAppLanguage
import com.mtgmanager.core.ui.i18n.t
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.ExperimentalTime
import kotlin.time.Instant

private enum class BracketReferenceTab(
    val labelIt: String,
    val labelEn: String,
) {
    RULES("Regole & Definizioni", "Rules & Definitions"),
    GAME_CHANGERS("Game Changers", "Game Changers"),
    FAST_MANA("Permanent Fast Mana", "Permanent Fast Mana"),
    MLD("Mass Land Denial", "Mass Land Denial"),
    EXTRA_TURNS("Turni Extra", "Extra Turns"),
    BANNED("Banlist Commander", "Commander Banlist"),
    TUTORS("Tutori Non-Terra", "Nonland Tutors"),
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalTime::class)
@Composable
fun BracketsReferenceScreen(
    snapshot: BracketReferenceSnapshot,
    isLoading: Boolean,
    lastLegalitySyncAt: Long?,
    onRefreshLive: () -> Unit,
    onRefreshLegality: () -> Unit,
    onOpenCardInCatalog: (String) -> Unit,
    onCopyCardName: (String) -> Unit,
) {
    val lang = currentAppLanguage()
    var selectedTab by remember { mutableStateOf(BracketReferenceTab.RULES) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedPillar by remember { mutableStateOf<GameChangerPillar?>(null) }

    val activeCards: List<BracketReferenceCard> = remember(selectedTab, snapshot, searchQuery, selectedPillar) {
        val base = when (selectedTab) {
            BracketReferenceTab.RULES -> emptyList()
            BracketReferenceTab.GAME_CHANGERS -> snapshot.gameChangers
            BracketReferenceTab.FAST_MANA -> snapshot.permanentFastMana
            BracketReferenceTab.MLD -> snapshot.massLandDenial
            BracketReferenceTab.EXTRA_TURNS -> snapshot.extraTurns
            BracketReferenceTab.BANNED -> snapshot.commanderBanned
            BracketReferenceTab.TUTORS -> snapshot.nonlandTutors
        }
        val byPillar = if (selectedTab == BracketReferenceTab.GAME_CHANGERS && selectedPillar != null) {
            base.filter { it.pillar == selectedPillar }
        } else {
            base
        }
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) byPillar
        else byPillar.filter {
            it.name.lowercase().contains(q) || it.typeLine?.lowercase()?.contains(q) == true
        }
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        // 1. Header
        item(key = "header") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Shield,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(28.dp),
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = t("Regole Bracket & Liste Carte", "Bracket Rules & Card Lists"),
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = t(
                                "Riferimento ufficiale WotC CFP · Aggiornato al ${CommanderBracketKnowledge.RULES_UPDATED_DATE_IT}",
                                "Official WotC CFP reference · Updated ${CommanderBracketKnowledge.RULES_UPDATED_DATE_EN}",
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FilledTonalButton(
                        enabled = !isLoading,
                        onClick = onRefreshLive,
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                        } else {
                            Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                        }
                        Spacer(modifier = Modifier.size(6.dp))
                        Text(t("Aggiorna liste live", "Refresh live lists"))
                    }
                    OutlinedButton(onClick = onRefreshLegality) {
                        Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.size(6.dp))
                        Text(t("Aggiorna legalità", "Refresh legality"))
                    }
                }
            }
        }

        // 2. Sources & Runtime Diff Card
        item(key = "sources") {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(14.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Info,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = t("Fonti ufficiali & stato aggiornamento", "Official sources & update status"),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                    Text(
                        text = t(
                            "• Regole & soglie Bracket: Wizards of the Coast — Commander Format Panel (aggiornate al ${CommanderBracketKnowledge.RULES_UPDATED_DATE_IT})",
                            "• Bracket rules & thresholds: Wizards of the Coast — Commander Format Panel (updated ${CommanderBracketKnowledge.RULES_UPDATED_DATE_EN})",
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = t(
                            "• Liste carte live (runtime): Scryfall API (api.scryfall.com: is:gamechanger, otag:mass-land-denial, otag:extra-turn, banned:commander)",
                            "• Live card lists (runtime): Scryfall API (api.scryfall.com: is:gamechanger, otag:mass-land-denial, otag:extra-turn, banned:commander)",
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = t(
                            "• Analisi combo & classificazione mazzi: Commander Spellbook API (backend.commanderspellbook.com)",
                            "• Combo analysis & deck classification: Commander Spellbook API (backend.commanderspellbook.com)",
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )

                    val fetchedAt = snapshot.fetchedAtMillis
                    val liveLabel = if (snapshot.isFromLiveScryfall && fetchedAt != null) {
                        t(
                            "Liste live aggiornate il: ${formatDateTime(fetchedAt)}",
                            "Live lists updated: ${formatDateTime(fetchedAt)}",
                        )
                    } else {
                        t(
                            "Stato: Baseline offline (${CommanderBracketKnowledge.RULES_UPDATED_SHORT_IT}) — premi \"Aggiorna liste live\" per sincronizzare Scryfall",
                            "Status: Offline baseline (${CommanderBracketKnowledge.RULES_UPDATED_SHORT_EN}) — tap \"Refresh live lists\" to sync Scryfall",
                        )
                    }
                    val legalityLabel = lastLegalitySyncAt?.let {
                        t("Ultimo sync legalità DB locale: ${formatDateTime(it)}", "Last local DB legality sync: ${formatDateTime(it)}")
                    } ?: t("Ultimo sync legalità DB locale: mai", "Last local DB legality sync: never")

                    Text(text = liveLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface)
                    Text(text = legalityLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

                    if (snapshot.isFromLiveScryfall) {
                        val hasDiff = snapshot.addedGameChangersLive.isNotEmpty() || snapshot.removedGameChangersLive.isNotEmpty()
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (hasDiff) Color(0xFF3E2912) else Color(0xFF153429),
                            border = BorderStroke(1.dp, if (hasDiff) Color(0xFF6E4B1F) else Color(0xFF285E4B)),
                            modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                        ) {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.padding(10.dp),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Icon(
                                        imageVector = if (hasDiff) Icons.Outlined.WarningAmber else Icons.Outlined.CheckCircleOutline,
                                        contentDescription = null,
                                        tint = if (hasDiff) Color(0xFFFCD34D) else Color(0xFF6EE7B7),
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Text(
                                        text = if (hasDiff) {
                                            t(
                                                "Rilevate variazioni runtime rispetto al ${CommanderBracketKnowledge.RULES_UPDATED_DATE_IT}!",
                                                "Runtime changes detected vs ${CommanderBracketKnowledge.RULES_UPDATED_DATE_EN}!",
                                            )
                                        } else {
                                            t(
                                                "Allineato al 100% con Scryfall live (nessuna variazione Game Changers dal ${CommanderBracketKnowledge.RULES_UPDATED_SHORT_IT})",
                                                "100% synced with live Scryfall (no Game Changers changes since ${CommanderBracketKnowledge.RULES_UPDATED_SHORT_EN})",
                                            )
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (hasDiff) Color(0xFFFCD34D) else Color(0xFF6EE7B7),
                                    )
                                }
                                if (snapshot.addedGameChangersLive.isNotEmpty()) {
                                    Text(
                                        text = "+ ${t("Aggiunte live", "Added live")}: ${snapshot.addedGameChangersLive.joinToString(", ")}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color(0xFFFCD34D),
                                    )
                                }
                                if (snapshot.removedGameChangersLive.isNotEmpty()) {
                                    Text(
                                        text = "− ${t("Rimosse live", "Removed live")}: ${snapshot.removedGameChangersLive.joinToString(", ")}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color(0xFFFDA4AF),
                                    )
                                }
                            }
                        }
                    }

                    snapshot.errorMessage?.let { err ->
                        Text(
                            text = t("Nota sync live: $err", "Live sync note: $err"),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                }
            }
        }

        // 3. Category Tabs
        item(key = "tabs") {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                BracketReferenceTab.entries.forEach { tab ->
                    val countSuffix = when (tab) {
                        BracketReferenceTab.RULES -> ""
                        BracketReferenceTab.GAME_CHANGERS -> " (${snapshot.gameChangers.size})"
                        BracketReferenceTab.FAST_MANA -> " (${snapshot.permanentFastMana.size})"
                        BracketReferenceTab.MLD -> " (${snapshot.massLandDenial.size})"
                        BracketReferenceTab.EXTRA_TURNS -> " (${snapshot.extraTurns.size})"
                        BracketReferenceTab.BANNED -> " (${snapshot.commanderBanned.size})"
                        BracketReferenceTab.TUTORS -> " (${snapshot.nonlandTutors.size})"
                    }
                    val baseLabel = if (lang == com.mtgmanager.core.model.ResolvedAppLanguage.EN) tab.labelEn else tab.labelIt
                    FilterChip(
                        selected = selectedTab == tab,
                        onClick = {
                            selectedTab = tab
                            if (tab != BracketReferenceTab.GAME_CHANGERS) selectedPillar = null
                        },
                        label = { Text("$baseLabel$countSuffix") },
                    )
                }
            }
        }

        // 4. Content
        if (selectedTab == BracketReferenceTab.RULES) {
            item(key = "brackets-title") {
                Text(
                    text = t(
                        "I 5 Bracket ufficiali (WotC ${CommanderBracketKnowledge.RULES_UPDATED_SHORT_IT})",
                        "The 5 official Brackets (WotC ${CommanderBracketKnowledge.RULES_UPDATED_SHORT_EN})",
                    ),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            items(CommanderBracket.entries, key = { "b-${it.level}" }) { bracket ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(12.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            CommanderBracketBadge(bracket = bracket, compact = false)
                            Text(
                                text = t(
                                    "Durata attesa: ${bracket.localizedTurnExpectation(lang)}",
                                    "Expected: ${bracket.localizedTurnExpectation(lang)}",
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Text(
                            text = bracket.localizedSummary(lang),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }
            item(key = "defs-title") {
                Text(
                    text = t("Definizioni & regole peculiari", "Key definitions & rules"),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(top = 6.dp),
                )
            }
            items(CommanderBracketKnowledge.PECULIAR_DEFINITIONS, key = { "def-${it.id}" }) { def ->
                RuleDefinitionCard(def = def)
            }
        } else {
            // Source explanation for the selected card list
            item(key = "list-source") {
                val desc = when (selectedTab) {
                    BracketReferenceTab.GAME_CHANGERS -> t(
                        "Fonte live: Scryfall is:gamechanger · Lista ufficiale WotC CFP (${CommanderBracketKnowledge.RULES_UPDATED_DATE_IT}). 0 in B1–B2, max 3 in B3, max 6 in B4, illimitati in B5.",
                        "Live source: Scryfall is:gamechanger · Official WotC CFP list (${CommanderBracketKnowledge.RULES_UPDATED_DATE_EN}). 0 in B1–B2, max 3 in B3, max 6 in B4, unlimited in B5.",
                    )
                    BracketReferenceTab.FAST_MANA -> t(
                        "Fonte: WotC CFP (${CommanderBracketKnowledge.RULES_UPDATED_DATE_IT}) + metadati Scryfall. Vietata in B1–B3, max 3 in B4, 4+ → B5 Unlimited. Sol Ring escluso.",
                        "Source: WotC CFP (${CommanderBracketKnowledge.RULES_UPDATED_DATE_EN}) + Scryfall metadata. Banned in B1–B3, max 3 in B4, 4+ → B5 Unlimited. Sol Ring excluded.",
                    )
                    BracketReferenceTab.MLD -> t(
                        "Fonte live: Scryfall Tagger otag:mass-land-denial f:commander (arricchito con Commander Spellbook). Vietata in B1–B4 → spinge direttamente in B5 Unlimited.",
                        "Live source: Scryfall Tagger otag:mass-land-denial f:commander (enriched with Commander Spellbook). Prohibited in B1–B4 → directly B5 Unlimited.",
                    )
                    BracketReferenceTab.EXTRA_TURNS -> t(
                        "Fonte live: Scryfall Tagger otag:extra-turn f:commander. Max 1 non concatenabile in B1–B3; turni extra a catena ammessi da B4 High-Power.",
                        "Live source: Scryfall Tagger otag:extra-turn f:commander. Max 1 non-chained in B1–B3; chained extra turns allowed from B4 High-Power.",
                    )
                    BracketReferenceTab.BANNED -> t(
                        "Fonte live: Scryfall banned:commander. Carte non legali nel formato Commander ufficiale.",
                        "Live source: Scryfall banned:commander. Cards not legal in official Commander.",
                    )
                    BracketReferenceTab.TUTORS -> t(
                        "Fonte: elenco curato locale (non-land tutors) + metadati Scryfall. Informativo per il confronto Rule 0 pre-partita.",
                        "Source: curated local list (nonland tutors) + Scryfall metadata. Informational for pre-game Rule 0 discussion.",
                    )
                    BracketReferenceTab.RULES -> ""
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = desc,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(12.dp),
                    )
                }
            }

            if (selectedTab == BracketReferenceTab.GAME_CHANGERS) {
                item(key = "pillar-filters") {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        FilterChip(
                            selected = selectedPillar == null,
                            onClick = { selectedPillar = null },
                            label = { Text(t("Tutti", "All")) },
                        )
                        GameChangerPillar.entries.forEach { pillar ->
                            FilterChip(
                                selected = selectedPillar == pillar,
                                onClick = { selectedPillar = if (selectedPillar == pillar) null else pillar },
                                label = { Text(pillar.localizedLabel(lang)) },
                            )
                        }
                    }
                }
            }

            item(key = "search-bar") {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                    placeholder = { Text(t("Filtra carte per nome o tipo…", "Filter cards by name or type…")) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            if (activeCards.isEmpty()) {
                item(key = "empty-list") {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = if (selectedTab == BracketReferenceTab.BANNED && !snapshot.isFromLiveScryfall) {
                                t(
                                    "Premi \"Aggiorna liste live\" per scaricare la banlist ufficiale Commander da Scryfall.",
                                    "Tap \"Refresh live lists\" to load the official Commander banlist from Scryfall.",
                                )
                            } else {
                                t("Nessuna carta corrisponde al filtro.", "No cards match the current filter.")
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(16.dp),
                        )
                    }
                }
            } else {
                items(activeCards, key = { "${selectedTab.name}-${it.name}" }) { card ->
                    BracketReferenceCardRow(
                        card = card,
                        onOpenInCatalog = { onOpenCardInCatalog(card.name) },
                        onCopyName = { onCopyCardName(card.name) },
                    )
                }
            }
        }
    }
}

@Composable
private fun RuleDefinitionCard(def: BracketRuleDefinition) {
    val lang = currentAppLanguage()
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.padding(12.dp),
        ) {
            Text(
                text = def.localizedTitle(lang),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = def.localizedSummary(lang),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
            ) {
                Text(
                    text = def.localizedBracketImpact(lang),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                )
            }
            Text(
                text = "${t("Fonte", "Source")}: ${def.localizedSource(lang)}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BracketReferenceCardRow(
    card: BracketReferenceCard,
    onOpenInCatalog: () -> Unit,
    onCopyName: () -> Unit,
) {
    val lang = currentAppLanguage()
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpenInCatalog),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
        ) {
            if (!card.imageUriSmall.isNullOrBlank()) {
                CardThumbnail(
                    imageUrl = card.imageUriSmall,
                    contentDescription = card.name,
                    cornerRadius = 5.dp,
                    modifier = Modifier.width(34.dp),
                )
            }
            Column(
                verticalArrangement = Arrangement.spacedBy(2.dp),
                modifier = Modifier.weight(1f),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = card.name,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    card.manaCost?.takeIf { it.isNotBlank() }?.let { mc ->
                        ManaCostRow(manaCost = mc, symbolSize = 14.dp)
                    }
                }
                if (!card.typeLine.isNullOrBlank()) {
                    Text(
                        text = card.typeLine!!,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (card.pillar != null || card.isPermanentFastMana) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        card.pillar?.let { pillar ->
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = if (card.isPermanentFastMana) Color(0xFF421825) else Color(0xFF3E2912),
                                contentColor = if (card.isPermanentFastMana) Color(0xFFFDA4AF) else Color(0xFFFCD34D),
                            ) {
                                Text(
                                    text = pillar.localizedShortTag(lang),
                                    style = MaterialTheme.typography.labelSmall,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                )
                            }
                        }
                    }
                }
            }
            IconButton(onClick = onCopyName) {
                Icon(
                    imageVector = Icons.Outlined.ContentCopy,
                    contentDescription = t("Copia nome", "Copy name"),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
    }
}

@OptIn(ExperimentalTime::class)
private fun formatDateTime(millis: Long): String {
    val dt = Instant.fromEpochMilliseconds(millis).toLocalDateTime(TimeZone.currentSystemDefault())
    val day = dt.day.toString().padStart(2, '0')
    val month = dt.month.ordinal.plus(1).toString().padStart(2, '0')
    val hour = dt.hour.toString().padStart(2, '0')
    val minute = dt.minute.toString().padStart(2, '0')
    return "$day/$month/${dt.year} $hour:$minute"
}
