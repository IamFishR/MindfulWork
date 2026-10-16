package com.app.mindfulwork.parental

enum class LockReason {
    None,
    Bedtime,
    OutsideWindow,
    AppBlocked,
    AppLimit
}

data class LockEvaluation(
    val locked: Boolean,
    val reason: LockReason,
    val warning: Boolean,
    val warningLabel: String? = null,
    val nextUnlockLabel: String? = null,
    val lockedAppLabel: String? = null
)

object ChildLockLogic {
    fun minutesOfDay(epochMs: Long, zoneOffsetMinutes: Int): Int {
        val local = epochMs + zoneOffsetMinutes * 60_000L
        val dayMs = ((local % 86_400_000L) + 86_400_000L) % 86_400_000L
        return (dayMs / 60_000L).toInt()
    }

    fun evaluate(
        nowMinutes: Int,
        rules: ParentalRules,
        todayMinutesByPackage: Map<String, Int>,
        foregroundPackage: String?,
        emergencyUntilEpochMs: Long,
        nowEpochMs: Long,
        alwaysAllowed: (String) -> Boolean,
        appLabel: (String) -> String = { it.substringAfterLast('.') }
    ): LockEvaluation {
        if (nowEpochMs < emergencyUntilEpochMs) {
            return LockEvaluation(locked = false, reason = LockReason.None, warning = false)
        }
        val inBedtime = rules.bedtimeOn && inSpan(nowMinutes, rules.bedtimeStartMin, rules.bedtimeEndMin)
        if (inBedtime) {
            return LockEvaluation(
                locked = true,
                reason = LockReason.Bedtime,
                warning = false,
                nextUnlockLabel = formatClockMinutes(rules.bedtimeEndMin)
            )
        }
        if (rules.windowOn && !inSpan(nowMinutes, rules.windowStartMin, rules.windowEndMin)) {
            return LockEvaluation(
                locked = true,
                reason = LockReason.OutsideWindow,
                warning = false,
                nextUnlockLabel = formatClockMinutes(rules.windowStartMin)
            )
        }
        val fg = foregroundPackage
        if (fg != null && !alwaysAllowed(fg) && fg in rules.blocked) {
            return LockEvaluation(
                locked = true,
                reason = LockReason.AppBlocked,
                warning = false,
                lockedAppLabel = appLabel(fg),
                nextUnlockLabel = formatClockMinutes(rules.bedtimeEndMin).takeIf { rules.bedtimeOn }
            )
        }
        if (fg != null && !alwaysAllowed(fg)) {
            val limit = rules.limits[fg]
            if (limit != null && limit > 0) {
                val used = todayMinutesByPackage[fg] ?: 0
                if (used >= limit) {
                    return LockEvaluation(
                        locked = true,
                        reason = LockReason.AppLimit,
                        warning = false,
                        lockedAppLabel = appLabel(fg),
                        nextUnlockLabel = "12:00 AM"
                    )
                }
            }
        }
        val warning = warningState(nowMinutes, rules, todayMinutesByPackage, fg, alwaysAllowed, appLabel)
        return LockEvaluation(
            locked = false,
            reason = LockReason.None,
            warning = warning != null,
            warningLabel = warning
        )
    }

    fun inSpan(now: Int, start: Int, end: Int): Boolean {
        val n = ((now % 1440) + 1440) % 1440
        val s = ((start % 1440) + 1440) % 1440
        val e = ((end % 1440) + 1440) % 1440
        if (s == e) return false
        return if (s < e) n in s until e else n >= s || n < e
    }

    fun minutesUntil(now: Int, target: Int): Int {
        val n = ((now % 1440) + 1440) % 1440
        val t = ((target % 1440) + 1440) % 1440
        return (t - n + 1440) % 1440
    }

    private fun warningState(
        nowMinutes: Int,
        rules: ParentalRules,
        todayMinutesByPackage: Map<String, Int>,
        foregroundPackage: String?,
        alwaysAllowed: (String) -> Boolean,
        appLabel: (String) -> String
    ): String? {
        if (rules.bedtimeOn && minutesUntil(nowMinutes, rules.bedtimeStartMin) == 1) {
            return "Bedtime in 1 minute. Phone still works."
        }
        if (rules.windowOn && inSpan(nowMinutes, rules.windowStartMin, rules.windowEndMin) &&
            minutesUntil(nowMinutes, rules.windowEndMin) == 1
        ) {
            return "1 minute left in the allowed window. Phone still works."
        }
        val fg = foregroundPackage ?: return null
        if (alwaysAllowed(fg)) return null
        val limit = rules.limits[fg] ?: return null
        if (limit <= 0) return null
        val used = todayMinutesByPackage[fg] ?: 0
        val left = limit - used
        if (left == 1) return "${appLabel(fg)} will pause. Phone still works."
        return null
    }
}
