package com.app.mindfulwork.ui.theme

import android.app.Activity
import android.graphics.Color as AndroidColor
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.app.mindfulwork.data.ThemeMode

val LocalGeistColors = staticCompositionLocalOf { geistColors(dark = false) }

/** True when the activity is drawing the greyscale filter. Tokens stay colored. */
val LocalMonochrome = staticCompositionLocalOf { false }

@Composable
fun MindfulWorkTheme(
    themeMode: ThemeMode,
    monochrome: Boolean, // applied by the activity graphics layer
    statusBarDark: Boolean? = null,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val dark = when (themeMode) {
        ThemeMode.System -> systemDark
        ThemeMode.Light -> false
        ThemeMode.Dark -> true
    }
    val colors = geistColors(dark)
    val barDark = statusBarDark ?: dark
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
                isAppearanceLightStatusBars = !barDark
                isAppearanceLightNavigationBars = !barDark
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

    CompositionLocalProvider(
        LocalGeistColors provides colors,
        LocalMonochrome provides monochrome
    ) {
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
