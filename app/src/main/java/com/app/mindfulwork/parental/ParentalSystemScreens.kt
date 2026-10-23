package com.app.mindfulwork.parental

import android.content.Intent
import android.net.Uri
import android.provider.Settings

object ParentalSystemScreens {
    const val CAMERA_ACTION = Settings.ACTION_APPLICATION_DETAILS_SETTINGS
    const val USAGE_ACTION = Settings.ACTION_USAGE_ACCESS_SETTINGS
    const val ACCESSIBILITY_ACTION = Settings.ACTION_ACCESSIBILITY_SETTINGS
    const val NOTIFICATION_ACTION = Settings.ACTION_APP_NOTIFICATION_SETTINGS

    fun cameraSettingsTarget(packageName: String): String = "package:$packageName"

    fun notificationSettingsTarget(packageName: String): String = packageName

    fun cameraAppSettings(packageName: String): Intent =
        Intent(CAMERA_ACTION).apply {
            data = Uri.fromParts("package", packageName, null)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

    fun usageAccess(): Intent = Intent(USAGE_ACTION).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

    fun accessibility(): Intent = Intent(ACCESSIBILITY_ACTION).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

    fun notificationSettings(packageName: String): Intent =
        Intent(NOTIFICATION_ACTION).apply {
            putExtra(Settings.EXTRA_APP_PACKAGE, packageName)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

    fun consentActions(homeAction: String): List<String> = listOf(
        ACCESSIBILITY_ACTION,
        USAGE_ACTION,
        homeAction
    )

    fun consentStack(home: Intent): Array<Intent> = arrayOf(
        accessibility(),
        usageAccess(),
        home
    )
}
