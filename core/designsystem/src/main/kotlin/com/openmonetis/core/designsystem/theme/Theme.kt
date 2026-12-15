package com.openmonetis.core.designsystem.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import com.openmonetis.core.model.ThemeMode

@Composable
fun OpenMonetisTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    amoledBlack: Boolean = false,
    content: @Composable () -> Unit,
) {
    val darkTheme = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    val colors = when {
        !darkTheme -> OpenMonetisLightColors
        amoledBlack -> OpenMonetisAmoledColors
        else -> OpenMonetisDarkColors
    }
    val context = LocalContext.current
    val prefersReducedMotion = remember(context) { readSystemPrefersReducedMotion(context) }

    CompositionLocalProvider(
        LocalOpenMonetisColors provides colors,
        LocalPrefersReducedMotion provides prefersReducedMotion,
    ) {
        MaterialTheme(
            colorScheme = colors.toMaterialColorScheme(),
            typography = OpenMonetisTypography,
            shapes = OpenMonetisShapes,
            content = content,
        )
    }
}

object OpenMonetisTheme {
    val colors: OpenMonetisColors
        @Composable
        @ReadOnlyComposable
        get() = LocalOpenMonetisColors.current
}
