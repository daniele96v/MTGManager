package com.mtgmanager.screens

import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.derivedStateOf
import kotlinx.coroutines.launch
import androidx.compose.foundation.layout.fillMaxHeight
import com.mtgmanager.core.ui.components.SectionJumpRail
import com.mtgmanager.core.ui.components.SectionJumpTarget
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ViewList
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.Casino
import androidx.compose.material.icons.outlined.CheckCircleOutline
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.CollectionsBookmark
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Style
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material.icons.outlined.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.isSecondaryPressed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.SubcomposeAsyncImage
import com.mtgmanager.core.model.BinderSummary
import com.mtgmanager.core.model.BinderType
import com.mtgmanager.core.model.CardSortAndGroupEngine
import com.mtgmanager.core.model.CardSortOption
import com.mtgmanager.core.model.CatalogCardSummary
import com.mtgmanager.core.model.CatalogSearchScope
import com.mtgmanager.core.model.CommanderBracket
import com.mtgmanager.core.model.CommanderBracketKnowledge
import com.mtgmanager.core.model.CommanderDeckAnalysis
import com.mtgmanager.core.model.Currency
import com.mtgmanager.core.model.DeckBoard
import com.mtgmanager.core.model.DeckCardOwnershipStatus
import com.mtgmanager.core.model.DeckCardSearchHit
import com.mtgmanager.core.model.DeckCardView
import com.mtgmanager.core.model.DeckGroupByOption
import com.mtgmanager.core.model.DeckLegalityAlertModel
import com.mtgmanager.core.model.DeckPowerProfileAnalyzer
import com.mtgmanager.core.model.DeckRecord
import com.mtgmanager.core.model.DeckRoleAnalysis
import com.mtgmanager.core.model.DeckRoleAnalyzer
import com.mtgmanager.core.model.DeckRuleValidator
import com.mtgmanager.core.model.DeckStatsCalculator
import com.mtgmanager.core.model.DeckSummary
import com.mtgmanager.core.model.DeckValidationIssue
import com.mtgmanager.core.model.EdhrecCommanderProfile
import com.mtgmanager.core.model.LegalityStatus
import com.mtgmanager.core.model.MoneyFormatter
import com.mtgmanager.core.model.MtgFormat
import com.mtgmanager.core.model.PriceStore
import com.mtgmanager.core.model.ResolvedEdhrecRecommendation
import com.mtgmanager.core.model.SmartShoppingBinderType
import com.mtgmanager.core.model.ValidationSeverity
import com.mtgmanager.core.ui.adaptive.LocalWindowWidthClass
import com.mtgmanager.core.ui.adaptive.MasterDetailLayout
import com.mtgmanager.core.ui.components.ArchidektCategoryHeader
import com.mtgmanager.core.ui.components.ArchidektDropdownMenu
import com.mtgmanager.core.ui.components.ArchidektDropdownMenuHeader
import com.mtgmanager.core.ui.components.ArchidektTabItem
import com.mtgmanager.core.ui.components.ArchidektTabStrip
import com.mtgmanager.core.ui.components.ArtCropBackdrop
import com.mtgmanager.core.ui.components.CommanderCrownButton
import com.mtgmanager.core.ui.components.FinishBadge
import com.mtgmanager.core.ui.components.ProportionalColorBar
import com.mtgmanager.core.ui.components.RarityBadge
import com.mtgmanager.core.ui.components.sectionIconFor
import com.mtgmanager.core.ui.components.CardArtThumbnail
import com.mtgmanager.core.ui.components.CardDisplayMode
import com.mtgmanager.core.ui.components.CardGridSize
import com.mtgmanager.core.ui.components.CardGroupBySelector
import com.mtgmanager.core.ui.components.CardSortSelector
import com.mtgmanager.core.ui.components.CardThumbnail
import com.mtgmanager.core.ui.components.CardViewOptionsMenu
import com.mtgmanager.core.ui.components.CardVisualGridTile
import com.mtgmanager.core.ui.components.CollectionDeckStatusBadge
import com.mtgmanager.core.ui.components.ColorDistributionComparison
import com.mtgmanager.core.ui.components.ColorIdentityRow
import com.mtgmanager.core.ui.components.CompactToolbarSearchField
import com.mtgmanager.core.ui.components.DeckOwnershipStatusBadge
import com.mtgmanager.core.ui.components.LegalityBadge
import com.mtgmanager.core.ui.components.ManaCostRow
import com.mtgmanager.core.ui.components.ManaCurveChart
import com.mtgmanager.core.ui.components.ProxyBadge
import com.mtgmanager.core.ui.i18n.currentAppLanguage
import com.mtgmanager.core.ui.i18n.t
import com.mtgmanager.core.ui.theme.ArchidektCardShape
import com.mtgmanager.core.ui.theme.ArchidektControlShape
import com.mtgmanager.core.ui.theme.MtgTheme
import com.mtgmanager.platform.PlatformBackHandler
import com.mtgmanager.state.CardInspectorNavItem
import com.mtgmanager.state.CardInspectorOrigin
import kotlin.math.roundToInt

private enum class DeckDetailTab(val labelIt: String, val labelEn: String) {
    LIST("Carte", "Cards"),
    REPORT("Report", "Report"),
    SYNERGY("Sinergia", "Synergy"),
    EDHREC("EDHREC", "EDHREC"),
    COMBOS("Combo", "Combos"),
    STATS("Statistiche", "Stats"),
    HAND("Mano", "Hand"),
    ;

