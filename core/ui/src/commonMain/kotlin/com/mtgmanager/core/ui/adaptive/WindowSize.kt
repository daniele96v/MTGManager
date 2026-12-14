package com.mtgmanager.core.ui.adaptive

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Responsive width breakpoints shared across Android phones, tablets, foldables, and Desktop windows.
 */
enum class WindowWidthClass {
    COMPACT,   // < 600dp (Android Portrait / Narrow window)
    MEDIUM,    // 600dp..839dp (Tablet / Compact Desktop)
    EXPANDED;  // >= 840dp (Desktop PC / Large Tablet Landscape -> Master-Detail)

    val supportsMasterDetail: Boolean
        get() = this == EXPANDED

    companion object {
        fun fromWidth(width: Dp): WindowWidthClass = when {
            width < 600.dp -> COMPACT
            width < 840.dp -> MEDIUM
            else -> EXPANDED
        }
    }
}

val LocalWindowWidthClass = staticCompositionLocalOf { WindowWidthClass.COMPACT }
