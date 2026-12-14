package com.mtgmanager.platform

import android.os.Build

actual fun getPlatformInfo(): PlatformInfo = PlatformInfo(
    name = "Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})",
    isDesktop = false,
    hasCameraScanner = true,
    quickSearchShortcutHint = null,
)
