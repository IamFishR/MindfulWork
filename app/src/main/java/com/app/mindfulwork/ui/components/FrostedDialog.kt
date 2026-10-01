package com.app.mindfulwork.ui.components

import android.app.Activity
import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import android.graphics.drawable.ColorDrawable
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.view.PixelCopy
import android.view.View
import android.view.WindowManager
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import com.app.mindfulwork.ui.theme.LocalGeistColors
import kotlin.coroutines.resume
import kotlinx.coroutines.suspendCancellableCoroutine

/**
 * Full-screen dialog that frosts the launcher, including the live wallpaper.
 * Window blur is off on many devices; PixelCopy of the activity is the fallback.
 */
@Composable
fun FrostedDialog(
    onDismiss: () -> Unit,
    tintAlpha: Float = 0.28f,
    content: @Composable BoxScope.() -> Unit
) {
    val view = LocalView.current
    val colors = LocalGeistColors.current
    var snapshot by remember { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(view) {
        snapshot = captureActivityWindow(view)
    }
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        ApplyWindowFrost()
        Box(modifier = Modifier.fillMaxSize()) {
            snapshot?.let { bitmap ->
                Image(
                    bitmap = bitmap,
                    contentDescription = null,
                    contentScale = ContentScale.FillBounds,
                    modifier = Modifier
                        .fillMaxSize()
                        .blur(28.dp)
                )
            }
            Box(
                Modifier
                    .fillMaxSize()
                    .background(colors.background.copy(alpha = tintAlpha))
            )
            content()
        }
    }
}

@Composable
private fun ApplyWindowFrost() {
    val view = LocalView.current
    DisposableEffect(view) {
        val window = (view.parent as? DialogWindowProvider)?.window
        if (window != null) {
            window.setBackgroundDrawable(ColorDrawable(AndroidColor.TRANSPARENT))
            window.setDimAmount(0f)
            if (Build.VERSION.SDK_INT >= 31) {
                window.addFlags(WindowManager.LayoutParams.FLAG_BLUR_BEHIND)
                val attrs = window.attributes
                attrs.blurBehindRadius = 64
                window.attributes = attrs
                window.setBackgroundBlurRadius(80)
            }
        }
        onDispose { }
    }
}

private suspend fun captureActivityWindow(view: View): ImageBitmap? {
    val activity = view.context as? Activity ?: return null
    val window = activity.window ?: return null
    val root = window.decorView
    val width = root.width
    val height = root.height
    if (width <= 1 || height <= 1) return null
    return suspendCancellableCoroutine { cont ->
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        try {
            PixelCopy.request(window, bitmap, { result ->
                if (cont.isActive) {
                    cont.resume(
                        if (result == PixelCopy.SUCCESS) bitmap.asImageBitmap() else null
                    )
                } else {
                    bitmap.recycle()
                }
            }, Handler(Looper.getMainLooper()))
        } catch (_: Throwable) {
            bitmap.recycle()
            if (cont.isActive) cont.resume(null)
        }
    }
}
