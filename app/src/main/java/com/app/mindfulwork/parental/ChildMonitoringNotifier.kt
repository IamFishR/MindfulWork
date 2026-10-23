package com.app.mindfulwork.parental

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.app.mindfulwork.MainActivity
import com.app.mindfulwork.MindfulWorkApplication
import com.app.mindfulwork.R
import com.app.mindfulwork.data.AppSettings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

object ChildMonitoringNotifier {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    fun canPost(context: Context): Boolean {
        if (ChildMonitoringPolicy.needsRuntimePermission(Build.VERSION.SDK_INT)) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return false
        }
        return NotificationManagerCompat.from(context).areNotificationsEnabled()
    }

    fun sync(context: Context, settings: AppSettings) {
        if (ChildMonitoringPolicy.isActive(settings.parentalMode, settings.parentalPaired)) {
            show(context)
        } else {
            cancel(context)
        }
    }

    fun syncAsync(context: Context, onComplete: (() -> Unit)? = null) {
        val appContext = context.applicationContext
        scope.launch {
            try {
                val app = appContext as? MindfulWorkApplication ?: return@launch
                val settings = app.settingsRepository.settings.first()
                sync(appContext, settings)
            } finally {
                onComplete?.invoke()
            }
        }
    }

    fun show(context: Context) {
        val appContext = context.applicationContext
        ensureChannel(appContext)
        if (!canPost(appContext)) return
        val notification = NotificationCompat.Builder(appContext, ChildMonitoringPolicy.CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_monitoring)
            .setContentTitle(ChildMonitoringPolicy.TITLE)
            .setContentText(ChildMonitoringPolicy.BODY)
            .setStyle(NotificationCompat.BigTextStyle().bigText(ChildMonitoringPolicy.BODY))
            .setOngoing(true)
            .setAutoCancel(false)
            .setSilent(true)
            .setOnlyAlertOnce(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setCategory(NotificationCompat.CATEGORY_STATUS)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setContentIntent(contentIntent(appContext))
            .build()
        try {
            NotificationManagerCompat.from(appContext).notify(
                ChildMonitoringPolicy.NOTIFICATION_ID,
                notification
            )
        } catch (_: SecurityException) {
            // Android 13+ without POST_NOTIFICATIONS. Hint in the child UI covers this.
        }
    }

    fun cancel(context: Context) {
        NotificationManagerCompat.from(context.applicationContext)
            .cancel(ChildMonitoringPolicy.NOTIFICATION_ID)
    }

    private fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        val existing = manager.getNotificationChannel(ChildMonitoringPolicy.CHANNEL_ID)
        if (existing != null) return
        val channel = NotificationChannel(
            ChildMonitoringPolicy.CHANNEL_ID,
            ChildMonitoringPolicy.CHANNEL_NAME,
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = ChildMonitoringPolicy.BODY
            setSound(null, null)
            enableVibration(false)
            setShowBadge(false)
        }
        manager.createNotificationChannel(channel)
    }

    private fun contentIntent(context: Context): PendingIntent {
        val launch = Intent(context, MainActivity::class.java).apply {
            action = Intent.ACTION_MAIN
            addCategory(Intent.CATEGORY_LAUNCHER)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        return PendingIntent.getActivity(
            context,
            0,
            launch,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
