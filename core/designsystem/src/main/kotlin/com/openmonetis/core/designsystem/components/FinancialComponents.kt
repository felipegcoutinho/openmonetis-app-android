package com.openmonetis.core.designsystem.components

import android.os.Build
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.openmonetis.core.designsystem.theme.OpenMonetisMotion
import com.openmonetis.core.designsystem.theme.OpenMonetisRadii
import com.openmonetis.core.designsystem.theme.OpenMonetisTheme
import com.openmonetis.core.designsystem.theme.asTabularMono
import com.openmonetis.core.designsystem.theme.rememberPrefersReducedMotion
import com.openmonetis.core.model.MoneyFormatter
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect

/**
 * Tabular monospace monetary value with optional privacy blur (RenderEffect on Android 12+,
 * clean masked bullets on older Android) and rolling AnimatedContent transitions.
 */
@Composable
fun OpenMonetisMoneyText(
    amount: Double,
    style: TextStyle,
    color: Color,
    modifier: Modifier = Modifier,
    hideValues: Boolean = false,
    showPlusSign: Boolean = false,
    animateChanges: Boolean = false,
    @Suppress("UNUSED_PARAMETER") mutedDecimals: Boolean = false,
) {
    val reducedMotion = rememberPrefersReducedMotion()
    val formatted = remember(amount, showPlusSign) {
        MoneyFormatter.formatBrl(amount, showPlusSign = showPlusSign)
    }
    val tabularStyle = style.asTabularMono()
    val supportsBlur = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val displayText = if (hideValues && !supportsBlur) "R$ •••••" else formatted
    // The blur only hides the pixels: accessibility services (TalkBack and any app holding the
    // accessibility permission) would still read the real amount, so hidden values expose none.
    val privacyModifier = if (hideValues) {
        Modifier.clearAndSetSemantics { contentDescription = "Valor oculto" }
    } else {
        Modifier
    }

    if (animateChanges && !reducedMotion) {
        val blurRadius by animateDpAsState(
            targetValue = if (hideValues && supportsBlur) 11.dp else 0.dp,
            animationSpec = OpenMonetisMotion.snappySpring(),
            label = "moneyPrivacyBlur",
        )
        AnimatedContent(
            targetState = displayText,
            transitionSpec = {
                (fadeIn(tween(OpenMonetisMotion.DurationFastMs)) +
                    slideInVertically(tween(OpenMonetisMotion.DurationBaseMs)) { it / 4 }) togetherWith
                    (fadeOut(tween(OpenMonetisMotion.DurationPressMs)) +
                        slideOutVertically(tween(OpenMonetisMotion.DurationFastMs)) { -it / 4 })
            },
            label = "moneyRollingText",
            modifier = modifier.then(privacyModifier),
        ) { value ->
            Text(
                text = value,
                style = tabularStyle,
                color = color,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
                modifier = if (supportsBlur && blurRadius > 0.dp) Modifier.blur(blurRadius) else Modifier,
            )
        }
    } else {
        Text(
            text = displayText,
            style = tabularStyle,
            color = color,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
            modifier = (if (hideValues && supportsBlur) modifier.blur(11.dp) else modifier).then(privacyModifier),
        )
    }
}

