package com.app.mindfulwork.util

import android.graphics.drawable.Drawable
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.drawable.toBitmap

object AppIcons {
    private val cache = LruCache<String, ImageBitmap>(64)

    fun bitmap(id: String, drawable: Drawable): ImageBitmap {
        cache.get(id)?.let { return it }
        val created = drawable.toBitmap().asImageBitmap()
        cache.put(id, created)
        return created
    }
}
