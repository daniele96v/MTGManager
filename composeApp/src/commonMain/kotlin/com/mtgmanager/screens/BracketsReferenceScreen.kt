package com.mtgmanager.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.CheckCircleOutline
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mtgmanager.core.model.BracketReferenceCard
import com.mtgmanager.core.model.BracketReferenceSnapshot
import com.mtgmanager.core.model.BracketRuleDefinition
import com.mtgmanager.core.model.CommanderBracket
import com.mtgmanager.core.model.CommanderBracketKnowledge
import com.mtgmanager.core.model.Currency
import com.mtgmanager.core.model.GameChangerPillar
import com.mtgmanager.core.ui.adaptive.LocalWindowWidthClass
import com.mtgmanager.core.ui.adaptive.WindowWidthClass
import com.mtgmanager.core.ui.components.ArchidektTabItem
import com.mtgmanager.core.ui.components.ArchidektTabStrip
import com.mtgmanager.core.ui.components.ArchidektTagChip
import com.mtgmanager.core.ui.components.CardArtThumbnail
import com.mtgmanager.core.ui.components.CardDisplayMode
import com.mtgmanager.core.ui.components.CardGridSize
import com.mtgmanager.core.ui.components.CardViewOptionsMenu
import com.mtgmanager.core.ui.components.CardVisualGridTile
import com.mtgmanager.core.ui.components.CardZoomLightbox
import com.mtgmanager.core.ui.components.CompactToolbarSearchField
import com.mtgmanager.core.ui.components.ManaCostRow
import com.mtgmanager.core.ui.i18n.currentAppLanguage
import com.mtgmanager.core.ui.i18n.t
import com.mtgmanager.core.ui.theme.ArchidektCardShape
import com.mtgmanager.core.ui.theme.ArchidektControlShape
import com.mtgmanager.core.ui.theme.ArchidektDialogShape
import com.mtgmanager.core.ui.theme.MtgTheme
import com.mtgmanager.platform.getPlatformInfo
import com.mtgmanager.state.CardInspectorNavItem
import com.mtgmanager.state.CardInspectorOrigin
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

private enum class BracketRuleTone {
    PROHIBITED,
    LIMITED,
    ALLOWED,
}

private data class BracketRuleCheckItem(
    val tone: BracketRuleTone,
    val textIt: String,
    val textEn: String,
    val targetTab: BracketReferenceTab? = null,
)

private data class BracketInfographicSpec(
    val bracket: CommanderBracket,
    val accent: Color,
    val badgeColor: Color,
    val displayTitle: String,
    val expectTitleIt: String,
    val expectTitleEn: String,
    val expectDetailIt: String,
    val expectDetailEn: String,
    val turnPillIt: String,
    val turnPillEn: String,
    val rules: List<BracketRuleCheckItem>,
    val showCedhCallout: Boolean = false,
)

