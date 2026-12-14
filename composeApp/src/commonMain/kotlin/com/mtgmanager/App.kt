package com.mtgmanager

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import coil3.compose.setSingletonImageLoaderFactory
import com.mtgmanager.core.model.AppDestination
import com.mtgmanager.core.ui.adaptive.AdaptiveAppScaffold
import com.mtgmanager.core.ui.components.ColorIdentityRow
import com.mtgmanager.core.ui.theme.MtgManagerTheme
import com.mtgmanager.images.buildMtgImageLoader
import com.mtgmanager.platform.getPlatformInfo
import com.mtgmanager.preview.Fase1PreviewCards
import com.mtgmanager.screens.CatalogScreen
import com.mtgmanager.screens.CollectionScreen
import com.mtgmanager.screens.DecksScreen
import com.mtgmanager.screens.SettingsSkeletonScreen
import com.mtgmanager.state.AppStateHolder

@Composable
fun MtgManagerApp(
    stateHolder: AppStateHolder = remember { AppStateHolder() },
) {
    // Configure Coil 3 persistent disk cache + Scryfall User-Agent once across Android & Desktop
    setSingletonImageLoaderFactory { context -> buildMtgImageLoader(context) }

    val uiState by stateHolder.uiState.collectAsState()
    val platformInfo = remember { getPlatformInfo() }

    MtgManagerTheme(themeMode = uiState.themeMode) {
        AdaptiveAppScaffold(
            currentDestination = uiState.currentDestination,
            onDestinationSelected = stateHolder::selectDestination,
            legalityAlertCount = if (uiState.legalityAlertsEnabled) uiState.legalityAlertCount else 0,
            syncState = uiState.syncState,
            activeStore = uiState.priceStore,
            activeCurrency = uiState.displayCurrency,
            shortcutHint = platformInfo.quickSearchShortcutHint,
            onQuickSearchClick = { stateHolder.setQuickSearchOpen(true) },
        ) {
            when (uiState.currentDestination) {
                AppDestination.CATALOG -> CatalogScreen(
                    filter = uiState.catalogFilter,
                    isDesktopTableView = uiState.isDesktopTableView,
                    availableSets = uiState.availableSets,
                    selectedCardId = uiState.selectedCardId,
                    activeStore = uiState.priceStore,
                    priceMetric = uiState.priceMetric,
                    displayCurrency = uiState.displayCurrency,
                    catalogStats = uiState.catalogStats,
                    syncProgress = uiState.catalogSyncProgress,
                    dbCards = uiState.catalogResults,
                    selectedDbDetail = uiState.selectedCatalogCardDetail,
                    selectedCardOwnedCount = uiState.selectedCardOwnedCount,
                    binders = uiState.collectionOverview.binders,
                    decks = uiState.deckSummaries,
                    onSearchQueryChange = stateHolder::updateSearchQuery,
                    onToggleColor = stateHolder::toggleColorFilter,
                    onToggleColorless = stateHolder::toggleColorlessFilter,
                    onFilterApply = { updated -> stateHolder.updateCatalogFilter { updated } },
                    onResetFilters = stateHolder::resetCatalogFilters,
                    onToggleTableView = stateHolder::toggleDesktopTableView,
                    onCardSelected = stateHolder::selectCard,
                    onDownloadCatalogClick = { stateHolder.syncCatalogAndPrices(forceRefresh = false) },
                    onAddToCollection = stateHolder::addToCollection,
                    onAddToDeck = { deckId, scryfallId, oracleId, board, qty, tag ->
                        stateHolder.addCardToDeck(
                            deckId = deckId,
                            scryfallId = scryfallId,
                            oracleId = oracleId,
                            board = board,
                            quantity = qty,
                            categoryTag = tag,
                        )
                    },
                )

                AppDestination.COLLECTION -> CollectionScreen(
                    overview = uiState.collectionOverview,
                    selectedBinderId = uiState.selectedBinderId,
                    binderEntries = uiState.selectedBinderEntries,
                    valuationHistory = uiState.valuationHistory,
                    activeStore = uiState.priceStore,
                    displayCurrency = uiState.displayCurrency,
                    onSelectBinder = stateHolder::selectBinder,
                    onSaveBinder = stateHolder::createOrUpdateBinder,
                    onDeleteBinder = stateHolder::deleteBinder,
                    onAdjustQuantity = stateHolder::adjustCollectionQuantity,
                    onUpdateEntry = stateHolder::updateCollectionEntry,
                    onDeleteEntry = stateHolder::deleteCollectionEntry,
                    onNavigateToCatalog = { stateHolder.selectDestination(AppDestination.CATALOG) },
                    onOpenCardInCatalog = { scryfallId ->
                        stateHolder.selectDestination(AppDestination.CATALOG)
                        stateHolder.selectCard(scryfallId)
                    },
                )

                AppDestination.DECKS -> DecksScreen(
                    deckSummaries = uiState.deckSummaries,
                    selectedDeckId = uiState.selectedDeckId,
                    selectedDeckCards = uiState.selectedDeckCards,
                    legalityAlerts = if (uiState.legalityAlertsEnabled) uiState.legalityAlerts else emptyList(),
                    activeStore = uiState.priceStore,
                    displayCurrency = uiState.displayCurrency,
                    deckCardSearchQuery = uiState.deckCardSearchQuery,
                    deckCardSearchResults = uiState.deckCardSearchResults,
                    onSelectDeck = stateHolder::selectDeck,
                    onSaveDeck = stateHolder::createOrUpdateDeck,
                    onDeleteDeck = stateHolder::deleteDeck,
                    onAddCardToDeck = { deckId, scryfallId, oracleId, board ->
                        stateHolder.addCardToDeck(deckId, scryfallId, oracleId, board)
                    },
                    onAdjustDeckCardQty = stateHolder::adjustDeckCardQuantity,
                    onMoveDeckCardBoard = stateHolder::moveDeckCardBoard,
                    onDeckCardSearchChange = stateHolder::updateDeckCardSearchQuery,
                    onCheckLegalityNow = stateHolder::checkDecksLegalityNow,
                    onDismissAlert = stateHolder::dismissLegalityAlert,
                    onOpenCardInCatalog = { scryfallId ->
                        stateHolder.selectDestination(AppDestination.CATALOG)
                        stateHolder.selectCard(scryfallId)
                    },
                )

                AppDestination.SETTINGS -> SettingsSkeletonScreen(
                    uiState = uiState,
                    platformInfo = platformInfo,
                    onThemeModeSelected = stateHolder::updateThemeMode,
                    onPriceStoreSelected = stateHolder::updatePriceStore,
                    onCurrencySelected = stateHolder::updateDisplayCurrency,
                    onPriceMetricSelected = stateHolder::updatePriceMetric,
                    onWifiOnlyChanged = stateHolder::toggleWifiOnly,
                    onLegalityAlertsChanged = stateHolder::toggleLegalityAlerts,
                    onSyncAllClick = { stateHolder.syncCatalogAndPrices(forceRefresh = false) },
                    onSyncPricesOnlyClick = { stateHolder.syncPricesOnly(forceRefresh = false) },
                )
            }
        }

        if (uiState.isQuickSearchOpen) {
            QuickSearchDialog(
                initialQuery = uiState.searchQuery,
                onDismiss = { stateHolder.setQuickSearchOpen(false) },
                onSubmitSearch = { query ->
                    stateHolder.updateSearchQuery(query)
                    stateHolder.selectDestination(AppDestination.CATALOG)
                    stateHolder.setQuickSearchOpen(false)
                },
                onSelectPreviewCard = { cardId, query ->
                    stateHolder.updateSearchQuery(query)
                    stateHolder.selectDestination(AppDestination.CATALOG)
                    stateHolder.selectCard(cardId)
                    stateHolder.setQuickSearchOpen(false)
                },
            )
        }
    }
}

@Composable
private fun QuickSearchDialog(
    initialQuery: String,
    onDismiss: () -> Unit,
    onSubmitSearch: (query: String) -> Unit,
    onSelectPreviewCard: (cardId: String, query: String) -> Unit,
) {
    var localQuery by remember { mutableStateOf(initialQuery) }
    val matches = remember(localQuery) {
        if (localQuery.isBlank()) {
            Fase1PreviewCards
        } else {
            val q = localQuery.trim().lowercase()
            Fase1PreviewCards.filter {
                it.name.lowercase().contains(q) || it.setCode.lowercase().contains(q)
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Ricerca Rapida") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = localQuery,
                    onValueChange = { localQuery = it },
                    placeholder = { Text("Digita nome carta, testo Oracle o set…") },
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
                matches.forEach { card ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelectPreviewCard(card.id, localQuery) }
                            .padding(vertical = 8.dp, horizontal = 4.dp),
                    ) {
                        ColorIdentityRow(colorIdentityMask = card.colorIdentityMask, pipSize = 16.dp)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(card.name, style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = "${card.setCode} · ${card.typeLine}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onSubmitSearch(localQuery) }) {
                Text("Cerca nel catalogo")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Chiudi")
            }
        },
    )
}
