package com.app.mindfulwork.logic

import com.app.mindfulwork.util.formatDuration

const val NUDGE_MIN_MINUTES = 10

private val NUDGE_IGNORED_PACKAGES = setOf(
    "android",
    "com.android.systemui",
    "com.android.launcher",
    "com.android.launcher3",
    "com.google.android.apps.nexuslauncher",
    "com.sec.android.app.launcher"
)

enum class OnboardingPresentation { Hidden, Full, Hint }

data class OnboardingSignals(
    val onboardingDone: Boolean = false,
    val onboardingOffered: Boolean = false,
    val onboardingFresh: Boolean = false,
    val seeded: Boolean = false,
    val hasHomePackages: Boolean = false,
    val hasAppLimit: Boolean = false
)

data class BreathingPose(
    val scale: Float,
    val label: String,
    val inhaling: Boolean
)

fun isGenuinelyFresh(signals: OnboardingSignals): Boolean =
    !signals.onboardingDone &&
        !signals.onboardingFresh &&
        !signals.seeded &&
        !signals.hasHomePackages &&
        !signals.hasAppLimit

/**
 * Fresh installs get the full flow. Anyone who already has seeded Home data,
 * saved apps, or a limit only sees the one-time hint — never a forced flow.
 */
fun onboardingPresentation(signals: OnboardingSignals): OnboardingPresentation {
    if (signals.onboardingDone) return OnboardingPresentation.Hidden
    if (signals.onboardingFresh || isGenuinelyFresh(signals)) return OnboardingPresentation.Full
    val existing = signals.seeded || signals.hasHomePackages || signals.hasAppLimit
    if (!existing) return OnboardingPresentation.Full
    if (signals.onboardingOffered) return OnboardingPresentation.Hidden
    return OnboardingPresentation.Hint
}

fun isIgnoredForNudge(packageName: String, selfPackage: String): Boolean {
    if (packageName.isBlank() || packageName == selfPackage) return true
    if (packageName in NUDGE_IGNORED_PACKAGES) return true
    return packageName.endsWith(".launcher")
}

data class DailyNudge(
    val packageName: String,
    val usedMinutes: Int,
    val text: String
)

fun dailyNudge(
    hasPermission: Boolean,
    minutesByPackage: Map<String, Int>,
    labels: Map<String, String>,
    selfPackage: String,
    minimumMinutes: Int = NUDGE_MIN_MINUTES
): DailyNudge? {
    if (!hasPermission) return null
    val top = minutesByPackage.entries
        .filter { (pkg, minutes) ->
            minutes >= minimumMinutes && !isIgnoredForNudge(pkg, selfPackage)
        }
        .maxByOrNull { it.value }
        ?: return null
    val label = labels[top.key]?.takeIf { it.isNotBlank() }
        ?: top.key.substringAfterLast('.').replaceFirstChar { char ->
            if (char.isLowerCase()) char.titlecase() else char.toString()
        }
    return DailyNudge(
        packageName = top.key,
        usedMinutes = top.value,
        text = "${formatDuration(top.value)} on $label today"
    )
}

fun dailyNudgeText(
    hasPermission: Boolean,
    minutesByPackage: Map<String, Int>,
    labels: Map<String, String>,
    selfPackage: String,
    minimumMinutes: Int = NUDGE_MIN_MINUTES
): String? = dailyNudge(
    hasPermission = hasPermission,
    minutesByPackage = minutesByPackage,
    labels = labels,
    selfPackage = selfPackage,
    minimumMinutes = minimumMinutes
)?.text

/**
 * A missing usage permission never blocks. A null or non-positive limit is "no limit".
 * Minutes are compared with >= so landing exactly on the limit counts as over.
 */
fun isOverAppLimit(hasUsagePermission: Boolean, limitMinutes: Int?, usedMinutes: Int): Boolean {
    if (!hasUsagePermission) return false
    if (limitMinutes == null || limitMinutes <= 0) return false
    return usedMinutes >= limitMinutes
}

fun limitPauseMessage(label: String, usedMinutes: Int, limitMinutes: Int): String =
    "You've spent ${formatDuration(usedMinutes)} on $label today — your limit is ${formatDuration(limitMinutes)}."

