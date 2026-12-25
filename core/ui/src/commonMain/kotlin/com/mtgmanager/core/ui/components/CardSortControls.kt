package com.mtgmanager.core.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Sort
import androidx.compose.material.icons.automirrored.outlined.ViewList
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowDropDown
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.TableRows
import androidx.compose.material.icons.outlined.ViewColumn
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.mtgmanager.core.model.CardSortOption
import com.mtgmanager.core.ui.adaptive.LocalWindowWidthClass
import com.mtgmanager.core.ui.adaptive.WindowWidthClass
import com.mtgmanager.core.ui.i18n.currentAppLanguage
import com.mtgmanager.core.ui.i18n.t
import com.mtgmanager.core.ui.theme.ArchidektControlShape

/**
 * Unified display-mode selector (Grid / List / optional Table) + S / M / L grid size options.
 */
enum class CardDisplayMode {
    STACKS,
    GRID,
    LIST,
    TABLE,
}

@Composable
fun CardViewOptionsMenu(
    displayMode: CardDisplayMode,
    gridSize: CardGridSize,
    showTableOption: Boolean = false,
    showStacksOption: Boolean = false,
    onSelectDisplayMode: (CardDisplayMode) -> Unit,
    onSelectGridSize: (CardGridSize) -> Unit,
    modifier: Modifier = Modifier,
) {
    val widthClass = LocalWindowWidthClass.current
    val isCompact = widthClass == WindowWidthClass.COMPACT
    var menuExpanded by remember { mutableStateOf(false) }

    val leadingVector = when (displayMode) {
        CardDisplayMode.STACKS -> Icons.Outlined.ViewColumn
        CardDisplayMode.GRID -> Icons.Outlined.GridView
        CardDisplayMode.LIST -> Icons.AutoMirrored.Outlined.ViewList
        CardDisplayMode.TABLE -> Icons.Outlined.TableRows
    }
    val chipLabel = when (displayMode) {
        CardDisplayMode.STACKS -> t("Pile", "Stacks")
        CardDisplayMode.GRID -> "${t("Griglia", "Grid")} · ${gridSize.label}"
        CardDisplayMode.LIST -> t("Lista", "List")
        CardDisplayMode.TABLE -> t("Tabella", "Table")
    }

    Box(modifier = modifier) {
        ArchidektMenuTriggerButton(
            label = chipLabel,
            leadingIcon = leadingVector,
            selected = displayMode != CardDisplayMode.LIST,
            onClick = { menuExpanded = true },
        )
        ArchidektDropdownMenu(
            expanded = menuExpanded,
            onDismissRequest = { menuExpanded = false },
        ) {
            if (showStacksOption) {
                DropdownMenuItem(
                    text = {
                        Text(
                            text = t("Pile", "Stacks"),
                            fontWeight = if (displayMode == CardDisplayMode.STACKS) FontWeight.SemiBold else FontWeight.Normal,
                            color = if (displayMode == CardDisplayMode.STACKS) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                        )
                    },
                    leadingIcon = { Icon(Icons.Outlined.ViewColumn, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    trailingIcon = if (displayMode == CardDisplayMode.STACKS) {
                        { Icon(Icons.Outlined.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp)) }
                    } else null,
                    onClick = {
                        menuExpanded = false
                        onSelectDisplayMode(CardDisplayMode.STACKS)
                    },
                )
            }
            DropdownMenuItem(
                text = {
                    Text(
                        text = t("Griglia", "Grid"),
                        fontWeight = if (displayMode == CardDisplayMode.GRID) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (displayMode == CardDisplayMode.GRID) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                    )
                },
                leadingIcon = { Icon(Icons.Outlined.GridView, contentDescription = null, modifier = Modifier.size(18.dp)) },
                trailingIcon = if (displayMode == CardDisplayMode.GRID) {
                    { Icon(Icons.Outlined.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp)) }
                } else null,
                onClick = {
                    menuExpanded = false
                    onSelectDisplayMode(CardDisplayMode.GRID)
                },
            )
            DropdownMenuItem(
                text = {
                    Text(
                        text = t("Lista", "List"),
                        fontWeight = if (displayMode == CardDisplayMode.LIST) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (displayMode == CardDisplayMode.LIST) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                    )
                },
                leadingIcon = { Icon(Icons.AutoMirrored.Outlined.ViewList, contentDescription = null, modifier = Modifier.size(18.dp)) },
                trailingIcon = if (displayMode == CardDisplayMode.LIST) {
                    { Icon(Icons.Outlined.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp)) }
                } else null,
                onClick = {
                    menuExpanded = false
                    onSelectDisplayMode(CardDisplayMode.LIST)
                },
            )
            if (showTableOption) {
                DropdownMenuItem(
                    text = {
                        Text(
                            text = t("Tabella", "Table"),
                            fontWeight = if (displayMode == CardDisplayMode.TABLE) FontWeight.SemiBold else FontWeight.Normal,
                            color = if (displayMode == CardDisplayMode.TABLE) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                        )
                    },
                    leadingIcon = { Icon(Icons.Outlined.TableRows, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    trailingIcon = if (displayMode == CardDisplayMode.TABLE) {
                        { Icon(Icons.Outlined.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp)) }
                    } else null,
                    onClick = {
                        menuExpanded = false
                        onSelectDisplayMode(CardDisplayMode.TABLE)
                    },
                )
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            ArchidektDropdownMenuHeader(title = t("Dimensione griglia", "Grid size"))

            CardGridSize.entries.forEach { size ->
                val isSelected = displayMode == CardDisplayMode.GRID && gridSize == size
                val desc = if (isCompact) {
                    "${size.label} · ${size.compactColumnCount} ${t("per riga", "per row")}"
                } else {
                    when (size) {
                        CardGridSize.SMALL -> "S · ${t("Compatta", "Compact")}"
                        CardGridSize.MEDIUM -> "M · ${t("Media", "Medium")}"
                        CardGridSize.LARGE -> "L · ${t("Grande", "Large")}"
                    }
                }
                DropdownMenuItem(
                    text = {
                        Text(
                            text = desc,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                        )
                    },
                    trailingIcon = if (isSelected) {
                        { Icon(Icons.Outlined.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp)) }
                    } else null,
                    onClick = {
                        menuExpanded = false
                        onSelectGridSize(size)
                        if (displayMode != CardDisplayMode.GRID) {
                            onSelectDisplayMode(CardDisplayMode.GRID)
                        }
                    },
                )
            }
        }
    }
}

