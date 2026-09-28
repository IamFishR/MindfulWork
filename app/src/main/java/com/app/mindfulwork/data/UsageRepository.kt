package com.app.mindfulwork.data

import android.app.AppOpsManager
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.os.Build
import android.os.Process
import android.provider.Settings
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

class UsageRepository(private val context: Context) {

    fun hasPermission(): Boolean {
        val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as AppOpsManager
        val mode = if (Build.VERSION.SDK_INT >= 29) {
            appOps.unsafeCheckOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                Process.myUid(),
                context.packageName
            )
        } else {
            @Suppress("DEPRECATION")
            appOps.checkOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                Process.myUid(),
                context.packageName
            )
        }
        return mode == AppOpsManager.MODE_ALLOWED
    }

    fun snapshot(
        apps: List<InstalledApp>,
        settings: AppSettings,
        nowMillis: Long = System.currentTimeMillis()
    ): UsageSnapshot {
        if (!hasPermission()) {
            return UsageSnapshot(hasPermission = false, focusScore = 0)
        }
        val zone = ZoneId.systemDefault()
        val today = LocalDate.now(zone)
        val todayStart = today.atStartOfDay(zone).toInstant().toEpochMilli()
        val yesterdayStart = today.minusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()

        val todayByApp = usageByPackage(yesterdayStart = todayStart, end = nowMillis)
        val yesterdayByApp = usageByPackage(yesterdayStart = yesterdayStart, end = todayStart)
        val todayMinutes = (todayByApp.values.sum() / 60_000L).toInt()
        val yesterdayMinutes = (yesterdayByApp.values.sum() / 60_000L).toInt()

        val labels = apps.associate { it.packageName to it.label }
        val top = todayByApp.entries
            .sortedByDescending { it.value }
            .filter { it.key != context.packageName }
            .take(8)
            .map { (pkg, ms) ->
                AppUsage(
                    packageName = pkg,
                    label = labels[pkg] ?: pkg.substringAfterLast('.').replaceFirstChar { it.uppercase() },
                    minutes = (ms / 60_000L).toInt().coerceAtLeast(1),
                    limitMinutes = settings.appLimitsMinutes[pkg]
                )
            }

        val hourly = hourlyUsage(todayStart, nowMillis)
        val score = focusScore(todayMinutes, settings, top)
        val minutesByPackage = todayByApp
            .filterKeys { it != context.packageName }
            .mapValues { (_, ms) -> (ms / 60_000L).toInt() }

        return UsageSnapshot(
            todayMinutes = todayMinutes,
            yesterdayMinutes = yesterdayMinutes,
            hourly = hourly,
            topApps = top.take(3),
            focusScore = score,
            hasPermission = true,
            minutesByPackage = minutesByPackage
        )
    }

    fun recentDailyUsage(dayCount: Int = 30, nowMillis: Long = System.currentTimeMillis()): List<DayUsageRecord> {
        if (dayCount <= 0) return emptyList()
        if (!hasPermission()) return emptyList()
        return try {
            val zone = ZoneId.systemDefault()
            val today = Instant.ofEpochMilli(nowMillis).atZone(zone).toLocalDate()
            val start = today.minusDays((dayCount - 1).toLong()).atStartOfDay(zone).toInstant().toEpochMilli()
            val stats = manager().queryUsageStats(UsageStatsManager.INTERVAL_DAILY, start, nowMillis).orEmpty()
            val grouped = LinkedHashMap<Long, MutableMap<String, Long>>()
            stats.forEach { stat ->
                if (stat.totalTimeInForeground <= 0L) return@forEach
                val pkg = stat.packageName ?: return@forEach
                val day = Instant.ofEpochMilli(stat.firstTimeStamp).atZone(zone).toLocalDate().toEpochDay()
                val pkgs = grouped.getOrPut(day) { LinkedHashMap() }
                pkgs[pkg] = (pkgs[pkg] ?: 0L) + stat.totalTimeInForeground
            }
            grouped.map { (day, pkgs) ->
                DayUsageRecord(
                    epochDay = day,
                    totalMinutes = (pkgs.values.sum() / 60_000L).toInt(),
                    minutesByPackage = pkgs.mapValues { (_, ms) -> (ms / 60_000L).toInt() }
                )
            }
        } catch (_: SecurityException) {
            emptyList()
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun openUsageAccessSettings() {
        val intent = android.content.Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)
        intent.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
    }

    fun recentApps(apps: List<InstalledApp>, limit: Int = RECENT_LIMIT): RecentAppsState {
        val allowed = runCatching { hasPermission() }.getOrDefault(false)
        if (!allowed) return RecentAppsState(hasPermission = false)
        return try {
            val byPackage = apps.groupBy { it.packageName }
            fun resolve(pkg: String): InstalledApp? {
                if (pkg == context.packageName || pkg in IGNORED_PACKAGES) return null
                val matches = byPackage[pkg] ?: return null
                return matches.firstOrNull { !it.isWorkProfile } ?: matches.firstOrNull()
            }

            val end = System.currentTimeMillis()
            val ordered = LinkedHashSet<String>()
            recentFromEvents(end - 2 * DAY_MS, end).forEach { pkg ->
                if (resolve(pkg) != null) ordered += pkg
            }
            if (ordered.size < limit) {
                val aggregated = runCatching {
                    manager().queryAndAggregateUsageStats(end - 7 * DAY_MS, end)
                }.getOrNull().orEmpty()
                aggregated.entries
                    .asSequence()
                    .filter { it.key != context.packageName && it.value.lastTimeUsed > 0L }
                    .sortedByDescending { it.value.lastTimeUsed }
                    .forEach { (pkg, _) ->
                        if (resolve(pkg) != null) ordered += pkg
                    }
            }
            RecentAppsState(
                apps = ordered.mapNotNull { resolve(it) }.take(limit),
                hasPermission = true
            )
        } catch (_: SecurityException) {
            RecentAppsState(hasPermission = false)
        } catch (_: Exception) {
            RecentAppsState(hasPermission = true)
        }
    }

    private fun recentFromEvents(start: Long, end: Long): List<String> {
        val events = runCatching { manager().queryEvents(start, end) }.getOrNull() ?: return emptyList()
        val event = UsageEvents.Event()
        val chronological = ArrayList<String>()
        while (events.hasNextEvent()) {
            events.getNextEvent(event)
            if (event.eventType != UsageEvents.Event.ACTIVITY_RESUMED) continue
            val pkg = event.packageName ?: continue
            if (pkg.isNotBlank()) chronological += pkg
        }
        val newestFirst = ArrayList<String>(chronological.size)
        val seen = HashSet<String>()
        for (index in chronological.lastIndex downTo 0) {
            val pkg = chronological[index]
            if (seen.add(pkg)) newestFirst += pkg
        }
        return newestFirst
    }

    private fun manager(): UsageStatsManager =
        context.getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager

    private fun usageByPackage(yesterdayStart: Long, end: Long): Map<String, Long> {
        val stats = manager().queryUsageStats(UsageStatsManager.INTERVAL_BEST, yesterdayStart, end)
        return stats.orEmpty()
            .filter { it.totalTimeInForeground > 0 }
            .associate { it.packageName to it.totalTimeInForeground }
    }

    private fun hourlyUsage(dayStart: Long, end: Long): List<HourlyUsage> {
        val events = manager().queryEvents(dayStart, end)
        val event = UsageEvents.Event()
        val lastForeground = mutableMapOf<String, Long>()
        val buckets = LongArray(24)
        while (events.hasNextEvent()) {
            events.getNextEvent(event)
            when (event.eventType) {
                UsageEvents.Event.MOVE_TO_FOREGROUND,
                UsageEvents.Event.ACTIVITY_RESUMED -> {
                    lastForeground[event.packageName] = event.timeStamp
                }
                UsageEvents.Event.MOVE_TO_BACKGROUND,
                UsageEvents.Event.ACTIVITY_PAUSED -> {
                    val start = lastForeground.remove(event.packageName) ?: continue
                    addSpan(buckets, dayStart, start, event.timeStamp)
                }
            }
        }
        val now = end
        lastForeground.values.forEach { start -> addSpan(buckets, dayStart, start, now) }

        val formatter = DateTimeFormatter.ofPattern("ha", Locale.getDefault())
        val zone = ZoneId.systemDefault()
        val startHour = 9
        val endHour = 15
        return (startHour..endHour).map { hour ->
            val label = java.time.ZonedDateTime.ofInstant(
                java.time.Instant.ofEpochMilli(dayStart),
                zone
            ).withHour(hour).withMinute(0).format(formatter).lowercase(Locale.getDefault())
            HourlyUsage(hourLabel = label, minutes = buckets.getOrElse(hour) { 0L } / 60_000f)
        }
    }

    private fun addSpan(buckets: LongArray, dayStart: Long, start: Long, end: Long) {
        var cursor = start.coerceAtLeast(dayStart)
        val finish = end.coerceAtLeast(cursor)
        while (cursor < finish) {
            val hour = ((cursor - dayStart) / 3_600_000L).toInt().coerceIn(0, 23)
            val hourEnd = dayStart + (hour + 1) * 3_600_000L
            val sliceEnd = minOf(finish, hourEnd)
            buckets[hour] += sliceEnd - cursor
            cursor = sliceEnd
        }
    }

    private fun focusScore(todayMinutes: Int, settings: AppSettings, top: List<AppUsage>): Int {
        var score = 100
        val limit = settings.dailyLimitMinutes
        if (limit > 0 && todayMinutes > limit) {
            val over = (todayMinutes - limit).toFloat() / limit.toFloat()
            score -= (over * 40f).roundToInt().coerceAtMost(40)
        }
        top.forEach { app ->
            val appLimit = app.limitMinutes ?: return@forEach
            if (appLimit > 0 && app.minutes > appLimit) {
                score -= 8
            }
        }
        if (todayMinutes < limit * 0.5f && limit > 0) score += 4
        return score.coerceIn(12, 99)
    }

    companion object {
        private const val RECENT_LIMIT = 8
        private const val DAY_MS = 24L * 60L * 60L * 1000L
        private val IGNORED_PACKAGES = setOf("android", "com.android.systemui")
    }
}
