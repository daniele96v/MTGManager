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
 * Root Material 3 theme for MTGManager. Defaults to Dark mode across Android & Desktop.
 */
@Composable
fun MtgManagerTheme(
    themeMode: AppThemeMode = AppThemeMode.DARK,
    content: @Composable () -> Unit,
) {
    val useDark = when (themeMode) {
        AppThemeMode.DARK -> true
        AppThemeMode.LIGHT -> false
        AppThemeMode.SYSTEM -> isSystemInDarkTheme()
    }

    val colorScheme = if (useDark) MtgDarkColorScheme else MtgLightColorScheme
    val extendedColors = if (useDark) MtgDarkExtendedColors else MtgLightExtendedColors

    CompositionLocalProvider(LocalMtgExtendedColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = MtgTypography,
            content = content,
        )
    }
}
