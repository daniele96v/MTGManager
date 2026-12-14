package com.mtgmanager.platform

actual fun getPlatformInfo(): PlatformInfo {
    val osName = System.getProperty("os.name").orEmpty()
    val isMac = osName.contains("mac", ignoreCase = true)
    return PlatformInfo(
        name = "Desktop ($osName · Java ${System.getProperty("java.version").orEmpty()})",
        isDesktop = true,
        hasCameraScanner = false,
        quickSearchShortcutHint = if (isMac) "⌘K" else "Ctrl+K",
    )
}
