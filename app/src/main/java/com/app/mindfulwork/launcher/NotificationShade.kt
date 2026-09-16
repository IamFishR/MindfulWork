package com.app.mindfulwork.launcher

import android.content.Context

object NotificationShade {
    fun expand(context: Context) {
        runCatching {
            val service = context.getSystemService("statusbar") ?: return
            service.javaClass.getMethod("expandNotificationsPanel").invoke(service)
        }
    }
}
