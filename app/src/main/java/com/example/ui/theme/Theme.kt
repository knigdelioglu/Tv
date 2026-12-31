package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme as TabletMaterialTheme
import androidx.compose.material3.darkColorScheme as tabletDarkColorScheme
import androidx.compose.material3.lightColorScheme as tabletLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.tv.material3.MaterialTheme as TvMaterialTheme
import androidx.tv.material3.darkColorScheme as tvDarkColorScheme
import androidx.tv.material3.lightColorScheme as tvLightColorScheme
import com.example.model.ThemeModePreference

@Immutable
data class BroadcastPalette(
    val isDark: Boolean,
    val background: Color,
    val surface: Color,
    val surfaceCard: Color,
    val surfaceElevated: Color,
    val outline: Color,
    val outlineSubtle: Color,
    val accent: Color,
    val accentContainer: Color,
    val accentSoft: Color,
    val onAccent: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val favorite: Color,
    val liveDot: Color,
    val liveBadgeBg: Color,
    val liveBadgeText: Color,
    val success: Color,
)

val DarkBroadcastPalette = BroadcastPalette(
    isDark = true,
    background = ObsidianBackground,
    surface = MidnightSurface,
    surfaceCard = SlateSurface,
    surfaceElevated = SlateSurfaceElevated,
    outline = SlateOutline,
    outlineSubtle = SlateOutlineSubtle,
    accent = BroadcastCyan,
    accentContainer = BroadcastCyanContainer,
    accentSoft = BroadcastCyanSoft,
    onAccent = InkOnCyan,
    textPrimary = InkPrimary,
    textSecondary = InkSecondary,
    textMuted = InkMuted,
    favorite = FavoriteGold,
    liveDot = LiveCrimson,
    liveBadgeBg = LiveCrimsonDark,
    liveBadgeText = InkPrimary,
    success = SignalEmerald,
)

val LightBroadcastPalette = BroadcastPalette(
    isDark = false,
    background = DaylightBackground,
    surface = DaylightSurface,
    surfaceCard = DaylightSurfaceVariant,
    surfaceElevated = DaylightSurfaceElevated,
    outline = DaylightOutline,
    outlineSubtle = DaylightOutlineSubtle,
    accent = BroadcastCyanLight,
    accentContainer = BroadcastCyanContainerLight,
    accentSoft = BroadcastCyanSoftLight,
    onAccent = InkOnCyanLight,
    textPrimary = InkPrimaryLight,
    textSecondary = InkSecondaryLight,
    textMuted = InkMutedLight,
    favorite = FavoriteGoldLight,
    liveDot = LiveCrimson,
    liveBadgeBg = LiveCrimsonLightBg,
    liveBadgeText = LiveCrimson,
    success = SignalEmeraldLight,
)

val LocalBroadcastPalette = staticCompositionLocalOf { DarkBroadcastPalette }

private val TabletDarkColorScheme = tabletDarkColorScheme(
    primary = BroadcastCyan,
    onPrimary = InkOnCyan,
    primaryContainer = BroadcastCyanContainer,
    onPrimaryContainer = BroadcastCyanSoft,
    secondary = SkyAccent,
    onSecondary = InkOnCyan,
    secondaryContainer = SlateSurfaceElevated,
    onSecondaryContainer = InkPrimary,
    tertiary = FavoriteGold,
    onTertiary = InkOnCyan,
    tertiaryContainer = FavoriteGoldContainer,
    onTertiaryContainer = FavoriteGold,
    background = ObsidianBackground,
    onBackground = InkPrimary,
    surface = MidnightSurface,
    onSurface = InkPrimary,
    surfaceVariant = SlateSurface,
    onSurfaceVariant = InkSecondary,
    surfaceContainerLowest = ObsidianBackground,
    surfaceContainerLow = MidnightSurface,
    surfaceContainer = SlateSurface,
    surfaceContainerHigh = SlateSurfaceElevated,
    surfaceContainerHighest = SlateOutline,
    outline = SlateOutline,
    outlineVariant = SlateOutlineSubtle,
    error = LiveCrimson,
    onError = InkPrimary,
    errorContainer = LiveCrimsonDark,
    onErrorContainer = InkPrimary,
)

