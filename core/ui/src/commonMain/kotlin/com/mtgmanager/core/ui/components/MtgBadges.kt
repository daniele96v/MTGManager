package com.mtgmanager.core.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.mtgmanager.core.model.Currency
import com.mtgmanager.core.model.LegalityStatus
import com.mtgmanager.core.model.ManaColor
import com.mtgmanager.core.model.MoneyFormatter
import com.mtgmanager.core.model.PriceStore
import com.mtgmanager.core.model.SyncConnectionState
import com.mtgmanager.core.ui.theme.MtgTheme

@Composable
fun ManaPip(
    color: ManaColor?,
    size: Dp = 20.dp,
    modifier: Modifier = Modifier,
) {
    val ext = MtgTheme.extendedColors
    val (bg, fg, label) = when (color) {
        ManaColor.WHITE -> Triple(ext.manaWhite, Color(0xFF231F16), "W")
        ManaColor.BLUE -> Triple(ext.manaBlue, Color(0xFFFFFFFF), "U")
        ManaColor.BLACK -> Triple(ext.manaBlack, Color(0xFFF0EBF8), "B")
        ManaColor.RED -> Triple(ext.manaRed, Color(0xFFFFFFFF), "R")
        ManaColor.GREEN -> Triple(ext.manaGreen, Color(0xFFFFFFFF), "G")
        null -> Triple(ext.manaColorless, Color(0xFF141820), "C")
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(bg)
            .border(1.dp, Color.Black.copy(alpha = 0.22f), CircleShape),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = fg,
            fontWeight = FontWeight.Bold,
        )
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
    modifier: Modifier = Modifier,
) {
    val ext = MtgTheme.extendedColors
    val (bg, fg) = when (status) {
        LegalityStatus.LEGAL -> ext.legalBg to ext.legalFg
        LegalityStatus.RESTRICTED -> ext.restrictedBg to ext.restrictedFg
        LegalityStatus.BANNED -> ext.bannedBg to ext.bannedFg
        LegalityStatus.NOT_LEGAL -> ext.notLegalBg to ext.notLegalFg
    }
    val text = if (formatLabel != null) "$formatLabel: ${status.labelIt}" else status.labelIt

    Surface(
        shape = RoundedCornerShape(6.dp),
        color = bg,
        modifier = modifier,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            color = fg,
            fontWeight = FontWeight.SemiBold,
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
        shape = RoundedCornerShape(8.dp),
        color = ext.priceTrendBg,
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
                color = ext.priceTrendFg.copy(alpha = 0.8f),
            )
            Text(
                text = MoneyFormatter.format(amount, currency),
                style = MaterialTheme.typography.labelLarge,
                color = ext.priceTrendFg,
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

    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = modifier,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = state.labelIt,
                tint = tint,
                modifier = Modifier.size(16.dp),
            )
            Text(
                text = state.labelIt,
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
        shape = RoundedCornerShape(6.dp),
        color = ext.restrictedBg,
        modifier = modifier,
    ) {
        Text(
            text = if (proxyCount != null && proxyCount > 0) "Proxy ×$proxyCount" else "Proxy",
            style = MaterialTheme.typography.labelSmall,
            color = ext.restrictedFg,
            fontWeight = FontWeight.SemiBold,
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
        shape = RoundedCornerShape(6.dp),
        color = if (isSynced) ext.legalBg else ext.restrictedBg,
        modifier = modifier,
    ) {
        Text(
            text = if (isSynced) "In Collezione" else "Disallineato ($mismatchCount)",
            style = MaterialTheme.typography.labelSmall,
            color = if (isSynced) ext.legalFg else ext.restrictedFg,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
        )
    }
}
