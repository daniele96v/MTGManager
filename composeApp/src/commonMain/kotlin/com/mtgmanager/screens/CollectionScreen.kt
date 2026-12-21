package com.mtgmanager.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ViewList
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.CollectionsBookmark
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Style
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material.icons.outlined.UploadFile
import androidx.compose.material3.AlertDialog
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.mtgmanager.core.model.BinderRecord
import com.mtgmanager.core.model.BinderSummary
import com.mtgmanager.core.model.AddToCollectionRequest
import com.mtgmanager.core.model.BinderType
import com.mtgmanager.core.model.CardCondition
import com.mtgmanager.core.model.CardFinish
import com.mtgmanager.core.model.CardSortAndGroupEngine
import com.mtgmanager.core.model.CardSortOption
import com.mtgmanager.core.model.CatalogCardSummary
import com.mtgmanager.core.model.CollectionEntryRecord
import com.mtgmanager.core.model.CollectionEntryView
import com.mtgmanager.core.model.CollectionGroupBy
import com.mtgmanager.core.model.CollectionOverview
import com.mtgmanager.core.model.Currency
import com.mtgmanager.core.model.MoneyFormatter
import com.mtgmanager.core.model.PriceStore
import com.mtgmanager.core.model.ValuationSnapshotRecord
import com.mtgmanager.core.ui.adaptive.LocalWindowWidthClass
import com.mtgmanager.core.ui.adaptive.MasterDetailLayout
import com.mtgmanager.core.ui.components.CardDisplayMode
import com.mtgmanager.core.ui.components.CardGridSize
import com.mtgmanager.core.ui.components.CardGroupBySelector
import com.mtgmanager.core.ui.components.CardSortSelector
import com.mtgmanager.core.ui.components.CardThumbnail
import com.mtgmanager.core.ui.components.CardViewOptionsMenu
import com.mtgmanager.core.ui.components.CardVisualGridTile
import com.mtgmanager.core.ui.components.CollectionDeckStatusBadge
import com.mtgmanager.core.ui.components.ManaCostRow
import com.mtgmanager.core.ui.components.ProxyBadge
import com.mtgmanager.core.ui.components.ValueHistoryChart
import com.mtgmanager.core.ui.i18n.currentAppLanguage
import com.mtgmanager.core.ui.i18n.t
import com.mtgmanager.platform.PlatformBackHandler

