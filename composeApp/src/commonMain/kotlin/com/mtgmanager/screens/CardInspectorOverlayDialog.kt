package com.mtgmanager.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Flip
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material3.AssistChip
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.mtgmanager.core.model.CardCondition
import com.mtgmanager.core.model.CardFinish
import com.mtgmanager.core.model.CatalogCardDetail
import com.mtgmanager.core.model.CollectionEntryRecord
import com.mtgmanager.core.model.CommanderBracketKnowledge
import com.mtgmanager.core.model.Currency
import com.mtgmanager.core.model.DeckBoard
import com.mtgmanager.core.model.DeckCardOwnershipStatus
import com.mtgmanager.core.model.DeckCardRecord
import com.mtgmanager.core.model.DeckCardView
import com.mtgmanager.core.model.MoneyFormatter
import com.mtgmanager.core.model.PriceConverter
import com.mtgmanager.core.model.PriceMetric
import com.mtgmanager.core.model.PriceStore
import com.mtgmanager.core.ui.components.CardThumbnail
import com.mtgmanager.core.ui.components.CardZoomLightbox
import com.mtgmanager.core.ui.components.ColorIdentityRow
import com.mtgmanager.core.ui.components.DeckOwnershipStatusBadge
import com.mtgmanager.core.ui.components.FlippableCardArtwork
import com.mtgmanager.core.ui.components.LegalityBadge
import com.mtgmanager.core.ui.components.ManaCostRow
import com.mtgmanager.core.ui.i18n.currentAppLanguage
import com.mtgmanager.core.ui.i18n.t