    fun localizedLabel(lang: com.mtgmanager.core.model.ResolvedAppLanguage): String =
        if (lang == com.mtgmanager.core.model.ResolvedAppLanguage.EN) labelEn else labelIt
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DecksScreen(
    deckSummaries: List<DeckSummary>,
    selectedDeckId: String?,
    selectedDeckCards: List<DeckCardView>,
    legalityAlerts: List<DeckLegalityAlertModel>,
    activeStore: PriceStore,
    displayCurrency: Currency,
    deckCardSearchQuery: String,
    deckCardSearchResults: List<CatalogCardSummary>,
    deckCardSearchScope: CatalogSearchScope = CatalogSearchScope.NAME,
    deckSearchOnlyLegal: Boolean = true,
    deckSearchMatchColorIdentity: Boolean = true,
    deckCardSearchHits: List<DeckCardSearchHit> = emptyList(),
    onDeckCardSearchScopeChange: (CatalogSearchScope) -> Unit = {},
    onToggleDeckSearchOnlyLegal: () -> Unit = {},
    onToggleDeckSearchMatchColorIdentity: () -> Unit = {},
    onCommanderSearchChange: (String) -> Unit = {},
    deckBracketAnalyses: Map<String, CommanderDeckAnalysis> = emptyMap(),
    deckAnalysisLoadingIds: Set<String> = emptySet(),
    onRefreshDeckBracketAndCombos: () -> Unit = {},
    lastLegalitySyncAt: Long? = null,
    edhrecCommanderProfiles: Map<String, EdhrecCommanderProfile> = emptyMap(),
    edhrecRecommendationsByDeck: Map<String, List<ResolvedEdhrecRecommendation>> = emptyMap(),
    edhrecLoadingIds: Set<String> = emptySet(),
    autoOpenEdhrecForDeckId: String? = null,
    onConsumeAutoOpenEdhrec: () -> Unit = {},
    onRefreshEdhrecProfile: () -> Unit = {},
    onSelectDeck: (String?) -> Unit,
    onSaveDeck: (id: String?, name: String, format: MtgFormat, description: String?, initialCommander: CatalogCardSummary?) -> Unit,
    onDuplicateDeck: (String) -> Unit = {},
    onUpdateDeckCover: (deckId: String, coverScryfallId: String?) -> Unit = { _, _ -> },
    onCopyDeckListTxt: (String) -> Unit = {},
    onDeleteDeck: (String) -> Unit,
    onAddCardToDeck: (deckId: String, scryfallId: String, oracleId: String, board: DeckBoard) -> Unit,
    onAdjustDeckCardQty: (deckCardId: String, delta: Int) -> Unit,
    onMoveDeckCardBoard: (deckCardId: String, board: DeckBoard) -> Unit,
    onDeckCardSearchChange: (String) -> Unit,
    onCheckLegalityNow: () -> Unit,
    onDismissAlert: (String) -> Unit,
    onDismissAllAlerts: () -> Unit = {},
    onOpenImport: () -> Unit,
    onExportSelectedDeck: () -> Unit,
    onInspectDeckCard: (deckCardId: String, scryfallId: String) -> Unit,
    onInspectPreviewCard: (scryfallId: String) -> Unit = {},
    onInspectPreviewCardByName: (cardName: String, onNotFound: () -> Unit) -> Unit = { _, _ -> },
    onInspectCardList: ((items: List<CardInspectorNavItem>, index: Int, onNotFound: () -> Unit) -> Unit)? = null,
    onCopyCardName: (String) -> Unit,
    onCopyRule0Summary: (String) -> Unit = onCopyCardName,
    onOpenBuildCollectionDeck: (deckId: String) -> Unit = {},
    onOpenReconcileCollectionDeck: (deckId: String) -> Unit = {},
    onOpenDisassembleCollectionDeck: (deckId: String) -> Unit = {},
    onOpenDisassembleAndDeleteDeck: (deckId: String) -> Unit = onOpenDisassembleCollectionDeck,
    onOpenLinkedDeckBinder: (binderId: String) -> Unit = {},
    regularBinders: List<BinderSummary> = emptyList(),
    onAddMissingDeckCardsToCollection: (deckId: String, targetBinderId: String, includeSharedShortfall: Boolean) -> Unit = { _, _, _ -> },
    onOpenSmartShoppingBinder: (SmartShoppingBinderType) -> Unit = {},
    hasCameraScanner: Boolean = false,
    onOpenScanner: () -> Unit = {},
    displayMode: CardDisplayMode = CardDisplayMode.GRID,
    gridSize: CardGridSize = CardGridSize.MEDIUM,
    onDisplayModeChange: (CardDisplayMode) -> Unit = {},
    onGridSizeChange: (CardGridSize) -> Unit = {},
) {
    val widthClass = LocalWindowWidthClass.current
    val currency = if (activeStore == PriceStore.CARDHOARDER) Currency.TIX else displayCurrency
    val effectiveDeck = deckSummaries.firstOrNull { it.deck.id == selectedDeckId }
        ?: if (widthClass.supportsMasterDetail) deckSummaries.firstOrNull() else null

    // Android system Back gesture / button: return from Deck Detail to Mazzi list on mobile
    PlatformBackHandler(enabled = !widthClass.supportsMasterDetail && selectedDeckId != null) {
        onSelectDeck(null)
    }

    var showDeckEditor by remember { mutableStateOf(false) }
    var editingDeck by remember { mutableStateOf<DeckRecord?>(null) }
    var deckPendingDelete by remember { mutableStateOf<DeckSummary?>(null) }
    var deckPendingCoverPicker by remember { mutableStateOf<DeckSummary?>(null) }
    var showAddCardPicker by remember { mutableStateOf(false) }
    var addCardPickerInitialBoard by remember { mutableStateOf(DeckBoard.MAIN) }
    var showBracketBreakdownDialog by remember { mutableStateOf(false) }
    var showAddMissingDialog by remember { mutableStateOf(false) }
    var ownershipFilter by remember(effectiveDeck?.deck?.id) { mutableStateOf<DeckCardOwnershipStatus?>(null) }
    var activeTab by remember(effectiveDeck?.deck?.id) { mutableStateOf(DeckDetailTab.LIST) }

    // Ensure Desktop Master-Detail auto-loads cards, Bracket & Combos for the initially displayed deck
    LaunchedEffect(widthClass.supportsMasterDetail, selectedDeckId, effectiveDeck?.deck?.id) {
        if (widthClass.supportsMasterDetail && selectedDeckId == null && effectiveDeck != null) {
            onSelectDeck(effectiveDeck.deck.id)
        }
    }

    // Auto-open EDHREC Top Cards tab right after creating a new Commander deck with a chosen Commander
    LaunchedEffect(autoOpenEdhrecForDeckId, effectiveDeck?.deck?.id) {
        if (autoOpenEdhrecForDeckId != null && autoOpenEdhrecForDeckId == effectiveDeck?.deck?.id) {
            activeTab = DeckDetailTab.EDHREC
            onConsumeAutoOpenEdhrec()
        }
    }

    // Visual grid toggle, card size, grouping, sorting, and inline deck filter
    var groupBy by remember { mutableStateOf(DeckGroupByOption.TYPE) }
    var sortBy by remember { mutableStateOf(CardSortOption.NAME) }
    var sortAscending by remember { mutableStateOf(CardSortOption.NAME.defaultAscending) }
    var inDeckFilter by remember(effectiveDeck?.deck?.id) { mutableStateOf("") }

    // Master deck list state: 2-column full-art grid on Android mobile, list on Desktop sidebar
    var isDeckArtGrid by remember(widthClass.supportsMasterDetail) {
        mutableStateOf(!widthClass.supportsMasterDetail)
    }
    var deckListSearch by remember { mutableStateOf("") }
    var selectedFormatFilter by remember { mutableStateOf<MtgFormat?>(null) }
    var collapsedFormats by remember { mutableStateOf<Set<MtgFormat>>(emptySet()) }

    val availableFormatCounts = remember(deckSummaries) {
        deckSummaries
            .groupBy { it.deck.format }
            .entries
            .sortedBy { it.key.ordinal }
            .map { it.key to it.value.size }
    }
    val effectiveFormatFilter = selectedFormatFilter?.takeIf { fmt ->
        availableFormatCounts.any { it.first == fmt }
    }

    val filteredDeckSummaries = remember(deckSummaries, deckListSearch, effectiveFormatFilter) {
        val q = deckListSearch.trim()
        deckSummaries.filter { summary ->
            val matchesFormat = effectiveFormatFilter == null || summary.deck.format == effectiveFormatFilter
            val matchesQuery = q.isEmpty() ||
                summary.deck.name.contains(q, ignoreCase = true) ||
                summary.deck.format.displayName.contains(q, ignoreCase = true)
            matchesFormat && matchesQuery
        }
    }

    val groupedDeckSections = remember(filteredDeckSummaries) {
        filteredDeckSummaries
            .groupBy { it.deck.format }
            .entries
            .sortedBy { it.key.ordinal }
            .map { it.key to it.value }
    }

    MasterDetailLayout(
        hasSelection = selectedDeckId != null && effectiveDeck != null,
        masterWeight = 0.24f,
        minMasterWeight = 0.20f,
        maxMasterWeight = 0.55f,
        splitKey = "decks",
        masterPane = {
            val renderHeader: @Composable () -> Unit = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = t("Mazzi", "Decks"),
                            style = if (widthClass.supportsMasterDetail) {
                                MaterialTheme.typography.headlineMedium
                            } else {
                                MaterialTheme.typography.headlineSmall
                            },
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = t("${deckSummaries.size} mazzi", "${deckSummaries.size} decks"),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (hasCameraScanner) {
                            IconButton(
                                onClick = onOpenScanner,
                                modifier = Modifier.size(36.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.CameraAlt,
                                    contentDescription = t("Scansiona carta nel mazzo", "Scan card into deck"),
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                        IconButton(
                            onClick = onOpenImport,
                            modifier = Modifier.size(36.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.UploadFile,
                                contentDescription = t("Importa mazzo TXT/CSV", "Import deck TXT/CSV"),
                                modifier = Modifier.size(20.dp),
                            )
                        }
                        if (!widthClass.supportsMasterDetail && deckSummaries.isNotEmpty()) {
                            IconButton(
                                onClick = { isDeckArtGrid = !isDeckArtGrid },
                                modifier = Modifier.size(36.dp),
                            ) {
                                Icon(
                                    imageVector = if (isDeckArtGrid) {
                                        Icons.AutoMirrored.Outlined.ViewList
                                    } else {
                                        Icons.Outlined.GridView
                                    },
                                    contentDescription = if (isDeckArtGrid) t("Vista lista", "List view") else t("Vista griglia", "Grid view"),
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(2.dp))
                        FilledTonalButton(
                            onClick = { showDeckEditor = true },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            modifier = Modifier.height(34.dp),
                        ) {
                            Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(t("Nuovo", "New"), style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }

            val renderSearchBar: @Composable () -> Unit = {
                OutlinedTextField(
                    value = deckListSearch,
                    onValueChange = { deckListSearch = it },
                    placeholder = {
                        Text(
                            text = t("Cerca mazzi…", "Search decks…"),
                            style = MaterialTheme.typography.bodyMedium,
                            maxLines = 1,
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Outlined.Search,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                    },
                    trailingIcon = {
                        if (deckListSearch.isNotEmpty()) {
                            IconButton(
                                onClick = { deckListSearch = "" },
                                modifier = Modifier.size(28.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Close,
                                    contentDescription = t("Pulisci ricerca", "Clear search"),
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    textStyle = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            val renderEmptyState: @Composable () -> Unit = {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(20.dp),
                    ) {
                        Icon(
                            Icons.Outlined.Style,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(34.dp),
                        )
                        if (deckSummaries.isEmpty()) {
                            Text(t("Nessun mazzo", "No decks"), style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = t("Crea un mazzo o trascina qui un file .txt/.csv per importarlo automaticamente.", "Create a deck or drag and drop a .txt/.csv file here to import it automatically."),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Button(onClick = { showDeckEditor = true }) {
                                Text(t("Crea mazzo", "Create deck"))
                            }
                        } else {
                            Text(t("Nessun risultato", "No results"), style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = t("Nessun mazzo corrisponde a \"$deckListSearch\".", "No decks match \"$deckListSearch\"."),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            TextButton(
                                onClick = {
                                    deckListSearch = ""
                                    selectedFormatFilter = null
                                },
                            ) {
                                Text(t("Mostra tutti i mazzi", "Show all decks"))
                            }
                        }
                    }
                }
            }

            val renderFormatFilterChips: @Composable () -> Unit = {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                ) {
                    FilterChip(
                        selected = effectiveFormatFilter == null,
                        onClick = { selectedFormatFilter = null },
                        label = {
                            Text(
                                text = t("Tutti (${deckSummaries.size})", "All (${deckSummaries.size})"),
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1,
                            )
                        },
                    )
                    availableFormatCounts.forEach { (format, count) ->
                        FilterChip(
                            selected = effectiveFormatFilter == format,
                            onClick = {
                                selectedFormatFilter = if (effectiveFormatFilter == format) null else format
                            },
                            label = {
                                Text(
                                    text = "${format.displayName} ($count)",
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 1,
                                )
                            },
                        )
                    }
                }
            }

            val renderFormatSectionHeader: @Composable (
                format: MtgFormat,
                count: Int,
                isCollapsed: Boolean,
                onToggleCollapse: () -> Unit,
            ) -> Unit = { format, count, isCollapsed, onToggleCollapse ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onToggleCollapse)
                        .padding(top = 6.dp, bottom = 2.dp),
                ) {
                    Text(
                        text = format.displayName,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "($count)",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                    )
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant,
                        modifier = Modifier.weight(1f),
                    )
                    Icon(
                        imageVector = if (isCollapsed) Icons.Outlined.ExpandMore else Icons.Outlined.ExpandLess,
                        contentDescription = if (isCollapsed) t("Espandi formato", "Expand format") else t("Comprimi formato", "Collapse format"),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }

            if (isDeckArtGrid && !widthClass.supportsMasterDetail) {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    item(key = "decks-hdr", span = { GridItemSpan(maxLineSpan) }) {
                        renderHeader()
                    }
                    if (deckSummaries.isNotEmpty()) {
                        item(key = "decks-search", span = { GridItemSpan(maxLineSpan) }) {
                            renderSearchBar()
                        }
                    }
                    if (availableFormatCounts.size > 1) {
                        item(key = "decks-format-chips", span = { GridItemSpan(maxLineSpan) }) {
                            renderFormatFilterChips()
                        }
                    }
                    if (legalityAlerts.isNotEmpty()) {
                        item(key = "decks-alerts", span = { GridItemSpan(maxLineSpan) }) {
                            LegalityAlertsBox(
                                alerts = legalityAlerts,
                                onOpenDeck = onSelectDeck,
                                onDismissAlert = onDismissAlert,
                                onDismissAllAlerts = onDismissAllAlerts,
                            )
                        }
                    }
                    if (filteredDeckSummaries.isEmpty()) {
                        item(key = "decks-empty", span = { GridItemSpan(maxLineSpan) }) {
                            renderEmptyState()
                        }
                    } else {
                        groupedDeckSections.forEach { (format, decksInFormat) ->
                            val isCollapsed = format in collapsedFormats
                            item(
                                key = "grid-fmt-${format.dbKey}",
                                span = { GridItemSpan(maxLineSpan) },
                            ) {
                                renderFormatSectionHeader(
                                    format,
                                    decksInFormat.size,
                                    isCollapsed,
                                    {
                                        collapsedFormats = if (isCollapsed) {
                                            collapsedFormats - format
                                        } else {
                                            collapsedFormats + format
                                        }
                                    },
                                )
                            }
                            if (!isCollapsed) {
                                items(decksInFormat, key = { it.deck.id }) { summary ->
                                    val resolvedBracket = deckBracketAnalyses[summary.deck.id]?.calculatedBracket
                                        ?: summary.estimatedBracket
                                    DeckArtGridCard(
                                        summary = summary,
                                        bracket = if (summary.deck.format.usesCommanderBrackets) resolvedBracket else null,
                                        onClick = { onSelectDeck(summary.deck.id) },
                                        onDuplicate = { onDuplicateDeck(summary.deck.id) },
                                        onChangeCover = {
                                            if (selectedDeckId != summary.deck.id) onSelectDeck(summary.deck.id)
                                            deckPendingCoverPicker = summary
                                        },
                                        onCopyListTxt = { onCopyDeckListTxt(summary.deck.id) },
                                        onRename = { editingDeck = summary.deck },
                                        onDeleteOrDisassemble = {
                                            if (summary.isBuiltInCollection) {
                                                onOpenDisassembleAndDeleteDeck(summary.deck.id)
                                            } else {
                                                deckPendingDelete = summary
                                            }
                                        },
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    item(key = "decks-hdr") {
                        renderHeader()
                    }
                    if (deckSummaries.isNotEmpty()) {
                        item(key = "decks-search") {
                            renderSearchBar()
                        }
                    }
                    if (availableFormatCounts.size > 1) {
                        item(key = "decks-format-chips") {
                            renderFormatFilterChips()
                        }
                    }
                    if (legalityAlerts.isNotEmpty()) {
                        item(key = "decks-alerts") {
                            LegalityAlertsBox(
                                alerts = legalityAlerts,
                                onOpenDeck = onSelectDeck,
                                onDismissAlert = onDismissAlert,
                                onDismissAllAlerts = onDismissAllAlerts,
                            )
                        }
                    }
                    if (filteredDeckSummaries.isEmpty()) {
                        item(key = "decks-empty") {
                            renderEmptyState()
                        }
                    } else {
                        groupedDeckSections.forEach { (format, decksInFormat) ->
                            val isCollapsed = format in collapsedFormats
                            item(key = "list-fmt-${format.dbKey}") {
                                renderFormatSectionHeader(
                                    format,
                                    decksInFormat.size,
                                    isCollapsed,
                                    {
                                        collapsedFormats = if (isCollapsed) {
                                            collapsedFormats - format
                                        } else {
                                            collapsedFormats + format
                                        }
                                    },
                                )
                            }
                            if (!isCollapsed) {
                                items(decksInFormat, key = { it.deck.id }) { summary ->
                                    val isSelected = summary.deck.id == effectiveDeck?.deck?.id && widthClass.supportsMasterDetail
                                    val resolvedBracket = deckBracketAnalyses[summary.deck.id]?.calculatedBracket
                                        ?: summary.estimatedBracket
                                    DeckSummaryCard(
                                        summary = summary,
                                        bracket = if (summary.deck.format.usesCommanderBrackets) resolvedBracket else null,
                                        selected = isSelected,
                                        onClick = { onSelectDeck(summary.deck.id) },
                                        onDuplicate = { onDuplicateDeck(summary.deck.id) },
                                        onChangeCover = {
                                            if (selectedDeckId != summary.deck.id) onSelectDeck(summary.deck.id)
                                            deckPendingCoverPicker = summary
                                        },
                                        onCopyListTxt = { onCopyDeckListTxt(summary.deck.id) },
                                        onRename = { editingDeck = summary.deck },
                                        onDeleteOrDisassemble = {
                                            if (summary.isBuiltInCollection) {
                                                onOpenDisassembleAndDeleteDeck(summary.deck.id)
                                            } else {
                                                deckPendingDelete = summary
                                            }
                                        },
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        detailPane = {
            if (effectiveDeck != null) {
                val deckAnalysis = deckBracketAnalyses[effectiveDeck.deck.id]
                val isAnalysisLoading = effectiveDeck.deck.id in deckAnalysisLoadingIds
                val displayedBracket = if (effectiveDeck.deck.format.usesCommanderBrackets) {
                    deckAnalysis?.calculatedBracket ?: effectiveDeck.estimatedBracket
                } else {
                    null
                }
                val lang = currentAppLanguage()
                val validationIssues = remember(effectiveDeck.deck.format, selectedDeckCards, lang) {
                    DeckRuleValidator.validate(effectiveDeck.deck.format, selectedDeckCards)
                }
                val stats = remember(selectedDeckCards, currency) {
                    DeckStatsCalculator.calculate(selectedDeckCards, currency)
                }
                val roleAnalysis = remember(effectiveDeck.deck.format, selectedDeckCards, lang) {
                    DeckRoleAnalyzer.analyze(effectiveDeck.deck.format, selectedDeckCards)
                }
                val edhrecProfile = edhrecCommanderProfiles[effectiveDeck.deck.id]
                val edhrecRecommendations = edhrecRecommendationsByDeck[effectiveDeck.deck.id].orEmpty()
                val isEdhrecLoading = effectiveDeck.deck.id in edhrecLoadingIds
                val powerProfile = remember(
                    effectiveDeck.deck.id,
                    effectiveDeck.deck.name,
                    effectiveDeck.deck.format,
                    selectedDeckCards,
                    stats,
                    roleAnalysis,
                    deckAnalysis,
                    edhrecProfile,
                    lang,
                ) {
                    DeckPowerProfileAnalyzer.analyze(
                        deckName = effectiveDeck.deck.name,
                        format = effectiveDeck.deck.format,
                        cards = selectedDeckCards,
                        stats = stats,
                        roleAnalysis = roleAnalysis,
                        bracketAnalysis = deckAnalysis,
                        edhrecProfile = edhrecProfile,
                    )
                }
                val commanderCard = remember(selectedDeckCards) {
                    selectedDeckCards.firstOrNull { it.entry.board == DeckBoard.COMMANDER }
                }
                val hasCommander = commanderCard != null
                val inDeckCountByOracleId = remember(selectedDeckCards) {
                    selectedDeckCards.groupBy { it.entry.oracleId }
                        .mapValues { (_, list) -> list.sumOf { it.entry.totalQuantity } }
                }

                Column(modifier = Modifier.fillMaxSize()) {
                    // Responsive Deck Header (1 row on Desktop, 2 clean rows on Mobile so title never wraps vertically)
                    val deckTitleContent: @Composable (Modifier) -> Unit = { titleMod ->
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = titleMod) {
                            if (!widthClass.supportsMasterDetail) {
                                IconButton(onClick = { onSelectDeck(null) }) {
                                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = t("Indietro", "Back"), tint = Color.White)
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    SelectionContainer(modifier = Modifier.weight(1f, fill = false)) {
                                        Text(
                                            text = effectiveDeck.deck.name,
                                            style = MaterialTheme.typography.headlineSmall,
                                            color = Color.White,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    ColorIdentityRow(colorIdentityMask = effectiveDeck.deck.colorIdentityMask, pipSize = 16.dp)
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Text(
                                        text = t(
                                            "${effectiveDeck.deck.format.displayName} · ${stats.mainCount + stats.commanderCount}/${effectiveDeck.deck.format.minDeckSize} carte",
                                            "${effectiveDeck.deck.format.displayName} · ${stats.mainCount + stats.commanderCount}/${effectiveDeck.deck.format.minDeckSize} cards",
                                        ) + if (validationIssues.isEmpty()) " · ✓" else "",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = Color.White.copy(alpha = 0.85f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false),
                                    )
                                    Text(
                                        text = MoneyFormatter.format(stats.estimatedValue, currency),
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = MtgTheme.extendedColors.metricHighlight,
                                    )
                                    if (effectiveDeck.deck.format.usesCommander) {
                                        Text(
                                            text = "· Salt ${powerProfile.saltReport.totalSaltScore}",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MtgTheme.extendedColors.metricHighlight,
                                        )
                                    }
                                    if (!widthClass.supportsMasterDetail && displayedBracket != null) {
                                        CommanderBracketBadge(
                                            bracket = displayedBracket,
                                            compact = true,
                                            isLoading = isAnalysisLoading,
                                            onClick = {
                                                if (deckAnalysis != null) {
                                                    showBracketBreakdownDialog = true
                                                } else {
                                                    activeTab = DeckDetailTab.COMBOS
                                                }
                                            },
                                        )
                                    }
                                    if (!widthClass.supportsMasterDetail && effectiveDeck.isBuiltInCollection && effectiveDeck.collectionMismatchCount == 0) {
                                        CollectionDeckStatusBadge(mismatchCount = 0)
                                    }
                                }
                            }
                        }
                    }

                    val deckActionsContent: @Composable (Modifier) -> Unit = { actionsMod ->
                        var showOverflowMenu by remember { mutableStateOf(false) }
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = actionsMod,
                        ) {
                            if (hasCameraScanner) {
                                IconButton(onClick = onOpenScanner) {
                                    Icon(
                                        imageVector = Icons.Outlined.CameraAlt,
                                        contentDescription = t("Scansiona carta nel mazzo", "Scan card into deck"),
                                        tint = Color.White,
                                    )
                                }
                            }
                            if (widthClass.supportsMasterDetail) {
                                FilledTonalButton(
                                    onClick = {
                                        onDeckCardSearchChange("")
                                        addCardPickerInitialBoard = DeckBoard.MAIN
                                        showAddCardPicker = true
                                    },
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                ) {
                                    Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.size(4.dp))
                                    Text(t("Carta", "Card"))
                                }
                            }
                            Box {
                                IconButton(onClick = { showOverflowMenu = true }) {
                                    Icon(Icons.Outlined.MoreVert, contentDescription = t("Altre azioni mazzo", "More deck actions"), tint = Color.White)
                                }
                                ArchidektDropdownMenu(
                                    expanded = showOverflowMenu,
                                    onDismissRequest = { showOverflowMenu = false },
                                ) {
                                    ArchidektDropdownMenuHeader(title = t("Carte", "Cards"))
                                    DropdownMenuItem(
                                        text = { Text(t("Ricerca avanzata carte", "Advanced card search")) },
                                        leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                                        onClick = {
                                            showOverflowMenu = false
                                            addCardPickerInitialBoard = DeckBoard.MAIN
                                            showAddCardPicker = true
                                        },
                                    )
                                    if (regularBinders.isNotEmpty() && (effectiveDeck.missingCardCount > 0 || effectiveDeck.sharedCardCount > 0)) {
                                        DropdownMenuItem(
                                            text = { Text(t("Aggiungi mancanti alla collezione", "Add missing cards to collection")) },
                                            leadingIcon = { Icon(Icons.Outlined.CollectionsBookmark, contentDescription = null) },
                                            onClick = {
                                                showOverflowMenu = false
                                                showAddMissingDialog = true
                                            },
                                        )
                                    }
                                    DropdownMenuItem(
                                        text = { Text(t("Vedi lista acquisti", "View shopping list")) },
                                        leadingIcon = { Icon(Icons.Outlined.CollectionsBookmark, contentDescription = null) },
                                        onClick = {
                                            showOverflowMenu = false
                                            onOpenSmartShoppingBinder(
                                                if (effectiveDeck.missingCardCount > 0) {
                                                    SmartShoppingBinderType.MISSING_COMPLETELY
                                                } else {
                                                    SmartShoppingBinderType.EXTRA_SHARED_COPIES
                                                },
                                            )
                                        },
                                    )
                                    if (effectiveDeck.isBuiltInCollection) {
                                        effectiveDeck.linkedBinderId?.let { binderId ->
                                            DropdownMenuItem(
                                                text = { Text(t("Apri vecchio contenitore fisico", "Open legacy physical deck")) },
                                                leadingIcon = { Icon(Icons.Outlined.CollectionsBookmark, contentDescription = null) },
                                                onClick = {
                                                    showOverflowMenu = false
                                                    onOpenLinkedDeckBinder(binderId)
                                                },
                                            )
                                        }
                                        DropdownMenuItem(
                                            text = { Text(t("Smonta vecchio contenitore fisico", "Disassemble legacy physical deck")) },
                                            leadingIcon = { Icon(Icons.Outlined.DeleteOutline, contentDescription = null) },
                                            onClick = {
                                                showOverflowMenu = false
                                                onOpenDisassembleCollectionDeck(effectiveDeck.deck.id)
                                            },
                                        )
                                    }
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                    ArchidektDropdownMenuHeader(title = t("Mazzo & Import/Export", "Deck & Import/Export"))
                                    DropdownMenuItem(
                                        text = { Text(t("Importa TXT/CSV", "Import TXT/CSV")) },
                                        leadingIcon = { Icon(Icons.Outlined.UploadFile, contentDescription = null) },
                                        onClick = {
                                            showOverflowMenu = false
                                            onOpenImport()
                                        },
                                    )
                                    if (selectedDeckCards.isNotEmpty()) {
                                        DropdownMenuItem(
                                            text = { Text(t("Esporta lista TXT", "Export TXT list")) },
                                            leadingIcon = { Icon(Icons.Outlined.Download, contentDescription = null) },
                                            onClick = {
                                                showOverflowMenu = false
                                                onExportSelectedDeck()
                                            },
                                        )
                                    }
                                    DropdownMenuItem(
                                        text = { Text(t("Aggiorna legalità", "Refresh legality")) },
                                        leadingIcon = { Icon(Icons.Outlined.Refresh, contentDescription = null) },
                                        onClick = {
                                            showOverflowMenu = false
                                            onCheckLegalityNow()
                                        },
                                    )
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                    ArchidektDropdownMenuHeader(title = t("Gestione", "Manage"))
                                    DropdownMenuItem(
                                        text = { Text(t("Cambia copertina", "Change cover art")) },
                                        leadingIcon = { Icon(Icons.Outlined.Image, contentDescription = null) },
                                        onClick = {
                                            showOverflowMenu = false
                                            deckPendingCoverPicker = effectiveDeck
                                        },
                                    )
                                    DropdownMenuItem(
                                        text = { Text(t("Modifica nome / formato", "Edit name / format")) },
                                        leadingIcon = { Icon(Icons.Outlined.Edit, contentDescription = null) },
                                        onClick = {
                                            showOverflowMenu = false
                                            editingDeck = effectiveDeck.deck
                                        },
                                    )
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                text = if (effectiveDeck.isBuiltInCollection) t("Smonta ed elimina", "Disassemble & delete") else t("Elimina mazzo", "Delete deck"),
                                                color = MaterialTheme.colorScheme.error,
                                            )
                                        },
                                        leadingIcon = {
                                            Icon(Icons.Outlined.DeleteOutline, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                                        },
                                        onClick = {
                                            showOverflowMenu = false
                                            if (effectiveDeck.isBuiltInCollection) {
                                                onOpenDisassembleAndDeleteDeck(effectiveDeck.deck.id)
                                            } else {
                                                onDeleteDeck(effectiveDeck.deck.id)
                                            }
                                        },
                                    )
                                }
                            }
                        }
                    }

                    // Archidekt-inspired Commander Art Hero Banner
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = if (widthClass.supportsMasterDetail) 92.dp else 84.dp),
                    ) {
                        ArtCropBackdrop(
                            artCropUrl = effectiveDeck.coverArtCropUri,
                            fallbackUrl = effectiveDeck.coverImageUri,
                            contentDescription = effectiveDeck.deck.name,
                            modifier = Modifier.matchParentSize(),
                        )
                        if (widthClass.supportsMasterDetail) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                            ) {
                                deckTitleContent(Modifier.weight(1f))
                                deckActionsContent(Modifier)
                            }
                        } else {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 10.dp),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    deckTitleContent(Modifier.weight(1f))
                                    deckActionsContent(Modifier)
                                }
                            }
                        }
                        ProportionalColorBar(
                            colorIdentityMask = effectiveDeck.deck.colorIdentityMask,
                            height = 5.dp,
                            modifier = Modifier.align(Alignment.BottomCenter),
                        )
                    }

                    // Smart Ownership & Bracket Strip (uniform 28.dp compact pills, non-destructive)
                    val showOwnershipStrip = selectedDeckCards.isNotEmpty() || displayedBracket != null
                    if (showOwnershipStrip) Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = if (widthClass.supportsMasterDetail) 4.dp else 2.dp),
                        shape = ArchidektCardShape,
                    ) {
                        val ext = MtgTheme.extendedColors
                        val comboCount = deckAnalysis?.includedCombos?.size ?: 0
                        val hasMetaPills = displayedBracket != null || comboCount > 0
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                        ) {
                            if (displayedBracket != null) {
                                CommanderBracketBadge(
                                    bracket = displayedBracket,
                                    compact = false,
                                    isLoading = isAnalysisLoading,
                                    onClick = {
                                        if (deckAnalysis != null) {
                                            showBracketBreakdownDialog = true
                                        } else {
                                            activeTab = DeckDetailTab.COMBOS
                                        }
                                    },
                                )
                            }
                            if (comboCount > 0) {
                                Surface(
                                    shape = ArchidektControlShape,
                                    color = MaterialTheme.colorScheme.secondaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                    border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.28f)),
                                    modifier = Modifier
                                        .height(28.dp)
                                        .clickable { activeTab = DeckDetailTab.COMBOS },
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier.padding(horizontal = 10.dp),
                                    ) {
                                        Text(
                                            text = if (comboCount == 1) "1 Combo" else t("$comboCount Combo", "$comboCount Combos"),
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            softWrap = false,
                                        )
                                    }
                                }
                            }
                            if (hasMetaPills && selectedDeckCards.isNotEmpty()) {
                                Box(
                                    modifier = Modifier
                                        .padding(horizontal = 2.dp)
                                        .width(1.dp)
                                        .height(16.dp)
                                        .background(MaterialTheme.colorScheme.outlineVariant),
                                )
                            }
                            if (selectedDeckCards.isNotEmpty()) {
                                @Composable
                                fun OwnershipFilterPill(
                                    status: DeckCardOwnershipStatus,
                                    label: String,
                                    bg: Color,
                                    fg: Color,
                                ) {
                                    val isSelected = ownershipFilter == status
                                    Surface(
                                        shape = ArchidektControlShape,
                                        color = bg,
                                        border = BorderStroke(
                                            if (isSelected) 1.5.dp else 0.75.dp,
                                            if (isSelected) fg else fg.copy(alpha = 0.35f),
                                        ),
                                        modifier = Modifier
                                            .height(28.dp)
                                            .clickable {
                                                ownershipFilter = if (isSelected) null else status
                                                activeTab = DeckDetailTab.LIST
                                            },
                                    ) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier.padding(horizontal = 9.dp),
                                        ) {
                                            Text(
                                                text = label,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = fg,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1,
                                                softWrap = false,
                                            )
                                        }
                                    }
                                }
                                OwnershipFilterPill(
                                    status = DeckCardOwnershipStatus.OWNED,
                                    label = t("Possedute (${effectiveDeck.ownedCardCount})", "Owned (${effectiveDeck.ownedCardCount})"),
                                    bg = ext.legalBg,
                                    fg = ext.legalFg,
                                )
                                if (effectiveDeck.sharedCardCount > 0) {
                                    OwnershipFilterPill(
                                        status = DeckCardOwnershipStatus.SHARED,
                                        label = t("Condivise (${effectiveDeck.sharedCardCount})", "Shared (${effectiveDeck.sharedCardCount})"),
                                        bg = ext.restrictedBg,
                                        fg = ext.restrictedFg,
                                    )
                                }
                                if (effectiveDeck.missingCardCount > 0) {
                                    OwnershipFilterPill(
                                        status = DeckCardOwnershipStatus.MISSING,
                                        label = t("Mancanti (${effectiveDeck.missingCardCount})", "Missing (${effectiveDeck.missingCardCount})"),
                                        bg = ext.bannedBg,
                                        fg = ext.bannedFg,
                                    )
                                }
                                if (effectiveDeck.missingCardCount > 0 || effectiveDeck.sharedCardCount > 0) {
                                    if (regularBinders.isNotEmpty()) {
                                        Surface(
                                            shape = ArchidektControlShape,
                                            color = MaterialTheme.colorScheme.primaryContainer,
                                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                            border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                                            modifier = Modifier
                                                .height(28.dp)
                                                .clickable { showAddMissingDialog = true },
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                                modifier = Modifier.padding(horizontal = 10.dp),
                                            ) {
                                                Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(14.dp))
                                                Text(
                                                    text = t("In Collezione", "To Collection"),
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = FontWeight.SemiBold,
                                                    maxLines = 1,
                                                    softWrap = false,
                                                )
                                            }
                                        }
                                    }
                                    Surface(
                                        shape = ArchidektControlShape,
                                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                        contentColor = MaterialTheme.colorScheme.primary,
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                        modifier = Modifier
                                            .height(28.dp)
                                            .clickable {
                                                onOpenSmartShoppingBinder(
                                                    if (effectiveDeck.missingCardCount > 0) {
                                                        SmartShoppingBinderType.MISSING_COMPLETELY
                                                    } else {
                                                        SmartShoppingBinderType.EXTRA_SHARED_COPIES
                                                    },
                                                )
                                            },
                                    ) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier.padding(horizontal = 10.dp),
                                        ) {
                                            Text(
                                                text = t("Da Acquistare", "To Buy"),
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1,
                                                softWrap = false,
                                            )
                                        }
                                    }
                                }
                            }
                            if (effectiveDeck.proxyCount > 0) {
                                ProxyBadge(proxyCount = effectiveDeck.proxyCount)
                            }
                        }
                    }

                    val availableTabs = remember(effectiveDeck.deck.format) {
                        if (effectiveDeck.deck.format.usesCommander) {
                            DeckDetailTab.entries
                        } else {
                            DeckDetailTab.entries.filter { it != DeckDetailTab.EDHREC }
                        }
                    }
                    val selectedTabIdx = availableTabs.indexOf(activeTab).coerceAtLeast(0)
                    val deckTabItems = availableTabs.map { tab ->
                        val count = when (tab) {
                            DeckDetailTab.COMBOS -> deckAnalysis?.includedCombos?.size?.takeIf { it > 0 }
                            else -> null
                        }
                        ArchidektTabItem(label = tab.localizedLabel(lang), count = count)
                    }
                    ArchidektTabStrip(
                        tabs = deckTabItems,
                        selectedIndex = selectedTabIdx,
                        onSelect = { idx -> activeTab = availableTabs[idx] },
                    )

                    when (availableTabs[selectedTabIdx]) {
                        DeckDetailTab.LIST -> DeckCardListTab(
                            deck = effectiveDeck.deck,
                            cards = selectedDeckCards,
                            issues = validationIssues,
                            displayMode = displayMode,
                            gridSize = gridSize,
                            groupBy = groupBy,
                            sortBy = sortBy,
                            sortAscending = sortAscending,
                            inDeckFilter = inDeckFilter,
                            ownershipFilter = ownershipFilter,
                            onClearOwnershipFilter = { ownershipFilter = null },
                            hasCommander = hasCommander,
                            deckCardSearchQuery = deckCardSearchQuery,
                            deckCardSearchResults = deckCardSearchResults,
                            deckCardSearchHits = deckCardSearchHits,
                            inDeckCountByOracleId = inDeckCountByOracleId,
                            deckSearchOnlyLegal = deckSearchOnlyLegal,
                            deckSearchMatchColorIdentity = deckSearchMatchColorIdentity,
                            onDisplayModeChange = onDisplayModeChange,
                            onGridSizeChange = onGridSizeChange,
                            onGroupByChange = { groupBy = it },
                            onSortChange = { nextSort, nextAsc ->
                                sortBy = nextSort
                                sortAscending = nextAsc
                            },
                            onInDeckFilterChange = { inDeckFilter = it },
                            onDeckCardSearchChange = onDeckCardSearchChange,
                            onToggleDeckSearchOnlyLegal = onToggleDeckSearchOnlyLegal,
                            onToggleDeckSearchMatchColorIdentity = onToggleDeckSearchMatchColorIdentity,
                            onAddCardFromInline = { card, board ->
                                onAddCardToDeck(effectiveDeck.deck.id, card.scryfallId, card.oracleId, board)
                            },
                            onIncrement = { id -> onAdjustDeckCardQty(id, +1) },
                            onDecrement = { id -> onAdjustDeckCardQty(id, -1) },
                            onMoveBoard = onMoveDeckCardBoard,
                            onInspectDeckCard = onInspectDeckCard,
                            onInspectCardList = onInspectCardList,
                            onCopyCardName = onCopyCardName,
                            onOpenAddCard = {
                                addCardPickerInitialBoard = DeckBoard.MAIN
                                showAddCardPicker = true
                            },
                        )

                        DeckDetailTab.REPORT -> DeckSaltAndReportTab(
                            format = effectiveDeck.deck.format,
                            bracket = displayedBracket,
                            profile = powerProfile,
                            onCopyRule0Summary = onCopyRule0Summary,
                            onInspectDeckCard = onInspectDeckCard,
                            onOpenBracketDetails = {
                                if (deckAnalysis != null) showBracketBreakdownDialog = true
                            },
                            onOpenSynergyTab = {
                                activeTab = DeckDetailTab.SYNERGY
                            },
                        )

                        DeckDetailTab.SYNERGY -> DeckSynergyTab(
                            report = powerProfile.synergyReport,
                            onInspectDeckCard = onInspectDeckCard,
                        )

                        DeckDetailTab.EDHREC -> EdhrecSuggestionsTab(
                            hasCommander = hasCommander,
                            commanderName = commanderCard?.cardName,
                            edhrecProfile = edhrecProfile,
                            recommendations = edhrecRecommendations,
                            currentDeckCards = selectedDeckCards,
                            isLoading = isEdhrecLoading,
                            onRefreshEdhrec = onRefreshEdhrecProfile,
                            onAddRecommendedCard = { scryId, oraId ->
                                onAddCardToDeck(effectiveDeck.deck.id, scryId, oraId, DeckBoard.MAIN)
                            },
                            onOpenPickCommander = {
                                onDeckCardSearchChange("")
                                addCardPickerInitialBoard = DeckBoard.COMMANDER
                                showAddCardPicker = true
                            },
                            onCopyCardName = onCopyCardName,
                            onInspectCard = onInspectPreviewCard,
                            onInspectCardList = onInspectCardList,
                        )

                        DeckDetailTab.COMBOS -> DeckCombosTab(
                            format = effectiveDeck.deck.format,
                            analysis = deckAnalysis,
                            isLoading = isAnalysisLoading,
                            onRefreshOnline = onRefreshDeckBracketAndCombos,
                            onOpenBracketDetails = {
                                if (deckAnalysis != null) showBracketBreakdownDialog = true
                            },
                            onCopyCardName = onCopyCardName,
                            onInspectCard = onInspectPreviewCardByName,
                            onInspectCardList = onInspectCardList,
                            comboReport = powerProfile.comboReport,
                        )

                        DeckDetailTab.STATS -> DeckStatsTab(
                            stats = stats,
                            cards = selectedDeckCards,
                            roleAnalysis = roleAnalysis,
                            edhrecProfile = edhrecProfile,
                            isEdhrecLoading = isEdhrecLoading,
                            hasCommander = hasCommander,
                            activeStore = activeStore,
                            onRefreshEdhrec = onRefreshEdhrecProfile,
                            onInspectDeckCard = onInspectDeckCard,
                        )

                        DeckDetailTab.HAND -> OpeningHandSimulatorTab(
                            deckName = effectiveDeck.deck.name,
                            format = effectiveDeck.deck.format,
                            cards = selectedDeckCards,
                        )
                    }
                }
            } else {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                    Text(
                        text = t("Seleziona o crea un mazzo per aprire il Deck Builder.", "Select or create a deck to open the Deck Builder."),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        },
    )

    if (showDeckEditor || editingDeck != null) {
        DeckEditorDialog(
            initial = editingDeck,
            commanderSearchQuery = deckCardSearchQuery,
            commanderSearchResults = deckCardSearchResults,
            onCommanderSearchChange = onCommanderSearchChange,
            onSave = { name, format, desc, initialCommander ->
                onSaveDeck(editingDeck?.id, name, format, desc, initialCommander)
                showDeckEditor = false
                editingDeck = null
                onCommanderSearchChange("")
            },
            onDismiss = {
                showDeckEditor = false
                editingDeck = null
                onCommanderSearchChange("")
            },
        )
    }

    if (showAddCardPicker && effectiveDeck != null) {
        val hasCmdInDeck = selectedDeckCards.any { it.entry.board == DeckBoard.COMMANDER }
        val inDeckCountByOracleId = remember(selectedDeckCards) {
            selectedDeckCards.groupBy { it.entry.oracleId }
                .mapValues { (_, list) -> list.sumOf { it.entry.totalQuantity } }
        }
        QuickAddDeckCardDialog(
            deckName = effectiveDeck.deck.name,
            deckFormat = effectiveDeck.deck.format,
            hasCommander = hasCmdInDeck,
            usesCommander = effectiveDeck.deck.format.usesCommander,
            initialBoard = addCardPickerInitialBoard,
            query = deckCardSearchQuery,
            searchScope = deckCardSearchScope,
            onlyLegal = deckSearchOnlyLegal,
            matchColorIdentity = deckSearchMatchColorIdentity,
            results = deckCardSearchResults,
            hits = deckCardSearchHits,
            existingCountByOracleId = inDeckCountByOracleId,
            onQueryChange = onDeckCardSearchChange,
            onSearchScopeChange = onDeckCardSearchScopeChange,
            onToggleOnlyLegal = onToggleDeckSearchOnlyLegal,
            onToggleMatchColorIdentity = onToggleDeckSearchMatchColorIdentity,
            onAddCard = { card, board ->
                onAddCardToDeck(effectiveDeck.deck.id, card.scryfallId, card.oracleId, board)
            },
            onDismiss = { showAddCardPicker = false },
        )
    }

    deckPendingDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { deckPendingDelete = null },
            title = { Text(t("Eliminare mazzo?", "Delete deck?")) },
            text = {
                Text(
                    t(
                        "Vuoi eliminare definitivamente \"${target.deck.name}\" (${target.mainCardCount + target.commanderCount} carte)? L'operazione non intacca le carte nella tua Collezione.",
                        "Permanently delete \"${target.deck.name}\" (${target.mainCardCount + target.commanderCount} cards)? This will not affect the cards in your Collection.",
                    ),
                )
            },
            dismissButton = {
                TextButton(onClick = { deckPendingDelete = null }) {
                    Text(t("Annulla", "Cancel"))
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteDeck(target.deck.id)
                        deckPendingDelete = null
                    },
                ) {
                    Text(t("Elimina", "Delete"))
                }
            },
        )
    }