fun hasTrackableLimit(dailyLimitMinutes: Int, appLimitsMinutes: Map<String, Int>): Boolean =
    dailyLimitMinutes > 0 || appLimitsMinutes.any { it.value > 0 }

fun stayedUnderAllLimits(
    totalMinutes: Int,
    minutesByPackage: Map<String, Int>,
    dailyLimitMinutes: Int,
    appLimitsMinutes: Map<String, Int>
): Boolean {
    if (!hasTrackableLimit(dailyLimitMinutes, appLimitsMinutes)) return false
    if (dailyLimitMinutes > 0 && totalMinutes >= dailyLimitMinutes) return false
    for ((pkg, limit) in appLimitsMinutes) {
        if (limit > 0 && (minutesByPackage[pkg] ?: 0) >= limit) return false
    }
    return true
}

fun calmStreakDays(results: Map<Long, Boolean>, todayEpochDay: Long): Int {
    var streak = 0
    var day = todayEpochDay
    while (results[day] == true) {
        streak++
        day--
        if (streak > 4000) break
    }
    return streak
}

fun streakCaption(days: Int): String? = when {
    days <= 0 -> null
    days == 1 -> "1 day calmer 🌿"
    else -> "$days days calmer 🌿"
}

fun visibleStreakCaption(
    hasPermission: Boolean,
    dailyLimitMinutes: Int,
    appLimitsMinutes: Map<String, Int>,
    calmDays: Map<Long, Boolean>,
    todayEpochDay: Long
): String? {
    if (!hasPermission) return null
    if (!hasTrackableLimit(dailyLimitMinutes, appLimitsMinutes)) return null
    return streakCaption(calmStreakDays(calmDays, todayEpochDay))
}

fun mergeCalmDays(
    persisted: Map<Long, Boolean>,
    fresh: Map<Long, Boolean>,
    todayEpochDay: Long,
    keepDays: Int = 90
): Map<Long, Boolean> {
    if (keepDays <= 0) return emptyMap()
    val earliest = todayEpochDay - keepDays
    val merged = HashMap<Long, Boolean>(persisted.size + fresh.size)
    persisted.forEach { (day, calm) ->
        if (day in earliest..todayEpochDay) merged[day] = calm
    }
    fresh.forEach { (day, calm) ->
        if (day in earliest..todayEpochDay) merged[day] = calm
    }
    return merged
}

fun encodeCalmDays(days: Map<Long, Boolean>): String =
    days.entries
        .sortedBy { it.key }
        .joinToString("\n") { (day, calm) -> "$day=${if (calm) 1 else 0}" }

fun decodeCalmDays(raw: String?): Map<Long, Boolean> {
    if (raw.isNullOrBlank()) return emptyMap()
    val out = LinkedHashMap<Long, Boolean>()
    raw.split('\n').forEach { line ->
        val parts = line.split('=')
        if (parts.size != 2) return@forEach
        val day = parts[0].toLongOrNull() ?: return@forEach
        val flag = parts[1].trim()
        if (flag == "1" || flag == "0") out[day] = flag == "1"
    }
    return out
}

/** Inhale 4s then exhale 4s. [elapsedMs] 0 is the start of an inhale. */
fun breathingPose(elapsedMs: Long): BreathingPose {
    val cycleMs = 8_000L
    val safe = if (elapsedMs < 0) 0L else elapsedMs
    val into = safe % cycleMs
    val inhaling = into < 4_000L
    val t = if (inhaling) into / 4_000f else (into - 4_000L) / 4_000f
    val eased = t * t * (3f - 2f * t)
    val minScale = 0.62f
    val scale = if (inhaling) {
        minScale + (1f - minScale) * eased
    } else {
        1f - (1f - minScale) * eased
    }
    return BreathingPose(
        scale = scale,
        label = if (inhaling) "Breathe in" else "Breathe out",
        inhaling = inhaling
    )
}

/**
 * Opening timeline for the All apps list. 0 is the start pose, 1 is settled.
 * The first rows stagger; later rows share the last delay. No overshoot.
 */
fun listEntranceProgress(index: Int, timeline: Float): Float {
    val clamped = timeline.coerceIn(0f, 1f)
    val delay = index.coerceAtLeast(0).coerceAtMost(7) * 0.06f
    val span = 0.58f
    return ((clamped - delay) / span).coerceIn(0f, 1f)
}