private val BracketSpecs: List<BracketInfographicSpec> = listOf(
    BracketInfographicSpec(
        bracket = CommanderBracket.EXHIBITION,
        accent = Color(0xFF6EE7B7),
        badgeColor = Color(0xFF15803D),
        displayTitle = "EXHIBITION",
        expectTitleIt = "Regole flessibili e tema puro",
        expectTitleEn = "Flexible rules & pure theme",
        expectDetailIt = "Mazzi espressivi che sacrificano potenza per flavor, novità o divertimento al tavolo.",
        expectDetailEn = "Expressive decks that intentionally trade power for maximum flavor, novelty, or fun.",
        turnPillIt = "~9+ turni di setup",
        turnPillEn = "~9+ turns of setup",
        rules = listOf(
            BracketRuleCheckItem(BracketRuleTone.PROHIBITED, "0 Game Changers", "NO Game Changers", BracketReferenceTab.GAME_CHANGERS),
            BracketRuleCheckItem(BracketRuleTone.LIMITED, "0–1 Turno Extra (non concatenabile)", "0–1 Intentional Extra Turns", BracketReferenceTab.EXTRA_TURNS),
            BracketRuleCheckItem(BracketRuleTone.PROHIBITED, "Nessuna Combo a 2 carte (loop/lock/win)", "NO 2-Card Combos (loop/lock/win)"),
            BracketRuleCheckItem(BracketRuleTone.PROHIBITED, "Nessuna Mass Land Denial", "NO Mass Land Denial", BracketReferenceTab.MLD),
        ),
    ),
    BracketInfographicSpec(
        bracket = CommanderBracket.BATTLECRUISER,
        accent = Color(0xFF67E8F9),
        badgeColor = Color(0xFF0E7490),
        displayTitle = "BATTLECRUISER",
        expectTitleIt = "Partite proattive a bassa pressione",
        expectTitleEn = "Low-pressure, proactive play",
        expectDetailIt = "Spazio a creatività e piani incrementali ben telegrafati nel corso di più turni.",
        expectDetailEn = "Room for creativity and incremental win conditions telegraphed over several turns.",
        turnPillIt = "~8+ turni di setup",
        turnPillEn = "~8+ turns of setup",
        rules = listOf(
            BracketRuleCheckItem(BracketRuleTone.PROHIBITED, "0 Game Changers", "NO Game Changers", BracketReferenceTab.GAME_CHANGERS),
            BracketRuleCheckItem(BracketRuleTone.LIMITED, "0–1 Turno Extra (non concatenabile)", "0–1 Intentional Extra Turns", BracketReferenceTab.EXTRA_TURNS),
            BracketRuleCheckItem(BracketRuleTone.PROHIBITED, "Nessuna Combo a 2 carte (loop/lock/win)", "NO 2-Card Combos (loop/lock/win)"),
            BracketRuleCheckItem(BracketRuleTone.PROHIBITED, "Nessuna Mass Land Denial", "NO Mass Land Denial", BracketReferenceTab.MLD),
        ),
    ),
    BracketInfographicSpec(
        bracket = CommanderBracket.CLASH,
        accent = Color(0xFF93C5FD),
        badgeColor = Color(0xFF2563EB),
        displayTitle = "CLASH",
        expectTitleIt = "Gameplay dinamico e sinergico",
        expectTitleEn = "Dynamic, splashy gameplay",
        expectDetailIt = "Piani coerenti e interazione regolare, capaci di chiudere da una board forte in 1–2 turni.",
        expectDetailEn = "Consistent game plans and regular disruption, converting a strong board into a win.",
        turnPillIt = "~6–7 turni di setup",
        turnPillEn = "~6–7 turns of setup",
        rules = listOf(
            BracketRuleCheckItem(BracketRuleTone.LIMITED, "0–3 Game Changers (0 Permanent Fast Mana)", "0–3 Game Changers (no Fast Mana)", BracketReferenceTab.GAME_CHANGERS),
            BracketRuleCheckItem(BracketRuleTone.LIMITED, "0–1 Turno Extra (non concatenabile)", "0–1 Intentional Extra Turns", BracketReferenceTab.EXTRA_TURNS),
            BracketRuleCheckItem(BracketRuleTone.PROHIBITED, "Nessuna Combo a 2 carte (loop/lock/win)", "NO 2-Card Combos (loop/lock/win)"),
            BracketRuleCheckItem(BracketRuleTone.PROHIBITED, "Nessuna Mass Land Denial", "NO Mass Land Denial", BracketReferenceTab.MLD),
        ),
    ),
    BracketInfographicSpec(
        bracket = CommanderBracket.HIGH_POWER,
        accent = Color(0xFFFCD34D),
        badgeColor = Color(0xFFCA8A04),
        displayTitle = "HIGH-POWER",
        expectTitleIt = "Gioco esplosivo e ad alta potenza",
        expectTitleEn = "Explosive, powerful gameplay",
        expectDetailIt = "Minacce potenti, interazione incisiva e chiusure rapide anche senza board precedente.",
        expectDetailEn = "Potent threats, incisive disruption, and abrupt wins from little prior board state.",
        turnPillIt = "~5 turni di setup",
        turnPillEn = "~5 turns of setup",
        rules = listOf(
            BracketRuleCheckItem(BracketRuleTone.LIMITED, "0–6 Game Changers (max 3 Permanent Fast Mana)", "0–6 Game Changers (max 3 Fast Mana)", BracketReferenceTab.FAST_MANA),
            BracketRuleCheckItem(BracketRuleTone.ALLOWED, "Combo a 2 carte e Turni Extra a catena ammessi", "2-Card Combos & chained turns allowed", BracketReferenceTab.EXTRA_TURNS),
            BracketRuleCheckItem(BracketRuleTone.PROHIBITED, "Nessuna Mass Land Denial", "NO Mass Land Denial", BracketReferenceTab.MLD),
        ),
    ),
    BracketInfographicSpec(
        bracket = CommanderBracket.UNLIMITED,
        accent = Color(0xFFFDA4AF),
        badgeColor = Color(0xFFBE123C),
        displayTitle = "UNLIMITED",
        expectTitleIt = "Velocità massima, margini stretti",
        expectTitleEn = "Fast, intricate, razor-thin margins",
        expectDetailIt = "Mazzi turbo progettati per performare in qualsiasi condizione e puntare alla vittoria.",
        expectDetailEn = "Turbo-charged decks built to perform under any circumstance and prioritize victory.",
        turnPillIt = "Qualsiasi turno",
        turnPillEn = "Any turn",
        rules = listOf(
            BracketRuleCheckItem(BracketRuleTone.ALLOWED, "Nessuna restrizione di mazzo (solo Banlist Commander)", "No deck restrictions (Commander Banlist only)", BracketReferenceTab.BANNED),
            BracketRuleCheckItem(BracketRuleTone.ALLOWED, "7+ Game Changers, 4+ Fast Mana e MLD ammessi", "7+ GC, 4+ Fast Mana & MLD allowed", BracketReferenceTab.MLD),
        ),
        showCedhCallout = true,
    ),
)

