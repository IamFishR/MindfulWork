package com.app.mindfulwork.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class UsageWindowsTest {
    @Test
    fun clipKeepsSpanInsideTheWindow() {
        val ms = UsageWindows.clipDuration(
            startMs = 1_000L,
            endMs = 11_000L,
            windowStart = 0L,
            windowEnd = 20_000L
        )
        assertEquals(10_000L, ms)
    }

    @Test
    fun clipDropsTimeBeforeMidnight() {
        val dayStart = 100_000L
        val ms = UsageWindows.clipDuration(
            startMs = dayStart - 40_000L,
            endMs = dayStart + 10_000L,
            windowStart = dayStart,
            windowEnd = dayStart + 86_400_000L
        )
        assertEquals(10_000L, ms)
    }

    @Test
    fun clipClosesOpenSessionAtNow() {
        val dayStart = 0L
        val now = 8_000L
        val ms = UsageWindows.clipDuration(
            startMs = 3_000L,
            endMs = now,
            windowStart = dayStart,
            windowEnd = now
        )
        assertEquals(5_000L, ms)
    }

    @Test
    fun sumByPackageAddsOverlappingSpans() {
        val spans = listOf(
            UsageSpan("a", 0L, 4_000L),
            UsageSpan("a", 10_000L, 12_000L),
            UsageSpan("b", 1_000L, 2_000L)
        )
        val totals = UsageWindows.sumByPackage(spans, 0L, 20_000L)
        assertEquals(6_000L, totals["a"])
        assertEquals(1_000L, totals["b"])
    }

    @Test
    fun hourlyPutsMinutesInTheLocalHour() {
        val dayStart = 0L
        val spans = listOf(
            UsageSpan("a", 3_600_000L, 3_600_000L + 120_000L)
        )
        val hours = UsageWindows.hourlyMinutes(spans, dayStart, 8 * 3_600_000L)
        assertEquals(2f, hours[1], 0.01f)
        assertEquals(0f, hours[0], 0.01f)
        assertTrue(hours.sum() in 1.9f..2.1f)
    }
}
