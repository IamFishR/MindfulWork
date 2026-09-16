package com.app.mindfulwork

import android.app.Application
import android.provider.Settings
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.app.mindfulwork.data.AppSettings
import com.app.mindfulwork.data.InstalledApp
import com.app.mindfulwork.data.Quotes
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
    val showSetHomePrompt: Boolean = false
) {
    val homeApps: List<InstalledApp>
        get() = settings.homePackages.mapNotNull { stored ->
            apps.firstOrNull { it.id == stored } ?: apps.firstOrNull { it.matchesStored(stored) }
        }

    fun isOnHome(app: InstalledApp): Boolean =
        settings.homePackages.any { app.matchesStored(it) }
}

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as MindfulWorkApplication
    private val apps = MutableStateFlow<List<InstalledApp>>(emptyList())
    private val usage = MutableStateFlow(UsageSnapshot())
    private val isDefaultHome = MutableStateFlow(false)
    private val showSetHomePrompt = MutableStateFlow(false)
    private var dismissedPromptThisSession = false

    val uiState: StateFlow<UiState> = combine(
        app.settingsRepository.settings,
        apps,
        usage,
        isDefaultHome,
        showSetHomePrompt
    ) { settings, appList, usageSnap, defaultHome, prompt ->
        UiState(
            settings = settings,
            apps = appList,
            usage = usageSnap,
            isDefaultHome = defaultHome,
            showSetHomePrompt = prompt
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UiState())

    init {
        refresh()
        viewModelScope.launch {
            app.appRepository.packageChanges.collect { refresh() }
        }
    }

    fun refresh() {
        viewModelScope.launch {
            val list = withContext(Dispatchers.IO) { app.appRepository.launchableApps() }
            apps.value = list
            val settings = app.settingsRepository.settings.first()
            if (!settings.seeded && list.isNotEmpty()) {
                app.settingsRepository.markSeeded(app.appRepository.seedHomePackages(list))
            }
            val latest = app.settingsRepository.settings.first()
            if (list.isNotEmpty()) {
                val kept = latest.homePackages.filter { stored ->
                    list.any { it.matchesStored(stored) }
                }
                if (kept != latest.homePackages) {
                    app.settingsRepository.setHomePackages(kept)
                }
            }
            val afterPrune = app.settingsRepository.settings.first()
            usage.value = withContext(Dispatchers.IO) {
                app.usageRepository.snapshot(list, afterPrune)
            }
            refreshHomeRole(afterPrune)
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
        val pinned = current.any { app.matchesStored(it) }
        if (pinned) {
            current.removeAll { app.matchesStored(it) }
        } else {
            current.add(app.id)
        }
        this@MainViewModel.app.settingsRepository.setHomePackages(current)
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

    fun openNotificationAccess() {
        val intent = android.content.Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
        intent.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
        app.startActivity(intent)
    }
}
