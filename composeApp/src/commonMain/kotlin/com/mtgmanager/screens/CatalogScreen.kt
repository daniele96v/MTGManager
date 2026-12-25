package com.mtgmanager.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.FilterList
import androidx.compose.material.icons.outlined.Flip
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Style
import androidx.compose.material.icons.outlined.TableRows
import androidx.compose.material.icons.outlined.ViewAgenda
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import com.mtgmanager.core.ui.i18n.currentAppLanguage
import com.mtgmanager.core.ui.i18n.t
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.text.font.FontWeight
import kotlinx.coroutines.launch
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.mtgmanager.core.model.AddToCollectionRequest
import com.mtgmanager.core.model.BinderSummary
import com.mtgmanager.core.model.CardFinish
import com.mtgmanager.core.model.CatalogCardDetail
import com.mtgmanager.core.model.CatalogCardSummary
import com.mtgmanager.core.model.CatalogSearchFilter
import com.mtgmanager.core.model.CatalogSearchScope
import com.mtgmanager.core.model.CatalogSortOption
import com.mtgmanager.core.model.CatalogStats
import com.mtgmanager.core.model.CatalogSyncProgress
import com.mtgmanager.core.model.CommanderBracketKnowledge
import com.mtgmanager.core.model.ColorMatchMode
import com.mtgmanager.core.model.Currency
import com.mtgmanager.core.model.DeckBoard
import com.mtgmanager.core.model.DeckSummary
import com.mtgmanager.core.model.ManaColor
import com.mtgmanager.core.model.MoneyFormatter
import com.mtgmanager.core.model.PriceConverter
import com.mtgmanager.core.model.PriceMetric
import com.mtgmanager.core.model.PriceStore
import com.mtgmanager.core.model.SetRecord
import com.mtgmanager.core.ui.adaptive.LocalWindowWidthClass
import com.mtgmanager.core.ui.adaptive.MasterDetailLayout
import com.mtgmanager.core.ui.components.ArchidektDropdownMenu
import com.mtgmanager.core.ui.components.ArchidektMenuTriggerButton
import com.mtgmanager.core.ui.components.CardArtThumbnail
import com.mtgmanager.core.ui.components.CardDisplayMode
import com.mtgmanager.core.ui.components.CardGridSize
import com.mtgmanager.core.ui.components.CardThumbnail
import com.mtgmanager.core.ui.components.CardViewOptionsMenu
import com.mtgmanager.core.ui.components.CardVisualGridTile
import com.mtgmanager.core.ui.components.CardZoomLightbox
import com.mtgmanager.core.ui.components.ColorIdentityRow
import com.mtgmanager.core.ui.components.FlippableCardArtwork
import com.mtgmanager.core.ui.components.LegalityBadge
import com.mtgmanager.core.ui.components.ManaCostRow
import com.mtgmanager.core.ui.components.ManaSymbolToggle
import com.mtgmanager.core.ui.components.PriceBadge
import com.mtgmanager.platform.PlatformBackHandler
import com.mtgmanager.preview.Fase1PreviewCards
import com.mtgmanager.preview.PreviewCard

