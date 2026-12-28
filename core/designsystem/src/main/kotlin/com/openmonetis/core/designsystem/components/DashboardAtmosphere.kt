package com.openmonetis.core.designsystem.components

import android.content.res.Resources
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BitmapShader
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Shader
import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.statusBars
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.openmonetis.core.designsystem.R
import com.openmonetis.core.designsystem.theme.OpenMonetisTheme
import kotlin.math.roundToInt

/** Height of the web navbar (`--navbar-height: 3.5rem`): the first band stays solid behind it. */
private val AtmosphereSolidBase = 56.dp

/** One dither cell: the web draws each mask pixel at 2 CSS px. */
private val AtmosphereCell = 2.dp

/**
 * Stretch of the wave shown at the left edge (web `--atmosphere-wave-x`). The web uses -230px for
 * its left-aligned greeting; here the hero is centered, and this is where the full-strength band
 * is shallowest at the center of a phone, so its dither stays above the "Saldo em contas" label.
 */
private val AtmosphereWaveOffset = (-118).dp

/** Web group opacity of `.dark[data-palette="openmonetis-dark"] .dashboard-atmosphere`. */
private const val AtmosphereDarkOpacity = 0.3f

/**
 * Recreates the web `.dashboard-atmosphere` background: flat wavy bands of colour that dissolve
 * into each other through an ordered dither, like a printed halftone.
 *
 * The two masks are the same PNGs the web uses (`scripts/generate-dashboard-atmosphere.mjs` in
 * `openmonetis-v2`). They are tinted once per theme into a single tile, so each frame only draws
 * two rects, with no `saveLayer` even for the dark mode group opacity.
 */
@Composable
fun Modifier.dashboardAtmosphereBackground(): Modifier {
    val colors = OpenMonetisTheme.colors
    val resources = LocalContext.current.resources
    val statusBarTopPx = WindowInsets.statusBars.getTop(LocalDensity.current)
    val opacity = if (colors.isDark) AtmosphereDarkOpacity else 1f
    val coreColor = colors.heroAtmosphereTint.copy(alpha = opacity)
    val outerColor = colors.heroAtmosphereOuter.copy(alpha = opacity)
    val tile = remember(resources, coreColor, outerColor) {
        buildAtmosphereTile(resources, coreColor, outerColor)
    }

    return this.drawWithCache {
        val solidPx = (statusBarTopPx + AtmosphereSolidBase.toPx()).roundToInt().toFloat()
        // Whole-pixel cells keep the dither regular on fractional densities (e.g. 2.625x).
        val cellPx = AtmosphereCell.toPx().roundToInt().coerceAtLeast(1).toFloat()
        val waveOffsetPx = (AtmosphereWaveOffset / AtmosphereCell).roundToInt() * cellPx
        val wavePaint = Paint().apply {
            // Nearest-neighbour sampling, like the web `image-rendering: pixelated`.
            isFilterBitmap = false
            isAntiAlias = false
            shader = BitmapShader(tile, Shader.TileMode.REPEAT, Shader.TileMode.CLAMP).apply {
                setLocalMatrix(
                    Matrix().apply {
                        setScale(cellPx, cellPx)
                        postTranslate(waveOffsetPx, solidPx)
                    },
                )
            }
        }
        // Fixed height, regardless of how tall the hero content is.
        val waveBottomPx = solidPx + tile.height * cellPx

        onDrawBehind {
            drawRect(color = coreColor, topLeft = Offset.Zero, size = Size(size.width, solidPx))
            drawContext.canvas.nativeCanvas.drawRect(0f, solidPx, size.width, waveBottomPx, wavePaint)
        }
    }
}

/** Tints both masks into one tile, with the full-strength band replacing the paler ones below it. */
private fun buildAtmosphereTile(resources: Resources, coreColor: Color, outerColor: Color): Bitmap {
    val core = decodeMask(resources, R.drawable.dashboard_atmosphere_core)
    val outer = decodeMask(resources, R.drawable.dashboard_atmosphere_outer)
    val width = core.width
    val height = core.height
    val corePixels = IntArray(width * height).also { core.getPixels(it, 0, width, 0, 0, width, height) }
    val pixels = IntArray(width * height).also { outer.getPixels(it, 0, width, 0, 0, width, height) }
    val coreArgb = coreColor.toArgb()
    val outerRgb = outerColor.toArgb() and 0x00FFFFFF
    for (i in pixels.indices) {
        pixels[i] = if (corePixels[i] ushr 24 != 0) {
            coreArgb
        } else {
            val alpha = ((pixels[i] ushr 24) * outerColor.alpha).roundToInt()
            (alpha shl 24) or outerRgb
        }
    }
    return Bitmap.createBitmap(pixels, width, height, Bitmap.Config.ARGB_8888)
}

private fun decodeMask(resources: Resources, @DrawableRes id: Int): Bitmap =
    BitmapFactory.decodeResource(
        resources,
        id,
        BitmapFactory.Options().apply { inScaled = false },
    )