    deckPendingCoverPicker?.let { target ->
        DeckCoverPickerDialog(
            deck = target.deck,
            cardsInDeck = if (selectedDeckId == target.deck.id) selectedDeckCards else emptyList(),
            catalogSearchQuery = deckCardSearchQuery,
            catalogSearchResults = deckCardSearchResults,
            onCatalogSearchChange = onCommanderSearchChange,
            onSelectCover = { coverScryfallId ->
                onUpdateDeckCover(target.deck.id, coverScryfallId)
                deckPendingCoverPicker = null
                onCommanderSearchChange("")
            },
            onDismiss = {
                deckPendingCoverPicker = null
                onCommanderSearchChange("")
            },
        )
    }

    if (showAddMissingDialog && effectiveDeck != null && regularBinders.isNotEmpty()) {
        AddMissingDeckCardsDialog(
            deckName = effectiveDeck.deck.name,
            missingCardCount = effectiveDeck.missingCardCount,
            sharedCardCount = effectiveDeck.sharedCardCount,
            regularBinders = regularBinders,
            onConfirm = { targetBinderId, includeSharedShortfall ->
                onAddMissingDeckCardsToCollection(effectiveDeck.deck.id, targetBinderId, includeSharedShortfall)
                showAddMissingDialog = false
            },
            onDismiss = { showAddMissingDialog = false },
        )
    }

