package com.app.mindfulwork.ui.components

import android.app.WallpaperManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.os.Build
import android.view.View
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.app.mindfulwork.ui.theme.LocalGeistColors
import kotlin.math.max

/**
 * Opaque frosted glass over a snapshot of the launcher (wallpaper + UI).
 * Haze cannot sample FLAG_SHOW_WALLPAPER, and window blur is off on this device.
 */
@Composable
fun FrostedLayer(
    snapshot: ImageBitmap,
    tintAlpha: Float = 0.22f,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val colors = LocalGeistColors.current
    Box(
        modifier
            .fillMaxSize()
            .zIndex(8f)
    ) {
        Image(
            bitmap = snapshot,
            contentDescription = null,
            contentScale = ContentScale.FillBounds,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                .blur(36.dp, edgeTreatment = BlurredEdgeTreatment.Rectangle)
        )
        Box(
            Modifier
                .fillMaxSize()
                .background(colors.background.copy(alpha = tintAlpha))
        )
        content()
    }
}

fun captureLauncherFrost(view: View): ImageBitmap? {
    val width = view.width
    val height = view.height
    if (width <= 1 || height <= 1) return null
    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val wallpaper = WallpaperBitmaps.get(view.context)
    if (wallpaper != null) {
        drawBitmapCropped(canvas, wallpaper, width, height)
    } else {
        canvas.drawColor(android.graphics.Color.BLACK)
    }
    val ui = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val uiCanvas = Canvas(ui)
    uiCanvas.translate(-view.scrollX.toFloat(), -view.scrollY.toFloat())
    view.draw(uiCanvas)
    canvas.drawBitmap(ui, 0f, 0f, Paint(Paint.FILTER_BITMAP_FLAG))
    ui.recycle()
    return bitmap.asImageBitmap()
}

internal object WallpaperBitmaps {
    @Volatile
    var cached: Bitmap? = null

    fun get(context: android.content.Context): Bitmap? {
        cached?.let { return it }
        val loaded = loadWallpaperBitmap(context)
        cached = loaded
        return loaded
    }
}

internal fun loadWallpaperBitmap(context: android.content.Context): Bitmap? {
    val wm = WallpaperManager.getInstance(context.applicationContext)
    val metrics = context.resources.displayMetrics
    val width = metrics.widthPixels.coerceAtLeast(1)
    val height = metrics.heightPixels.coerceAtLeast(1)

    fun fromDrawable(drawable: android.graphics.drawable.Drawable): Bitmap {
        val out = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        drawable.setBounds(0, 0, width, height)
        drawable.draw(canvas)
        return out
    }

    if (Build.VERSION.SDK_INT >= 24) {
        runCatching {
            wm.getWallpaperFile(WallpaperManager.FLAG_SYSTEM)?.use { pfd ->
                BitmapFactory.decodeFileDescriptor(pfd.fileDescriptor)
            }
        }.getOrNull()?.let { return it }
    }

    if (Build.VERSION.SDK_INT >= 33) {
        runCatching { wm.peekFastDrawable() }.getOrNull()?.let { return fromDrawable(it) }
    }

    runCatching { wm.fastDrawable ?: wm.peekDrawable() ?: wm.drawable }
        .getOrNull()
        ?.let { return fromDrawable(it) }

    if (Build.VERSION.SDK_INT >= 24) {
        runCatching { wm.getDrawable(WallpaperManager.FLAG_SYSTEM) }.getOrNull()?.let {
            return fromDrawable(it)
        }
    }

    return null
}

private fun drawBitmapCropped(canvas: Canvas, bitmap: Bitmap, width: Int, height: Int) {
    val scale = max(width.toFloat() / bitmap.width, height.toFloat() / bitmap.height)
    val drawW = bitmap.width * scale
    val drawH = bitmap.height * scale
    val left = (width - drawW) / 2f
    val top = (height - drawH) / 2f
    val paint = Paint(Paint.FILTER_BITMAP_FLAG)
    canvas.drawBitmap(bitmap, null, RectF(left, top, left + drawW, top + drawH), paint)
}
