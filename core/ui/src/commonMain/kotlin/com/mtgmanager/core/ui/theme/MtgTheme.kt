package com.mtgmanager.core.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import com.mtgmanager.core.model.AppThemeMode

val LocalMtgExtendedColors = staticCompositionLocalOf { MtgDarkExtendedColors }

object MtgTheme {
    val extendedColors: MtgExtendedColors
        @Composable
        @ReadOnlyComposable
        get() = LocalMtgExtendedColors.current
}

/**
 * Root Material 3 theme for MTGManager. Supports Dark, Pure Black OLED, Light, and System themes.
 */
@Composable
fun MtgManagerTheme(
    themeMode: AppThemeMode = AppThemeMode.DARK,
    content: @Composable () -> Unit,
) {
    val systemDark = isSystemInDarkTheme()
    val colorScheme = when (themeMode) {
        AppThemeMode.DARK -> MtgDarkColorScheme
        AppThemeMode.OLED -> MtgOledColorScheme
        AppThemeMode.LIGHT -> MtgLightColorScheme
        AppThemeMode.SYSTEM -> if (systemDark) MtgDarkColorScheme else MtgLightColorScheme
    }
    val useDarkExtended = when (themeMode) {
        AppThemeMode.DARK, AppThemeMode.OLED -> true
        AppThemeMode.LIGHT -> false
        AppThemeMode.SYSTEM -> systemDark
    }
    val extendedColors = if (useDarkExtended) MtgDarkExtendedColors else MtgLightExtendedColors

    CompositionLocalProvider(LocalMtgExtendedColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = MtgTypography,
            content = content,
        )
    }
}