    if (showBracketBreakdownDialog && effectiveDeck != null) {
        val analysis = deckBracketAnalyses[effectiveDeck.deck.id]
        if (analysis != null) {
            CommanderBracketBreakdownDialog(
                deckName = effectiveDeck.deck.name,
                analysis = analysis,
                isLoading = effectiveDeck.deck.id in deckAnalysisLoadingIds,
                onRefreshOnline = onRefreshDeckBracketAndCombos,
                onRefreshLegality = onCheckLegalityNow,
                lastLegalitySyncAt = lastLegalitySyncAt,
                onCopyCardName = onCopyCardName,
                onDismiss = { showBracketBreakdownDialog = false },
            )
        }
    }
}

@Composable
private fun DeckCardListTab(
    deck: DeckRecord,
    cards: List<DeckCardView>,
    issues: List<DeckValidationIssue>,
    displayMode: CardDisplayMode,
    gridSize: CardGridSize,
    groupBy: DeckGroupByOption,
    sortBy: CardSortOption,
    sortAscending: Boolean,
    inDeckFilter: String,
    ownershipFilter: DeckCardOwnershipStatus? = null,
    onClearOwnershipFilter: () -> Unit = {},
    hasCommander: Boolean,
    deckCardSearchQuery: String,
    deckCardSearchResults: List<CatalogCardSummary>,
    deckCardSearchHits: List<DeckCardSearchHit>,
    inDeckCountByOracleId: Map<String, Int> = emptyMap(),
    deckSearchOnlyLegal: Boolean,
    deckSearchMatchColorIdentity: Boolean,
    onDisplayModeChange: (CardDisplayMode) -> Unit,
    onGridSizeChange: (CardGridSize) -> Unit,
    onGroupByChange: (DeckGroupByOption) -> Unit,
    onSortChange: (CardSortOption, Boolean) -> Unit,
    onInDeckFilterChange: (String) -> Unit,
    onDeckCardSearchChange: (String) -> Unit,
    onToggleDeckSearchOnlyLegal: () -> Unit,
    onToggleDeckSearchMatchColorIdentity: () -> Unit,
    onAddCardFromInline: (CatalogCardSummary, DeckBoard) -> Unit,
    onIncrement: (String) -> Unit,
    onDecrement: (String) -> Unit,
    onMoveBoard: (String, DeckBoard) -> Unit,
    onInspectDeckCard: (deckCardId: String, scryfallId: String) -> Unit,
    onInspectPreviewCard: (scryfallId: String) -> Unit = {},
    onInspectPreviewCardByName: (cardName: String, onNotFound: () -> Unit) -> Unit = { _, _ -> },
    onInspectCardList: ((items: List<CardInspectorNavItem>, index: Int, onNotFound: () -> Unit) -> Unit)? = null,
    onCopyCardName: (String) -> Unit,
    onCopyRule0Summary: (String) -> Unit = onCopyCardName,
    onOpenAddCard: () -> Unit,
) {
    val widthClass = LocalWindowWidthClass.current
    val lang = currentAppLanguage()
    val ext = MtgTheme.extendedColors
    var collapsedSections by remember(deck.id) { mutableStateOf(emptySet<String>()) }
    val toggleSection: (String) -> Unit = { title ->
        collapsedSections = if (title in collapsedSections) collapsedSections - title else collapsedSections + title
    }
    val filteredCards = remember(cards, inDeckFilter, ownershipFilter) {
        val q = inDeckFilter.trim().lowercase()
        cards.filter { card ->
            val matchesQuery = q.isEmpty() ||
                card.cardName.lowercase().contains(q) ||
                card.typeLine.lowercase().contains(q)
            val matchesOwnership = ownershipFilter == null || card.ownershipStatus == ownershipFilter
            matchesQuery && matchesOwnership
        }
    }
    val sections = remember(filteredCards, groupBy, sortBy, sortAscending, lang) {
        CardSortAndGroupEngine.groupAndSortDeckCards(
            cards = filteredCards,
            groupBy = groupBy,
            sortBy = sortBy,
            ascending = sortAscending,
        )
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Deck inline quick-add bar (always visible so users can add cards without leaving the deck)
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                DeckInlineQuickAddBar(
                    deckName = deck.name,
                    deckFormat = deck.format,
                    hasCommander = hasCommander,
                    usesCommander = deck.format.usesCommander,
                    query = deckCardSearchQuery,
                    onlyLegal = deckSearchOnlyLegal,
                    matchColorIdentity = deckSearchMatchColorIdentity,
                    results = deckCardSearchResults,
                    hits = deckCardSearchHits,
                    existingCountByOracleId = inDeckCountByOracleId,
                    onQueryChange = onDeckCardSearchChange,
                    onToggleOnlyLegal = onToggleDeckSearchOnlyLegal,
                    onToggleMatchColorIdentity = onToggleDeckSearchMatchColorIdentity,
                    onAddCard = onAddCardFromInline,
                    onOpenFullSearch = onOpenAddCard,
                    modifier = Modifier.padding(start = 14.dp, end = 14.dp, top = 4.dp, bottom = 2.dp),
                )

                // Compact Deck toolbar: unified View Options Menu + Sort + GroupBy + Filter in deck
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 14.dp, vertical = 4.dp),
                ) {
                    CardViewOptionsMenu(
                        displayMode = displayMode,
                        gridSize = gridSize,
                        showTableOption = true,
                        showStacksOption = true,
                        onSelectDisplayMode = onDisplayModeChange,
                        onSelectGridSize = onGridSizeChange,
                    )

                    CardSortSelector(
                        sortBy = sortBy,
                        ascending = sortAscending,
                        onSortChange = onSortChange,
                    )

                    CardGroupBySelector(
                        selected = groupBy,
                        options = DeckGroupByOption.entries,
                        labelFor = { it.localizedLabel(lang) },
                        isHighlighted = groupBy != DeckGroupByOption.NONE,
                        onSelect = onGroupByChange,
                    )

                    CompactToolbarSearchField(
                        value = inDeckFilter,
                        onValueChange = onInDeckFilterChange,
                        placeholder = t("Filtra nel mazzo…", "Filter in deck…"),
                        modifier = Modifier.width(190.dp),
                    )
                }
            }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        if (cards.isEmpty()) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.weight(1f).fillMaxWidth()) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(t("Nessuna carta nel mazzo.", "No cards in deck."), style = MaterialTheme.typography.titleSmall)
                    Button(onClick = onOpenAddCard) {
                        Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.size(6.dp))
                        Text(t("Aggiungi carte dal Catalogo", "Add cards from Catalog"))
                    }
                }
            }
            return
        }

        if (filteredCards.isEmpty() && ownershipFilter != null) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.weight(1f).fillMaxWidth()) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = t(
                            "Nessuna carta con stato \"${ownershipFilter.localizedLabel(lang)}\".",
                            "No cards with status \"${ownershipFilter.localizedLabel(lang)}\".",
                        ),
                        style = MaterialTheme.typography.titleSmall,
                    )
                    TextButton(onClick = onClearOwnershipFilter) {
                        Text(t("Mostra tutte le carte", "Show all cards"))
                    }
                }
            }
            return
        }

        // EDHREC-style quick-jump rail: show validation banner only when there are actual issues.
        val hasValidationBanner = issues.isNotEmpty()
        val gridState = rememberLazyGridState()
        val listState = rememberLazyListState()
        val coroutineScope = rememberCoroutineScope()
        val headerIndices = remember(sections, hasValidationBanner) {
            var idx = if (hasValidationBanner) 1 else 0
            sections.map { (_, list) -> idx.also { idx += 1 + list.size } }
        }
        val jumpTargets = remember(sections) {
            sections.map { (title, list) ->
                SectionJumpTarget(title = title, count = list.sumOf { it.entry.totalQuantity })
            }
        }
        val isGridMode = displayMode == CardDisplayMode.GRID
        val activeSectionTitle by remember(sections, headerIndices, isGridMode) {
            derivedStateOf {
                val first = if (isGridMode) gridState.firstVisibleItemIndex else listState.firstVisibleItemIndex
                val pos = headerIndices.indexOfLast { it <= first }
                if (pos >= 0) sections[pos].first else null
            }
        }
        val scrollToIndex: (Int) -> Unit = { index ->
            coroutineScope.launch {
                if (isGridMode) gridState.animateScrollToItem(index) else listState.animateScrollToItem(index)
            }
        }

        Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
        if (sections.size > 1 && (displayMode == CardDisplayMode.GRID || displayMode == CardDisplayMode.LIST)) {
            SectionJumpRail(
                targets = jumpTargets,
                activeTitle = activeSectionTitle,
                onJump = { pos -> scrollToIndex(headerIndices[pos]) },
                onScrollToTop = { scrollToIndex(0) },
                modifier = Modifier.padding(vertical = 8.dp),
            )
        }
        val flatDeckCards = remember(sections) { sections.flatMap { it.second } }
        val deckNavItems = remember(flatDeckCards) {
            flatDeckCards.map { dc ->
                CardInspectorNavItem(
                    origin = CardInspectorOrigin.DECK_CARD,
                    entryId = dc.entry.id,
                    scryfallId = dc.entry.scryfallId,
                    cardName = dc.cardName,
                )
            }
        }
        if (displayMode == CardDisplayMode.STACKS) {
            DeckVisualStacksView(
                sections = sections,
                currency = cards.firstOrNull()?.priceCurrency ?: Currency.EUR,
                collapsedSections = collapsedSections,
                onToggleSection = toggleSection,
                onInspectDeckCard = onInspectDeckCard,
                modifier = Modifier.weight(1f).fillMaxHeight(),
            )
        } else if (displayMode == CardDisplayMode.TABLE) {
            DeckCompactTableView(
                sections = sections,
                currency = cards.firstOrNull()?.priceCurrency ?: Currency.EUR,
                collapsedSections = collapsedSections,
                onToggleSection = toggleSection,
                onInspectDeckCard = onInspectDeckCard,
                onIncrement = onIncrement,
                onDecrement = onDecrement,
                modifier = Modifier.weight(1f).fillMaxHeight(),
            )
        } else if (displayMode == CardDisplayMode.GRID) {
            val isCompactTile = gridSize.isCompactTile(widthClass)
            LazyVerticalGrid(
                state = gridState,
                columns = gridSize.toGridCells(widthClass),
                contentPadding = PaddingValues(if (isCompactTile) 8.dp else 14.dp),
                horizontalArrangement = Arrangement.spacedBy(gridSize.gridHorizontalSpacing(widthClass)),
                verticalArrangement = Arrangement.spacedBy(gridSize.gridVerticalSpacing(widthClass)),
                modifier = Modifier.weight(1f).fillMaxHeight(),
            ) {
                if (hasValidationBanner) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        DeckValidationBanner(deck = deck, issues = issues)
                    }
                }

                sections.forEach { (sectionTitle, list) ->
                    val sectionCount = list.sumOf { it.entry.totalQuantity }
                    val sectionSubtotal = list.sumOf { it.totalPrice ?: 0.0 }
                    val isCollapsed = sectionTitle in collapsedSections
                    item(
                        key = "grid-hdr-$sectionTitle",
                        span = { GridItemSpan(maxLineSpan) },
                    ) {
                        ArchidektCategoryHeader(
                            title = sectionTitle,
                            count = sectionCount,
                            subtotalValue = sectionSubtotal,
                            currency = list.firstOrNull()?.priceCurrency ?: Currency.EUR,
                            icon = sectionIconFor(sectionTitle),
                            collapsed = isCollapsed,
                            onToggleCollapse = { toggleSection(sectionTitle) },
                            modifier = Modifier.padding(top = 6.dp, bottom = 2.dp),
                        )
                    }
                    if (!isCollapsed) {

                    items(list, key = { it.entry.id }) { item ->
                        val isCommander = item.entry.board == DeckBoard.COMMANDER
                        val canBeCommander = deck.format.usesCommander && (
                            isCommander ||
                                (item.typeLine.contains("Legendary", ignoreCase = true) && (
                                    item.typeLine.contains("Creature", ignoreCase = true) ||
                                        item.typeLine.contains("Planeswalker", ignoreCase = true) ||
                                        item.typeLine.contains("Vehicle", ignoreCase = true) ||
                                        item.typeLine.contains("Spacecraft", ignoreCase = true) ||
                                        item.typeLine.contains("Background", ignoreCase = true)
                                    )) ||
                                item.oracleText?.contains("can be your commander", ignoreCase = true) == true
                            )
                        CardVisualGridTile(
                            cardName = item.cardName,
                            imageUrl = item.imageUriNormal ?: item.imageUriSmall,
                            subtitle = when (item.ownershipStatus) {
                                DeckCardOwnershipStatus.OWNED -> listOfNotNull(
                                    item.setCode,
                                    t("Posseduta (${item.ownedQuantity}x)", "Owned (${item.ownedQuantity}x)"),
                                ).joinToString(" · ")
                                DeckCardOwnershipStatus.SHARED -> listOfNotNull(
                                    item.setCode,
                                    if (item.sharedWithDecks.isNotEmpty()) {
                                        "${t("Condivisa", "Shared")}: ${item.sharedWithDecks.take(2).joinToString(", ") { it.deckName }}"
                                    } else {
                                        t("Condivisa (${item.ownedQuantity}/${item.totalDemandAcrossDecks})", "Shared (${item.ownedQuantity}/${item.totalDemandAcrossDecks})")
                                    },
                                ).joinToString(" · ")
                                DeckCardOwnershipStatus.MISSING -> listOfNotNull(
                                    item.setCode,
                                    if (item.entry.hasProxies) "Proxy" else t("Mancante", "Missing"),
                                ).joinToString(" · ")
                            },
                            priceAmount = item.totalPrice,
                            priceCurrency = item.priceCurrency,
                            quantity = item.entry.totalQuantity,
                            proxyCount = item.entry.effectiveProxyQuantity,
                            isCommander = isCommander,
                            onToggleCommander = if (canBeCommander) {
                                {
                                    onMoveBoard(
                                        item.entry.id,
                                        if (isCommander) DeckBoard.MAIN else DeckBoard.COMMANDER,
                                    )
                                }
                            } else {
                                null
                            },
                            legalityWarning = when {
                                item.legalityStatus == LegalityStatus.BANNED ||
                                    item.legalityStatus == LegalityStatus.NOT_LEGAL -> item.legalityStatus
                                deck.format == MtgFormat.DUEL_COMMANDER &&
                                    isCommander &&
                                    DeckRuleValidator.isBannedAsDuelCommander(item) -> LegalityStatus.BANNED
                                else -> null
                            },
                            ownershipStatus = item.ownershipStatus,
                            onCardClick = {
                                val idx = flatDeckCards.indexOfFirst { it.entry.id == item.entry.id }.coerceAtLeast(0)
                                if (onInspectCardList != null) {
                                    onInspectCardList(deckNavItems, idx) {}
                                } else {
                                    onInspectDeckCard(item.entry.id, item.entry.scryfallId)
                                }
                            },
                            onCopyName = { onCopyCardName(item.cardName) },
                            onIncrement = { onIncrement(item.entry.id) },
                            onDecrement = { onDecrement(item.entry.id) },
                            compactTile = isCompactTile,
                            finish = item.entry.finish,
                            rarity = item.rarity,
                        )
                    }
                    }
                }
            }
        } else {
            LazyColumn(
                state = listState,
                contentPadding = PaddingValues(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f).fillMaxHeight(),
            ) {
                if (hasValidationBanner) {
                    item {
                        DeckValidationBanner(deck = deck, issues = issues)
                    }
                }

                sections.forEach { (sectionTitle, list) ->
                    val sectionCount = list.sumOf { it.entry.totalQuantity }
                    val sectionSubtotal = list.sumOf { it.totalPrice ?: 0.0 }
                    val isCollapsed = sectionTitle in collapsedSections
                    item(key = "list-hdr-$sectionTitle") {
                        ArchidektCategoryHeader(
                            title = sectionTitle,
                            count = sectionCount,
                            subtotalValue = sectionSubtotal,
                            currency = list.firstOrNull()?.priceCurrency ?: Currency.EUR,
                            icon = sectionIconFor(sectionTitle),
                            collapsed = isCollapsed,
                            onToggleCollapse = { toggleSection(sectionTitle) },
                            modifier = Modifier.padding(top = 6.dp),
                        )
                    }
                    if (!isCollapsed) {
                    items(list, key = { it.entry.id }) { item ->
                        DeckCardRow(
                            item = item,
                            format = deck.format,
                            usesCommander = deck.format.usesCommander,
                            onIncrement = { onIncrement(item.entry.id) },
                            onDecrement = { onDecrement(item.entry.id) },
                            onToggleCommander = {
                                val target = if (item.entry.board == DeckBoard.COMMANDER) DeckBoard.MAIN else DeckBoard.COMMANDER
                                onMoveBoard(item.entry.id, target)
                            },
                            onOpenCard = {
                                val idx = flatDeckCards.indexOfFirst { it.entry.id == item.entry.id }.coerceAtLeast(0)
                                if (onInspectCardList != null) {
                                    onInspectCardList(deckNavItems, idx) {}
                                } else {
                                    onInspectDeckCard(item.entry.id, item.entry.scryfallId)
                                }
                            },
                            onCopyCardName = { onCopyCardName(item.cardName) },
                        )
                    }
                    }
                }
            }
        }
        }
    }
}

