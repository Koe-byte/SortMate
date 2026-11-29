package com.example.sortmate.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Immutable
data class EditorialTokens(
    val isDark: Boolean,
    val canvas: Color,
    val card: Color,
    val cardMuted: Color,
    val hero: Color,
    val heroTile: Color,
    val heroBorder: Color,
    val onHero: Color,
    val onHeroMuted: Color,
    val ink: Color,
    val inkMuted: Color,
    val hairline: Color,
    val pillActiveBg: Color,
    val pillActiveFg: Color,
    val pillInactiveBg: Color,
    val pillInactiveFg: Color,
    val ribbonFill: Color,
    val danger: Color,
    val success: Color,
)

private val LightEditorialTokens = EditorialTokens(
    isDark = false,
    canvas = CanvasLight,
    card = CardLight,
    cardMuted = CardMutedLight,
    hero = HeroBlack,
    heroTile = HeroTileDark,
    heroBorder = HeroBorderDark,
    onHero = HeroWhite,
    onHeroMuted = HeroMuted,
    ink = InkLight,
    inkMuted = InkMutedLight,
    hairline = HairlineLight,
    pillActiveBg = InkLight,
    pillActiveFg = CardLight,
    pillInactiveBg = CardMutedLight,
    pillInactiveFg = Color(0xFF52525B),
    ribbonFill = Color(0xFFE5E5E2),
    danger = DangerLight,
    success = SuccessTintLight,
)

private val DarkEditorialTokens = EditorialTokens(
    isDark = true,
    canvas = CanvasDark,
    card = CardDark,
    cardMuted = CardMutedDark,
    hero = HeroBlack,
    heroTile = HeroTileDark,
    heroBorder = HeroBorderDark,
    onHero = HeroWhite,
    onHeroMuted = HeroMuted,
    ink = InkDark,
    inkMuted = InkMutedDark,
    hairline = HairlineDark,
    pillActiveBg = InkDark,
    pillActiveFg = HeroBlack,
    pillInactiveBg = CardMutedDark,
    pillInactiveFg = InkMutedDark,
    ribbonFill = Color(0xFF27272A),
    danger = DangerDark,
    success = SuccessTintDark,
)

val LocalEditorialTokens = staticCompositionLocalOf { LightEditorialTokens }

object BentoSpacing {
    val ScreenHorizontal = 16.dp
    val GridGap = 14.dp
    val CardPadding = 20.dp
    val CardPaddingLarge = 22.dp
    val CardRadius = 26.dp
    val HeroRadius = 28.dp
    val SubTileRadius = 18.dp
}

private val LightColors = lightColorScheme(
    primary = InkLight,
    onPrimary = CardLight,
    primaryContainer = CardMutedLight,
    onPrimaryContainer = InkLight,
    secondary = Color(0xFF3F3F46),
    onSecondary = CardLight,
    secondaryContainer = CardMutedLight,
    onSecondaryContainer = InkLight,
    tertiary = InkMutedLight,
    onTertiary = CardLight,
    background = CanvasLight,
    onBackground = InkLight,
    surface = CardLight,
    onSurface = InkLight,
    surfaceVariant = CardMutedLight,
    onSurfaceVariant = InkMutedLight,
    outline = HairlineLight,
    error = DangerLight,
)

private val DarkColors = darkColorScheme(
    primary = InkDark,
    onPrimary = HeroBlack,
    primaryContainer = CardMutedDark,
    onPrimaryContainer = InkDark,
    secondary = Color(0xFFD4D4D8),
    onSecondary = HeroBlack,
    secondaryContainer = CardMutedDark,
    onSecondaryContainer = InkDark,
    tertiary = InkMutedDark,
    onTertiary = HeroBlack,
    background = CanvasDark,
    onBackground = InkDark,
    surface = CardDark,
    onSurface = InkDark,
    surfaceVariant = CardMutedDark,
    onSurfaceVariant = InkMutedDark,
    outline = HairlineDark,
    error = DangerDark,
)

@Composable
fun SortMateTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val tokens = if (darkTheme) DarkEditorialTokens else LightEditorialTokens
    CompositionLocalProvider(LocalEditorialTokens provides tokens) {
        MaterialTheme(
            colorScheme = if (darkTheme) DarkColors else LightColors,
            typography = SortMateTypography,
            content = content,
        )
    }
}
