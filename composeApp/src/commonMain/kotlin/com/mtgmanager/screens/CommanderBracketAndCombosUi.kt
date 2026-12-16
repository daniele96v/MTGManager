package com.mtgmanager.screens

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.mtgmanager.core.model.BracketCardCategory
import com.mtgmanager.core.model.CommanderBracket
import com.mtgmanager.core.model.CommanderBracketKnowledge
import com.mtgmanager.core.model.CommanderDeckAnalysis
import com.mtgmanager.core.model.DeckComboModel
import com.mtgmanager.core.model.MtgFormat
import com.mtgmanager.core.ui.components.CardThumbnail
import kotlin.math.roundToInt

private data class BracketPalette(
    val container: Color,
    val content: Color,
    val border: Color,
)

private fun bracketPalette(bracket: CommanderBracket): BracketPalette = when (bracket) {
    CommanderBracket.EXHIBITION -> BracketPalette(
        container = Color(0xFF153429),
        content = Color(0xFF6EE7B7),
        border = Color(0xFF285E4B),
    )

    CommanderBracket.BATTLECRUISER -> BracketPalette(
        container = Color(0xFF132F3D),
        content = Color(0xFF67E8F9),
        border = Color(0xFF25556B),
    )

    CommanderBracket.CLASH -> BracketPalette(
        container = Color(0xFF1B2B4B),
        content = Color(0xFF93C5FD),
        border = Color(0xFF324F87),
    )

    CommanderBracket.HIGH_POWER -> BracketPalette(
        container = Color(0xFF3E2912),
        content = Color(0xFFFCD34D),
        border = Color(0xFF6E4B1F),
    )

    CommanderBracket.UNLIMITED -> BracketPalette(
        container = Color(0xFF421825),
        content = Color(0xFFFDA4AF),
        border = Color(0xFF7A2D45),
    )
}

@Composable
fun CommanderBracketBadge(
    bracket: CommanderBracket,
    compact: Boolean = false,
    isLoading: Boolean = false,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val palette = bracketPalette(bracket)
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = palette.container,
        contentColor = palette.content,
        border = BorderStroke(1.dp, palette.border),
        modifier = modifier.then(
            if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier,
        ),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            modifier = Modifier.padding(
                horizontal = if (compact) 7.dp else 10.dp,
                vertical = if (compact) 2.dp else 4.dp,
            ),
        ) {
            Text(
                text = if (compact) bracket.shortBadge else bracket.labelIt,
                style = if (compact) MaterialTheme.typography.labelSmall else MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
            )
            if (isLoading) {
                CircularProgressIndicator(
                    strokeWidth = 1.5.dp,
                    color = palette.content,
                    modifier = Modifier.size(11.dp),
                )
            } else if (!compact && onClick != null) {
                Icon(
                    imageVector = Icons.Outlined.Info,
                    contentDescription = "Dettagli bracket",
                    tint = palette.content,
                    modifier = Modifier.size(13.dp),
                )
            }
        }
    }
}