@Composable
private fun DeckValidationBanner(
    deck: DeckRecord,
    issues: List<DeckValidationIssue>,
) {
    val ext = MtgTheme.extendedColors
    if (issues.isNotEmpty()) {
        val hasError = issues.any { it.severity == ValidationSeverity.ERROR }
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = if (hasError) ext.bannedBg else ext.restrictedBg,
            border = BorderStroke(1.dp, (if (hasError) ext.bannedFg else ext.restrictedFg).copy(alpha = 0.45f)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = t("Controllo Regole ${deck.format.displayName} (${issues.size})", "${deck.format.displayName} Rules Check (${issues.size})"),
                    style = MaterialTheme.typography.titleSmall,
                    color = if (hasError) ext.bannedFg else ext.restrictedFg,
                )
                SelectionContainer {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        val prioritizedIssues = issues.sortedBy { issue ->
                            when (issue.code) {
                                "BANNED", "BANNED_AS_COMMANDER" -> 0
                                "NOT_LEGAL" -> 1
                                "COLOR_IDENTITY" -> 2
                                "COPY_LIMIT" -> 3
                                else -> 4
                            }
                        }
                        prioritizedIssues.take(6).forEach { issue ->
                            Text("• ${issue.message}", style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
                if (issues.size > 6) {
                    Text(t("… e altri ${issues.size - 6} avvisi", "… and ${issues.size - 6} more warnings"), style = MaterialTheme.typography.labelSmall)
                }
            }
        }
    } else {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = ext.legalBg,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(12.dp),
            ) {
                Icon(Icons.Outlined.CheckCircleOutline, contentDescription = null, tint = ext.legalFg, modifier = Modifier.size(18.dp))
                Text(
                    text = t("Mazzo valido per ${deck.format.displayName}!", "Deck legal for ${deck.format.displayName}!"),
                    style = MaterialTheme.typography.titleSmall,
                    color = ext.legalFg,
                )
            }
        }
    }
}

