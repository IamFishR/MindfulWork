package com.app.mindfulwork.parental

import org.junit.Assert.assertEquals
import org.junit.Test

class ParentalSystemScreensTest {
    @Test
    fun cameraSettingsPointsAtThisApp() {
        assertEquals("package:com.app.mindfulwork", ParentalSystemScreens.cameraSettingsTarget("com.app.mindfulwork"))
        assertEquals(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS, ParentalSystemScreens.CAMERA_ACTION)
    }

    @Test
    fun notificationSettingsPointsAtThisApp() {
        assertEquals("com.app.mindfulwork", ParentalSystemScreens.notificationSettingsTarget("com.app.mindfulwork"))
        assertEquals(
            android.provider.Settings.ACTION_APP_NOTIFICATION_SETTINGS,
            ParentalSystemScreens.NOTIFICATION_ACTION
        )
    }

    @Test
    fun consentStackShowsHomeFirstThenUsageThenAccessibility() {
        val stack = ParentalSystemScreens.consentActions("home-role")
        assertEquals(3, stack.size)
        assertEquals(android.provider.Settings.ACTION_ACCESSIBILITY_SETTINGS, stack[0])
        assertEquals(android.provider.Settings.ACTION_USAGE_ACCESS_SETTINGS, stack[1])
        assertEquals("home-role", stack[2])
    }
}
