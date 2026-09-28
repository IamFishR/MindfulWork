package com.app.mindfulwork.ui.theme

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.unit.IntSize
import com.app.mindfulwork.ui.motion.LocalReducedMotion
import kotlin.math.roundToInt

private const val CROSSFADE_MS = 350

/**
 * Switches Geist light/dark and monochrome immediately, then fades a snapshot of the
 * previous frame out on top. Tokens are not lerped, so text never meets the background
 * at the same grey. [previewCrossfadeFraction] draws that same stack without a capture:
 * 0 is fully the previous theme, 1 is fully the new one.
 */
@Composable
fun ThemeCrossfade(
    dark: Boolean,
    monochrome: Boolean,
    modifier: Modifier = Modifier,
    previewCrossfadeFraction: Float? = null,
    previewFromDark: Boolean = !dark,
    previewFromMonochrome: Boolean = monochrome,
    content: @Composable (dark: Boolean, monochrome: Boolean) -> Unit
) {
    if (previewCrossfadeFraction != null) {
        val fraction = previewCrossfadeFraction.coerceIn(0f, 1f)
        Box(modifier.fillMaxSize()) {
            content(dark, monochrome)
            if (fraction < 0.999f) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .graphicsLayer { alpha = 1f - fraction }
                ) {
                    content(previewFromDark, previewFromMonochrome)
                }
            }
        }
        return
    }

    val reducedMotion = LocalReducedMotion.current
    var shownDark by remember { mutableStateOf(dark) }
    var shownMono by remember { mutableStateOf(monochrome) }
    var overlay by remember { mutableStateOf<ImageBitmap?>(null) }
    val overlayAlpha = remember { Animatable(0f) }
    val layer = rememberGraphicsLayer()
    val hasFrame = remember { mutableStateOf(false) }

    LaunchedEffect(dark, monochrome, reducedMotion) {
        val unchanged = shownDark == dark && shownMono == monochrome
        if (unchanged && overlay == null) return@LaunchedEffect
        if (reducedMotion || !hasFrame.value) {
            shownDark = dark
            shownMono = monochrome
            overlay = null
            return@LaunchedEffect
        }
        val shot = runCatching { layer.toImageBitmap() }.getOrNull()
        if (shot == null || shot.width <= 1 || shot.height <= 1) {
            shownDark = dark
            shownMono = monochrome
            overlay = null
            return@LaunchedEffect
        }
        overlay = shot
        try {
            overlayAlpha.snapTo(1f)
            shownDark = dark
            shownMono = monochrome
            overlayAlpha.animateTo(
                targetValue = 0f,
                animationSpec = tween(durationMillis = CROSSFADE_MS, easing = FastOutSlowInEasing)
            )
        } finally {
            overlay = null
        }
    }

    val fading = overlay
    Box(
        modifier
            .fillMaxSize()
            .drawWithContent {
                val width = size.width.roundToInt()
                val height = size.height.roundToInt()
                if (width <= 1 || height <= 1) {
                    drawContent()
                    return@drawWithContent
                }
                layer.record(
                    density = this,
                    layoutDirection = layoutDirection,
                    size = IntSize(width, height)
                ) {
                    this@drawWithContent.drawContent()
                }
                drawLayer(layer)
                if (!hasFrame.value) hasFrame.value = true
                val bitmap = fading
                val alpha = overlayAlpha.value
                if (bitmap != null && alpha > 0.001f) {
                    drawImage(
                        image = bitmap,
                        dstSize = IntSize(width, height),
                        alpha = alpha.coerceIn(0f, 1f)
                    )
                }
            }
    ) {
        content(shownDark, shownMono)
    }
}
