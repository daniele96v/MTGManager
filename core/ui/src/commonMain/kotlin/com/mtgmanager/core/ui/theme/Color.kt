package com.mtgmanager.core.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import com.mtgmanager.core.model.AppAccentColor

// Calm, neutral charcoal surfaces (Archidekt-inspired) with restrained contrast
// so MTG card artwork, rarity gems, and mana pips naturally pop.
val DarkBackground = Color(0xFF131417)
val DarkSurface = Color(0xFF1A1B1F)
val DarkSurfaceVariant = Color(0xFF22242A)
val DarkSurfaceContainerHigh = Color(0xFF282A31)
val DarkOutline = Color(0xFF3C3E47)

// Pure Black OLED palette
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

val DarkOnSurface = Color(0xFFF3F4F6)
val DarkOnSurfaceVariant = Color(0xFFA6AAB6)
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
    surfaceContainerLowest = Color(0xFF0E0F12),
    surfaceContainerLow = Color(0xFF17181C),
    surfaceContainer = DarkSurface,
    surfaceContainerHigh = DarkSurfaceVariant,
    surfaceContainerHighest = DarkSurfaceContainerHigh,
    outline = DarkOutline,
    outlineVariant = Color(0xFF2E3038),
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

private data class AccentPaletteTokens(
    val primary: Color,
    val onPrimary: Color,
    val primaryContainer: Color,
    val onPrimaryContainer: Color,
    val secondary: Color,
    val onSecondary: Color,
    val secondaryContainer: Color,
    val onSecondaryContainer: Color,
)