@Composable
fun CatalogScreen(
    filter: CatalogSearchFilter,
    isDesktopTableView: Boolean,
    availableSets: List<SetRecord>,
    selectedCardId: String?,
    activeStore: PriceStore,
    priceMetric: PriceMetric,
    displayCurrency: Currency,
    catalogStats: CatalogStats,
    syncProgress: CatalogSyncProgress,
    dbCards: List<CatalogCardSummary>,
    selectedDbDetail: CatalogCardDetail?,
    selectedCardOwnedCount: Int,
    binders: List<BinderSummary>,
    decks: List<DeckSummary>,
    onSearchQueryChange: (String) -> Unit,
    onToggleColor: (ManaColor) -> Unit,
    onToggleColorless: () -> Unit,
    onFilterApply: (CatalogSearchFilter) -> Unit,
    onResetFilters: () -> Unit,
    onToggleTableView: (Boolean) -> Unit,
    onCardSelected: (String?) -> Unit,
    onDownloadCatalogClick: () -> Unit,
    onAddToCollection: (AddToCollectionRequest) -> Unit,
    onAddToDeck: (deckId: String, scryfallId: String, oracleId: String, board: DeckBoard, quantity: Int, categoryTag: String?) -> Unit,
    onCopyCardName: (String) -> Unit,
    onBrowseSet: (String) -> Unit,
    onBrowseArtist: (String) -> Unit = {},
    hasCameraScanner: Boolean = false,
    onOpenScanner: () -> Unit = {},
    displayMode: CardDisplayMode = if (isDesktopTableView) CardDisplayMode.TABLE else CardDisplayMode.GRID,
    gridSize: CardGridSize = CardGridSize.MEDIUM,
    onDisplayModeChange: (CardDisplayMode) -> Unit = { mode ->
        onToggleTableView(mode == CardDisplayMode.TABLE)
    },
    onGridSizeChange: (CardGridSize) -> Unit = {},
) {
    val widthClass = LocalWindowWidthClass.current
    val hasRealCatalog = catalogStats.cardCount > 0L
    var showFiltersDialog by remember { mutableStateOf(false) }
    val isVisualGrid = displayMode == CardDisplayMode.GRID
    val effectiveTableView = widthClass.supportsMasterDetail && (displayMode == CardDisplayMode.TABLE || (displayMode != CardDisplayMode.GRID && isDesktopTableView))

    // Android system Back gesture / button: return from Card Detail to Catalog list on mobile
    PlatformBackHandler(enabled = !widthClass.supportsMasterDetail && selectedCardId != null) {
        onCardSelected(null)
    }

    if (hasRealCatalog) {
        val effectiveSelectedId = selectedCardId ?: if (widthClass.supportsMasterDetail) {
            selectedDbDetail?.scryfallId ?: dbCards.firstOrNull()?.scryfallId
        } else {
            null
        }

        val selectedIndex = remember(dbCards, effectiveSelectedId, selectedDbDetail?.oracleId) {
            val byId = effectiveSelectedId?.let { id -> dbCards.indexOfFirst { it.scryfallId == id } } ?: -1
            if (byId >= 0) {
                byId
            } else {
                selectedDbDetail?.oracleId?.let { oid -> dbCards.indexOfFirst { it.oracleId == oid } } ?: -1
            }
        }
        val listState = rememberLazyListState()
        val tableState = rememberLazyListState()
        val gridState = rememberLazyGridState()
        val coroutineScope = rememberCoroutineScope()
        val catalogFocusRequester = remember { FocusRequester() }
        var isSearchFocused by remember { mutableStateOf(false) }

        LaunchedEffect(Unit) {
            if (filter.query.isEmpty()) {
                runCatching { catalogFocusRequester.requestFocus() }
            }
        }

        val selectByIndex: (Int, Boolean) -> Unit = { targetIdx, scrollIntoView ->
            if (dbCards.isNotEmpty()) {
                val idx = targetIdx.coerceIn(0, dbCards.lastIndex)
                onCardSelected(dbCards[idx].scryfallId)
                runCatching { catalogFocusRequester.requestFocus() }
                if (scrollIntoView) {
                    coroutineScope.launch {
                        when {
                            isVisualGrid -> {
                                val visible = gridState.layoutInfo.visibleItemsInfo.map { it.index }
                                if (idx !in visible) gridState.animateScrollToItem(idx)
                            }
                            effectiveTableView -> {
                                val visible = tableState.layoutInfo.visibleItemsInfo.map { it.index }
                                if (idx !in visible) tableState.animateScrollToItem(idx)
                            }
                            else -> {
                                val visible = listState.layoutInfo.visibleItemsInfo.map { it.index }
                                if (idx !in visible) listState.animateScrollToItem(idx)
                            }
                        }
                    }
                }
            }
        }

        val stepBy: (Int) -> Unit = { delta ->
            if (dbCards.isNotEmpty()) {
                val base = if (selectedIndex >= 0) selectedIndex else if (delta > 0) -1 else 1
                val next = (base + delta).coerceIn(0, dbCards.lastIndex)
                if (next != selectedIndex) {
                    selectByIndex(next, true)
                }
            }
        }

        fun currentGridColumns(): Int {
            val visible = gridState.layoutInfo.visibleItemsInfo
            if (visible.isEmpty()) return 1
            val firstY = visible.first().offset.y
            return visible.count { it.offset.y == firstY }.coerceAtLeast(1)
        }

        MasterDetailLayout(
            hasSelection = selectedCardId != null,
            masterWeight = if (isDesktopTableView) 0.58f else 0.45f,
            splitKey = "catalog",
            modifier = Modifier
                .focusRequester(catalogFocusRequester)
                .focusable()
                .onPreviewKeyEvent { event ->
                    if (event.type == KeyEventType.KeyDown && !showFiltersDialog && dbCards.isNotEmpty()) {
                        when (event.key) {
                            Key.DirectionDown -> {
                                stepBy(if (isVisualGrid) currentGridColumns() else 1)
                                true
                            }
                            Key.DirectionUp -> {
                                stepBy(if (isVisualGrid) -currentGridColumns() else -1)
                                true
                            }
                            Key.DirectionRight -> if (!isSearchFocused) {
                                stepBy(1)
                                true
                            } else {
                                false
                            }
                            Key.DirectionLeft -> if (!isSearchFocused) {
                                stepBy(-1)
                                true
                            } else {
                                false
                            }
                            else -> false
                        }
                    } else {
                        false
                    }
                },
            masterPane = {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = t("Catalogo Carte", "Card Catalog"),
                                style = MaterialTheme.typography.headlineMedium,
                            )
                            Text(
                                text = t("${dbCards.size} risultati · ${catalogStats.cardCount} carte offline · ${activeStore.displayName} (${displayCurrency.code})", "${dbCards.size} results · ${catalogStats.cardCount} offline cards · ${activeStore.displayName} (${displayCurrency.code})"),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                            if (hasCameraScanner) {
                                FilledTonalButton(
                                    onClick = onOpenScanner,
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                ) {
                                    Icon(Icons.Outlined.CameraAlt, contentDescription = t("Scansiona carta", "Scan card"), modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(t("Scansiona", "Scan"))
                                }
                            }
                            val currentDisplayMode = when {
                                isVisualGrid -> CardDisplayMode.GRID
                                effectiveTableView -> CardDisplayMode.TABLE
                                else -> CardDisplayMode.LIST
                            }
                            CardViewOptionsMenu(
                                displayMode = currentDisplayMode,
                                gridSize = gridSize,
                                showTableOption = widthClass.supportsMasterDetail,
                                onSelectDisplayMode = { mode ->
                                    onDisplayModeChange(mode)
                                },
                                onSelectGridSize = { size ->
                                    onGridSizeChange(size)
                                },
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    val searchPlaceholder = when (filter.searchScope) {
                        CatalogSearchScope.NAME -> t(
                            "Cerca per nome carta (es. Plains, Pianura Base, Sol Ring)…",
                            "Search by card name (e.g. Plains, Sol Ring)…",
                        )
                        CatalogSearchScope.TEXT_KEYWORDS -> t(
                            "Cerca nel testo Oracle, tipo o keyword (es. flying, destroy target)…",
                            "Search Oracle text, type or keywords (e.g. flying, destroy target)…",
                        )
                        CatalogSearchScope.ALL -> t(
                            "Cerca nome, testo Oracle, tipo o set (FTS4 offline)…",
                            "Search name, Oracle text, type or set (offline FTS4)…",
                        )
                    }
                    OutlinedTextField(
                        value = filter.query,
                        onValueChange = onSearchQueryChange,
                        placeholder = { Text(searchPlaceholder) },
                        leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                        trailingIcon = {
                            if (filter.query.isNotEmpty()) {
                                IconButton(onClick = { onSearchQueryChange("") }) {
                                    Icon(Icons.Outlined.Close, contentDescription = t("Pulisci", "Clear"))
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .onFocusChanged { isSearchFocused = it.isFocused },
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    val searchLang = currentAppLanguage()
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                    ) {
                        CatalogSearchScope.entries.forEach { scope ->
                            FilterChip(
                                selected = filter.searchScope == scope,
                                onClick = {
                                    if (filter.searchScope != scope) {
                                        onFilterApply(filter.copy(searchScope = scope))
                                    }
                                },
                                label = { Text(scope.localizedLabel(searchLang), style = MaterialTheme.typography.labelMedium) },
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    // Quick filter bar (WUBRG + Colorless + Sort + Advanced Filters button)
                    QuickFilterBar(
                        filter = filter,
                        onToggleColor = onToggleColor,
                        onToggleColorless = onToggleColorless,
                        onSortSelected = { sort -> onFilterApply(filter.copy(sortBy = sort)) },
                        onClearSetFilter = { onFilterApply(filter.copy(setCode = null)) },
                        onClearArtistFilter = { onFilterApply(filter.copy(artist = null)) },
                        onOpenFilters = { showFiltersDialog = true },
                        onResetFilters = onResetFilters,
                    )

                    if (syncProgress.isRunning) {
                        Spacer(modifier = Modifier.height(8.dp))
                        val fraction = syncProgress.progressFraction
                        if (fraction != null) {
                            LinearProgressIndicator(progress = { fraction }, modifier = Modifier.fillMaxWidth())
                        } else {
                            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                        }
                        Text(
                            text = syncProgress.message,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    if (dbCards.isEmpty()) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.weight(1f).fillMaxWidth(),
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    text = t("Nessuna carta corrisponde ai filtri selezionati.", "No cards match the selected filters."),
                                    style = MaterialTheme.typography.titleSmall,
                                )
                                if (filter.activeFilterCount > 0 || filter.query.isNotBlank()) {
                                    TextButton(
                                        onClick = {
                                            onSearchQueryChange("")
                                            onResetFilters()
                                        },
                                    ) {
                                        Text(t("Azzera ricerca e filtri", "Clear search & filters"))
                                    }
                                }
                            }
                        }
                    } else if (isVisualGrid) {
                        val isCompactTile = gridSize.isCompactTile(widthClass)
                        LazyVerticalGrid(
                            state = gridState,
                            columns = gridSize.toGridCells(widthClass),
                            horizontalArrangement = Arrangement.spacedBy(gridSize.gridHorizontalSpacing(widthClass)),
                            verticalArrangement = Arrangement.spacedBy(gridSize.gridVerticalSpacing(widthClass)),
                            contentPadding = PaddingValues(bottom = 24.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            items(dbCards, key = { it.scryfallId }) { card ->
                                CardVisualGridTile(
                                    cardName = card.name,
                                    imageUrl = card.imageUriNormal ?: card.imageUriSmall,
                                    subtitle = "${card.setCode} #${card.collectorNumber}",
                                    priceAmount = card.primaryPrice,
                                    priceCurrency = card.priceCurrency,
                                    selected = card.scryfallId == effectiveSelectedId && widthClass.supportsMasterDetail,
                                    onCardClick = {
                                        onCardSelected(card.scryfallId)
                                        runCatching { catalogFocusRequester.requestFocus() }
                                    },
                                    onCopyName = { onCopyCardName(card.name) },
                                    compactTile = isCompactTile,
                                )
                            }
                        }
                    } else if (effectiveTableView) {
                        DesktopCardTableHeader()
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        LazyColumn(
                            state = tableState,
                            contentPadding = PaddingValues(bottom = 24.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            items(dbCards, key = { it.scryfallId }) { card ->
                                DesktopCardTableRow(
                                    card = card,
                                    selected = card.scryfallId == effectiveSelectedId,
                                    onClick = {
                                        onCardSelected(card.scryfallId)
                                        runCatching { catalogFocusRequester.requestFocus() }
                                    },
                                )
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                            }
                        }
                    } else {
                        LazyColumn(
                            state = listState,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            contentPadding = PaddingValues(bottom = 24.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            items(dbCards, key = { it.scryfallId }) { card ->
                                val isSelected = card.scryfallId == effectiveSelectedId && widthClass.supportsMasterDetail
                                RealCatalogCardRow(
                                    card = card,
                                    activeStore = activeStore,
                                    selected = isSelected,
                                    onClick = {
                                        onCardSelected(card.scryfallId)
                                        runCatching { catalogFocusRequester.requestFocus() }
                                    },
                                    onCopyName = { onCopyCardName(card.name) },
                                )
                            }
                        }
                    }
                }
            },
            detailPane = {
                if (selectedDbDetail != null) {
                    RealCatalogCardDetailPane(
                        card = selectedDbDetail,
                        ownedCount = selectedCardOwnedCount,
                        binders = binders,
                        decks = decks,
                        activeStore = activeStore,
                        priceMetric = priceMetric,
                        displayCurrency = displayCurrency,
                        eurToUsdRate = catalogStats.eurToUsdRate,
                        showBackButton = !widthClass.supportsMasterDetail,
                        onBack = { onCardSelected(null) },
                        onSelectCardId = onCardSelected,
                        onAddToCollection = onAddToCollection,
                        onAddToDeck = onAddToDeck,
                        onCopyCardName = onCopyCardName,
                        onBrowseSet = onBrowseSet,
                        onBrowseArtist = onBrowseArtist,
                        hasPrevious = selectedIndex > 0,
                        hasNext = selectedIndex in 0 until (dbCards.size - 1),
                        positionLabel = if (selectedIndex >= 0 && dbCards.size > 1) {
                            "${selectedIndex + 1} / ${dbCards.size}"
                        } else {
                            null
                        },
                        onNavigatePrevious = { stepBy(-1) },
                        onNavigateNext = { stepBy(1) },
                    )
                } else {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        Text(
                            text = t("Seleziona una carta per visualizzare immagine HD, ristampe, legalità e listini.", "Select a card to view HD artwork, printings, legalities, and prices."),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            },
        )

        if (showFiltersDialog) {
            CatalogFiltersDialog(
                currentFilter = filter,
                displayCurrency = displayCurrency,
                availableSets = availableSets,
                onApply = onFilterApply,
                onReset = onResetFilters,
                onDismiss = { showFiltersDialog = false },
            )
        }
    } else {
        PreviewCatalogFallback(
            searchQuery = filter.query,
            selectedCardId = selectedCardId,
            activeStore = activeStore,
            displayCurrency = displayCurrency,
            syncProgress = syncProgress,
            onSearchQueryChange = onSearchQueryChange,
            onCardSelected = onCardSelected,
            onDownloadCatalogClick = onDownloadCatalogClick,
        )
    }
}

@Composable
private fun QuickFilterBar(
    filter: CatalogSearchFilter,
    onToggleColor: (ManaColor) -> Unit,
    onToggleColorless: () -> Unit,
    onSortSelected: (CatalogSortOption) -> Unit,
    onClearSetFilter: () -> Unit,
    onClearArtistFilter: () -> Unit,
    onOpenFilters: () -> Unit,
    onResetFilters: () -> Unit,
) {
    var sortMenuExpanded by remember { mutableStateOf(false) }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
    ) {
        ManaColor.entries.forEach { color ->
            val selected = filter.colorMatchMode != ColorMatchMode.COLORLESS &&
                (filter.selectedColorsMask and color.bit) != 0
            ManaSymbolToggle(
                color = color,
                selected = selected,
                onClick = { onToggleColor(color) },
                size = 30.dp,
            )
        }
        ManaSymbolToggle(
            color = null,
            selected = filter.colorMatchMode == ColorMatchMode.COLORLESS,
            onClick = onToggleColorless,
            size = 30.dp,
        )

        Spacer(modifier = Modifier.width(4.dp))

        FilterChip(
            selected = filter.activeFilterCount > 0,
            onClick = onOpenFilters,
            leadingIcon = {
                if (filter.activeFilterCount > 0) {
                    BadgedBox(
                        badge = {
                            Badge { Text(filter.activeFilterCount.toString()) }
                        },
                    ) {
                        Icon(Icons.Outlined.FilterList, contentDescription = null, modifier = Modifier.size(18.dp))
                    }
                } else {
                    Icon(Icons.Outlined.FilterList, contentDescription = null, modifier = Modifier.size(18.dp))
                }
            },
            label = { Text(t("Filtri", "Filters")) },
        )

        Box {
            val lang = currentAppLanguage()
            ArchidektMenuTriggerButton(
                label = t("Ordina: ${filter.sortBy.localizedLabel(lang)}", "Sort: ${filter.sortBy.localizedLabel(lang)}"),
                selected = filter.sortBy != CatalogSortOption.RELEVANCE,
                onClick = { sortMenuExpanded = true },
            )
            ArchidektDropdownMenu(
                expanded = sortMenuExpanded,
                onDismissRequest = { sortMenuExpanded = false },
            ) {
                CatalogSortOption.entries.forEach { option ->
                    DropdownMenuItem(
                        text = { Text(option.localizedLabel(lang)) },
                        onClick = {
                            sortMenuExpanded = false
                            onSortSelected(option)
                        },
                    )
                }
            }
        }

        val activeSetCode = filter.setCode
        if (!activeSetCode.isNullOrBlank()) {
            FilterChip(
                selected = true,
                onClick = onClearSetFilter,
                label = { Text("Set: ${activeSetCode.uppercase()}") },
                trailingIcon = { Icon(Icons.Outlined.Close, contentDescription = t("Rimuovi filtro set", "Remove set filter"), modifier = Modifier.size(14.dp)) },
            )
        }

        val activeArtist = filter.artist
        if (!activeArtist.isNullOrBlank()) {
            FilterChip(
                selected = true,
                onClick = onClearArtistFilter,
                label = { Text(t("Artista: $activeArtist", "Artist: $activeArtist")) },
                trailingIcon = { Icon(Icons.Outlined.Close, contentDescription = t("Rimuovi filtro artista", "Remove artist filter"), modifier = Modifier.size(14.dp)) },
            )
        }

        if (filter.activeFilterCount > 0) {
            TextButton(onClick = onResetFilters) {
                Text("Reset")
            }
        }
    }
}

@Composable
private fun DesktopCardTableHeader() {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp, vertical = 6.dp),
    ) {
        Spacer(modifier = Modifier.width(34.dp))
        Text(t("Carta", "Card"), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(0.36f))
        Text(t("Tipo", "Type"), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(0.28f))
        Text("Set", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.width(64.dp))
        Text("Mana", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.width(72.dp))
        Text(
            text = t("Prezzo", "Price"),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.End,
            modifier = Modifier.width(86.dp),
        )
    }
}

@Composable
private fun DesktopCardTableRow(
    card: CatalogCardSummary,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier
            .fillMaxWidth()
            .background(
                if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.28f) else MaterialTheme.colorScheme.background,
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp),
    ) {
        CardThumbnail(
            imageUrl = card.imageUriSmall ?: card.imageUriNormal,
            contentDescription = card.name,
            cornerRadius = 4.dp,
            modifier = Modifier.width(34.dp),
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.weight(0.36f),
        ) {
            Text(
                text = card.name,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (card.layout.hasMultipleFaces) {
                Icon(Icons.Outlined.Flip, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(13.dp))
            }
        }
        Text(
            text = card.typeLine,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(0.28f),
        )
        Text(
            text = "${card.setCode} #${card.collectorNumber}",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.width(64.dp),
        )
        Box(modifier = Modifier.width(72.dp)) {
            ColorIdentityRow(colorIdentityMask = card.colorIdentityMask, pipSize = 15.dp)
        }
        Text(
            text = MoneyFormatter.format(card.primaryPrice, card.priceCurrency),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.End,
            modifier = Modifier.width(86.dp),
        )
    }
}

@Composable
private fun RealCatalogCardRow(
    card: CatalogCardSummary,
    activeStore: PriceStore,
    selected: Boolean,
    onClick: () -> Unit,
    onCopyName: () -> Unit,
) {
    val border = if (selected) {
        BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
    } else {
        BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    }
    val containerColor = if (selected) {
        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f)
    } else {
        MaterialTheme.colorScheme.surface
    }

    Card(
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = containerColor),
        border = border,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
        ) {
            CardArtThumbnail(
                artCropUrl = card.imageUriArtCrop,
                fallbackUrl = card.imageUriNormal ?: card.imageUriSmall,
                contentDescription = card.name,
                modifier = Modifier
                    .width(84.dp)
                    .height(60.dp),
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    SelectionContainer(modifier = Modifier.weight(1f, fill = false)) {
                        Text(
                            text = card.name,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    card.manaCost?.takeIf { it.isNotBlank() }?.let { mc ->
                        ManaCostRow(manaCost = mc, symbolSize = 14.dp, spacing = 2.dp)
                    }
                    IconButton(onClick = onCopyName, modifier = Modifier.size(22.dp)) {
                        Icon(
                            imageVector = Icons.Outlined.ContentCopy,
                            contentDescription = t("Copia nome carta", "Copy card name"),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(13.dp),
                        )
                    }
                    if (card.layout.hasMultipleFaces) {
                        Icon(
                            imageVector = Icons.Outlined.Flip,
                            contentDescription = t("Carta bifronte", "Double-faced card"),
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(14.dp),
                        )
                    }
                }
                Text(
                    text = card.typeLine,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    ColorIdentityRow(colorIdentityMask = card.colorIdentityMask, pipSize = 15.dp)
                    Text(
                        text = "${card.setCode} #${card.collectorNumber} · ${card.rarity.localizedLabel(currentAppLanguage())}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            PriceBadge(
                amount = card.primaryPrice,
                store = activeStore,
                currency = card.priceCurrency,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RealCatalogCardDetailPane(
    card: CatalogCardDetail,
    ownedCount: Int,
    binders: List<BinderSummary>,
    decks: List<DeckSummary>,
    activeStore: PriceStore,
    priceMetric: PriceMetric,
    displayCurrency: Currency,
    eurToUsdRate: Double,
    showBackButton: Boolean,
    onBack: () -> Unit,
    onSelectCardId: (String) -> Unit,
    onAddToCollection: (AddToCollectionRequest) -> Unit,
    onAddToDeck: (deckId: String, scryfallId: String, oracleId: String, board: DeckBoard, quantity: Int, categoryTag: String?) -> Unit,
    onCopyCardName: (String) -> Unit,
    onBrowseSet: (String) -> Unit,
    onBrowseArtist: (String) -> Unit,
    hasPrevious: Boolean = false,
    hasNext: Boolean = false,
    positionLabel: String? = null,
    onNavigatePrevious: () -> Unit = {},
    onNavigateNext: () -> Unit = {},
) {
    var faceIndex by remember(card.scryfallId) { mutableStateOf(0) }
    var zoomImageUrl by remember(card.scryfallId) { mutableStateOf<String?>(null) }
    var showAddToCollection by remember(card.scryfallId) { mutableStateOf(false) }
    var showAddToDeck by remember(card.scryfallId) { mutableStateOf(false) }

    val frontFace = card.faces.getOrNull(0)
    val backFace = card.faces.getOrNull(1)
    val activeFace = card.faces.getOrNull(faceIndex)

    val frontImageUrl = frontFace?.imageUriLarge
        ?: frontFace?.imageUriNormal
        ?: card.imageUriLarge
        ?: card.imageUriNormal
    val backImageUrl = backFace?.imageUriLarge ?: backFace?.imageUriNormal
    val hasDistinctBackImage = !backImageUrl.isNullOrBlank() && backImageUrl != frontImageUrl

    val displayedName = activeFace?.name ?: card.name
    val displayedMana = activeFace?.manaCost ?: card.manaCost
    val displayedType = activeFace?.typeLine ?: card.typeLine
    val displayedOracle = activeFace?.oracleText ?: card.oracleText.orEmpty()
    val displayedPower = activeFace?.power ?: card.power
    val displayedToughness = activeFace?.toughness ?: card.toughness
    val displayedLoyalty = activeFace?.loyalty ?: card.loyalty
    val displayedDefense = activeFace?.defense ?: card.defense

    val activeZoomUrl = if (faceIndex == 1 && hasDistinctBackImage) backImageUrl else frontImageUrl

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        if (showBackButton || positionLabel != null) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                if (showBackButton) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = t("Indietro", "Back"))
                        }
                        Text(t("Scheda Carta", "Card Details"), style = MaterialTheme.typography.titleMedium)
                    }
                } else {
                    Spacer(modifier = Modifier.weight(1f))
                }
                if (positionLabel != null) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
                        ) {
                            IconButton(
                                onClick = onNavigatePrevious,
                                enabled = hasPrevious,
                                modifier = Modifier.size(28.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowLeft,
                                    contentDescription = t("Carta precedente", "Previous card"),
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                            Text(
                                text = positionLabel,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 4.dp),
                            )
                            IconButton(
                                onClick = onNavigateNext,
                                enabled = hasNext,
                                modifier = Modifier.size(28.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                                    contentDescription = t("Carta successiva", "Next card"),
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                }
            }
        }

        // HD Artwork + Flip control
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            FlippableCardArtwork(
                frontImageUrl = frontImageUrl,
                backImageUrl = backImageUrl,
                isFlipped = faceIndex == 1 && hasDistinctBackImage,
                contentDescription = displayedName,
                onZoomClick = { if (!activeZoomUrl.isNullOrBlank()) zoomImageUrl = activeZoomUrl },
                modifier = Modifier.widthIn(max = 270.dp).fillMaxWidth(0.75f),
            )

            if (card.faces.size > 1) {
                FilledTonalButton(
                    onClick = { faceIndex = (faceIndex + 1) % card.faces.size },
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                ) {
                    Icon(Icons.Outlined.Flip, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.size(6.dp))
                    Text(
                        if (hasDistinctBackImage) {
                            if (faceIndex == 0) t("Gira carta (${backFace?.name ?: "Retro"})", "Flip card (${backFace?.name ?: "Back"})") else t("Torna al fronte (${frontFace?.name ?: "Fronte"})", "Show front (${frontFace?.name ?: "Front"})")
                        } else {
                            t("Faccia ${faceIndex + 1}/${card.faces.size}: ${card.faces[(faceIndex + 1) % card.faces.size].name}", "Face ${faceIndex + 1}/${card.faces.size}: ${card.faces[(faceIndex + 1) % card.faces.size].name}")
                        },
                    )
                }
            }

            // Quick Actions: Add to Collection / Add to Deck + Owned count
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Button(onClick = { showAddToCollection = true }) {
                    Icon(Icons.Outlined.Style, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.size(6.dp))
                    Text(if (ownedCount > 0) t("Collezione ($ownedCount)", "Collection ($ownedCount)") else t("+ Collezione", "+ Collection"))
                }
                FilledTonalButton(onClick = { showAddToDeck = true }) {
                    Text(t("+ Aggiungi a Mazzo", "+ Add to Deck"))
                }
            }
        }

        // Oracle Text & Metadata Card
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            SelectionContainer(modifier = Modifier.weight(1f, fill = false)) {
                                Text(text = displayedName, style = MaterialTheme.typography.titleLarge)
                            }
                            if (CommanderBracketKnowledge.isGameChanger(card.name)) {
                                GameChangerBadge(cardName = card.name)
                            }
                            IconButton(
                                onClick = { onCopyCardName(displayedName) },
                                modifier = Modifier.size(28.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.ContentCopy,
                                    contentDescription = t("Copia nome carta", "Copy card name"),
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = "${card.setName} (${card.setCode})",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.primary,
                                textDecoration = TextDecoration.Underline,
                                modifier = Modifier.clickable { onBrowseSet(card.setCode) },
                            )
                            Text(
                                text = "· #${card.collectorNumber} · ${card.rarity.localizedLabel(currentAppLanguage())}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    ColorIdentityRow(colorIdentityMask = card.colorIdentityMask, pipSize = 22.dp)
                }

                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (!displayedMana.isNullOrBlank()) {
                        AssistChip(
                            onClick = {},
                            label = { ManaCostRow(manaCost = displayedMana, symbolSize = 16.dp) },
                        )
                    }
                    if (!displayedPower.isNullOrBlank() && !displayedToughness.isNullOrBlank()) {
                        AssistChip(onClick = {}, label = { Text("$displayedPower / $displayedToughness") })
                    }
                    if (!displayedLoyalty.isNullOrBlank()) {
                        AssistChip(onClick = {}, label = { Text(t("Fedeltà: $displayedLoyalty", "Loyalty: $displayedLoyalty")) })
                    }
                    if (!displayedDefense.isNullOrBlank()) {
                        AssistChip(onClick = {}, label = { Text(t("Difesa: $displayedDefense", "Defense: $displayedDefense")) })
                    }
                    CardFinish.entries.filter { (card.finishesMask and it.bit) != 0 }.forEach { finish ->
                        AssistChip(onClick = {}, label = { Text(finish.label) })
                    }
                    card.frameEffects.forEach { effect ->
                        AssistChip(onClick = {}, label = { Text(effect.replaceFirstChar(Char::uppercase)) })
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                SelectionContainer {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = displayedType,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        if (displayedOracle.isNotBlank()) {
                            Text(text = displayedOracle, style = MaterialTheme.typography.bodyLarge)
                        }
                    }
                }
                if (!card.artist.isNullOrBlank()) {
                    val artistName = card.artist.orEmpty()
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = t("Illustrazione:", "Illustrated by:"),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = artistName,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            textDecoration = TextDecoration.Underline,
                            modifier = Modifier.clickable { onBrowseArtist(artistName) },
                        )
                        card.releasedAt?.let { rel ->
                            Text(
                                text = t("· Uscita: $rel", "· Released: $rel"),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }

        // Multi-Store Price Comparison
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(text = t("Listini Multi-Negozio", "Multi-Store Prices"), style = MaterialTheme.typography.titleMedium)
            PriceStore.entries.forEach { store ->
                val isSelectedStore = store == activeStore
                val normalRec = card.prices.firstOrNull { it.provider == store && it.finish == CardFinish.NONFOIL }
                val foilRec = card.prices.firstOrNull { it.provider == store && it.finish == CardFinish.FOIL }
                val etchedRec = card.prices.firstOrNull { it.provider == store && it.finish == CardFinish.ETCHED }

                val targetCurrency = if (store == PriceStore.CARDHOARDER) Currency.TIX else displayCurrency
                val normalConv = PriceConverter.convert(normalRec?.valueForMetric(priceMetric), normalRec?.currency ?: store.nativeCurrency, targetCurrency, eurToUsdRate)
                val foilConv = PriceConverter.convert(foilRec?.valueForMetric(priceMetric), foilRec?.currency ?: store.nativeCurrency, targetCurrency, eurToUsdRate)
                val etchedConv = PriceConverter.convert(etchedRec?.valueForMetric(priceMetric), etchedRec?.currency ?: store.nativeCurrency, targetCurrency, eurToUsdRate)
                val buylistConv = PriceConverter.convert(normalRec?.priceBuylist, normalRec?.currency ?: store.nativeCurrency, targetCurrency, eurToUsdRate)

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (isSelectedStore) {
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f)
                    } else {
                        MaterialTheme.colorScheme.surface
                    },
                    border = BorderStroke(
                        1.dp,
                        if (isSelectedStore) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text(text = store.displayName, style = MaterialTheme.typography.titleSmall)
                                if (isSelectedStore) {
                                    Text(t("Predefinito", "Default"), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                }
                            }
                            val extras = buildList {
                                foilConv.amount?.let { add("Foil ${MoneyFormatter.format(it, foilConv.currency)}") }
                                etchedConv.amount?.let { add("Etched ${MoneyFormatter.format(it, etchedConv.currency)}") }
                                buylistConv.amount?.let { add("Buylist ${MoneyFormatter.format(it, buylistConv.currency)}") }
                            }
                            if (extras.isNotEmpty()) {
                                Text(
                                    text = extras.joinToString(" · "),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        Text(
                            text = MoneyFormatter.format(normalConv.amount, normalConv.currency),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
        }

        // Legalities
        if (card.legalities.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(text = t("Legalità Formati", "Format Legalities"), style = MaterialTheme.typography.titleMedium)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    card.legalities.forEach { (format, status) ->
                        LegalityBadge(
                            status = status,
                            formatLabel = format.displayName,
                            statusLabelOverride = status.labelForFormat(format),
                        )
                    }
                }
            }
        }

        // Related Parts (Tokens & Meld)
        if (card.parts.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(text = t("Carte Correlate (Token / Meld)", "Related Cards (Token / Meld)"), style = MaterialTheme.typography.titleMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    card.parts.forEach { part ->
                        AssistChip(
                            onClick = { onSelectCardId(part.relatedScryfallId) },
                            label = { Text("${part.relatedName} (${part.component})") },
                        )
                    }
                }
            }
        }

        // Reprints (all editions for the same oracle_id)
        if (card.reprints.size > 1) {
            var showAllReprints by remember(card.oracleId) { mutableStateOf(false) }
            val displayedReprints = if (showAllReprints) card.reprints else card.reprints.take(25)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = t("Tutte le Ristampe (${card.reprints.size})", "All Printings (${card.reprints.size})"),
                    style = MaterialTheme.typography.titleMedium,
                )
                displayedReprints.forEach { printing ->
                    val isCurrent = printing.scryfallId == card.scryfallId
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (isCurrent) {
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f)
                        } else {
                            MaterialTheme.colorScheme.surface
                        },
                        border = BorderStroke(
                            1.dp,
                            if (isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(enabled = !isCurrent) { onSelectCardId(printing.scryfallId) },
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        ) {
                            CardThumbnail(
                                imageUrl = printing.imageUriSmall,
                                contentDescription = printing.setName,
                                cornerRadius = 4.dp,
                                modifier = Modifier.width(30.dp),
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${printing.setName} (${printing.setCode})",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.primary,
                                    textDecoration = TextDecoration.Underline,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.clickable { onBrowseSet(printing.setCode) },
                                )
                                Text(
                                    text = "#${printing.collectorNumber} · ${printing.releasedAt ?: "—"} · ${printing.rarity.localizedLabel(currentAppLanguage())}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Text(
                                text = MoneyFormatter.format(printing.primaryPrice, printing.priceCurrency),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }
                if (card.reprints.size > 25) {
                    TextButton(
                        onClick = { showAllReprints = !showAllReprints },
                        modifier = Modifier.align(Alignment.CenterHorizontally),
                    ) {
                        Text(
                            if (showAllReprints) {
                                t("Mostra meno ristampe", "Show fewer printings")
                            } else {
                                t("Mostra tutte le ${card.reprints.size} versioni", "Show all ${card.reprints.size} printings")
                            },
                        )
                    }
                }
            }
        }
    }

    zoomImageUrl?.let { url ->
        CardZoomLightbox(
            imageUrl = url,
            cardName = displayedName,
            onDismiss = { zoomImageUrl = null },
        )
    }

    if (showAddToCollection) {
        AddToCollectionDialog(
            cardName = card.name,
            scryfallId = card.scryfallId,
            oracleId = card.oracleId,
            availableFinishesMask = card.finishesMask,
            binders = binders,
            displayCurrency = displayCurrency,
            onConfirm = onAddToCollection,
            onDismiss = { showAddToCollection = false },
        )
    }

    if (showAddToDeck) {
        AddToDeckDialog(
            cardName = card.name,
            decks = decks,
            onConfirm = { deckId, board, qty, tag ->
                onAddToDeck(deckId, card.scryfallId, card.oracleId, board, qty, tag)
            },
            onDismiss = { showAddToDeck = false },
        )
    }
}

@Composable
private fun PreviewCatalogFallback(
    searchQuery: String,
    selectedCardId: String?,
    activeStore: PriceStore,
    displayCurrency: Currency,
    syncProgress: CatalogSyncProgress,
    onSearchQueryChange: (String) -> Unit,
    onCardSelected: (String?) -> Unit,
    onDownloadCatalogClick: () -> Unit,
) {
    val widthClass = LocalWindowWidthClass.current
    val filteredCards = remember(searchQuery) {
        if (searchQuery.isBlank()) {
            Fase1PreviewCards
        } else {
            val q = searchQuery.trim().lowercase()
            Fase1PreviewCards.filter {
                it.name.lowercase().contains(q) ||
                    it.typeLine.lowercase().contains(q) ||
                    it.oracleText.lowercase().contains(q) ||
                    it.setCode.lowercase().contains(q)
            }
        }
    }

    val effectiveSelectedCard = remember(selectedCardId, filteredCards, widthClass) {
        filteredCards.firstOrNull { it.id == selectedCardId }
            ?: if (widthClass.supportsMasterDetail) filteredCards.firstOrNull() else null
    }

    MasterDetailLayout(
        hasSelection = selectedCardId != null && effectiveSelectedCard != null,
        masterWeight = 0.45f,
        splitKey = "catalog_preview",
        masterPane = {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
            ) {
                Text(text = t("Catalogo Carte", "Card Catalog"), style = MaterialTheme.typography.headlineMedium)
                Spacer(modifier = Modifier.height(10.dp))

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.28f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = t("Catalogo offline non ancora scaricato", "Offline catalog not downloaded yet"),
                            style = MaterialTheme.typography.titleSmall,
                        )
                        Text(
                            text = t("Scarica Scryfall Bulk + listini multi-negozio MTGJSON per abilitare ricerca FTS5 e filtri su oltre 100.000 carte offline.", "Download Scryfall Bulk + MTGJSON multi-store prices to enable FTS5 search and filters across 100,000+ offline cards."),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        if (syncProgress.isRunning) {
                            val fraction = syncProgress.progressFraction
                            if (fraction != null) {
                                LinearProgressIndicator(progress = { fraction }, modifier = Modifier.fillMaxWidth())
                            } else {
                                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                            }
                            Text(
                                text = syncProgress.message,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        } else {
                            Button(onClick = onDownloadCatalogClick) {
                                Icon(Icons.Outlined.CloudDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.size(6.dp))
                                Text(t("Scarica Catalogo + Prezzi ora", "Download Catalog + Prices Now"))
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = onSearchQueryChange,
                    placeholder = { Text(t("Cerca nelle carte di anteprima…", "Search preview cards…")) },
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { onSearchQueryChange("") }) {
                                Icon(Icons.Outlined.Close, contentDescription = t("Pulisci", "Clear"))
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                )

                Spacer(modifier = Modifier.height(12.dp))

                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(bottom = 24.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    items(filteredCards, key = { it.id }) { card ->
                        val isSelected = card.id == effectiveSelectedCard?.id && widthClass.supportsMasterDetail
                        PreviewCardRow(
                            card = card,
                            activeStore = activeStore,
                            displayCurrency = displayCurrency,
                            selected = isSelected,
                            onClick = { onCardSelected(card.id) },
                        )
                    }
                }
            }
        },
        detailPane = {
            if (effectiveSelectedCard != null) {
                PreviewCardDetailPane(
                    card = effectiveSelectedCard,
                    activeStore = activeStore,
                    displayCurrency = displayCurrency,
                    showBackButton = !widthClass.supportsMasterDetail,
                    onBack = { onCardSelected(null) },
                )
            }
        },
    )
}

@Composable
private fun PreviewCardRow(
    card: PreviewCard,
    activeStore: PriceStore,
    displayCurrency: Currency,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val border = if (selected) {
        BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
    } else {
        BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    }
    Card(
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (selected) {
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f)
            } else {
                MaterialTheme.colorScheme.surface
            },
        ),
        border = border,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
        ) {
            CardThumbnail(
                imageUrl = card.frontImageUrl,
                contentDescription = card.name,
                cornerRadius = 6.dp,
                modifier = Modifier.width(46.dp),
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(card.name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    text = "${card.typeLine} · ${card.setCode} #${card.collectorNumber}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            PriceBadge(
                amount = card.priceFor(activeStore, displayCurrency),
                store = activeStore,
                currency = if (activeStore == PriceStore.CARDHOARDER) Currency.TIX else displayCurrency,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PreviewCardDetailPane(
    card: PreviewCard,
    activeStore: PriceStore,
    displayCurrency: Currency,
    showBackButton: Boolean,
    onBack: () -> Unit,
) {
    var showBackFace by remember(card.id) { mutableStateOf(false) }
    var zoomUrl by remember(card.id) { mutableStateOf<String?>(null) }
    val displayedName = if (showBackFace && card.backFaceName != null) card.backFaceName else card.name
    val displayedType = if (showBackFace && card.backTypeLine != null) card.backTypeLine else card.typeLine
    val displayedOracle = if (showBackFace && card.backOracleText != null) card.backOracleText else card.oracleText
    val currentImageUrl = if (showBackFace && card.backImageUrl != null) card.backImageUrl else card.frontImageUrl

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        if (showBackButton) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = t("Indietro", "Back"))
                }
                Text(t("Scheda Carta", "Card Details"), style = MaterialTheme.typography.titleMedium)
            }
        }
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            FlippableCardArtwork(
                frontImageUrl = card.frontImageUrl,
                backImageUrl = card.backImageUrl,
                isFlipped = showBackFace,
                contentDescription = displayedName,
                onZoomClick = { zoomUrl = currentImageUrl },
                modifier = Modifier.widthIn(max = 270.dp).fillMaxWidth(0.75f),
            )
            if (card.layout.hasMultipleFaces) {
                FilledTonalButton(onClick = { showBackFace = !showBackFace }) {
                    Icon(Icons.Outlined.Flip, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.size(6.dp))
                    Text(if (showBackFace) t("Mostra fronte", "Show front") else t("Gira carta (DFC)", "Flip card (DFC)"))
                }
            }
        }
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(displayedName, style = MaterialTheme.typography.titleLarge)
                Text(
                    text = "${card.setName} (${card.setCode}) · #${card.collectorNumber} · ${card.rarity.localizedLabel(currentAppLanguage())}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Text(displayedType, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                Text(displayedOracle, style = MaterialTheme.typography.bodyLarge)
            }
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            card.legalities.forEach { (format, status) ->
                LegalityBadge(status = status, formatLabel = format.displayName)
            }
        }
        Button(onClick = {}, enabled = false) {
            Icon(Icons.Outlined.Style, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.size(6.dp))
            Text(t("Aggiungi a Collezione", "Add to Collection"))
        }
    }

    zoomUrl?.let { url ->
        CardZoomLightbox(imageUrl = url, cardName = displayedName, onDismiss = { zoomUrl = null })
    }
}