private val TabletLightColorScheme = tabletLightColorScheme(
    primary = BroadcastCyanLight,
    onPrimary = InkOnCyanLight,
    primaryContainer = BroadcastCyanContainerLight,
    onPrimaryContainer = BroadcastCyanSoftLight,
    secondary = SkyAccentLight,
    onSecondary = InkOnCyanLight,
    secondaryContainer = DaylightSurfaceElevated,
    onSecondaryContainer = InkPrimaryLight,
    tertiary = FavoriteGoldLight,
    onTertiary = InkOnCyanLight,
    tertiaryContainer = FavoriteGoldContainerLight,
    onTertiaryContainer = FavoriteGoldLight,
    background = DaylightBackground,
    onBackground = InkPrimaryLight,
    surface = DaylightSurface,
    onSurface = InkPrimaryLight,
    surfaceVariant = DaylightSurfaceVariant,
    onSurfaceVariant = InkSecondaryLight,
    surfaceContainerLowest = DaylightSurface,
    surfaceContainerLow = DaylightBackground,
    surfaceContainer = DaylightSurfaceVariant,
    surfaceContainerHigh = DaylightSurfaceElevated,
    surfaceContainerHighest = DaylightOutline,
    outline = DaylightOutline,
    outlineVariant = DaylightOutlineSubtle,
    error = LiveCrimson,
    onError = InkOnCyanLight,
    errorContainer = LiveCrimsonLightBg,
    onErrorContainer = LiveCrimson,
)

private val TelevisionDarkColorScheme = tvDarkColorScheme(
    primary = BroadcastCyan,
    onPrimary = InkOnCyan,
    primaryContainer = BroadcastCyanContainer,
    onPrimaryContainer = BroadcastCyanSoft,
    secondary = SkyAccent,
    onSecondary = InkOnCyan,
    secondaryContainer = SlateSurfaceElevated,
    onSecondaryContainer = InkPrimary,
    tertiary = FavoriteGold,
    onTertiary = InkOnCyan,
    tertiaryContainer = FavoriteGoldContainer,
    onTertiaryContainer = FavoriteGold,
    background = ObsidianBackground,
    onBackground = InkPrimary,
    surface = MidnightSurface,
    onSurface = InkPrimary,
    surfaceVariant = SlateSurface,
    onSurfaceVariant = InkSecondary,
    border = SlateOutline,
    borderVariant = SlateOutlineSubtle,
    error = LiveCrimson,
    onError = InkPrimary,
    errorContainer = LiveCrimsonDark,
    onErrorContainer = InkPrimary,
)

private val TelevisionLightColorScheme = tvLightColorScheme(
    primary = BroadcastCyanLight,
    onPrimary = InkOnCyanLight,
    primaryContainer = BroadcastCyanContainerLight,
    onPrimaryContainer = BroadcastCyanSoftLight,
    secondary = SkyAccentLight,
    onSecondary = InkOnCyanLight,
    secondaryContainer = DaylightSurfaceElevated,
    onSecondaryContainer = InkPrimaryLight,
    tertiary = FavoriteGoldLight,
    onTertiary = InkOnCyanLight,
    tertiaryContainer = FavoriteGoldContainerLight,
    onTertiaryContainer = FavoriteGoldLight,
    background = DaylightBackground,
    onBackground = InkPrimaryLight,
    surface = DaylightSurface,
    onSurface = InkPrimaryLight,
    surfaceVariant = DaylightSurfaceVariant,
    onSurfaceVariant = InkSecondaryLight,
    border = DaylightOutline,
    borderVariant = DaylightOutlineSubtle,
    error = LiveCrimson,
    onError = InkOnCyanLight,
    errorContainer = LiveCrimsonLightBg,
    onErrorContainer = LiveCrimson,
)

@Composable
fun resolveIsDarkTheme(preference: ThemeModePreference): Boolean {
    return when (preference) {
        ThemeModePreference.DARK -> true
        ThemeModePreference.LIGHT -> false
        ThemeModePreference.SYSTEM -> isSystemInDarkTheme()
    }
}

@Composable
fun CanliTvTabletTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit,
) {
    val palette = if (darkTheme) DarkBroadcastPalette else LightBroadcastPalette
    CompositionLocalProvider(LocalBroadcastPalette provides palette) {
        TabletMaterialTheme(
            colorScheme = if (darkTheme) TabletDarkColorScheme else TabletLightColorScheme,
            typography = TabletTypography,
            content = content,
        )
    }
}

@Composable
fun CanliTvTelevisionTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit,
) {
    val palette = if (darkTheme) DarkBroadcastPalette else LightBroadcastPalette
    CompositionLocalProvider(LocalBroadcastPalette provides palette) {
        TvMaterialTheme(
            colorScheme = if (darkTheme) TelevisionDarkColorScheme else TelevisionLightColorScheme,
            typography = TelevisionTypography,
            content = content,
        )
    }
}
