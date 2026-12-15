package com.mtgmanager.core.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

// ManaBox-inspired calm, elemental neutral charcoal surfaces with a single refined accent
// so card artworks, rarity icons, and mana pips naturally stand out.
val DarkBackground = Color(0xFF0E1014)
val DarkSurface = Color(0xFF15181F)
val DarkSurfaceVariant = Color(0xFF1D212B)
val DarkSurfaceContainerHigh = Color(0xFF252A36)
val DarkOutline = Color(0xFF2F3646)

// Pure Black OLED palette (ManaBox OLED theme)
val OledBackground = Color(0xFF000000)
val OledSurface = Color(0xFF0C0E13)
val OledSurfaceVariant = Color(0xFF141821)
val OledSurfaceContainerHigh = Color(0xFF1C212D)
val OledOutline = Color(0xFF272D3B)

val ArcanePrimaryDark = Color(0xFF5B93F5)
val ArcaneOnPrimaryDark = Color(0xFF061B38)
val ArcanePrimaryContainerDark = Color(0xFF193052)
val ArcaneOnPrimaryContainerDark = Color(0xFFD6E6FF)

val GuildGoldDark = Color(0xFFE3B354)
val GuildOnGoldDark = Color(0xFF2B1E04)
val GuildGoldContainerDark = Color(0xFF3E2E0D)
val GuildOnGoldContainerDark = Color(0xFFFFE4AE)

val DarkOnSurface = Color(0xFFECEFF4)
val DarkOnSurfaceVariant = Color(0xFF94A0B4)
val DarkError = Color(0xFFFF7A85)
val DarkErrorContainer = Color(0xFF4A1620)

// Clean minimalist Light palette
val LightBackground = Color(0xFFF6F7F9)
val LightSurface = Color(0xFFFFFFFF)
val LightSurfaceVariant = Color(0xFFECEFF4)
val LightOutline = Color(0xFFD0D7E2)

val ArcanePrimaryLight = Color(0xFF2264C2)
val ArcaneOnPrimaryLight = Color(0xFFFFFFFF)
val ArcanePrimaryContainerLight = Color(0xFFDCEBFF)
val ArcaneOnPrimaryContainerLight = Color(0xFF092852)

val GuildGoldLight = Color(0xFF9C690B)
val GuildOnGoldLight = Color(0xFFFFFFFF)
val GuildGoldContainerLight = Color(0xFFFFEBC2)
val GuildOnGoldContainerLight = Color(0xFF332000)

val LightOnSurface = Color(0xFF131720)
val LightOnSurfaceVariant = Color(0xFF586377)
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
    tertiary = Color(0xFF4ECDC4),
    onTertiary = Color(0xFF042624),
    background = DarkBackground,
    onBackground = DarkOnSurface,
    surface = DarkSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkOnSurfaceVariant,
    surfaceContainerLowest = Color(0xFF090B0E),
    surfaceContainerLow = Color(0xFF12151B),
    surfaceContainer = DarkSurface,
    surfaceContainerHigh = DarkSurfaceVariant,
    surfaceContainerHighest = DarkSurfaceContainerHigh,
    outline = DarkOutline,
    outlineVariant = Color(0xFF212632),
    error = DarkError,
    onError = Color(0xFF3D060D),
    errorContainer = DarkErrorContainer,
    onErrorContainer = Color(0xFFFFD9DC),
)

val MtgOledColorScheme = darkColorScheme(
    primary = ArcanePrimaryDark,
    onPrimary = ArcaneOnPrimaryDark,
    primaryContainer = ArcanePrimaryContainerDark,
    onPrimaryContainer = ArcaneOnPrimaryContainerDark,
    secondary = GuildGoldDark,
    onSecondary = GuildOnGoldDark,
    secondaryContainer = GuildGoldContainerDark,
    onSecondaryContainer = GuildOnGoldContainerDark,
    tertiary = Color(0xFF4ECDC4),
    onTertiary = Color(0xFF042624),
    background = OledBackground,
    onBackground = DarkOnSurface,
    surface = OledSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = OledSurfaceVariant,
    onSurfaceVariant = DarkOnSurfaceVariant,
    surfaceContainerLowest = Color(0xFF000000),
    surfaceContainerLow = Color(0xFF080A0E),
    surfaceContainer = OledSurface,
    surfaceContainerHigh = OledSurfaceVariant,
    surfaceContainerHighest = OledSurfaceContainerHigh,
    outline = OledOutline,
    outlineVariant = Color(0xFF1B202B),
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
    surfaceContainerLow = Color(0xFFFAFBFD),
    surfaceContainer = Color(0xFFF2F4F8),
    surfaceContainerHigh = LightSurfaceVariant,
    surfaceContainerHighest = Color(0xFFE4E8F0),
    outline = LightOutline,
    outlineVariant = Color(0xFFE3E7F0),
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
    legalBg = Color(0xFF123325),
    legalFg = Color(0xFF56DC9C),
    restrictedBg = Color(0xFF3B2B0E),
    restrictedFg = Color(0xFFF2BF4E),
    bannedBg = Color(0xFF45161E),
    bannedFg = Color(0xFFFF7A85),
    notLegalBg = Color(0xFF202531),
    notLegalFg = Color(0xFF909DB3),
    priceTrendBg = Color(0xFF16263A),
    priceTrendFg = Color(0xFF72B8FF),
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
