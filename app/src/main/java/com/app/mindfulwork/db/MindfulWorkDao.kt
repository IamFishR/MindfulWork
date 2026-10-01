package com.app.mindfulwork.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface MindfulWorkDao {
    @Query("SELECT * FROM settings WHERE id = 1")
    fun observeSettings(): Flow<SettingsEntity?>

    @Query("SELECT * FROM settings WHERE id = 1")
    suspend fun getSettings(): SettingsEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSettings(row: SettingsEntity)

    @Query("SELECT * FROM home_apps ORDER BY position ASC")
    fun observeHomeApps(): Flow<List<HomeAppEntity>>

    @Query("SELECT * FROM home_apps ORDER BY position ASC")
    suspend fun getHomeApps(): List<HomeAppEntity>

    @Query("DELETE FROM home_apps")
    suspend fun clearHomeApps()

    @Insert
    suspend fun insertHomeApps(rows: List<HomeAppEntity>)

    @Query("SELECT * FROM app_limits")
    fun observeLimits(): Flow<List<AppLimitEntity>>

    @Query("SELECT * FROM app_limits")
    suspend fun getLimits(): List<AppLimitEntity>

    @Query("DELETE FROM app_limits")
    suspend fun clearLimits()

    @Insert
    suspend fun insertLimits(rows: List<AppLimitEntity>)

    @Query("SELECT * FROM quick_slots ORDER BY slotIndex ASC")
    fun observeQuickSlots(): Flow<List<QuickSlotEntity>>

    @Query("SELECT * FROM quick_slots ORDER BY slotIndex ASC")
    suspend fun getQuickSlots(): List<QuickSlotEntity>

    @Query("DELETE FROM quick_slots")
    suspend fun clearQuickSlots()

    @Insert
    suspend fun insertQuickSlots(rows: List<QuickSlotEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertUsageDays(rows: List<UsageDayEntity>)

    @Query("DELETE FROM usage_day WHERE epochDay < :keepFrom")
    suspend fun pruneUsageDays(keepFrom: Long)

    @Query("SELECT * FROM usage_day WHERE epochDay >= :fromDay ORDER BY epochDay ASC")
    suspend fun getUsageDaysFrom(fromDay: Long): List<UsageDayEntity>

    @Query("DELETE FROM settings")
    suspend fun clearSettings()

    @Query("DELETE FROM usage_day")
    suspend fun clearUsageDays()
}
