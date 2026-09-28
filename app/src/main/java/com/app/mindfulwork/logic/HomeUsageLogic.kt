package com.app.mindfulwork.logic

import com.app.mindfulwork.util.formatDuration
import kotlin.math.roundToInt

/**
 * How full a limit is. [percent] is the real rounded value and may pass 100.
 * [fraction] is clamped to 0..1 for a bar or arc. Ratios above 100× are clamped
 * so a bad reading cannot overflow the percent.
 */
data class UsageFill(
    val usedMinutes: Int,
    val limitMinutes: Int,
    val percent: Int,
    val fraction: Float,
    val overLimit: Boolean
)

/** The nudge's hairline compared with [UsageFill]. */
data class NudgeBar(
    val usedMinutes: Int,
    val limitMinutes: Int,
    val percent: Int,
    val fraction: Float,
    val overLimit: Boolean
)

/** Today's screen time against the daily limit. Null when the ring should hide. */
data class ScreenTimeRing(
    val usedMinutes: Int,
    val limitMinutes: Int,
    val percent: Int,
    val arcFraction: Float,
    val overLimit: Boolean
)

/**
 * Per-app limit when that package has a positive one. Otherwise the positive
 * daily limit. Zero, negative, and missing limits are "no limit".
 */
fun nudgeComparisonLimit(
    packageName: String,
    appLimitsMinutes: Map<String, Int>,
    dailyLimitMinutes: Int
): Int? {
    val perApp = appLimitsMinutes[packageName]
    if (perApp != null && perApp > 0) return perApp
    if (dailyLimitMinutes > 0) return dailyLimitMinutes
    return null
}

fun usageFill(usedMinutes: Int, limitMinutes: Int): UsageFill? {
    if (limitMinutes <= 0) return null
    val used = usedMinutes.coerceAtLeast(0)
    val ratio = (used.toFloat() / limitMinutes.toFloat()).coerceIn(0f, 100f)
    val percent = (ratio * 100f).roundToInt()
    return UsageFill(
        usedMinutes = used,
        limitMinutes = limitMinutes,
        percent = percent,
        fraction = ratio.coerceIn(0f, 1f),
        overLimit = used >= limitMinutes
    )
}

/** Null when there is nothing to compare — the nudge line can still show. */
fun nudgeBar(
    packageName: String,
    usedMinutes: Int,
    appLimitsMinutes: Map<String, Int>,
    dailyLimitMinutes: Int
): NudgeBar? {
    val limit = nudgeComparisonLimit(packageName, appLimitsMinutes, dailyLimitMinutes) ?: return null
    val fill = usageFill(usedMinutes, limit) ?: return null
    return NudgeBar(
        usedMinutes = fill.usedMinutes,
        limitMinutes = fill.limitMinutes,
        percent = fill.percent,
        fraction = fill.fraction,
        overLimit = fill.overLimit
    )
}

/**
 * Hidden without usage access, without a positive daily limit, or with no
 * recorded screen time today (0 minutes counts as no data, not as 0%).
 */
fun screenTimeRing(
    hasPermission: Boolean,
    todayMinutes: Int,
    dailyLimitMinutes: Int
): ScreenTimeRing? {
    if (!hasPermission || todayMinutes <= 0) return null
    val fill = usageFill(todayMinutes, dailyLimitMinutes) ?: return null
    return ScreenTimeRing(
        usedMinutes = fill.usedMinutes,
        limitMinutes = fill.limitMinutes,
        percent = fill.percent,
        arcFraction = fill.fraction,
        overLimit = fill.overLimit
    )
}

fun screenTimeDescription(ring: ScreenTimeRing): String =
    "Screen time today ${formatDuration(ring.usedMinutes)}, " +
        "${ring.percent}% of your ${formatDuration(ring.limitMinutes)} daily limit"

/** Small-caps caption beside the ring. Matches the Home date line's voice. */
fun screenTimeLabel(ring: ScreenTimeRing): String =
    "SCREEN TIME · ${formatDuration(ring.usedMinutes)}"

fun screenTimeLabelShort(): String = "SCREEN TIME"

fun edgeStatusDescription(nudgeText: String?, bar: NudgeBar?, streakText: String?): String {
    val parts = ArrayList<String>(2)
    if (!nudgeText.isNullOrBlank()) {
        parts += if (bar != null && bar.limitMinutes > 0) {
            "$nudgeText, ${bar.percent}% of ${formatDuration(bar.limitMinutes)} limit"
        } else {
            nudgeText
        }
    }
    if (!streakText.isNullOrBlank()) parts += streakText
    return parts.joinToString(". ")
}
