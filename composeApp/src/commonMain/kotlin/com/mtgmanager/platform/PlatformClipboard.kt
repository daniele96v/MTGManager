package com.mtgmanager.platform

import androidx.compose.runtime.Composable

@Composable
expect fun rememberClipboardCopier(): (String) -> Unit
