package com.app.mindfulwork.data

data class UsageSpan(
    val packageName: String,
    val startMs: Long,
    val endMs: Long
)

object UsageWindows {
    fun clipDuration(startMs: Long, endMs: Long, windowStart: Long, windowEnd: Long): Long {
        val start = maxOf(startMs, windowStart)
        val end = minOf(endMs, windowEnd)
        return (end - start).coerceAtLeast(0L)
    }

    fun sumByPackage(
        spans: List<UsageSpan>,
        windowStart: Long,
        windowEnd: Long
    ): Map<String, Long> {
        if (windowEnd <= windowStart) return emptyMap()
        val totals = HashMap<String, Long>()
        for (span in spans) {
            val ms = clipDuration(span.startMs, span.endMs, windowStart, windowEnd)
            if (ms <= 0L) continue
            totals[span.packageName] = (totals[span.packageName] ?: 0L) + ms
        }
        return totals
    }

    fun hourlyMinutes(
        spans: List<UsageSpan>,
        dayStart: Long,
        windowEnd: Long
    ): FloatArray {
        val buckets = LongArray(24)
        val finish = windowEnd.coerceAtLeast(dayStart)
        for (span in spans) {
            var cursor = maxOf(span.startMs, dayStart)
            val end = minOf(span.endMs, finish)
            while (cursor < end) {
                val hour = ((cursor - dayStart) / HOUR_MS).toInt().coerceIn(0, 23)
                val hourEnd = dayStart + (hour + 1) * HOUR_MS
                val sliceEnd = minOf(end, hourEnd)
                buckets[hour] += sliceEnd - cursor
                cursor = sliceEnd
            }
        }
        return FloatArray(24) { buckets[it] / 60_000f }
    }

    private const val HOUR_MS = 3_600_000L
}
