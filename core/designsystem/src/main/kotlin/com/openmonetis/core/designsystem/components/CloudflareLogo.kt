package com.openmonetis.core.designsystem.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.openmonetis.core.designsystem.R

/** Cloudflare mark in its original colours. Decorative: always shown next to the product name. */
@Composable
fun CloudflareLogo(
    modifier: Modifier = Modifier,
    width: Dp = 28.dp,
) {
    Image(
        painter = painterResource(R.drawable.ic_brand_cloudflare),
        contentDescription = null,
        modifier = modifier
            .width(width)
            .aspectRatio(256f / 116f),
    )
}

/** Single-colour Cloudflare mark, to be tinted like the other icons of a list. */
val CloudflareGlyph: ImageVector
    @Composable get() = ImageVector.vectorResource(R.drawable.ic_brand_cloudflare_mono)
