package com.app.mindfulwork.ui.components

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import kotlin.math.abs

fun Modifier.swipeHorizontally(
    enabled: Boolean = true,
    onSwipeLeft: (() -> Unit)? = null,
    onSwipeRight: (() -> Unit)? = null
): Modifier {
    if (!enabled || (onSwipeLeft == null && onSwipeRight == null)) return this
    return pointerInput(onSwipeLeft, onSwipeRight) {
        val trigger = 72.dp.toPx()
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            while (true) {
                val event = awaitPointerEvent()
                val change = event.changes.firstOrNull() ?: break
                val dx = change.position.x - down.position.x
                val dy = change.position.y - down.position.y
                if (!change.pressed) {
                    if (abs(dx) > trigger && abs(dx) > abs(dy) * 1.2f) {
                        if (dx < 0) onSwipeLeft?.invoke() else onSwipeRight?.invoke()
                    }
                    break
                }
            }
        }
    }
}

fun Modifier.swipeDownFromTop(onSwipe: () -> Unit): Modifier = pointerInput(onSwipe) {
    val maxStartY = 120.dp.toPx()
    val trigger = 64.dp.toPx()
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false)
        if (down.position.y > maxStartY) return@awaitEachGesture
        while (true) {
            val event = awaitPointerEvent()
            val change = event.changes.firstOrNull() ?: break
            val dy = change.position.y - down.position.y
            val dx = change.position.x - down.position.x
            if (!change.pressed) {
                if (dy > trigger && dy > abs(dx) * 1.2f) onSwipe()
                break
            }
        }
    }
}