@Composable
fun CollectionScreen(
    overview: CollectionOverview,
    selectedBinderId: String?,
    binderEntries: List<CollectionEntryView>,
    totalValuationHistory: List<ValuationSnapshotRecord> = emptyList(),
    valuationHistory: List<ValuationSnapshotRecord>,
    activeStore: PriceStore,
    displayCurrency: Currency,
    onSelectBinder: (String?) -> Unit,
    onSaveBinder: (id: String?, name: String, type: BinderType, description: String?, colorHex: String, includeInValue: Boolean) -> Unit,
    onDeleteBinder: (String) -> Unit,
    onAdjustQuantity: (entryId: String, delta: Int) -> Unit,
    onUpdateEntry: (CollectionEntryRecord) -> Unit,
    onMoveEntryToBinder: (entryId: String, targetBinderId: String) -> Unit = { _, _ -> },
    onDeleteEntry: (String) -> Unit,
    onOpenLinkedDeck: (deckId: String) -> Unit = {},
    onOpenDeckReconcile: (deckId: String) -> Unit = {},
    onOpenDeckDisassemble: (deckId: String) -> Unit = {},
    onOpenImport: () -> Unit,
    onExportSelectedBinder: () -> Unit,
    onNavigateToCatalog: () -> Unit,
    onInspectCollectionCard: (entryId: String, scryfallId: String) -> Unit,
    onCopyCardName: (String) -> Unit,
    quickAddQuery: String = "",
    quickAddResults: List<CatalogCardSummary> = emptyList(),
    onQuickAddQueryChange: (String) -> Unit = {},
    onQuickAddCard: (binderId: String, card: CatalogCardSummary) -> Unit = { _, _ -> },
    onAddToCollectionDetailed: (AddToCollectionRequest) -> Unit = {},
    hasCameraScanner: Boolean = false,
    onOpenScanner: () -> Unit = {},
    isGridView: Boolean = true,
    gridSize: CardGridSize = CardGridSize.MEDIUM,
    onToggleGridView: (Boolean) -> Unit = {},
    onGridSizeChange: (CardGridSize) -> Unit = {},
) {
    val widthClass = LocalWindowWidthClass.current
    val currency = if (activeStore == PriceStore.CARDHOARDER) Currency.TIX else displayCurrency
    val effectiveBinder = overview.binders.firstOrNull { it.binder.id == selectedBinderId }
        ?: if (widthClass.supportsMasterDetail) overview.binders.firstOrNull() else null

    // Android system Back gesture / button: return from Binder Detail to Collezione list on mobile
    PlatformBackHandler(enabled = !widthClass.supportsMasterDetail && selectedBinderId != null) {
        onSelectBinder(null)
    }

    var editingBinder by remember { mutableStateOf<BinderRecord?>(null) }
    var showCreateBinderDialog by remember { mutableStateOf(false) }
    var editingEntry by remember { mutableStateOf<CollectionEntryView?>(null) }
    var detailedAddCard by remember { mutableStateOf<CatalogCardSummary?>(null) }
    var binderSearch by remember(effectiveBinder?.binder?.id) { mutableStateOf("") }
    var showBinderChart by remember { mutableStateOf(false) }
    var sortBy by remember { mutableStateOf(CardSortOption.DATE_ADDED) }
    var sortAscending by remember { mutableStateOf(CardSortOption.DATE_ADDED.defaultAscending) }
    var groupBy by remember { mutableStateOf(CollectionGroupBy.NONE) }

    LaunchedEffect(widthClass.supportsMasterDetail, selectedBinderId, effectiveBinder?.binder?.id) {
        if (widthClass.supportsMasterDetail && selectedBinderId == null && effectiveBinder != null) {
            onSelectBinder(effectiveBinder.binder.id)
        }
    }

    val filteredEntries = remember(binderEntries, binderSearch) {
        if (binderSearch.isBlank()) {
            binderEntries
        } else {
            val q = binderSearch.trim().lowercase()
            binderEntries.filter {
                it.cardName.lowercase().contains(q) ||
                    it.setCode.lowercase().contains(q) ||
                    it.entry.notes.orEmpty().lowercase().contains(q)
            }
        }
    }

    val lang = currentAppLanguage()
    val groupedEntries = remember(filteredEntries, groupBy, sortBy, sortAscending, lang) {
        CardSortAndGroupEngine.groupAndSortCollectionEntries(
            entries = filteredEntries,
            groupBy = groupBy,
            sortBy = sortBy,
            ascending = sortAscending,
        )
    }

    val regularBinders = remember(overview.binders) { overview.binders.filter { it.binder.isRegularBinder } }
    val deckBinders = remember(overview.binders) { overview.binders.filter { it.binder.isDeckBinder } }
    val listBinders = remember(overview.binders) { overview.binders.filter { it.binder.isList } }

    MasterDetailLayout(
        hasSelection = selectedBinderId != null && effectiveBinder != null,
        masterWeight = 0.42f,
        masterPane = {
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxSize(),
            ) {
                item {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(t("Collezione", "Collection"), style = MaterialTheme.typography.headlineMedium)
                            Text(
                                text = t("Valutazione ${activeStore.displayName} (${currency.code})", "Valuation ${activeStore.displayName} (${currency.code})"),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                            if (hasCameraScanner) {
                                IconButton(onClick = onOpenScanner) {
                                    Icon(
                                        imageVector = Icons.Outlined.CameraAlt,
                                        contentDescription = t("Scansiona carte", "Scan cards"),
                                        tint = MaterialTheme.colorScheme.primary,
                                    )
                                }
                            }
                            IconButton(onClick = onOpenImport) {
                                Icon(Icons.Outlined.UploadFile, contentDescription = t("Importa TXT/CSV", "Import TXT/CSV"))
                            }
                            FilledTonalButton(
                                onClick = { showCreateBinderDialog = true },
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            ) {
                                Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.size(4.dp))
                                Text(t("Nuovo", "New"))
                            }
                        }
                    }
                }

                // Clean borderless tonal Portfolio Summary + Historical Chart
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = t("Valore Totale (${activeStore.displayName})", "Total Value (${activeStore.displayName})"),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                text = MoneyFormatter.format(overview.totalValue, currency),
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            Text(
                                text = t("${overview.totalCards} carte · ${overview.uniqueCards} stampe uniche", "${overview.totalCards} cards · ${overview.uniqueCards} unique printings"),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            HorizontalDivider(
                                thickness = 0.5.dp,
                                color = MaterialTheme.colorScheme.outlineVariant,
                            )
                            val useBinderScope = showBinderChart && effectiveBinder != null
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    text = if (useBinderScope) {
                                        t("Andamento · ${effectiveBinder?.binder?.name ?: "Contenitore"}", "Trend · ${effectiveBinder?.binder?.name ?: "Binder"}")
                                    } else {
                                        t("Andamento Valore Totale", "Total Value Trend")
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                                if (effectiveBinder != null) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        FilterChip(
                                            selected = !showBinderChart,
                                            onClick = { showBinderChart = false },
                                            label = { Text(t("Totale", "Total"), style = MaterialTheme.typography.labelSmall) },
                                        )
                                        FilterChip(
                                            selected = showBinderChart,
                                            onClick = { showBinderChart = true },
                                            label = { Text(t("Contenitore", "Container"), style = MaterialTheme.typography.labelSmall) },
                                        )
                                    }
                                }
                            }
                            ValueHistoryChart(
                                snapshots = if (useBinderScope) valuationHistory else totalValuationHistory,
                                currency = currency,
                                currentValue = if (useBinderScope) effectiveBinder?.totalValue else overview.totalValue,
                            )
                        }
                    }
                }

                if (regularBinders.isNotEmpty()) {
                    item(key = "sec-regular") {
                        CollectionSectionHeader(t("Raccoglitori (${regularBinders.size})", "Binders (${regularBinders.size})"))
                    }
                    items(regularBinders, key = { it.binder.id }) { summary ->
                        val isSelected = summary.binder.id == effectiveBinder?.binder?.id && widthClass.supportsMasterDetail
                        BinderRowCard(
                            summary = summary,
                            selected = isSelected,
                            onClick = { onSelectBinder(summary.binder.id) },
                            onEdit = { editingBinder = summary.binder },
                        )
                    }
                }

                if (deckBinders.isNotEmpty()) {
                    item(key = "sec-decks") {
                        CollectionSectionHeader(t("Mazzi in Collezione (${deckBinders.size})", "Decks in Collection (${deckBinders.size})"))
                    }
                    items(deckBinders, key = { it.binder.id }) { summary ->
                        val isSelected = summary.binder.id == effectiveBinder?.binder?.id && widthClass.supportsMasterDetail
                        BinderRowCard(
                            summary = summary,
                            selected = isSelected,
                            onClick = { onSelectBinder(summary.binder.id) },
                            onEdit = { summary.binder.linkedDeckId?.let(onOpenLinkedDeck) },
                        )
                    }
                }

                if (listBinders.isNotEmpty()) {
                    item(key = "sec-lists") {
                        CollectionSectionHeader(t("Liste (${listBinders.size})", "Lists (${listBinders.size})"))
                    }
                    items(listBinders, key = { it.binder.id }) { summary ->
                        val isSelected = summary.binder.id == effectiveBinder?.binder?.id && widthClass.supportsMasterDetail
                        BinderRowCard(
                            summary = summary,
                            selected = isSelected,
                            onClick = { onSelectBinder(summary.binder.id) },
                            onEdit = { editingBinder = summary.binder },
                        )
                    }
                }
            }
        },
        detailPane = {
            if (effectiveBinder != null) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    val binderTitleContent: @Composable (Modifier) -> Unit = { titleMod ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = titleMod,
                        ) {
                            if (!widthClass.supportsMasterDetail) {
                                IconButton(onClick = { onSelectBinder(null) }) {
                                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = t("Indietro", "Back"))
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = effectiveBinder.binder.name,
                                    style = MaterialTheme.typography.titleLarge,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = t("${effectiveBinder.totalCards} carte · ${MoneyFormatter.format(effectiveBinder.totalValue, effectiveBinder.currency)}", "${effectiveBinder.totalCards} cards · ${MoneyFormatter.format(effectiveBinder.totalValue, effectiveBinder.currency)}") +
                                        if (!effectiveBinder.binder.includeInTotalValue) t(" (escluso dal totale)", " (excluded from total)") else "",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }

                    val binderActionsContent: @Composable (Modifier) -> Unit = { actionsMod ->
                        var showBinderMenu by remember { mutableStateOf(false) }
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = actionsMod,
                        ) {
                            if (hasCameraScanner && !effectiveBinder.binder.isDeckBinder) {
                                IconButton(onClick = onOpenScanner) {
                                    Icon(
                                        imageVector = Icons.Outlined.CameraAlt,
                                        contentDescription = t("Scansiona nel raccoglitore", "Scan into binder"),
                                        tint = MaterialTheme.colorScheme.primary,
                                    )
                                }
                            }
                            Box {
                                IconButton(onClick = { showBinderMenu = true }) {
                                    Icon(Icons.Outlined.MoreVert, contentDescription = t("Altre azioni", "More actions"))
                                }
                                DropdownMenu(
                                    expanded = showBinderMenu,
                                    onDismissRequest = { showBinderMenu = false },
                                ) {
                                    if (!effectiveBinder.binder.isDeckBinder) {
                                        DropdownMenuItem(
                                            text = { Text(t("Importa TXT/CSV", "Import TXT/CSV")) },
                                            leadingIcon = { Icon(Icons.Outlined.UploadFile, contentDescription = null) },
                                            onClick = {
                                                showBinderMenu = false
                                                onOpenImport()
                                            },
                                        )
                                    }
                                    if (binderEntries.isNotEmpty()) {
                                        DropdownMenuItem(
                                            text = { Text(t("Esporta CSV", "Export CSV")) },
                                            leadingIcon = { Icon(Icons.Outlined.Download, contentDescription = null) },
                                            onClick = {
                                                showBinderMenu = false
                                                onExportSelectedBinder()
                                            },
                                        )
                                    }
                                    if (!effectiveBinder.binder.isDeckBinder) {
                                        DropdownMenuItem(
                                            text = { Text(t("Modifica raccoglitore", "Edit binder")) },
                                            leadingIcon = { Icon(Icons.Outlined.Edit, contentDescription = null) },
                                            onClick = {
                                                showBinderMenu = false
                                                editingBinder = effectiveBinder.binder
                                            },
                                        )
                                    }
                                    if (effectiveBinder.binder.type == BinderType.CUSTOM) {
                                        DropdownMenuItem(
                                            text = { Text(t("Elimina raccoglitore", "Delete binder"), color = MaterialTheme.colorScheme.error) },
                                            leadingIcon = {
                                                Icon(Icons.Outlined.DeleteOutline, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                                            },
                                            onClick = {
                                                showBinderMenu = false
                                                onDeleteBinder(effectiveBinder.binder.id)
                                            },
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (widthClass.supportsMasterDetail) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            binderTitleContent(Modifier.weight(1f))
                            binderActionsContent(Modifier)
                        }
                    } else {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            binderTitleContent(Modifier.fillMaxWidth())
                            binderActionsContent(
                                Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                            )
                        }
                    }

                    val linkedDeckId = effectiveBinder.binder.linkedDeckId
                    if (effectiveBinder.binder.isDeckBinder && linkedDeckId != null) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState())
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                            ) {
                                CollectionDeckStatusBadge(mismatchCount = effectiveBinder.mismatchCount)
                                FilledTonalButton(
                                    onClick = { onOpenLinkedDeck(linkedDeckId) },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                ) {
                                    Icon(Icons.Outlined.Style, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.size(4.dp))
                                    Text(t("Apri Decklist", "Open Decklist"))
                                }
                                if (effectiveBinder.mismatchCount > 0) {
                                    Button(
                                        onClick = { onOpenDeckReconcile(linkedDeckId) },
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                    ) {
                                        Icon(Icons.Outlined.Sync, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.size(4.dp))
                                        Text(t("Riconcilia", "Reconcile"))
                                    }
                                }
                                OutlinedButton(
                                    onClick = { onOpenDeckDisassemble(linkedDeckId) },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                ) {
                                    Text(t("Smonta Mazzo", "Disassemble Deck"))
                                }
                            }
                        }
                    }

                    val inBinderCountByOracleId = remember(binderEntries) {
                        binderEntries.groupBy { it.entry.oracleId }
                            .mapValues { (_, list) -> list.sumOf { it.entry.quantity } }
                    }
                    if (!effectiveBinder.binder.isDeckBinder) {
                        CollectionInlineQuickAddBar(
                            binderName = effectiveBinder.binder.name,
                            query = quickAddQuery,
                            results = quickAddResults,
                            existingCountByOracleId = inBinderCountByOracleId,
                            onQueryChange = onQuickAddQueryChange,
                            onQuickAdd = { card -> onQuickAddCard(effectiveBinder.binder.id, card) },
                            onOpenDetailedAdd = { card -> detailedAddCard = card },
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                    ) {
                        val lang = currentAppLanguage()
                        CardViewOptionsMenu(
                            displayMode = if (isGridView) CardDisplayMode.GRID else CardDisplayMode.LIST,
                            gridSize = gridSize,
                            showTableOption = false,
                            onSelectDisplayMode = { mode -> onToggleGridView(mode == CardDisplayMode.GRID) },
                            onSelectGridSize = onGridSizeChange,
                        )
                        CardSortSelector(
                            sortBy = sortBy,
                            ascending = sortAscending,
                            onSortChange = { nextSort, nextAsc ->
                                sortBy = nextSort
                                sortAscending = nextAsc
                            },
                        )
                        CardGroupBySelector(
                            selected = groupBy,
                            options = CollectionGroupBy.entries,
                            labelFor = { it.localizedLabel(lang) },
                            isHighlighted = groupBy != CollectionGroupBy.NONE,
                            onSelect = { groupBy = it },
                        )
                        OutlinedTextField(
                            value = binderSearch,
                            onValueChange = { binderSearch = it },
                            placeholder = { Text(t("Filtra nel raccoglitore…", "Filter in binder…")) },
                            leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            singleLine = true,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.width(200.dp),
                        )
                    }

                    if (filteredEntries.isEmpty()) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.weight(1f).fillMaxWidth(),
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Text(
                                    text = if (binderEntries.isEmpty()) {
                                        if (!effectiveBinder.binder.isDeckBinder) {
                                            t(
                                                "Questo raccoglitore è vuoto. Cerca una carta qui sopra per aggiungerla subito!",
                                                "This binder is empty. Search for a card above to add it right away!",
                                            )
                                        } else {
                                            t("Questo raccoglitore è vuoto.", "This binder is empty.")
                                        }
                                    } else {
                                        t("Nessuna carta corrisponde al filtro.", "No cards match the filter.")
                                    },
                                    style = MaterialTheme.typography.titleSmall,
                                )
                                TextButton(onClick = onNavigateToCatalog) {
                                    Text(t("Sfoglia il Catalogo completo", "Browse full Catalog"))
                                }
                            }
                        }
                    } else if (isGridView) {
                        val isCompactTile = gridSize.isCompactTile(widthClass)
                        LazyVerticalGrid(
                            columns = gridSize.toGridCells(widthClass),
                            horizontalArrangement = Arrangement.spacedBy(gridSize.gridHorizontalSpacing(widthClass)),
                            verticalArrangement = Arrangement.spacedBy(gridSize.gridVerticalSpacing(widthClass)),
                            contentPadding = PaddingValues(bottom = 24.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            groupedEntries.forEach { (sectionTitle, list) ->
                                if (sectionTitle.isNotEmpty()) {
                                    val sectionCount = list.sumOf { it.entry.quantity }
                                    item(
                                        key = "coll-grid-hdr-$sectionTitle",
                                        span = { GridItemSpan(maxLineSpan) },
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            modifier = Modifier.padding(top = 6.dp, bottom = 2.dp),
                                        ) {
                                            Text(
                                                text = "$sectionTitle ($sectionCount)",
                                                style = MaterialTheme.typography.titleMedium,
                                                color = MaterialTheme.colorScheme.primary,
                                            )
                                            HorizontalDivider(
                                                color = MaterialTheme.colorScheme.outlineVariant,
                                                modifier = Modifier.weight(1f),
                                            )
                                        }
                                    }
                                }
                                items(list, key = { it.entry.id }) { item ->
                                    CardVisualGridTile(
                                        cardName = item.cardName,
                                        imageUrl = item.imageUriNormal ?: item.imageUriSmall,
                                        subtitle = listOfNotNull(
                                            item.setCode,
                                            item.entry.finish.label,
                                            item.entry.condition.code,
                                            item.sourceBinderName?.let { t("da $it", "from $it") },
                                        ).joinToString(" · "),
                                        priceAmount = item.totalPrice,
                                        priceCurrency = item.priceCurrency,
                                        quantity = item.entry.quantity,
                                        proxyCount = if (item.entry.isProxy) item.entry.quantity else 0,
                                        onCardClick = { onInspectCollectionCard(item.entry.id, item.entry.scryfallId) },
                                        onCopyName = { onCopyCardName(item.cardName) },
                                        onIncrement = { onAdjustQuantity(item.entry.id, +1) },
                                        onDecrement = { onAdjustQuantity(item.entry.id, -1) },
                                        compactTile = isCompactTile,
                                    )
                                }
                            }
                        }
                    } else {
                        LazyColumn(
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            contentPadding = PaddingValues(bottom = 24.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            groupedEntries.forEach { (sectionTitle, list) ->
                                if (sectionTitle.isNotEmpty()) {
                                    val sectionCount = list.sumOf { it.entry.quantity }
                                    item(key = "coll-list-hdr-$sectionTitle") {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            modifier = Modifier.padding(top = 8.dp, bottom = 2.dp),
                                        ) {
                                            Text(
                                                text = "$sectionTitle ($sectionCount)",
                                                style = MaterialTheme.typography.titleMedium,
                                                color = MaterialTheme.colorScheme.primary,
                                            )
                                            HorizontalDivider(
                                                color = MaterialTheme.colorScheme.outlineVariant,
                                                modifier = Modifier.weight(1f),
                                            )
                                        }
                                    }
                                }
                                items(list, key = { it.entry.id }) { item ->
                                    CollectionEntryRow(
                                        item = item,
                                        onIncrement = { onAdjustQuantity(item.entry.id, +1) },
                                        onDecrement = { onAdjustQuantity(item.entry.id, -1) },
                                        onEdit = { editingEntry = item },
                                        onOpenInCatalog = { onInspectCollectionCard(item.entry.id, item.entry.scryfallId) },
                                        onCopyName = { onCopyCardName(item.cardName) },
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                    Text(
                        text = t("Seleziona un raccoglitore per gestirne le carte.", "Select a binder to manage its cards."),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        },
    )

    if (showCreateBinderDialog || editingBinder != null) {
        BinderEditorDialog(
            initial = editingBinder,
            onSave = { name, type, desc, colorHex, includeInValue ->
                onSaveBinder(editingBinder?.id, name, type, desc, colorHex, includeInValue)
                showCreateBinderDialog = false
                editingBinder = null
            },
            onDismiss = {
                showCreateBinderDialog = false
                editingBinder = null
            },
        )
    }

    editingEntry?.let { view ->
        EditCollectionEntryDialog(
            item = view,
            otherBinders = overview.binders.filter { !it.binder.isDeckBinder && it.binder.id != view.entry.binderId },
            onSave = { updated ->
                onUpdateEntry(updated)
                editingEntry = null
            },
            onMoveToBinder = { targetBinderId ->
                onMoveEntryToBinder(view.entry.id, targetBinderId)
                editingEntry = null
            },
            onDelete = {
                onDeleteEntry(view.entry.id)
                editingEntry = null
            },
            onDismiss = { editingEntry = null },
        )
    }

    detailedAddCard?.let { card ->
        AddToCollectionDialog(
            cardName = card.name,
            scryfallId = card.scryfallId,
            oracleId = card.oracleId,
            availableFinishesMask = CardFinish.NONFOIL.bit or CardFinish.FOIL.bit or CardFinish.ETCHED.bit,
            binders = overview.binders,
            displayCurrency = currency,
            initialBinderId = effectiveBinder?.binder?.id,
            onConfirm = onAddToCollectionDetailed,
            onDismiss = { detailedAddCard = null },
        )
    }
}

@Composable
private fun CollectionSectionHeader(title: String) {
    Text(
        text = title.uppercase(),
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(top = 4.dp, start = 4.dp),
    )
}

@Composable
private fun BinderRowCard(
    summary: BinderSummary,
    selected: Boolean,
    onClick: () -> Unit,
    onEdit: () -> Unit,
) {
    val icon = when (summary.binder.type) {
        BinderType.COLLECTION -> Icons.Outlined.CollectionsBookmark
        BinderType.TRADE -> Icons.Outlined.SwapHoriz
        BinderType.WISHLIST -> Icons.Outlined.FavoriteBorder
        BinderType.CUSTOM -> Icons.Outlined.FolderOpen
        BinderType.DECK_BINDER -> Icons.Outlined.Style
    }
    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (selected) {
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.32f)
            } else {
                MaterialTheme.colorScheme.surfaceContainerLow
            },
        ),
        border = if (selected) BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary) else null,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.padding(14.dp),
        ) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = summary.binder.name,
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (summary.binder.isDeckBinder) {
                        CollectionDeckStatusBadge(mismatchCount = summary.mismatchCount)
                    }
                }
                Text(
                    text = t("${summary.totalCards} carte · ${summary.uniqueCards} uniche", "${summary.totalCards} cards · ${summary.uniqueCards} unique"),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = MoneyFormatter.format(summary.totalValue, summary.currency),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                )
                if (!summary.binder.includeInTotalValue) {
                    Text(
                        text = t("Escluso", "Excluded"),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            if (!summary.binder.isDeckBinder) {
                IconButton(onClick = onEdit, modifier = Modifier.size(30.dp)) {
                    Icon(Icons.Outlined.Edit, contentDescription = t("Modifica", "Edit"), modifier = Modifier.size(16.dp))
                }
            }
        }
    }
}

