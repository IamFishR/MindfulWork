package com.app.mindfulwork.parental

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ChildLockLogicTest {
    private val rules = ParentalRules(
        bedtimeOn = true,
        bedtimeStartMin = 21 * 60,
        bedtimeEndMin = 7 * 60,
        windowOn = true,
        windowStartMin = 16 * 60,
        windowEndMin = 18 * 60,
        blocked = listOf("com.tiktok"),
        limits = mapOf("com.instagram" to 30)
    )

    @Test
    fun bedtimeLocksOvernightAndShowsNextUnlock() {
        val eval = ChildLockLogic.evaluate(
            nowMinutes = 22 * 60,
            rules = rules,
            todayMinutesByPackage = emptyMap(),
            foregroundPackage = "com.chrome",
            emergencyUntilEpochMs = 0,
            nowEpochMs = 1_000L,
            alwaysAllowed = { false }
        )
        assertTrue(eval.locked)
        assertEquals(LockReason.Bedtime, eval.reason)
        assertEquals("7:00 AM", eval.nextUnlockLabel)
    }

    @Test
    fun oneMinuteWarningBeforeBedtime() {
        val eval = ChildLockLogic.evaluate(
            nowMinutes = 21 * 60 - 1,
            rules = rules.copy(windowOn = false),
            todayMinutesByPackage = emptyMap(),
            foregroundPackage = null,
            emergencyUntilEpochMs = 0,
            nowEpochMs = 1_000L,
            alwaysAllowed = { false }
        )
        assertFalse(eval.locked)
        assertTrue(eval.warning)
    }

    @Test
    fun emergencyUnlockOverridesBedtime() {
        val eval = ChildLockLogic.evaluate(
            nowMinutes = 22 * 60,
            rules = rules,
            todayMinutesByPackage = emptyMap(),
            foregroundPackage = "com.chrome",
            emergencyUntilEpochMs = 5_000L,
            nowEpochMs = 1_000L,
            alwaysAllowed = { false }
        )
        assertFalse(eval.locked)
        assertEquals(LockReason.None, eval.reason)
    }

    @Test
    fun appLimitLocksThatAppAndWarnsAtOneMinute() {
        val locked = ChildLockLogic.evaluate(
            nowMinutes = 17 * 60,
            rules = rules.copy(bedtimeOn = false, windowOn = false),
            todayMinutesByPackage = mapOf("com.instagram" to 30),
            foregroundPackage = "com.instagram",
            emergencyUntilEpochMs = 0,
            nowEpochMs = 1_000L,
            alwaysAllowed = { false },
            appLabel = { "Instagram" }
        )
        assertTrue(locked.locked)
        assertEquals(LockReason.AppLimit, locked.reason)

        val warn = ChildLockLogic.evaluate(
            nowMinutes = 17 * 60,
            rules = rules.copy(bedtimeOn = false, windowOn = false),
            todayMinutesByPackage = mapOf("com.instagram" to 29),
            foregroundPackage = "com.instagram",
            emergencyUntilEpochMs = 0,
            nowEpochMs = 1_000L,
            alwaysAllowed = { false },
            appLabel = { "Instagram" }
        )
        assertFalse(warn.locked)
        assertTrue(warn.warning)
        assertTrue(warn.warningLabel!!.contains("Instagram"))
    }
}
