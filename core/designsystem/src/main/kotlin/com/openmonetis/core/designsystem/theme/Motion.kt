package com.openmonetis.core.designsystem.theme

import android.content.Context
import android.provider.Settings
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.spring
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf

object OpenMonetisMotion {
    const val DurationPressMs = 120
    const val DurationFastMs = 160
    const val DurationBaseMs = 220

    fun <T> snappySpring(): SpringSpec<T> = spring(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = Spring.StiffnessMedium,
    )

    fun <T> gentleSpring(): SpringSpec<T> = spring(
        dampingRatio = 0.85f,
        stiffness = Spring.StiffnessMediumLow,
    )
}

val LocalPrefersReducedMotion = staticCompositionLocalOf { false }

internal fun readSystemPrefersReducedMotion(context: Context): Boolean = runCatching {
    Settings.Global.getFloat(
        context.contentResolver,
        Settings.Global.ANIMATOR_DURATION_SCALE,
        1f,
    ) == 0f
}.getOrDefault(false)

@Composable
@ReadOnlyComposable
fun rememberPrefersReducedMotion(): Boolean = LocalPrefersReducedMotion.current