@Composable
fun OpenMonetisMonthSelector(
    label: String,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = OpenMonetisTheme.colors
    val haptic = LocalHapticFeedback.current
    val reducedMotion = rememberPrefersReducedMotion()

    Row(
        modifier = modifier
            .clip(RoundedCornerShape(OpenMonetisRadii.Pill))
            .background(colors.card)
            .border(1.dp, colors.border, RoundedCornerShape(OpenMonetisRadii.Pill))
            .padding(horizontal = 4.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        IconButton(
            onClick = {
                onPrevious()
            },
            modifier = Modifier.size(40.dp),
        ) {
            Icon(
                imageVector = Icons.Outlined.ChevronLeft,
                contentDescription = "Mês anterior",
                tint = colors.foreground,
            )
        }

        if (reducedMotion) {
            Text(
                text = label,
                style = MaterialTheme.typography.titleSmall,
                color = colors.foreground,
                modifier = Modifier.padding(horizontal = 8.dp),
            )
        } else {
            AnimatedContent(
                targetState = label,
                transitionSpec = {
                    fadeIn(tween(OpenMonetisMotion.DurationFastMs)) togetherWith
                        fadeOut(tween(OpenMonetisMotion.DurationPressMs))
                },
                label = "monthSelectorLabel",
            ) { current ->
                Text(
                    text = current,
                    style = MaterialTheme.typography.titleSmall,
                    color = colors.foreground,
                    modifier = Modifier.padding(horizontal = 8.dp),
                )
            }
        }

        IconButton(
            onClick = {
                onNext()
            },
            modifier = Modifier.size(40.dp),
        ) {
            Icon(
                imageVector = Icons.Outlined.ChevronRight,
                contentDescription = "Próximo mês",
                tint = colors.foreground,
            )
        }
    }
}

/**
 * Full-width centered month navigator bar with horizontal swipe gesture support,
 * placed below the top bar on monthly screens (Transactions, Wallet, People, Tags, Attachments).
 */
@Composable
fun OpenMonetisFullWidthMonthBar(
    label: String,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = OpenMonetisTheme.colors
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val reducedMotion = rememberPrefersReducedMotion()

    var dragPx by remember { mutableFloatStateOf(0f) }
    var slideDirection by remember { mutableIntStateOf(1) }
    val thresholdPx = with(density) { 48.dp.toPx() }
    val shape = RoundedCornerShape(OpenMonetisRadii.Control)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(50.dp)
            .clip(shape)
            .background(colors.card)
            .border(1.dp, colors.border, shape)
            .pointerInput(label) {
                detectHorizontalDragGestures(
                    onHorizontalDrag = { _, dragAmount -> dragPx += dragAmount },
                    onDragCancel = { dragPx = 0f },
                    onDragEnd = {
                        val delta = dragPx
                        dragPx = 0f
                        when {
                            delta <= -thresholdPx -> {
                                slideDirection = 1
                                onNext()
                            }
                            delta >= thresholdPx -> {
                                slideDirection = -1
                                onPrevious()
                            }
                        }
                    },
                )
            }
            .padding(horizontal = 4.dp),
    ) {
        IconButton(
            onClick = {
                slideDirection = -1
                onPrevious()
            },
            modifier = Modifier
                .align(Alignment.CenterStart)
                .size(44.dp),
        ) {
            Icon(
                imageVector = Icons.Outlined.ChevronLeft,
                contentDescription = "Mês anterior",
                tint = colors.foreground,
            )
        }

        Box(
            modifier = Modifier.align(Alignment.Center),
            contentAlignment = Alignment.Center,
        ) {
            if (reducedMotion) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.foreground,
                    maxLines = 1,
                )
            } else {
                AnimatedContent(
                    targetState = label,
                    transitionSpec = {
                        (fadeIn(tween(OpenMonetisMotion.DurationFastMs)) +
                            slideInHorizontally(tween(OpenMonetisMotion.DurationBaseMs)) {
                                if (slideDirection >= 0) it / 3 else -it / 3
                            }) togetherWith (fadeOut(tween(OpenMonetisMotion.DurationPressMs)) +
                            slideOutHorizontally(tween(OpenMonetisMotion.DurationFastMs)) {
                                if (slideDirection >= 0) -it / 3 else it / 3
                            })
                    },
                    label = "fullWidthMonthLabel",
                ) { current ->
                    Text(
                        text = current,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.foreground,
                        maxLines = 1,
                    )
                }
            }
        }

        IconButton(
            onClick = {
                slideDirection = 1
                onNext()
            },
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .size(44.dp),
        ) {
            Icon(
                imageVector = Icons.Outlined.ChevronRight,
                contentDescription = "Próximo mês",
                tint = colors.foreground,
            )
        }
    }
}