@OptIn(ExperimentalLayoutApi::class, ExperimentalTime::class)
@Composable
fun BracketsReferenceScreen(
    snapshot: BracketReferenceSnapshot,
    isLoading: Boolean,
    lastLegalitySyncAt: Long?,
    onRefreshLive: () -> Unit,
    onRefreshLegality: () -> Unit,
    onInspectCard: (cardName: String, onNotFound: () -> Unit) -> Unit,
    onInspectCardList: ((items: List<CardInspectorNavItem>, index: Int, onNotFound: () -> Unit) -> Unit)? = null,
    onCopyCardName: (String) -> Unit,
) {
    val lang = currentAppLanguage()
    val widthClass = LocalWindowWidthClass.current
    val isDesktop = remember { getPlatformInfo().isDesktop }
    var selectedTab by remember { mutableStateOf(BracketReferenceTab.RULES) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedPillar by remember { mutableStateOf<GameChangerPillar?>(null) }
    var isGridView by remember { mutableStateOf(false) }
    var gridSize by remember { mutableStateOf(CardGridSize.MEDIUM) }
    var fallbackLightboxCard by remember { mutableStateOf<BracketReferenceCard?>(null) }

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
    val navItems = remember(activeCards) {
        activeCards.map { card ->
            CardInspectorNavItem(
                origin = CardInspectorOrigin.PREVIEW,
                entryId = "bracket-${card.name}",
                scryfallId = card.scryfallId,
                cardName = card.name,
            )
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val hSpacing = gridSize.gridHorizontalSpacing(widthClass)
        val gridCols = if (widthClass == WindowWidthClass.COMPACT) {
            gridSize.compactColumnCount
        } else {
            ((maxWidth - 32.dp + hSpacing) / (gridSize.minCellWidth + hSpacing))
                .toInt()
                .coerceAtLeast(1)
        }

        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.fillMaxSize(),
        ) {
        // 1. Hero Infographic Header
        item(key = "header") {
            BracketHeroHeader(
                isLoading = isLoading,
                onRefreshLive = onRefreshLive,
                onRefreshLegality = onRefreshLegality,
            )
        }

        // 2. Runtime diff alert (only shown prominently when Scryfall live detected changes)
        if (snapshot.isFromLiveScryfall &&
            (snapshot.addedGameChangersLive.isNotEmpty() || snapshot.removedGameChangersLive.isNotEmpty())
        ) {
            item(key = "runtime-diff-alert") {
                RuntimeDiffBanner(snapshot = snapshot)
            }
        }

        // 3. Category Tabs (Archidekt / EDHREC crisp underline strip)
        item(key = "tabs") {
            val tabItems = remember(snapshot, lang) {
                BracketReferenceTab.entries.map { tab ->
                    val count = when (tab) {
                        BracketReferenceTab.RULES -> null
                        BracketReferenceTab.GAME_CHANGERS -> snapshot.gameChangers.size
                        BracketReferenceTab.FAST_MANA -> snapshot.permanentFastMana.size
                        BracketReferenceTab.MLD -> snapshot.massLandDenial.size
                        BracketReferenceTab.EXTRA_TURNS -> snapshot.extraTurns.size
                        BracketReferenceTab.BANNED -> snapshot.commanderBanned.size
                        BracketReferenceTab.TUTORS -> snapshot.nonlandTutors.size
                    }
                    val baseLabel = if (lang == com.mtgmanager.core.model.ResolvedAppLanguage.EN) tab.labelEn else tab.labelIt
                    ArchidektTabItem(label = baseLabel, count = count)
                }
            }
            ArchidektTabStrip(
                tabs = tabItems,
                selectedIndex = BracketReferenceTab.entries.indexOf(selectedTab).coerceAtLeast(0),
                onSelect = { idx ->
                    val tab = BracketReferenceTab.entries[idx]
                    selectedTab = tab
                    if (tab != BracketReferenceTab.GAME_CHANGERS) selectedPillar = null
                },
            )
        }

        // 4. Content
        if (selectedTab == BracketReferenceTab.RULES) {
            if (isDesktop) {
                // Iconic Gradient Progression Ribbon (1 → Synergy → 2 → Game Changers → 3 → Fast Mana → 4 → No Restrictions → 5)
                item(key = "progression-ribbon") {
                    BracketProgressionRibbon(
                        onJumpToTab = { target ->
                            selectedTab = target
                            selectedPillar = null
                        },
                    )
                }
            }

            // 5 Framed Bracket Infographic Columns (5-up on desktop, smooth horizontal carousel on mobile)
            item(key = "brackets-infographic-grid") {
                BracketInfographicGrid(
                    onJumpToTab = { target ->
                        selectedTab = target
                        selectedPillar = null
                    },
                )
            }

            // Key definitions grid (2 columns on desktop, 1 on mobile)
            item(key = "defs-title") {
                Text(
                    text = t("Definizioni & regole peculiari", "Key definitions & rules"),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }
            item(key = "defs-grid") {
                DefinitionsResponsiveGrid(definitions = CommanderBracketKnowledge.PECULIAR_DEFINITIONS)
            }

            // Official sources & live sync status card
            item(key = "sources") {
                BracketSourcesCard(
                    snapshot = snapshot,
                    lastLegalitySyncAt = lastLegalitySyncAt,
                )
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
                    shape = ArchidektCardShape,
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
                        ArchidektTagChip(
                            label = t("Tutti", "All"),
                            selected = selectedPillar == null,
                            onClick = { selectedPillar = null },
                        )
                        GameChangerPillar.entries.forEach { pillar ->
                            ArchidektTagChip(
                                label = pillar.localizedLabel(lang),
                                selected = selectedPillar == pillar,
                                onClick = { selectedPillar = if (selectedPillar == pillar) null else pillar },
                            )
                        }
                    }
                }
            }

            item(key = "search-bar") {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    CardViewOptionsMenu(
                        displayMode = if (isGridView) CardDisplayMode.GRID else CardDisplayMode.LIST,
                        gridSize = gridSize,
                        showTableOption = false,
                        onSelectDisplayMode = { mode -> isGridView = mode == CardDisplayMode.GRID },
                        onSelectGridSize = { gridSize = it },
                    )
                    CompactToolbarSearchField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = t("Filtra carte per nome o tipo…", "Filter cards by name or type…"),
                        modifier = Modifier.weight(1f),
                    )
                }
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
            } else if (isGridView) {
                val isCompactTile = gridSize.isCompactTile(widthClass)
                val rows = activeCards.chunked(gridCols)
                itemsIndexed(
                    items = rows,
                    key = { idx, row -> "${selectedTab.name}-grid-$idx-${row.firstOrNull()?.name}" },
                ) { _, rowCards ->
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(hSpacing),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        rowCards.forEach { card ->
                            val cardIdx = activeCards.indexOf(card).coerceAtLeast(0)
                            CardVisualGridTile(
                                cardName = card.name,
                                imageUrl = card.imageUriNormal ?: card.imageUriSmall,
                                subtitle = card.pillar?.localizedShortTag(lang) ?: card.typeLine.orEmpty(),
                                priceAmount = null,
                                priceCurrency = Currency.EUR,
                                onCardClick = {
                                    val onFallback: () -> Unit = {
                                        val img = card.imageUriNormal ?: card.imageUriSmall
                                        if (!img.isNullOrBlank()) {
                                            fallbackLightboxCard = card
                                        }
                                    }
                                    if (onInspectCardList != null) {
                                        onInspectCardList(navItems, cardIdx, onFallback)
                                    } else {
                                        onInspectCard(card.name, onFallback)
                                    }
                                },
                                onCopyName = { onCopyCardName(card.name) },
                                compactTile = isCompactTile,
                                modifier = Modifier.weight(1f),
                            )
                        }
                        repeat(gridCols - rowCards.size) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            } else {
                itemsIndexed(activeCards, key = { _, it -> "${selectedTab.name}-${it.name}" }) { cardIdx, card ->
                    BracketReferenceCardRow(
                        card = card,
                        onOpenInCatalog = {
                            val onFallback: () -> Unit = {
                                val img = card.imageUriNormal ?: card.imageUriSmall
                                if (!img.isNullOrBlank()) {
                                    fallbackLightboxCard = card
                                }
                            }
                            if (onInspectCardList != null) {
                                onInspectCardList(navItems, cardIdx, onFallback)
                            } else {
                                onInspectCard(card.name, onFallback)
                            }
                        },
                        onCopyName = { onCopyCardName(card.name) },
                    )
                }
            }
        }
        }
    }

    fallbackLightboxCard?.let { fb ->
        val img = fb.imageUriNormal ?: fb.imageUriSmall
        if (!img.isNullOrBlank()) {
            CardZoomLightbox(
                imageUrl = img,
                cardName = fb.name,
                onDismiss = { fallbackLightboxCard = null },
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BracketHeroHeader(
    isLoading: Boolean,
    onRefreshLive: () -> Unit,
    onRefreshLegality: () -> Unit,
) {
    Surface(
        shape = ArchidektDialogShape,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            Color(0xFF15803D).copy(alpha = 0.16f),
                            Color(0xFF0E7490).copy(alpha = 0.14f),
                            Color(0xFF2563EB).copy(alpha = 0.12f),
                            Color(0xFFCA8A04).copy(alpha = 0.10f),
                            Color(0xFFBE123C).copy(alpha = 0.12f),
                            Color.Transparent,
                        ),
                    ),
                ),
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.padding(16.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                Brush.linearGradient(
                                    listOf(
                                        Color(0xFF15803D),
                                        Color(0xFF0E7490),
                                        Color(0xFF2563EB),
                                    ),
                                ),
                            ),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Shield,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                            itemVerticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "COMMANDER BRACKETS",
                                style = MaterialTheme.typography.titleLarge.copy(letterSpacing = 0.8.sp),
                                fontWeight = FontWeight.Black,
                            )
                            Surface(
                                shape = ArchidektControlShape,
                                color = Color(0xFFBE123C),
                                contentColor = Color.White,
                            ) {
                                Text(
                                    text = t(
                                        "WotC CFP · ${CommanderBracketKnowledge.RULES_UPDATED_SHORT_IT.uppercase()}",
                                        "WotC CFP · ${CommanderBracketKnowledge.RULES_UPDATED_SHORT_EN.uppercase()}",
                                    ),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.5.dp),
                                )
                            }
                        }
                        Text(
                            text = t(
                                "Strumento di comunicazione per allineare aspettative e intento prima della partita (Rule 0).",
                                "A communication tool to guide pregame conversations about expectations and player intent (Rule 0).",
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    itemVerticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    LegendDot(
                        color = Color(0xFF6EE7B7),
                        text = t("Deckbuilding Espressivo (B1–B3)", "Expressive Deck Building (B1–B3)"),
                    )
                    LegendDot(
                        color = Color(0xFFFDA4AF),
                        text = t("Deckbuilding Competitivo (B4–B5)", "Competitive Deck Building (B4–B5)"),
                    )
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FilledTonalButton(
                        enabled = !isLoading,
                        onClick = onRefreshLive,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier.height(34.dp),
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(15.dp))
                        } else {
                            Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                        }
                        Spacer(modifier = Modifier.size(6.dp))
                        Text(t("Aggiorna liste live", "Refresh live lists"), style = MaterialTheme.typography.labelMedium)
                    }
                    OutlinedButton(
                        onClick = onRefreshLegality,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier.height(34.dp),
                    ) {
                        Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.size(6.dp))
                        Text(t("Aggiorna legalità", "Refresh legality"), style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
    }
}

