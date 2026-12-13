package com.openmonetis.core.designsystem.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

object OpenMonetisRadii {
    val Control: Dp = 14.dp
    val Card: Dp = 20.dp
    val Sheet: Dp = 26.dp
    val Pill: Dp = 999.dp

    /**
     * Concentric inner radius helper so nested containers never pinch visually.
     */
    fun concentricInner(outer: Dp, padding: Dp): Dp = (outer - padding).coerceAtLeast(6.dp)
}

val OpenMonetisShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(OpenMonetisRadii.Control),
    medium = RoundedCornerShape(OpenMonetisRadii.Card),
    large = RoundedCornerShape(OpenMonetisRadii.Sheet),
    extraLarge = RoundedCornerShape(28.dp),
)