@Composable
fun OpenMonetisOfflinePill(
    modifier: Modifier = Modifier,
) {
    val colors = OpenMonetisTheme.colors
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(OpenMonetisRadii.Pill))
            .background(colors.warning.copy(alpha = if (colors.isDark) 0.20f else 0.14f))
            .border(
                width = 1.dp,
                color = colors.warning.copy(alpha = 0.35f),
                shape = RoundedCornerShape(OpenMonetisRadii.Pill),
            )
            .padding(horizontal = 12.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Icon(
            imageVector = Icons.Outlined.CloudOff,
            contentDescription = null,
            tint = colors.warning,
            modifier = Modifier.size(14.dp),
        )
        Text(
            text = "Offline",
            style = MaterialTheme.typography.labelSmall,
            color = colors.warning,
        )
    }
}

/** Web `--ease-out-strong`: cubic-bezier(0.23, 1, 0.32, 1). */
private val ProgressEaseOutStrong = CubicBezierEasing(0.23f, 1f, 0.32f, 1f)

/**
 * OpenMonetis web-signature segmented vertical-tick progress bar (matching `progress.tsx`):
 * - Track: softly rounded 3dp vertical ticks on a 5dp pitch across the whole width.
 * - Indicator: drawn over the track with its exact width (not snapped to ticks); its strength grows
 *   left to right (0.58 → 1.0) and, in the last 28dp, the gaps between ticks close gradually
 *   (transparent → solid at 60% of the tail), so the meter densifies into a solid block at the value.
 * - Grows from zero on first composition (0.6s, `--ease-out-strong`) and eases to new values;
 *   both are skipped when the system asks for reduced motion.
 */
@Composable
fun OpenMonetisTickProgressBar(
    progress: Float,
    fillColor: Color,
    modifier: Modifier = Modifier,
    trackColor: Color = OpenMonetisTheme.colors.mutedForeground.copy(
        alpha = if (OpenMonetisTheme.colors.isDark) 0.18f else 0.12f,
    ),
    height: Dp = 10.dp,
    tickWidth: Dp = 3.dp,
    tickGap: Dp = 2.dp,
    animate: Boolean = true,
) {
    val reducedMotion = rememberPrefersReducedMotion()
    val clamped = progress.coerceIn(0f, 1f)
    val shouldAnimate = animate && !reducedMotion
    val animatedProgress = remember { Animatable(if (shouldAnimate) 0f else clamped) }
    var hasGrown by remember { mutableStateOf(false) }
    LaunchedEffect(clamped, shouldAnimate) {
        if (!shouldAnimate) {
            animatedProgress.snapTo(clamped)
        } else if (!hasGrown) {
            animatedProgress.animateTo(clamped, tween(durationMillis = 600, easing = ProgressEaseOutStrong))
        } else {
            animatedProgress.animateTo(clamped, tween(durationMillis = 300, easing = FastOutSlowInEasing))
        }
        hasGrown = true
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .drawWithCache {
                val wPx = tickWidth.toPx().coerceAtLeast(2f)
                val gapPx = tickGap.toPx().coerceAtLeast(1.5f)
                val pitch = wPx + gapPx
                val totalTicks = ((size.width + gapPx) / pitch).toInt().coerceAtLeast(1)
                val cornerPx = 1.dp.toPx().coerceAtMost(wPx / 2f)
                val corner = CornerRadius(cornerPx, cornerPx)
                val tickSize = Size(wPx, size.height)
                val tailPx = 28.dp.toPx()

                onDrawBehind {
                    // Track ticks stay visible under the indicator, as in the web.
                    for (i in 0 until totalTicks) {
                        val x = i * pitch
                        if (x + wPx > size.width + 0.5f) break
                        drawRoundRect(color = trackColor, topLeft = Offset(x, 0f), size = tickSize, cornerRadius = corner)
                    }

                    val fillWidth = size.width * animatedProgress.value
                    if (fillWidth <= 0.5f) return@onDrawBehind

                    // Fade mask: 0.58 → 1.0 alpha across the indicator's own width.
                    val fadeBrush = Brush.horizontalGradient(
                        0f to fillColor.copy(alpha = fillColor.alpha * 0.58f),
                        1f to fillColor,
                        startX = 0f,
                        endX = fillWidth,
                    )
                    val tailStart = fillWidth - tailPx

                    clipRect(right = fillWidth) {
                        for (i in 0 until totalTicks) {
                            val x = i * pitch
                            if (x >= fillWidth) break
                            drawRoundRect(brush = fadeBrush, topLeft = Offset(x, 0f), size = tickSize, cornerRadius = corner)

                            // Close the gap after this tick according to the tail mask (0 → 1 over 60%).
                            val gapStart = x + wPx
                            val gapEnd = minOf(gapStart + gapPx, fillWidth)
                            if (gapEnd <= gapStart || gapEnd <= tailStart) continue
                            val gapCenter = (gapStart + gapEnd) / 2f
                            val tailAlpha = ((gapCenter - tailStart) / (tailPx * 0.6f)).coerceIn(0f, 1f)
                            if (tailAlpha <= 0f) continue
                            drawRect(
                                brush = fadeBrush,
                                topLeft = Offset(gapStart, 0f),
                                size = Size(gapEnd - gapStart, size.height),
                                alpha = tailAlpha,
                            )
                        }
                    }
                }
            },
    )
}

