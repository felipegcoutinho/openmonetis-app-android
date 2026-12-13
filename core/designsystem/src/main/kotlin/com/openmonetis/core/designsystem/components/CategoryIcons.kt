package com.openmonetis.core.designsystem.components

import androidx.compose.ui.graphics.vector.ImageVector

/**
 * Resolves OpenMonetis web Lucide category icon names (from `categories.icon` / `transaction.categoryIcon`)
 * directly to the exact bundled Lucide SVG ImageVectors from `openmonetis-v2`.
 */
object OpenMonetisCategoryIcons {

    private val aliases: Map<String, String> = mapOf(
        "chart" to "chart-no-axes-combined",
        "restaurant" to "utensils-crossed",
        "home" to "house",
        "building" to "building-2",
        "briefcase" to "briefcase-business",
        "gamepad" to "gamepad-2",
        "music" to "music-2",
        "mic" to "mic-2",
        "train" to "train-front",
        "clock" to "clock-3",
        "calendar" to "calendar-days",
        "globe" to "globe-2",
        "lock" to "lock-keyhole",
        "key" to "key-round",
        "more-horizontal" to "ellipsis",
        "bank" to "landmark",
        "dollar-sign" to "circle-dollar-sign",
        "payments" to "banknote",
    )

    fun resolve(
        iconName: String?,
        fallback: ImageVector = LucideIcons.Tag,
    ): ImageVector {
        val raw = iconName?.trim()?.lowercase().orEmpty()
        if (raw.isEmpty()) return fallback
        val canonical = aliases[raw] ?: raw
        return LucideIcons.get(canonical) ?: fallback
    }
}
