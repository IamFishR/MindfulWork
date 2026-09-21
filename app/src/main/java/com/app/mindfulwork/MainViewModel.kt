package com.app.mindfulwork

import android.app.Application
import android.provider.Settings
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.app.mindfulwork.data.AppSettings
import com.app.mindfulwork.data.InstalledApp
import com.app.mindfulwork.data.QuickApps
import com.app.mindfulwork.data.Quotes
import com.app.mindfulwork.data.RecentAppsState
import com.app.mindfulwork.data.ThemeMode
import com.app.mindfulwork.data.UsageSnapshot
import com.app.mindfulwork.launcher.HomeRole
import com.app.mindfulwork.launcher.NotificationShade
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class UiState(
    val settings: AppSettings = AppSettings(),
    val apps: List<InstalledApp> = emptyList(),
    val usage: UsageSnapshot = UsageSnapshot(),
    val quote: com.app.mindfulwork.data.Quote = Quotes.forToday(),
    val isDefaultHome: Boolean = false,
    val showSetHomePrompt: Boolean = false,
    val recent: RecentAppsState = RecentAppsState()
) {
    val homeApps: List<InstalledApp>
        get() {
            val resolve = { stored: String ->
                apps.firstOrNull { it.id == stored } ?: apps.firstOrNull { it.matchesStored(stored) }
            }
            val pinned = settings.pinnedPackages.mapNotNull(resolve)
            val pinnedIds = pinned.map { it.id }.toSet()
            val rest = settings.homePackages.mapNotNull(resolve).filter { it.id !in pinnedIds }
            return pinned + rest
        }

    fun isOnHome(app: InstalledApp): Boolean =
        settings.homePackages.any { app.matchesStored(it) }

    fun isPinned(app: InstalledApp): Boolean =
        settings.pinnedPackages.any { app.matchesStored(it) }
}

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as MindfulWorkApplication
    private val usage = MutableStateFlow(UsageSnapshot())
    private val recent = MutableStateFlow(RecentAppsState())
    private val isDefaultHome = MutableStateFlow(false)
    private val showSetHomePrompt = MutableStateFlow(false)
    private var dismissedPromptThisSession = false

    val uiState: StateFlow<UiState> = combine(
        combine(
            app.settingsRepository.settings,
            app.appRepository.apps,
            usage
        ) { settings, appList, usageSnap ->
            Triple(settings, appList, usageSnap)
        },
        combine(isDefaultHome, showSetHomePrompt, recent) { defaultHome, prompt, recentApps ->
            Triple(defaultHome, prompt, recentApps)
        }
    ) { core, flags ->
        val (settings, appList, usageSnap) = core
        val (defaultHome, prompt, recentApps) = flags
        UiState(
            settings = settings,
            apps = appList,
            usage = usageSnap,
            isDefaultHome = defaultHome,
            showSetHomePrompt = prompt,
            recent = recentApps
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UiState())

    init {
        viewModelScope.launch {
            app.appRepository.apps.collect { list ->
                seedAndPrune(list)
                val afterPrune = app.settingsRepository.settings.first()
                usage.value = withContext(Dispatchers.IO) {
                    app.usageRepository.snapshot(list, afterPrune)
                }
                publishRecent(list)
                refreshHomeRole(afterPrune)
            }
        }
        refresh()
    }

    fun refresh() {
        app.appRepository.requestReload(retry = false)
        viewModelScope.launch {
            refreshHomeRole(app.settingsRepository.settings.first())
            publishRecent(app.appRepository.apps.value)
        }
    }

    private var recentGen = 0

    private suspend fun publishRecent(list: List<InstalledApp>) {
        val gen = ++recentGen
        val value = withContext(Dispatchers.IO) {
            app.usageRepository.recentApps(list)
        }
        if (gen == recentGen) recent.value = value
    }

    private suspend fun seedAndPrune(list: List<InstalledApp>) {
        val settings = app.settingsRepository.settings.first()
        if (!settings.seeded && list.isNotEmpty()) {
            app.settingsRepository.markSeeded(app.appRepository.seedHomePackages(list))
        }
        val latest = app.settingsRepository.settings.first()
        if (list.isEmpty()) return
        val keptHome = latest.homePackages.filter { stored ->
            list.any { it.matchesStored(stored) }
        }
        if (keptHome != latest.homePackages) {
            app.settingsRepository.setHomePackages(keptHome)
        }
        val keptPinned = latest.pinnedPackages.filter { stored ->
            list.any { it.matchesStored(stored) }
        }
        if (keptPinned != latest.pinnedPackages) {
            app.settingsRepository.setPinnedPackages(keptPinned)
        }
        val quick = latest.quickAppTokens ?: return
        val pruned = quick.map { token ->
            if (token != null && QuickApps.isAppToken(token) && list.none { QuickApps.matchesApp(token, it) }) {
                null
            } else {
                token
            }
        }
        if (pruned != quick) {
            app.settingsRepository.setQuickAppTokens(pruned)
        }
    }

    fun snoozeHomePrompt() {
        dismissedPromptThisSession = true
        showSetHomePrompt.value = false
        viewModelScope.launch {
            app.settingsRepository.snoozeLauncherPrompt(HomeRole.randomSnoozeDays())
        }
    }

    fun onHomeRoleResult() {
        viewModelScope.launch {
            val default = HomeRole.isDefaultHome(app)
            isDefaultHome.value = default
            if (default) {
                showSetHomePrompt.value = false
                app.settingsRepository.setWasDefaultHome(true)
            } else {
                snoozeHomePrompt()
            }
        }
    }

    private suspend fun refreshHomeRole(settings: AppSettings) {
        val default = HomeRole.isDefaultHome(app)
        isDefaultHome.value = default
        when {
            default -> {
                showSetHomePrompt.value = false
                if (!settings.wasDefaultHome) {
                    app.settingsRepository.setWasDefaultHome(true)
                }
            }
            settings.wasDefaultHome -> {
                app.settingsRepository.setWasDefaultHome(false)
                app.settingsRepository.snoozeLauncherPrompt(HomeRole.randomSnoozeDays())
                showSetHomePrompt.value = false
            }
            dismissedPromptThisSession -> showSetHomePrompt.value = false
            else -> {
                val due = settings.nextLauncherPromptAt == 0L ||
                    System.currentTimeMillis() >= settings.nextLauncherPromptAt
                showSetHomePrompt.value = due
            }
        }
    }

    fun launch(app: InstalledApp) {
        this.app.appRepository.launch(app)
    }

    fun openAppInfo(app: InstalledApp) {
        this.app.appRepository.openAppInfo(app)
    }

    fun uninstall(app: InstalledApp) {
        this.app.appRepository.uninstall(app)
    }

    fun canUninstall(app: InstalledApp): Boolean = this.app.appRepository.canUninstall(app)

    fun expandNotifications() {
        NotificationShade.expand(app)
    }

    fun setHideIcons(value: Boolean) = viewModelScope.launch {
        app.settingsRepository.setHideIcons(value)
    }

    fun setWallpaperOpacity(value: Int) = viewModelScope.launch {
        app.settingsRepository.setWallpaperOpacity(value)
    }

    fun setMonochrome(value: Boolean) = viewModelScope.launch {
        app.settingsRepository.setMonochrome(value)
    }

    fun setDailyLimit(minutes: Int) = viewModelScope.launch {
        app.settingsRepository.setDailyLimitMinutes(minutes)
    }

    fun setBatchNotifications(value: Boolean) = viewModelScope.launch {
        app.settingsRepository.setBatchNotifications(value)
    }

    fun setThemeMode(mode: ThemeMode) = viewModelScope.launch {
        app.settingsRepository.setThemeMode(mode)
    }

    fun setHomePackages(packages: List<String>) = viewModelScope.launch {
        app.settingsRepository.setHomePackages(packages)
    }

    fun toggleHomeApp(app: InstalledApp) = viewModelScope.launch {
        val current = uiState.value.settings.homePackages.toMutableList()
        val onHome = current.any { app.matchesStored(it) }
        if (onHome) {
            current.removeAll { app.matchesStored(it) }
            val pinned = uiState.value.settings.pinnedPackages.filterNot { app.matchesStored(it) }
            this@MainViewModel.app.settingsRepository.setPinnedPackages(pinned)
        } else {
            current.add(app.id)
        }
        this@MainViewModel.app.settingsRepository.setHomePackages(current)
    }

    fun togglePinnedApp(app: InstalledApp) = viewModelScope.launch {
        val settings = uiState.value.settings
        val pinned = settings.pinnedPackages.toMutableList()
        val isPinned = pinned.any { app.matchesStored(it) }
        if (isPinned) {
            pinned.removeAll { app.matchesStored(it) }
        } else {
            pinned.removeAll { app.matchesStored(it) }
            pinned.add(0, app.id)
            val home = settings.homePackages.toMutableList()
            if (home.none { app.matchesStored(it) }) {
                home.add(0, app.id)
                this@MainViewModel.app.settingsRepository.setHomePackages(home)
            }
        }
        this@MainViewModel.app.settingsRepository.setPinnedPackages(pinned)
    }

    fun moveHomeApp(app: InstalledApp, up: Boolean) = viewModelScope.launch {
        val current = uiState.value.settings.homePackages.toMutableList()
        val index = current.indexOfFirst { app.matchesStored(it) }
        if (index < 0) return@launch
        val target = if (up) index - 1 else index + 1
        if (target !in current.indices) return@launch
        val item = current.removeAt(index)
        current.add(target, item)
        this@MainViewModel.app.settingsRepository.setHomePackages(current)
    }

    fun setAppLimit(packageName: String, minutes: Int?) = viewModelScope.launch {
        app.settingsRepository.setAppLimit(packageName, minutes)
    }

    fun resetAll() = viewModelScope.launch {
        app.settingsRepository.resetAll()
        refresh()
    }

    fun openUsageAccess() {
        app.usageRepository.openUsageAccessSettings()
    }

    fun setQuickSlot(index: Int, token: String?) = viewModelScope.launch {
        app.settingsRepository.setQuickSlot(index, token)
    }

    fun resetQuickApps() = viewModelScope.launch {
        app.settingsRepository.setQuickAppTokens(List(QuickApps.SLOT_COUNT) { null })
    }

    fun launchDialer() {
        app.appRepository.launchDialer()
    }

    fun launchCamera() {
        app.appRepository.launchCamera()
    }

    fun launchSystemSettings() {
        app.appRepository.launchSystemSettings()
    }

    fun openNotificationAccess() {
        val intent = android.content.Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
        intent.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
        app.startActivity(intent)
    }
}
