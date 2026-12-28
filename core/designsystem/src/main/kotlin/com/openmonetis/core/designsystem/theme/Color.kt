package com.openmonetis.core.designsystem.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp

@Immutable
data class OpenMonetisColors(
    val isDark: Boolean,
    val background: Color,
    val foreground: Color,
    val card: Color,
    val cardForeground: Color,
    val popover: Color,
    val primary: Color,
    val primaryForeground: Color,
    val secondary: Color,
    val secondaryForeground: Color,
    val muted: Color,
    val mutedForeground: Color,
    val accent: Color,
    val accentForeground: Color,
    val destructive: Color,
    val info: Color,
    val success: Color,
    val teal: Color,
    val warning: Color,
    val brand: Color,
    val brandStrong: Color,
    val brandForeground: Color,
    val border: Color,
    val input: Color,
    val material: Color,
    val chartIncome: Color,
    val chartExpense: Color,
    val chartBalance: Color,
    val budgetRuleWants: Color,
    val heroAtmosphereTint: Color,
    val heroAtmosphereOuter: Color,
)

/**
 * Exact sRGB conversion of `openmonetis-light` from `openmonetis-v2/apps/web/src/styles/palettes/openmonetis.css`.
 */
val OpenMonetisLightColors = OpenMonetisColors(
    isDark = false,
    background = Color(0xFFF6F4F1),
    foreground = Color(0xFF3F2508),
    card = Color(0xFFFAF9F8),
    cardForeground = Color(0xFF3F2508),
    popover = Color(0xFFFAF9F8),
    primary = Color(0xFFFC941D),
    primaryForeground = Color(0xFF3F2508),
    secondary = Color(0xFFF0EDE8),
    secondaryForeground = Color(0xFF3F2508),
    muted = Color(0xFFF0EDE8),
    mutedForeground = Color(0xFF73604B),
    accent = Color(0xFFFAEBD9),
    accentForeground = Color(0xFF3F2508),
    destructive = Color(0xFFD72204),
    info = Color(0xFF2D639E),
    success = Color(0xFF287A50),
    teal = Color(0xFF097C71),
    warning = Color(0xFF8E5411),
    brand = Color(0xFFFC941D),
    brandStrong = Color(0xFF945711),
    brandForeground = Color(0xFF3F2508),
    border = Color(0x1A242424),
    input = Color(0xFFD1CAC3),
    material = Color(0xC7F6F4F1),
    chartIncome = Color(0xFF287A50),
    chartExpense = Color(0xFFD72204),
    chartBalance = Color(0xFF257DDF),
    budgetRuleWants = Color(0xFFB72C94),
    heroAtmosphereTint = Color(0xFFFC941D),
    // Web `color-mix(in oklab, var(--brand) 60%, var(--background))`; `lerp` also mixes in Oklab.
    heroAtmosphereOuter = lerp(Color(0xFFF6F4F1), Color(0xFFFC941D), 0.6f),
)

/**
 * Exact sRGB conversion of `openmonetis-dark` from `openmonetis-v2/apps/web/src/styles/palettes/openmonetis.css`.
 */
val OpenMonetisDarkColors = OpenMonetisColors(
    isDark = true,
    background = Color(0xFF1B1917),
    foreground = Color(0xFFEBE7E2),
    card = Color(0xFF252220),
    cardForeground = Color(0xFFEBE7E2),
    popover = Color(0xFF201E1B),
    primary = Color(0xFFEB954E),
    primaryForeground = Color(0xFF3F2508),
    secondary = Color(0xFF35322F),
    secondaryForeground = Color(0xFFEBE7E2),
    muted = Color(0xFF2F2C29),
    mutedForeground = Color(0xFFB2ADA9),
    accent = Color(0xFF3C2F22),
    accentForeground = Color(0xFFEBE7E2),
    destructive = Color(0xFFE57669),
    info = Color(0xFF96AEF7),
    success = Color(0xFF6CB57D),
    teal = Color(0xFF60C5BC),
    warning = Color(0xFFEBB672),
    brand = Color(0xFFEB954E),
    brandStrong = Color(0xFFEB954E),
    brandForeground = Color(0xFF3F2508),
    border = Color(0x1FEBE7E2),
    input = Color(0x38EBE7E2),
    material = Color(0xCC1B1917),
    chartIncome = Color(0xFF6CB57D),
    chartExpense = Color(0xFFE57669),
    chartBalance = Color(0xFF8FA7F4),
    budgetRuleWants = Color(0xFFE68ED0),
    // Matches web `.dark[data-palette="openmonetis-dark"] .dashboard-atmosphere` (`--palette-blue`)
    heroAtmosphereTint = Color(0xFF257DDF),
    heroAtmosphereOuter = Color(0xFF257DDF),
)

/**
 * App-only AMOLED variant of `openmonetis-dark`: pure black canvas with slightly lifted
 * surfaces so cards and sheets keep their hierarchy. Accent/semantic colors are unchanged.
 */
val OpenMonetisAmoledColors = OpenMonetisDarkColors.copy(
    background = Color(0xFF000000),
    card = Color(0xFF121110),
    popover = Color(0xFF0C0B0A),
    secondary = Color(0xFF242220),
    muted = Color(0xFF1C1A18),
    accent = Color(0xFF2A2018),
    material = Color(0xCC000000),
)

internal fun OpenMonetisColors.toMaterialColorScheme(): ColorScheme = if (isDark) {
    darkColorScheme(
        primary = primary,
        onPrimary = primaryForeground,
        primaryContainer = accent,
        onPrimaryContainer = foreground,
        secondary = secondary,
        onSecondary = secondaryForeground,
        secondaryContainer = muted,
        onSecondaryContainer = foreground,
        tertiary = teal,
        onTertiary = background,
        background = background,
        onBackground = foreground,
        surface = card,
        onSurface = cardForeground,
        surfaceVariant = muted,
        onSurfaceVariant = mutedForeground,
        surfaceContainerLowest = if (background == Color.Black) Color.Black else Color(0xFF13110F),
        surfaceContainerLow = popover,
        surfaceContainer = card,
        surfaceContainerHigh = muted,
        surfaceContainerHighest = secondary,
        outline = input,
        outlineVariant = border,
        error = destructive,
        onError = Color(0xFF1B1917),
    )
} else {
    lightColorScheme(
        primary = primary,
        onPrimary = primaryForeground,
        primaryContainer = accent,
        onPrimaryContainer = foreground,
        secondary = secondary,
        onSecondary = secondaryForeground,
        secondaryContainer = muted,
        onSecondaryContainer = foreground,
        tertiary = teal,
        onTertiary = card,
        background = background,
        onBackground = foreground,
        surface = card,
        onSurface = cardForeground,
        surfaceVariant = muted,
        onSurfaceVariant = mutedForeground,
        surfaceContainerLowest = card,
        surfaceContainerLow = background,
        surfaceContainer = secondary,
        surfaceContainerHigh = muted,
        surfaceContainerHighest = Color(0xFFE6E1DA),
        outline = input,
        outlineVariant = border,
        error = destructive,
        onError = card,
    )
}

val LocalOpenMonetisColors = staticCompositionLocalOf { OpenMonetisLightColors }