@Composable
private fun LegendDot(color: Color, text: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(color),
        )
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = FontWeight.SemiBold,
        )
    }
}

@Composable
private fun BracketProgressionRibbon(
    onJumpToTab: (BracketReferenceTab) -> Unit,
) {
    val gradient = Brush.horizontalGradient(
        listOf(
            Color(0xFF15803D), // B1 Verde
            Color(0xFF0E7490), // B2 Celeste
            Color(0xFF2563EB), // B3 Azzurrino
            Color(0xFFCA8A04), // B4 Giallo
            Color(0xFFBE123C), // B5 Rosso
        ),
    )

    data class RibbonStep(
        val labelIt: String,
        val labelEn: String,
        val tab: BracketReferenceTab? = null,
    )

    val steps = listOf(
        RibbonStep("SINERGIA", "SYNERGY"),
        RibbonStep("GAME CHANGERS", "GAME CHANGERS", BracketReferenceTab.GAME_CHANGERS),
        RibbonStep("FAST MANA", "FAST MANA", BracketReferenceTab.FAST_MANA),
        RibbonStep("NESSUNA RESTRIZIONE", "NO RESTRICTIONS", BracketReferenceTab.BANNED),
    )

    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val wide = maxWidth >= 900.dp
        val content: @Composable () -> Unit = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = if (wide) Arrangement.SpaceBetween else Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .let { if (wide) it.fillMaxWidth() else it }
                    .padding(horizontal = 16.dp, vertical = 10.dp),
            ) {
                for (num in 1..5) {
                    Surface(
                        shape = ArchidektControlShape,
                        color = Color.Black.copy(alpha = 0.25f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f)),
                        modifier = Modifier.size(28.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = num.toString(),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Black,
                                color = Color.White,
                            )
                        }
                    }
                    if (num <= 4) {
                        val step = steps[num - 1]
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .let { mod ->
                                    if (step.tab != null) mod.clickable { onJumpToTab(step.tab) } else mod
                                }
                                .padding(horizontal = 6.dp, vertical = 2.dp),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.ArrowForward,
                                contentDescription = null,
                                tint = Color.White.copy(alpha = 0.85f),
                                modifier = Modifier.size(13.dp),
                            )
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = t("LA DIFFERENZA È", "THE DIFFERENCE IS"),
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp, letterSpacing = 0.5.sp),
                                    color = Color.White.copy(alpha = 0.82f),
                                    maxLines = 1,
                                    softWrap = false,
                                )
                                Text(
                                    text = t(step.labelIt, step.labelEn),
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, letterSpacing = 0.4.sp),
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color.White,
                                    maxLines = 1,
                                    softWrap = false,
                                )
                            }
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.ArrowForward,
                                contentDescription = null,
                                tint = Color.White.copy(alpha = 0.85f),
                                modifier = Modifier.size(13.dp),
                            )
                        }
                    }
                }
            }
        }

        Surface(
            shape = ArchidektCardShape,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(gradient)
                    .let { if (wide) it else it.horizontalScroll(rememberScrollState()) },
            ) {
                content()
            }
        }
    }
}

