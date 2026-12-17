package com.openmonetis.core.designsystem.components

import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.ComposeShader
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.PorterDuff
import android.graphics.Shader
import android.os.Build
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.ceil
import com.openmonetis.core.designsystem.theme.OpenMonetisMotion
import com.openmonetis.core.designsystem.theme.OpenMonetisRadii
import com.openmonetis.core.designsystem.theme.OpenMonetisTheme
import com.openmonetis.core.designsystem.theme.rememberPrefersReducedMotion
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect

@Composable
fun OpenMonetisSurfaceCard(
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(20.dp),
    containerColor: Color = OpenMonetisTheme.colors.card,
    borderColor: Color = OpenMonetisTheme.colors.border,
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(OpenMonetisRadii.Card),
        color = containerColor,
        contentColor = OpenMonetisTheme.colors.cardForeground,
        border = BorderStroke(1.dp, borderColor),
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
    ) {
        Column(
            modifier = Modifier.padding(contentPadding),
            content = content,
        )
    }
}

@Composable
fun OpenMonetisPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    loading: Boolean = false,
    leadingIcon: ImageVector? = null,
) {
    val colors = OpenMonetisTheme.colors
    val reducedMotion = rememberPrefersReducedMotion()
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled && !loading && !reducedMotion) 0.96f else 1f,
        animationSpec = OpenMonetisMotion.snappySpring(),
        label = "primaryButtonScale",
    )

    Button(
        onClick = {
            if (!loading) {
                onClick()
            }
        },
        enabled = enabled && !loading,
        interactionSource = interactionSource,
        shape = RoundedCornerShape(OpenMonetisRadii.Control),
        colors = ButtonDefaults.buttonColors(
            containerColor = colors.primary,
            contentColor = colors.primaryForeground,
            disabledContainerColor = colors.primary.copy(alpha = 0.42f),
            disabledContentColor = colors.primaryForeground.copy(alpha = 0.62f),
        ),
        contentPadding = PaddingValues(horizontal = 24.dp, vertical = 16.dp),
        modifier = modifier
            .defaultMinSize(minHeight = 56.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            },
    ) {
        if (loading) {
            CircularProgressIndicator(
                modifier = Modifier.size(20.dp),
                strokeWidth = 2.2.dp,
                color = colors.primaryForeground,
            )
            Spacer(modifier = Modifier.width(10.dp))
        } else if (leadingIcon != null) {
            Icon(
                imageVector = leadingIcon,
                contentDescription = null,
                modifier = Modifier.size(20.dp),
            )
            Spacer(modifier = Modifier.width(10.dp))
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
        )
    }
}

@Composable
fun OpenMonetisSecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    loading: Boolean = false,
    leadingIcon: ImageVector? = null,
    contentColor: Color = OpenMonetisTheme.colors.foreground,
    borderColor: Color = OpenMonetisTheme.colors.border,
    containerColor: Color = OpenMonetisTheme.colors.card,
) {
    val colors = OpenMonetisTheme.colors
    val reducedMotion = rememberPrefersReducedMotion()
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled && !loading && !reducedMotion) 0.96f else 1f,
        animationSpec = OpenMonetisMotion.snappySpring(),
        label = "secondaryButtonScale",
    )

    OutlinedButton(
        onClick = {
            if (!loading) {
                onClick()
            }
        },
        enabled = enabled && !loading,
        interactionSource = interactionSource,
        shape = RoundedCornerShape(OpenMonetisRadii.Control),
        border = BorderStroke(1.dp, if (enabled) borderColor else colors.border),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = containerColor,
            contentColor = contentColor,
            disabledContentColor = colors.mutedForeground,
        ),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
        modifier = modifier
            .defaultMinSize(minHeight = 54.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            },
    ) {
        if (loading) {
            CircularProgressIndicator(
                modifier = Modifier.size(20.dp),
                strokeWidth = 2.2.dp,
                color = colors.mutedForeground,
            )
            Spacer(modifier = Modifier.width(10.dp))
        } else if (leadingIcon != null) {
            Icon(
                imageVector = leadingIcon,
                contentDescription = null,
                modifier = Modifier.size(20.dp),
            )
            Spacer(modifier = Modifier.width(10.dp))
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
        )
    }
}

