package com.app.mindfulwork.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.app.mindfulwork.logic.decodeCalmDays
import com.app.mindfulwork.logic.encodeCalmDays
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore("mindfulwork_settings")

class SettingsRepository(private val context: Context) {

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

    val settings: Flow<AppSettings> = context.dataStore.data.map { prefs ->
        AppSettings(
            homePackages = decodeList(prefs[homePackagesKey]),
            pinnedPackages = decodeList(prefs[pinnedPackagesKey]),
            hideIcons = prefs[hideIconsKey] ?: true,
            monochrome = prefs[monochromeKey] ?: false,
            wallpaperOpacity = (prefs[wallpaperOpacityKey] ?: 0).coerceIn(0, 100),
            dailyLimitMinutes = prefs[dailyLimitKey] ?: 180,
            batchNotifications = prefs[batchKey] ?: true,
            themeMode = runCatching {
                ThemeMode.valueOf(prefs[themeKey] ?: ThemeMode.System.name)
            }.getOrDefault(ThemeMode.System),
            appLimitsMinutes = decodeLimits(prefs[limitsKey]),
            seeded = prefs[seededKey] ?: false,
            nextLauncherPromptAt = prefs[nextLauncherPromptKey] ?: 0L,
            wasDefaultHome = prefs[wasDefaultHomeKey] ?: false,
            quickAppTokens = QuickApps.parseStored(prefs[quickAppsKey]),
            calmDays = decodeCalmDays(prefs[calmDaysKey]),
            onboardingDone = prefs[onboardingDoneKey] ?: false,
            onboardingOffered = prefs[onboardingOfferedKey] ?: false,
            onboardingFresh = prefs[onboardingFreshKey] ?: false
        )
    }

    suspend fun setHomePackages(packages: List<String>) {
        context.dataStore.edit { it[homePackagesKey] = packages.joinToString("\n") }
    }

    suspend fun setPinnedPackages(packages: List<String>) {
        context.dataStore.edit { it[pinnedPackagesKey] = packages.joinToString("\n") }
    }

    suspend fun setWallpaperOpacity(value: Int) {
        context.dataStore.edit { it[wallpaperOpacityKey] = value.coerceIn(0, 100) }
    }

    suspend fun setHideIcons(value: Boolean) {
        context.dataStore.edit { it[hideIconsKey] = value }
    }

    suspend fun setMonochrome(value: Boolean) {
        context.dataStore.edit { it[monochromeKey] = value }
    }

    suspend fun setDailyLimitMinutes(value: Int) {
        context.dataStore.edit { it[dailyLimitKey] = value.coerceAtLeast(0) }
    }

    suspend fun setBatchNotifications(value: Boolean) {
        context.dataStore.edit { it[batchKey] = value }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { it[themeKey] = mode.name }
    }

    suspend fun setAppLimit(packageName: String, minutes: Int?) {
        context.dataStore.edit { prefs ->
            val current = decodeLimits(prefs[limitsKey]).toMutableMap()
            if (minutes == null || minutes < 0) current.remove(packageName) else current[packageName] = minutes
            prefs[limitsKey] = encodeLimits(current)
        }
    }

    suspend fun markSeeded(packages: List<String>) {
        context.dataStore.edit {
            it[seededKey] = true
            it[homePackagesKey] = packages.joinToString("\n")
        }
    }

    suspend fun snoozeLauncherPrompt(days: Int) {
        val until = System.currentTimeMillis() + days.coerceAtLeast(1) * DAY_MS
        context.dataStore.edit { it[nextLauncherPromptKey] = until }
    }

    suspend fun setWasDefaultHome(value: Boolean) {
        context.dataStore.edit { it[wasDefaultHomeKey] = value }
    }

    suspend fun setQuickAppTokens(tokens: List<String?>) {
        context.dataStore.edit { prefs ->
            val encoded = QuickApps.encode(tokens)
            if (encoded == null) prefs.remove(quickAppsKey) else prefs[quickAppsKey] = encoded
        }
    }

    suspend fun setQuickSlot(index: Int, token: String?) {
        if (index !in 0 until QuickApps.SLOT_COUNT) return
        if (token != null && ('\n' in token || '\r' in token)) return
        context.dataStore.edit { prefs ->
            val current = QuickApps.parseStored(prefs[quickAppsKey])
                ?: List(QuickApps.SLOT_COUNT) { null }
            val next = current.toMutableList()
            next[index] = token?.trim()?.ifEmpty { null }
            val encoded = QuickApps.encode(next)
            if (encoded == null) prefs.remove(quickAppsKey) else prefs[quickAppsKey] = encoded
        }
    }

    suspend fun setCalmDays(days: Map<Long, Boolean>) {
        context.dataStore.edit { prefs ->
            val encoded = encodeCalmDays(days)
            if (encoded.isEmpty()) prefs.remove(calmDaysKey) else prefs[calmDaysKey] = encoded
        }
    }

    suspend fun setOnboardingDone(value: Boolean) {
        context.dataStore.edit { it[onboardingDoneKey] = value }
    }

    suspend fun setOnboardingOffered(value: Boolean) {
        context.dataStore.edit { it[onboardingOfferedKey] = value }
    }

    suspend fun setOnboardingFresh(value: Boolean) {
        context.dataStore.edit { it[onboardingFreshKey] = value }
    }

    suspend fun resetAll() {
        context.dataStore.edit { it.clear() }
    }

    companion object {
        private const val DAY_MS = 24L * 60L * 60L * 1000L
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

    private fun encodeLimits(map: Map<String, Int>): String =
        map.entries.joinToString("\n") { "${it.key}=${it.value}" }
}
