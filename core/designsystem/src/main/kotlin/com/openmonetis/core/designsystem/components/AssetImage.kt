package com.openmonetis.core.designsystem.components

import android.util.Base64
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.CreditCard
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.svg.SvgDecoder
import coil3.size.Size as CoilSize
import com.openmonetis.core.designsystem.theme.OpenMonetisTheme
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.CompletableDeferred

/**
 * Provides the active OpenMonetis instance base URL so relative `/logos/...` and `/avatars/...`
 * paths from the API resolve directly against the user's self-hosted web origin.
 */
val LocalInstanceBaseUrl = compositionLocalOf<String?> { null }

/**
 * Provides an async lookup function for establishment logos (`/api/v1/establishments/logo?name=...`),
 * consumed by [OpenMonetisEstablishmentLogo] across every transaction list and detail sheet.
 */
val LocalEstablishmentLogoLoader = compositionLocalOf<(suspend (String) -> String?)?> { null }

/**
 * Fast O(1) in-memory cache + in-flight deduplicator for establishment logos so scrolling
 * repeated transaction names never triggers duplicate network calls or frame flicker.
 */
object EstablishmentLogoMemoryCache {
    private const val MISS_SENTINEL = "__NO_LOGO__"
    private val resolved = ConcurrentHashMap<String, String>()
    private val inFlight = ConcurrentHashMap<String, CompletableDeferred<String?>>()

    private fun normalizeKey(name: String): String = name.trim().lowercase()

    fun peek(name: String): Pair<Boolean, String?> {
        val key = normalizeKey(name)
        if (key.isEmpty()) return true to null
        val cached = resolved[key] ?: return false to null
        return true to (if (cached == MISS_SENTINEL) null else cached)
    }

    fun put(name: String, logoUrl: String?) {
        val key = normalizeKey(name)
        if (key.isEmpty()) return
        resolved[key] = logoUrl?.takeIf { it.isNotBlank() } ?: MISS_SENTINEL
    }

    suspend fun getOrLoad(name: String, loader: suspend (String) -> String?): String? {
        val key = normalizeKey(name)
        if (key.isEmpty()) return null
        val existing = resolved[key]
        if (existing != null) return if (existing == MISS_SENTINEL) null else existing

        val newDeferred = CompletableDeferred<String?>()
        val active = inFlight.putIfAbsent(key, newDeferred)
        if (active != null) {
            return active.await()
        }
        return try {
            val loaded = runCatching { loader(name.trim()) }.getOrNull()?.takeIf { it.isNotBlank() }
            resolved[key] = loaded ?: MISS_SENTINEL
            newDeferred.complete(loaded)
            loaded
        } catch (t: Throwable) {
            newDeferred.complete(null)
            null
        } finally {
            inFlight.remove(key, newDeferred)
        }
    }

    fun clear() {
        resolved.clear()
        inFlight.clear()
    }
}

internal fun resolveAssetModel(pathOrUrl: String?, instanceBaseUrl: String?): Any? {
    val raw = pathOrUrl?.trim()?.takeIf { it.isNotEmpty() } ?: return null
    if (raw.startsWith("data:image/", ignoreCase = true) && raw.contains(";base64,")) {
        val encoded = raw.substringAfter(";base64,")
        return runCatching { Base64.decode(encoded, Base64.DEFAULT) }.getOrNull()
    }
    if (raw.startsWith("http://", ignoreCase = true) || raw.startsWith("https://", ignoreCase = true)) {
        return raw
    }
    if (raw.startsWith("/") && !instanceBaseUrl.isNullOrBlank()) {
        return "${instanceBaseUrl.trimEnd('/')}$raw"
    }
    return null
}

/**
 * Displays a bank/card/establishment logo from the OpenMonetis web server or Logo.dev with
 * subtle crisp edge outline and graceful vector icon fallback.
 */