@Composable
fun OpenMonetisTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
    supportingText: String? = null,
    isError: Boolean = false,
    enabled: Boolean = true,
    singleLine: Boolean = true,
    leadingIcon: @Composable (() -> Unit)? = null,
    trailingIcon: @Composable (() -> Unit)? = null,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
) {
    val colors = OpenMonetisTheme.colors
    Column(modifier = modifier.fillMaxWidth()) {
        if (label.isNotBlank()) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = colors.mutedForeground,
                modifier = Modifier.padding(start = 2.dp, bottom = 8.dp),
            )
        }
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            enabled = enabled,
            singleLine = singleLine,
            isError = isError,
            placeholder = placeholder?.let {
                {
                    Text(
                        text = it,
                        style = MaterialTheme.typography.bodyLarge,
                        color = colors.mutedForeground.copy(alpha = 0.72f),
                    )
                }
            },
            leadingIcon = leadingIcon,
            trailingIcon = trailingIcon,
            visualTransformation = visualTransformation,
            keyboardOptions = keyboardOptions,
            keyboardActions = keyboardActions,
            shape = RoundedCornerShape(OpenMonetisRadii.Control),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = colors.card,
                unfocusedContainerColor = colors.card,
                disabledContainerColor = colors.muted,
                focusedBorderColor = colors.brandStrong,
                unfocusedBorderColor = colors.border,
                errorBorderColor = colors.destructive,
                focusedTextColor = colors.foreground,
                unfocusedTextColor = colors.foreground,
                cursorColor = colors.brandStrong,
            ),
            textStyle = MaterialTheme.typography.bodyLarge,
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 58.dp),
        )
        if (!supportingText.isNullOrBlank()) {
            Text(
                text = supportingText,
                style = MaterialTheme.typography.bodySmall,
                color = if (isError) colors.destructive else colors.mutedForeground,
                modifier = Modifier.padding(start = 2.dp, top = 8.dp),
            )
        }
    }
}

enum class BannerTone {
    INFO,
    SUCCESS,
    WARNING,
    ERROR,
}

@Composable
fun OpenMonetisStatusBanner(
    message: String,
    tone: BannerTone,
    modifier: Modifier = Modifier,
    title: String? = null,
) {
    val colors = OpenMonetisTheme.colors
    val accent = when (tone) {
        BannerTone.INFO -> colors.info
        BannerTone.SUCCESS -> colors.success
        BannerTone.WARNING -> colors.warning
        BannerTone.ERROR -> colors.destructive
    }
    val icon = when (tone) {
        BannerTone.INFO -> Icons.Outlined.Info
        BannerTone.SUCCESS -> Icons.Outlined.CheckCircle
        BannerTone.WARNING -> Icons.Outlined.WarningAmber
        BannerTone.ERROR -> Icons.Outlined.ErrorOutline
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(OpenMonetisRadii.Control))
            .background(accent.copy(alpha = if (colors.isDark) 0.16f else 0.10f))
            .border(
                width = 1.dp,
                color = accent.copy(alpha = if (colors.isDark) 0.34f else 0.24f),
                shape = RoundedCornerShape(OpenMonetisRadii.Control),
            )
            .padding(horizontal = 16.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = accent,
            modifier = Modifier.size(20.dp),
        )
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            if (!title.isNullOrBlank()) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = colors.foreground,
                )
            }
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.foreground.copy(alpha = 0.94f),
            )
        }
    }
}

/**
 * Floating translucent TopBar aligned with `--material` (Haze RenderEffect on Android 12+,
 * graceful translucent surface fallback on Android 8-11).
 */
@Composable
fun OpenMonetisGlassTopBar(
    title: String,
    hazeState: HazeState,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    showDivider: Boolean = true,
    navigationIcon: @Composable (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
) {
    val colors = OpenMonetisTheme.colors
    val hazeStyle = remember(colors.background, colors.material) {
        HazeStyle(
            backgroundColor = colors.background,
            tint = HazeTint(colors.material),
            blurRadius = 14.dp,
        )
    }
    val glassModifier = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        Modifier.hazeEffect(
            state = hazeState,
            style = hazeStyle,
        )
    } else {
        Modifier.background(colors.material.copy(alpha = 0.94f))
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .then(glassModifier)
            .windowInsetsPadding(WindowInsets.statusBars),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (navigationIcon != null) {
                navigationIcon()
                Spacer(modifier = Modifier.width(6.dp))
            } else {
                Spacer(modifier = Modifier.width(6.dp))
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.Center,
            ) {
                if (title.isNotBlank()) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleLarge,
                        color = colors.foreground,
                        maxLines = 1,
                    )
                }
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.mutedForeground,
                        maxLines = 1,
                    )
                }
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                content = actions,
            )
        }
        if (showDivider) {
            HorizontalDivider(thickness = 1.dp, color = colors.border)
        }
    }
}

