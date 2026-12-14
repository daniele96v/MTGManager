package com.mtgmanager.core.ui.adaptive

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/**
 * Reusable Master-Detail layout:
 * - On EXPANDED (Desktop / large tablet): side-by-side master list and detail pane.
 * - On COMPACT / MEDIUM: displays detail pane when [hasSelection] is true, otherwise master pane.
 */
@Composable
fun MasterDetailLayout(
    hasSelection: Boolean,
    masterWeight: Float = 0.56f,
    modifier: Modifier = Modifier,
    masterPane: @Composable () -> Unit,
    detailPane: @Composable () -> Unit,
) {
    val widthClass = LocalWindowWidthClass.current
    if (widthClass.supportsMasterDetail) {
        Row(modifier = modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .weight(masterWeight)
                    .fillMaxHeight(),
            ) {
                masterPane()
            }
            VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Box(
                modifier = Modifier
                    .weight(1f - masterWeight)
                    .fillMaxHeight(),
            ) {
                detailPane()
            }
        }
    } else {
        Box(modifier = modifier.fillMaxSize()) {
            if (hasSelection) {
                detailPane()
            } else {
                masterPane()
            }
        }
    }
}