@Composable
fun OpenMonetisBrandLogo(
    logo: String?,
    fallbackIcon: ImageVector,
    modifier: Modifier = Modifier,
    size: Dp = 42.dp,
    cornerRadius: Dp = 12.dp,
    fallbackTint: Color = OpenMonetisTheme.colors.foreground,
    fallbackBackground: Color = OpenMonetisTheme.colors.secondary,
    showBorder: Boolean = true,
    contentDescription: String? = null,
) {
    val colors = OpenMonetisTheme.colors
    val baseUrl = LocalInstanceBaseUrl.current
    val context = LocalContext.current
    val density = LocalDensity.current
    val targetPx = remember(size, density) { with(density) { size.roundToPx() }.coerceAtLeast(32) }
    val model = remember(logo, baseUrl) { resolveAssetModel(logo, baseUrl) }
    var failed by remember(model) { mutableStateOf(false) }

    @Suppress("UNUSED_VARIABLE") val ignoredCorner = cornerRadius
    val shape: Shape = CircleShape
    val outlineColor = if (colors.isDark) Color.White.copy(alpha = 0.12f) else Color.Black.copy(alpha = 0.08f)

    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(
                when {
                    model != null && !failed -> if (showBorder) Color.White else Color.Transparent
                    else -> fallbackBackground
                },
            )
            .then(if (showBorder) Modifier.border(1.dp, outlineColor, shape) else Modifier),
        contentAlignment = Alignment.Center,
    ) {
        if (model != null && !failed) {
            AsyncImage(
                model = remember(model, targetPx) {
                    ImageRequest.Builder(context)
                        .data(model)
                        .size(CoilSize(targetPx, targetPx))
                        .build()
                },
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                onError = { failed = true },
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Icon(
                imageVector = fallbackIcon,
                contentDescription = contentDescription,
                tint = fallbackTint,
                modifier = Modifier
                    .padding(size * 0.22f)
                    .fillMaxSize(),
            )
        }
    }
}

/**
 * Displays a person or user avatar (relative `/avatars/...`, Google HTTPS photo, or data URI)
 * with clean circular outline and monogram initials fallback.
 */
