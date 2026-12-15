package com.openmonetis.android

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.openmonetis.core.designsystem.components.OpenMonetisLogoGlyph
import com.openmonetis.core.designsystem.components.OpenMonetisLogoPatternBackground
import com.openmonetis.core.designsystem.theme.OpenMonetisTheme
import com.openmonetis.core.designsystem.theme.rememberPrefersReducedMotion
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
internal fun OpenMonetisSplashScreen(
    modifier: Modifier = Modifier,
) {
    val colors = OpenMonetisTheme.colors
    val reducedMotion = rememberPrefersReducedMotion()
    val density = LocalDensity.current

    val emblemAlpha = remember { Animatable(if (reducedMotion) 1f else 0f) }
    val emblemScale = remember { Animatable(if (reducedMotion) 1f else 0.94f) }
    val titleAlpha = remember { Animatable(if (reducedMotion) 1f else 0f) }
    val titleOffsetPx = remember {
        Animatable(if (reducedMotion) 0f else with(density) { 8.dp.toPx() })
    }
    val subtitleAlpha = remember { Animatable(if (reducedMotion) 1f else 0f) }
    val subtitleOffsetPx = remember {
        Animatable(if (reducedMotion) 0f else with(density) { 6.dp.toPx() })
    }

    LaunchedEffect(reducedMotion) {
        if (reducedMotion) {
            emblemAlpha.snapTo(1f)
            emblemScale.snapTo(1f)
            titleAlpha.snapTo(1f)
            titleOffsetPx.snapTo(0f)
            subtitleAlpha.snapTo(1f)
            subtitleOffsetPx.snapTo(0f)
            return@LaunchedEffect
        }
        launch {
            emblemAlpha.animateTo(1f, tween(durationMillis = 220, easing = FastOutSlowInEasing))
        }
        launch {
            emblemScale.animateTo(1f, tween(durationMillis = 260, easing = FastOutSlowInEasing))
        }
        launch {
            delay(80L)
            launch {
                titleAlpha.animateTo(1f, tween(durationMillis = 220, easing = FastOutSlowInEasing))
            }
            launch {
                titleOffsetPx.animateTo(0f, tween(durationMillis = 240, easing = FastOutSlowInEasing))
            }
        }
        launch {
            delay(145L)
            launch {
                subtitleAlpha.animateTo(1f, tween(durationMillis = 220, easing = FastOutSlowInEasing))
            }
            launch {
                subtitleOffsetPx.animateTo(0f, tween(durationMillis = 240, easing = FastOutSlowInEasing))
            }
        }
    }

    val haloPulseScale: Float
    val haloPulseAlpha: Float
    if (reducedMotion) {
        haloPulseScale = 1f
        haloPulseAlpha = 0.14f
    } else {
        val infiniteTransition = rememberInfiniteTransition(label = "splash_halo_pulse")
        val animatedScale by infiniteTransition.animateFloat(
            initialValue = 1f,
            targetValue = 1.07f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1500, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "halo_scale",
        )
        val animatedAlpha by infiniteTransition.animateFloat(
            initialValue = 0.12f,
            targetValue = 0.22f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1500, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "halo_alpha",
        )
        haloPulseScale = animatedScale
        haloPulseAlpha = animatedAlpha
    }

    val emblemTopColor = if (colors.isDark) {
        lerp(colors.brand, colors.foreground, 0.08f)
    } else {
        colors.brand
    }
    val emblemBottomColor = if (colors.isDark) {
        lerp(colors.brand, colors.background, 0.16f)
    } else {
        lerp(colors.brand, colors.accent, 0.42f)
    }
    val emblemOutlineColor = colors.foreground.copy(alpha = if (colors.isDark) 0.14f else 0.09f)
    val atmosphereColor = colors.heroAtmosphereTint.copy(
        alpha = if (colors.isDark) 0.14f else 0.11f,
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
            .drawBehind {
                val glowCenter = Offset(x = size.width * 0.5f, y = size.height * 0.44f)
                val glowRadius = size.minDimension * 0.78f
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(atmosphereColor, Color.Transparent),
                        center = glowCenter,
                        radius = glowRadius,
                    ),
                    radius = glowRadius,
                    center = glowCenter,
                )
            },
    ) {
        // Ultra-subtle OpenMonetis tiled glyph watermark
        OpenMonetisLogoPatternBackground(
            modifier = Modifier.fillMaxSize(),
            color = colors.foreground.copy(alpha = if (colors.isDark) 0.024f else 0.028f),
            iconSize = 32.dp,
            horizontalSpacing = 80.dp,
            verticalSpacing = 68.dp,
        )

        // Optically centered brand lockup (lifted slightly above geometric center)
        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .offset(y = (-18).dp)
                .padding(horizontal = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Box(
                modifier = Modifier
                    .size(106.dp)
                    .graphicsLayer {
                        alpha = emblemAlpha.value
                        scaleX = emblemScale.value
                        scaleY = emblemScale.value
                    },
                contentAlignment = Alignment.Center,
            ) {
                // Concentric breathing halo
                Box(
                    modifier = Modifier
                        .size(104.dp)
                        .graphicsLayer {
                            scaleX = haloPulseScale
                            scaleY = haloPulseScale
                        }
                        .clip(CircleShape)
                        .background(colors.brand.copy(alpha = haloPulseAlpha)),
                )

                // Primary OpenMonetis gradient emblem (84dp circle)
                Box(
                    modifier = Modifier
                        .size(84.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(emblemTopColor, emblemBottomColor),
                            ),
                        )
                        .border(width = 1.dp, color = emblemOutlineColor, shape = CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    OpenMonetisLogoGlyph(
                        size = 66.dp,
                        tint = colors.brandForeground,
                    )
                }
            }

            Spacer(modifier = Modifier.height(22.dp))

            Text(
                text = "OpenMonetis",
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = (-0.5).sp,
                ),
                color = colors.foreground,
                modifier = Modifier.graphicsLayer {
                    alpha = titleAlpha.value
                    translationY = titleOffsetPx.value
                },
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = "Suas finanças sob seu controle",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.mutedForeground,
                modifier = Modifier.graphicsLayer {
                    alpha = subtitleAlpha.value
                    translationY = subtitleOffsetPx.value
                },
            )
        }

        // Subtle version caption anchored above navigation bar
        Text(
            text = "v${BuildConfig.VERSION_NAME}",
            style = MaterialTheme.typography.labelSmall.copy(
                fontFeatureSettings = "tnum",
                letterSpacing = 0.4.sp,
            ),
            color = colors.mutedForeground.copy(alpha = 0.62f),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 24.dp)
                .graphicsLayer { alpha = subtitleAlpha.value },
        )
    }
}
