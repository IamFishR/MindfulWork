package com.app.mindfulwork.data

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import androidx.room.withTransaction
import com.app.mindfulwork.db.AppLimitEntity
import com.app.mindfulwork.db.HomeAppEntity
import com.app.mindfulwork.db.MindfulWorkDatabase
import com.app.mindfulwork.db.QuickSlotEntity
import com.app.mindfulwork.db.SettingsEntity
import com.app.mindfulwork.logic.decodeCalmDays
import com.app.mindfulwork.logic.encodeCalmDays
import com.app.mindfulwork.parental.PairingMessages
import com.app.mindfulwork.parental.ParentalMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

private val Context.legacyStore by preferencesDataStore("mindfulwork_settings")

class SettingsRepository(
    private val context: Context,
    private val db: MindfulWorkDatabase
) {
    private val dao = db.dao()
    private val migrateMutex = Mutex()
    @Volatile private var migrated = false

    val settings: Flow<AppSettings> = flow {
        ensureMigrated()
        emitAll(
            combine(
                dao.observeSettings(),
                dao.observeHomeApps(),
                dao.observeLimits(),
                dao.observeQuickSlots()
            ) { row, home, limits, slots ->
                toAppSettings(row ?: SettingsEntity(), home, limits, slots)
            }
        )
    }

    suspend fun setHomePackages(packages: List<String>) {
        ensureMigrated()
        val pinned = dao.getHomeApps().filter { it.pinned }.map { it.appId }.toSet()
        replaceHome(packages, pinned)
    }

    suspend fun setPinnedPackages(packages: List<String>) {
        ensureMigrated()
        val current = dao.getHomeApps()
        val homeOrder = current.map { it.appId }.ifEmpty { packages }
        val merged = (homeOrder + packages.filter { it !in homeOrder }).distinct()
        replaceHome(merged, packages.toSet())
    }

    suspend fun setWallpaperOpacity(value: Int) {
        updateSettings { it.copy(wallpaperOpacity = value.coerceIn(0, 100)) }
    }

    suspend fun setHideIcons(value: Boolean) {
        updateSettings { it.copy(hideIcons = value) }
    }

    suspend fun setMonochrome(value: Boolean) {
        updateSettings { it.copy(monochrome = value) }
    }

    suspend fun setDailyLimitMinutes(value: Int) {
        updateSettings { it.copy(dailyLimitMinutes = value.coerceAtLeast(0)) }
    }

    suspend fun setBatchNotifications(value: Boolean) {
        updateSettings { it.copy(batchNotifications = value) }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        updateSettings { it.copy(themeMode = mode.name) }
    }

    suspend fun setAppLimit(packageName: String, minutes: Int?) {
        ensureMigrated()
        val current = dao.getLimits().associate { it.packageName to it.minutes }.toMutableMap()
        if (minutes == null || minutes < 0) current.remove(packageName) else current[packageName] = minutes
        db.withTransaction {
            dao.clearLimits()
            if (current.isNotEmpty()) {
                dao.insertLimits(current.map { AppLimitEntity(it.key, it.value) })
            }
        }
    }

    suspend fun markSeeded(packages: List<String>) {
        ensureMigrated()
        db.withTransaction {
            val current = dao.getSettings() ?: SettingsEntity()
            dao.upsertSettings(current.copy(seeded = true))
            val pinned = dao.getHomeApps().filter { it.pinned }.map { it.appId }.toSet()
            dao.clearHomeApps()
            if (packages.isNotEmpty()) {
                dao.insertHomeApps(
                    packages.mapIndexed { index, id ->
                        HomeAppEntity(appId = id, position = index, pinned = id in pinned)
                    }
                )
            }
        }
    }

    suspend fun snoozeLauncherPrompt(days: Int) {
        val until = System.currentTimeMillis() + days.coerceAtLeast(1) * DAY_MS
        updateSettings { it.copy(nextLauncherPromptAt = until) }
    }

    suspend fun setWasDefaultHome(value: Boolean) {
        updateSettings { it.copy(wasDefaultHome = value) }
    }

    suspend fun setQuickAppTokens(tokens: List<String?>) {
        ensureMigrated()
        writeQuickSlots(tokens)
    }

    suspend fun setQuickSlot(index: Int, token: String?) {
        if (index !in 0 until QuickApps.SLOT_COUNT) return
        if (token != null && ('\n' in token || '\r' in token)) return
        ensureMigrated()
        val current = List(QuickApps.SLOT_COUNT) { slot ->
            dao.getQuickSlots().firstOrNull { it.slotIndex == slot }?.token
        }.toMutableList()
        current[index] = token?.trim()?.ifEmpty { null }
        writeQuickSlots(current)
    }

    suspend fun setCalmDays(days: Map<Long, Boolean>) {
        updateSettings { it.copy(calmDays = encodeCalmDays(days)) }
    }

    suspend fun setOnboardingDone(value: Boolean) {
        updateSettings { it.copy(onboardingDone = value) }
    }

    suspend fun setOnboardingOffered(value: Boolean) {
        updateSettings { it.copy(onboardingOffered = value) }
    }

    suspend fun setOnboardingFresh(value: Boolean) {
        updateSettings { it.copy(onboardingFresh = value) }
    }

    suspend fun setParentalMode(mode: ParentalMode, choiceDone: Boolean, deviceId: String) {
        updateSettings {
            it.copy(
                parentalMode = mode.name,
                parentalChoiceDone = choiceDone,
                parentalDeviceId = deviceId.ifBlank { it.parentalDeviceId }
            )
        }
    }

    suspend fun setParentalPinSet(value: Boolean) {
        updateSettings { it.copy(parentalPinSet = value) }
    }

    suspend fun setParentalRecoveryShown(value: Boolean) {
        updateSettings { it.copy(parentalRecoveryShown = value) }
    }

    suspend fun setParentalPaired(value: Boolean) {
        updateSettings { it.copy(parentalPaired = value) }
    }

    suspend fun setParentalPeerId(value: String) {
        updateSettings { it.copy(parentalPeerId = value) }
    }

    suspend fun setParentalPeer(
        deviceId: String,
        peerId: String,
        paired: Boolean,
        pinSet: Boolean,
        recoveryShown: Boolean
    ) {
        updateSettings {
            it.copy(
                parentalDeviceId = deviceId.ifBlank { it.parentalDeviceId },
                parentalPeerId = peerId,
                parentalPaired = paired,
                parentalPinSet = pinSet,
                parentalRecoveryShown = recoveryShown
            )
        }
    }

    suspend fun clearParental() {
        updateSettings {
            it.copy(
                parentalMode = "Personal",
                parentalChoiceDone = false,
                parentalPinSet = false,
                parentalRecoveryShown = false,
                parentalPaired = false,
                parentalDeviceId = "",
                parentalPeerId = "",
                parentalRulesJson = "",
                parentalEmergencyUntil = 0L,
                parentalCodeFails = 0,
                parentalCodeLockUntil = 0L
            )
        }
    }

    suspend fun setParentalRulesJson(json: String) {
        updateSettings { it.copy(parentalRulesJson = json) }
    }

    suspend fun setParentalEmergencyUntil(value: Long) {
        updateSettings { it.copy(parentalEmergencyUntil = value) }
    }

    suspend fun setParentalCodeTries(fails: Int, lockUntil: Long) {
        updateSettings { it.copy(parentalCodeFails = fails, parentalCodeLockUntil = lockUntil) }
    }

    suspend fun settingsDeviceId(): String =
        (dao.getSettings() ?: SettingsEntity()).parentalDeviceId

    suspend fun requireDeviceId(): String {
        val current = dao.getSettings() ?: SettingsEntity()
        if (current.parentalDeviceId.isNotBlank()) return current.parentalDeviceId
        val id = PairingMessages.newDeviceId()
        dao.upsertSettings(current.copy(parentalDeviceId = id))
        return id
    }

    suspend fun peerId(): String =
        (dao.getSettings() ?: SettingsEntity()).parentalPeerId

    suspend fun resetAll() {
        ensureMigrated()
        db.withTransaction {
            dao.clearSettings()
            dao.clearHomeApps()
            dao.clearLimits()
            dao.clearQuickSlots()
            dao.clearUsageDays()
            dao.upsertSettings(SettingsEntity())
        }
        runCatching {
            context.legacyStore.edit { it.clear() }
        }
    }

    private suspend fun writeQuickSlots(tokens: List<String?>) {
        val padded = List(QuickApps.SLOT_COUNT) { index ->
            tokens.getOrNull(index)?.trim()?.ifEmpty { null }
        }
        db.withTransaction {
            dao.clearQuickSlots()
            if (padded.any { it != null }) {
                dao.insertQuickSlots(
                    padded.mapIndexed { index, token ->
                        QuickSlotEntity(slotIndex = index, token = token)
                    }
                )
            }
        }
    }

    private suspend fun replaceHome(packages: List<String>, pinned: Set<String>) {
        db.withTransaction {
            dao.clearHomeApps()
            if (packages.isNotEmpty()) {
                dao.insertHomeApps(
                    packages.mapIndexed { index, id ->
                        HomeAppEntity(appId = id, position = index, pinned = id in pinned)
                    }
                )
            }
        }
    }

    private suspend fun updateSettings(transform: (SettingsEntity) -> SettingsEntity) {
        ensureMigrated()
        val current = dao.getSettings() ?: SettingsEntity()
        dao.upsertSettings(transform(current))
    }

    private suspend fun ensureMigrated() {
        if (migrated) return
        migrateMutex.withLock {
            if (migrated) return
            if (dao.getSettings() != null) {
                migrated = true
                return
            }
            val prefs = runCatching { context.legacyStore.data.first() }.getOrNull()
            if (prefs != null && prefs.asMap().isNotEmpty()) {
                importLegacy(prefs)
            } else {
                dao.upsertSettings(SettingsEntity())
            }
            migrated = true
        }
    }

    private suspend fun importLegacy(prefs: Preferences) {
        val home = decodeList(prefs[homePackagesKey])
        val pinned = decodeList(prefs[pinnedPackagesKey]).toSet()
        val limits = decodeLimits(prefs[limitsKey])
        val quick = QuickApps.parseStored(prefs[quickAppsKey])
        val theme = runCatching {
            ThemeMode.valueOf(prefs[themeKey] ?: ThemeMode.System.name)
        }.getOrDefault(ThemeMode.System)
        db.withTransaction {
            dao.upsertSettings(
                SettingsEntity(
                    hideIcons = prefs[hideIconsKey] ?: true,
                    monochrome = prefs[monochromeKey] ?: false,
                    wallpaperOpacity = prefs[wallpaperOpacityKey] ?: 100,
                    dailyLimitMinutes = prefs[dailyLimitKey] ?: 180,
                    batchNotifications = prefs[batchKey] ?: true,
                    themeMode = theme.name,
                    seeded = prefs[seededKey] ?: false,
                    nextLauncherPromptAt = prefs[nextLauncherPromptKey] ?: 0L,
                    wasDefaultHome = prefs[wasDefaultHomeKey] ?: false,
                    calmDays = prefs[calmDaysKey] ?: "",
                    onboardingDone = prefs[onboardingDoneKey] ?: false,
                    onboardingOffered = prefs[onboardingOfferedKey] ?: false,
                    onboardingFresh = prefs[onboardingFreshKey] ?: false
                )
            )
            if (home.isNotEmpty()) {
                dao.insertHomeApps(
                    home.mapIndexed { index, id ->
                        HomeAppEntity(appId = id, position = index, pinned = id in pinned)
                    }
                )
            }
            if (limits.isNotEmpty()) {
                dao.insertLimits(limits.map { AppLimitEntity(it.key, it.value) })
            }
            if (quick != null && quick.any { it != null }) {
                dao.insertQuickSlots(
                    quick.mapIndexed { index, token ->
                        QuickSlotEntity(slotIndex = index, token = token)
                    }
                )
            }
        }
    }

    private fun toAppSettings(
        row: SettingsEntity,
        home: List<HomeAppEntity>,
        limits: List<AppLimitEntity>,
        slots: List<QuickSlotEntity>
    ): AppSettings {
        val ordered = home.sortedBy { it.position }
        val quick = List(QuickApps.SLOT_COUNT) { index ->
            slots.firstOrNull { it.slotIndex == index }?.token
        }
        return AppSettings(
            homePackages = ordered.map { it.appId },
            pinnedPackages = ordered.filter { it.pinned }.map { it.appId },
            hideIcons = row.hideIcons,
            monochrome = row.monochrome,
            wallpaperOpacity = row.wallpaperOpacity.coerceIn(0, 100),
            dailyLimitMinutes = row.dailyLimitMinutes,
            batchNotifications = row.batchNotifications,
            themeMode = runCatching { ThemeMode.valueOf(row.themeMode) }.getOrDefault(ThemeMode.System),
            appLimitsMinutes = limits.associate { it.packageName to it.minutes },
            seeded = row.seeded,
            nextLauncherPromptAt = row.nextLauncherPromptAt,
            wasDefaultHome = row.wasDefaultHome,
            quickAppTokens = if (slots.isEmpty() || quick.all { it == null }) null else quick,
            calmDays = decodeCalmDays(row.calmDays),
            onboardingDone = row.onboardingDone,
            onboardingOffered = row.onboardingOffered,
            onboardingFresh = row.onboardingFresh,
            parentalMode = row.parentalMode,
            parentalChoiceDone = row.parentalChoiceDone,
            parentalPinSet = row.parentalPinSet,
            parentalRecoveryShown = row.parentalRecoveryShown,
            parentalPaired = row.parentalPaired,
            parentalDeviceId = row.parentalDeviceId,
            parentalPeerId = row.parentalPeerId,
            parentalRulesJson = row.parentalRulesJson,
            parentalEmergencyUntil = row.parentalEmergencyUntil,
            parentalCodeFails = row.parentalCodeFails,
            parentalCodeLockUntil = row.parentalCodeLockUntil
        )
    }

    private fun decodeList(raw: String?): List<String> =
        raw?.split('\n')?.map { it.trim() }?.filter { it.isNotEmpty() }.orEmpty()

    private fun decodeLimits(raw: String?): Map<String, Int> {
        if (raw.isNullOrBlank()) return emptyMap()
        return raw.split('\n').mapNotNull { line ->
            val parts = line.split('=')
            if (parts.size != 2) return@mapNotNull null
            val minutes = parts[1].toIntOrNull() ?: return@mapNotNull null
            parts[0] to minutes
        }.toMap()
    }

    companion object {
        private const val DAY_MS = 24L * 60L * 60L * 1000L
        private val homePackagesKey = stringPreferencesKey("home_packages")
        private val pinnedPackagesKey = stringPreferencesKey("pinned_packages")
        private val hideIconsKey = booleanPreferencesKey("hide_icons")
        private val monochromeKey = booleanPreferencesKey("monochrome")
        private val wallpaperOpacityKey = intPreferencesKey("wallpaper_opacity")
        private val dailyLimitKey = intPreferencesKey("daily_limit_minutes")
        private val batchKey = booleanPreferencesKey("batch_notifications")
        private val themeKey = stringPreferencesKey("theme_mode")
        private val limitsKey = stringPreferencesKey("app_limits")
        private val seededKey = booleanPreferencesKey("seeded")
        private val nextLauncherPromptKey = longPreferencesKey("next_launcher_prompt_at")
        private val wasDefaultHomeKey = booleanPreferencesKey("was_default_home")
        private val quickAppsKey = stringPreferencesKey("quick_apps")
        private val calmDaysKey = stringPreferencesKey("calm_days")
        private val onboardingDoneKey = booleanPreferencesKey("onboarding_done")
        private val onboardingOfferedKey = booleanPreferencesKey("onboarding_offered")
        private val onboardingFreshKey = booleanPreferencesKey("onboarding_fresh")
    }
}
