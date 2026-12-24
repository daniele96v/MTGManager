package com.mtgmanager.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.RotateLeft
import androidx.compose.material.icons.automirrored.outlined.Undo
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AddBox
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Casino
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Favorite
import androidx.compose.material.icons.outlined.Flip
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Shuffle
import androidx.compose.material.icons.outlined.SkipNext
import androidx.compose.material.icons.outlined.Style
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.ZoomIn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil3.compose.AsyncImage
import com.mtgmanager.core.model.DeckCardView
import com.mtgmanager.core.model.MtgFormat
import com.mtgmanager.core.model.PlayCardInstance
import com.mtgmanager.core.model.PlayZone
import com.mtgmanager.core.model.PlaytestEngine
import com.mtgmanager.core.ui.components.MTG_CARD_ASPECT_RATIO
import com.mtgmanager.core.ui.i18n.t

/**
 * Full-screen Cockatrice-style sandbox playtest simulator dialog.
 * No rules engine is enforced — provides a two-lane battlefield, hand dock,
 * zone viewers, London mulligan, scry/mill, counters, custom tokens, dice/coin, and undo.
 */
@OptIn(ExperimentalLayoutApi::class, ExperimentalFoundationApi::class)
@Composable
fun DeckPlaytestDialog(
    deckName: String,
    format: MtgFormat,
    cards: List<DeckCardView>,
    onDismiss: () -> Unit,
) {
    var state by remember(deckName, format) { mutableStateOf(PlaytestEngine.newGame(cards, format)) }
    var viewingZone by remember { mutableStateOf<PlayZone?>(null) }
    var scryCount by remember { mutableStateOf<Int?>(null) }
    var showCreateTokenDialog by remember { mutableStateOf(false) }
    var showRestartConfirm by remember { mutableStateOf(false) }
    var previewCard by remember { mutableStateOf<PlayCardInstance?>(null) }
    var showDiceMenu by remember { mutableStateOf(false) }
    var showLibraryMenu by remember { mutableStateOf(false) }
    var showLifeControls by remember { mutableStateOf(false) }

    val permanents = state.cardsIn(PlayZone.BATTLEFIELD_PERMANENTS)
    val lands = state.cardsIn(PlayZone.BATTLEFIELD_LANDS)
    val hand = state.cardsIn(PlayZone.HAND)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background,
        ) {
            Column(
                modifier = Modifier.fillMaxSize(),
            ) {
                // ── Top Control Bar ──────────────────────────────────────────
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    tonalElevation = 2.dp,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                    ) {
                        Text(
                            text = deckName,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.widthIn(max = 180.dp),
                        )

                        // Turn indicator pill
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                        ) {
                            Text(
                                text = t("Turno ${state.turn}", "Turn ${state.turn}"),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            )
                        }

                        // Next Turn primary action
                        Button(
                            onClick = { state = PlaytestEngine.nextTurn(state) },
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            modifier = Modifier.height(34.dp),
                        ) {
                            Icon(Icons.Outlined.SkipNext, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(t("Prossimo Turno", "Next Turn"), style = MaterialTheme.typography.labelMedium)
                        }

                        // Untap All
                        OutlinedButton(
                            onClick = { state = PlaytestEngine.untapAll(state) },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            modifier = Modifier.height(34.dp),
                        ) {
                            Icon(Icons.AutoMirrored.Outlined.RotateLeft, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(t("Stappa", "Untap"), style = MaterialTheme.typography.labelMedium)
                        }

                        // Life counter pill with inline - / +
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 2.dp),
                            ) {
                                IconButton(
                                    onClick = { state = PlaytestEngine.adjustLife(state, -1) },
                                    modifier = Modifier.size(28.dp),
                                ) {
                                    Icon(Icons.Outlined.Remove, contentDescription = t("Vita -1", "Life -1"), modifier = Modifier.size(15.dp))
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .clickable { showLifeControls = true }
                                        .padding(horizontal = 6.dp, vertical = 4.dp),
                                ) {
                                    Icon(
                                        Icons.Outlined.Favorite,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(14.dp),
                                    )
                                    Text(
                                        text = "${state.life}",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                    )
                                    if (state.poison > 0) {
                                        Text(
                                            text = "☠${state.poison}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.tertiary,
                                            fontWeight = FontWeight.SemiBold,
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = { state = PlaytestEngine.adjustLife(state, 1) },
                                    modifier = Modifier.size(28.dp),
                                ) {
                                    Icon(Icons.Outlined.Add, contentDescription = t("Vita +1", "Life +1"), modifier = Modifier.size(15.dp))
                                }
                            }
                        }

                        // + Token
                        OutlinedButton(
                            onClick = { showCreateTokenDialog = true },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            modifier = Modifier.height(34.dp),
                        ) {
                            Icon(Icons.Outlined.AddBox, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(t("+ Token", "+ Token"), style = MaterialTheme.typography.labelMedium)
                        }

                        // Dice / Coin
                        Box {
                            OutlinedButton(
                                onClick = { showDiceMenu = true },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                modifier = Modifier.height(34.dp),
                            ) {
                                Icon(Icons.Outlined.Casino, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = state.lastRollLabel ?: t("Dado", "Dice"),
                                    style = MaterialTheme.typography.labelMedium,
                                )
                            }
                            DropdownMenu(
                                expanded = showDiceMenu,
                                onDismissRequest = { showDiceMenu = false },
                            ) {
                                DropdownMenuItem(
                                    text = { Text(t("Lancia d20", "Roll d20")) },
                                    onClick = {
                                        state = PlaytestEngine.rollDie(state, 20)
                                        showDiceMenu = false
                                    },
                                )
                                DropdownMenuItem(
                                    text = { Text(t("Lancia d6", "Roll d6")) },
                                    onClick = {
                                        state = PlaytestEngine.rollDie(state, 6)
                                        showDiceMenu = false
                                    },
                                )
                                DropdownMenuItem(
                                    text = { Text(t("Lancia moneta", "Flip coin")) },
                                    onClick = {
                                        state = PlaytestEngine.flipCoin(state)
                                        showDiceMenu = false
                                    },
                                )
                            }
                        }

                        // Undo
                        IconButton(
                            enabled = state.canUndo,
                            onClick = { state = PlaytestEngine.undo(state) },
                            modifier = Modifier.size(34.dp),
                        ) {
                            Icon(
                                Icons.AutoMirrored.Outlined.Undo,
                                contentDescription = t("Annulla", "Undo"),
                                modifier = Modifier.size(18.dp),
                            )
                        }

                        // Restart game
                        IconButton(
                            onClick = { showRestartConfirm = true },
                            modifier = Modifier.size(34.dp),
                        ) {
                            Icon(
                                Icons.Outlined.Refresh,
                                contentDescription = t("Nuova partita", "Restart game"),
                                modifier = Modifier.size(18.dp),
                            )
                        }

                        // Close
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.size(34.dp),
                        ) {
                            Icon(
                                Icons.Outlined.Close,
                                contentDescription = t("Chiudi", "Close"),
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }

                // ── London Mulligan Banner ───────────────────────────────────
                if (state.pendingBottomCount > 0) {
                    Surface(
                        color = MaterialTheme.colorScheme.tertiaryContainer,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        ) {
                            Text(
                                text = t(
                                    "London Mulligan: tocca ${state.pendingBottomCount} carta/e in mano da mettere in fondo al grimorio.",
                                    "London Mulligan: tap ${state.pendingBottomCount} card(s) in hand to put on the bottom of your library.",
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onTertiaryContainer,
                                modifier = Modifier.weight(1f),
                            )
                            TextButton(
                                onClick = { state = PlaytestEngine.finishMulliganEarly(state) },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                            ) {
                                Text(t("Tieni tutte", "Keep all"), style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                } else if (state.turn == 1 && state.mulliganCount == 0 && permanents.isEmpty() && lands.isEmpty()) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                        ) {
                            Text(
                                text = t(
                                    "Mano iniziale pronta (${hand.size} carte). Tocca una carta in mano per giocarla.",
                                    "Opening hand ready (${hand.size} cards). Tap a card in hand to play it.",
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f),
                            )
                            TextButton(
                                onClick = { state = PlaytestEngine.mulliganLondon(state) },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                            ) {
                                Text("Mulligan", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }

                // ── Center Battlefield (2 ordered lanes) ─────────────────────
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    PlaytestBattlefieldLane(
                        title = t("Permanenti (${permanents.size})", "Permanents (${permanents.size})"),
                        emptyHint = t(
                            "Gioca creature, artefatti, incantesimi o crea token qui.",
                            "Play creatures, artifacts, enchantments, or create tokens here.",
                        ),
                        cards = permanents,
                        showCommanderOption = format.usesCommander || state.commandZoneCount > 0,
                        onToggleTap = { id -> state = PlaytestEngine.toggleTap(state, id) },
                        onAdjustCounters = { id, delta -> state = PlaytestEngine.adjustCounters(state, id, delta) },
                        onToggleFaceDown = { id -> state = PlaytestEngine.toggleFaceDown(state, id) },
                        onClone = { id -> state = PlaytestEngine.cloneCard(state, id) },
                        onMove = { id, zone, bottom -> state = PlaytestEngine.moveCard(state, id, zone, bottom) },
                        onPreview = { inst -> previewCard = inst },
                        modifier = Modifier.weight(1.25f).fillMaxWidth(),
                    )

                    PlaytestBattlefieldLane(
                        title = t("Terre (${lands.size})", "Lands (${lands.size})"),
                        emptyHint = t(
                            "Le terre giocate dalla mano finiscono automaticamente qui.",
                            "Lands played from hand automatically land here.",
                        ),
                        cards = lands,
                        showCommanderOption = format.usesCommander || state.commandZoneCount > 0,
                        onToggleTap = { id -> state = PlaytestEngine.toggleTap(state, id) },
                        onAdjustCounters = { id, delta -> state = PlaytestEngine.adjustCounters(state, id, delta) },
                        onToggleFaceDown = { id -> state = PlaytestEngine.toggleFaceDown(state, id) },
                        onClone = { id -> state = PlaytestEngine.cloneCard(state, id) },
                        onMove = { id, zone, bottom -> state = PlaytestEngine.moveCard(state, id, zone, bottom) },
                        onPreview = { inst -> previewCard = inst },
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                    )
                }

                // ── Bottom Dock (Zone strip + Hand) ──────────────────────────
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    tonalElevation = 3.dp,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        // Zone Pile Strip
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                        ) {
                            // Library pile: click = draw 1, menu button / long press = actions
                            Box {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.secondaryContainer,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    modifier = Modifier.combinedClickable(
                                        onClick = { state = PlaytestEngine.draw(state, 1) },
                                        onLongClick = { showLibraryMenu = true },
                                    ),
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(start = 10.dp, end = 2.dp, top = 4.dp, bottom = 4.dp),
                                    ) {
                                        Icon(
                                            Icons.Outlined.Layers,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                            modifier = Modifier.size(16.dp),
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = t("Grimorio (${state.libraryCount})", "Library (${state.libraryCount})"),
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        )
                                        IconButton(
                                            onClick = { showLibraryMenu = true },
                                            modifier = Modifier.size(26.dp),
                                        ) {
                                            Icon(
                                                Icons.Outlined.MoreVert,
                                                contentDescription = t("Azioni grimorio", "Library actions"),
                                                modifier = Modifier.size(16.dp),
                                            )
                                        }
                                    }
                                }
                                DropdownMenu(
                                    expanded = showLibraryMenu,
                                    onDismissRequest = { showLibraryMenu = false },
                                ) {
                                    DropdownMenuItem(
                                        text = { Text(t("Pesca 1", "Draw 1")) },
                                        leadingIcon = { Icon(Icons.Outlined.Style, contentDescription = null) },
                                        enabled = state.libraryCount > 0,
                                        onClick = {
                                            state = PlaytestEngine.draw(state, 1)
                                            showLibraryMenu = false
                                        },
                                    )
                                    DropdownMenuItem(
                                        text = { Text(t("Cerca / Guarda Grimorio", "Search / View Library")) },
                                        leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                                        onClick = {
                                            viewingZone = PlayZone.LIBRARY
                                            showLibraryMenu = false
                                        },
                                    )
                                    HorizontalDivider()
                                    DropdownMenuItem(
                                        text = { Text(t("Profetizza 1 (Scry 1)", "Scry 1")) },
                                        enabled = state.libraryCount > 0,
                                        onClick = {
                                            scryCount = 1
                                            showLibraryMenu = false
                                        },
                                    )
                                    DropdownMenuItem(
                                        text = { Text(t("Profetizza 2 (Scry 2)", "Scry 2")) },
                                        enabled = state.libraryCount > 0,
                                        onClick = {
                                            scryCount = 2
                                            showLibraryMenu = false
                                        },
                                    )
                                    DropdownMenuItem(
                                        text = { Text(t("Profetizza 3 (Scry 3)", "Scry 3")) },
                                        enabled = state.libraryCount > 0,
                                        onClick = {
                                            scryCount = 3
                                            showLibraryMenu = false
                                        },
                                    )
                                    HorizontalDivider()
                                    DropdownMenuItem(
                                        text = { Text(t("Macina 1 (Mill 1)", "Mill 1")) },
                                        enabled = state.libraryCount > 0,
                                        onClick = {
                                            state = PlaytestEngine.mill(state, 1)
                                            showLibraryMenu = false
                                        },
                                    )
                                    DropdownMenuItem(
                                        text = { Text(t("Macina 3 (Mill 3)", "Mill 3")) },
                                        enabled = state.libraryCount > 0,
                                        onClick = {
                                            state = PlaytestEngine.mill(state, 3)
                                            showLibraryMenu = false
                                        },
                                    )
                                    HorizontalDivider()
                                    DropdownMenuItem(
                                        text = { Text(t("Mescola", "Shuffle")) },
                                        leadingIcon = { Icon(Icons.Outlined.Shuffle, contentDescription = null) },
                                        enabled = state.libraryCount > 1,
                                        onClick = {
                                            state = PlaytestEngine.shuffleLibrary(state)
                                            showLibraryMenu = false
                                        },
                                    )
                                    DropdownMenuItem(
                                        text = { Text(t("Mulligan (London)", "Mulligan (London)")) },
                                        enabled = state.mulliganCount < 6,
                                        onClick = {
                                            state = PlaytestEngine.mulliganLondon(state)
                                            showLibraryMenu = false
                                        },
                                    )
                                }
                            }

                            // Graveyard
                            PlaytestZoneChip(
                                label = t("Cimitero (${state.graveyardCount})", "Graveyard (${state.graveyardCount})"),
                                onClick = { viewingZone = PlayZone.GRAVEYARD },
                            )

                            // Exile
                            PlaytestZoneChip(
                                label = t("Esilio (${state.exileCount})", "Exile (${state.exileCount})"),
                                onClick = { viewingZone = PlayZone.EXILE },
                            )

                            // Command Zone
                            if (format.usesCommander || state.commandZoneCount > 0) {
                                PlaytestZoneChip(
                                    label = t("Comando (${state.commandZoneCount})", "Command (${state.commandZoneCount})"),
                                    highlighted = state.commandZoneCount > 0,
                                    onClick = { viewingZone = PlayZone.COMMAND_ZONE },
                                )
                            }

                            // Sideboard / Companion
                            if (state.sideboardCount > 0) {
                                PlaytestZoneChip(
                                    label = t("Sideboard (${state.sideboardCount})", "Sideboard (${state.sideboardCount})"),
                                    onClick = { viewingZone = PlayZone.SIDEBOARD },
                                )
                            }

                            // Random Discard
                            if (hand.isNotEmpty()) {
                                OutlinedButton(
                                    onClick = { state = PlaytestEngine.discardRandom(state) },
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                    modifier = Modifier.height(32.dp),
                                ) {
                                    Icon(Icons.Outlined.DeleteOutline, contentDescription = null, modifier = Modifier.size(14.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(t("Scarta a caso", "Discard random"), style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }

                        // Hand label + horizontal card strip
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = t("Mano (${hand.size})", "Hand (${hand.size})"),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }

                        if (hand.isEmpty()) {
                            Box(
                                contentAlignment = Alignment.CenterStart,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(72.dp),
                            ) {
                                Text(
                                    text = t("Mano vuota. Tocca Grimorio per pescare.", "Empty hand. Tap Library to draw."),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        } else {
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                contentPadding = PaddingValues(vertical = 2.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                items(hand, key = { it.instanceId }) { instance ->
                                    PlaytestHandCardTile(
                                        instance = instance,
                                        isMulliganBottomMode = state.pendingBottomCount > 0,
                                        onMulliganBottom = {
                                            state = PlaytestEngine.putHandCardOnBottomForMulligan(state, instance.instanceId)
                                        },
                                        onPlay = { faceDown, castToGraveyard ->
                                            state = PlaytestEngine.playFromHand(
                                                state = state,
                                                instanceId = instance.instanceId,
                                                faceDown = faceDown,
                                                castToGraveyard = castToGraveyard,
                                            )
                                        },
                                        onMove = { zone, bottom ->
                                            state = PlaytestEngine.moveCard(state, instance.instanceId, zone, bottom)
                                        },
                                        onPreview = { previewCard = instance },
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // ── Sub-Dialogs ──────────────────────────────────────────────────────────

    viewingZone?.let { zone ->
        PlaytestZoneViewerDialog(
            zone = zone,
            cards = state.cardsIn(zone),
            showCommanderOption = format.usesCommander || state.commandZoneCount > 0,
            onMove = { id, targetZone, bottom ->
                state = PlaytestEngine.moveCard(state, id, targetZone, bottom)
            },
            onShuffleLibrary = { state = PlaytestEngine.shuffleLibrary(state) },
            onPreview = { inst -> previewCard = inst },
            onDismiss = { viewingZone = null },
        )
    }

    scryCount?.let { count ->
        val topCards = remember(count, state.cards) { PlaytestEngine.peekTopLibrary(state, count) }
        PlaytestScryDialog(
            cards = topCards,
            onConfirm = { keepTop, putBottom ->
                state = PlaytestEngine.applyScry(state, keepTop, putBottom)
                scryCount = null
            },
            onDismiss = { scryCount = null },
        )
    }

    if (showCreateTokenDialog) {
        PlaytestCreateTokenDialog(
            onCreate = { name, stats ->
                state = PlaytestEngine.createToken(state, name, stats)
                showCreateTokenDialog = false
            },
            onDismiss = { showCreateTokenDialog = false },
        )
    }

    if (showLifeControls) {
        AlertDialog(
            onDismissRequest = { showLifeControls = false },
            title = { Text(t("Punti Vita & Veleno", "Life & Poison")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(t("Vita", "Life"), fontWeight = FontWeight.SemiBold)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            OutlinedButton(
                                onClick = { state = PlaytestEngine.adjustLife(state, -5) },
                                contentPadding = PaddingValues(horizontal = 8.dp),
                            ) { Text("-5") }
                            Text("${state.life}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            OutlinedButton(
                                onClick = { state = PlaytestEngine.adjustLife(state, 5) },
                                contentPadding = PaddingValues(horizontal = 8.dp),
                            ) { Text("+5") }
                        }
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(t("Segnalini Veleno", "Poison Counters"), fontWeight = FontWeight.SemiBold)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            OutlinedButton(
                                onClick = { state = PlaytestEngine.adjustPoison(state, -1) },
                                contentPadding = PaddingValues(horizontal = 10.dp),
                            ) { Text("-1") }
                            Text("${state.poison}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            OutlinedButton(
                                onClick = { state = PlaytestEngine.adjustPoison(state, 1) },
                                contentPadding = PaddingValues(horizontal = 10.dp),
                            ) { Text("+1") }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showLifeControls = false }) {
                    Text(t("Chiudi", "Close"))
                }
            },
        )
    }

    if (showRestartConfirm) {
        AlertDialog(
            onDismissRequest = { showRestartConfirm = false },
            title = { Text(t("Riavviare la partita?", "Restart game?")) },
            text = {
                Text(
                    t(
                        "Tutte le carte verranno rimescolate nel grimorio e pescherai una nuova mano da 7.",
                        "All cards will be shuffled back into the library and you will draw a new opening hand of 7.",
                    ),
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        state = PlaytestEngine.newGame(cards, format)
                        showRestartConfirm = false
                    },
                ) {
                    Text(t("Riavvia", "Restart"))
                }
            },
            dismissButton = {
                TextButton(onClick = { showRestartConfirm = false }) {
                    Text(t("Annulla", "Cancel"))
                }
            },
        )
    }

    previewCard?.let { inst ->
        PlaytestCardPreviewDialog(
            instance = inst,
            onDismiss = { previewCard = null },
        )
    }
}

@Composable
private fun PlaytestZoneChip(
    label: String,
    highlighted: Boolean = false,
    onClick: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (highlighted) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(
            1.dp,
            if (highlighted) MaterialTheme.colorScheme.primary.copy(alpha = 0.5f) else MaterialTheme.colorScheme.outlineVariant,
        ),
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Medium,
            color = if (highlighted) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
        )
    }
}

@Composable
private fun PlaytestBattlefieldLane(
    title: String,
    emptyHint: String,
    cards: List<PlayCardInstance>,
    showCommanderOption: Boolean,
    onToggleTap: (Int) -> Unit,
    onAdjustCounters: (Int, Int) -> Unit,
    onToggleFaceDown: (Int) -> Unit,
    onClone: (Int) -> Unit,
    onMove: (Int, PlayZone, Boolean) -> Unit,
    onPreview: (PlayCardInstance) -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            if (cards.isEmpty()) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                ) {
                    Text(
                        text = emptyHint,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
                        textAlign = TextAlign.Center,
                    )
                }
            } else {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 4.dp),
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                ) {
                    items(cards, key = { it.instanceId }) { instance ->
                        PlaytestBattlefieldCardTile(
                            instance = instance,
                            showCommanderOption = showCommanderOption,
                            onToggleTap = { onToggleTap(instance.instanceId) },
                            onAdjustCounters = { delta -> onAdjustCounters(instance.instanceId, delta) },
                            onToggleFaceDown = { onToggleFaceDown(instance.instanceId) },
                            onClone = { onClone(instance.instanceId) },
                            onMove = { zone, bottom -> onMove(instance.instanceId, zone, bottom) },
                            onPreview = { onPreview(instance) },
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun PlaytestBattlefieldCardTile(
    instance: PlayCardInstance,
    showCommanderOption: Boolean,
    onToggleTap: () -> Unit,
    onAdjustCounters: (Int) -> Unit,
    onToggleFaceDown: () -> Unit,
    onClone: () -> Unit,
    onMove: (PlayZone, Boolean) -> Unit,
    onPreview: () -> Unit,
) {
    var menuExpanded by remember { mutableStateOf(false) }
    val rotation by animateFloatAsState(
        targetValue = if (instance.isTapped) 90f else 0f,
        animationSpec = tween(durationMillis = 180),
        label = "playtest_card_tap",
    )

    val containerWidth = if (instance.isTapped) 128.dp else 94.dp

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .width(containerWidth)
            .height(132.dp),
    ) {
        Box(
            modifier = Modifier
                .width(92.dp)
                .aspectRatio(MTG_CARD_ASPECT_RATIO)
                .graphicsLayer { rotationZ = rotation }
                .clip(RoundedCornerShape(8.dp))
                .combinedClickable(
                    onClick = onToggleTap,
                    onLongClick = { menuExpanded = true },
                ),
        ) {
            PlaytestCardArtSurface(instance = instance, modifier = Modifier.fillMaxSize())
        }

        // Counters badge
        if (instance.counters != 0) {
            Surface(
                shape = CircleShape,
                color = if (instance.counters > 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(4.dp),
            ) {
                Text(
                    text = if (instance.counters > 0) "+${instance.counters}" else "${instance.counters}",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (instance.counters > 0) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onError,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                )
            }
        }

        // Corner menu button (desktop & quick touch access)
        Surface(
            shape = CircleShape,
            color = Color.Black.copy(alpha = 0.62f),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(4.dp)
                .size(24.dp)
                .clip(CircleShape)
                .clickable { menuExpanded = true },
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    Icons.Outlined.MoreVert,
                    contentDescription = t("Azioni carta", "Card actions"),
                    tint = Color.White,
                    modifier = Modifier.size(14.dp),
                )
            }
        }

        DropdownMenu(
            expanded = menuExpanded,
            onDismissRequest = { menuExpanded = false },
        ) {
            if (!instance.isToken && !instance.isFaceDown) {
                DropdownMenuItem(
                    text = { Text(t("Ispeziona", "Inspect")) },
                    leadingIcon = { Icon(Icons.Outlined.ZoomIn, contentDescription = null) },
                    onClick = {
                        menuExpanded = false
                        onPreview()
                    },
                )
            }
            DropdownMenuItem(
                text = { Text(if (instance.isTapped) t("Stappa", "Untap") else t("Tappa", "Tap")) },
                leadingIcon = { Icon(Icons.AutoMirrored.Outlined.RotateLeft, contentDescription = null) },
                onClick = {
                    menuExpanded = false
                    onToggleTap()
                },
            )
            DropdownMenuItem(
                text = { Text(t("Segnalino +1", "Counter +1")) },
                leadingIcon = { Icon(Icons.Outlined.Add, contentDescription = null) },
                onClick = {
                    menuExpanded = false
                    onAdjustCounters(1)
                },
            )
            DropdownMenuItem(
                text = { Text(t("Segnalino -1", "Counter -1")) },
                leadingIcon = { Icon(Icons.Outlined.Remove, contentDescription = null) },
                onClick = {
                    menuExpanded = false
                    onAdjustCounters(-1)
                },
            )
            DropdownMenuItem(
                text = { Text(if (instance.isFaceDown) t("Scopri carta", "Turn face up") else t("Metti coperta", "Turn face down")) },
                leadingIcon = { Icon(Icons.Outlined.Flip, contentDescription = null) },
                onClick = {
                    menuExpanded = false
                    onToggleFaceDown()
                },
            )
            DropdownMenuItem(
                text = { Text(t("Clona / Copia", "Clone / Copy")) },
                leadingIcon = { Icon(Icons.Outlined.ContentCopy, contentDescription = null) },
                onClick = {
                    menuExpanded = false
                    onClone()
                },
            )
            HorizontalDivider()
            DropdownMenuItem(
                text = { Text(t("→ Mano", "→ Hand")) },
                onClick = {
                    menuExpanded = false
                    onMove(PlayZone.HAND, false)
                },
            )
            DropdownMenuItem(
                text = { Text(t("→ Cimitero", "→ Graveyard")) },
                onClick = {
                    menuExpanded = false
                    onMove(PlayZone.GRAVEYARD, false)
                },
            )
            DropdownMenuItem(
                text = { Text(t("→ Esilio", "→ Exile")) },
                onClick = {
                    menuExpanded = false
                    onMove(PlayZone.EXILE, false)
                },
            )
            DropdownMenuItem(
                text = { Text(t("→ Cima Grimorio", "→ Library Top")) },
                onClick = {
                    menuExpanded = false
                    onMove(PlayZone.LIBRARY, false)
                },
            )
            DropdownMenuItem(
                text = { Text(t("→ Fondo Grimorio", "→ Library Bottom")) },
                onClick = {
                    menuExpanded = false
                    onMove(PlayZone.LIBRARY, true)
                },
            )
            if (showCommanderOption || instance.isFromCommanderBoard) {
                DropdownMenuItem(
                    text = { Text(t("→ Zona Comando", "→ Command Zone")) },
                    onClick = {
                        menuExpanded = false
                        onMove(PlayZone.COMMAND_ZONE, false)
                    },
                )
            }
        }
    }
}

@Composable
private fun PlaytestHandCardTile(
    instance: PlayCardInstance,
    isMulliganBottomMode: Boolean,
    onMulliganBottom: () -> Unit,
    onPlay: (faceDown: Boolean, castToGraveyard: Boolean) -> Unit,
    onMove: (PlayZone, Boolean) -> Unit,
    onPreview: () -> Unit,
) {
    var menuExpanded by remember { mutableStateOf(false) }

    Box {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .width(88.dp)
                .clip(RoundedCornerShape(8.dp))
                .then(
                    if (isMulliganBottomMode) {
                        Modifier.border(2.dp, MaterialTheme.colorScheme.tertiary, RoundedCornerShape(8.dp))
                    } else {
                        Modifier
                    },
                )
                .clickable {
                    if (isMulliganBottomMode) {
                        onMulliganBottom()
                    } else {
                        menuExpanded = true
                    }
                },
        ) {
            PlaytestCardArtSurface(
                instance = instance,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(MTG_CARD_ASPECT_RATIO),
            )
        }

        DropdownMenu(
            expanded = menuExpanded,
            onDismissRequest = { menuExpanded = false },
        ) {
            if (instance.isInstantOrSorcery) {
                DropdownMenuItem(
                    text = { Text(t("Lancia → Cimitero", "Cast → Graveyard"), fontWeight = FontWeight.SemiBold) },
                    leadingIcon = { Icon(Icons.Outlined.AutoAwesome, contentDescription = null) },
                    onClick = {
                        menuExpanded = false
                        onPlay(false, true)
                    },
                )
                DropdownMenuItem(
                    text = { Text(t("Gioca sul campo", "Play to Battlefield")) },
                    leadingIcon = { Icon(Icons.Outlined.PlayArrow, contentDescription = null) },
                    onClick = {
                        menuExpanded = false
                        onPlay(false, false)
                    },
                )
            } else {
                DropdownMenuItem(
                    text = { Text(t("Gioca sul campo", "Play to Battlefield"), fontWeight = FontWeight.SemiBold) },
                    leadingIcon = { Icon(Icons.Outlined.PlayArrow, contentDescription = null) },
                    onClick = {
                        menuExpanded = false
                        onPlay(false, false)
                    },
                )
            }
            DropdownMenuItem(
                text = { Text(t("Gioca coperta", "Play face down")) },
                leadingIcon = { Icon(Icons.Outlined.Flip, contentDescription = null) },
                onClick = {
                    menuExpanded = false
                    onPlay(true, false)
                },
            )
            HorizontalDivider()
            DropdownMenuItem(
                text = { Text(t("Scarta (Cimitero)", "Discard (Graveyard)")) },
                onClick = {
                    menuExpanded = false
                    onMove(PlayZone.GRAVEYARD, false)
                },
            )
            DropdownMenuItem(
                text = { Text(t("Esilia", "Exile")) },
                onClick = {
                    menuExpanded = false
                    onMove(PlayZone.EXILE, false)
                },
            )
            DropdownMenuItem(
                text = { Text(t("Cima grimorio", "Library top")) },
                onClick = {
                    menuExpanded = false
                    onMove(PlayZone.LIBRARY, false)
                },
            )
            DropdownMenuItem(
                text = { Text(t("Fondo grimorio", "Library bottom")) },
                onClick = {
                    menuExpanded = false
                    onMove(PlayZone.LIBRARY, true)
                },
            )
            if (!instance.isToken) {
                HorizontalDivider()
                DropdownMenuItem(
                    text = { Text(t("Ispeziona", "Inspect")) },
                    leadingIcon = { Icon(Icons.Outlined.ZoomIn, contentDescription = null) },
                    onClick = {
                        menuExpanded = false
                        onPreview()
                    },
                )
            }
        }
    }
}

@Composable
private fun PlaytestCardArtSurface(
    instance: PlayCardInstance,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(7.dp)
    when {
        instance.isFaceDown -> {
            Surface(
                shape = shape,
                color = MaterialTheme.colorScheme.secondaryContainer,
                border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outline),
                modifier = modifier,
            ) {
                Column(
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.fillMaxSize().padding(6.dp),
                ) {
                    Icon(
                        Icons.Outlined.Layers,
                        contentDescription = t("Carta coperta", "Face-down card"),
                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.size(22.dp),
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = t("Coperta", "Face down"),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }

        instance.isToken && instance.card?.imageUriSmall.isNullOrBlank() && instance.card?.imageUriNormal.isNullOrBlank() -> {
            Surface(
                shape = shape,
                color = MaterialTheme.colorScheme.tertiaryContainer,
                border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.6f)),
                modifier = modifier,
            ) {
                Column(
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.fillMaxSize().padding(6.dp),
                ) {
                    Text(
                        text = t("TOKEN", "TOKEN"),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.7f),
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = instance.displayName,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center,
                    )
                    if (!instance.customTokenStats.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.12f),
                        ) {
                            Text(
                                text = instance.customTokenStats!!,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onTertiaryContainer,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            )
                        }
                    }
                }
            }
        }

        else -> {
            val imageUrl = instance.card?.imageUriNormal ?: instance.card?.imageUriSmall
            Box(
                contentAlignment = Alignment.Center,
                modifier = modifier
                    .clip(shape)
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f), shape),
            ) {
                if (!imageUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = imageUrl,
                        contentDescription = instance.displayName,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    Text(
                        text = instance.displayName,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Medium,
                        textAlign = TextAlign.Center,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(6.dp),
                    )
                }
                if (instance.isToken) {
                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = Color.Black.copy(alpha = 0.72f),
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(3.dp),
                    ) {
                        Text(
                            text = "TOKEN",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PlaytestZoneViewerDialog(
    zone: PlayZone,
    cards: List<PlayCardInstance>,
    showCommanderOption: Boolean,
    onMove: (Int, PlayZone, Boolean) -> Unit,
    onShuffleLibrary: () -> Unit,
    onPreview: (PlayCardInstance) -> Unit,
    onDismiss: () -> Unit,
) {
    var query by remember { mutableStateOf("") }
    val filtered = remember(cards, query) {
        val q = query.trim()
        if (q.isEmpty()) cards else cards.filter { it.displayName.contains(q, ignoreCase = true) }
    }
    val zoneTitle = when (zone) {
        PlayZone.LIBRARY -> t("Grimorio", "Library")
        PlayZone.GRAVEYARD -> t("Cimitero", "Graveyard")
        PlayZone.EXILE -> t("Esilio", "Exile")
        PlayZone.COMMAND_ZONE -> t("Zona Comando", "Command Zone")
        PlayZone.SIDEBOARD -> t("Sideboard / Compagno", "Sideboard / Companion")
        PlayZone.HAND -> t("Mano", "Hand")
        PlayZone.BATTLEFIELD_PERMANENTS -> t("Permanenti", "Permanents")
        PlayZone.BATTLEFIELD_LANDS -> t("Terre", "Lands")
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("$zoneTitle (${cards.size})")
                if (zone == PlayZone.LIBRARY && cards.size > 1) {
                    TextButton(onClick = onShuffleLibrary) {
                        Icon(Icons.Outlined.Shuffle, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(t("Mescola", "Shuffle"))
                    }
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text(t("Filtra per nome...", "Filter by name...")) },
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (filtered.isEmpty()) {
                    Text(
                        text = t("Nessuna carta in questa zona.", "No cards in this zone."),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 12.dp),
                    )
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.fillMaxWidth().weight(1f, fill = false),
                    ) {
                        items(filtered, key = { it.instanceId }) { inst ->
                            PlaytestZoneViewerRow(
                                instance = inst,
                                currentZone = zone,
                                showCommanderOption = showCommanderOption,
                                onMove = { target, bottom -> onMove(inst.instanceId, target, bottom) },
                                onPreview = { onPreview(inst) },
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(t("Chiudi", "Close"))
            }
        },
    )
}

@Composable
private fun PlaytestZoneViewerRow(
    instance: PlayCardInstance,
    currentZone: PlayZone,
    showCommanderOption: Boolean,
    onMove: (PlayZone, Boolean) -> Unit,
    onPreview: () -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }

    Surface(
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .clickable { expanded = true },
    ) {
        Box {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
            ) {
                PlaytestCardArtSurface(
                    instance = instance,
                    modifier = Modifier
                        .width(34.dp)
                        .aspectRatio(MTG_CARD_ASPECT_RATIO),
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = instance.displayName,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    instance.card?.typeLine?.takeIf { it.isNotBlank() }?.let { typeLine ->
                        Text(
                            text = typeLine,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                if (!instance.isToken) {
                    IconButton(
                        onClick = onPreview,
                        modifier = Modifier.size(30.dp),
                    ) {
                        Icon(Icons.Outlined.Visibility, contentDescription = t("Anteprima", "Preview"), modifier = Modifier.size(16.dp))
                    }
                }
            }

            DropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false },
            ) {
                val battlefieldTarget = if (instance.isLand) PlayZone.BATTLEFIELD_LANDS else PlayZone.BATTLEFIELD_PERMANENTS
                DropdownMenuItem(
                    text = { Text(t("→ Campo", "→ Battlefield")) },
                    onClick = {
                        expanded = false
                        onMove(battlefieldTarget, false)
                    },
                )
                if (currentZone != PlayZone.HAND) {
                    DropdownMenuItem(
                        text = { Text(t("→ Mano", "→ Hand")) },
                        onClick = {
                            expanded = false
                            onMove(PlayZone.HAND, false)
                        },
                    )
                }
                if (currentZone != PlayZone.GRAVEYARD) {
                    DropdownMenuItem(
                        text = { Text(t("→ Cimitero", "→ Graveyard")) },
                        onClick = {
                            expanded = false
                            onMove(PlayZone.GRAVEYARD, false)
                        },
                    )
                }
                if (currentZone != PlayZone.EXILE) {
                    DropdownMenuItem(
                        text = { Text(t("→ Esilio", "→ Exile")) },
                        onClick = {
                            expanded = false
                            onMove(PlayZone.EXILE, false)
                        },
                    )
                }
                DropdownMenuItem(
                    text = { Text(t("→ Cima Grimorio", "→ Library Top")) },
                    onClick = {
                        expanded = false
                        onMove(PlayZone.LIBRARY, false)
                    },
                )
                DropdownMenuItem(
                    text = { Text(t("→ Fondo Grimorio", "→ Library Bottom")) },
                    onClick = {
                        expanded = false
                        onMove(PlayZone.LIBRARY, true)
                    },
                )
                if ((showCommanderOption || instance.isFromCommanderBoard) && currentZone != PlayZone.COMMAND_ZONE) {
                    DropdownMenuItem(
                        text = { Text(t("→ Zona Comando", "→ Command Zone")) },
                        onClick = {
                            expanded = false
                            onMove(PlayZone.COMMAND_ZONE, false)
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun PlaytestScryDialog(
    cards: List<PlayCardInstance>,
    onConfirm: (keepOnTopIds: List<Int>, putOnBottomIds: List<Int>) -> Unit,
    onDismiss: () -> Unit,
) {
    // true = keep on top, false = put on bottom
    var decisions by remember(cards) { mutableStateOf(cards.associate { it.instanceId to true }) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(t("Profetizza (Scry ${cards.size})", "Scry ${cards.size}")) },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                cards.forEach { inst ->
                    val keepTop = decisions[inst.instanceId] ?: true
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(8.dp),
                        ) {
                            PlaytestCardArtSurface(
                                instance = inst,
                                modifier = Modifier
                                    .width(42.dp)
                                    .aspectRatio(MTG_CARD_ASPECT_RATIO),
                            )
                            Text(
                                text = inst.displayName,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            FilterChip(
                                selected = keepTop,
                                onClick = { decisions = decisions + (inst.instanceId to true) },
                                label = { Text(t("Cima", "Top"), style = MaterialTheme.typography.labelSmall) },
                                leadingIcon = { Icon(Icons.Outlined.ArrowUpward, contentDescription = null, modifier = Modifier.size(14.dp)) },
                            )
                            FilterChip(
                                selected = !keepTop,
                                onClick = { decisions = decisions + (inst.instanceId to false) },
                                label = { Text(t("Fondo", "Bottom"), style = MaterialTheme.typography.labelSmall) },
                                leadingIcon = { Icon(Icons.Outlined.ArrowDownward, contentDescription = null, modifier = Modifier.size(14.dp)) },
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val topIds = cards.filter { decisions[it.instanceId] ?: true }.map { it.instanceId }
                    val bottomIds = cards.filterNot { decisions[it.instanceId] ?: true }.map { it.instanceId }
                    onConfirm(topIds, bottomIds)
                },
            ) {
                Text(t("Conferma", "Confirm"))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(t("Annulla", "Cancel"))
            }
        },
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PlaytestCreateTokenDialog(
    onCreate: (name: String, stats: String?) -> Unit,
    onDismiss: () -> Unit,
) {
    var name by remember { mutableStateOf("") }
    var stats by remember { mutableStateOf("") }

    val presets = listOf(
        t("Soldato", "Soldier") to "1/1",
        "Zombie" to "2/2",
        t("Spirito", "Spirit") to "1/1",
        t("Tesoro", "Treasure") to "",
        t("Indizio", "Clue") to "",
        t("Cibo", "Food") to "",
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(t("Crea Token", "Create Token")) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    presets.forEach { (presetName, presetStats) ->
                        AssistChip(
                            onClick = { onCreate(presetName, presetStats.ifEmpty { null }) },
                            label = {
                                Text(
                                    if (presetStats.isNotEmpty()) "$presetStats $presetName" else presetName,
                                    style = MaterialTheme.typography.labelSmall,
                                )
                            },
                        )
                    }
                }
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(t("Nome token", "Token name")) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = stats,
                    onValueChange = { stats = it },
                    label = { Text(t("Forza/Costituzione (opz.)", "P/T (optional)")) },
                    placeholder = { Text("1/1") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(
                enabled = name.isNotBlank(),
                onClick = { onCreate(name, stats.ifBlank { null }) },
            ) {
                Text(t("Crea", "Create"))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(t("Annulla", "Cancel"))
            }
        },
    )
}

@Composable
private fun PlaytestCardPreviewDialog(
    instance: PlayCardInstance,
    onDismiss: () -> Unit,
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            modifier = Modifier.widthIn(max = 360.dp),
        ) {
            Column(
                modifier = Modifier
                    .padding(16.dp)
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                PlaytestCardArtSurface(
                    instance = instance,
                    modifier = Modifier
                        .fillMaxWidth(0.85f)
                        .aspectRatio(MTG_CARD_ASPECT_RATIO),
                )
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = instance.displayName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    instance.card?.manaCost?.takeIf { it.isNotBlank() }?.let { cost ->
                        Text(
                            text = cost,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    instance.card?.typeLine?.takeIf { it.isNotBlank() }?.let { typeLine ->
                        Text(
                            text = typeLine,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    instance.card?.oracleText?.takeIf { it.isNotBlank() }?.let { oracle ->
                        HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                        Text(
                            text = oracle,
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.align(Alignment.End),
                ) {
                    Text(t("Chiudi", "Close"))
                }
            }
        }
    }
}
