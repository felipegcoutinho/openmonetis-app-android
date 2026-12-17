package com.openmonetis.core.designsystem.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshState
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.openmonetis.core.designsystem.theme.OpenMonetisTheme
import com.openmonetis.core.designsystem.theme.rememberPrefersReducedMotion

/**
 * Branded pull-to-refresh wrapper using the OpenMonetis logo mark with fluid drag-coupled
 * rotation, subtle haptic threshold tick, and an orbiting brand arc while refreshing.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OpenMonetisPullToRefreshBox(
    isRefreshing: Boolean,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
    indicatorTopPadding: Dp = 12.dp,
    state: PullToRefreshState = rememberPullToRefreshState(),
    content: @Composable BoxScope.() -> Unit,
) {
    // Show the refresh indicator ONLY when the user explicitly pulled to refresh,
    // never on automatic background/initial page loads when entering a screen.
    var userTriggeredRefresh by remember { mutableStateOf(false) }
    LaunchedEffect(isRefreshing) {
        if (!isRefreshing) {
            userTriggeredRefresh = false
        }
    }
    val showRefreshing = userTriggeredRefresh && isRefreshing

    PullToRefreshBox(
        isRefreshing = showRefreshing,
        onRefresh = {
            userTriggeredRefresh = true
            onRefresh()
        },
        modifier = modifier,
        state = state,
        indicator = {
            OpenMonetisLogoRefreshIndicator(
                state = state,
                isRefreshing = showRefreshing,
                topPadding = indicatorTopPadding,
                modifier = Modifier.align(Alignment.TopCenter),
            )
        },
        content = content,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun OpenMonetisLogoRefreshIndicator(
    state: PullToRefreshState,
    isRefreshing: Boolean,
    topPadding: Dp,
    modifier: Modifier = Modifier,
) {
    val colors = OpenMonetisTheme.colors
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val reducedMotion = rememberPrefersReducedMotion()

    val rawFraction = state.distanceFraction.coerceAtLeast(0f)
    val clampedProgress = rawFraction.coerceIn(0f, 1f)
    val isVisible = isRefreshing || rawFraction > 0.02f

    val maxPullOffsetPx = with(density) { 64.dp.toPx() }
    val restRefreshOffsetPx = with(density) { 14.dp.toPx() }
    val hiddenOffsetPx = with(density) { (-56).dp.toPx() }

    val targetTranslationY = when {
        isRefreshing -> restRefreshOffsetPx
        rawFraction > 0.02f -> {
            // Smooth rubber-band curve as user pulls beyond 1.0
            val eased = if (rawFraction <= 1f) {
                rawFraction
            } else {
                1f + ((rawFraction - 1f) * 0.28f).coerceAtMost(0.45f)
            }
            hiddenOffsetPx + (maxPullOffsetPx - hiddenOffsetPx) * eased
        }
        else -> hiddenOffsetPx
    }

    val animatedTranslationY by animateFloatAsState(
        targetValue = targetTranslationY,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = if (isRefreshing) 360f else 520f,
        ),
        label = "refreshIndicatorOffsetY",
    )

    val animatedScale by animateFloatAsState(
        targetValue = when {
            isRefreshing -> 1f
            rawFraction > 0.02f -> 0.62f + 0.38f * clampedProgress
            else -> 0.55f
        },
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = 440f,
        ),
        label = "refreshIndicatorScale",
    )

    val animatedAlpha by animateFloatAsState(
        targetValue = when {
            isRefreshing -> 1f
            rawFraction > 0.02f -> (clampedProgress * 1.35f).coerceIn(0f, 1f)
            else -> 0f
        },
        animationSpec = tween(durationMillis = 150),
        label = "refreshIndicatorAlpha",
    )

    if (!isVisible && animatedAlpha <= 0.01f) return

    val infiniteTransition = rememberInfiniteTransition(label = "refreshLogoLoop")
    val spinAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1250, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "refreshArcSpin",
    )
    val logoBreatheScale by infiniteTransition.animateFloat(
        initialValue = 0.92f,
        targetValue = 1.05f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "refreshLogoBreathe",
    )
    val logoGentleSpin by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "refreshLogoSpin",
    )

    val containerSize = 46.dp
    val logoRotation = when {
        reducedMotion -> 0f
        isRefreshing -> logoGentleSpin
        else -> clampedProgress * 180f
    }
    val innerLogoScale = when {
        reducedMotion -> 1f
        isRefreshing -> logoBreatheScale
        else -> 1f
    }

    Box(
        modifier = modifier
            .padding(top = topPadding)
            .graphicsLayer {
                translationY = animatedTranslationY
                scaleX = animatedScale
                scaleY = animatedScale
                alpha = animatedAlpha
            }
            .size(containerSize)
            .shadow(
                elevation = 6.dp,
                shape = CircleShape,
                ambientColor = Color.Black.copy(alpha = 0.14f),
                spotColor = Color.Black.copy(alpha = 0.16f),
            )
            .clip(CircleShape)
            .background(colors.card)
            .border(
                width = 1.dp,
                color = colors.border,
                shape = CircleShape,
            ),
        contentAlignment = Alignment.Center,
    ) {
        // Subtle monochrome orbiting arc around the outer rim
        Canvas(modifier = Modifier.fillMaxSize().padding(4.dp)) {
            val stroke = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
            if (isRefreshing) {
                drawArc(
                    color = colors.foreground.copy(alpha = 0.14f),
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = false,
                    style = stroke,
                )
                drawArc(
                    color = colors.foreground.copy(alpha = 0.80f),
                    startAngle = if (reducedMotion) -90f else spinAngle - 90f,
                    sweepAngle = 108f,
                    useCenter = false,
                    style = stroke,
                )
            } else if (clampedProgress > 0.05f) {
                drawArc(
                    color = colors.foreground.copy(alpha = 0.72f),
                    startAngle = -90f,
                    sweepAngle = clampedProgress * 300f,
                    useCenter = false,
                    style = stroke,
                )
            }
        }

        // Dark OpenMonetis glyph only (no primary orange background)
        OpenMonetisLogoGlyph(
            size = 24.dp,
            tint = colors.foreground,
            modifier = Modifier.graphicsLayer {
                rotationZ = logoRotation
                scaleX = innerLogoScale
                scaleY = innerLogoScale
            },
        )
    }
}