@Composable
private fun BracketInfographicGrid(
    onJumpToTab: (BracketReferenceTab) -> Unit,
) {
    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val fiveColumn = maxWidth >= 980.dp
        if (fiveColumn) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min),
            ) {
                BracketSpecs.forEach { spec ->
                    BracketInfographicCard(
                        spec = spec,
                        onJumpToTab = onJumpToTab,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                    )
                }
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = t("Scorri orizzontalmente per confrontare tutti i 5 Bracket →", "Scroll horizontally to compare all 5 Brackets →"),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .height(IntrinsicSize.Min),
                ) {
                    BracketSpecs.forEach { spec ->
                        BracketInfographicCard(
                            spec = spec,
                            onJumpToTab = onJumpToTab,
                            modifier = Modifier
                                .width(248.dp)
                                .fillMaxHeight(),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BracketInfographicCard(
    spec: BracketInfographicSpec,
    onJumpToTab: (BracketReferenceTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    val lang = currentAppLanguage()
    val accent = spec.accent

    // Outer Box has NO top padding so the 38.dp plaque straddles the card's top border at y=19.dp.
    // Inner Column has top=34.dp, guaranteeing 15.dp clear vertical gap below the plaque (no overlap with title).
    Box(modifier = modifier) {
        Surface(
            shape = ArchidektCardShape,
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = BorderStroke(1.dp, accent.copy(alpha = 0.6f)),
            modifier = Modifier
                .fillMaxSize()
                .padding(top = 19.dp),
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                accent.copy(alpha = 0.14f),
                                Color.Transparent,
                                Color.Transparent,
                            ),
                        ),
                    )
                    .padding(start = 14.dp, end = 14.dp, top = 34.dp, bottom = 14.dp),
            ) {
                Text(
                    text = spec.displayTitle,
                    style = MaterialTheme.typography.titleMedium.copy(letterSpacing = 0.9.sp),
                    fontWeight = FontWeight.Black,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )

                // Turn expectation tag (Archidekt 4.dp crisp shape)
                Surface(
                    shape = ArchidektControlShape,
                    color = accent.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
                ) {
                    Text(
                        text = t(spec.turnPillIt, spec.turnPillEn),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = accent,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                    )
                }

                // Section 1: PLAYERS EXPECT
                Column(
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    horizontalAlignment = Alignment.Start,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = t("COSA ASPETTARSI", "PLAYERS EXPECT"),
                        style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.6.sp),
                        fontWeight = FontWeight.ExtraBold,
                        color = accent,
                    )
                    Text(
                        text = t(spec.expectTitleIt, spec.expectTitleEn),
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = t(spec.expectDetailIt, spec.expectDetailEn),
                        style = MaterialTheme.typography.labelSmall.copy(lineHeight = 15.sp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                // Iconic short centered bronze/accent divider (Image 1 signature detail)
                Box(
                    modifier = Modifier
                        .padding(vertical = 2.dp)
                        .width(46.dp)
                        .height(2.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(accent.copy(alpha = 0.65f)),
                )

                // Section 2: UNLESS AGREED UPON / RULES
                Column(
                    verticalArrangement = Arrangement.spacedBy(7.dp),
                    horizontalAlignment = Alignment.Start,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = if (spec.showCedhCallout) {
                            t("NESSUNA RESTRIZIONE", "NO DECK RESTRICTIONS")
                        } else {
                            t("REGOLE BASE", "UNLESS AGREED UPON")
                        },
                        style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.6.sp),
                        fontWeight = FontWeight.ExtraBold,
                        color = accent,
                    )
                    spec.rules.forEach { rule ->
                        val (icon, tint) = when (rule.tone) {
                            BracketRuleTone.PROHIBITED -> Icons.Outlined.Block to Color(0xFFF87171)
                            BracketRuleTone.LIMITED -> Icons.Outlined.Info to Color(0xFFFBBF24)
                            BracketRuleTone.ALLOWED -> Icons.Outlined.CheckCircleOutline to Color(0xFF4ADE80)
                        }
                        Row(
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(6.dp))
                                .let { mod ->
                                    if (rule.targetTab != null) mod.clickable { onJumpToTab(rule.targetTab) } else mod
                                }
                                .padding(vertical = 1.dp),
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = tint,
                                modifier = Modifier.size(15.dp).padding(top = 1.dp),
                            )
                            Text(
                                text = t(rule.textIt, rule.textEn),
                                style = MaterialTheme.typography.labelSmall.copy(lineHeight = 14.5.sp),
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }

                if (spec.showCedhCallout) {
                    Spacer(modifier = Modifier.weight(1f))
                    Surface(
                        shape = ArchidektCardShape,
                        color = Color(0xFF9F1239),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.padding(10.dp),
                        ) {
                            Text(
                                text = "cEDH",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Black,
                                color = Color.White,
                            )
                            Text(
                                text = t(
                                    "Commander al massimo livello competitivo: mazzi ottimizzati per il metagame con le migliori strategie e carte legali.",
                                    "Commander at its most competitive: decks built for a metagame using only the strongest legal cards and strategies.",
                                ),
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp, lineHeight = 14.sp),
                                color = Color.White.copy(alpha = 0.90f),
                            )
                        }
                    }
                }
            }
        }

        // Top Bracket Number plaque straddling the card border cleanly (never overlaps title)
        Surface(
            shape = ArchidektCardShape,
            color = spec.badgeColor,
            border = BorderStroke(2.dp, MaterialTheme.colorScheme.background),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .size(width = 40.dp, height = 38.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    text = spec.bracket.level.toString(),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Black,
                    color = Color.White,
                )
            }
        }
    }
}

