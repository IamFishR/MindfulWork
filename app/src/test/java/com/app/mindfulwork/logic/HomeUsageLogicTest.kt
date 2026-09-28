package com.app.mindfulwork.logic

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class HomeUsageLogicTest {

    @Test
    fun perAppLimitWinsAndDailyIsTheFallback() {
        val limits = mapOf("com.example.instagram" to 120, "com.example.youtube" to 0)
        assertEquals(
            120,
            nudgeComparisonLimit("com.example.instagram", limits, dailyLimitMinutes = 300)
        )
        assertEquals(
            300,
            nudgeComparisonLimit("com.example.youtube", limits, dailyLimitMinutes = 300)
        )
        assertEquals(
            300,
            nudgeComparisonLimit("com.example.slack", limits, dailyLimitMinutes = 300)
        )
        assertEquals(
            180,
            nudgeComparisonLimit("com.example.maps", mapOf("com.example.maps" to -5), 180)
        )
        assertNull(nudgeComparisonLimit("com.example.maps", emptyMap(), dailyLimitMinutes = 0))
        assertNull(nudgeComparisonLimit("com.example.maps", mapOf("com.example.maps" to 0), 0))
        assertNull(nudgeComparisonLimit("com.example.maps", emptyMap(), -10))
    }

    @Test
    fun nudgeBarUsesTheChosenLimitAndClampsTheFill() {
        val under = nudgeBar(
            packageName = "com.example.instagram",
            usedMinutes = 70,
            appLimitsMinutes = mapOf("com.example.instagram" to 120),
            dailyLimitMinutes = 300
        )
        assertEquals(70, under!!.usedMinutes)
        assertEquals(120, under.limitMinutes)
        assertEquals(58, under.percent)
        assertEquals(70f / 120f, under.fraction, 0.0001f)
        assertFalse(under.overLimit)

        val fallback = nudgeBar(
            packageName = "com.example.slack",
            usedMinutes = 30,
            appLimitsMinutes = emptyMap(),
            dailyLimitMinutes = 60
        )
        assertEquals(60, fallback!!.limitMinutes)
        assertEquals(50, fallback.percent)
        assertFalse(fallback.overLimit)

        val over = nudgeBar(
            packageName = "com.example.instagram",
            usedMinutes = 70,
            appLimitsMinutes = mapOf("com.example.instagram" to 60),
            dailyLimitMinutes = 300
        )
        assertEquals(117, over!!.percent)
        assertEquals(1f, over.fraction, 0.0001f)
        assertTrue(over.overLimit)

        val exact = nudgeBar("com.example.maps", 30, mapOf("com.example.maps" to 30), 180)
        assertEquals(100, exact!!.percent)
        assertEquals(1f, exact.fraction, 0.0001f)
        assertTrue(exact.overLimit)

        assertNull(nudgeBar("com.example.maps", 70, emptyMap(), dailyLimitMinutes = 0))
    }

    @Test
    fun negativeUsageDoesNotInvertTheBar() {
        val fill = usageFill(usedMinutes = -4, limitMinutes = 30)
        assertEquals(0, fill!!.percent)
        assertEquals(0f, fill.fraction, 0.0001f)
        assertFalse(fill.overLimit)
        assertNull(usageFill(10, 0))
    }

    @Test
    fun hugeRatioIsCappedBeforeThePercentOverflows() {
        val fill = usageFill(usedMinutes = Int.MAX_VALUE, limitMinutes = 1)
        assertEquals(10_000, fill!!.percent)
        assertEquals(1f, fill.fraction, 0.0001f)
        assertTrue(fill.overLimit)
    }

    @Test
    fun ringHidesWithoutPermissionLimitOrDataAndShowsTheRealPercent() {
        assertNull(screenTimeRing(hasPermission = false, todayMinutes = 126, dailyLimitMinutes = 300))
        assertNull(screenTimeRing(hasPermission = true, todayMinutes = 126, dailyLimitMinutes = 0))
        assertNull(screenTimeRing(hasPermission = true, todayMinutes = 0, dailyLimitMinutes = 300))
        assertNull(screenTimeRing(hasPermission = true, todayMinutes = -2, dailyLimitMinutes = 180))

        val under = screenTimeRing(true, todayMinutes = 126, dailyLimitMinutes = 300)
        assertEquals(42, under!!.percent)
        assertEquals(0.42f, under.arcFraction, 0.0001f)
        assertFalse(under.overLimit)
        assertEquals(126, under.usedMinutes)
        assertEquals(300, under.limitMinutes)

        val over = screenTimeRing(true, todayMinutes = 212, dailyLimitMinutes = 180)
        assertEquals(118, over!!.percent)
        assertEquals(1f, over.arcFraction, 0.0001f)
        assertTrue(over.overLimit)
    }

    @Test
    fun screenTimeLabelUsesTheDateLineVoice() {
        val under = screenTimeRing(true, 126, 300)!!
        assertEquals("SCREEN TIME · 2h 06m", screenTimeLabel(under))
        assertEquals("SCREEN TIME", screenTimeLabelShort())
        val over = screenTimeRing(true, 212, 180)!!
        assertEquals("SCREEN TIME · 3h 32m", screenTimeLabel(over))
        val minutesOnly = screenTimeRing(true, 8, 60)!!
        assertEquals("SCREEN TIME · 8m", screenTimeLabel(minutesOnly))
    }

    @Test
    fun descriptionsStayInReadingOrder() {
        val ring = screenTimeRing(true, 126, 300)!!
        assertEquals(
            "Screen time today 2h 06m, 42% of your 5h 00m daily limit",
            screenTimeDescription(ring)
        )
        val over = screenTimeRing(true, 212, 180)!!
        assertEquals(
            "Screen time today 3h 32m, 118% of your 3h 00m daily limit",
            screenTimeDescription(over)
        )
        val bar = nudgeBar("com.example.instagram", 70, mapOf("com.example.instagram" to 120), 300)!!
        assertEquals(
            "1h 10m on Instagram today, 58% of 2h 00m limit. 3 days calmer 🌿",
            edgeStatusDescription("1h 10m on Instagram today", bar, "3 days calmer 🌿")
        )
        assertEquals(
            "1h 10m on Instagram today",
            edgeStatusDescription("1h 10m on Instagram today", null, null)
        )
        assertEquals(
            "3 days calmer 🌿",
            edgeStatusDescription(null, null, "3 days calmer 🌿")
        )
        assertEquals("", edgeStatusDescription(null, null, null))
    }
}