private const val OPENMONETIS_GLYPH_PATH =
    "M 77.562 32.250 C 77.300 33.487, 76.645 40.734, 76.107 48.353 C 75.569 55.971, 74.876 62.457, 74.568 62.765 C 74.260 63.073, 67.985 60.570, 60.624 57.202 C 44.913 50.016, 45.070 50.065, 43.930 52 C 41.440 56.223, 26.917 96.301, 27.648 96.930 C 28.117 97.334, 35.025 99.129, 43 100.919 C 61.510 105.075, 61.008 104.924, 60.955 106.317 C 60.931 106.968, 55.534 114.025, 48.961 122 C 42.389 129.975, 37.009 136.846, 37.006 137.268 C 36.996 138.528, 72.172 161.150, 73.384 160.663 C 73.998 160.417, 79.450 153.219, 85.500 144.669 C 91.550 136.119, 97.029 128.898, 97.676 128.622 C 98.323 128.346, 102.364 132.480, 106.657 137.810 C 119.496 153.750, 123.376 158.077, 124.566 157.781 C 125.188 157.627, 131.228 150.525, 137.989 142 C 144.750 133.475, 150.916 125.765, 151.691 124.866 C 152.946 123.410, 152.002 122.162, 143.050 113.450 C 133.779 104.426, 131.312 101, 134.086 101 C 135.547 101, 165.279 89.917, 166.329 88.981 C 166.785 88.574, 164.850 83.350, 162.027 77.371 C 159.205 71.392, 155.262 63.013, 153.264 58.750 C 151.267 54.487, 149.027 51, 148.287 51 C 147.547 51, 140.378 54.825, 132.356 59.500 C 124.333 64.175, 117.119 68, 116.324 68 C 114.784 68, 114.779 68.142, 117.086 42.707 C 117.624 36.770, 117.798 31.483, 117.473 30.957 C 117.130 30.401, 108.742 30, 97.460 30 C 78.127 30, 78.036 30.010, 77.562 32.250 Z"

@Composable
fun OpenMonetisLogoGlyph(
    modifier: Modifier = Modifier,
    size: Dp = 28.dp,
    tint: Color = OpenMonetisTheme.colors.primaryForeground,
) {
    val parsedPath = remember {
        PathParser().parsePathString(OPENMONETIS_GLYPH_PATH).toPath()
    }
    Box(
        modifier = modifier
            .size(size)
            .drawWithCache {
                val scaleX = this.size.width / 192f
                val scaleY = this.size.height / 192f
                val transformed = Path().apply {
                    addPath(parsedPath)
                    transform(
                        androidx.compose.ui.graphics.Matrix().apply {
                            scale(scaleX, scaleY)
                        },
                    )
                }
                onDrawBehind {
                    drawPath(path = transformed, color = tint)
                }
            },
    )
}

@Composable
fun OpenMonetisLogoMark(
    modifier: Modifier = Modifier,
    size: Dp = 48.dp,
) {
    val colors = OpenMonetisTheme.colors
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(colors.brand),
        contentAlignment = Alignment.Center,
    ) {
        OpenMonetisLogoGlyph(
            size = size * 0.84f,
            tint = colors.brandForeground,
        )
    }
}

/**
 * Subtle dark tiled OpenMonetis logo watermark pattern for primary hero surfaces.
 * Pre-composes all tiles into a single cached Path via drawWithCache so scrolling
 * executes 1 drawPath call instead of dozens of per-frame transforms.
 */
