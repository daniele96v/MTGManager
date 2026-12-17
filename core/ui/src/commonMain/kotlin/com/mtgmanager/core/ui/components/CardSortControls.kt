package com.mtgmanager.core.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Sort
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowDropDown
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.mtgmanager.core.model.CardSortOption
import com.mtgmanager.core.ui.i18n.currentAppLanguage
import com.mtgmanager.core.ui.i18n.t

/**
 * ManaBox-inspired Sort criterion dropdown + Asc/Desc direction toggle.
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

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        modifier = modifier,
    ) {
        Box {
            FilterChip(
                selected = sortBy != CardSortOption.DATE_ADDED,
                onClick = { menuExpanded = true },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.Sort,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                },
                label = { Text("${t("Ordina", "Sort")}: ${sortBy.localizedShortLabel(lang)}") },
                trailingIcon = {
                    Icon(
                        imageVector = Icons.Outlined.ArrowDropDown,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                },
            )
            DropdownMenu(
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

        FilterChip(
            selected = false,
            onClick = { onSortChange(sortBy, !ascending) },
            leadingIcon = {
                Icon(
                    imageVector = if (ascending) Icons.Outlined.ArrowUpward else Icons.Outlined.ArrowDownward,
                    contentDescription = if (ascending) t("Ordine crescente", "Ascending order") else t("Ordine decrescente", "Descending order"),
                    modifier = Modifier.size(15.dp),
                )
            },
            label = { Text(if (ascending) t("Cresc.", "Asc.") else t("Decresc.", "Desc.")) },
        )
    }
}

/**
 * ManaBox-inspired Group By dropdown chip reusable for both Collection and Deck grouping enums.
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
        FilterChip(
            selected = isHighlighted,
            onClick = { menuExpanded = true },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Outlined.Layers,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                )
            },
            label = { Text("${t("Gruppo", "Group")}: ${labelFor(selected)}") },
            trailingIcon = {
                Icon(
                    imageVector = Icons.Outlined.ArrowDropDown,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
            },
        )
        DropdownMenu(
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
