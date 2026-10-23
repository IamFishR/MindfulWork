package com.app.mindfulwork.parental

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ChildMonitoringPolicyTest {
    @Test
    fun activeOnlyForPairedChild() {
        assertFalse(ChildMonitoringPolicy.isActive(ParentalMode.Personal, paired = true))
        assertFalse(ChildMonitoringPolicy.isActive(ParentalMode.Parent, paired = true))
        assertFalse(ChildMonitoringPolicy.isActive(ParentalMode.Child, paired = false))
        assertTrue(ChildMonitoringPolicy.isActive(ParentalMode.Child, paired = true))
    }

    @Test
    fun readsStoredMode() {
        assertTrue(ChildMonitoringPolicy.isActive("Child", paired = true))
        assertTrue(ChildMonitoringPolicy.isActive("child", paired = true))
        assertFalse(ChildMonitoringPolicy.isActive("Child", paired = false))
        assertFalse(ChildMonitoringPolicy.isActive(null, paired = true))
        assertFalse(ChildMonitoringPolicy.isActive("Parent", paired = true))
        assertFalse(ChildMonitoringPolicy.isActive("Personal", paired = true))
    }

    @Test
    fun serviceStartsOnlyForPairedChild() {
        assertEquals(
            ChildMonitoringServiceAction.Stop,
            ChildMonitoringPolicy.serviceAction(ParentalMode.Personal, paired = true)
        )
        assertEquals(
            ChildMonitoringServiceAction.Stop,
            ChildMonitoringPolicy.serviceAction(ParentalMode.Parent, paired = true)
        )
        assertEquals(
            ChildMonitoringServiceAction.Stop,
            ChildMonitoringPolicy.serviceAction(ParentalMode.Child, paired = false)
        )
        assertEquals(
            ChildMonitoringServiceAction.Start,
            ChildMonitoringPolicy.serviceAction(ParentalMode.Child, paired = true)
        )
        assertEquals(
            ChildMonitoringServiceAction.Start,
            ChildMonitoringPolicy.serviceAction("Child", paired = true)
        )
        assertEquals(
            ChildMonitoringServiceAction.Start,
            ChildMonitoringPolicy.serviceAction("child", paired = true)
        )
        assertEquals(
            ChildMonitoringServiceAction.Stop,
            ChildMonitoringPolicy.serviceAction("Child", paired = false)
        )
        assertEquals(
            ChildMonitoringServiceAction.Stop,
            ChildMonitoringPolicy.serviceAction(null, paired = true)
        )
        assertEquals(
            ChildMonitoringServiceAction.Stop,
            ChildMonitoringPolicy.serviceAction("Parent", paired = true)
        )
        assertEquals(
            ChildMonitoringServiceAction.Stop,
            ChildMonitoringPolicy.serviceAction("Personal", paired = true)
        )
    }

    @Test
    fun runtimePermissionFromAndroid13() {
        assertFalse(ChildMonitoringPolicy.needsRuntimePermission(32))
        assertTrue(ChildMonitoringPolicy.needsRuntimePermission(33))
        assertTrue(ChildMonitoringPolicy.needsRuntimePermission(36))
    }

    @Test
    fun notificationCopyMatchesSpec() {
        assertEquals("MindfulWork is active", ChildMonitoringPolicy.TITLE)
        assertEquals(
            "Your parent manages focus rules on this device.",
            ChildMonitoringPolicy.BODY
        )
        assertEquals("Parental control status", ChildMonitoringPolicy.CHANNEL_NAME)
        assertEquals("parental_control_status", ChildMonitoringPolicy.CHANNEL_ID)
        assertEquals(110, ChildMonitoringPolicy.NOTIFICATION_ID)
    }
}