@Composable
fun OpenMonetisPersonAvatar(
    name: String,
    avatarUrl: String?,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
) {
    val colors = OpenMonetisTheme.colors
    val baseUrl = LocalInstanceBaseUrl.current
    val context = LocalContext.current
    val density = LocalDensity.current
    val targetPx = remember(size, density) { with(density) { size.roundToPx() }.coerceAtLeast(32) }
    val model = remember(avatarUrl, baseUrl) { resolveAssetModel(avatarUrl, baseUrl) }
    var failed by remember(model) { mutableStateOf(false) }

    val initials = remember(name) {
        name.trim()
            .split(' ')
            .filter { it.isNotBlank() }
            .take(2)
            .joinToString("") { it.first().uppercase() }
            .ifBlank { "OM" }
    }
    val outlineColor = if (colors.isDark) Color.White.copy(alpha = 0.14f) else Color.Black.copy(alpha = 0.09f)

    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(colors.accent)
            .border(1.dp, outlineColor, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        if (model != null && !failed) {
            AsyncImage(
                model = remember(model, targetPx) {
                    ImageRequest.Builder(context)
                        .data(model)
                        .size(CoilSize(targetPx, targetPx))
                        .build()
                },
                contentDescription = name,
                contentScale = ContentScale.Crop,
                onError = { failed = true },
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Text(
                text = initials,
                style = if (size >= 52.dp) MaterialTheme.typography.titleLarge else MaterialTheme.typography.titleSmall,
                color = colors.brandStrong,
            )
        }
    }
}

/**
 * Displays the establishment's real circular logo (matching OpenMonetis Web `<EstablishmentLogo>`).
 * When no establishment logo is mapped (or fails to load), falls back cleanly to a circular badge
 * displaying the transaction's category icon — never substituting the bank/card logo.
 */
@Composable
fun OpenMonetisEstablishmentLogo(
    name: String,
    categoryIcon: String?,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
    fallbackIcon: ImageVector = Icons.AutoMirrored.Outlined.ReceiptLong,
    explicitLogoUrl: String? = null,
) {
    val colors = OpenMonetisTheme.colors
    val baseUrl = LocalInstanceBaseUrl.current
    val logoLoader = LocalEstablishmentLogoLoader.current
    val context = LocalContext.current
    val density = LocalDensity.current
    val targetPx = remember(size, density) { with(density) { size.roundToPx() }.coerceAtLeast(32) }

    val (initiallyKnown, initialUrl) = remember(name, explicitLogoUrl) {
        if (!explicitLogoUrl.isNullOrBlank()) {
            true to explicitLogoUrl
        } else {
            EstablishmentLogoMemoryCache.peek(name)
        }
    }
    var resolvedLogoUrl by remember(name, explicitLogoUrl) { mutableStateOf(initialUrl) }
    var imageFailed by remember(resolvedLogoUrl) { mutableStateOf(false) }

    if (!initiallyKnown && logoLoader != null && name.isNotBlank()) {
        LaunchedEffect(name, logoLoader) {
            resolvedLogoUrl = EstablishmentLogoMemoryCache.getOrLoad(name, logoLoader)
        }
    }

    val model = remember(resolvedLogoUrl, baseUrl) { resolveAssetModel(resolvedLogoUrl, baseUrl) }
    val showImage = model != null && !imageFailed
    val categoryVector = remember(categoryIcon, fallbackIcon) {
        OpenMonetisCategoryIcons.resolve(categoryIcon, fallback = fallbackIcon)
    }

    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(if (showImage) Color.Transparent else colors.secondary),
        contentAlignment = Alignment.Center,
    ) {
        if (showImage) {
            AsyncImage(
                model = remember(model, targetPx) {
                    ImageRequest.Builder(context)
                        .data(model)
                        .size(CoilSize(targetPx, targetPx))
                        .build()
                },
                contentDescription = name,
                contentScale = ContentScale.Crop,
                onError = { imageFailed = true },
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Icon(
                imageVector = categoryVector,
                contentDescription = name,
                tint = colors.mutedForeground,
                modifier = Modifier.size(size * 0.48f),
            )
        }
    }
}

/**
 * Bundled card network flags (same SVGs as OpenMonetis Web under public/flags), so they render offline.
 */
fun cardBrandAssetUri(brand: String?): String? = when (brand?.trim()?.lowercase()) {
    "visa" -> "file:///android_asset/flags/visa.svg"
    "mastercard" -> "file:///android_asset/flags/mastercard.svg"
    "amex", "american_express" -> "file:///android_asset/flags/amex.svg"
    "elo" -> "file:///android_asset/flags/elo.svg"
    "hipercard" -> "file:///android_asset/flags/hipercard.svg"
    else -> null
}

/**
 * Standardized card-network badge (credit-card aspect ratio 1.56:1, small rounded corners).
 * Renders nothing when the brand has no bundled flag; callers should fall back to text.
 */
private val SharedSvgDecoderFactory = SvgDecoder.Factory()

@Composable
fun OpenMonetisCardBrandBadge(
    brand: String?,
    modifier: Modifier = Modifier,
    height: Dp = 20.dp,
) {
    val uri = remember(brand) { cardBrandAssetUri(brand) } ?: return
    val context = LocalContext.current
    val density = LocalDensity.current
    val width = height * 1.56f
    val shape = androidx.compose.foundation.shape.RoundedCornerShape(height * 0.22f)
    val request = remember(uri, height, density) {
        val wPx = with(density) { width.roundToPx() }.coerceAtLeast(16)
        val hPx = with(density) { height.roundToPx() }.coerceAtLeast(10)
        ImageRequest.Builder(context)
            .data(uri)
            .decoderFactory(SharedSvgDecoderFactory)
            .size(CoilSize(wPx * 2, hPx * 2))
            .build()
    }
    AsyncImage(
        model = request,
        contentDescription = brand,
        contentScale = ContentScale.Crop,
        modifier = modifier
            .size(width = width, height = height)
            .clip(shape),
    )
}

/**
 * Reusable transaction metadata subline displaying optional prefix (category/date),
 * a discreet circular card/account logo right beside the card/account name, and optional suffix.
 */
@Composable
fun OpenMonetisTransactionSubline(
    prefixText: String? = null,
    sourceName: String? = null,
    sourceLogo: String? = null,
    isCardSource: Boolean = false,
    suffixText: String? = null,
    modifier: Modifier = Modifier,
) {
    val colors = OpenMonetisTheme.colors
    val cleanPrefix = prefixText?.trim()?.takeIf { it.isNotEmpty() }
    val cleanSource = sourceName?.trim()?.takeIf { it.isNotEmpty() }
    val cleanSuffix = suffixText?.trim()?.takeIf { it.isNotEmpty() }
    if (cleanPrefix == null && cleanSource == null && cleanSuffix == null) return

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        if (cleanPrefix != null) {
            Text(
                text = cleanPrefix,
                style = MaterialTheme.typography.bodySmall,
                color = colors.mutedForeground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = if (cleanSource == null && cleanSuffix == null) Modifier else Modifier.weight(1f, fill = false),
            )
        }

        if (cleanSource != null) {
            if (cleanPrefix != null) {
                Text(
                    text = "·",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.mutedForeground,
                )
            }
            if (!sourceLogo.isNullOrBlank()) {
                OpenMonetisBrandLogo(
                    logo = sourceLogo,
                    fallbackIcon = if (isCardSource) Icons.Outlined.CreditCard else Icons.Outlined.AccountBalance,
                    size = 15.dp,
                    cornerRadius = 8.dp,
                    showBorder = false,
                )
            }
            Text(
                text = cleanSource,
                style = MaterialTheme.typography.bodySmall,
                color = colors.mutedForeground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false),
            )
        }

        if (cleanSuffix != null) {
            if (cleanPrefix != null || cleanSource != null) {
                Text(
                    text = "·",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.mutedForeground,
                )
            }
            Text(
                text = cleanSuffix,
                style = MaterialTheme.typography.bodySmall,
                color = colors.mutedForeground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
