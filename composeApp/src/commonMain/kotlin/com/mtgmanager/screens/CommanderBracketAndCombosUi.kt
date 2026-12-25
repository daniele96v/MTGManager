package com.mtgmanager.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.background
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
import androidx.compose.material3.VerticalDivider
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
import com.mtgmanager.core.model.ComboCategoryFilter
import com.mtgmanager.core.model.CommanderBracket
import com.mtgmanager.core.model.CommanderBracketKnowledge
import com.mtgmanager.core.model.CommanderDeckAnalysis
import com.mtgmanager.core.model.DeckComboModel
import com.mtgmanager.core.model.DeckComboReport
import com.mtgmanager.core.model.MtgFormat
import androidx.compose.material3.FilterChip
import com.mtgmanager.core.ui.components.ArchidektTagChip
import com.mtgmanager.core.ui.components.CardArtThumbnail
import com.mtgmanager.core.ui.components.CardZoomLightbox
import com.mtgmanager.core.ui.i18n.currentAppLanguage
import com.mtgmanager.core.ui.i18n.t
import com.mtgmanager.core.ui.theme.ArchidektCardShape
import com.mtgmanager.core.ui.theme.ArchidektControlShape
import com.mtgmanager.core.ui.theme.ArchidektDialogShape
import com.mtgmanager.core.ui.theme.ArchidektMicroShape
import com.mtgmanager.core.ui.theme.MtgTheme
import com.mtgmanager.state.CardInspectorNavItem
import com.mtgmanager.state.CardInspectorOrigin
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.math.roundToInt
import kotlin.time.ExperimentalTime
import kotlin.time.Instant

private data class BracketPalette(
    val container: Color,
    val content: Color,
    val border: Color,
)

