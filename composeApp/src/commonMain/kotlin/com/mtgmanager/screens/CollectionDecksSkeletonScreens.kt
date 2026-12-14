package com.mtgmanager.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CollectionsBookmark
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Style
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.mtgmanager.core.model.Currency
import com.mtgmanager.core.model.LegalityStatus
import com.mtgmanager.core.model.ManaColor
import com.mtgmanager.core.model.MoneyFormatter
import com.mtgmanager.core.model.MtgFormat
import com.mtgmanager.core.model.PriceStore
import com.mtgmanager.core.ui.components.ColorIdentityRow
import com.mtgmanager.core.ui.components.LegalityBadge
import com.mtgmanager.core.ui.theme.MtgTheme

@Composable
fun CollectionSkeletonScreen(
    activeStore: PriceStore,
    displayCurrency: Currency,
) {
    val currency = if (activeStore == PriceStore.CARDHOARDER) Currency.TIX else displayCurrency
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(
            text = "Collezione & Binder",
            style = MaterialTheme.typography.headlineMedium,
        )
        Text(
            text = "Valutazione calcolata su ${activeStore.displayName} (${currency.code}). Modulo completo con storico valore nella Fase 4.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.28f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = "Valore Totale Stimato (${activeStore.displayName})",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = MoneyFormatter.format(0.0, currency),
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = "0 carte catalogate · Pronto per SQLite locale (user_data.db) in Fase 2/4",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        val defaultBinders = listOf(
            Triple("Collezione Principale", "Inclusa nel valore totale", "0 carte"),
            Triple("Scambi (Trade Binder)", "Inclusa nel valore totale", "0 carte"),
            Triple("Wishlist", "Esclusa dal valore totale", "0 carte"),
        )

        defaultBinders.forEach { (title, subtitle, count) ->
            Card(
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.padding(16.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.CollectionsBookmark,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(title, style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Text(
                        text = count,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
fun DecksSkeletonScreen(
    legalityAlertCount: Int,
) {
    val ext = MtgTheme.extendedColors
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(
            text = "Mazzi & Deck Builder",
            style = MaterialTheme.typography.headlineMedium,
        )
        Text(
            text = "Validazione regole per formato, statistiche mana e controllo legalità reattivo nella Fase 5.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        if (legalityAlertCount > 0) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = ext.bannedBg,
                border = BorderStroke(1.dp, ext.bannedFg.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.padding(14.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.NotificationsActive,
                        contentDescription = null,
                        tint = ext.bannedFg,
                        modifier = Modifier.size(22.dp),
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Anteprima Alert Legalità Reattivo",
                            style = MaterialTheme.typography.titleSmall,
                            color = ext.bannedFg,
                        )
                        Text(
                            text = "Quando cambiano banlist o rotazioni (es. The One Ring in Modern), l'app segnala automaticamente i mazzi coinvolti.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }
        }

        val sampleDecks = listOf(
            Triple("Atraxa Control", MtgFormat.COMMANDER, ManaColor.toMask(listOf(ManaColor.WHITE, ManaColor.BLUE, ManaColor.BLACK, ManaColor.GREEN))),
            Triple("Izzet Tempo", MtgFormat.MODERN, ManaColor.toMask(listOf(ManaColor.BLUE, ManaColor.RED))),
        )

        sampleDecks.forEachIndexed { index, (name, format, mask) ->
            Card(
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.padding(16.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Style,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(name, style = MaterialTheme.typography.titleSmall)
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            ColorIdentityRow(colorIdentityMask = mask, pipSize = 16.dp)
                            Text(
                                text = "${format.displayName} · min ${format.minDeckSize} carte",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    LegalityBadge(
                        status = if (index == 0) LegalityStatus.LEGAL else LegalityStatus.BANNED,
                    )
                }
            }
        }
    }
}
