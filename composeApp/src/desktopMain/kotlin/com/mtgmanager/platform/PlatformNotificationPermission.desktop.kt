package com.mtgmanager.platform

import androidx.compose.runtime.Composable

@Composable
actual fun rememberNotificationPermissionRequester(): (onReady: () -> Unit) -> Unit = { onReady ->
    onReady()
}
