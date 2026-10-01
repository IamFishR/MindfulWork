package com.app.mindfulwork.notifications

import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.app.mindfulwork.MindfulWorkApplication
import com.app.mindfulwork.data.SettingsRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class BatchNotificationService : NotificationListenerService() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private lateinit var settings: SettingsRepository

    override fun onCreate() {
        super.onCreate()
        settings = (application as MindfulWorkApplication).settingsRepository
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        if (sbn == null || sbn.packageName == packageName || sbn.isOngoing) return
        scope.launch {
            val enabled = runCatching { settings.settings.first().batchNotifications }.getOrDefault(false)
            if (!enabled) return@launch
            runCatching { snoozeNotification(sbn.key, TWO_HOURS_MS) }
        }
    }

    companion object {
        private const val TWO_HOURS_MS = 2 * 60 * 60 * 1000L
    }
}
