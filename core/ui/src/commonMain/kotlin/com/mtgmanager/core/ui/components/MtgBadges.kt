package com.mtgmanager.core.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CloudDone
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.CloudSync
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import com.mtgmanager.core.model.CardFinish
import com.mtgmanager.core.model.CardRarity
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mtgmanager.core.model.Currency
import com.mtgmanager.core.model.DeckCardOwnershipStatus
import com.mtgmanager.core.model.LegalityStatus
import com.mtgmanager.core.model.ManaColor
import com.mtgmanager.core.model.MoneyFormatter
import com.mtgmanager.core.model.PriceStore
import com.mtgmanager.core.model.SyncConnectionState
import com.mtgmanager.core.ui.i18n.currentAppLanguage
import com.mtgmanager.core.ui.i18n.t
import com.mtgmanager.core.ui.resources.Res
import com.mtgmanager.core.ui.resources.mana_b
import com.mtgmanager.core.ui.resources.mana_c
import com.mtgmanager.core.ui.resources.mana_g
import com.mtgmanager.core.ui.resources.mana_r
import com.mtgmanager.core.ui.resources.mana_u
import com.mtgmanager.core.ui.resources.mana_w
import com.mtgmanager.core.ui.theme.ArchidektControlShape
import com.mtgmanager.core.ui.theme.ArchidektMicroShape
import com.mtgmanager.core.ui.theme.MtgTheme
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource

private fun manaDrawableFor(color: ManaColor?): DrawableResource = when (color) {
    ManaColor.WHITE -> Res.drawable.mana_w
    ManaColor.BLUE -> Res.drawable.mana_u
    ManaColor.BLACK -> Res.drawable.mana_b
    ManaColor.RED -> Res.drawable.mana_r
    ManaColor.GREEN -> Res.drawable.mana_g
    null -> Res.drawable.mana_c
}

@Composable
private fun manaLabelFor(color: ManaColor?): String {
    val lang = currentAppLanguage()
    return color?.localizedLabel(lang) ?: t("Incolore", "Colorless")
}

/**
 * Renders the authentic vector MTG mana symbol (Sun, Drop, Skull, Flame, Tree, or Colorless Diamond)
 * from bundled offline Compose vector resources.
 */
@Composable
fun ManaPip(
    color: ManaColor?,
    size: Dp = 20.dp,
    modifier: Modifier = Modifier,
) {
    val lang = currentAppLanguage()
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .border(0.75.dp, Color.Black.copy(alpha = 0.30f), CircleShape),
    ) {
        Image(
            painter = painterResource(manaDrawableFor(color)),
            contentDescription = manaLabelFor(color),
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
    }
    @Suppress("UNUSED_VARIABLE")
    val _lang = lang
}

/**
 * Interactive MTG mana symbol toggle button: muted/dimmed when unselected, full bright vector icon
 * when active. Ideal for filter bars and advanced search dialogs.
 */
@Composable
fun ManaSymbolToggle(
    color: ManaColor?,
    selected: Boolean,
    onClick: () -> Unit,
    size: Dp = 32.dp,
    modifier: Modifier = Modifier,
) {
    val label = manaLabelFor(color)
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .semantics {
                contentDescription = label
                this.selected = selected
            }
            .clickable(role = Role.Checkbox, onClick = onClick)
            .alpha(if (selected) 1f else 0.34f),
    ) {
        ManaPip(color = color, size = size)
    }
}

/**
 * Six-icon W/U/B/R/G/C interactive mana filter selector row.
 */
@Composable
fun ManaColorFilterRow(
    selectedColorsMask: Int,
    colorlessSelected: Boolean,
    onToggleColor: (ManaColor) -> Unit,
    onToggleColorless: () -> Unit,
    iconSize: Dp = 36.dp,
    modifier: Modifier = Modifier,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceEvenly,
        modifier = modifier.fillMaxWidth(),
    ) {
        ManaColor.entries.forEach { color ->
            val isSelected = !colorlessSelected && (selectedColorsMask and color.bit) != 0
            ManaSymbolToggle(
                color = color,
                selected = isSelected,
                onClick = { onToggleColor(color) },
                size = iconSize,
            )
        }
        ManaSymbolToggle(
            color = null,
            selected = colorlessSelected,
            onClick = onToggleColorless,
            size = iconSize,
        )
    }
}