@Composable
private fun DefinitionsResponsiveGrid(definitions: List<BracketRuleDefinition>) {
    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val twoColumns = maxWidth >= 760.dp
        if (twoColumns) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                definitions.chunked(2).forEach { pair ->
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min),
                    ) {
                        pair.forEach { def ->
                            RuleDefinitionCard(
                                def = def,
                                modifier = Modifier.weight(1f).fillMaxHeight(),
                            )
                        }
                        if (pair.size == 1) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                definitions.forEach { def ->
                    RuleDefinitionCard(def = def, modifier = Modifier.fillMaxWidth())
                }
            }
        }
    }
}

@Composable
private fun RuntimeDiffBanner(snapshot: BracketReferenceSnapshot) {
    Surface(
        shape = ArchidektCardShape,
        color = Color(0xFF3E2912),
        border = BorderStroke(1.dp, Color(0xFF6E4B1F)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.padding(12.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(
                    imageVector = Icons.Outlined.WarningAmber,
                    contentDescription = null,
                    tint = Color(0xFFFCD34D),
                    modifier = Modifier.size(16.dp),
                )
                Text(
                    text = t(
                        "Rilevate variazioni runtime rispetto al ${CommanderBracketKnowledge.RULES_UPDATED_DATE_IT}!",
                        "Runtime changes detected vs ${CommanderBracketKnowledge.RULES_UPDATED_DATE_EN}!",
                    ),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFFFCD34D),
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

@OptIn(ExperimentalTime::class)
@Composable
private fun BracketSourcesCard(
    snapshot: BracketReferenceSnapshot,
    lastLegalitySyncAt: Long?,
) {
    Surface(
        shape = ArchidektCardShape,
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

            if (snapshot.isFromLiveScryfall &&
                snapshot.addedGameChangersLive.isEmpty() &&
                snapshot.removedGameChangersLive.isEmpty()
            ) {
            val ext = MtgTheme.extendedColors
            Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = ext.legalBg,
                    border = BorderStroke(1.dp, ext.legalFg.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(10.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.CheckCircleOutline,
                            contentDescription = null,
                            tint = ext.legalFg,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = t(
                                "Allineato al 100% con Scryfall live (nessuna variazione Game Changers dal ${CommanderBracketKnowledge.RULES_UPDATED_SHORT_IT})",
                                "100% synced with live Scryfall (no Game Changers changes since ${CommanderBracketKnowledge.RULES_UPDATED_SHORT_EN})",
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = ext.legalFg,
                        )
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

@Composable
private fun RuleDefinitionCard(
    def: BracketRuleDefinition,
    modifier: Modifier = Modifier,
) {
    val lang = currentAppLanguage()
    Surface(
        shape = ArchidektCardShape,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier,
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
        shape = ArchidektCardShape,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpenInCatalog),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
        ) {
            CardArtThumbnail(
                artCropUrl = card.imageUriArtCrop,
                fallbackUrl = card.imageUriNormal ?: card.imageUriSmall,
                contentDescription = card.name,
                modifier = Modifier
                    .width(84.dp)
                    .height(60.dp),
            )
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
                                shape = ArchidektControlShape,
                                color = if (card.isPermanentFastMana) Color(0xFF421825) else Color(0xFF3E2912),
                                contentColor = if (card.isPermanentFastMana) Color(0xFFFDA4AF) else Color(0xFFFCD34D),
                                border = BorderStroke(
                                    0.75.dp,
                                    (if (card.isPermanentFastMana) Color(0xFFFDA4AF) else Color(0xFFFCD34D)).copy(alpha = 0.45f),
                                ),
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
private fun formatDateTime(epochMillis: Long): String {
    val dt = Instant.fromEpochMilliseconds(epochMillis).toLocalDateTime(TimeZone.currentSystemDefault())
    val day = dt.day.toString().padStart(2, '0')
    val month = (dt.month.ordinal + 1).toString().padStart(2, '0')
    val hour = dt.hour.toString().padStart(2, '0')
    val minute = dt.minute.toString().padStart(2, '0')
    return "$day/$month/${dt.year} $hour:$minute"
}
