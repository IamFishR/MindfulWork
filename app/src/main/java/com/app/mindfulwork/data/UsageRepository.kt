package com.app.mindfulwork.data

import android.app.AppOpsManager
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.os.Build
import android.os.Process
import android.provider.Settings
import com.app.mindfulwork.db.MindfulWorkDatabase
import com.app.mindfulwork.db.UsageDayEntity
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

class UsageRepository(
    private val context: Context,
    private val db: MindfulWorkDatabase
) {
    private val dao = db.dao()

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

    suspend fun snapshot(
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
        val lookback = yesterdayStart - HOUR_MS

        val spans = collectSpans(lookback, nowMillis)
        val todayByApp = UsageWindows.sumByPackage(spans, todayStart, nowMillis)
        val yesterdayByApp = UsageWindows.sumByPackage(spans, yesterdayStart, todayStart)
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
                    minutes = (ms / 60_000L).toInt(),
                    limitMinutes = settings.appLimitsMinutes[pkg]
                )
            }

        val hourly = hourlyUsage(spans, todayStart, nowMillis, zone)
        val score = focusScore(todayMinutes, settings, top)
        persistToday(today.toEpochDay(), todayByApp, nowMillis)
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

    suspend fun recentDailyUsage(
        dayCount: Int = 30,
        nowMillis: Long = System.currentTimeMillis()
    ): List<DayUsageRecord> {
        if (dayCount <= 0 || !hasPermission()) return emptyList()
        val zone = ZoneId.systemDefault()
        val today = LocalDate.now(zone)
        val startDay = today.minusDays((dayCount - 1).toLong())
        val startMs = startDay.atStartOfDay(zone).toInstant().toEpochMilli()
        val spans = collectSpans(startMs, nowMillis)
        return (0 until dayCount).map { offset ->
            val day = startDay.plusDays(offset.toLong())
            val dayStart = day.atStartOfDay(zone).toInstant().toEpochMilli()
            val dayEnd = if (day == today) {
                nowMillis
            } else {
                day.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
            }
            val byPkg = UsageWindows.sumByPackage(spans, dayStart, dayEnd)
                .filterKeys { it != context.packageName }
                .mapValues { (_, ms) -> (ms / 60_000L).toInt() }
            DayUsageRecord(
                epochDay = day.toEpochDay(),
                totalMinutes = byPkg.values.sum(),
                minutesByPackage = byPkg
            )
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
            for (window in RECENT_WINDOWS_MS) {
                recentFromEvents(end - window, end).forEach { pkg ->
                    if (resolve(pkg) != null) ordered += pkg
                }
                if (ordered.size >= limit) break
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
                        if (ordered.size >= limit) return@forEach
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

    private suspend fun persistToday(epochDay: Long, todayByApp: Map<String, Long>, nowMillis: Long) {
        val rows = todayByApp.map { (pkg, ms) ->
            UsageDayEntity(
                epochDay = epochDay,
                packageName = pkg,
                foregroundMs = ms,
                computedAt = nowMillis
            )
        }
        runCatching {
            if (rows.isNotEmpty()) dao.upsertUsageDays(rows)
            dao.pruneUsageDays(epochDay - 30)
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
            if (newestFirst.size >= RECENT_LIMIT) break
        }
        return newestFirst
    }

    private fun manager(): UsageStatsManager =
        context.getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager

    private fun collectSpans(start: Long, end: Long): List<UsageSpan> {
        val events = runCatching { manager().queryEvents(start, end) }.getOrNull() ?: return emptyList()
        val event = UsageEvents.Event()
        val lastForeground = HashMap<String, Long>()
        val spans = ArrayList<UsageSpan>()
        val ignore = IGNORED_PACKAGES + context.packageName
        while (events.hasNextEvent()) {
            events.getNextEvent(event)
            val pkg = event.packageName ?: continue
            if (pkg in ignore) continue
            when (event.eventType) {
                UsageEvents.Event.MOVE_TO_FOREGROUND,
                UsageEvents.Event.ACTIVITY_RESUMED -> {
                    lastForeground[pkg] = event.timeStamp
                }
                UsageEvents.Event.MOVE_TO_BACKGROUND,
                UsageEvents.Event.ACTIVITY_PAUSED -> {
                    val resume = lastForeground.remove(pkg) ?: continue
                    if (event.timeStamp > resume) {
                        spans += UsageSpan(pkg, resume, event.timeStamp)
                    }
                }
            }
        }
        lastForeground.forEach { (pkg, resume) ->
            if (end > resume) spans += UsageSpan(pkg, resume, end)
        }
        return spans
    }

    private fun hourlyUsage(
        spans: List<UsageSpan>,
        dayStart: Long,
        end: Long,
        zone: ZoneId
    ): List<HourlyUsage> {
        val minutes = UsageWindows.hourlyMinutes(spans, dayStart, end)
        val currentHour = ((end - dayStart) / HOUR_MS).toInt().coerceIn(0, 23)
        if (minutes.none { it > 0f } && currentHour == 0) return emptyList()
        val formatter = DateTimeFormatter.ofPattern("ha", Locale.getDefault())
        val startDate = java.time.ZonedDateTime.ofInstant(
            java.time.Instant.ofEpochMilli(dayStart),
            zone
        )
        return (0..currentHour).map { hour ->
            val label = startDate.withHour(hour).withMinute(0)
                .format(formatter)
                .lowercase(Locale.getDefault())
            HourlyUsage(hourLabel = label, minutes = minutes.getOrElse(hour) { 0f })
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
        private const val HOUR_MS = 3_600_000L
        private val RECENT_WINDOWS_MS = longArrayOf(4L * HOUR_MS, DAY_MS, 2L * DAY_MS)
        private val IGNORED_PACKAGES = setOf("android", "com.android.systemui")
    }
}