private val ManaSymbolTokenRegex = Regex("""\{([^}]+)\}""")

fun parseManaCostFaces(manaCost: String): List<List<String>> {
    val rawFaces = if (manaCost.contains(" // ")) {
        manaCost.split(" // ").map { it.trim() }.filter { it.isNotEmpty() }
    } else {
        listOf(manaCost.trim()).filter { it.isNotEmpty() }
    }
    return rawFaces.mapNotNull { face ->
        val tokens = ManaSymbolTokenRegex.findAll(face).map { it.groupValues[1].uppercase() }.toList()
        tokens.takeIf { it.isNotEmpty() }
    }
}

/**
 * Renders an MTG mana cost string such as `{2}{W}{U}` (or split/DFC `{1}{R} // {1}{W}`)
 * using authentic vector symbols for W/U/B/R/G/C and crisp circular badges for generic/hybrid/X tokens.
 */
@Composable
fun ManaCostRow(
    manaCost: String,
    symbolSize: Dp = 17.dp,
    spacing: Dp = 3.dp,
    modifier: Modifier = Modifier,
) {
    val faces = parseManaCostFaces(manaCost)
    if (faces.isEmpty()) {
        Text(text = manaCost, style = MaterialTheme.typography.labelMedium, modifier = modifier)
        return
    }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(spacing),
        modifier = modifier,
    ) {
        faces.forEachIndexed { faceIndex, tokens ->
            if (faceIndex > 0) {
                Text(
                    text = "/",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = (symbolSize.value * 0.78f).sp,
                        lineHeight = (symbolSize.value * 0.85f).sp,
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                )
            }
            tokens.forEach { token ->
                when (token) {
                    "W" -> ManaPip(color = ManaColor.WHITE, size = symbolSize)
                    "U" -> ManaPip(color = ManaColor.BLUE, size = symbolSize)
                    "B" -> ManaPip(color = ManaColor.BLACK, size = symbolSize)
                    "R" -> ManaPip(color = ManaColor.RED, size = symbolSize)
                    "G" -> ManaPip(color = ManaColor.GREEN, size = symbolSize)
                    "C" -> ManaPip(color = null, size = symbolSize)
                    else -> {
                        val parts = token.split('/')
                        if (parts.size == 2 && parts[1] == "P") {
                            val phyColor = manaTokenColor(parts[0])
                            Canvas(
                                modifier = Modifier
                                    .size(symbolSize)
                                    .clip(CircleShape)
                                    .border(0.75.dp, Color.Black.copy(alpha = 0.35f), CircleShape),
                            ) {
                                drawCircle(color = phyColor)
                                val r = size.minDimension * 0.24f
                                drawCircle(
                                    color = Color(0xFF141414),
                                    radius = r,
                                    style = Stroke(width = size.minDimension * 0.11f),
                                )
                                drawLine(
                                    color = Color(0xFF141414),
                                    start = Offset(center.x, size.height * 0.14f),
                                    end = Offset(center.x, size.height * 0.86f),
                                    strokeWidth = size.minDimension * 0.11f,
                                )
                            }
                        } else if (parts.size == 2) {
                            val leftColor = manaTokenColor(parts[0])
                            val rightColor = manaTokenColor(parts[1])
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(symbolSize)
                                    .clip(CircleShape)
                                    .border(0.75.dp, Color.Black.copy(alpha = 0.35f), CircleShape),
                            ) {
                                Canvas(modifier = Modifier.matchParentSize()) {
                                    drawArc(
                                        color = leftColor,
                                        startAngle = 135f,
                                        sweepAngle = 180f,
                                        useCenter = true,
                                    )
                                    drawArc(
                                        color = rightColor,
                                        startAngle = 315f,
                                        sweepAngle = 180f,
                                        useCenter = true,
                                    )
                                }
                                Text(
                                    text = if (parts[0].all { it.isDigit() }) parts[0] else "",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp, lineHeight = 8.sp),
                                    color = Color(0xFF111111),
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1,
                                )
                            }
                        } else {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(symbolSize)
                                    .clip(CircleShape)
                                    .background(Color(0xFFCAC5C0))
                                    .border(0.75.dp, Color.Black.copy(alpha = 0.30f), CircleShape),
                            ) {
                                Text(
                                    text = token,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = if (token.length > 1) 8.sp else 10.sp,
                                        lineHeight = 10.sp,
                                    ),
                                    color = Color(0xFF0D0F0F),
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1,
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
fun ColorIdentityRow(
    colorIdentityMask: Int,
    pipSize: Dp = 20.dp,
    spacing: Dp = 4.dp,
    modifier: Modifier = Modifier,
) {
    val colors = ManaColor.fromMask(colorIdentityMask)
    Row(
        horizontalArrangement = Arrangement.spacedBy(spacing),
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier,
    ) {
        if (colors.isEmpty()) {
            ManaPip(color = null, size = pipSize)
        } else {
            colors.forEach { manaColor ->
                ManaPip(color = manaColor, size = pipSize)
            }
        }
    }
}

@Composable
fun LegalityBadge(
    status: LegalityStatus,
    formatLabel: String? = null,
    statusLabelOverride: String? = null,
    modifier: Modifier = Modifier,
) {
    val ext = MtgTheme.extendedColors
    val (bg, fg) = when (status) {
        LegalityStatus.LEGAL -> ext.legalBg to ext.legalFg
        LegalityStatus.RESTRICTED -> ext.restrictedBg to ext.restrictedFg
        LegalityStatus.BANNED -> ext.bannedBg to ext.bannedFg
        LegalityStatus.NOT_LEGAL -> ext.notLegalBg to ext.notLegalFg
    }
    val statusText = statusLabelOverride ?: status.localizedLabel(currentAppLanguage())
    val text = if (formatLabel != null) "$formatLabel: $statusText" else statusText

    Surface(
        shape = ArchidektControlShape,
        color = bg,
        border = BorderStroke(0.75.dp, fg.copy(alpha = 0.35f)),
        modifier = modifier,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            color = fg,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
        )
    }
}

@Composable
fun PriceBadge(
    amount: Double?,
    store: PriceStore,
    currency: Currency = store.nativeCurrency,
    modifier: Modifier = Modifier,
) {
    val ext = MtgTheme.extendedColors
    Surface(
        shape = ArchidektControlShape,
        color = ext.metricHighlight.copy(alpha = 0.14f),
        border = BorderStroke(0.75.dp, ext.metricHighlight.copy(alpha = 0.35f)),
        modifier = modifier,
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
        ) {
            Text(
                text = store.shortCode,
                style = MaterialTheme.typography.labelSmall,
                color = ext.metricHighlight.copy(alpha = 0.85f),
            )
            Text(
                text = MoneyFormatter.format(amount, currency),
                style = MaterialTheme.typography.labelLarge,
                color = ext.metricHighlight,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

@Composable
fun SyncStatusChip(
    state: SyncConnectionState,
    modifier: Modifier = Modifier,
) {
    val (icon, tint) = when (state) {
        SyncConnectionState.LOCAL_ONLY -> Icons.Outlined.Storage to MaterialTheme.colorScheme.onSurfaceVariant
        SyncConnectionState.SYNCED -> Icons.Outlined.CloudDone to MtgTheme.extendedColors.legalFg
        SyncConnectionState.SYNCING -> Icons.Outlined.CloudSync to MaterialTheme.colorScheme.primary
        SyncConnectionState.OFFLINE_PENDING -> Icons.Outlined.CloudOff to MtgTheme.extendedColors.restrictedFg
        SyncConnectionState.ERROR -> Icons.Outlined.ErrorOutline to MaterialTheme.colorScheme.error
    }

    val label = state.localizedLabel(currentAppLanguage())
    Surface(
        shape = ArchidektControlShape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = tint,
                modifier = Modifier.size(16.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

@Composable
fun ProxyBadge(
    proxyCount: Int? = null,
    modifier: Modifier = Modifier,
) {
    val ext = MtgTheme.extendedColors
    Surface(
        shape = ArchidektMicroShape,
        color = ext.restrictedBg,
        border = BorderStroke(0.75.dp, ext.restrictedFg.copy(alpha = 0.35f)),
        modifier = modifier,
    ) {
        Text(
            text = if (proxyCount != null && proxyCount > 0) "Proxy ×$proxyCount" else "Proxy",
            style = MaterialTheme.typography.labelSmall,
            color = ext.restrictedFg,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
        )
    }
}

@Composable
fun CollectionDeckStatusBadge(
    mismatchCount: Int,
    modifier: Modifier = Modifier,
) {
    val ext = MtgTheme.extendedColors
    val isSynced = mismatchCount == 0
    Surface(
        shape = ArchidektControlShape,
        color = if (isSynced) ext.legalBg else ext.restrictedBg,
        border = BorderStroke(0.75.dp, (if (isSynced) ext.legalFg else ext.restrictedFg).copy(alpha = 0.35f)),
        modifier = modifier,
    ) {
        Text(
            text = if (isSynced) t("In Collezione", "In Collection") else "${t("Disallineato", "Mismatch")} ($mismatchCount)",
            style = MaterialTheme.typography.labelSmall,
            color = if (isSynced) ext.legalFg else ext.restrictedFg,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
        )
    }
}

@Composable
fun DeckOwnershipStatusBadge(
    status: DeckCardOwnershipStatus,
    labelOverride: String? = null,
    compact: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val ext = MtgTheme.extendedColors
    val (bg, fg) = when (status) {
        DeckCardOwnershipStatus.OWNED -> ext.legalBg to ext.legalFg
        DeckCardOwnershipStatus.SHARED -> ext.restrictedBg to ext.restrictedFg
        DeckCardOwnershipStatus.MISSING -> ext.bannedBg to ext.bannedFg
    }
    val text = labelOverride ?: status.localizedLabel(currentAppLanguage())
    Surface(
        shape = if (compact) ArchidektMicroShape else ArchidektControlShape,
        color = bg,
        border = BorderStroke(0.75.dp, fg.copy(alpha = 0.35f)),
        modifier = modifier,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = fg,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.padding(
                horizontal = if (compact) 5.dp else 7.dp,
                vertical = if (compact) 1.5.dp else 2.5.dp,
            ),
        )
    }
}

private fun manaTokenColor(token: String): Color = when (token.uppercase()) {
    "W" -> Color(0xFFFBF6D3)
    "U" -> Color(0xFF96C4D4)
    "B" -> Color(0xFFB0A8A3)
    "R" -> Color(0xFFD88F73)
    "G" -> Color(0xFF93CBA4)
    else -> Color(0xFFCAC5C0)
}

@Composable
fun RarityBadge(
    rarity: CardRarity,
    compact: Boolean = true,
    modifier: Modifier = Modifier,
) {
    val ext = MtgTheme.extendedColors
    val color = when (rarity) {
        CardRarity.COMMON -> ext.rarityCommon
        CardRarity.UNCOMMON -> ext.rarityUncommon
        CardRarity.RARE -> ext.rarityRare
        CardRarity.MYTHIC -> ext.rarityMythic
        CardRarity.SPECIAL, CardRarity.BONUS -> ext.foilAccent
    }
    if (compact) {
        Box(
            modifier = modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color)
                .border(0.5.dp, Color.Black.copy(alpha = 0.28f), CircleShape),
        )
    } else {
        Surface(
            shape = ArchidektMicroShape,
            color = color.copy(alpha = 0.16f),
            border = BorderStroke(0.75.dp, color.copy(alpha = 0.45f)),
            modifier = modifier,
        ) {
            Text(
                text = rarity.name.first().toString(),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.ExtraBold,
                color = color,
                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
            )
        }
    }
}

@Composable
fun FinishBadge(
    finish: CardFinish,
    modifier: Modifier = Modifier,
) {
    if (finish == CardFinish.NONFOIL) return
    val ext = MtgTheme.extendedColors
    val accent = if (finish == CardFinish.ETCHED) ext.etchedAccent else ext.foilAccent
    val label = if (finish == CardFinish.ETCHED) "Etched" else "Foil"
    Surface(
        shape = ArchidektMicroShape,
        color = accent.copy(alpha = 0.16f),
        border = BorderStroke(0.75.dp, accent.copy(alpha = 0.45f)),
        modifier = modifier,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = accent,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
        )
    }
}
