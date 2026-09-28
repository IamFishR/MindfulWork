package com.app.mindfulwork.logic

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CalmLogicTest {

    @Test
    fun nudgeHiddenWithoutPermissionOrShortUsage() {
        val minutes = mapOf("com.example.instagram" to 70)
        val labels = mapOf("com.example.instagram" to "Instagram")
        assertNull(
            dailyNudgeText(
                hasPermission = false,
                minutesByPackage = minutes,
                labels = labels,
                selfPackage = "com.app.mindfulwork"
            )
        )
        assertNull(
            dailyNudgeText(
                hasPermission = true,
                minutesByPackage = mapOf("com.example.instagram" to 9),
                labels = labels,
                selfPackage = "com.app.mindfulwork"
            )
        )
        assertNull(
            dailyNudgeText(
                hasPermission = true,
                minutesByPackage = emptyMap(),
                labels = labels,
                selfPackage = "com.app.mindfulwork"
            )
        )
    }

    @Test
    fun nudgeUsesTopRealAppAndFormatsDuration() {
        val text = dailyNudgeText(
            hasPermission = true,
            minutesByPackage = mapOf(
                "com.app.mindfulwork" to 200,
                "com.android.systemui" to 180,
                "com.google.android.apps.nexuslauncher" to 90,
                "com.example.instagram" to 70,
                "com.example.youtube" to 40
            ),
            labels = mapOf(
                "com.example.instagram" to "Instagram",
                "com.example.youtube" to "YouTube"
            ),
            selfPackage = "com.app.mindfulwork"
        )
        assertEquals("1h 10m on Instagram today", text)
    }

    @Test
    fun nudgeThresholdIsTenMinutes() {
        val labels = mapOf("com.example.maps" to "Maps")
        assertNull(
            dailyNudgeText(true, mapOf("com.example.maps" to 9), labels, "com.app.mindfulwork")
        )
        assertEquals(
            "10m on Maps today",
            dailyNudgeText(true, mapOf("com.example.maps" to 10), labels, "com.app.mindfulwork")
        )
        assertEquals(
            "45m on Maps today",
            dailyNudgeText(true, mapOf("com.example.maps" to 45), labels, "com.app.mindfulwork")
        )
    }

    @Test
    fun overLimitRequiresPermissionAndAPositiveLimit() {
        assertFalse(isOverAppLimit(false, 30, 45))
        assertFalse(isOverAppLimit(true, null, 45))
        assertFalse(isOverAppLimit(true, 0, 45))
        assertFalse(isOverAppLimit(true, -5, 45))
        assertFalse(isOverAppLimit(true, 30, 29))
        assertTrue(isOverAppLimit(true, 30, 30))
        assertTrue(isOverAppLimit(true, 30, 45))
    }

    @Test
    fun limitPauseMessageMatchesKindTone() {
        assertEquals(
            "You've spent 45m on Instagram today — your limit is 30m.",
            limitPauseMessage("Instagram", 45, 30)
        )
    }

    @Test
    fun stayedUnderAllLimits() {
        val apps = mapOf("com.example.instagram" to 20, "com.example.youtube" to 10)
        assertFalse(stayedUnderAllLimits(10, apps, dailyLimitMinutes = 0, appLimitsMinutes = emptyMap()))
        assertFalse(stayedUnderAllLimits(180, apps, dailyLimitMinutes = 180, appLimitsMinutes = emptyMap()))
        assertTrue(stayedUnderAllLimits(179, apps, dailyLimitMinutes = 180, appLimitsMinutes = emptyMap()))
        assertFalse(
            stayedUnderAllLimits(
                20,
                apps,
                dailyLimitMinutes = 180,
                appLimitsMinutes = mapOf("com.example.instagram" to 20)
            )
        )
        assertTrue(
            stayedUnderAllLimits(
                40,
                apps,
                dailyLimitMinutes = 180,
                appLimitsMinutes = mapOf("com.example.instagram" to 30, "com.example.youtube" to 15)
            )
        )
        assertTrue(
            stayedUnderAllLimits(
                40,
                emptyMap(),
                dailyLimitMinutes = 0,
                appLimitsMinutes = mapOf("com.example.instagram" to 30)
            )
        )
    }

    @Test
    fun streakCountsConsecutiveRecentDaysIncludingToday() {
        val today = 10_000L
        val results = mapOf(
            today to true,
            today - 1 to true,
            today - 2 to true,
            today - 3 to false,
            today - 4 to true
        )
        assertEquals(3, calmStreakDays(results, today))
        assertEquals("3 days calmer 🌿", streakCaption(3))
        assertEquals("1 day calmer 🌿", streakCaption(1))
        assertNull(streakCaption(0))

        assertEquals(0, calmStreakDays(results + (today to false), today))
        assertEquals(0, calmStreakDays(mapOf(today - 1 to true), today))
    }

    @Test
    fun streakHiddenWithoutPermissionOrLimits() {
        val days = mapOf(5L to true, 4L to true)
        assertNull(
            visibleStreakCaption(
                hasPermission = false,
                dailyLimitMinutes = 180,
                appLimitsMinutes = emptyMap(),
                calmDays = days,
                todayEpochDay = 5L
            )
        )
        assertNull(
            visibleStreakCaption(
                hasPermission = true,
                dailyLimitMinutes = 0,
                appLimitsMinutes = emptyMap(),
                calmDays = days,
                todayEpochDay = 5L
            )
        )
        assertEquals(
            "1 day calmer 🌿",
            visibleStreakCaption(
                hasPermission = true,
                dailyLimitMinutes = 0,
                appLimitsMinutes = mapOf("com.example.instagram" to 30),
                calmDays = mapOf(5L to true),
                todayEpochDay = 5L
            )
        )
    }

    @Test
    fun calmDayCodecAndMerge() {
        val encoded = encodeCalmDays(mapOf(3L to false, 1L to true, 2L to true))
        assertEquals("1=1\n2=1\n3=0", encoded)
        assertEquals(mapOf(1L to true, 2L to true, 3L to false), decodeCalmDays(encoded))
        assertEquals(emptyMap<Long, Boolean>(), decodeCalmDays("nope\n=\n"))

        val merged = mergeCalmDays(
            persisted = mapOf(1L to true, 10L to true, 90L to false),
            fresh = mapOf(10L to false, 11L to true),
            todayEpochDay = 11L,
            keepDays = 5
        )
        assertEquals(mapOf(10L to false, 11L to true), merged)
    }

    @Test
    fun onboardingDecision() {
        val fresh = OnboardingSignals()
        assertTrue(isGenuinelyFresh(fresh))
        assertEquals(OnboardingPresentation.Full, onboardingPresentation(fresh))

        val seeded = OnboardingSignals(seeded = true, hasHomePackages = true)
        assertEquals(OnboardingPresentation.Hint, onboardingPresentation(seeded))
        assertEquals(
            OnboardingPresentation.Hidden,
            onboardingPresentation(seeded.copy(onboardingOffered = true))
        )
        assertEquals(
            OnboardingPresentation.Hidden,
            onboardingPresentation(seeded.copy(onboardingDone = true))
        )
        assertEquals(
            OnboardingPresentation.Full,
            onboardingPresentation(seeded.copy(onboardingFresh = true))
        )
        assertEquals(
            OnboardingPresentation.Hint,
            onboardingPresentation(OnboardingSignals(hasAppLimit = true))
        )
        assertEquals(
            OnboardingPresentation.Full,
            onboardingPresentation(OnboardingSignals(hasHomePackages = false, seeded = false))
        )
    }

    @Test
    fun breathingPoseInhaleGrowsAndExhaleShrinks() {
        val start = breathingPose(0)
        val midIn = breathingPose(2_000)
        val full = breathingPose(4_000)
        val midOut = breathingPose(6_000)
        val end = breathingPose(7_999)
        assertEquals("Breathe in", start.label)
        assertEquals("Breathe in", midIn.label)
        assertEquals("Breathe out", full.label)
        assertEquals("Breathe out", midOut.label)
        assertTrue(start.inhaling)
        assertFalse(full.inhaling)
        assertTrue(midIn.scale > start.scale)
        assertTrue(full.scale > midIn.scale)
        assertTrue(midOut.scale < full.scale)
        assertTrue(end.scale < midOut.scale)
        assertTrue(start.scale < full.scale)
    }

    @Test
    fun listEntranceSettlesWithoutOvershoot() {
        assertEquals(0f, listEntranceProgress(0, 0f), 0.001f)
        assertEquals(1f, listEntranceProgress(0, 1f), 0.001f)
        assertEquals(1f, listEntranceProgress(12, 1f), 0.001f)
        val mid = listEntranceProgress(0, 0.4f)
        assertTrue(mid > 0.4f)
        assertTrue(mid <= 1f)
        assertTrue(listEntranceProgress(0, 0.5f) >= listEntranceProgress(4, 0.5f))
        assertTrue(listEntranceProgress(3, 0.2f) >= listEntranceProgress(3, 0.1f))
    }
}