@Composable
private fun LegalityAlertsBox(
    alerts: List<DeckLegalityAlertModel>,
    onOpenDeck: (String) -> Unit,
    onDismissAlert: (String) -> Unit,
    onDismissAllAlerts: () -> Unit,
) {
    val ext = MtgTheme.extendedColors
    val lang = currentAppLanguage()
    var expanded by remember { mutableStateOf(false) }

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = ext.bannedBg,
        border = BorderStroke(1.dp, ext.bannedFg.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded },
            ) {
                Icon(
                    imageVector = Icons.Outlined.NotificationsActive,
                    contentDescription = null,
                    tint = ext.bannedFg,
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    text = t("Alert Legalità (${alerts.size})", "Legality Alerts (${alerts.size})"),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = ext.bannedFg,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                TextButton(
                    onClick = onDismissAllAlerts,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                    modifier = Modifier.height(28.dp),
                ) {
                    Text(
                        text = t("Chiudi tutti", "Dismiss all"),
                        style = MaterialTheme.typography.labelMedium,
                        color = ext.bannedFg,
                    )
                }
                Icon(
                    imageVector = if (expanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                    contentDescription = if (expanded) t("Comprimi alert", "Collapse alerts") else t("Espandi alert", "Expand alerts"),
                    tint = ext.bannedFg,
                    modifier = Modifier.size(18.dp),
                )
            }
            if (expanded) {
                HorizontalDivider(color = ext.bannedFg.copy(alpha = 0.25f))
                alerts.take(15).forEach { alert ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenDeck(alert.deckId) },
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${alert.cardName} (${alert.deckName})",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "${alert.format.displayName}: ${alert.previousStatus.localizedLabel(lang)} → ${alert.newStatus.localizedLabel(lang)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        IconButton(onClick = { onDismissAlert(alert.id) }, modifier = Modifier.size(28.dp)) {
                            Icon(Icons.Outlined.Close, contentDescription = t("Chiudi alert", "Dismiss alert"), modifier = Modifier.size(16.dp))
                        }
                    }
                }
                if (alerts.size > 15) {
                    Text(
                        text = t("… e altri ${alerts.size - 15} alert", "… and ${alerts.size - 15} more alerts"),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun DeckQuickActionsMenu(
    expanded: Boolean,
    isBuiltInCollection: Boolean,
    onDismiss: () -> Unit,
    onDuplicate: () -> Unit,
    onChangeCover: () -> Unit,
    onCopyListTxt: () -> Unit,
    onRename: () -> Unit,
    onDeleteOrDisassemble: () -> Unit,
) {
    ArchidektDropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismiss,
    ) {
        DropdownMenuItem(
            text = { Text(t("Cambia copertina", "Change cover art")) },
            leadingIcon = { Icon(Icons.Outlined.Image, contentDescription = null) },
            onClick = {
                onDismiss()
                onChangeCover()
            },
        )
        DropdownMenuItem(
            text = { Text(t("Duplica mazzo", "Duplicate deck")) },
            leadingIcon = { Icon(Icons.Outlined.ContentCopy, contentDescription = null) },
            onClick = {
                onDismiss()
                onDuplicate()
            },
        )
        DropdownMenuItem(
            text = { Text(t("Copia lista (TXT)", "Copy list (TXT)")) },
            leadingIcon = { Icon(Icons.Outlined.Description, contentDescription = null) },
            onClick = {
                onDismiss()
                onCopyListTxt()
            },
        )
        DropdownMenuItem(
            text = { Text(t("Rinomina / Formato", "Rename / Format")) },
            leadingIcon = { Icon(Icons.Outlined.Edit, contentDescription = null) },
            onClick = {
                onDismiss()
                onRename()
            },
        )
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        DropdownMenuItem(
            text = {
                Text(
                    text = if (isBuiltInCollection) t("Smonta ed elimina", "Disassemble & delete") else t("Elimina mazzo", "Delete deck"),
                    color = MaterialTheme.colorScheme.error,
                )
            },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Outlined.DeleteOutline,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error,
                )
            },
            onClick = {
                onDismiss()
                onDeleteOrDisassemble()
            },
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DeckArtGridCard(
    summary: DeckSummary,
    bracket: CommanderBracket?,
    onClick: () -> Unit,
    onDuplicate: () -> Unit,
    onChangeCover: () -> Unit = {},
    onCopyListTxt: () -> Unit,
    onRename: () -> Unit,
    onDeleteOrDisassemble: () -> Unit,
) {
    val ext = MtgTheme.extendedColors
    val haptic = LocalHapticFeedback.current
    var menuExpanded by remember { mutableStateOf(false) }

    val artUrl = summary.coverArtCropUri?.takeIf { it.isNotBlank() } ?: summary.coverImageUri
    val isArtCrop = !summary.coverArtCropUri.isNullOrBlank()
    val shortFormat = summary.deck.format.displayName.substringBefore(" / ")
    val totalCards = summary.mainCardCount + summary.commanderCount

    Card(
        shape = ArchidektCardShape,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)),
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(1.36f)
            .pointerInput(summary.deck.id) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent()
                        if (event.type == PointerEventType.Press && event.buttons.isSecondaryPressed) {
                            event.changes.forEach { it.consume() }
                            menuExpanded = true
                        }
                    }
                }
            }
            .combinedClickable(
                onClick = onClick,
                onLongClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    menuExpanded = true
                },
            ),
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            // Full-bleed commander/cover art background
            if (!artUrl.isNullOrBlank()) {
                SubcomposeAsyncImage(
                    model = artUrl,
                    contentDescription = summary.deck.name,
                    contentScale = ContentScale.Crop,
                    alignment = if (isArtCrop) Alignment.Center else Alignment.TopCenter,
                    modifier = Modifier.fillMaxSize(),
                    loading = {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.linearGradient(
                                        listOf(
                                            MaterialTheme.colorScheme.surfaceContainerHigh,
                                            MaterialTheme.colorScheme.surfaceContainerLowest,
                                        ),
                                    ),
                                ),
                        )
                    },
                    error = {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .fillMaxSize()
                                .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Style,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.25f),
                                modifier = Modifier.size(34.dp),
                            )
                        }
                    },
                )
            } else {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    MaterialTheme.colorScheme.surfaceContainerHigh,
                                    MaterialTheme.colorScheme.surfaceContainerLowest,
                                ),
                            ),
                        ),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Style,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.28f),
                        modifier = Modifier.size(36.dp),
                    )
                }
            }

            // Top & bottom contrast scrims for crisp readability over any artwork
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0.0f to Color.Black.copy(alpha = 0.78f),
                            0.36f to Color.Black.copy(alpha = 0.24f),
                            0.62f to Color.Black.copy(alpha = 0.14f),
                            1.0f to Color.Black.copy(alpha = 0.86f),
                        ),
                    ),
            )

            // Foreground overlay content
            Column(
                verticalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 9.dp, vertical = 8.dp),
            ) {
                // Top row: Name + Format/Count + Bracket/Collection badges + quick-actions menu
                Row(
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(
                            text = summary.deck.name,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Text(
                                text = "$shortFormat · $totalCards",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                                color = Color.White.copy(alpha = 0.84f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (bracket != null) {
                                CommanderBracketBadge(bracket = bracket, compact = true)
                            }
                        }
                        if (totalCards > 0) {
                            val haveCount = summary.ownedCardCount + summary.sharedCardCount
                            val (badgeBg, badgeFg, badgeText) = when {
                                summary.missingCardCount == 0 && summary.sharedCardCount == 0 ->
                                    Triple(ext.legalBg.copy(alpha = 0.92f), ext.legalFg, t("Posseduto", "Owned"))
                                summary.missingCardCount == 0 ->
                                    Triple(ext.restrictedBg.copy(alpha = 0.92f), ext.restrictedFg, "$haveCount/$totalCards · ${t("Cond.", "Shr.")}")
                                else ->
                                    Triple(ext.bannedBg.copy(alpha = 0.92f), ext.bannedFg, "$haveCount/$totalCards")
                            }
                            Surface(
                                shape = RoundedCornerShape(4.dp),
                                color = badgeBg,
                            ) {
                                Text(
                                    text = badgeText,
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                                    color = badgeFg,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                                )
                            }
                        }
                    }

                    Box(contentAlignment = Alignment.TopEnd) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            if (summary.unreadAlertCount > 0) {
                                Badge(containerColor = MaterialTheme.colorScheme.error) {
                                    Text(
                                        text = summary.unreadAlertCount.toString(),
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                    )
                                }
                            }
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(24.dp)
                                    .clip(ArchidektControlShape)
                                    .background(Color.Black.copy(alpha = 0.48f))
                                    .clickable { menuExpanded = true },
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.MoreVert,
                                    contentDescription = t("Azioni mazzo", "Deck actions"),
                                    tint = Color.White.copy(alpha = 0.92f),
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }
                        DeckQuickActionsMenu(
                            expanded = menuExpanded,
                            isBuiltInCollection = summary.isBuiltInCollection,
                            onDismiss = { menuExpanded = false },
                            onDuplicate = onDuplicate,
                            onChangeCover = onChangeCover,
                            onCopyListTxt = onCopyListTxt,
                            onRename = onRename,
                            onDeleteOrDisassemble = onDeleteOrDisassemble,
                        )
                    }
                }

                // Bottom row: Validity + Price (left) & Mana Color Identity Pips (right)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.weight(1f, fill = false),
                    ) {
                        Icon(
                            imageVector = if (summary.isValid) {
                                Icons.Outlined.CheckCircleOutline
                            } else {
                                Icons.Outlined.ErrorOutline
                            },
                            contentDescription = if (summary.isValid) {
                                t("Mazzo valido", "Legal deck")
                            } else {
                                t("${summary.errorCount} problemi", "${summary.errorCount} issues")
                            },
                            tint = if (summary.isValid) ext.legalFg else ext.bannedFg,
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            text = MoneyFormatter.format(summary.estimatedValue, summary.currency),
                            style = MaterialTheme.typography.labelMedium.copy(fontSize = 11.5.sp),
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                    ColorIdentityRow(
                        colorIdentityMask = summary.deck.colorIdentityMask,
                        pipSize = 15.dp,
                        spacing = 2.dp,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)
@Composable
private fun DeckSummaryCard(
    summary: DeckSummary,
    bracket: CommanderBracket?,
    selected: Boolean,
    onClick: () -> Unit,
    onDuplicate: () -> Unit,
    onChangeCover: () -> Unit = {},
    onCopyListTxt: () -> Unit,
    onRename: () -> Unit,
    onDeleteOrDisassemble: () -> Unit,
) {
    val ext = MtgTheme.extendedColors
    val haptic = LocalHapticFeedback.current
    var menuExpanded by remember { mutableStateOf(false) }

    Card(
        shape = ArchidektCardShape,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = if (selected) {
            BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
        } else {
            BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f))
        },
        modifier = Modifier
            .fillMaxWidth()
            .pointerInput(summary.deck.id) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent()
                        if (event.type == PointerEventType.Press && event.buttons.isSecondaryPressed) {
                            event.changes.forEach { it.consume() }
                            menuExpanded = true
                        }
                    }
                }
            }
            .combinedClickable(
                onClick = onClick,
                onLongClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    menuExpanded = true
                },
            ),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 84.dp),
        ) {
            ArtCropBackdrop(
                artCropUrl = summary.coverArtCropUri,
                fallbackUrl = summary.coverImageUri,
                contentDescription = summary.deck.name,
                modifier = Modifier.matchParentSize(),
            )
            ProportionalColorBar(
                colorIdentityMask = summary.deck.colorIdentityMask,
                height = 6.dp,
                modifier = Modifier.align(Alignment.BottomCenter),
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 14.dp, top = 12.dp, bottom = 12.dp, end = 6.dp),
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            Text(
                                text = summary.deck.name,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false),
                            )
                            if (summary.unreadAlertCount > 0) {
                                Badge(containerColor = MaterialTheme.colorScheme.error) {
                                    Text(summary.unreadAlertCount.toString())
                                }
                            }
                        }
                        Text(
                            text = MoneyFormatter.format(summary.estimatedValue, summary.currency),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp),
                            itemVerticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f),
                        ) {
                            ColorIdentityRow(
                                colorIdentityMask = summary.deck.colorIdentityMask,
                                pipSize = 14.dp,
                                spacing = 3.dp,
                            )
                            if (bracket != null) {
                                CommanderBracketBadge(bracket = bracket, compact = true)
                            }
                            Text(
                                text = t("${summary.mainCardCount + summary.commanderCount} carte", "${summary.mainCardCount + summary.commanderCount} cards"),
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White.copy(alpha = 0.85f),
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Icon(
                            imageVector = if (summary.isValid) Icons.Outlined.CheckCircleOutline else Icons.Outlined.ErrorOutline,
                            contentDescription = if (summary.isValid) t("Mazzo valido", "Legal deck") else t("${summary.errorCount} problemi", "${summary.errorCount} issues"),
                            tint = if (summary.isValid) ext.legalFg else ext.bannedFg,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                    val totalPlayable = summary.mainCardCount + summary.commanderCount
                    if (totalPlayable > 0) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            if (summary.missingCardCount == 0 && summary.sharedCardCount == 0) {
                                DeckOwnershipStatusBadge(
                                    status = DeckCardOwnershipStatus.OWNED,
                                    labelOverride = t("Posseduto", "Owned"),
                                    compact = true,
                                )
                            } else {
                                if (summary.ownedCardCount > 0) {
                                    DeckOwnershipStatusBadge(
                                        status = DeckCardOwnershipStatus.OWNED,
                                        labelOverride = "${summary.ownedCardCount}✓",
                                        compact = true,
                                    )
                                }
                                if (summary.sharedCardCount > 0) {
                                    DeckOwnershipStatusBadge(
                                        status = DeckCardOwnershipStatus.SHARED,
                                        labelOverride = "${summary.sharedCardCount}⇄",
                                        compact = true,
                                    )
                                }
                                if (summary.missingCardCount > 0) {
                                    DeckOwnershipStatusBadge(
                                        status = DeckCardOwnershipStatus.MISSING,
                                        labelOverride = t("${summary.missingCardCount} manc.", "${summary.missingCardCount} miss."),
                                        compact = true,
                                    )
                                }
                            }
                        }
                    }
                }
                Box {
                    IconButton(
                        onClick = { menuExpanded = true },
                        modifier = Modifier.size(30.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.MoreVert,
                            contentDescription = t("Azioni mazzo", "Deck actions"),
                            tint = Color.White.copy(alpha = 0.88f),
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    DeckQuickActionsMenu(
                        expanded = menuExpanded,
                        isBuiltInCollection = summary.isBuiltInCollection,
                        onDismiss = { menuExpanded = false },
                        onDuplicate = onDuplicate,
                        onChangeCover = onChangeCover,
                        onCopyListTxt = onCopyListTxt,
                        onRename = onRename,
                        onDeleteOrDisassemble = onDeleteOrDisassemble,
                    )
                }
            }
        }
    }
}

