package com.app.mindfulwork.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import com.app.mindfulwork.ui.theme.LocalGeistColors
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.materials.ExperimentalHazeMaterialsApi
import dev.chrisbanes.haze.materials.HazeMaterials

/**
 * Backdrop blur source for frosted overlays and sheets.
 * Provided by [com.app.mindfulwork.MainActivity]; null in previews.
 */
val LocalHazeState = compositionLocalOf<HazeState?> { null }

@OptIn(ExperimentalHazeMaterialsApi::class)
@Composable
fun rememberFrostStyle(thin: Boolean = false): HazeStyle {
    val colors = LocalGeistColors.current
    // Geist background is opaque. MaterialTheme.surface is transparent and hides blur.
    return if (thin) {
        HazeMaterials.thin(containerColor = colors.background)
    } else {
        HazeMaterials.ultraThin(containerColor = colors.background)
    }
}