/**
 * Multi-segment variant of the OpenMonetis web-signature vertical-tick progress bar
 * (matching `progress.tsx`), ideal for budget rules and distribution slices.
 */
@Composable
fun OpenMonetisMultiSegmentTickBar(
    segments: List<Pair<Float, Color>>,
    modifier: Modifier = Modifier,
    trackColor: Color = OpenMonetisTheme.colors.mutedForeground.copy(
        alpha = if (OpenMonetisTheme.colors.isDark) 0.18f else 0.12f,
    ),
    height: Dp = 10.dp,
    tickWidth: Dp = 3.dp,
    tickGap: Dp = 2.dp,
) {
    val boundaries = remember(segments) {
        val valid = segments.filter { it.first > 0.001f }
        if (valid.isEmpty()) {
            emptyList()
        } else {
            val totalWeight = valid.sumOf { it.first.toDouble() }.toFloat().coerceAtLeast(1f)
            var acc = 0f
            valid.map { (weight, segColor) ->
                val start = acc
                acc += weight / totalWeight
                Triple(start, acc, segColor)
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .drawWithCache {
                val wPx = tickWidth.toPx().coerceAtLeast(2f)
                val gapPx = tickGap.toPx().coerceAtLeast(1.5f)
                val pitch = wPx + gapPx
                val totalTicks = ((size.width + gapPx) / pitch).toInt().coerceAtLeast(1)
                val cornerPx = 1.dp.toPx().coerceAtMost(wPx / 2f)
                val corner = CornerRadius(cornerPx, cornerPx)
                val tickSize = Size(wPx, size.height)

                onDrawBehind {
                    for (i in 0 until totalTicks) {
                        val x = i * pitch
                        if (x + wPx > size.width + 0.5f) break
                        val frac = (i + 0.5f) / totalTicks.toFloat()
                        val match = boundaries.firstOrNull { frac <= it.second }
                        val color = if (match == null) {
                            trackColor
                        } else {
                            val (segStart, segEnd, segColor) = match
                            val segSpan = (segEnd - segStart).coerceAtLeast(0.001f)
                            val localT = ((frac - segStart) / segSpan).coerceIn(0f, 1f)
                            val alphaRamp = 0.68f + 0.32f * localT
                            segColor.copy(alpha = segColor.alpha * alphaRamp)
                        }
                        drawRoundRect(
                            color = color,
                            topLeft = Offset(x, 0f),
                            size = tickSize,
                            cornerRadius = corner,
                        )
                    }
                }
            },
    )
}

data class DockNavItem<T>(
    val route: T,
    val label: String,
    val icon: ImageVector,
    val selectedIcon: ImageVector,
    val badgeCount: Int = 0,
    val isEditableShortcut: Boolean = false,
    val onLongPress: (() -> Unit)? = null,
    val avatarName: String? = null,
    val avatarUrl: String? = null,
)

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun <T> OpenMonetisFloatingBottomBar(
    items: List<DockNavItem<T>>,
    selected: T,
    onSelect: (T) -> Unit,
    hazeState: HazeState,
    modifier: Modifier = Modifier,
) {
    if (items.isEmpty()) return

    val colors = OpenMonetisTheme.colors
    val haptic = LocalHapticFeedback.current
    val reducedMotion = rememberPrefersReducedMotion()

    // Edge-to-edge Twitter/X-style bottom bar with adaptive light/dark Haze backdrop blur
    // Icon + label: labels make every destination legible at a glance (Inbox above all).
    val barContentHeight = 64.dp
    val supportsBackdropBlur = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

    val barBaseColor = if (colors.isDark) Color.Black else Color.White
    val barHazeStyle = remember(colors.isDark, colors.background) {
        HazeStyle(
            backgroundColor = if (colors.isDark) Color.Black else colors.background,
            tint = HazeTint(
                if (colors.isDark) {
                    Color.Black.copy(alpha = 0.62f)
                } else {
                    Color.White.copy(alpha = 0.72f)
                },
            ),
            blurRadius = 14.dp,
        )
    }
    val glassSurfaceModifier = if (supportsBackdropBlur) {
        Modifier.hazeEffect(state = hazeState, style = barHazeStyle)
    } else {
        Modifier.background(
            if (colors.isDark) Color.Black.copy(alpha = 0.90f) else Color.White.copy(alpha = 0.92f),
        )
    }

    val topDividerColor = if (colors.isDark) {
        Color.White.copy(alpha = 0.12f)
    } else {
        Color.Black.copy(alpha = 0.08f)
    }
    val activeIconColor = colors.foreground
    val inactiveIconColor = colors.foreground.copy(alpha = if (colors.isDark) 0.58f else 0.56f)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .then(glassSurfaceModifier),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(0.75.dp)
                .background(topDividerColor),
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.navigationBars)
                .height(barContentHeight)
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            items.forEach { item ->
                val isSelected = item.route == selected
                val interactionSource = remember { MutableInteractionSource() }
                val pressed by interactionSource.collectIsPressedAsState()

                val pressScale by animateFloatAsState(
                    targetValue = if (pressed && !reducedMotion) 0.96f else 1f,
                    animationSpec = OpenMonetisMotion.snappySpring(),
                    label = "dockItemPressScale",
                )

                val iconTint by animateColorAsState(
                    targetValue = if (isSelected) activeIconColor else inactiveIconColor,
                    animationSpec = if (reducedMotion) snap() else tween(durationMillis = 150),
                    label = "dockIconTint",
                )

                // Contextual icon cross-fade progress (0 = outline, 1 = fill), zero bounce
                val selectionProgress by animateFloatAsState(
                    targetValue = if (isSelected) 1f else 0f,
                    animationSpec = if (reducedMotion) {
                        snap()
                    } else {
                        spring(
                            dampingRatio = Spring.DampingRatioNoBouncy,
                            stiffness = Spring.StiffnessMedium,
                        )
                    },
                    label = "dockIconSelectionProgress",
                )

                val holdFillProgress by animateFloatAsState(
                    targetValue = if (pressed && item.isEditableShortcut) 1f else 0f,
                    animationSpec = if (pressed && !reducedMotion) {
                        tween(durationMillis = 380, easing = LinearEasing)
                    } else {
                        tween(durationMillis = 120)
                    },
                    label = "dockShortcutHoldBar",
                )

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .combinedClickable(
                            interactionSource = interactionSource,
                            indication = null,
                            onClick = {
                                onSelect(item.route)
                            },
                            onLongClick = if (item.isEditableShortcut && item.onLongPress != null) {
                                {
                                    item.onLongPress.invoke()
                                }
                            } else {
                                null
                            },
                        )
                        .graphicsLayer {
                            scaleX = pressScale
                            scaleY = pressScale
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    val hasDistinctSelectedIcon = item.icon != item.selectedIcon

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                    Box(contentAlignment = Alignment.TopEnd) {
                        if (item.avatarName != null) {
                            OpenMonetisPersonAvatar(
                                name = item.avatarName,
                                avatarUrl = item.avatarUrl,
                                size = 24.dp,
                            )
                        } else if (!hasDistinctSelectedIcon || reducedMotion) {
                            Icon(
                                imageVector = if (isSelected) item.selectedIcon else item.icon,
                                contentDescription = null,
                                tint = iconTint,
                                modifier = Modifier.size(24.dp),
                            )
                        } else {
                            // Contextual cross-fade: scale 0.25 -> 1, opacity 0 -> 1, blur 4.dp -> 0.dp
                            val outlineAlpha = (1f - selectionProgress).coerceIn(0f, 1f)
                            val filledAlpha = selectionProgress.coerceIn(0f, 1f)
                            val outlineScale = 0.25f + 0.75f * outlineAlpha
                            val filledScale = 0.25f + 0.75f * filledAlpha
                            val supportsBlur = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

                            Box(
                                modifier = Modifier.size(24.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                if (outlineAlpha > 0.01f) {
                                    val outlineBlur = if (supportsBlur) (selectionProgress * 4f).dp else 0.dp
                                    Icon(
                                        imageVector = item.icon,
                                        contentDescription = null,
                                        tint = iconTint,
                                        modifier = Modifier
                                            .size(24.dp)
                                            .then(if (outlineBlur > 0.1.dp) Modifier.blur(outlineBlur) else Modifier)
                                            .graphicsLayer {
                                                alpha = outlineAlpha
                                                scaleX = outlineScale
                                                scaleY = outlineScale
                                            },
                                    )
                                }
                                if (filledAlpha > 0.01f) {
                                    val filledBlur = if (supportsBlur) ((1f - selectionProgress) * 4f).dp else 0.dp
                                    Icon(
                                        imageVector = item.selectedIcon,
                                        contentDescription = null,
                                        tint = iconTint,
                                        modifier = Modifier
                                            .size(24.dp)
                                            .then(if (filledBlur > 0.1.dp) Modifier.blur(filledBlur) else Modifier)
                                            .graphicsLayer {
                                                alpha = filledAlpha
                                                scaleX = filledScale
                                                scaleY = filledScale
                                            },
                                    )
                                }
                            }
                        }

                        if (item.badgeCount > 0) {
                            Box(
                                modifier = Modifier
                                    .offset(x = 8.dp, y = (-5).dp)
                                    .defaultMinSize(minWidth = 17.dp, minHeight = 17.dp)
                                    .clip(CircleShape)
                                    .background(colors.brand)
                                    .padding(horizontal = 4.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = if (item.badgeCount > 99) "99+" else item.badgeCount.toString(),
                                    style = MaterialTheme.typography.labelSmall.asTabularMono().copy(
                                        fontSize = 10.sp,
                                        lineHeight = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                    ),
                                    color = colors.brandForeground,
                                    maxLines = 1,
                                )
                            }
                        }
                    }

                    Text(
                        text = item.label,
                        // Same weight in both states: a bolder selected label grows wider and would
                        // truncate "Lançamentos"; colour and the filled icon carry the selection.
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                        color = iconTint,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    }

                    // Subtle capsule track under editable middle shortcut (fills in primary while holding)
                    if (item.isEditableShortcut) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(bottom = 2.dp)
                                .width(16.dp)
                                .height(2.dp)
                                .clip(CircleShape)
                                .background(
                                    if (isSelected) {
                                        activeIconColor.copy(alpha = 0.28f)
                                    } else {
                                        inactiveIconColor.copy(alpha = 0.28f)
                                    },
                                ),
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(holdFillProgress)
                                    .fillMaxHeight()
                                    .clip(CircleShape)
                                    .background(colors.primary),
                            )
                        }
                    }
                }
            }
        }
    }
}