@Composable
private fun CollectionEntryRow(
    item: CollectionEntryView,
    onIncrement: () -> Unit,
    onDecrement: () -> Unit,
    onEdit: () -> Unit,
    onOpenInCatalog: () -> Unit,
    onCopyName: () -> Unit,
) {
    Card(
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onEdit),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
        ) {
            CardThumbnail(
                imageUrl = item.imageUriSmall ?: item.imageUriNormal,
                contentDescription = item.cardName,
                modifier = Modifier
                    .width(42.dp)
                    .clickable(onClick = onOpenInCatalog),
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    SelectionContainer(modifier = Modifier.weight(1f, fill = false)) {
                        Text(item.cardName, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    if (item.entry.isProxy) {
                        ProxyBadge()
                    }
                    IconButton(onClick = onCopyName, modifier = Modifier.size(22.dp)) {
                        Icon(
                            Icons.Outlined.ContentCopy,
                            contentDescription = t("Copia nome carta", "Copy card name"),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(13.dp),
                        )
                    }
                }
                val badges = buildList {
                    add("${item.setCode} #${item.collectorNumber}")
                    add(item.entry.finish.label)
                    add(item.entry.condition.code)
                    add(item.entry.language.uppercase())
                    item.sourceBinderName?.let { add(t("da $it", "from $it")) }
                    if (item.entry.isSigned) add("Signed")
                    if (item.entry.isAltered) add("Altered")
                    if (item.entry.isMisprint) add("Misprint")
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    item.manaCost?.takeIf { it.isNotBlank() }?.let { mc ->
                        ManaCostRow(manaCost = mc, symbolSize = 14.dp, spacing = 2.dp)
                    }
                    Text(
                        text = badges.joinToString(" · "),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                }
                Text(
                    text = if (item.entry.isProxy) {
                        t("Proxy · valore ${MoneyFormatter.format(0.0, item.priceCurrency)}", "Proxy · value ${MoneyFormatter.format(0.0, item.priceCurrency)}")
                    } else {
                        t("Tot: ${MoneyFormatter.format(item.totalPrice, item.priceCurrency)}", "Total: ${MoneyFormatter.format(item.totalPrice, item.priceCurrency)}") +
                            (item.unitPrice?.let { t(" (${MoneyFormatter.format(it, item.priceCurrency)} cad.)", " (${MoneyFormatter.format(it, item.priceCurrency)} ea.)") }.orEmpty())
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = if (item.entry.isProxy) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold,
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onDecrement, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.Outlined.Remove, contentDescription = t("Rimuovi una copia", "Remove 1 copy"), modifier = Modifier.size(18.dp))
                }
                Text(
                    text = item.entry.quantity.toString(),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 4.dp),
                )
                IconButton(onClick = onIncrement, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.Outlined.Add, contentDescription = t("Aggiungi una copia", "Add 1 copy"), modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BinderEditorDialog(
    initial: BinderRecord?,
    onSave: (name: String, type: BinderType, description: String?, colorHex: String, includeInValue: Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    var name by remember(initial) { mutableStateOf(initial?.name.orEmpty()) }
    var type by remember(initial) {
        mutableStateOf(
            initial?.type?.takeIf { it != BinderType.DECK_BINDER } ?: BinderType.CUSTOM,
        )
    }
    var description by remember(initial) { mutableStateOf(initial?.description.orEmpty()) }
    var includeInValue by remember(initial) { mutableStateOf(initial?.includeInTotalValue ?: type.defaultIncludeInValue) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) t("Nuovo Raccoglitore", "New Binder") else t("Modifica Raccoglitore", "Edit Binder")) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(t("Nome raccoglitore", "Binder name")) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    val lang = currentAppLanguage()
                    BinderType.userSelectableTypes.forEach { bt ->
                        FilterChip(
                            selected = type == bt,
                            onClick = {
                                type = bt
                                if (initial == null) includeInValue = bt.defaultIncludeInValue
                            },
                            label = { Text(bt.localizedLabel(lang)) },
                        )
                    }
                }
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text(t("Descrizione opzionale", "Optional description")) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(t("Includi nel valore totale", "Include in total value"), style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = includeInValue, onCheckedChange = { includeInValue = it })
                }
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(t("Annulla", "Cancel")) } },
        confirmButton = {
            Button(
                enabled = name.trim().isNotEmpty(),
                onClick = { onSave(name.trim(), type, description.takeIf { it.isNotBlank() }, initial?.colorHex ?: "#A98BFF", includeInValue) },
            ) {
                Text(t("Salva", "Save"))
            }
        },
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EditCollectionEntryDialog(
    item: CollectionEntryView,
    otherBinders: List<BinderSummary>,
    onSave: (CollectionEntryRecord) -> Unit,
    onMoveToBinder: (targetBinderId: String) -> Unit,
    onDelete: () -> Unit,
    onDismiss: () -> Unit,
) {
    var quantity by remember(item) { mutableStateOf(item.entry.quantity) }
    var finish by remember(item) { mutableStateOf(item.entry.finish) }
    var condition by remember(item) { mutableStateOf(item.entry.condition) }
    var notes by remember(item) { mutableStateOf(item.entry.notes.orEmpty()) }
    var isSigned by remember(item) { mutableStateOf(item.entry.isSigned) }
    var isAltered by remember(item) { mutableStateOf(item.entry.isAltered) }
    var isProxy by remember(item) { mutableStateOf(item.entry.isProxy) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(t("Modifica Copia", "Edit Copy")) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                Text("${item.cardName} (${item.setCode} #${item.collectorNumber})", style = MaterialTheme.typography.titleSmall)
                item.sourceBinderName?.let { src ->
                    Text(
                        text = t("Raccoglitore di origine: $src", "Origin binder: $src"),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(t("Quantità", "Quantity"))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { if (quantity > 1) quantity-- }) { Icon(Icons.Outlined.Remove, contentDescription = null) }
                        Text(quantity.toString(), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        IconButton(onClick = { quantity++ }) { Icon(Icons.Outlined.Add, contentDescription = null) }
                    }
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    CardFinish.entries.forEach { f ->
                        FilterChip(selected = finish == f, onClick = { finish = f }, label = { Text(f.label) })
                    }
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    CardCondition.entries.forEach { c ->
                        FilterChip(selected = condition == c, onClick = { condition = c }, label = { Text(c.code) })
                    }
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(selected = isProxy, onClick = { isProxy = !isProxy }, label = { Text(t("Proxy (valore 0)", "Proxy (0 value)")) })
                    FilterChip(selected = isSigned, onClick = { isSigned = !isSigned }, label = { Text(t("Firmata", "Signed")) })
                    FilterChip(selected = isAltered, onClick = { isAltered = !isAltered }, label = { Text(t("Alterata", "Altered")) })
                }
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text(t("Note", "Notes")) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (otherBinders.isNotEmpty()) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Text(t("Sposta in altro raccoglitore", "Move to another binder"), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        otherBinders.take(8).forEach { target ->
                            FilterChip(
                                selected = false,
                                onClick = { onMoveToBinder(target.binder.id) },
                                label = { Text("→ ${target.binder.name}") },
                            )
                        }
                    }
                }
            }
        },
        dismissButton = {
            Row {
                TextButton(onClick = onDelete) {
                    Text(t("Elimina", "Delete"), color = MaterialTheme.colorScheme.error)
                }
                TextButton(onClick = onDismiss) { Text(t("Annulla", "Cancel")) }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        item.entry.copy(
                            quantity = quantity,
                            finish = finish,
                            condition = condition,
                            isSigned = isSigned,
                            isAltered = isAltered,
                            isProxy = isProxy,
                            notes = notes.takeIf { it.isNotBlank() },
                        ),
                    )
                },
            ) {
                Text(t("Salva", "Save"))
            }
        },
    )
}