@Composable
fun GameChangerBadge(
    cardName: String? = null,
    modifier: Modifier = Modifier,
) {
    val pillar = cardName?.let(CommanderBracketKnowledge::gameChangerPillar)
    val isFastMana = cardName?.let(CommanderBracketKnowledge::isPermanentFastMana) == true
    val badgeText = when {
        isFastMana -> "Game Changer · Fast Mana"
        pillar != null -> "Game Changer · ${pillar.shortTagIt}"
        else -> "Game Changer"
    }
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = if (isFastMana) Color(0xFF421825) else Color(0xFF3E2912),
        contentColor = if (isFastMana) Color(0xFFFDA4AF) else Color(0xFFFCD34D),
        border = BorderStroke(1.dp, if (isFastMana) Color(0xFF7A2D45) else Color(0xFF6E4B1F)),
        modifier = modifier,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
        ) {
            Icon(
                imageVector = Icons.Outlined.StarOutline,
                contentDescription = null,
                modifier = Modifier.size(13.dp),
            )
            Text(
                text = badgeText,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CommanderBracketBreakdownDialog(
    deckName: String,
    analysis: CommanderDeckAnalysis,
    isLoading: Boolean,
    onRefreshOnline: () -> Unit,
    onCopyCardName: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val palette = bracketPalette(analysis.calculatedBracket)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.onSurface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier
                .padding(horizontal = 20.dp, vertical = 20.dp)
                .widthIn(max = 680.dp)
                .fillMaxWidth(0.94f)
                .heightIn(max = 760.dp),
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Header
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Perché questo bracket?",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = deckName,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Outlined.Close, contentDescription = "Chiudi")
                    }
                }
                HorizontalDivider()

                // Scrollable Body
                Column(
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState())
                        .padding(18.dp),
                ) {
                    // Hero Bracket Card
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = palette.container,
                        contentColor = palette.content,
                        border = BorderStroke(1.dp, palette.border),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.padding(14.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    text = analysis.calculatedBracket.labelIt,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                )
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = Color.Black.copy(alpha = 0.25f),
                                ) {
                                    Text(
                                        text = "Durata attesa: ${analysis.calculatedBracket.turnExpectationIt}",
                                        style = MaterialTheme.typography.labelSmall,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    )
                                }
                            }
                            Text(
                                text = analysis.calculatedBracket.summaryIt,
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.content.copy(alpha = 0.92f),
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                val sourceLabel = if (analysis.isFromOnlineSpellbook) {
                                    "Regole WotC 14 Dic 2026 + Commander Spellbook"
                                } else {
                                    "Regole WotC 14 Dic 2026 (Stima Offline)"
                                }
                                Text(
                                    text = sourceLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.content.copy(alpha = 0.85f),
                                )
                                CommanderBracket.spellbookTagLabelIt(analysis.spellbookBracketTag)?.let { tag ->
                                    Text(
                                        text = "· Tag Spellbook: $tag",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.content.copy(alpha = 0.85f),
                                    )
                                }
                                analysis.formattedAverageSalt?.let { salt ->
                                    Text(
                                        text = "· Salt medio combo: $salt/4",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.content.copy(alpha = 0.85f),
                                    )
                                }
                            }
                        }
                    }

                    // ManaBox-style Minimum Bracket Notice
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.Top,
                            modifier = Modifier.padding(12.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Info,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = "Il bracket calcolato è solo un minimo (aggiornamento ufficiale WotC 14 Dic 2026): l'intento, la sinergia e la velocità del mazzo possono collocarlo in un bracket superiore (es. Bracket 4 High-Power o Bracket 5 Unlimited).",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    // Key reasons
                    if (analysis.reasonsIt.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "Fattori rilevati",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                            )
                            analysis.reasonsIt.forEach { reason ->
                                Text(
                                    text = "• $reason",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }
                    }

                    // Official Dec 14, 2026 categories + ManaBox breakdown + Banned
                    if (analysis.bannedCards.isNotEmpty()) {
                        BracketCategorySection(
                            category = BracketCardCategory.BANNED,
                            items = analysis.bannedCards,
                            accentColor = MaterialTheme.colorScheme.error,
                            onCopyItem = onCopyCardName,
                        )
                    }
                    BracketCategorySection(
                        category = BracketCardCategory.GAME_CHANGER,
                        items = analysis.gameChangers.map { name ->
                            val pillar = CommanderBracketKnowledge.gameChangerPillar(name)?.shortTagIt
                            if (pillar != null) "$name · $pillar" else name
                        },
                        accentColor = Color(0xFFFCD34D),
                        onCopyItem = { label -> onCopyCardName(label.substringBefore(" · ")) },
                    )
                    BracketCategorySection(
                        category = BracketCardCategory.PERMANENT_FAST_MANA,
                        items = analysis.permanentFastMana,
                        accentColor = Color(0xFFFDA4AF),
                        onCopyItem = onCopyCardName,
                    )
                    BracketCategorySection(
                        category = BracketCardCategory.MASS_LAND_DENIAL,
                        items = analysis.massLandDenial,
                        accentColor = Color(0xFFFDA4AF),
                        onCopyItem = onCopyCardName,
                    )
                    BracketCategorySection(
                        category = BracketCardCategory.EXTRA_TURNS,
                        items = analysis.extraTurns,
                        accentColor = Color(0xFF93C5FD),
                        onCopyItem = onCopyCardName,
                    )
                    BracketCategorySection(
                        category = BracketCardCategory.TWO_CARD_COMBO,
                        items = analysis.twoCardCombos.map { it.cardNames.joinToString(" + ") },
                        accentColor = Color(0xFFC4B5FD),
                        onCopyItem = onCopyCardName,
                    )
                    BracketCategorySection(
                        category = BracketCardCategory.NONLAND_TUTOR,
                        items = analysis.nonlandTutors,
                        accentColor = Color(0xFF67E8F9),
                        onCopyItem = onCopyCardName,
                    )

                    analysis.onlineError?.let { err ->
                        Text(
                            text = "Nota offline: $err",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                HorizontalDivider()
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                ) {
                    OutlinedButton(
                        enabled = !isLoading,
                        onClick = onRefreshOnline,
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(14.dp))
                        } else {
                            Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                        }
                        Spacer(modifier = Modifier.size(6.dp))
                        Text("Aggiorna da Spellbook")
                    }
                    Button(onClick = onDismiss) {
                        Text("Chiudi")
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BracketCategorySection(
    category: BracketCardCategory,
    items: List<String>,
    accentColor: Color,
    onCopyItem: (String) -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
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
                Text(
                    text = category.labelIt,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = if (items.isNotEmpty()) accentColor else MaterialTheme.colorScheme.onSurface,
                )
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                ) {
                    Text(
                        text = items.size.toString(),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                    )
                }
            }
            Text(
                text = category.subtitleIt,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (items.isEmpty()) {
                Text(
                    text = "Nessuna carta rilevata",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                )
            } else {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    items.forEach { cardLabel ->
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.clickable { onCopyItem(cardLabel) },
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                            ) {
                                Text(
                                    text = cardLabel,
                                    style = MaterialTheme.typography.labelMedium,
                                )
                                Icon(
                                    imageVector = Icons.Outlined.ContentCopy,
                                    contentDescription = "Copia",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(11.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DeckCombosTab(
    format: MtgFormat,
    analysis: CommanderDeckAnalysis?,
    isLoading: Boolean,
    onRefreshOnline: () -> Unit,
    onOpenBracketDetails: () -> Unit,
    onCopyCardName: (String) -> Unit,
) {
    var showAlmostIncluded by remember { mutableStateOf(false) }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        // 1. Summary & Bracket Header Card
        item(key = "combo-header") {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.padding(14.dp),
                ) {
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
                            Icon(
                                imageVector = Icons.Outlined.AutoAwesome,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp),
                            )
                            Text(
                                text = if (format.usesCommanderBrackets) "Bracket & Combo del Mazzo" else "Combo del Mazzo",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        FilledTonalButton(
                            enabled = !isLoading,
                            onClick = onRefreshOnline,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        ) {
                            if (isLoading) {
                                CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(14.dp))
                            } else {
                                Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(15.dp))
                            }
                            Spacer(modifier = Modifier.size(5.dp))
                            Text("Aggiorna")
                        }
                    }

                    if (analysis != null) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            if (format.usesCommanderBrackets) {
                                CommanderBracketBadge(
                                    bracket = analysis.calculatedBracket,
                                    compact = false,
                                    isLoading = isLoading,
                                    onClick = onOpenBracketDetails,
                                )
                            }
                            ComboMetricChip(
                                label = "Combo trovate",
                                value = analysis.includedCombos.size.toString(),
                            )
                            if (analysis.twoCardCombos.isNotEmpty()) {
                                ComboMetricChip(
                                    label = "2 Carte",
                                    value = analysis.twoCardCombos.size.toString(),
                                )
                            }
                            if (format.usesCommanderBrackets) {
                                ComboMetricChip(
                                    label = "Game Changers",
                                    value = analysis.gameChangers.size.toString(),
                                )
                                if (analysis.permanentFastMana.isNotEmpty()) {
                                    ComboMetricChip(
                                        label = "Fast Mana",
                                        value = analysis.permanentFastMana.size.toString(),
                                    )
                                }
                            }
                            analysis.formattedAverageSalt?.let { salt ->
                                ComboMetricChip(
                                    label = "Salt medio",
                                    value = "$salt/4",
                                )
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = when {
                                    isLoading -> "Interrogazione Commander Spellbook in corso…"
                                    analysis.isFromOnlineSpellbook -> "Dati live da Commander Spellbook + WotC"
                                    analysis.onlineError != null -> "Modalità offline (rilevate solo combo iconiche locali)"
                                    else -> "Analisi locale istantanea"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f),
                            )
                            if (format.usesCommanderBrackets) {
                                TextButton(
                                    onClick = onOpenBracketDetails,
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                ) {
                                    Text("Perché questo bracket?")
                                }
                            }
                        }
                    } else if (isLoading) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                            Text(
                                text = "Ricerca combo su Commander Spellbook…",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    } else {
                        Text(
                            text = "Aggiungi carte al mazzo per analizzare il Bracket e scoprire le combo presenti.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }

        // 2. Included Combos Section
        if (analysis != null) {
            if (analysis.includedCombos.isEmpty()) {
                item(key = "no-combos") {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.padding(18.dp),
                        ) {
                            Text(
                                text = "Nessuna combo completa rilevata",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                text = if (analysis.isFromOnlineSpellbook) {
                                    "Commander Spellbook non ha trovato combo complete tra le carte attualmente nel mazzo."
                                } else {
                                    "Nessuna combo iconica rilevata offline. Premi \"Aggiorna\" con connessione internet per controllare l'intero database Commander Spellbook."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            } else {
                item(key = "included-title") {
                    Text(
                        text = "Combo presenti nel mazzo (${analysis.includedCombos.size})",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }

                items(analysis.includedCombos, key = { "inc-${it.id}" }) { combo ->
                    ComboCardItem(
                        combo = combo,
                        onCopyCardName = onCopyCardName,
                    )
                }
            }

            // 3. Almost-Included Combos (missing 1 card)
            if (analysis.almostIncludedCombos.isNotEmpty()) {
                item(key = "almost-header") {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showAlmostIncluded = !showAlmostIncluded },
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Combo quasi complete — manca 1 carta (${analysis.almostIncludedCombos.size})",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                Text(
                                    text = "Potenziali upgrade suggeriti da Commander Spellbook",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Icon(
                                imageVector = if (showAlmostIncluded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                                contentDescription = null,
                            )
                        }
                    }
                }

                if (showAlmostIncluded) {
                    items(analysis.almostIncludedCombos, key = { "alm-${it.id}" }) { combo ->
                        ComboCardItem(
                            combo = combo,
                            onCopyCardName = onCopyCardName,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ComboMetricChip(label: String, value: String) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
        ) {
            Text(
                text = "$label:",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ComboCardItem(
    combo: DeckComboModel,
    onCopyCardName: (String) -> Unit,
) {
    var expanded by remember(combo.id) { mutableStateOf(false) }

    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = BorderStroke(
            width = 1.dp,
            color = if (combo.isAlmostIncluded) {
                MaterialTheme.colorScheme.outlineVariant
            } else if (combo.isTwoCard) {
                Color(0xFF6E4B1F)
            } else {
                MaterialTheme.colorScheme.outlineVariant
            },
        ),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(14.dp),
        ) {
            // Top badges: 2-Card, Bracket Tag, Mana Needed, Salt, EDHREC popularity
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                if (combo.isTwoCard) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = Color(0xFF3E2912),
                        contentColor = Color(0xFFFCD34D),
                    ) {
                        Text(
                            text = "2 Carte",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                        )
                    }
                } else {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                    ) {
                        Text(
                            text = "${combo.cardNames.size} Carte",
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                        )
                    }
                }

                CommanderBracket.fromSpellbookTag(combo.bracketTag)?.let { b ->
                    CommanderBracketBadge(bracket = b, compact = true)
                }

                if (combo.manaNeeded.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    ) {
                        Text(
                            text = "Mana: ${combo.manaNeeded}",
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                        )
                    }
                }

                combo.salt?.let { salt ->
                    val saltRounded = (salt * 10.0).roundToInt() / 10.0
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = Color(0xFF3A1D2E),
                        contentColor = Color(0xFFF9A8D4),
                    ) {
                        Text(
                            text = "Salt $saltRounded",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                        )
                    }
                }

                if (combo.popularity > 0) {
                    val popLabel = if (combo.popularity >= 1000) {
                        val k = ((combo.popularity / 100.0).roundToInt()) / 10.0
                        "${k}k mazzi EDHREC"
                    } else {
                        "${combo.popularity} mazzi"
                    }
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                    ) {
                        Text(
                            text = popLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                        )
                    }
                }
            }

            // Cards involved (mini artwork + clickable name to copy)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                combo.cardNames.forEach { cardName ->
                    val isMissing = cardName in combo.missingCardNames
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (isMissing) {
                            MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.35f)
                        } else {
                            MaterialTheme.colorScheme.surface
                        },
                        border = BorderStroke(
                            1.dp,
                            if (isMissing) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.outlineVariant,
                        ),
                        modifier = Modifier.clickable { onCopyCardName(cardName) },
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(7.dp),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                        ) {
                            val imgUrl = combo.cardImageUrls[cardName]
                            if (!imgUrl.isNullOrBlank()) {
                                CardThumbnail(
                                    imageUrl = imgUrl,
                                    contentDescription = cardName,
                                    cornerRadius = 4.dp,
                                    modifier = Modifier.width(26.dp),
                                )
                            }
                            Column {
                                if (isMissing) {
                                    Text(
                                        text = "MANCA",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.error,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                                Text(
                                    text = cardName,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                        }
                    }
                }
            }

            // Results pills
            if (combo.results.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    combo.results.forEach { res ->
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        ) {
                            Text(
                                text = res,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            )
                        }
                    }
                }
            }

            // Expandable Prerequisites + Steps
            if (combo.steps.isNotBlank() || !combo.prerequisites.isNullOrBlank()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { expanded = !expanded }
                        .padding(top = 2.dp),
                ) {
                    Text(
                        text = if (expanded) "Nascondi passaggi" else "Mostra prerequisiti e passaggi",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Icon(
                        imageVector = if (expanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp),
                    )
                }

                AnimatedVisibility(visible = expanded) {
                    SelectionContainer {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp),
                        ) {
                            val prereqs = combo.prerequisites
                            if (!prereqs.isNullOrBlank()) {
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = "Prerequisiti",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    Text(
                                        text = prereqs,
                                        style = MaterialTheme.typography.bodySmall,
                                    )
                                }
                            }
                            if (combo.steps.isNotBlank()) {
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = "Esecuzione",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    Text(
                                        text = combo.steps,
                                        style = MaterialTheme.typography.bodySmall,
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
