package com.app.mindfulwork.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.app.mindfulwork.ui.theme.LocalGeistColors

@Composable
fun WallpaperLayer(
    opacityPercent: Int,
    modifier: Modifier = Modifier
) {
    val alpha = opacityPercent.coerceIn(0, 100) / 100f
    if (alpha <= 0f) return
    val colors = LocalGeistColors.current
    Box(
        modifier
            .fillMaxSize()
            .background(colors.background.copy(alpha = alpha))
    )
}
