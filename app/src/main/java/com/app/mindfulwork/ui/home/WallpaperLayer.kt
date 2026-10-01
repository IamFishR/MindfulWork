package com.app.mindfulwork.ui.home

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.app.mindfulwork.ui.LocalHazeState
import com.app.mindfulwork.ui.components.WallpaperBitmaps
import com.app.mindfulwork.ui.theme.LocalGeistColors
import dev.chrisbanes.haze.hazeSource

@Composable
fun WallpaperLayer(
    opacityPercent: Int,
    modifier: Modifier = Modifier
) {
    val alpha = opacityPercent.coerceIn(0, 100) / 100f
    val colors = LocalGeistColors.current
    val hazeState = LocalHazeState.current
    val context = LocalContext.current
    DisposableEffect(context) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(c: Context?, intent: Intent?) {
                WallpaperBitmaps.cached = null
            }
        }
        val filter = IntentFilter(Intent.ACTION_WALLPAPER_CHANGED)
        if (Build.VERSION.SDK_INT >= 33) {
            context.registerReceiver(receiver, filter, Context.RECEIVER_NOT_EXPORTED)
        } else {
            @Suppress("DEPRECATION")
            context.registerReceiver(receiver, filter)
        }
        onDispose { runCatching { context.unregisterReceiver(receiver) } }
    }
    Box(
        modifier
            .fillMaxSize()
            .then(
                if (hazeState != null) {
                    Modifier.hazeSource(state = hazeState, zIndex = 0f)
                } else {
                    Modifier
                }
            )
            .then(
                if (alpha > 0f) {
                    Modifier.background(colors.background.copy(alpha = alpha))
                } else {
                    Modifier
                }
            )
    )
}
