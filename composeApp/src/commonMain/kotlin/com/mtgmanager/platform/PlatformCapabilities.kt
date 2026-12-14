package com.mtgmanager.platform

data class PlatformInfo(
    val name: String,
    val isDesktop: Boolean,
    val hasCameraScanner: Boolean,
    val quickSearchShortcutHint: String?,
)

expect fun getPlatformInfo(): PlatformInfo
