package com.mtgmanager.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material.icons.outlined.Flip
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Style
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.mtgmanager.core.model.CardFinish
import com.mtgmanager.core.model.CatalogCardDetail
import com.mtgmanager.core.model.CatalogCardSummary
import com.mtgmanager.core.model.CatalogStats
import com.mtgmanager.core.model.CatalogSyncProgress
import com.mtgmanager.core.model.Currency
import com.mtgmanager.core.model.MoneyFormatter
import com.mtgmanager.core.model.PriceConverter
import com.mtgmanager.core.model.PriceMetric
import com.mtgmanager.core.model.PriceStore
import com.mtgmanager.core.ui.adaptive.LocalWindowWidthClass
import com.mtgmanager.core.ui.adaptive.MasterDetailLayout
import com.mtgmanager.core.ui.components.ColorIdentityRow
import com.mtgmanager.core.ui.components.LegalityBadge
import com.mtgmanager.core.ui.components.PriceBadge
import com.mtgmanager.preview.Fase1PreviewCards
import com.mtgmanager.preview.PreviewCard

@Composable
fun CatalogSkeletonScreen(
    searchQuery: String,
    selectedCardId: String?,
    activeStore: PriceStore,
    priceMetric: PriceMetric,
    displayCurrency: Currency,
    catalogStats: CatalogStats,
    syncProgress: CatalogSyncProgress,
    dbCards: List<CatalogCardSummary>,
    selectedDbDetail: CatalogCardDetail?,
    onSearchQueryChange: (String) -> Unit,
    onCardSelected: (String?) -> Unit,
    onDownloadCatalogClick: () -> Unit,
) {
    val widthClass = LocalWindowWidthClass.current
    val hasRealCatalog = catalogStats.cardCount > 0L

    if (hasRealCatalog) {
        val effectiveDetail = selectedDbDetail
        val effectiveSelectedId = selectedCardId ?: if (widthClass.supportsMasterDetail) dbCards.firstOrNull()?.scryfallId else null

        MasterDetailLayout(
            hasSelection = selectedCardId != null,
            masterPane = {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                ) {
                    Text(
                        text = "Catalogo Carte",
                        style = MaterialTheme.typography.headlineMedium,
                    )
                    Text(
                        text = "${catalogStats.cardCount} carte offline (FTS5) · ${activeStore.displayName} (${displayCurrency.code})",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = onSearchQueryChange,
                        placeholder = { Text("Ricerca istantanea offline FTS5 (nome, Oracle, tipo, set)…") },
                        leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { onSearchQueryChange("") }) {
                                    Icon(Icons.Outlined.Close, contentDescription = "Pulisci")
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )

                    if (syncProgress.isRunning) {
                        Spacer(modifier = Modifier.height(8.dp))
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                        Text(
                            text = syncProgress.message,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    LazyColumn(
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
                                onClick = { onCardSelected(card.scryfallId) },
                            )
                        }
                    }
                }
            },
            detailPane = {
                if (effectiveDetail != null) {
                    RealCatalogCardDetailPane(
                        card = effectiveDetail,
                        activeStore = activeStore,
                        priceMetric = priceMetric,
                        displayCurrency = displayCurrency,
                        eurToUsdRate = catalogStats.eurToUsdRate,
                        showBackButton = !widthClass.supportsMasterDetail,
                        onBack = { onCardSelected(null) },
                    )
                } else {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        Text(
                            text = "Seleziona una carta dalla lista per ispezionare testi, legalità e listini.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            },
        )
    } else {
        PreviewCatalogFallback(
            searchQuery = searchQuery,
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
private fun RealCatalogCardRow(
    card: CatalogCardSummary,
    activeStore: PriceStore,
    selected: Boolean,
    onClick: () -> Unit,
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
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
        ) {
            ColorIdentityRow(colorIdentityMask = card.colorIdentityMask, pipSize = 18.dp)

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = card.name,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (card.layout.hasMultipleFaces) {
                        Icon(
                            imageVector = Icons.Outlined.Flip,
                            contentDescription = "Carta bifronte",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(14.dp),
                        )
                    }
                }
                Text(
                    text = "${card.typeLine} · ${card.setCode} #${card.collectorNumber}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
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
    activeStore: PriceStore,
    priceMetric: PriceMetric,
    displayCurrency: Currency,
    eurToUsdRate: Double,
    showBackButton: Boolean,
    onBack: () -> Unit,
) {
    var faceIndex by remember(card.scryfallId) { mutableStateOf(0) }
    val activeFace = card.faces.getOrNull(faceIndex)

    val displayedName = activeFace?.name ?: card.name
    val displayedMana = activeFace?.manaCost ?: card.manaCost
    val displayedType = activeFace?.typeLine ?: card.typeLine
    val displayedOracle = activeFace?.oracleText ?: card.oracleText.orEmpty()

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
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Indietro")
                }
                Text("Scheda Carta", style = MaterialTheme.typography.titleMedium)
            }
        }

        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surfaceVariant,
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
                        Text(text = displayedName, style = MaterialTheme.typography.titleLarge)
                        Text(
                            text = "${card.setName} (${card.setCode}) · #${card.collectorNumber} · ${card.rarity.labelIt}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    ColorIdentityRow(colorIdentityMask = card.colorIdentityMask, pipSize = 22.dp)
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (!displayedMana.isNullOrBlank()) {
                        AssistChip(onClick = {}, label = { Text(displayedMana) })
                    }
                    if (card.faces.size > 1) {
                        FilledTonalButton(
                            onClick = { faceIndex = (faceIndex + 1) % card.faces.size },
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        ) {
                            Icon(Icons.Outlined.Flip, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.size(6.dp))
                            Text("Faccia ${faceIndex + 1}/${card.faces.size}")
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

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

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(text = "Listini Multi-Negozio", style = MaterialTheme.typography.titleMedium)
            PriceStore.entries.forEach { store ->
                val isSelectedStore = store == activeStore
                val normalRecord = card.prices.firstOrNull { it.provider == store && it.finish == CardFinish.NONFOIL }
                val foilRecord = card.prices.firstOrNull { it.provider == store && it.finish == CardFinish.FOIL }
                val normalConverted = PriceConverter.convert(
                    amount = normalRecord?.valueForMetric(priceMetric),
                    fromCurrency = normalRecord?.currency ?: store.nativeCurrency,
                    toCurrency = if (store == PriceStore.CARDHOARDER) Currency.TIX else displayCurrency,
                    eurToUsdRate = eurToUsdRate,
                )
                val foilConverted = PriceConverter.convert(
                    amount = foilRecord?.valueForMetric(priceMetric),
                    fromCurrency = foilRecord?.currency ?: store.nativeCurrency,
                    toCurrency = if (store == PriceStore.CARDHOARDER) Currency.TIX else displayCurrency,
                    eurToUsdRate = eurToUsdRate,
                )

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
                        Column {
                            Text(text = store.displayName, style = MaterialTheme.typography.titleSmall)
                            if (foilConverted.amount != null) {
                                Text(
                                    text = "Foil: ${MoneyFormatter.format(foilConverted.amount, foilConverted.currency)}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        Text(
                            text = MoneyFormatter.format(normalConverted.amount, normalConverted.currency),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
        }

        if (card.legalities.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(text = "Legalità Formati", style = MaterialTheme.typography.titleMedium)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    card.legalities.forEach { (format, status) ->
                        LegalityBadge(status = status, formatLabel = format.displayName)
                    }
                }
            }
        }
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
        masterPane = {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
            ) {
                Text(text = "Catalogo Carte", style = MaterialTheme.typography.headlineMedium)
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
                            text = "Catalogo offline non ancora scaricato",
                            style = MaterialTheme.typography.titleSmall,
                        )
                        Text(
                            text = "Scarica Scryfall Bulk + listini multi-negozio MTGJSON in streaming per cercare oltre 100.000 carte offline.",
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
                                Text("Scarica Catalogo + Prezzi ora")
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = onSearchQueryChange,
                    placeholder = { Text("Cerca nelle carte di anteprima…") },
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { onSearchQueryChange("") }) {
                                Icon(Icons.Outlined.Close, contentDescription = "Pulisci")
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
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
        ) {
            ColorIdentityRow(colorIdentityMask = card.colorIdentityMask, pipSize = 18.dp)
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
    val displayedName = if (showBackFace && card.backFaceName != null) card.backFaceName else card.name
    val displayedType = if (showBackFace && card.backTypeLine != null) card.backTypeLine else card.typeLine
    val displayedOracle = if (showBackFace && card.backOracleText != null) card.backOracleText else card.oracleText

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
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Indietro")
                }
                Text("Scheda Carta", style = MaterialTheme.typography.titleMedium)
            }
        }
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surfaceVariant,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(displayedName, style = MaterialTheme.typography.titleLarge)
                Text(
                    text = "${card.setName} (${card.setCode}) · #${card.collectorNumber} · ${card.rarity.labelIt}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (card.layout.hasMultipleFaces) {
                    FilledTonalButton(onClick = { showBackFace = !showBackFace }) {
                        Icon(Icons.Outlined.Flip, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.size(6.dp))
                        Text(if (showBackFace) "Mostra fronte" else "Gira carta (DFC)")
                    }
                }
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
            Text("Aggiungi a Collezione (Fase 4)")
        }
    }
}
