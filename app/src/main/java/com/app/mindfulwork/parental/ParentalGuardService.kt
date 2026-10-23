package com.app.mindfulwork.parental

import android.accessibilityservice.AccessibilityService
import android.view.accessibility.AccessibilityEvent

class ParentalGuardService : AccessibilityService() {
    override fun onServiceConnected() {
        super.onServiceConnected()
        ChildMonitoringNotifier.syncAsync(this)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return
        if (event.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return
        val pkg = event.packageName?.toString() ?: return
        if (ChildLockGate.shouldReturnHome(pkg)) {
            performGlobalAction(GLOBAL_ACTION_HOME)
        }
    }

    override fun onInterrupt() = Unit
}
