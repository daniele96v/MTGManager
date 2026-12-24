package com.mtgmanager.core.ui.adaptive

import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CollectionsBookmark
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Style
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.mtgmanager.core.model.AppDestination
import com.mtgmanager.core.model.Currency
import com.mtgmanager.core.model.PriceStore
import com.mtgmanager.core.model.SyncConnectionState
import com.mtgmanager.core.ui.components.SyncStatusChip
import com.mtgmanager.core.ui.i18n.currentAppLanguage
import com.mtgmanager.core.ui.i18n.t
import com.mtgmanager.core.ui.resources.Res
import com.mtgmanager.core.ui.resources.app_logo
import org.jetbrains.compose.resources.painterResource

private fun AppDestination.icon(): ImageVector = when (this) {
    AppDestination.HOME -> Icons.Outlined.Home
    AppDestination.CATALOG -> Icons.Outlined.Search
    AppDestination.COLLECTION -> Icons.Outlined.CollectionsBookmark
    AppDestination.DECKS -> Icons.Outlined.Style
    AppDestination.BRACKETS -> Icons.Outlined.Shield
    AppDestination.SETTINGS -> Icons.Outlined.Settings
}

/**
 * Adaptive navigation container:
 * - COMPACT (Android phone): Bottom NavigationBar
 * - MEDIUM (Tablet / small desktop): NavigationRail
 * - EXPANDED (Desktop PC): Persistent Sidebar with Quick Search shortcut, store info, and sync status
 */
