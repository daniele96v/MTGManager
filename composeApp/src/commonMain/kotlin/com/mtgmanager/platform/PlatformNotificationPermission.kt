package com.mtgmanager.platform

import androidx.compose.runtime.Composable

/**
 * Returns a helper that requests notification permission when needed (Android 13+)
 * so background sync progress can be displayed in the notification shade, then always
 * invokes [onReady] regardless of whether notifications are granted or declined.
 */
@Composable
expect fun rememberNotificationPermissionRequester(): (onReady: () -> Unit) -> Unit
