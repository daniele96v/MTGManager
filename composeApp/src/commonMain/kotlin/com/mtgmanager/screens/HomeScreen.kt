package com.mtgmanager.screens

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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material.icons.outlined.CollectionsBookmark
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.NewReleases
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Style
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material.icons.outlined.UploadFile
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.mtgmanager.core.model.AppUpdateUiState
import com.mtgmanager.core.model.CardRarity
import com.mtgmanager.core.model.CatalogCardSummary
import com.mtgmanager.core.model.CatalogStats
import com.mtgmanager.core.model.CatalogSyncProgress
import com.mtgmanager.core.model.CollectionOverview
import com.mtgmanager.core.model.DeckSummary
import com.mtgmanager.core.model.SetRecord
import com.mtgmanager.core.model.currentEpochMillis
import com.mtgmanager.core.ui.components.ArtCropBackdrop
import com.mtgmanager.core.ui.components.CardThumbnail
import com.mtgmanager.core.ui.components.ProportionalColorBar
import com.mtgmanager.core.ui.components.RarityBadge
import androidx.compose.foundation.layout.widthIn
import com.mtgmanager.core.ui.i18n.currentAppLanguage
import com.mtgmanager.core.ui.i18n.t
import com.mtgmanager.core.ui.theme.ArchidektCardShape
import com.mtgmanager.core.ui.theme.ArchidektControlShape
import com.mtgmanager.core.ui.theme.MtgTheme
import kotlin.time.Instant
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime

@OptIn(ExperimentalLayoutApi::class, kotlin.time.ExperimentalTime::class)
@Composable
fun HomeScreen(
    catalogStats: CatalogStats,
    syncProgress: CatalogSyncProgress,
    appUpdate: AppUpdateUiState,
    recentSets: List<SetRecord>,
    featuredSet: SetRecord?,
    featuredCards: List<CatalogCardSummary>,
    deckSummaries: List<DeckSummary>,
    collectionOverview: CollectionOverview,
    hasCameraScanner: Boolean,
    onSearchSubmit: (String) -> Unit,
    onBrowseSet: (String) -> Unit,
    onOpenCard: (CatalogCardSummary) -> Unit,
    onOpenDeck: (String) -> Unit,
    onNavigateToCatalog: () -> Unit,
    onNavigateToCollection: () -> Unit,
    onNavigateToDecks: () -> Unit,
    onOpenImport: () -> Unit,
    onOpenScanner: () -> Unit,
    onDownloadCatalog: () -> Unit,
    onOpenAppUpdate: () -> Unit,
) {
    val lang = currentAppLanguage()
    val ext = MtgTheme.extendedColors
    var searchText by remember { mutableStateOf("") }
    val todayIso = remember {
        Instant.fromEpochMilliseconds(currentEpochMillis())
            .toLocalDateTime(TimeZone.UTC)
            .date
            .toString()
    }

    Box(
        contentAlignment = Alignment.TopCenter,
        modifier = Modifier.fillMaxSize(),
    ) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 1280.dp)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        // 1. Clean Header + Quick Search + Quick Actions (no upfront prices wall)
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "MTGManager",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = if (catalogStats.cardCount > 0L) {
                            t(
                                "${catalogStats.cardCount} carte offline · ${catalogStats.setCount} espansioni",
                                "${catalogStats.cardCount} offline cards · ${catalogStats.setCount} sets",
                            )
                        } else {
                            t("Esplora le novità e gestisci i tuoi mazzi", "Explore latest releases and manage your decks")
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            OutlinedTextField(
                value = searchText,
                onValueChange = { searchText = it },
                placeholder = { Text(t("Cerca una carta per nome…", "Search a card by name…")) },
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                trailingIcon = {
                    if (searchText.isNotBlank()) {
                        TextButton(onClick = { onSearchSubmit(searchText) }) {
                            Text(t("Cerca", "Search"))
                        }
                    }
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { onSearchSubmit(searchText) }),
                shape = ArchidektControlShape,
                modifier = Modifier.fillMaxWidth(),
            )

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (hasCameraScanner) {
                    FilledTonalButton(
                        onClick = onOpenScanner,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    ) {
                        Icon(Icons.Outlined.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(t("Scansiona", "Scan"))
                    }
                }
                OutlinedButton(
                    onClick = onNavigateToDecks,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                ) {
                    Icon(Icons.Outlined.Style, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(t("I miei Mazzi", "My Decks"))
                }
                OutlinedButton(
                    onClick = onOpenImport,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                ) {
                    Icon(Icons.Outlined.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(t("Importa Lista", "Import List"))
                }
                OutlinedButton(
                    onClick = onNavigateToCatalog,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                ) {
                    Icon(Icons.Outlined.Search, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(t("Catalogo", "Catalog"))
                }
            }
        }

        // 2. Conditional Status Banners (update / missing catalog / active sync)
        appUpdate.availableUpdate?.let { update ->
            Surface(
                shape = ArchidektCardShape,
                color = MaterialTheme.colorScheme.primaryContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth().clickable(onClick = onOpenAppUpdate),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.padding(14.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.SystemUpdate,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = t("Aggiornamento disponibile: v${update.versionName}", "Update available: v${update.versionName}"),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                        Text(
                            text = t("Tocca per aprire i dettagli e aggiornare l'app.", "Tap to view details and update."),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f),
                        )
                    }
                }
            }
        }

        if (syncProgress.isRunning) {
            Surface(
                shape = ArchidektCardShape,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = syncProgress.stage.localizedLabel(lang),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                    )
                    val fraction = syncProgress.progressFraction
                    if (fraction != null) {
                        LinearProgressIndicator(progress = { fraction }, modifier = Modifier.fillMaxWidth())
                    } else {
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    }
                    if (syncProgress.message.isNotBlank()) {
                        Text(
                            text = syncProgress.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        } else if (catalogStats.cardCount == 0L) {
            Surface(
                shape = ArchidektCardShape,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Outlined.CloudDownload, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text(
                            text = t("Scarica il catalogo offline", "Download offline catalog"),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    Text(
                        text = t(
                            "Scarica le carte e le espansioni di Magic per abilitare le novità, la ricerca offline e il Deck Builder.",
                            "Download Magic cards and sets to enable latest releases, offline search, and the Deck Builder.",
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Button(onClick = onDownloadCatalog) {
                        Icon(Icons.Outlined.CloudDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(t("Scarica ora", "Download now"))
                    }
                }
            }
        }

        // 3. Novità & Espansioni Recenti
        if (recentSets.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Outlined.NewReleases, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                        Text(
                            text = t("Novità & Espansioni", "Latest & Upcoming Sets"),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    TextButton(onClick = onNavigateToCatalog) {
                        Text(t("Esplora", "Explore"))
                    }
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(recentSets, key = { it.code }) { set ->
                        val isUpcoming = !set.releasedAt.isNullOrBlank() && set.releasedAt!! > todayIso
                        Surface(
                            shape = ArchidektCardShape,
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(
                                1.dp,
                                if (isUpcoming) MaterialTheme.colorScheme.primary.copy(alpha = 0.55f) else MaterialTheme.colorScheme.outlineVariant,
                            ),
                            modifier = Modifier
                                .width(205.dp)
                                .clickable { onBrowseSet(set.code) },
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Surface(
                                        shape = ArchidektControlShape,
                                        color = MaterialTheme.colorScheme.primaryContainer,
                                    ) {
                                        Text(
                                            text = set.code.uppercase(),
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                        )
                                    }
                                    if (isUpcoming) {
                                        Surface(
                                            shape = ArchidektControlShape,
                                            color = ext.restrictedBg,
                                        ) {
                                            Text(
                                                text = t("In arrivo", "Upcoming"),
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.SemiBold,
                                                color = ext.restrictedFg,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                            )
                                        }
                                    }
                                }
                                Text(
                                    text = set.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.height(40.dp),
                                )
                                Text(
                                    text = listOfNotNull(
                                        set.releasedAt,
                                        t("${set.cardCount} carte", "${set.cardCount} cards"),
                                    ).joinToString(" · "),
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

        // 4. Carte in Evidenza dall'Ultimo Set (Solo Artwork + Nome + Rarità — niente prezzi!)
        if (featuredSet != null && featuredCards.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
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
                        Icon(Icons.Outlined.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                        Text(
                            text = t("In evidenza: ${featuredSet.name}", "Featured: ${featuredSet.name}"),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    TextButton(onClick = { onBrowseSet(featuredSet.code) }) {
                        Text(t("Vedi tutto", "See all"))
                    }
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(featuredCards, key = { it.scryfallId }) { card ->
                        Surface(
                            shape = ArchidektCardShape,
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .width(142.dp)
                                .clickable { onOpenCard(card) },
                        ) {
                            Column(modifier = Modifier.padding(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                CardThumbnail(
                                    imageUrl = card.imageUriNormal ?: card.imageUriSmall,
                                    contentDescription = card.name,
                                    cornerRadius = 8.dp,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                    modifier = Modifier.padding(horizontal = 2.dp),
                                ) {
                                    RarityBadge(rarity = card.rarity, compact = true)
                                    Text(
                                        text = card.name,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Medium,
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

        // 5. I Tuoi Mazzi Recenti
        if (deckSummaries.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Outlined.Style, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                        Text(
                            text = t("I Tuoi Mazzi Recenti", "Your Recent Decks"),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    TextButton(onClick = onNavigateToDecks) {
                        Text(t("Tutti", "See all"))
                    }
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(deckSummaries.take(5), key = { it.deck.id }) { summary ->
                        val totalCards = summary.mainCardCount + summary.commanderCount
                        Surface(
                            shape = ArchidektCardShape,
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(
                                1.dp,
                                if (summary.errorCount > 0) ext.bannedFg.copy(alpha = 0.55f) else MaterialTheme.colorScheme.outlineVariant,
                            ),
                            modifier = Modifier
                                .width(220.dp)
                                .height(86.dp)
                                .clickable { onOpenDeck(summary.deck.id) },
                        ) {
                            Box(modifier = Modifier.fillMaxSize()) {
                                ArtCropBackdrop(
                                    artCropUrl = summary.coverArtCropUri,
                                    fallbackUrl = summary.coverImageUri,
                                    contentDescription = summary.deck.name,
                                    modifier = Modifier.matchParentSize(),
                                )
                                Column(
                                    verticalArrangement = Arrangement.Center,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                ) {
                                    Text(
                                        text = summary.deck.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = "${summary.deck.format.displayName} · $totalCards",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White.copy(alpha = 0.85f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    if (summary.errorCount > 0) {
                                        Surface(
                                            shape = ArchidektControlShape,
                                            color = ext.bannedBg.copy(alpha = 0.92f),
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(3.dp),
                                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.5.dp),
                                            ) {
                                                Icon(Icons.Outlined.ErrorOutline, contentDescription = null, tint = ext.bannedFg, modifier = Modifier.size(12.dp))
                                                Text(
                                                    text = t("${summary.errorCount} avvisi", "${summary.errorCount} issues"),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = ext.bannedFg,
                                                    fontWeight = FontWeight.SemiBold,
                                                )
                                            }
                                        }
                                    }
                                }
                                ProportionalColorBar(
                                    colorIdentityMask = summary.deck.colorIdentityMask,
                                    height = 6.dp,
                                    modifier = Modifier.align(Alignment.BottomCenter),
                                )
                            }
                        }
                    }
                }
            }
        }

        // 6. Riepilogo Rapido (senza cifre di prezzo)
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            HomeSummaryTile(
                icon = Icons.Outlined.CollectionsBookmark,
                label = t("Collezione", "Collection"),
                value = t(
                    "${collectionOverview.totalCards} carte · ${collectionOverview.binders.size} raccoglitori",
                    "${collectionOverview.totalCards} cards · ${collectionOverview.binders.size} binders",
                ),
                onClick = onNavigateToCollection,
                modifier = Modifier.weight(1f),
            )
            HomeSummaryTile(
                icon = Icons.Outlined.Style,
                label = t("Mazzi", "Decks"),
                value = t("${deckSummaries.size} salvati", "${deckSummaries.size} saved"),
                onClick = onNavigateToDecks,
                modifier = Modifier.weight(1f),
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
    }
    }
}

@Composable
private fun HomeSummaryTile(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    value: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = ArchidektCardShape,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier.clickable(onClick = onClick),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(14.dp),
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(38.dp)
                    .clip(ArchidektControlShape)
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)),
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp),
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(label, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Text(
                    value,
                    style = MaterialTheme.typography.labelMedium,
                    color = MtgTheme.extendedColors.metricHighlight,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
