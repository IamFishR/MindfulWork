package com.app.mindfulwork.db

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "settings")
data class SettingsEntity(
    @PrimaryKey val id: Int = 1,
    val hideIcons: Boolean = true,
    val monochrome: Boolean = false,
    val wallpaperOpacity: Int = 100,
    val dailyLimitMinutes: Int = 180,
    val batchNotifications: Boolean = true,
    val themeMode: String = "System",
    val seeded: Boolean = false,
    val nextLauncherPromptAt: Long = 0L,
    val wasDefaultHome: Boolean = false,
    val calmDays: String = "",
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
)

@Entity(tableName = "home_apps")
data class HomeAppEntity(
    @PrimaryKey val appId: String,
    val position: Int,
    val pinned: Boolean
)

@Entity(tableName = "app_limits")
data class AppLimitEntity(
    @PrimaryKey val packageName: String,
    val minutes: Int
)

@Entity(tableName = "quick_slots")
data class QuickSlotEntity(
    @PrimaryKey val slotIndex: Int,
    val token: String?
)

@Entity(tableName = "usage_day", primaryKeys = ["epochDay", "packageName"])
data class UsageDayEntity(
    val epochDay: Long,
    val packageName: String,
    val foregroundMs: Long,
    val computedAt: Long
)