@Composable
fun AdaptiveAppScaffold(
    currentDestination: AppDestination,
    onDestinationSelected: (AppDestination) -> Unit,
    onDestinationReselected: (AppDestination) -> Unit = {},
    legalityAlertCount: Int,
    syncState: SyncConnectionState,
    activeStore: PriceStore,
    activeCurrency: Currency,
    shortcutHint: String?,
    onQuickSearchClick: () -> Unit,
    content: @Composable (WindowWidthClass) -> Unit,
) {
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val widthClass = WindowWidthClass.fromWidth(maxWidth)

        CompositionLocalProvider(LocalWindowWidthClass provides widthClass) {
            when (widthClass) {
                WindowWidthClass.COMPACT -> {
                    Scaffold(
                        containerColor = MaterialTheme.colorScheme.background,
                        bottomBar = {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                HorizontalDivider(
                                    thickness = 0.5.dp,
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.75f),
                                )
                                NavigationBar(
                                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                                    tonalElevation = 0.dp,
                                ) {
                                    AppDestination.entries.forEach { destination ->
                                        val badgeCount = if (destination == AppDestination.DECKS) legalityAlertCount else 0
                                        val isSelected = destination == currentDestination
                                        val lang = currentAppLanguage()
                                        NavigationBarItem(
                                            selected = isSelected,
                                            onClick = {
                                                if (isSelected) {
                                                    onDestinationReselected(destination)
                                                } else {
                                                    onDestinationSelected(destination)
                                                }
                                            },
                                            icon = {
                                                DestinationIconWithBadge(
                                                    icon = destination.icon(),
                                                    contentDescription = destination.localizedLabel(lang),
                                                    badgeCount = badgeCount,
                                                )
                                            },
                                            label = {
                                                Text(
                                                    text = destination.localizedShortLabel(lang),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    maxLines = 1,
                                                    softWrap = false,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                            },
                                            colors = NavigationBarItemDefaults.colors(
                                                selectedIconColor = MaterialTheme.colorScheme.primary,
                                                selectedTextColor = MaterialTheme.colorScheme.primary,
                                                indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                            ),
                                        )
                                    }
                                }
                            }
                        },
                    ) { innerPadding ->
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(innerPadding),
                        ) {
                            content(widthClass)
                        }
                    }
                }

                WindowWidthClass.MEDIUM -> {
                    Surface(
                        color = MaterialTheme.colorScheme.background,
                        contentColor = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        Row(modifier = Modifier.fillMaxSize()) {
                            NavigationRail(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                                header = {
                                    BrandLogoMark(modifier = Modifier.padding(top = 12.dp, bottom = 8.dp))
                                },
                            ) {
                                AppDestination.entries.forEach { destination ->
                                    val badgeCount = if (destination == AppDestination.DECKS) legalityAlertCount else 0
                                    val isSelected = destination == currentDestination
                                    val lang = currentAppLanguage()
                                    NavigationRailItem(
                                        selected = isSelected,
                                        onClick = {
                                            if (isSelected) {
                                                onDestinationReselected(destination)
                                            } else {
                                                onDestinationSelected(destination)
                                            }
                                        },
                                        icon = {
                                            DestinationIconWithBadge(
                                                icon = destination.icon(),
                                                contentDescription = destination.localizedLabel(lang),
                                                badgeCount = badgeCount,
                                            )
                                        },
                                        label = { Text(destination.localizedShortLabel(lang), maxLines = 1) },
                                        colors = NavigationRailItemDefaults.colors(
                                            selectedIconColor = MaterialTheme.colorScheme.primary,
                                            selectedTextColor = MaterialTheme.colorScheme.primary,
                                            indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        ),
                                    )
                                }
                            }
                            VerticalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
                            Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                                content(widthClass)
                            }
                        }
                    }
                }

                WindowWidthClass.EXPANDED -> {
                    Surface(
                        color = MaterialTheme.colorScheme.background,
                        contentColor = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        Row(modifier = Modifier.fillMaxSize()) {
                            DesktopSidebar(
                                currentDestination = currentDestination,
                                onDestinationSelected = onDestinationSelected,
                                onDestinationReselected = onDestinationReselected,
                                legalityAlertCount = legalityAlertCount,
                                syncState = syncState,
                                activeStore = activeStore,
                                activeCurrency = activeCurrency,
                                shortcutHint = shortcutHint,
                                onQuickSearchClick = onQuickSearchClick,
                            )
                            VerticalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
                            Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                                content(widthClass)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DesktopSidebar(
    currentDestination: AppDestination,
    onDestinationSelected: (AppDestination) -> Unit,
    onDestinationReselected: (AppDestination) -> Unit,
    legalityAlertCount: Int,
    syncState: SyncConnectionState,
    activeStore: PriceStore,
    activeCurrency: Currency,
    shortcutHint: String?,
    onQuickSearchClick: () -> Unit,
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier
            .width(248.dp)
            .fillMaxHeight(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp, vertical = 16.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            ) {
                BrandLogoMark()
                Column {
                    Text(
                        text = "MTGManager",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "${activeStore.displayName} · ${activeCurrency.code}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Desktop quick search bar button (Ctrl/Cmd+K)
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(onClick = onQuickSearchClick),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Search,
                            contentDescription = t("Ricerca rapida", "Quick search"),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = t("Cerca carta…", "Search card…"),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (shortcutHint != null) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHighest,
                        ) {
                            Text(
                                text = shortcutHint,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            AppDestination.entries.forEach { destination ->
                val badgeCount = if (destination == AppDestination.DECKS) legalityAlertCount else 0
                val isSelected = destination == currentDestination
                val lang = currentAppLanguage()
                NavigationDrawerItem(
                    label = { Text(destination.localizedLabel(lang)) },
                    selected = isSelected,
                    onClick = {
                        if (isSelected) {
                            onDestinationReselected(destination)
                        } else {
                            onDestinationSelected(destination)
                        }
                    },
                    icon = {
                        Icon(
                            imageVector = destination.icon(),
                            contentDescription = destination.localizedLabel(lang),
                        )
                    },
                    badge = if (badgeCount > 0) {
                        {
                            Badge(containerColor = MaterialTheme.colorScheme.error) {
                                Text(badgeCount.toString())
                            }
                        }
                    } else null,
                    shape = RoundedCornerShape(12.dp),
                    colors = NavigationDrawerItemDefaults.colors(
                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        selectedTextColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    ),
                    modifier = Modifier.padding(vertical = 2.dp),
                )
            }

            Spacer(modifier = Modifier.weight(1f))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(modifier = Modifier.height(12.dp))
            SyncStatusChip(
                state = syncState,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun BrandLogoMark(modifier: Modifier = Modifier) {
    Image(
        painter = painterResource(Res.drawable.app_logo),
        contentDescription = "MTGManager",
        contentScale = ContentScale.Crop,
        modifier = modifier
            .size(38.dp)
            .clip(RoundedCornerShape(10.dp)),
    )
}

@Composable
private fun DestinationIconWithBadge(
    icon: ImageVector,
    contentDescription: String,
    badgeCount: Int,
) {
    if (badgeCount > 0) {
        BadgedBox(
            badge = {
                Badge(containerColor = MaterialTheme.colorScheme.error) {
                    Text(badgeCount.toString())
                }
            },
        ) {
            Icon(imageVector = icon, contentDescription = contentDescription)
        }
    } else {
        Icon(imageVector = icon, contentDescription = contentDescription)
    }
}
