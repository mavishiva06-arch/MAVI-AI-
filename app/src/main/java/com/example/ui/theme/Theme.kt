package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.data.model.ThemeMode

@Immutable
data class MaviExtendedColors(
    val userBubbleStart: Color,
    val userBubbleEnd: Color,
    val assistantCard: Color,
    val codeBlockBackground: Color,
    val codeBlockHeader: Color,
    val subtleBorder: Color,
    val sidebarBackground: Color,
    val composerBackground: Color,
    val previewBannerBg: Color,
    val previewBannerText: Color,
    val brandAccent: Color,
    val secondaryGlow: Color
)

val LocalMaviExtendedColors = staticCompositionLocalOf {
    MaviExtendedColors(
        userBubbleStart = VividViolet,
        userBubbleEnd = CobaltBlue,
        assistantCard = DeepNavy,
        codeBlockBackground = ObsidianBlack,
        codeBlockHeader = IndigoSurface,
        subtleBorder = IndigoBorderDark,
        sidebarBackground = MidnightBlue,
        composerBackground = DeepNavy,
        previewBannerBg = DeepRoyalPurple,
        previewBannerText = SoftLavender,
        brandAccent = ElectricPurple,
        secondaryGlow = SapphireBlue
    )
}

private val MaviDarkColorScheme = darkColorScheme(
    primary = ElectricPurple,
    onPrimary = CrispWhite,
    primaryContainer = DeepRoyalPurple,
    onPrimaryContainer = SoftLavender,
    secondary = SapphireBlue,
    onSecondary = ObsidianBlack,
    secondaryContainer = IndigoElevated,
    onSecondaryContainer = GhostWhite,
    tertiary = CobaltBlue,
    onTertiary = CrispWhite,
    background = ObsidianBlack,
    onBackground = GhostWhite,
    surface = MidnightBlue,
    onSurface = GhostWhite,
    surfaceVariant = IndigoSurface,
    onSurfaceVariant = SlateMutedDark,
    surfaceContainerLowest = ObsidianBlack,
    surfaceContainerLow = MidnightBlue,
    surfaceContainer = DeepNavy,
    surfaceContainerHigh = IndigoSurface,
    surfaceContainerHighest = IndigoElevated,
    outline = IndigoBorderDark,
    outlineVariant = IndigoSurface,
    error = ErrorRedDark,
    onError = ObsidianBlack
)

private val MaviLightColorScheme = lightColorScheme(
    primary = VividViolet,
    onPrimary = PureWhite,
    primaryContainer = SoftIndigoContainer,
    onPrimaryContainer = DeepNavyText,
    secondary = CobaltBlue,
    onSecondary = PureWhite,
    secondaryContainer = IceIndigo,
    onSecondaryContainer = DeepNavyText,
    tertiary = ElectricPurple,
    onTertiary = PureWhite,
    background = AlabasterWhite,
    onBackground = DeepNavyText,
    surface = PureWhite,
    onSurface = DeepNavyText,
    surfaceVariant = IceIndigo,
    onSurfaceVariant = SlateMutedLight,
    surfaceContainerLowest = PureWhite,
    surfaceContainerLow = AlabasterWhite,
    surfaceContainer = IceIndigo,
    surfaceContainerHigh = SoftIndigoContainer,
    surfaceContainerHighest = IndigoBorderLight,
    outline = IndigoBorderLight,
    outlineVariant = IceIndigo,
    error = ErrorRedLight,
    onError = PureWhite
)

private val MaviDarkExtended = MaviExtendedColors(
    userBubbleStart = VividViolet,
    userBubbleEnd = CobaltBlue,
    assistantCard = DeepNavy,
    codeBlockBackground = ObsidianBlack,
    codeBlockHeader = IndigoSurface,
    subtleBorder = IndigoBorderDark,
    sidebarBackground = MidnightBlue,
    composerBackground = DeepNavy,
    previewBannerBg = Color(0xFF1D1340),
    previewBannerText = SoftLavender,
    brandAccent = ElectricPurple,
    secondaryGlow = SapphireBlue
)

private val MaviLightExtended = MaviExtendedColors(
    userBubbleStart = Color(0xFF4F46E5),
    userBubbleEnd = VividViolet,
    assistantCard = PureWhite,
    codeBlockBackground = Color(0xFF0F172A),
    codeBlockHeader = Color(0xFF1E293B),
    subtleBorder = IndigoBorderLight,
    sidebarBackground = IceIndigo,
    composerBackground = PureWhite,
    previewBannerBg = SoftIndigoContainer,
    previewBannerText = Color(0xFF3730A3),
    brandAccent = VividViolet,
    secondaryGlow = CobaltBlue
)

val MaviShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

object MaviTheme {
    val extended: MaviExtendedColors
        @Composable get() = LocalMaviExtendedColors.current
}

@Composable
fun MaviAiTheme(
    themeMode: ThemeMode = ThemeMode.DARK,
    content: @Composable () -> Unit
) {
    val isDark = when (themeMode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }

    val colorScheme = if (isDark) MaviDarkColorScheme else MaviLightColorScheme
    val extendedColors = if (isDark) MaviDarkExtended else MaviLightExtended

    CompositionLocalProvider(LocalMaviExtendedColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            shapes = MaviShapes,
            content = content
        )
    }
}
