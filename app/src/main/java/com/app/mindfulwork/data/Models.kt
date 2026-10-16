package com.app.mindfulwork.data

import android.graphics.drawable.Drawable

enum class ThemeMode { System, Light, Dark }

data class InstalledApp(
    val packageName: String,
    val label: String,
    val icon: Drawable?,
    val userSerial: Long = 0L,
    val isWorkProfile: Boolean = false
) {
    val id: String
        get() = if (isWorkProfile) "$packageName|$userSerial" else packageName

    fun matchesStored(stored: String): Boolean =
        stored == id || (!isWorkProfile && stored == packageName)
}

data class AppSettings(
    val homePackages: List<String> = emptyList(),
    val pinnedPackages: List<String> = emptyList(),
    val hideIcons: Boolean = true,
    val monochrome: Boolean = false,
    val wallpaperOpacity: Int = 100,
    val dailyLimitMinutes: Int = 180,
    val batchNotifications: Boolean = true,
    val themeMode: ThemeMode = ThemeMode.System,
    val appLimitsMinutes: Map<String, Int> = emptyMap(),
    val seeded: Boolean = false,
    val nextLauncherPromptAt: Long = 0L,
    val wasDefaultHome: Boolean = false,
    val quickAppTokens: List<String?>? = null,
    val calmDays: Map<Long, Boolean> = emptyMap(),
    val onboardingDone: Boolean = false,
    val onboardingOffered: Boolean = false,
    val onboardingFresh: Boolean = false,
    val parentalMode: String = "Personal",
    val parentalChoiceDone: Boolean = false,
    val parentalPinSet: Boolean = false,
    val parentalRecoveryShown: Boolean = false,
    val parentalPaired: Boolean = false,
    val parentalDeviceId: String = "",
    val parentalPeerId: String = "",
    val parentalRulesJson: String = "",
    val parentalEmergencyUntil: Long = 0L,
    val parentalCodeFails: Int = 0,
    val parentalCodeLockUntil: Long = 0L
) {
    val parentalRules: com.app.mindfulwork.parental.ParentalRules
        get() = com.app.mindfulwork.parental.ParentalRules.fromJson(parentalRulesJson)

    val parentalOn: Boolean
        get() = com.app.mindfulwork.parental.ParentalAccessPolicy.parentalIsOn(
            parentalMode,
            parentalChoiceDone
        )
}

data class Quote(
    val text: String,
    val author: String
)

data class HourlyUsage(
    val hourLabel: String,
    val minutes: Float
)

data class AppUsage(
    val packageName: String,
    val label: String,
    val minutes: Int,
    val limitMinutes: Int?
)

data class UsageSnapshot(
    val todayMinutes: Int = 0,
    val yesterdayMinutes: Int = 0,
    val hourly: List<HourlyUsage> = emptyList(),
    val topApps: List<AppUsage> = emptyList(),
    val focusScore: Int = 0,
    val hasPermission: Boolean = false,
    val minutesByPackage: Map<String, Int> = emptyMap()
)

data class DayUsageRecord(
    val epochDay: Long,
    val totalMinutes: Int,
    val minutesByPackage: Map<String, Int>
)

data class RecentAppsState(
    val apps: List<InstalledApp> = emptyList(),
    val hasPermission: Boolean? = null
)
