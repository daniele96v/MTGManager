package com.mtgmanager.platform

import androidx.compose.runtime.Composable

/**
 * Platform-aware system Back gesture/button handler:
 * - Android: hooks into `androidx.activity.compose.BackHandler` (supports Pixel swipe-back & hardware back).
 * - Desktop: no-op.
 */
@Composable
expect fun PlatformBackHandler(
    enabled: Boolean = true,
    onBack: () -> Unit,
)
