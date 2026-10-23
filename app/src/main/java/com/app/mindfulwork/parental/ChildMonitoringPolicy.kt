package com.app.mindfulwork.parental

enum class ChildMonitoringServiceAction {
    Start,
    Stop
}

object ChildMonitoringPolicy {
    const val CHANNEL_ID = "parental_control_status"
    const val CHANNEL_NAME = "Parental control status"
    const val NOTIFICATION_ID = 110
    const val TITLE = "MindfulWork is active"
    const val BODY = "Your parent manages focus rules on this device."

    fun isActive(mode: ParentalMode, paired: Boolean): Boolean =
        mode == ParentalMode.Child && paired

    fun isActive(modeRaw: String?, paired: Boolean): Boolean =
        isActive(ParentalMode.fromStored(modeRaw), paired)

    fun serviceAction(mode: ParentalMode, paired: Boolean): ChildMonitoringServiceAction =
        if (isActive(mode, paired)) {
            ChildMonitoringServiceAction.Start
        } else {
            ChildMonitoringServiceAction.Stop
        }

    fun serviceAction(modeRaw: String?, paired: Boolean): ChildMonitoringServiceAction =
        serviceAction(ParentalMode.fromStored(modeRaw), paired)

    fun needsRuntimePermission(sdkInt: Int): Boolean = sdkInt >= 33
}
