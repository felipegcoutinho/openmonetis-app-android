package com.openmonetis.core.designsystem.components

import android.os.Build
import android.view.HapticFeedbackConstants
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.openmonetis.core.designsystem.theme.OpenMonetisRadii
import com.openmonetis.core.designsystem.theme.OpenMonetisTheme
import com.openmonetis.core.designsystem.theme.rememberPrefersReducedMotion
import kotlin.math.cos
import kotlin.math.sin

/**
 * Light "done" haptic for completed actions (saving, confirming, settling). Uses the system
 * CONFIRM effect on Android 11+, so it follows the user's touch-feedback settings.
 */
@Composable
fun rememberConfirmHaptic(): () -> Unit {
    val view = LocalView.current
    return remember(view) {
        {
            val constant = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                HapticFeedbackConstants.CONFIRM
            } else {
                HapticFeedbackConstants.CONTEXT_CLICK
            }
            view.performHapticFeedback(constant)
        }
    }
}

/** Short "something is missing" haptic for a blocked submit (REJECT on Android 11+). */
@Composable
fun rememberRejectHaptic(): () -> Unit {
    val view = LocalView.current
    return remember(view) {
        {
            val constant = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                HapticFeedbackConstants.REJECT
            } else {
                HapticFeedbackConstants.LONG_PRESS
            }
            view.performHapticFeedback(constant)
        }
    }
}

/**
 * Check mark that pops in with a soft spring and a ring of fading sparks: the small success moment
 * after a completed action. Reduced motion shows the final state directly.
 */
@Composable
fun OpenMonetisSuccessCheck(
    modifier: Modifier = Modifier,
    size: Dp = 56.dp,
    icon: ImageVector = Icons.Rounded.Check,
) {
    val colors = OpenMonetisTheme.colors
    val reducedMotion = rememberPrefersReducedMotion()
    val scale = remember { Animatable(if (reducedMotion) 1f else 0.4f) }
    val sparks = remember { Animatable(if (reducedMotion) 1f else 0f) }
    LaunchedEffect(Unit) {
        if (reducedMotion) return@LaunchedEffect
        scale.animateTo(1f, spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMediumLow))
    }
    LaunchedEffect(Unit) {
        if (reducedMotion) return@LaunchedEffect
        sparks.animateTo(1f, tween(durationMillis = 640))
    }

    Box(modifier = modifier.size(size * 1.6f), contentAlignment = Alignment.Center) {
        if (!reducedMotion) {
            val sparkColor = colors.success
            Canvas(modifier = Modifier.size(size * 1.6f)) {
                val progress = sparks.value
                val alpha = (1f - progress).coerceIn(0f, 1f)
                if (alpha <= 0f) return@Canvas
                val center = Offset(this.size.width / 2f, this.size.height / 2f)
                val baseRadius = size.toPx() / 2f
                val distance = baseRadius + (this.size.width / 2f - baseRadius) * progress
                repeat(8) { index ->
                    val angle = Math.toRadians(index * 45.0 - 90.0)
                    val point = Offset(
                        x = center.x + (distance * cos(angle)).toFloat(),
                        y = center.y + (distance * sin(angle)).toFloat(),
                    )
                    drawCircle(
                        color = sparkColor.copy(alpha = alpha * 0.8f),
                        radius = 2.5.dp.toPx() * (1f - progress * 0.5f),
                        center = point,
                    )
                }
            }
        }
        Box(
            modifier = Modifier
                .size(size)
                .graphicsLayer {
                    scaleX = scale.value
                    scaleY = scale.value
                }
                .clip(CircleShape)
                .background(colors.success.copy(alpha = if (colors.isDark) 0.22f else 0.14f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = colors.success,
                modifier = Modifier.size(size * 0.5f),
            )
        }
    }
}

/**
 * Full-width confirmation that replaces a form's primary button for a moment after it succeeds
 * ("Lançamento salvo"), so the result is seen where the user tapped.
 */
@Composable
fun OpenMonetisSuccessBar(
    text: String,
    modifier: Modifier = Modifier,
) {
    val colors = OpenMonetisTheme.colors
    val reducedMotion = rememberPrefersReducedMotion()
    val checkScale = remember { Animatable(if (reducedMotion) 1f else 0.3f) }
    LaunchedEffect(Unit) {
        if (!reducedMotion) {
            checkScale.animateTo(1f, spring(dampingRatio = 0.5f, stiffness = Spring.StiffnessMedium))
        }
    }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(52.dp)
            .clip(RoundedCornerShape(OpenMonetisRadii.Pill))
            .background(colors.success)
            .semantics { liveRegion = LiveRegionMode.Polite },
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = Icons.Rounded.Check,
            contentDescription = null,
            tint = colors.background,
            modifier = Modifier
                .size(20.dp)
                .graphicsLayer {
                    scaleX = checkScale.value
                    scaleY = checkScale.value
                },
        )
        Text(
            text = text,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
            color = colors.background,
            maxLines = 1,
        )
    }
}

/**
 * Celebration for milestones that deserve more than a snackbar (a goal reached, a debt paid off):
 * proportional, short, and dismissed with one tap.
 */
@Composable
fun OpenMonetisCelebrationDialog(
    title: String,
    message: String,
    onDismiss: () -> Unit,
    icon: ImageVector = Icons.Rounded.Check,
    actionLabel: String = "Continuar",
) {
    val colors = OpenMonetisTheme.colors
    val haptic = rememberConfirmHaptic()
    LaunchedEffect(Unit) { haptic() }
    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(28.dp))
                .background(colors.card)
                .padding(horizontal = 24.dp, vertical = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OpenMonetisSuccessCheck(size = 64.dp, icon = icon)
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.SemiBold),
                color = colors.foreground,
                textAlign = TextAlign.Center,
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.mutedForeground,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(16.dp))
            OpenMonetisPrimaryButton(
                text = actionLabel,
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}
