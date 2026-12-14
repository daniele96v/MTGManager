package com.mtgmanager.core.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

// EDHREC-inspired dark slate/charcoal hierarchy with crisp sky-cobalt & warm gold accents
val DarkBackground = Color(0xFF10141A)
val DarkSurface = Color(0xFF171D26)
val DarkSurfaceVariant = Color(0xFF202834)
val DarkSurfaceContainerHigh = Color(0xFF283241)
val DarkOutline = Color(0xFF344155)

val ArcanePrimaryDark = Color(0xFF56A8FF)
val ArcaneOnPrimaryDark = Color(0xFF06203C)
val ArcanePrimaryContainerDark = Color(0xFF1B3A5C)
val ArcaneOnPrimaryContainerDark = Color(0xFFD6EAFF)

val GuildGoldDark = Color(0xFFE6B95C)
val GuildOnGoldDark = Color(0xFF2D2005)
val GuildGoldContainerDark = Color(0xFF47340D)
val GuildOnGoldContainerDark = Color(0xFFFFE5B0)

val DarkOnSurface = Color(0xFFEDF2F8)
val DarkOnSurfaceVariant = Color(0xFF9AA8BC)
val DarkError = Color(0xFFFF7A85)
val DarkErrorContainer = Color(0xFF521822)

// Light palette
val LightBackground = Color(0xFFF4F6FA)
val LightSurface = Color(0xFFFFFFFF)
val LightSurfaceVariant = Color(0xFFE9EEF5)
val LightOutline = Color(0xFFCBD4E2)

val ArcanePrimaryLight = Color(0xFF1D63B8)
val ArcaneOnPrimaryLight = Color(0xFFFFFFFF)
val ArcanePrimaryContainerLight = Color(0xFFD9EAFF)
val ArcaneOnPrimaryContainerLight = Color(0xFF0A2A52)

val GuildGoldLight = Color(0xFF9E6B0C)
val GuildOnGoldLight = Color(0xFFFFFFFF)
val GuildGoldContainerLight = Color(0xFFFFEBC2)
val GuildOnGoldContainerLight = Color(0xFF332000)

val LightOnSurface = Color(0xFF141923)
val LightOnSurfaceVariant = Color(0xFF525E75)
val LightError = Color(0xFFC62839)
val LightErrorContainer = Color(0xFFFFDCE0)

val MtgDarkColorScheme = darkColorScheme(
    primary = ArcanePrimaryDark,
    onPrimary = ArcaneOnPrimaryDark,
    primaryContainer = ArcanePrimaryContainerDark,
    onPrimaryContainer = ArcaneOnPrimaryContainerDark,
    secondary = GuildGoldDark,
    onSecondary = GuildOnGoldDark,
    secondaryContainer = GuildGoldContainerDark,
    onSecondaryContainer = GuildOnGoldContainerDark,
    tertiary = Color(0xFF4FD1C5),
    onTertiary = Color(0xFF042624),
    background = DarkBackground,
    onBackground = DarkOnSurface,
    surface = DarkSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkOnSurfaceVariant,
    surfaceContainerLowest = Color(0xFF0A0D13),
    surfaceContainerLow = Color(0xFF111620),
    surfaceContainer = DarkSurface,
    surfaceContainerHigh = DarkSurfaceVariant,
    surfaceContainerHighest = DarkSurfaceContainerHigh,
    outline = DarkOutline,
    outlineVariant = Color(0xFF242D3F),
    error = DarkError,
    onError = Color(0xFF3D060D),
    errorContainer = DarkErrorContainer,
    onErrorContainer = Color(0xFFFFD9DC),
)

val MtgLightColorScheme = lightColorScheme(
    primary = ArcanePrimaryLight,
    onPrimary = ArcaneOnPrimaryLight,
    primaryContainer = ArcanePrimaryContainerLight,
    onPrimaryContainer = ArcaneOnPrimaryContainerLight,
    secondary = GuildGoldLight,
    onSecondary = GuildOnGoldLight,
    secondaryContainer = GuildGoldContainerLight,
    onSecondaryContainer = GuildOnGoldContainerLight,
    tertiary = Color(0xFF0F766E),
    onTertiary = Color(0xFFFFFFFF),
    background = LightBackground,
    onBackground = LightOnSurface,
    surface = LightSurface,
    onSurface = LightOnSurface,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightOnSurfaceVariant,
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF9FAFD),
    surfaceContainer = Color(0xFFF2F4F9),
    surfaceContainerHigh = LightSurfaceVariant,
    surfaceContainerHighest = Color(0xFFE3E7F0),
    outline = LightOutline,
    outlineVariant = Color(0xFFDFE4EE),
    error = LightError,
    onError = Color(0xFFFFFFFF),
    errorContainer = LightErrorContainer,
    onErrorContainer = Color(0xFF470810),
)

@Immutable
data class MtgExtendedColors(
    val legalBg: Color,
    val legalFg: Color,
    val restrictedBg: Color,
    val restrictedFg: Color,
    val bannedBg: Color,
    val bannedFg: Color,
    val notLegalBg: Color,
    val notLegalFg: Color,
    val priceTrendBg: Color,
    val priceTrendFg: Color,
    val manaWhite: Color,
    val manaBlue: Color,
    val manaBlack: Color,
    val manaRed: Color,
    val manaGreen: Color,
    val manaColorless: Color,
)

val MtgDarkExtendedColors = MtgExtendedColors(
    legalBg = Color(0xFF123626),
    legalFg = Color(0xFF5CE0A0),
    restrictedBg = Color(0xFF3E2D0F),
    restrictedFg = Color(0xFFF6C453),
    bannedBg = Color(0xFF47151D),
    bannedFg = Color(0xFFFF7A85),
    notLegalBg = Color(0xFF232A38),
    notLegalFg = Color(0xFF93A1B8),
    priceTrendBg = Color(0xFF172C3D),
    priceTrendFg = Color(0xFF6CC7FF),
    manaWhite = Color(0xFFF8F2D6),
    manaBlue = Color(0xFF4EA8DE),
    manaBlack = Color(0xFF594D6E),
    manaRed = Color(0xFFE76F51),
    manaGreen = Color(0xFF4CAF75),
    manaColorless = Color(0xFF9AA3B0),
)

val MtgLightExtendedColors = MtgExtendedColors(
    legalBg = Color(0xFFDDF7E8),
    legalFg = Color(0xFF116B3E),
    restrictedBg = Color(0xFFFFF0CC),
    restrictedFg = Color(0xFF8C5A00),
    bannedBg = Color(0xFFFFDFE3),
    bannedFg = Color(0xFFA81D2B),
    notLegalBg = Color(0xFFE8ECF4),
    notLegalFg = Color(0xFF556075),
    priceTrendBg = Color(0xFFDFEFFC),
    priceTrendFg = Color(0xFF0E5E99),
    manaWhite = Color(0xFFF3E8B8),
    manaBlue = Color(0xFF2B87C5),
    manaBlack = Color(0xFF463B59),
    manaRed = Color(0xFFD65134),
    manaGreen = Color(0xFF2F8F57),
    manaColorless = Color(0xFF8892A0),
)