@Composable
private fun DeckCardRow(
    item: DeckCardView,
    format: MtgFormat = MtgFormat.COMMANDER,
    usesCommander: Boolean,
    onIncrement: () -> Unit,
    onDecrement: () -> Unit,
    onToggleCommander: () -> Unit,
    onOpenCard: () -> Unit,
    onCopyCardName: () -> Unit,
) {
    Card(
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpenCard),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
        ) {
            CardArtThumbnail(
                artCropUrl = item.imageUriArtCrop,
                fallbackUrl = item.imageUriNormal ?: item.imageUriSmall,
                contentDescription = item.cardName,
                modifier = Modifier
                    .width(84.dp)
                    .height(60.dp),
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    SelectionContainer(modifier = Modifier.weight(1f, fill = false)) {
                        Text(
                            text = item.cardName,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    IconButton(onClick = onCopyCardName, modifier = Modifier.size(22.dp)) {
                        Icon(
                            Icons.Outlined.ContentCopy,
                            contentDescription = t("Copia nome carta", "Copy card name"),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(13.dp),
                        )
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    item.manaCost?.takeIf { it.isNotBlank() }?.let { mc ->
                        ManaCostRow(manaCost = mc, symbolSize = 14.dp, spacing = 2.dp)
                    }
                    Text(
                        text = listOfNotNull(
                            item.typeLine.takeIf { it.isNotBlank() },
                            if (item.ownedQuantity > 0) t("Possedute: ${item.ownedQuantity}x", "Owned: ${item.ownedQuantity}x") else null,
                        ).joinToString(" · "),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                }
                val isGameChanger = format.usesCommanderBrackets && CommanderBracketKnowledge.isGameChanger(item.cardName)
                val isBannedAsDuelCmd = format == MtgFormat.DUEL_COMMANDER &&
                    item.entry.board == DeckBoard.COMMANDER &&
                    DeckRuleValidator.isBannedAsDuelCommander(item)
                val ownershipLabel = when (item.ownershipStatus) {
                    DeckCardOwnershipStatus.OWNED -> "${t("Posseduta", "Owned")} (${item.ownedQuantity}x)"
                    DeckCardOwnershipStatus.SHARED -> {
                        val others = item.sharedWithDecks.take(2).joinToString(", ") { it.deckName }
                        val extra = (item.sharedWithDecks.size - 2).coerceAtLeast(0)
                        val othersText = if (others.isNotEmpty()) {
                            " · $others${if (extra > 0) " +$extra" else ""}"
                        } else {
                            ""
                        }
                        "${t("Condivisa", "Shared")}$othersText (${item.ownedQuantity}/${item.totalDemandAcrossDecks})"
                    }
                    DeckCardOwnershipStatus.MISSING -> when {
                        item.ownedQuantity > 0 -> "${t("Mancante", "Missing")} (${item.ownedQuantity}/${item.entry.totalQuantity})"
                        item.entry.hasProxies -> "Proxy · ${t("Mancante", "Missing")}"
                        else -> t("Mancante", "Missing")
                    }
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    DeckOwnershipStatusBadge(
                        status = item.ownershipStatus,
                        labelOverride = ownershipLabel,
                        compact = true,
                    )
                    if (item.entry.hasProxies) {
                        ProxyBadge(proxyCount = item.entry.effectiveProxyQuantity)
                    }
                    if (isGameChanger) {
                        GameChangerBadge(cardName = item.cardName)
                    }
                    if (item.legalityStatus == LegalityStatus.BANNED || item.legalityStatus == LegalityStatus.NOT_LEGAL) {
                        LegalityBadge(status = item.legalityStatus)
                    } else if (isBannedAsDuelCmd) {
                        LegalityBadge(
                            status = LegalityStatus.BANNED,
                            statusLabelOverride = t("Bandita come Comandante", "Banned as Commander"),
                        )
                    }
                }
            }

            if (usesCommander && (
                item.entry.board == DeckBoard.COMMANDER ||
                    (item.typeLine.contains("Legendary", ignoreCase = true) && (
                        item.typeLine.contains("Creature", ignoreCase = true) ||
                            item.typeLine.contains("Planeswalker", ignoreCase = true) ||
                            item.typeLine.contains("Vehicle", ignoreCase = true) ||
                            item.typeLine.contains("Spacecraft", ignoreCase = true) ||
                            item.typeLine.contains("Background", ignoreCase = true)
                        )) ||
                    item.oracleText?.contains("can be your commander", ignoreCase = true) == true
                )
            ) {
                CommanderCrownButton(
                    isCommander = item.entry.board == DeckBoard.COMMANDER,
                    onClick = onToggleCommander,
                )
            }

            RarityBadge(rarity = item.rarity, compact = true)
            FinishBadge(finish = item.entry.finish)

            Text(
                text = MoneyFormatter.format(item.totalPrice, item.priceCurrency),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = MtgTheme.extendedColors.metricHighlight,
            )

            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onDecrement, modifier = Modifier.size(30.dp)) {
                    Icon(Icons.Outlined.Remove, contentDescription = t("Diminuisci", "Decrease"), tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(16.dp))
                }
                Text(
                    text = item.entry.quantity.toString(),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                IconButton(onClick = onIncrement, modifier = Modifier.size(30.dp)) {
                    Icon(Icons.Outlined.Add, contentDescription = t("Aumenta", "Increase"), tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(16.dp))
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DeckStatsTab(
    stats: com.mtgmanager.core.model.DeckStats,
    cards: List<DeckCardView>,
    roleAnalysis: DeckRoleAnalysis,
    edhrecProfile: EdhrecCommanderProfile?,
    isEdhrecLoading: Boolean,
    hasCommander: Boolean,
    activeStore: PriceStore,
    onRefreshEdhrec: () -> Unit,
    onInspectDeckCard: (deckCardId: String, scryfallId: String) -> Unit,
    onInspectPreviewCard: (scryfallId: String) -> Unit = {},
    onInspectPreviewCardByName: (cardName: String, onNotFound: () -> Unit) -> Unit = { _, _ -> },
) {
    val avgCmcFormatted = ((stats.averageCmc * 100.0).roundToInt() / 100.0).toString()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            StatSummaryBox(t("Costo (${activeStore.shortCode})", "Cost (${activeStore.shortCode})"), MoneyFormatter.format(stats.estimatedValue, stats.currency))
            StatSummaryBox(t("CMC Medio", "Avg CMC"), avgCmcFormatted)
            StatSummaryBox(t("Terre / Magie", "Lands / Spells"), "${stats.landCount} / ${stats.nonLandCount}")
            StatSummaryBox("Side / Maybe", "${stats.sideboardCount} / ${stats.maybeboardCount}")
        }

        // Functional Roles (Ramp, Draw, Removal, Wipes, Counter/Protection, Tutors, Recursion) + EDHREC Comparison
        DeckRolesAndEdhrecSection(
            roleAnalysis = roleAnalysis,
            edhrecProfile = edhrecProfile,
            isEdhrecLoading = isEdhrecLoading,
            hasCommander = hasCommander,
            onRefreshEdhrec = onRefreshEdhrec,
            onInspectDeckCard = onInspectDeckCard,
        )

        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(t("Curva di Mana (escluse terre)", "Mana Curve (excluding lands)"), style = MaterialTheme.typography.titleMedium)
                ManaCurveChart(
                    manaCurve = stats.manaCurve,
                    averageCmc = stats.averageCmc,
                )
            }
        }

        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(t("Simboli Colorati vs Fonti di Mana", "Colored Pips vs Mana Sources"), style = MaterialTheme.typography.titleMedium)
                ColorDistributionComparison(
                    pipCounts = stats.colorPipCounts,
                    sourceCounts = stats.manaSourceCounts,
                )
            }
        }

        if (!roleAnalysis.format.usesCommander) {
            val sideboardCards = cards
                .filter { it.entry.board == DeckBoard.SIDEBOARD && it.entry.totalQuantity > 0 }
                .sortedBy { it.cardName }
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = t("Riepilogo Sideboard", "Sideboard Summary"),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = if (roleAnalysis.format == MtgFormat.CASUAL) {
                                "${stats.sideboardCount}"
                            } else {
                                "${stats.sideboardCount} / 15"
                            },
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    if (sideboardCards.isEmpty()) {
                        Text(
                            text = t(
                                "Nessuna carta in Sideboard. Aggiungi fino a 15 carte per adattarti ai matchup.",
                                "No cards in Sideboard. Add up to 15 cards to adapt across matchups.",
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    } else {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            sideboardCards.forEach { sbCard ->
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    modifier = Modifier.clickable {
                                        onInspectDeckCard(sbCard.entry.id, sbCard.entry.scryfallId)
                                    },
                                ) {
                                    Text(
                                        text = "${sbCard.entry.totalQuantity}x ${sbCard.cardName}",
                                        style = MaterialTheme.typography.labelMedium,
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
private fun StatSummaryBox(label: String, value: String) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
    ) {
        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun OpeningHandSimulatorTab(
    deckName: String,
    format: MtgFormat,
    cards: List<DeckCardView>,
) {
    var library by remember(cards) { mutableStateOf(DeckStatsCalculator.buildShuffledLibrary(cards)) }
    var handSize by remember(cards) { mutableStateOf(7) }
    var mulliganCount by remember(cards) { mutableStateOf(0) }
    var showPlaytestSimulator by remember(deckName) { mutableStateOf(false) }

    val drawnHand = library.take(handSize.coerceAtMost(library.size))

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Button(
                enabled = library.isNotEmpty(),
                onClick = { showPlaytestSimulator = true },
            ) {
                Icon(Icons.Outlined.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.size(6.dp))
                Text(t("Simula Partita", "Playtest Deck"))
            }
            FilledTonalButton(
                enabled = library.isNotEmpty(),
                onClick = {
                    library = DeckStatsCalculator.buildShuffledLibrary(cards)
                    handSize = 7
                    mulliganCount = 0
                },
            ) {
                Icon(Icons.Outlined.Casino, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.size(6.dp))
                Text(t("Nuova Mano (7)", "New Hand (7)"))
            }
            OutlinedButton(
                enabled = library.isNotEmpty() && mulliganCount < 6,
                onClick = {
                    library = DeckStatsCalculator.buildShuffledLibrary(cards)
                    mulliganCount++
                    handSize = (7 - mulliganCount).coerceAtLeast(1)
                },
            ) {
                Text("Mulligan (${(7 - mulliganCount - 1).coerceAtLeast(1)})")
            }
            OutlinedButton(
                enabled = handSize < library.size,
                onClick = { handSize++ },
            ) {
                Text(t("Pesca +1", "Draw +1"))
            }
        }

        if (library.isEmpty()) {
            Text(
                text = t("Aggiungi carte al Mazzo Principale per simulare mani iniziali e mulligan.", "Add cards to Mainboard to simulate opening hands and mulligans."),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            val landsInHand = drawnHand.count { it.isLand }
            Text(
                text = t(
                    "Mano attuale: ${drawnHand.size} carte ($landsInHand terre) · Mulligan effettuati: $mulliganCount · Libreria rimasta: ${(library.size - drawnHand.size).coerceAtLeast(0)}",
                    "Current hand: ${drawnHand.size} cards ($landsInHand lands) · Mulligans taken: $mulliganCount · Library left: ${(library.size - drawnHand.size).coerceAtLeast(0)}",
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                drawnHand.forEachIndexed { idx, card ->
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.width(136.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        CardThumbnail(
                            imageUrl = card.imageUriNormal ?: card.imageUriSmall,
                            contentDescription = card.cardName,
                            cornerRadius = 8.dp,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        SelectionContainer {
                            Text(
                                text = "${idx + 1}. ${card.cardName}",
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }
    }

    if (showPlaytestSimulator) {
        DeckPlaytestDialog(
            deckName = deckName,
            format = format,
            cards = cards,
            onDismiss = { showPlaytestSimulator = false },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DeckEditorDialog(
    initial: DeckRecord?,
    commanderSearchQuery: String,
    commanderSearchResults: List<CatalogCardSummary>,
    onCommanderSearchChange: (String) -> Unit,
    onSave: (name: String, format: MtgFormat, description: String?, initialCommander: CatalogCardSummary?) -> Unit,
    onDismiss: () -> Unit,
) {
    var name by remember(initial) { mutableStateOf(initial?.name.orEmpty()) }
    var format by remember(initial) { mutableStateOf(initial?.format ?: MtgFormat.COMMANDER) }
    var description by remember(initial) { mutableStateOf(initial?.description.orEmpty()) }
    var selectedCommander by remember(initial) { mutableStateOf<CatalogCardSummary?>(null) }

    val commanderCandidates = remember(commanderSearchResults) {
        val legendary = commanderSearchResults.filter {
            it.typeLine.contains("Legendary", ignoreCase = true) &&
                (it.typeLine.contains("Creature", ignoreCase = true) ||
                    it.typeLine.contains("Planeswalker", ignoreCase = true) ||
                    it.typeLine.contains("Vehicle", ignoreCase = true) ||
                    it.typeLine.contains("Background", ignoreCase = true))
        }
        (if (legendary.isNotEmpty()) legendary else commanderSearchResults).take(8)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) t("Nuovo Mazzo", "New Deck") else t("Modifica Mazzo", "Edit Deck")) },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 520.dp)
                    .verticalScroll(rememberScrollState()),
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(t("Nome del mazzo", "Deck name")) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Text(t("Formato", "Format"), style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    MtgFormat.entries.forEach { f ->
                        FilterChip(
                            selected = format == f,
                            onClick = { format = f },
                            label = { Text(f.displayName) },
                        )
                    }
                }

                if (initial == null && format.usesCommander) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = t("Comandante (opzionale — apre subito le Top Cards EDHREC)", "Commander (optional — opens EDHREC Top Cards right away)"),
                            style = MaterialTheme.typography.labelLarge,
                        )
                        val picked = selectedCommander
                        if (picked != null) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                ) {
                                    CardThumbnail(
                                        imageUrl = picked.imageUriSmall ?: picked.imageUriNormal,
                                        contentDescription = picked.name,
                                        cornerRadius = 4.dp,
                                        modifier = Modifier.width(32.dp),
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = picked.name,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = picked.typeLine,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    IconButton(
                                        onClick = {
                                            selectedCommander = null
                                            onCommanderSearchChange("")
                                        },
                                        modifier = Modifier.size(28.dp),
                                    ) {
                                        Icon(Icons.Outlined.Close, contentDescription = t("Rimuovi comandante", "Remove commander"), modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                        } else {
                            OutlinedTextField(
                                value = commanderSearchQuery,
                                onValueChange = onCommanderSearchChange,
                                placeholder = { Text(t("Cerca comandante (es. Y'shtola, Atraxa…)", "Search commander (e.g. Y'shtola, Atraxa…)")) },
                                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            if (commanderSearchQuery.trim().length >= 2 && commanderCandidates.isNotEmpty()) {
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    commanderCandidates.forEach { card ->
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable {
                                                    selectedCommander = card
                                                    if (name.isBlank()) {
                                                        name = card.name.substringBefore(" // ")
                                                    }
                                                },
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                            ) {
                                                CardThumbnail(
                                                    imageUrl = card.imageUriSmall ?: card.imageUriNormal,
                                                    contentDescription = card.name,
                                                    cornerRadius = 4.dp,
                                                    modifier = Modifier.width(28.dp),
                                                )
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = card.name,
                                                        style = MaterialTheme.typography.bodyMedium,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                    )
                                                    Text(
                                                        text = card.typeLine,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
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

                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text(t("Descrizione / strategia opzionale", "Optional description / strategy")) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(t("Annulla", "Cancel")) } },
        confirmButton = {
            Button(
                enabled = name.trim().isNotEmpty(),
                onClick = {
                    onSave(
                        name.trim(),
                        format,
                        description.takeIf { it.isNotBlank() },
                        if (format.usesCommander) selectedCommander else null,
                    )
                },
            ) {
                Text(if (initial == null && selectedCommander != null) t("Crea e vedi Top Cards", "Create & view Top Cards") else t("Salva", "Save"))
            }
        },
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun QuickAddDeckCardDialog(
    deckName: String,
    deckFormat: MtgFormat,
    hasCommander: Boolean,
    usesCommander: Boolean,
    initialBoard: DeckBoard = DeckBoard.MAIN,
    query: String,
    searchScope: CatalogSearchScope,
    onlyLegal: Boolean,
    matchColorIdentity: Boolean,
    results: List<CatalogCardSummary>,
    hits: List<DeckCardSearchHit>,
    existingCountByOracleId: Map<String, Int> = emptyMap(),
    onQueryChange: (String) -> Unit,
    onSearchScopeChange: (CatalogSearchScope) -> Unit,
    onToggleOnlyLegal: () -> Unit,
    onToggleMatchColorIdentity: () -> Unit,
    onAddCard: (CatalogCardSummary, DeckBoard) -> Unit,
    onDismiss: () -> Unit,
) {
    var selectedBoard by remember(initialBoard) { mutableStateOf(initialBoard) }
    val lang = currentAppLanguage()
    val ext = MtgTheme.extendedColors
    val displayHits = if (hits.isNotEmpty() || results.isEmpty()) {
        hits
    } else {
        results.map { DeckCardSearchHit(card = it, formatLegality = LegalityStatus.LEGAL) }
    }
    val placeholder = when (searchScope) {
        CatalogSearchScope.NAME -> t("Cerca per nome (es. Plains, Pianura Base)…", "Search by name (e.g. Plains, Sol Ring)…")
        CatalogSearchScope.TEXT_KEYWORDS -> t("Cerca nel testo Oracle o keyword…", "Search Oracle text or keywords…")
        CatalogSearchScope.ALL -> t("Cerca nome, testo, tipo o set…", "Search name, text, type or set…")
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(t("Aggiungi a $deckName", "Add to $deckName")) },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth().heightIn(max = 520.dp),
            ) {
                OutlinedTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    placeholder = { Text(placeholder) },
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                ) {
                    CatalogSearchScope.entries.forEach { scope ->
                        FilterChip(
                            selected = searchScope == scope,
                            onClick = { onSearchScopeChange(scope) },
                            label = { Text(scope.localizedLabel(lang), style = MaterialTheme.typography.labelSmall) },
                        )
                    }
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    val boards = if (usesCommander) {
                        listOf(DeckBoard.MAIN, DeckBoard.COMMANDER, DeckBoard.MAYBEBOARD, DeckBoard.SIDEBOARD)
                    } else {
                        listOf(DeckBoard.MAIN, DeckBoard.SIDEBOARD, DeckBoard.MAYBEBOARD)
                    }
                    boards.forEach { b ->
                        FilterChip(
                            selected = selectedBoard == b,
                            onClick = { selectedBoard = b },
                            label = { Text(b.localizedLabel(lang), style = MaterialTheme.typography.labelSmall) },
                        )
                    }
                }
                if (deckFormat != MtgFormat.CASUAL || (deckFormat.usesCommander && hasCommander && selectedBoard != DeckBoard.COMMANDER)) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        if (deckFormat != MtgFormat.CASUAL) {
                            FilterChip(
                                selected = onlyLegal,
                                onClick = onToggleOnlyLegal,
                                label = {
                                    Text(
                                        t("Solo legali (${deckFormat.displayName})", "Legal only (${deckFormat.displayName})"),
                                        style = MaterialTheme.typography.labelSmall,
                                    )
                                },
                            )
                        }
                        if (deckFormat.usesCommander && hasCommander && selectedBoard != DeckBoard.COMMANDER) {
                            FilterChip(
                                selected = matchColorIdentity,
                                onClick = onToggleMatchColorIdentity,
                                label = {
                                    Text(
                                        t("Identità colori", "Color identity"),
                                        style = MaterialTheme.typography.labelSmall,
                                    )
                                },
                            )
                        }
                    }
                }
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f, fill = false),
                ) {
                    items(displayHits, key = { it.card.scryfallId }) { hit ->
                        val card = hit.card
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            CardThumbnail(
                                imageUrl = card.imageUriSmall ?: card.imageUriNormal,
                                contentDescription = card.name,
                                cornerRadius = 4.dp,
                                modifier = Modifier.width(30.dp),
                            )
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(card.name, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                ) {
                                    card.manaCost?.takeIf { it.isNotBlank() }?.let { mc ->
                                        ManaCostRow(manaCost = mc, symbolSize = 13.dp, spacing = 1.5.dp)
                                    }
                                    Text(
                                        text = "${card.setCode} · ${card.typeLine}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false),
                                    )
                                }
                                if (
                                    hit.formatLegality == LegalityStatus.BANNED ||
                                    hit.formatLegality == LegalityStatus.NOT_LEGAL ||
                                    hit.isBannedAsCommander ||
                                    hit.isOutsideColorIdentity ||
                                    hit.isGameChanger
                                ) {
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        verticalArrangement = Arrangement.spacedBy(2.dp),
                                    ) {
                                        if (hit.formatLegality == LegalityStatus.BANNED || hit.formatLegality == LegalityStatus.NOT_LEGAL) {
                                            LegalityBadge(status = hit.formatLegality)
                                        } else if (hit.isBannedAsCommander) {
                                            Surface(shape = RoundedCornerShape(6.dp), color = ext.bannedBg) {
                                                Text(
                                                    text = t("Bandita Cmd", "Banned Cmd"),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = ext.bannedFg,
                                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                                                )
                                            }
                                        }
                                        if (hit.isOutsideColorIdentity) {
                                            Surface(shape = RoundedCornerShape(6.dp), color = ext.restrictedBg) {
                                                Text(
                                                    text = t("Fuori identità", "Off-color"),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = ext.restrictedFg,
                                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                                                )
                                            }
                                        }
                                        if (hit.isGameChanger) {
                                            Surface(shape = RoundedCornerShape(6.dp), color = ext.restrictedBg) {
                                                Text(
                                                    text = "GC",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = ext.restrictedFg,
                                                    fontWeight = FontWeight.Bold,
                                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                            val existingQty = existingCountByOracleId[card.oracleId] ?: 0
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (existingQty > 0) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant
                                },
                            ) {
                                Text(
                                    text = "${existingQty}x",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (existingQty > 0) {
                                        MaterialTheme.colorScheme.onPrimaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                                )
                            }
                            FilledTonalButton(
                                onClick = { onAddCard(card, selectedBoard) },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            ) {
                                Text("+1")
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(t("Fatto", "Done")) }
        },
    )
}

@Composable
private fun DeckCoverPickerDialog(
    deck: DeckRecord,
    cardsInDeck: List<DeckCardView>,
    catalogSearchQuery: String,
    catalogSearchResults: List<CatalogCardSummary>,
    onCatalogSearchChange: (String) -> Unit,
    onSelectCover: (scryfallId: String?) -> Unit,
    onDismiss: () -> Unit,
) {
    var mode by remember { mutableStateOf(0) } // 0 = In deck, 1 = Search catalog
    var deckFilter by remember { mutableStateOf("") }

    data class CoverCandidate(
        val scryfallId: String,
        val name: String,
        val setCode: String,
        val artCropUrl: String?,
        val fallbackUrl: String?,
    )

    val candidates = remember(mode, cardsInDeck, deckFilter, catalogSearchResults) {
        if (mode == 0) {
            val q = deckFilter.trim().lowercase()
            cardsInDeck
                .distinctBy { it.entry.scryfallId }
                .filter { q.isEmpty() || it.cardName.lowercase().contains(q) }
                .sortedBy { it.cardName.lowercase() }
                .map {
                    CoverCandidate(
                        scryfallId = it.entry.scryfallId,
                        name = it.cardName,
                        setCode = it.setCode,
                        artCropUrl = it.imageUriArtCrop,
                        fallbackUrl = it.imageUriNormal ?: it.imageUriSmall,
                    )
                }
        } else {
            catalogSearchResults.map {
                CoverCandidate(
                    scryfallId = it.scryfallId,
                    name = it.name,
                    setCode = it.setCode,
                    artCropUrl = it.imageUriArtCrop,
                    fallbackUrl = it.imageUriNormal ?: it.imageUriSmall,
                )
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(t("Scegli copertina mazzo", "Choose deck cover art"))
                Text(
                    text = deck.name,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = mode == 0,
                        onClick = { mode = 0 },
                        label = { Text(t("Nel mazzo (${cardsInDeck.distinctBy { it.entry.scryfallId }.size})", "In deck (${cardsInDeck.distinctBy { it.entry.scryfallId }.size})")) },
                    )
                    FilterChip(
                        selected = mode == 1,
                        onClick = { mode = 1 },
                        label = { Text(t("Cerca nel Catalogo", "Search Catalog")) },
                    )
                }

                if (mode == 0) {
                    OutlinedTextField(
                        value = deckFilter,
                        onValueChange = { deckFilter = it },
                        placeholder = { Text(t("Filtra carte nel mazzo…", "Filter cards in deck…")) },
                        leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
                        singleLine = true,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )
                } else {
                    OutlinedTextField(
                        value = catalogSearchQuery,
                        onValueChange = onCatalogSearchChange,
                        placeholder = { Text(t("Cerca una carta per la sua art…", "Search any card for its art…")) },
                        leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
                        singleLine = true,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                if (candidates.isEmpty()) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.fillMaxWidth().height(160.dp),
                    ) {
                        Text(
                            text = if (mode == 0) {
                                t("Nessuna carta trovata nel mazzo.", "No cards found in deck.")
                            } else {
                                t("Digita il nome di una carta per sceglierne l'art.", "Type a card name to pick its artwork.")
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(2),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth().heightIn(max = 360.dp),
                    ) {
                        items(candidates, key = { it.scryfallId }) { cand ->
                            val isCurrent = deck.coverScryfallId == cand.scryfallId
                            Card(
                                shape = RoundedCornerShape(10.dp),
                                border = if (isCurrent) {
                                    BorderStroke(2.dp, MaterialTheme.colorScheme.primary)
                                } else {
                                    BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(1.55f)
                                    .clickable { onSelectCover(cand.scryfallId) },
                            ) {
                                Box(modifier = Modifier.fillMaxSize()) {
                                    ArtCropBackdrop(
                                        artCropUrl = cand.artCropUrl,
                                        fallbackUrl = cand.fallbackUrl,
                                        contentDescription = cand.name,
                                        modifier = Modifier.matchParentSize(),
                                    )
                                    if (isCurrent) {
                                        Surface(
                                            shape = CircleShape,
                                            color = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .padding(6.dp)
                                                .size(20.dp),
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = Icons.Outlined.CheckCircleOutline,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.onPrimary,
                                                    modifier = Modifier.size(14.dp),
                                                )
                                            }
                                        }
                                    }
                                    Column(
                                        modifier = Modifier
                                            .align(Alignment.BottomStart)
                                            .fillMaxWidth()
                                            .padding(horizontal = 8.dp, vertical = 6.dp),
                                    ) {
                                        Text(
                                            text = cand.name,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = cand.setCode,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color.White.copy(alpha = 0.78f),
                                            maxLines = 1,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        dismissButton = {
            TextButton(onClick = { onSelectCover(null) }) {
                Text(t("Ripristina automatica", "Reset to default"))
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(t("Chiudi", "Close"))
            }
        },
    )
}
