package com.app.mindfulwork.ui.motion

import android.content.ContentResolver
import android.provider.Settings
import androidx.compose.runtime.staticCompositionLocalOf

val LocalReducedMotion = staticCompositionLocalOf { false }

fun isReducedMotion(contentResolver: ContentResolver): Boolean {
    val scale = Settings.Global.getFloat(
        contentResolver,
        Settings.Global.ANIMATOR_DURATION_SCALE,
        1f
    )
    return scale == 0f
}
