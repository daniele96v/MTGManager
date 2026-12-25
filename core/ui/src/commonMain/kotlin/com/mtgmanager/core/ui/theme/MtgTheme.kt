package com.mtgmanager.core.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import com.mtgmanager.core.model.AppAccentColor
import com.mtgmanager.core.model.AppLocalization
import com.mtgmanager.core.model.AppThemeMode
import com.mtgmanager.core.model.ResolvedAppLanguage
import com.mtgmanager.core.ui.i18n.LocalAppLanguage

val LocalMtgExtendedColors = staticCompositionLocalOf { MtgDarkExtendedColors }

object MtgTheme {
    val extendedColors: MtgExtendedColors
        @Composable
        @ReadOnlyComposable
        get() = LocalMtgExtendedColors.current
}

/**
 * Root Material 3 theme for MTGManager. Supports Dark, Pure Black OLED, Light, and System themes
 * paired with user-selectable accent color palettes.
 */
@Composable
fun MtgManagerTheme(
    themeMode: AppThemeMode = AppThemeMode.DARK,
    accentColor: AppAccentColor = AppAccentColor.COBALT,
    language: ResolvedAppLanguage = AppLocalization.current,
    content: @Composable () -> Unit,
) {
    AppLocalization.setResolved(language)
    val systemDark = isSystemInDarkTheme()
    val useDark = when (themeMode) {
        AppThemeMode.DARK, AppThemeMode.OLED -> true
        AppThemeMode.LIGHT -> false
        AppThemeMode.SYSTEM -> systemDark
    }
    val baseColorScheme = when (themeMode) {
        AppThemeMode.DARK -> MtgDarkColorScheme
        AppThemeMode.OLED -> MtgOledColorScheme
        AppThemeMode.LIGHT -> MtgLightColorScheme
        AppThemeMode.SYSTEM -> if (systemDark) MtgDarkColorScheme else MtgLightColorScheme
    }
    val colorScheme = baseColorScheme.withAccent(accentColor, isDark = useDark)
    val extendedColors = if (useDark) MtgDarkExtendedColors else MtgLightExtendedColors

    CompositionLocalProvider(
        LocalMtgExtendedColors provides extendedColors,
        LocalAppLanguage provides language,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = MtgTypography,
            shapes = MtgShapes,
            content = content,
        )
    }
}