private fun accentTokensFor(accent: AppAccentColor, isDark: Boolean): AccentPaletteTokens =
    if (isDark) {
        when (accent) {
            AppAccentColor.COBALT -> AccentPaletteTokens(
                primary = ArcanePrimaryDark,
                onPrimary = ArcaneOnPrimaryDark,
                primaryContainer = ArcanePrimaryContainerDark,
                onPrimaryContainer = ArcaneOnPrimaryContainerDark,
                secondary = GuildGoldDark,
                onSecondary = GuildOnGoldDark,
                secondaryContainer = GuildGoldContainerDark,
                onSecondaryContainer = GuildOnGoldContainerDark,
            )
            AppAccentColor.AMBER -> AccentPaletteTokens(
                primary = Color(0xFFF5A623),
                onPrimary = Color(0xFF241600),
                primaryContainer = Color(0xFF453009),
                onPrimaryContainer = Color(0xFFFFE0A3),
                secondary = Color(0xFFFFC259),
                onSecondary = Color(0xFF241600),
                secondaryContainer = Color(0xFF3D2B0B),
                onSecondaryContainer = Color(0xFFFFE5B5),
            )
            AppAccentColor.GOLD -> AccentPaletteTokens(
                primary = Color(0xFFD4B56A),
                onPrimary = Color(0xFF231A05),
                primaryContainer = Color(0xFF3E3317),
                onPrimaryContainer = Color(0xFFF6E6BC),
                secondary = Color(0xFFE3C884),
                onSecondary = Color(0xFF231A05),
                secondaryContainer = Color(0xFF382E15),
                onSecondaryContainer = Color(0xFFF4E6BF),
            )
            AppAccentColor.SAGE -> AccentPaletteTokens(
                primary = Color(0xFF8FC477),
                onPrimary = Color(0xFF0F2608),
                primaryContainer = Color(0xFF223B1B),
                onPrimaryContainer = Color(0xFFD6F5C8),
                secondary = Color(0xFFA8D494),
                onSecondary = Color(0xFF11290A),
                secondaryContainer = Color(0xFF1E3318),
                onSecondaryContainer = Color(0xFFDCF5D0),
            )
            AppAccentColor.TEAL -> AccentPaletteTokens(
                primary = Color(0xFF5DC4B8),
                onPrimary = Color(0xFF032622),
                primaryContainer = Color(0xFF143B37),
                onPrimaryContainer = Color(0xFFC2F5EE),
                secondary = Color(0xFF7ED4CA),
                onSecondary = Color(0xFF042925),
                secondaryContainer = Color(0xFF123330),
                onSecondaryContainer = Color(0xFFCCF7F2),
            )
            AppAccentColor.SLATE_BLUE -> AccentPaletteTokens(
                primary = Color(0xFF849BE0),
                onPrimary = Color(0xFF0C1A3D),
                primaryContainer = Color(0xFF232E52),
                onPrimaryContainer = Color(0xFFDCE4FF),
                secondary = Color(0xFF9FB2EB),
                onSecondary = Color(0xFF0E1C40),
                secondaryContainer = Color(0xFF1F2947),
                onSecondaryContainer = Color(0xFFE3EAFF),
            )
            AppAccentColor.LAVENDER -> AccentPaletteTokens(
                primary = Color(0xFFB59AE8),
                onPrimary = Color(0xFF210E47),
                primaryContainer = Color(0xFF362559),
                onPrimaryContainer = Color(0xFFEAE0FF),
                secondary = Color(0xFFC9B3F2),
                onSecondary = Color(0xFF24104A),
                secondaryContainer = Color(0xFF30214F),
                onSecondaryContainer = Color(0xFFEFE8FF),
            )
            AppAccentColor.CORAL -> AccentPaletteTokens(
                primary = Color(0xFFE09E8E),
                onPrimary = Color(0xFF33140D),
                primaryContainer = Color(0xFF4D2820),
                onPrimaryContainer = Color(0xFFFFE0D8),
                secondary = Color(0xFFEBB4A7),
                onSecondary = Color(0xFF36160E),
                secondaryContainer = Color(0xFF45241D),
                onSecondaryContainer = Color(0xFFFFE7E0),
            )
            AppAccentColor.MAGENTA -> AccentPaletteTokens(
                primary = Color(0xFFF04885),
                onPrimary = Color(0xFF3D0219),
                primaryContainer = Color(0xFF57142E),
                onPrimaryContainer = Color(0xFFFFD9E4),
                secondary = Color(0xFFF573A2),
                onSecondary = Color(0xFF40041B),
                secondaryContainer = Color(0xFF4D1229),
                onSecondaryContainer = Color(0xFFFFE0EB),
            )
            AppAccentColor.RUBY -> AccentPaletteTokens(
                primary = Color(0xFFEF5B40),
                onPrimary = Color(0xFF3B0B03),
                primaryContainer = Color(0xFF571C12),
                onPrimaryContainer = Color(0xFFFFDCD4),
                secondary = Color(0xFFF5816C),
                onSecondary = Color(0xFF3D0D05),
                secondaryContainer = Color(0xFF4D1910),
                onSecondaryContainer = Color(0xFFFFE4DE),
            )
            AppAccentColor.ORANGE -> AccentPaletteTokens(
                primary = Color(0xFFF28533),
                onPrimary = Color(0xFF331600),
                primaryContainer = Color(0xFF52280A),
                onPrimaryContainer = Color(0xFFFFE1C9),
                secondary = Color(0xFFF7A05E),
                onSecondary = Color(0xFF361802),
                secondaryContainer = Color(0xFF4A2409),
                onSecondaryContainer = Color(0xFFFFE8D6),
            )
        }
    } else {
        when (accent) {
            AppAccentColor.COBALT -> AccentPaletteTokens(
                primary = ArcanePrimaryLight,
                onPrimary = ArcaneOnPrimaryLight,
                primaryContainer = ArcanePrimaryContainerLight,
                onPrimaryContainer = ArcaneOnPrimaryContainerLight,
                secondary = GuildGoldLight,
                onSecondary = GuildOnGoldLight,
                secondaryContainer = GuildGoldContainerLight,
                onSecondaryContainer = GuildOnGoldContainerLight,
            )
            AppAccentColor.AMBER -> AccentPaletteTokens(
                primary = Color(0xFFB87200),
                onPrimary = Color(0xFFFFFFFF),
                primaryContainer = Color(0xFFFFE4B5),
                onPrimaryContainer = Color(0xFF331F00),
                secondary = Color(0xFF9C690B),
                onSecondary = Color(0xFFFFFFFF),
                secondaryContainer = Color(0xFFFFECC7),
                onSecondaryContainer = Color(0xFF332000),
            )
            AppAccentColor.GOLD -> AccentPaletteTokens(
                primary = Color(0xFF8A6D25),
                onPrimary = Color(0xFFFFFFFF),
                primaryContainer = Color(0xFFF5E7C4),
                onPrimaryContainer = Color(0xFF2B2006),
                secondary = Color(0xFF7B6020),
                onSecondary = Color(0xFFFFFFFF),
                secondaryContainer = Color(0xFFEFE0BA),
                onSecondaryContainer = Color(0xFF291E05),
            )
            AppAccentColor.SAGE -> AccentPaletteTokens(
                primary = Color(0xFF3E7B2C),
                onPrimary = Color(0xFFFFFFFF),
                primaryContainer = Color(0xFFD8F3CD),
                onPrimaryContainer = Color(0xFF0E2907),
                secondary = Color(0xFF4D853C),
                onSecondary = Color(0xFFFFFFFF),
                secondaryContainer = Color(0xFFDFF4D6),
                onSecondaryContainer = Color(0xFF102B09),
            )
            AppAccentColor.TEAL -> AccentPaletteTokens(
                primary = Color(0xFF0E7C73),
                onPrimary = Color(0xFFFFFFFF),
                primaryContainer = Color(0xFFC6F3EE),
                onPrimaryContainer = Color(0xFF022926),
                secondary = Color(0xFF1F8A81),
                onSecondary = Color(0xFFFFFFFF),
                secondaryContainer = Color(0xFFD0F5F0),
                onSecondaryContainer = Color(0xFF032B28),
            )
            AppAccentColor.SLATE_BLUE -> AccentPaletteTokens(
                primary = Color(0xFF445BA8),
                onPrimary = Color(0xFFFFFFFF),
                primaryContainer = Color(0xFFDCE4FF),
                onPrimaryContainer = Color(0xFF0F1D4A),
                secondary = Color(0xFF5268B5),
                onSecondary = Color(0xFFFFFFFF),
                secondaryContainer = Color(0xFFE3E9FF),
                onSecondaryContainer = Color(0xFF132152),
            )
            AppAccentColor.LAVENDER -> AccentPaletteTokens(
                primary = Color(0xFF6B49B5),
                onPrimary = Color(0xFFFFFFFF),
                primaryContainer = Color(0xFFEAE0FF),
                onPrimaryContainer = Color(0xFF220C4F),
                secondary = Color(0xFF7B5AC2),
                onSecondary = Color(0xFFFFFFFF),
                secondaryContainer = Color(0xFFEFE8FF),
                onSecondaryContainer = Color(0xFF281059),
            )
            AppAccentColor.CORAL -> AccentPaletteTokens(
                primary = Color(0xFFB35946),
                onPrimary = Color(0xFFFFFFFF),
                primaryContainer = Color(0xFFFFE0D8),
                onPrimaryContainer = Color(0xFF3D120A),
                secondary = Color(0xFFC26855),
                onSecondary = Color(0xFFFFFFFF),
                secondaryContainer = Color(0xFFFFE7E0),
                onSecondaryContainer = Color(0xFF42160D),
            )
            AppAccentColor.MAGENTA -> AccentPaletteTokens(
                primary = Color(0xFFC2185B),
                onPrimary = Color(0xFFFFFFFF),
                primaryContainer = Color(0xFFFFD9E5),
                onPrimaryContainer = Color(0xFF400018),
                secondary = Color(0xFFD12C6D),
                onSecondary = Color(0xFFFFFFFF),
                secondaryContainer = Color(0xFFFFE0EB),
                onSecondaryContainer = Color(0xFF45031C),
            )
            AppAccentColor.RUBY -> AccentPaletteTokens(
                primary = Color(0xFFC62828),
                onPrimary = Color(0xFFFFFFFF),
                primaryContainer = Color(0xFFFFDAD6),
                onPrimaryContainer = Color(0xFF410002),
                secondary = Color(0xFFD33F3A),
                onSecondary = Color(0xFFFFFFFF),
                secondaryContainer = Color(0xFFFFE2DF),
                onSecondaryContainer = Color(0xFF450504),
            )
            AppAccentColor.ORANGE -> AccentPaletteTokens(
                primary = Color(0xFFC75B08),
                onPrimary = Color(0xFFFFFFFF),
                primaryContainer = Color(0xFFFFE1C9),
                onPrimaryContainer = Color(0xFF3B1700),
                secondary = Color(0xFFD66B1A),
                onSecondary = Color(0xFFFFFFFF),
                secondaryContainer = Color(0xFFFFE7D4),
                onSecondaryContainer = Color(0xFF401A00),
            )
        }
    }

