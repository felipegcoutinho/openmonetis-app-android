package com.openmonetis.core.designsystem.components

import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import kotlin.math.abs

/**
 * Horizontal swipe gesture to move between segmented tabs (e.g. Contas/Cartões, Ativas/Arquivadas).
 *
 * Vertical scrolling of inner lists keeps priority: only a clearly horizontal drag beyond
 * [thresholdDp] switches the tab. Swiping left goes to the next tab, right to the previous one.
 */
fun Modifier.swipeBetweenTabs(
    currentIndex: Int,
    tabCount: Int,
    enabled: Boolean = true,
    onEdgeSwipe: ((direction: Int) -> Unit)? = null,
    onSelectIndex: (Int) -> Unit,
): Modifier = composed {
    if (!enabled || tabCount < 1 || currentIndex < 0) return@composed this
    if (tabCount < 2 && onEdgeSwipe == null) return@composed this
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val thresholdPx = with(density) { 64.dp.toPx() }
    val latestIndex by rememberUpdatedState(currentIndex)
    val latestOnSelect by rememberUpdatedState(onSelectIndex)
    val latestOnEdgeSwipe by rememberUpdatedState(onEdgeSwipe)

    this.pointerInput(tabCount) {
        var accumulated = 0f
        detectHorizontalDragGestures(
            onDragStart = { accumulated = 0f },
            onDragCancel = { accumulated = 0f },
            onHorizontalDrag = { change, dragAmount ->
                accumulated += dragAmount
                change.consume()
            },
            onDragEnd = {
                val delta = accumulated
                accumulated = 0f
                if (abs(delta) < thresholdPx) return@detectHorizontalDragGestures
                val direction = if (delta < 0) 1 else -1
                val target = latestIndex + direction
                if (target in 0 until tabCount && target != latestIndex) {
                    latestOnSelect(target)
                } else {
                    val edgeHandler = latestOnEdgeSwipe
                    if (edgeHandler != null) {
                        edgeHandler(direction)
                    }
                }
            },
        )
    }
}