@Composable
private fun bracketPalette(bracket: CommanderBracket): BracketPalette {
    val (bg, fg, border) = MtgTheme.extendedColors.bracketColors(bracket.level)
    return BracketPalette(container = bg, content = fg, border = border)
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
        shape = ArchidektControlShape,
        color = palette.container.copy(alpha = 0.88f),
        contentColor = palette.content,
        border = BorderStroke(1.dp, palette.border),
        modifier = modifier.then(
            if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier,
        ),
    ) {
        if (compact) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.height(IntrinsicSize.Min),
            ) {
                androidx.compose.foundation.layout.Box(
                    modifier = Modifier
                        .width(3.dp)
                        .fillMaxHeight()
                        .background(palette.border),
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
                ) {
                    Text(
                        text = bracket.shortBadge,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (isLoading) {
                        CircularProgressIndicator(
                            strokeWidth = 1.5.dp,
                            color = palette.content,
                            modifier = Modifier.size(9.dp),
                        )
                    }
                }
            }
        } else {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.height(IntrinsicSize.Min),
            ) {
                androidx.compose.foundation.layout.Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxHeight()
                        .background(palette.border.copy(alpha = 0.42f))
                        .padding(horizontal = 7.dp, vertical = 4.dp),
                ) {
                    Text(
                        text = bracket.level.toString(),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Black,
                        color = palette.content,
                        maxLines = 1,
                        softWrap = false,
                    )
                }
                VerticalDivider(
                    thickness = 1.dp,
                    color = palette.border.copy(alpha = 0.7f),
                    modifier = Modifier.fillMaxHeight(),
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                ) {
                    Text(
                        text = "Bracket: ${bracket.nameEn}",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (isLoading) {
                        CircularProgressIndicator(
                            strokeWidth = 1.5.dp,
                            color = palette.content,
                            modifier = Modifier.size(11.dp),
                        )
                    } else if (onClick != null) {
                        Icon(
                            imageVector = Icons.Outlined.Info,
                            contentDescription = t("Dettagli bracket", "Bracket details"),
                            tint = palette.content,
                            modifier = Modifier.size(13.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun GameChangerBadge(
    cardName: String? = null,
    modifier: Modifier = Modifier,
) {
    val ext = MtgTheme.extendedColors
    val pillar = cardName?.let(CommanderBracketKnowledge::gameChangerPillar)
    val isFastMana = cardName?.let(CommanderBracketKnowledge::isPermanentFastMana) == true
    val lang = currentAppLanguage()
    val badgeText = when {
        isFastMana -> "Game Changer · Fast Mana"
        pillar != null -> "Game Changer · ${pillar.localizedShortTag(lang)}"
        else -> "Game Changer"
    }
    val (gcBg, gcFg, gcBorder) = if (isFastMana) {
        ext.bracketColors(5)
    } else {
        Triple(ext.gameChangerBg, ext.gameChangerAccent, ext.gameChangerAccent.copy(alpha = 0.55f))
    }
    Surface(
        shape = ArchidektControlShape,
        color = gcBg,
        contentColor = gcFg,
        border = BorderStroke(1.dp, gcBorder),
        modifier = modifier,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.5.dp),
        ) {
            Icon(
                imageVector = Icons.Outlined.StarOutline,
                contentDescription = null,
                modifier = Modifier.size(12.dp),
            )
            Text(
                text = badgeText,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalTime::class)
@Composable
fun CommanderBracketBreakdownDialog(
    deckName: String,
    analysis: CommanderDeckAnalysis,
    isLoading: Boolean,
    onRefreshOnline: () -> Unit,
    onRefreshLegality: (() -> Unit)? = null,
    lastLegalitySyncAt: Long? = null,
    onCopyCardName: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val lang = currentAppLanguage()
    val palette = bracketPalette(analysis.calculatedBracket)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            shape = ArchidektDialogShape,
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
                            text = t("Perché questo bracket?", "Why this bracket?"),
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
                        Icon(Icons.Outlined.Close, contentDescription = t("Chiudi", "Close"))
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
                        shape = ArchidektCardShape,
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
                                    text = analysis.calculatedBracket.localizedLabel(lang),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                )
                                Surface(
                                    shape = ArchidektControlShape,
                                    color = Color.Black.copy(alpha = 0.25f),
                                ) {
                                    Text(
                                        text = t("Durata attesa: ${analysis.calculatedBracket.localizedTurnExpectation(lang)}", "Expected turns: ${analysis.calculatedBracket.localizedTurnExpectation(lang)}"),
                                        style = MaterialTheme.typography.labelSmall,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    )
                                }
                            }
                            Text(
                                text = analysis.calculatedBracket.localizedSummary(lang),
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.content.copy(alpha = 0.92f),
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                val rulesShort = if (lang == com.mtgmanager.core.model.ResolvedAppLanguage.EN) {
                                    CommanderBracketKnowledge.RULES_UPDATED_SHORT_EN
                                } else {
                                    CommanderBracketKnowledge.RULES_UPDATED_SHORT_IT
                                }
                                val sourceLabel = if (analysis.isFromOnlineSpellbook) {
                                    t("Regole WotC $rulesShort + Commander Spellbook", "WotC $rulesShort Rules + Commander Spellbook")
                                } else {
                                    t("Regole WotC $rulesShort (Stima Offline)", "WotC $rulesShort Rules (Offline Estimate)")
                                }
                                Text(
                                    text = sourceLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.content.copy(alpha = 0.85f),
                                )
                                CommanderBracket.spellbookTagLabel(analysis.spellbookBracketTag, lang)?.let { tag ->
                                    Text(
                                        text = t("· Tag Spellbook: $tag", "· Spellbook Tag: $tag"),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.content.copy(alpha = 0.85f),
                                    )
                                }
                                analysis.formattedAverageSalt?.let { salt ->
                                    Text(
                                        text = t("· Salt medio combo: $salt/4", "· Avg combo salt: $salt/4"),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.content.copy(alpha = 0.85f),
                                    )
                                }
                            }
                        }
                    }

                    // Minimum Bracket Notice
                    Surface(
                        shape = ArchidektCardShape,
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
                                text = t(
                                    "Il bracket calcolato è solo un minimo (aggiornamento ufficiale WotC ${CommanderBracketKnowledge.RULES_UPDATED_DATE_IT}): l'intento, la sinergia e la velocità del mazzo possono collocarlo in un bracket superiore (es. Bracket 4 High-Power o Bracket 5 Unlimited).",
                                    "The calculated bracket is only a floor (official WotC ${CommanderBracketKnowledge.RULES_UPDATED_DATE_EN} update): deck intent, synergy, and speed may place it in a higher bracket (e.g. Bracket 4 High-Power or Bracket 5 Unlimited).",
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    // Rules Source & Update Date Card
                    Surface(
                        shape = ArchidektCardShape,
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.padding(12.dp),
                        ) {
                            Text(
                                text = t("Fonte delle regole Bracket", "Bracket Rules Source"),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                text = t(
                                    "• Regole ufficiali & Game Changers: Wizards of the Coast — Commander Format Panel (aggiornate al ${CommanderBracketKnowledge.RULES_UPDATED_DATE_IT})",
                                    "• Official rules & Game Changers: Wizards of the Coast — Commander Format Panel (updated ${CommanderBracketKnowledge.RULES_UPDATED_DATE_EN})",
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                text = t(
                                    "• Analisi combo & classificazione live: Commander Spellbook API (backend.commanderspellbook.com)",
                                    "• Live combo & card classification: Commander Spellbook API (backend.commanderspellbook.com)",
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            val legalityDateLabel = lastLegalitySyncAt?.let { millis ->
                                val dt = Instant.fromEpochMilliseconds(millis).toLocalDateTime(TimeZone.currentSystemDefault())
                                val day = dt.day.toString().padStart(2, '0')
                                val month = dt.month.ordinal.plus(1).toString().padStart(2, '0')
                                "$day/$month/${dt.year}"
                            } ?: t("non ancora sincronizzata", "not synced yet")
                            Text(
                                text = t(
                                    "• Banlist & legalità formati: Scryfall (api.scryfall.com · ultimo sync locale: $legalityDateLabel)",
                                    "• Banlist & format legalities: Scryfall (api.scryfall.com · last local sync: $legalityDateLabel)",
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    // Key reasons
                    if (analysis.reasonsIt.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = t("Fattori rilevati", "Detected Factors"),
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

                    // Official Dec 14, 2026 categories + category breakdown + Banned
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
                            val pillar = CommanderBracketKnowledge.gameChangerPillar(name)?.localizedShortTag(lang)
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
                    if (analysis.commanderCombos.isNotEmpty()) {
                        BracketCategorySection(
                            category = BracketCardCategory.COMMANDER_COMBO,
                            items = analysis.commanderCombos.map { it.cardNames.joinToString(" + ") },
                            accentColor = Color(0xFF93C5FD),
                            onCopyItem = onCopyCardName,
                            modifier = Modifier.padding(start = 12.dp),
                        )
                    }
                    BracketCategorySection(
                        category = BracketCardCategory.NONLAND_TUTOR,
                        items = analysis.nonlandTutors,
                        accentColor = Color(0xFF67E8F9),
                        onCopyItem = onCopyCardName,
                    )

                    analysis.onlineError?.let { err ->
                        Text(
                            text = t("Nota offline: $err", "Offline note: $err"),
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
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f),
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
                            Text(t("Aggiorna da Spellbook", "Refresh from Spellbook"))
                        }
                        if (onRefreshLegality != null) {
                            OutlinedButton(onClick = onRefreshLegality) {
                                Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.size(6.dp))
                                Text(t("Aggiorna legalità", "Refresh legality"))
                            }
                        }
                    }
                    Spacer(modifier = Modifier.size(8.dp))
                    Button(onClick = onDismiss) {
                        Text(t("Chiudi", "Close"))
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
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = ArchidektCardShape,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier.fillMaxWidth(),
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
                    text = category.localizedLabel(currentAppLanguage()),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = if (items.isNotEmpty()) accentColor else MaterialTheme.colorScheme.onSurface,
                )
                Surface(
                    shape = ArchidektMicroShape,
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Text(
                        text = items.size.toString(),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 1.5.dp),
                    )
                }
            }
            Text(
                text = category.localizedSubtitle(currentAppLanguage()),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (items.isEmpty()) {
                Text(
                    text = t("Nessuna carta rilevata", "No cards detected"),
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
                            shape = ArchidektControlShape,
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
                                    contentDescription = t("Copia", "Copy"),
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
    onInspectCard: (cardName: String, onNotFound: () -> Unit) -> Unit = { _, _ -> },
    onInspectCardList: ((items: List<CardInspectorNavItem>, index: Int, onNotFound: () -> Unit) -> Unit)? = null,
    comboReport: DeckComboReport? = null,
) {
    val lang = currentAppLanguage()
    var showAlmostIncluded by remember { mutableStateOf(false) }
    var fallbackZoomCard by remember { mutableStateOf<Pair<String, String>?>(null) }
    var categoryFilter by remember { mutableStateOf(ComboCategoryFilter.ALL) }
    var selectedOutcomeKey by remember { mutableStateOf<String?>(null) }

    val handleInspectComboCard: (DeckComboModel, String, String?) -> Unit = { combo, cardName, imageUrl ->
        val onFallback: () -> Unit = {
            if (!imageUrl.isNullOrBlank()) {
                fallbackZoomCard = imageUrl to cardName
            }
        }
        if (onInspectCardList != null && combo.cardNames.size > 1) {
            val navItems = combo.cardNames.map { n ->
                CardInspectorNavItem(
                    origin = CardInspectorOrigin.PREVIEW,
                    entryId = "combo-${combo.id}-$n",
                    scryfallId = null,
                    cardName = n,
                )
            }
            val idx = combo.cardNames.indexOf(cardName).coerceAtLeast(0)
            onInspectCardList(navItems, idx, onFallback)
        } else {
            onInspectCard(cardName, onFallback)
        }
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        val visibleIncludedCombos = analysis?.includedCombos.orEmpty().filter { combo ->
            val catOk = categoryFilter == ComboCategoryFilter.ALL ||
                comboReport?.comboCategoryById?.get(combo.id) == categoryFilter
            val outcomeOk = selectedOutcomeKey == null ||
                comboReport?.outcomeBuckets?.firstOrNull { it.key == selectedOutcomeKey }?.comboIds?.contains(combo.id) == true
            catOk && outcomeOk
        }

        if (comboReport != null && comboReport.totalCombos > 0) {
            item(key = "combo-profile-card") {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(14.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${comboReport.localizedVerdictLabel(lang)} · ${comboReport.comboScore} pts",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    text = "${comboReport.localizedVerdictSummary(lang)} · ${comboReport.localizedSpeedLabel(lang)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Surface(shape = RoundedCornerShape(8.dp), color = MaterialTheme.colorScheme.primaryContainer) {
                                Text(
                                    text = comboReport.letterGrade.code,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                )
                            }
                        }

                        comboReport.primaryAnchor?.let { anchor ->
                            Text(
                                text = t(
                                    "Ancora principale: ${anchor.cardName} (${anchor.comboCount} combo)",
                                    "Primary anchor: ${anchor.cardName} (${anchor.comboCount} combos)",
                                ),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }

                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            ComboCategoryFilter.entries.forEach { cat ->
                                ArchidektTagChip(
                                    label = cat.localizedLabel(lang),
                                    selected = categoryFilter == cat,
                                    onClick = { categoryFilter = cat },
                                )
                            }
                        }

                        if (comboReport.outcomeBuckets.isNotEmpty()) {
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                comboReport.outcomeBuckets.forEach { bucket ->
                                    ArchidektTagChip(
                                        label = "${bucket.localizedLabel(lang)} (${bucket.count} · ${bucket.sharePercent.roundToInt()}%)",
                                        selected = selectedOutcomeKey == bucket.key,
                                        onClick = { selectedOutcomeKey = if (selectedOutcomeKey == bucket.key) null else bucket.key },
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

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
                                text = if (format.usesCommanderBrackets) t("Bracket & Combo del Mazzo", "Deck Bracket & Combos") else t("Combo del Mazzo", "Deck Combos"),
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
                            Text(t("Aggiorna", "Refresh"))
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
                                label = t("Combo trovate", "Combos found"),
                                value = analysis.includedCombos.size.toString(),
                            )
                            if (analysis.twoCardCombos.isNotEmpty()) {
                                ComboMetricChip(
                                    label = t("2 Carte", "2-Card"),
                                    value = analysis.twoCardCombos.size.toString(),
                                )
                            }
                            if (analysis.commanderCombos.isNotEmpty()) {
                                ComboMetricChip(
                                    label = t("Con Comandante", "With Commander"),
                                    value = analysis.commanderCombos.size.toString(),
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
                                    label = t("Salt medio", "Avg salt"),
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
                                    isLoading -> t("Interrogazione Commander Spellbook in corso…", "Querying Commander Spellbook…")
                                    analysis.isFromOnlineSpellbook -> t("Dati live: WotC CFP (${CommanderBracketKnowledge.RULES_UPDATED_SHORT_IT}) + Commander Spellbook + Scryfall", "Live data: WotC CFP (${CommanderBracketKnowledge.RULES_UPDATED_SHORT_EN}) + Commander Spellbook + Scryfall")
                                    analysis.onlineError != null -> t("Modalità offline (rilevate solo combo iconiche locali)", "Offline mode (local iconic combos only)")
                                    else -> t("Analisi locale istantanea", "Instant local analysis")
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
                                    Text(t("Perché questo bracket?", "Why this bracket?"))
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
                                text = t("Ricerca combo su Commander Spellbook…", "Searching combos on Commander Spellbook…"),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    } else {
                        Text(
                            text = t("Aggiungi carte al mazzo per analizzare il Bracket e scoprire le combo presenti.", "Add cards to your deck to analyze its Bracket and discover combos."),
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
                                text = t("Nessuna combo completa rilevata", "No complete combos detected"),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                text = if (analysis.isFromOnlineSpellbook) {
                                    t("Commander Spellbook non ha trovato combo complete tra le carte attualmente nel mazzo.", "Commander Spellbook found no complete combos among cards currently in your deck.")
                                } else {
                                    t("Nessuna combo iconica rilevata offline. Premi \"Aggiorna\" con connessione internet per controllare l'intero database Commander Spellbook.", "No iconic combos detected offline. Tap \"Refresh\" with an internet connection to check the full Commander Spellbook database.")
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            } else {
                val combosWithCommander = visibleIncludedCombos.filter { it.includesCommander }
                val otherIncludedCombos = visibleIncludedCombos.filterNot { it.includesCommander }

                if (combosWithCommander.isNotEmpty()) {
                    item(key = "included-cmdr-title") {
                        Text(
                            text = t(
                                "Combo con il Comandante (${combosWithCommander.size})",
                                "Combos with Commander (${combosWithCommander.size})",
                            ),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                    items(combosWithCommander, key = { "inc-cmdr-${it.id}" }) { combo ->
                        ComboCardItem(
                            combo = combo,
                            onInspectCard = { name, url -> handleInspectComboCard(combo, name, url) },
                        )
                    }
                    if (otherIncludedCombos.isNotEmpty()) {
                        item(key = "included-other-title") {
                            Text(
                                text = t(
                                    "Altre combo nel mazzo (${otherIncludedCombos.size})",
                                    "Other combos in deck (${otherIncludedCombos.size})",
                                ),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                        items(otherIncludedCombos, key = { "inc-other-${it.id}" }) { combo ->
                            ComboCardItem(
                                combo = combo,
                                onInspectCard = { name, url -> handleInspectComboCard(combo, name, url) },
                            )
                        }
                    }
                } else {
                    item(key = "included-title") {
                        Text(
                            text = t("Combo presenti nel mazzo (${visibleIncludedCombos.size})", "Combos in deck (${visibleIncludedCombos.size})"),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }

                    items(visibleIncludedCombos, key = { "inc-${it.id}" }) { combo ->
                        ComboCardItem(
                            combo = combo,
                            onInspectCard = { name, url -> handleInspectComboCard(combo, name, url) },
                        )
                    }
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
                                    text = t("Combo quasi complete — manca 1 carta (${analysis.almostIncludedCombos.size})", "Almost included combos — missing 1 card (${analysis.almostIncludedCombos.size})"),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                Text(
                                    text = t("Potenziali upgrade suggeriti da Commander Spellbook", "Potential upgrades suggested by Commander Spellbook"),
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
                            onInspectCard = { name, url -> handleInspectComboCard(combo, name, url) },
                        )
                    }
                }
            }
        }
    }

    fallbackZoomCard?.let { (url, title) ->
        CardZoomLightbox(
            imageUrl = url,
            cardName = title,
            onDismiss = { fallbackZoomCard = null },
        )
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
    onInspectCard: (cardName: String, imageUrl: String?) -> Unit,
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
                MtgTheme.extendedColors.bracketColors(4).third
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
                        color = MtgTheme.extendedColors.restrictedBg,
                        contentColor = MtgTheme.extendedColors.restrictedFg,
                    ) {
                        Text(
                            text = t("2 Carte", "2-Card"),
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
                            text = t("${combo.cardNames.size} Carte", "${combo.cardNames.size} Cards"),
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
                        color = MtgTheme.extendedColors.bannedBg,
                        contentColor = MtgTheme.extendedColors.bannedFg,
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
                        t("${k}k mazzi EDHREC", "${k}k EDHREC decks")
                    } else {
                        t("${combo.popularity} mazzi", "${combo.popularity} decks")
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

            // Cards involved (mini artwork + clickable to open expanded card inspector)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                combo.cardNames.forEach { cardName ->
                    val isMissing = cardName in combo.missingCardNames
                    val imgUrl = combo.cardImageUrls[cardName]
                    val artCropUrl = combo.cardArtCropUrls[cardName]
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
                        modifier = Modifier.clickable { onInspectCard(cardName, imgUrl) },
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                        ) {
                            CardArtThumbnail(
                                artCropUrl = artCropUrl,
                                fallbackUrl = imgUrl,
                                contentDescription = cardName,
                                cornerRadius = 6.dp,
                                modifier = Modifier
                                    .width(64.dp)
                                    .height(46.dp),
                            )
                            Column {
                                if (isMissing) {
                                    Text(
                                        text = t("MANCA", "MISSING"),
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
                        text = if (expanded) t("Nascondi passaggi", "Hide steps") else t("Mostra prerequisiti e passaggi", "Show prerequisites & steps"),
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
                                        text = t("Prerequisiti", "Prerequisites"),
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
                                        text = t("Esecuzione", "Execution"),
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
