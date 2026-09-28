package com.app.mindfulwork.ui.theme

import android.app.Activity
import android.graphics.Color as AndroidColor
import android.os.Build
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.app.mindfulwork.data.ThemeMode
import com.app.mindfulwork.ui.motion.LocalReducedMotion

val LocalGeistColors = staticCompositionLocalOf { geistColors(dark = false) }

@Composable
fun MindfulWorkTheme(
    themeMode: ThemeMode,
    monochrome: Boolean, // applied by the activity graphics layer
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val dark = when (themeMode) {
        ThemeMode.System -> systemDark
        ThemeMode.Light -> false
        ThemeMode.Dark -> true
    }
    val reducedMotion = LocalReducedMotion.current
    val animatedDark by animateFloatAsState(
        targetValue = if (dark) 1f else 0f,
        animationSpec = tween(durationMillis = 360),
        label = "themeCrossfade"
    )
    val darkFraction = if (reducedMotion) {
        if (dark) 1f else 0f
    } else {
        animatedDark
    }
    val colors = blendGeist(geistColors(dark = false), geistColors(dark = true), darkFraction)
    val view = LocalView.current
    if (!view.isInEditMode && view.context is Activity) {
        SideEffect {
            val window = (view.context as Activity).window
            window.statusBarColor = AndroidColor.TRANSPARENT
            window.navigationBarColor = AndroidColor.TRANSPARENT
            if (Build.VERSION.SDK_INT >= 29) {
                window.isStatusBarContrastEnforced = false
                window.isNavigationBarContrastEnforced = false
            }
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !dark
                isAppearanceLightNavigationBars = !dark
            }
        }
    }

    val scheme = if (dark) {
        darkColorScheme(
            primary = colors.textPrimary,
            onPrimary = colors.background,
            background = Color.Transparent,
            onBackground = colors.textPrimary,
            surface = Color.Transparent,
            onSurface = colors.textPrimary,
            outline = colors.border
        )
    } else {
        lightColorScheme(
            primary = colors.textPrimary,
            onPrimary = colors.background,
            background = Color.Transparent,
            onBackground = colors.textPrimary,
            surface = Color.Transparent,
            onSurface = colors.textPrimary,
            outline = colors.border
        )
    }

    CompositionLocalProvider(LocalGeistColors provides colors) {
        MaterialTheme(colorScheme = scheme, content = content)
    }
}

fun grayscaleMatrix(): ColorMatrix = ColorMatrix(
    floatArrayOf(
        0.33f, 0.33f, 0.33f, 0f, 0f,
        0.33f, 0.33f, 0.33f, 0f, 0f,
        0.33f, 0.33f, 0.33f, 0f, 0f,
        0f, 0f, 0f, 1f, 0f
    )
)