/**
 * In-place overlay card inspector & printing/version selector opened directly over Decks or Collection
 * without navigating away from the current screen.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CardInspectorOverlayDialog(
    card: CatalogCardDetail?,
    isLoading: Boolean,
    deckCardEntry: DeckCardRecord?,
    deckCardView: DeckCardView? = null,
    onQuickAddDeckCardToCollection: (() -> Unit)? = null,
    isCurrentDeckCover: Boolean = false,
    onSetAsDeckCover: (() -> Unit)? = null,
    collectionEntry: CollectionEntryRecord?,
    activeStore: PriceStore,
    priceMetric: PriceMetric,
    displayCurrency: Currency,
    eurToUsdRate: Double,
    onSelectPrinting: (newScryfallId: String) -> Unit,
    onBrowseSet: (setCode: String) -> Unit,
    onBrowseArtist: (artistName: String) -> Unit = {},
    onCopyCardName: (String) -> Unit,
    onAdjustQuantity: (delta: Int) -> Unit,
    onAdjustDeckProxyQuantity: (delta: Int) -> Unit = {},
    onChangeDeckBoard: (DeckBoard) -> Unit,
    onUpdateCollectionEntry: (CollectionEntryRecord) -> Unit,
    hasPrevious: Boolean = false,
    hasNext: Boolean = false,
    positionLabel: String? = null,
    onNavigatePrevious: () -> Unit = {},
    onNavigateNext: () -> Unit = {},
    onDismiss: () -> Unit,
) {
    var faceIndex by remember(card?.scryfallId) { mutableStateOf(0) }
    var zoomUrl by remember(card?.scryfallId) { mutableStateOf<String?>(null) }
    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        runCatching { focusRequester.requestFocus() }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        BoxWithConstraints(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxSize()
                .focusRequester(focusRequester)
                .focusable()
                .onPreviewKeyEvent { event ->
                    if (zoomUrl == null && event.type == KeyEventType.KeyDown) {
                        when (event.key) {
                            Key.DirectionLeft -> if (hasPrevious) {
                                onNavigatePrevious()
                                true
                            } else {
                                false
                            }
                            Key.DirectionRight -> if (hasNext) {
                                onNavigateNext()
                                true
                            } else {
                                false
                            }
                            Key.Escape -> {
                                onDismiss()
                                true
                            }
                            else -> false
                        }
                    } else {
                        false
                    }
                },
        ) {
            val showSideArrows = positionLabel != null && maxWidth >= 780.dp
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .padding(horizontal = if (showSideArrows) 16.dp else 24.dp, vertical = 20.dp),
            ) {
                if (showSideArrows) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .size(44.dp)
                            .alpha(if (hasPrevious) 1f else 0.32f),
                    ) {
                        IconButton(
                            onClick = onNavigatePrevious,
                            enabled = hasPrevious,
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowLeft,
                                contentDescription = t("Carta precedente", "Previous card"),
                                modifier = Modifier.size(26.dp),
                            )
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .widthIn(max = 980.dp)
                        .fillMaxWidth(if (showSideArrows) 1f else 0.94f)
                        .heightIn(max = 760.dp),
                ) {
                    if (card == null) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.fillMaxWidth().padding(48.dp),
                        ) {
                            CircularProgressIndicator()
                        }
                    } else {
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
                val activeZoomUrl = if (faceIndex == 1 && hasDistinctBackImage) backImageUrl else frontImageUrl

                Column(modifier = Modifier.fillMaxSize()) {
                    // Overlay Top Bar
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 12.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            SelectionContainer(modifier = Modifier.weight(1f, fill = false)) {
                                Text(
                                    text = displayedName,
                                    style = MaterialTheme.typography.titleLarge,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            IconButton(
                                onClick = { onCopyCardName(displayedName) },
                                modifier = Modifier.size(30.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.ContentCopy,
                                    contentDescription = t("Copia nome carta", "Copy card name"),
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                            ColorIdentityRow(colorIdentityMask = card.colorIdentityMask, pipSize = 18.dp)
                        }
                        if (positionLabel != null) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.padding(end = 6.dp),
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
                                    if (isLoading) {
                                        CircularProgressIndicator(
                                            strokeWidth = 2.dp,
                                            modifier = Modifier.size(13.dp),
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
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.Outlined.Close, contentDescription = t("Chiudi", "Close"))
                        }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    // Responsive 2-column (Desktop) / 1-column (Mobile) body
                    BoxWithConstraints(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        val twoColumn = maxWidth >= 700.dp

                        val contextControlsCard: @Composable () -> Unit = {
                            if (deckCardEntry != null || collectionEntry != null) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Column(
                                        verticalArrangement = Arrangement.spacedBy(10.dp),
                                        modifier = Modifier.padding(12.dp),
                                    ) {
                                        val currentQty = deckCardEntry?.realQuantity ?: collectionEntry?.quantity
                                        if (currentQty != null) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                modifier = Modifier.fillMaxWidth(),
                                            ) {
                                                Text(
                                                    text = if (deckCardEntry != null) t("Copie reali nel mazzo", "Real copies in deck") else t("Copie nel raccoglitore", "Copies in binder"),
                                                    style = MaterialTheme.typography.labelLarge,
                                                )
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    IconButton(onClick = { onAdjustQuantity(-1) }, modifier = Modifier.size(32.dp)) {
                                                        Icon(Icons.Outlined.Remove, contentDescription = t("Rimuovi 1", "Remove 1"))
                                                    }
                                                    Text(
                                                        text = currentQty.toString(),
                                                        style = MaterialTheme.typography.titleMedium,
                                                        fontWeight = FontWeight.Bold,
                                                        modifier = Modifier.padding(horizontal = 8.dp),
                                                    )
                                                    IconButton(onClick = { onAdjustQuantity(+1) }, modifier = Modifier.size(32.dp)) {
                                                        Icon(Icons.Outlined.Add, contentDescription = t("Aggiungi 1", "Add 1"))
                                                    }
                                                }
                                            }
                                        }

                                        if (deckCardEntry != null) {
                                            if (deckCardView != null) {
                                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    modifier = Modifier.fillMaxWidth(),
                                                ) {
                                                    DeckOwnershipStatusBadge(status = deckCardView.ownershipStatus)
                                                    Text(
                                                        text = t(
                                                            "Possedute: ${deckCardView.ownedQuantity} · Nei mazzi: ${deckCardView.totalDemandAcrossDecks}",
                                                            "Owned: ${deckCardView.ownedQuantity} · In decks: ${deckCardView.totalDemandAcrossDecks}",
                                                        ),
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    )
                                                }
                                                if (deckCardView.sharedWithDecks.isNotEmpty()) {
                                                    Text(
                                                        text = t(
                                                            "Anche in: ${deckCardView.sharedWithDecks.joinToString(", ") { "${it.deckName} (${it.quantity}x)" }}",
                                                            "Also in: ${deckCardView.sharedWithDecks.joinToString(", ") { "${it.deckName} (${it.quantity}x)" }}",
                                                        ),
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    )
                                                }
                                                if (deckCardView.ownershipStatus != DeckCardOwnershipStatus.OWNED && onQuickAddDeckCardToCollection != null) {
                                                    FilledTonalButton(
                                                        onClick = onQuickAddDeckCardToCollection,
                                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                                        modifier = Modifier.fillMaxWidth(),
                                                    ) {
                                                        Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                                        Spacer(modifier = Modifier.size(6.dp))
                                                        Text(t("+1 in Collezione", "+1 to Collection"))
                                                    }
                                                }
                                            }
                                            if (onSetAsDeckCover != null) {
                                                androidx.compose.material3.OutlinedButton(
                                                    onClick = onSetAsDeckCover,
                                                    enabled = !isCurrentDeckCover,
                                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                                    modifier = Modifier.fillMaxWidth(),
                                                ) {
                                                    Icon(
                                                        imageVector = if (isCurrentDeckCover) Icons.Outlined.Check else Icons.Outlined.Add,
                                                        contentDescription = null,
                                                        modifier = Modifier.size(16.dp),
                                                    )
                                                    Spacer(modifier = Modifier.size(6.dp))
                                                    Text(
                                                        if (isCurrentDeckCover) {
                                                            t("Copertina del mazzo", "Current deck cover")
                                                        } else {
                                                            t("Usa come copertina del mazzo", "Use as deck cover")
                                                        },
                                                    )
                                                }
                                            }
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                modifier = Modifier.fillMaxWidth(),
                                            ) {
                                                Text(t("Copie Proxy (valore 0)", "Proxy Copies (0 value)"), style = MaterialTheme.typography.labelLarge)
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    IconButton(
                                                        onClick = { onAdjustDeckProxyQuantity(-1) },
                                                        enabled = deckCardEntry.effectiveProxyQuantity > 0,
                                                        modifier = Modifier.size(32.dp),
                                                    ) {
                                                        Icon(Icons.Outlined.Remove, contentDescription = t("Meno proxy", "Fewer proxies"))
                                                    }
                                                    Text(
                                                        text = deckCardEntry.effectiveProxyQuantity.toString(),
                                                        style = MaterialTheme.typography.titleMedium,
                                                        fontWeight = FontWeight.Bold,
                                                        modifier = Modifier.padding(horizontal = 8.dp),
                                                    )
                                                    IconButton(
                                                        onClick = { onAdjustDeckProxyQuantity(+1) },
                                                        modifier = Modifier.size(32.dp),
                                                    ) {
                                                        Icon(Icons.Outlined.Add, contentDescription = t("Più proxy", "More proxies"))
                                                    }
                                                }
                                            }
                                            Text(t("Sezione (Board)", "Board"), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                                DeckBoard.entries.forEach { b ->
                                                    FilterChip(
                                                        selected = deckCardEntry.board == b,
                                                        onClick = { onChangeDeckBoard(b) },
                                                        label = { Text(b.localizedLabel(currentAppLanguage())) },
                                                    )
                                                }
                                            }
                                        }

                                        if (collectionEntry != null) {
                                            FilterChip(
                                                selected = collectionEntry.isProxy,
                                                onClick = { onUpdateCollectionEntry(collectionEntry.copy(isProxy = !collectionEntry.isProxy)) },
                                                label = { Text(if (collectionEntry.isProxy) t("Proxy attiva (valore €0)", "Proxy active (0 value)") else t("Segna come Proxy", "Mark as Proxy")) },
                                            )
                                            Text(t("Finitura", "Finish"), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                CardFinish.entries.forEach { f ->
                                                    FilterChip(
                                                        selected = collectionEntry.finish == f,
                                                        onClick = { onUpdateCollectionEntry(collectionEntry.copy(finish = f)) },
                                                        label = { Text(f.label) },
                                                    )
                                                }
                                            }
                                            Text(t("Condizione", "Condition"), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                                CardCondition.entries.forEach { c ->
                                                    FilterChip(
                                                        selected = collectionEntry.condition == c,
                                                        onClick = { onUpdateCollectionEntry(collectionEntry.copy(condition = c)) },
                                                        label = { Text(c.code) },
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        val leftColumn: @Composable (Modifier) -> Unit = { mod ->
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = mod
                                    .verticalScroll(rememberScrollState())
                                    .padding(18.dp),
                            ) {
                                FlippableCardArtwork(
                                    frontImageUrl = frontImageUrl,
                                    backImageUrl = backImageUrl,
                                    isFlipped = faceIndex == 1 && hasDistinctBackImage,
                                    contentDescription = displayedName,
                                    onZoomClick = { if (!activeZoomUrl.isNullOrBlank()) zoomUrl = activeZoomUrl },
                                    modifier = Modifier.widthIn(max = 260.dp).fillMaxWidth(),
                                )

                                if (card.faces.size > 1) {
                                    FilledTonalButton(
                                        onClick = { faceIndex = (faceIndex + 1) % card.faces.size },
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                    ) {
                                        Icon(Icons.Outlined.Flip, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.size(6.dp))
                                        Text(if (faceIndex == 0) t("Gira carta", "Flip card") else t("Mostra fronte", "Show front"))
                                    }
                                }

                                if (CommanderBracketKnowledge.isGameChanger(card.name)) {
                                    GameChangerBadge(cardName = card.name)
                                }

                                contextControlsCard()
                            }
                        }

                        val rightColumn: @Composable (Modifier) -> Unit = { mod ->
                            Column(
                                verticalArrangement = Arrangement.spacedBy(16.dp),
                                modifier = mod
                                    .verticalScroll(rememberScrollState())
                                    .padding(18.dp),
                            ) {
                                // Oracle text & stats
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Column(
                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.padding(14.dp),
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            Text(
                                                text = "${card.setName} (${card.setCode})",
                                                style = MaterialTheme.typography.labelLarge,
                                                color = MaterialTheme.colorScheme.primary,
                                                textDecoration = TextDecoration.Underline,
                                                modifier = Modifier.clickable { onBrowseSet(card.setCode) },
                                            )
                                            Text(
                                                text = "· #${card.collectorNumber} · ${card.rarity.localizedLabel(currentAppLanguage())}",
                                                style = MaterialTheme.typography.labelLarge,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                        SelectionContainer {
                                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                                Text(
                                                    text = displayedType,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    color = MaterialTheme.colorScheme.primary,
                                                )
                                                if (displayedOracle.isNotBlank()) {
                                                    Text(text = displayedOracle, style = MaterialTheme.typography.bodyMedium)
                                                }
                                            }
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
                                            if (!card.artist.isNullOrBlank()) {
                                                val artistName = card.artist.orEmpty()
                                                AssistChip(
                                                    onClick = { onBrowseArtist(artistName) },
                                                    label = {
                                                        Text(
                                                            text = "Art: $artistName",
                                                            color = MaterialTheme.colorScheme.primary,
                                                            textDecoration = TextDecoration.Underline,
                                                        )
                                                    },
                                                )
                                            }
                                        }
                                    }
                                }

                                // Version / Printing Picker (updates the card in-place in Deck or Collection!)
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(
                                        text = t("Scegli Versione / Edizione (${card.reprints.size})", "Choose Version / Printing (${card.reprints.size})"),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                    Text(
                                        text = if (deckCardEntry != null) {
                                            t("Clicca un'edizione per sostituire subito la stampa e l'artwork in questo mazzo.", "Click a printing to immediately swap version and artwork in this deck.")
                                        } else {
                                            t("Clicca un'edizione per sostituire subito la stampa e l'artwork in questo raccoglitore.", "Click a printing to immediately swap version and artwork in this binder.")
                                        },
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )

                                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        card.reprints.take(30).forEach { printing ->
                                            val isCurrent = printing.scryfallId == card.scryfallId
                                            Surface(
                                                shape = RoundedCornerShape(10.dp),
                                                color = if (isCurrent) {
                                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
                                                } else {
                                                    MaterialTheme.colorScheme.surfaceContainerLow
                                                },
                                                border = BorderStroke(
                                                    width = if (isCurrent) 1.5.dp else 1.dp,
                                                    color = if (isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                                ),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clickable(enabled = !isCurrent) { onSelectPrinting(printing.scryfallId) },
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
                                                        modifier = Modifier.width(34.dp),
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
                                                        val details = buildList {
                                                            add("#${printing.collectorNumber}")
                                                            printing.releasedAt?.let(::add)
                                                            add(printing.rarity.localizedLabel(currentAppLanguage()))
                                                            if (printing.frameEffects.isNotEmpty()) {
                                                                add(printing.frameEffects.joinToString(", "))
                                                            }
                                                        }
                                                        Text(
                                                            text = details.joinToString(" · "),
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis,
                                                        )
                                                    }
                                                    Text(
                                                        text = MoneyFormatter.format(printing.primaryPrice, printing.priceCurrency),
                                                        style = MaterialTheme.typography.labelLarge,
                                                        fontWeight = FontWeight.Bold,
                                                        color = MaterialTheme.colorScheme.primary,
                                                    )
                                                    if (isCurrent) {
                                                        Icon(
                                                            imageVector = Icons.Outlined.Check,
                                                            contentDescription = t("Versione attiva", "Active version"),
                                                            tint = MaterialTheme.colorScheme.primary,
                                                            modifier = Modifier.size(18.dp),
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }

                                // Multi-Store Prices
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(t("Listini Multi-Negozio", "Multi-Store Prices"), style = MaterialTheme.typography.titleMedium)
                                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        PriceStore.entries.forEach { store ->
                                            val normalRec = card.prices.firstOrNull { it.provider == store && it.finish == CardFinish.NONFOIL }
                                            val foilRec = card.prices.firstOrNull { it.provider == store && it.finish == CardFinish.FOIL }
                                            val targetCurrency = if (store == PriceStore.CARDHOARDER) Currency.TIX else displayCurrency
                                            val normalConv = PriceConverter.convert(normalRec?.valueForMetric(priceMetric), normalRec?.currency ?: store.nativeCurrency, targetCurrency, eurToUsdRate)
                                            val foilConv = PriceConverter.convert(foilRec?.valueForMetric(priceMetric), foilRec?.currency ?: store.nativeCurrency, targetCurrency, eurToUsdRate)

                                            Surface(
                                                shape = RoundedCornerShape(10.dp),
                                                color = if (store == activeStore) {
                                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f)
                                                } else {
                                                    MaterialTheme.colorScheme.surfaceContainerLow
                                                },
                                                border = BorderStroke(
                                                    1.dp,
                                                    if (store == activeStore) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                                ),
                                            ) {
                                                Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                                                    Text(store.displayName, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                                    Text(
                                                        text = MoneyFormatter.format(normalConv.amount, normalConv.currency),
                                                        style = MaterialTheme.typography.titleSmall,
                                                        fontWeight = FontWeight.Bold,
                                                    )
                                                    foilConv.amount?.let { f ->
                                                        Text(
                                                            text = "Foil: ${MoneyFormatter.format(f, foilConv.currency)}",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }

                                // Legalities
                                if (card.legalities.isNotEmpty()) {
                                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text(t("Legalità Formati", "Format Legalities"), style = MaterialTheme.typography.titleMedium)
                                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                            card.legalities.forEach { (format, status) ->
                                                LegalityBadge(status = status, formatLabel = format.displayName)
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        if (twoColumn) {
                            Row(modifier = Modifier.fillMaxSize()) {
                                leftColumn(Modifier.weight(0.38f).fillMaxHeight())
                                VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                rightColumn(Modifier.weight(0.62f).fillMaxHeight())
                            }
                        } else {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .verticalScroll(rememberScrollState()),
                            ) {
                                // Compact single-scroll layout on phones
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                                ) {
                                    FlippableCardArtwork(
                                        frontImageUrl = frontImageUrl,
                                        backImageUrl = backImageUrl,
                                        isFlipped = faceIndex == 1 && hasDistinctBackImage,
                                        contentDescription = displayedName,
                                        onZoomClick = { if (!activeZoomUrl.isNullOrBlank()) zoomUrl = activeZoomUrl },
                                        modifier = Modifier.widthIn(max = 185.dp).fillMaxWidth(0.58f),
                                    )
                                    if (card.faces.size > 1) {
                                        FilledTonalButton(onClick = { faceIndex = (faceIndex + 1) % card.faces.size }) {
                                            Icon(Icons.Outlined.Flip, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.size(6.dp))
                                            Text(if (faceIndex == 0) t("Gira carta", "Flip card") else t("Mostra fronte", "Show front"))
                                        }
                                    }
                                    if (CommanderBracketKnowledge.isGameChanger(card.name)) {
                                        GameChangerBadge(cardName = card.name)
                                    }
                                    contextControlsCard()
                                }
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                // Show printings + oracle text inline
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(12.dp),
                                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                                ) {
                                    SelectionContainer {
                                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Text(displayedType, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                                            if (displayedOracle.isNotBlank()) Text(displayedOracle, style = MaterialTheme.typography.bodyMedium)
                                        }
                                    }
                                    Text(t("Scegli Versione (${card.reprints.size})", "Choose Printing (${card.reprints.size})"), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                                    card.reprints.take(20).forEach { printing ->
                                        val isCurrent = printing.scryfallId == card.scryfallId
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = if (isCurrent) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f) else MaterialTheme.colorScheme.surfaceContainerLow,
                                            border = BorderStroke(1.dp, if (isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable(enabled = !isCurrent) { onSelectPrinting(printing.scryfallId) },
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                modifier = Modifier.padding(8.dp),
                                            ) {
                                                CardThumbnail(imageUrl = printing.imageUriSmall, contentDescription = printing.setName, modifier = Modifier.width(30.dp))
                                                Text("${printing.setName} (${printing.setCode}) #${printing.collectorNumber}", modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                Text(MoneyFormatter.format(printing.primaryPrice, printing.priceCurrency), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
                }

                if (showSideArrows) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .size(44.dp)
                            .alpha(if (hasNext) 1f else 0.32f),
                    ) {
                        IconButton(
                            onClick = onNavigateNext,
                            enabled = hasNext,
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                                contentDescription = t("Carta successiva", "Next card"),
                                modifier = Modifier.size(26.dp),
                            )
                        }
                    }
                }
            }
        }
    }

    zoomUrl?.let { url ->
        CardZoomLightbox(
            imageUrl = url,
            cardName = card?.name.orEmpty(),
            onDismiss = { zoomUrl = null },
        )
    }
}