@Composable
fun OpenMonetisLogoPatternBackground(
    modifier: Modifier = Modifier,
    color: Color = OpenMonetisTheme.colors.primaryForeground.copy(alpha = 0.065f),
    iconSize: Dp = 34.dp,
    horizontalSpacing: Dp = 74.dp,
    verticalSpacing: Dp = 62.dp,
    rotationDegrees: Float = -16f,
) {
    val basePath = remember {
        PathParser().parsePathString(OPENMONETIS_GLYPH_PATH).toPath()
    }
    Box(
        modifier = modifier.drawWithCache {
            val glyphPx = iconSize.toPx()
            val stepX = horizontalSpacing.toPx().coerceAtLeast(glyphPx * 1.4f)
            val stepY = verticalSpacing.toPx().coerceAtLeast(glyphPx * 1.4f)
            val scale = glyphPx / 192f
            val halfGlyph = glyphPx / 2f

            // Pre-scale and pre-rotate one glyph once
            val rotatedGlyph = Path().apply {
                addPath(basePath)
                transform(
                    androidx.compose.ui.graphics.Matrix().apply {
                        translate(x = -halfGlyph, y = -halfGlyph)
                        rotateZ(rotationDegrees)
                        translate(x = halfGlyph, y = halfGlyph)
                        scale(x = scale, y = scale)
                    },
                )
            }

            // Combine all tiles into a single Path cached for this layout size
            val combined = Path()
            val rows = (size.height / stepY).toInt() + 2
            val cols = (size.width / stepX).toInt() + 2
            for (row in -1..rows) {
                val rowOffsetX = if (row % 2 != 0) stepX * 0.5f else 0f
                val y = row * stepY
                for (col in -1..cols) {
                    val x = col * stepX + rowOffsetX
                    combined.addPath(rotatedGlyph, androidx.compose.ui.geometry.Offset(x, y))
                }
            }

            onDrawBehind {
                drawPath(path = combined, color = color)
            }
        },
    )
}

private object DashboardAtmosphereAssets {
    const val GrainTileSize = 200

    /**
     * Soft stippled grain matching web `.dashboard-atmosphere::after`: white specks whose alpha is
     * `clamp(3.2 * noise - 1.5)`, so only the brightest noise pixels survive. The noise is a
     * low-variance (averaged) value noise, close to the `feTurbulence` fractal distribution.
     */
    val grainTileBitmap: Bitmap by lazy {
        val size = GrainTileSize
        val pixels = IntArray(size * size)
        var state = 0x6D2B79F5
        fun next(): Float {
            state = state xor (state shl 13)
            state = state xor (state ushr 17)
            state = state xor (state shl 5)
            return (state and 0xFFFF) / 65535f
        }
        for (i in pixels.indices) {
            val noise = (next() + next() + next()) / 3f
            val alpha = ((3.2f * noise - 1.5f).coerceIn(0f, 1f) * 255f).toInt()
            pixels[i] = (alpha shl 24) or 0x00FFFFFF
        }
        Bitmap.createBitmap(pixels, size, size, Bitmap.Config.ARGB_8888)
    }
}

/** Height of the web navbar (`--navbar-height: 3.5rem`): the light wash stays solid behind it. */
private val AtmosphereSolidBase = 56.dp

/** Web atmosphere height on mobile: `navbar + safe-top + 22rem`. */
private val AtmosphereExtraHeight = 352.dp

/**
 * Recreates the web `.dashboard-atmosphere` background with zero per-frame saveLayer allocations:
 * - Light mode: solid brand behind the top bar (`--atmosphere-solid`), then a quick fade that keeps
 *   its saturation (60% → 22% → 7% → transparent at fixed distances, not percentages).
 * - Dark mode: nocturnal midnight-blue atmosphere (`--palette-blue`) combining a vertical wash and
 *   a top-center elliptical radial glow (`ellipse 72% 62% at 50% -20%`).
 * - Both: soft stippled white grain blended with `soft-light` (0.45 light / 0.14 dark), masked so
 *   it fades out with the wash (solid until 38%, gone at 90% of the atmosphere height).
 */