fun ColorScheme.withAccent(accent: AppAccentColor, isDark: Boolean): ColorScheme {
    if (accent == AppAccentColor.COBALT) return this
    val tokens = accentTokensFor(accent, isDark)
    return copy(
        primary = tokens.primary,
        onPrimary = tokens.onPrimary,
        primaryContainer = tokens.primaryContainer,
        onPrimaryContainer = tokens.onPrimaryContainer,
        secondary = tokens.secondary,
        onSecondary = tokens.onSecondary,
        secondaryContainer = tokens.secondaryContainer,
        onSecondaryContainer = tokens.onSecondaryContainer,
    )
}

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
    val isDark: Boolean = true,
    val metricHighlight: Color = Color(0xFFFA890D),
    val rarityCommon: Color = Color(0xFF9AA0A8),
    val rarityUncommon: Color = Color(0xFF94B4C9),
    val rarityRare: Color = Color(0xFFD9B25F),
    val rarityMythic: Color = Color(0xFFE86F35),
    val foilAccent: Color = Color(0xFFA78BFA),
    val etchedAccent: Color = Color(0xFFE3B354),
    val gameChangerAccent: Color = Color(0xFFA855F7),
    val gameChangerBg: Color = Color(0xFF2D1945),
) {
    fun bracketColors(level: Int): Triple<Color, Color, Color> = if (isDark) {
        when (level) {
            1 -> Triple(Color(0xFF153429), Color(0xFF6EE7B7), Color(0xFF285E4B))
            2 -> Triple(Color(0xFF132F3D), Color(0xFF67E8F9), Color(0xFF25556B))
            3 -> Triple(Color(0xFF1B2B4B), Color(0xFF93C5FD), Color(0xFF324F87))
            4 -> Triple(Color(0xFF3E2912), Color(0xFFFCD34D), Color(0xFF6E4B1F))
            else -> Triple(Color(0xFF421825), Color(0xFFFDA4AF), Color(0xFF7A2D45))
        }
    } else {
        when (level) {
            1 -> Triple(Color(0xFFDDF7EC), Color(0xFF0E6B47), Color(0xFF93DBBC))
            2 -> Triple(Color(0xFFDDF3FB), Color(0xFF0D5E7D), Color(0xFF8FD0E8))
            3 -> Triple(Color(0xFFE0ECFF), Color(0xFF1D4D99), Color(0xFF9ABCF2))
            4 -> Triple(Color(0xFFFFF0CF), Color(0xFF8A5400), Color(0xFFECC67A))
            else -> Triple(Color(0xFFFFE0E6), Color(0xFFA31630), Color(0xFFEEA3B2))
        }
    }

    fun categoryAccent(label: String): Color {
        val l = label.lowercase()
        return if (isDark) {
            when {
                l.contains("commander") || l.contains("comandant") -> Color(0xFFA78BFA)
                l.contains("companion") || l.contains("compagn") -> Color(0xFF818CF8)
                l.contains("creature") || l.contains("creatur") -> manaGreen
                l.contains("instant") || l.contains("istantan") -> manaBlue
                l.contains("sorcer") || l.contains("stregon") -> manaRed
                l.contains("artifact") || l.contains("artefatt") -> metricHighlight
                l.contains("enchant") || l.contains("incantes") -> Color(0xFFC084FC)
                l.contains("planeswalker") -> Color(0xFFF472B6)
                l.contains("land") || l.contains("terr") -> Color(0xFFA3A86E)
                l.contains("battle") || l.contains("battagl") -> Color(0xFFF59E0B)
                l.contains("sideboard") -> Color(0xFF64748B)
                l.contains("maybe") -> Color(0xFF71717A)
                else -> metricHighlight
            }
        } else {
            when {
                l.contains("commander") || l.contains("comandant") -> Color(0xFF6D28D9)
                l.contains("companion") || l.contains("compagn") -> Color(0xFF4F46E5)
                l.contains("creature") || l.contains("creatur") -> Color(0xFF1E7A45)
                l.contains("instant") || l.contains("istantan") -> Color(0xFF0E6B8A)
                l.contains("sorcer") || l.contains("stregon") -> Color(0xFFB8452A)
                l.contains("artifact") || l.contains("artefatt") -> Color(0xFFC96400)
                l.contains("enchant") || l.contains("incantes") -> Color(0xFF7E22CE)
                l.contains("planeswalker") -> Color(0xFFBE185D)
                l.contains("land") || l.contains("terr") -> Color(0xFF6B742E)
                l.contains("battle") || l.contains("battagl") -> Color(0xFFB45309)
                l.contains("sideboard") -> Color(0xFF475569)
                l.contains("maybe") -> Color(0xFF52525B)
                else -> metricHighlight
            }
        }
    }
}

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
    manaWhite = Color(0xFFFBF6D3),
    manaBlue = Color(0xFF96C4D4),
    manaBlack = Color(0xFFB0A8A3),
    manaRed = Color(0xFFD88F73),
    manaGreen = Color(0xFF93CBA4),
    manaColorless = Color(0xFF9AA0A8),
    isDark = true,
    metricHighlight = Color(0xFFFA890D),
    rarityCommon = Color(0xFF9AA0A8),
    rarityUncommon = Color(0xFF94B4C9),
    rarityRare = Color(0xFFD9B25F),
    rarityMythic = Color(0xFFE86F35),
    foilAccent = Color(0xFFA78BFA),
    etchedAccent = Color(0xFFE3B354),
    gameChangerAccent = Color(0xFFA855F7),
    gameChangerBg = Color(0xFF2D1945),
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
    manaWhite = Color(0xFFD9CC8E),
    manaBlue = Color(0xFF3E8AA6),
    manaBlack = Color(0xFF5E5654),
    manaRed = Color(0xFFC46445),
    manaGreen = Color(0xFF3B8C59),
    manaColorless = Color(0xFF7A828E),
    isDark = false,
    metricHighlight = Color(0xFFC96400),
    rarityCommon = Color(0xFF525866),
    rarityUncommon = Color(0xFF476D87),
    rarityRare = Color(0xFF9A7116),
    rarityMythic = Color(0xFFC24A16),
    foilAccent = Color(0xFF6D28D9),
    etchedAccent = Color(0xFF9C690B),
    gameChangerAccent = Color(0xFF7C3AED),
    gameChangerBg = Color(0xFFF3E8FF),
)