/**
 * Sort criterion dropdown + Asc/Desc direction toggle.
 * Selecting a new sort criterion automatically applies its natural default direction;
 * tapping the direction chip flips ascending/descending in a single click.
 */
@Composable
fun CardSortSelector(
    sortBy: CardSortOption,
    ascending: Boolean,
    onSortChange: (CardSortOption, Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val lang = currentAppLanguage()
    var menuExpanded by remember { mutableStateOf(false) }

    val isSortActive = sortBy != CardSortOption.DATE_ADDED
    val borderColor = if (isSortActive) {
        MaterialTheme.colorScheme.primary.copy(alpha = 0.7f)
    } else {
        MaterialTheme.colorScheme.outline
    }

    // Archidekt-inspired joined segmented control: [Sort: Name ▾ | ↑ Asc.]
    Box(modifier = modifier) {
        Surface(
            shape = ArchidektControlShape,
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, borderColor),
            modifier = Modifier.height(32.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier
                        .fillMaxHeight()
                        .clickable { menuExpanded = true }
                        .padding(start = 8.dp, end = 5.dp),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.Sort,
                        contentDescription = null,
                        tint = if (isSortActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(15.dp),
                    )
                    Text(
                        text = "${t("Ordina", "Sort")}: ${sortBy.localizedShortLabel(lang)}",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = if (isSortActive) FontWeight.SemiBold else FontWeight.Medium,
                        color = if (isSortActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        softWrap = false,
                    )
                    Icon(
                        imageVector = Icons.Outlined.ArrowDropDown,
                        contentDescription = null,
                        tint = if (isSortActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(17.dp),
                    )
                }
                VerticalDivider(
                    thickness = 1.dp,
                    color = borderColor,
                    modifier = Modifier.fillMaxHeight(),
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier
                        .fillMaxHeight()
                        .clickable { onSortChange(sortBy, !ascending) }
                        .padding(horizontal = 8.dp),
                ) {
                    Icon(
                        imageVector = if (ascending) Icons.Outlined.ArrowUpward else Icons.Outlined.ArrowDownward,
                        contentDescription = if (ascending) t("Ordine crescente", "Ascending order") else t("Ordine decrescente", "Descending order"),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(14.dp),
                    )
                    Text(
                        text = if (ascending) t("Cresc.", "Asc.") else t("Decresc.", "Desc."),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        softWrap = false,
                    )
                }
            }
        }
        ArchidektDropdownMenu(
            expanded = menuExpanded,
            onDismissRequest = { menuExpanded = false },
        ) {
            CardSortOption.entries.forEach { option ->
                val isSelected = option == sortBy
                DropdownMenuItem(
                    text = {
                        Text(
                            text = option.localizedLabel(lang),
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                        )
                    },
                    trailingIcon = if (isSelected) {
                        {
                            Icon(
                                imageVector = Icons.Outlined.Check,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    } else {
                        null
                    },
                    onClick = {
                        menuExpanded = false
                        if (option == sortBy) {
                            onSortChange(option, !ascending)
                        } else {
                            onSortChange(option, option.defaultAscending)
                        }
                    },
                )
            }
        }
    }
}

/**
 * Group By dropdown chip reusable for both Collection and Deck grouping enums.
 */
@Composable
fun <T> CardGroupBySelector(
    selected: T,
    options: List<T>,
    labelFor: (T) -> String,
    isHighlighted: Boolean,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
) {
    val lang = currentAppLanguage()
    var menuExpanded by remember { mutableStateOf(false) }

    Box(modifier = modifier) {
        ArchidektMenuTriggerButton(
            label = "${t("Gruppo", "Group")}: ${labelFor(selected)}",
            leadingIcon = Icons.Outlined.Layers,
            selected = isHighlighted,
            onClick = { menuExpanded = true },
        )
        ArchidektDropdownMenu(
            expanded = menuExpanded,
            onDismissRequest = { menuExpanded = false },
        ) {
            options.forEach { option ->
                val isSelected = option == selected
                DropdownMenuItem(
                    text = {
                        Text(
                            text = labelFor(option),
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                        )
                    },
                    trailingIcon = if (isSelected) {
                        {
                            Icon(
                                imageVector = Icons.Outlined.Check,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    } else {
                        null
                    },
                    onClick = {
                        menuExpanded = false
                        onSelect(option)
                    },
                )
            }
        }
    }
}

/**
 * Compact 32.dp-tall inline search field aligned with Material3 `FilterChip` toolbars.
 * Avoids the oversized 56.dp height of `OutlinedTextField` inside horizontal control rows.
 */
@Composable
fun CompactToolbarSearchField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
) {
    var isFocused by remember { mutableStateOf(false) }
    val borderColor = if (isFocused) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.outlineVariant
    }

    Surface(
        shape = ArchidektControlShape,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, borderColor),
        modifier = modifier.height(32.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 10.dp),
        ) {
            Icon(
                imageVector = Icons.Outlined.Search,
                contentDescription = null,
                tint = if (isFocused) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(15.dp),
            )
            Box(
                contentAlignment = Alignment.CenterStart,
                modifier = Modifier.weight(1f),
            ) {
                if (value.isEmpty()) {
                    Text(
                        text = placeholder,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    singleLine = true,
                    textStyle = MaterialTheme.typography.labelLarge.copy(
                        color = MaterialTheme.colorScheme.onSurface,
                    ),
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                    modifier = Modifier.onFocusChanged { isFocused = it.isFocused },
                )
            }
            if (value.isNotEmpty()) {
                Icon(
                    imageVector = Icons.Outlined.Close,
                    contentDescription = t("Pulisci", "Clear"),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .size(15.dp)
                        .clickable { onValueChange("") },
                )
            }
        }
    }
}