@Composable
fun Modifier.dashboardAtmosphereBackground(): Modifier {
    val colors = OpenMonetisTheme.colors
    val density = LocalDensity.current
    val statusBarTopPx = WindowInsets.statusBars.getTop(density).toFloat()
    return this.drawWithCache {
        val w = size.width.coerceAtLeast(1f)
        val solidPx = statusBarTopPx + AtmosphereSolidBase.toPx()
        // The atmosphere keeps the web's fixed height regardless of how tall the hero content is.
        val atmosphereHeight = solidPx + AtmosphereExtraHeight.toPx()
        val tint = colors.heroAtmosphereTint
        val isDark = colors.isDark

        val baseVerticalBrush = if (isDark) {
            Brush.verticalGradient(
                0.00f to tint.copy(alpha = 0.22f),
                0.26f to tint.copy(alpha = 0.13f),
                0.58f to tint.copy(alpha = 0.04f),
                1.00f to Color.Transparent,
                startY = 0f,
                endY = atmosphereHeight,
            )
        } else {
            val washEnd = solidPx + 304.dp.toPx() // solid + 19rem
            fun stop(px: Float) = (px / washEnd).coerceIn(0f, 1f)
            Brush.verticalGradient(
                0f to tint,
                stop(solidPx - 16.dp.toPx()) to tint,
                stop(solidPx + 64.dp.toPx()) to tint.copy(alpha = 0.60f),
                stop(solidPx + 160.dp.toPx()) to tint.copy(alpha = 0.22f),
                stop(solidPx + 240.dp.toPx()) to tint.copy(alpha = 0.07f),
                1f to Color.Transparent,
                startY = 0f,
                endY = washEnd,
            )
        }

        val glowCenter = Offset(w * 0.50f, -atmosphereHeight * 0.20f)
        val glowRadiusX = (w * 0.72f).coerceAtLeast(1f)
        val glowRadiusY = (atmosphereHeight * 0.62f).coerceAtLeast(1f)
        val glowScaleY = glowRadiusY / glowRadiusX
        val darkRadialGlowBrush = if (isDark) {
            Brush.radialGradient(
                colorStops = arrayOf(
                    0.00f to tint.copy(alpha = 0.16f),
                    0.52f to tint.copy(alpha = 0.04f),
                    0.78f to Color.Transparent,
                    1.00f to Color.Transparent,
                ),
                center = glowCenter,
                radius = glowRadiusX,
            )
        } else {
            null
        }

        // Grain tile sized in dp (web: 200 css px), faded by a DST_IN gradient instead of a layer.
        val grainScale = density.density
        val grainBitmapShader = BitmapShader(
            DashboardAtmosphereAssets.grainTileBitmap,
            Shader.TileMode.REPEAT,
            Shader.TileMode.REPEAT,
        ).apply {
            setLocalMatrix(Matrix().apply { setScale(grainScale, grainScale) })
        }
        val grainMaskShader = LinearGradient(
            0f,
            0f,
            0f,
            atmosphereHeight,
            intArrayOf(android.graphics.Color.BLACK, android.graphics.Color.BLACK, android.graphics.Color.TRANSPARENT),
            floatArrayOf(0f, 0.38f, 0.90f),
            Shader.TileMode.CLAMP,
        )
        val grainBrush = ShaderBrush(
            ComposeShader(grainBitmapShader, grainMaskShader, PorterDuff.Mode.DST_IN),
        )
        val grainHeight = atmosphereHeight * 0.90f
        val supportsSoftLight = Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q
        val grainBlend = if (supportsSoftLight) BlendMode.Softlight else BlendMode.SrcOver
        // Plain source-over white is much stronger than soft-light, so the fallback stays faint.
        val grainAlpha = when {
            supportsSoftLight -> if (isDark) 0.14f else 0.45f
            else -> if (isDark) 0.04f else 0.10f
        }

        onDrawBehind {
            drawRect(brush = baseVerticalBrush)
            if (darkRadialGlowBrush != null) {
                clipRect {
                    scale(scaleX = 1f, scaleY = glowScaleY, pivot = glowCenter) {
                        drawCircle(
                            brush = darkRadialGlowBrush,
                            radius = glowRadiusX,
                            center = glowCenter,
                        )
                    }
                }
            }
            drawRect(
                brush = grainBrush,
                topLeft = Offset.Zero,
                size = Size(w, grainHeight.coerceAtMost(size.height)),
                alpha = grainAlpha,
                blendMode = grainBlend,
            )
        }
    }
}

/**
 * Empty state that guides the next step: what is missing, why it matters and, when there is one,
 * the action that fills it (instead of a dead "Nenhum item" card).
 */
@Composable
fun OpenMonetisEmptyState(
    icon: ImageVector,
    title: String,
    modifier: Modifier = Modifier,
    message: String? = null,
    actionLabel: String? = null,
    actionIcon: ImageVector? = null,
    onAction: (() -> Unit)? = null,
) {
    val colors = OpenMonetisTheme.colors
    OpenMonetisSurfaceCard(
        modifier = modifier,
        contentPadding = PaddingValues(horizontal = 24.dp, vertical = 32.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(colors.brand.copy(alpha = if (colors.isDark) 0.16f else 0.12f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = colors.brandStrong,
                    modifier = Modifier.size(28.dp),
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = colors.foreground,
                textAlign = TextAlign.Center,
            )
            if (!message.isNullOrBlank()) {
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.mutedForeground,
                    textAlign = TextAlign.Center,
                )
            }
            if (actionLabel != null && onAction != null) {
                Spacer(modifier = Modifier.height(8.dp))
                OpenMonetisSecondaryButton(
                    text = actionLabel,
                    onClick = onAction,
                    leadingIcon = actionIcon,
                    modifier = Modifier.widthIn(min = 200.dp),
                )
            }
        }
    }
}
