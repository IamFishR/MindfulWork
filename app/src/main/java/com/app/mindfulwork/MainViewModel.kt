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
import com.app.mindfulwork.logic.OnboardingPresentation
import com.app.mindfulwork.logic.OnboardingSignals
import com.app.mindfulwork.logic.NudgeBar
import com.app.mindfulwork.logic.ScreenTimeRing
import com.app.mindfulwork.logic.dailyNudge
import com.app.mindfulwork.logic.isGenuinelyFresh
import com.app.mindfulwork.logic.nudgeBar
import com.app.mindfulwork.logic.screenTimeRing
import com.app.mindfulwork.logic.isOverAppLimit
import com.app.mindfulwork.logic.mergeCalmDays
import com.app.mindfulwork.logic.onboardingPresentation
import com.app.mindfulwork.logic.stayedUnderAllLimits
import com.app.mindfulwork.logic.visibleStreakCaption
import com.app.mindfulwork.parental.ParentalMode
import com.app.mindfulwork.ui.parental.ParentalSetupStep
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.ZoneId

enum class LaunchKind { App, Dialer, Camera, SystemSettings }

data class BreathingPrompt(
    val label: String,
    val packageName: String,
    val usedMinutes: Int,
    val limitMinutes: Int,
    val kind: LaunchKind,
    val appId: String? = null
)

data class UndoHide(
    val storedId: String,
    val index: Int,
    val label: String,
    val wasPinned: Boolean
)

private data class Session(
    val isDefaultHome: Boolean = false,
    val showSetHomePrompt: Boolean = false,
    val recent: RecentAppsState = RecentAppsState(),
    val breathing: BreathingPrompt? = null,
    val undoHide: UndoHide? = null,
    val usageHighlightPackage: String? = null,
    val quickSetupOpen: Boolean = false,
    val settingsLoaded: Boolean = false,
    val parentalPanel: ParentalPanel = ParentalPanel.Hidden,
    val parentalDraft: ParentalMode = ParentalMode.Personal
)

enum class ParentalPanel {
    Hidden,
    Who,
    PinGate,
    Setup,
    ParentHome,
    ChildStatus,
    RecoverPin,
    NewPin
}

data class UiState(
    val settings: AppSettings = AppSettings(),
    val apps: List<InstalledApp> = emptyList(),
    val usage: UsageSnapshot = UsageSnapshot(),
    val quote: com.app.mindfulwork.data.Quote = Quotes.forToday(),
    val isDefaultHome: Boolean = false,
    val showSetHomePrompt: Boolean = false,
    val recent: RecentAppsState = RecentAppsState(),
    val nudgeText: String? = null,
    val nudgeBar: NudgeBar? = null,
    val streakText: String? = null,
    val screenTime: ScreenTimeRing? = null,
    val breathing: BreathingPrompt? = null,
    val undoHide: UndoHide? = null,
    val usageHighlightPackage: String? = null,
    val onboarding: OnboardingPresentation = OnboardingPresentation.Hidden,
    val settingsLoaded: Boolean = false,
    val parentalPanel: ParentalPanel = ParentalPanel.Hidden,
    val parentalDraft: ParentalMode = ParentalMode.Personal,
    val parentalMode: ParentalMode = ParentalMode.Personal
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
    private val session = MutableStateFlow(Session())
    private var dismissedPromptThisSession = false

    val uiState: StateFlow<UiState> = combine(
        app.settingsRepository.settings,
        app.appRepository.apps,
        usage,
        session
    ) { settings, appList, usageSnap, sess ->
        val signals = signalsOf(settings)
        val onboarding = when {
            !sess.settingsLoaded -> OnboardingPresentation.Hidden
            sess.quickSetupOpen -> OnboardingPresentation.Full
            else -> onboardingPresentation(signals)
        }
        val labels = appList.associate { it.packageName to it.label }
        val nudge = dailyNudge(
            hasPermission = usageSnap.hasPermission,
            minutesByPackage = usageSnap.minutesByPackage,
            labels = labels,
            selfPackage = app.packageName
        )
        UiState(
            settings = settings,
            apps = appList,
            usage = usageSnap,
            isDefaultHome = sess.isDefaultHome,
            showSetHomePrompt = sess.showSetHomePrompt,
            recent = sess.recent,
            nudgeText = nudge?.text,
            nudgeBar = nudge?.let {
                nudgeBar(
                    packageName = it.packageName,
                    usedMinutes = it.usedMinutes,
                    appLimitsMinutes = settings.appLimitsMinutes,
                    dailyLimitMinutes = settings.dailyLimitMinutes
                )
            },
            screenTime = screenTimeRing(
                hasPermission = usageSnap.hasPermission,
                todayMinutes = usageSnap.todayMinutes,
                dailyLimitMinutes = settings.dailyLimitMinutes
            ),
            streakText = visibleStreakCaption(
                hasPermission = usageSnap.hasPermission,
                dailyLimitMinutes = settings.dailyLimitMinutes,
                appLimitsMinutes = settings.appLimitsMinutes,
                calmDays = settings.calmDays,
                todayEpochDay = LocalDate.now(ZoneId.systemDefault()).toEpochDay()
            ),
            breathing = sess.breathing,
            undoHide = sess.undoHide,
            usageHighlightPackage = sess.usageHighlightPackage,
            onboarding = onboarding,
            settingsLoaded = sess.settingsLoaded,
            parentalPanel = when {
                sess.parentalPanel != ParentalPanel.Hidden -> sess.parentalPanel
                !settings.parentalChoiceDone && onboarding == OnboardingPresentation.Full -> ParentalPanel.Who
                else -> ParentalPanel.Hidden
            },
            parentalDraft = sess.parentalDraft,
            parentalMode = run {
                val stored = ParentalMode.fromStored(settings.parentalMode)
                if (sess.parentalPanel == ParentalPanel.Setup && stored == ParentalMode.Personal) {
                    sess.parentalDraft
                } else stored
            }
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UiState())

    init {
        viewModelScope.launch {
            val initial = app.settingsRepository.settings.first()
            if (isGenuinelyFresh(signalsOf(initial))) {
                app.settingsRepository.setOnboardingFresh(true)
            }
            session.update { it.copy(settingsLoaded = true) }
            app.appRepository.apps.collect { list ->
                seedAndPrune(list)
                val afterPrune = app.settingsRepository.settings.first()
                val snap = withContext(Dispatchers.IO) {
                    app.usageRepository.snapshot(list, afterPrune)
                }
                usage.value = snap
                publishRecent(list)
                refreshHomeRole(afterPrune)
                refreshCalmDays(snap, afterPrune)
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
        if (gen == recentGen) session.update { it.copy(recent = value) }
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

    private suspend fun refreshCalmDays(snap: UsageSnapshot, settings: AppSettings) {
        if (!snap.hasPermission) return
        val history = withContext(Dispatchers.IO) { app.usageRepository.recentDailyUsage() }
        val today = LocalDate.now(ZoneId.systemDefault()).toEpochDay()
        val computed = history.associate { day ->
            day.epochDay to stayedUnderAllLimits(
                totalMinutes = day.totalMinutes,
                minutesByPackage = day.minutesByPackage,
                dailyLimitMinutes = settings.dailyLimitMinutes,
                appLimitsMinutes = settings.appLimitsMinutes
            )
        }
        val todayResult = stayedUnderAllLimits(
            totalMinutes = snap.todayMinutes,
            minutesByPackage = snap.minutesByPackage,
            dailyLimitMinutes = settings.dailyLimitMinutes,
            appLimitsMinutes = settings.appLimitsMinutes
        )
        val merged = mergeCalmDays(settings.calmDays, computed + (today to todayResult), today)
        if (merged != settings.calmDays) {
            app.settingsRepository.setCalmDays(merged)
        }
    }

    fun snoozeHomePrompt() {
        dismissedPromptThisSession = true
        session.update { it.copy(showSetHomePrompt = false) }
        viewModelScope.launch {
            app.settingsRepository.snoozeLauncherPrompt(HomeRole.randomSnoozeDays())
        }
    }

    fun onHomeRoleResult() {
        viewModelScope.launch {
            val default = HomeRole.isDefaultHome(app)
            session.update { it.copy(isDefaultHome = default) }
            if (default) {
                session.update { it.copy(showSetHomePrompt = false) }
                app.settingsRepository.setWasDefaultHome(true)
            } else {
                snoozeHomePrompt()
            }
        }
    }

    private suspend fun refreshHomeRole(settings: AppSettings) {
        val default = HomeRole.isDefaultHome(app)
        when {
            default -> {
                session.update { it.copy(isDefaultHome = true, showSetHomePrompt = false) }
                if (!settings.wasDefaultHome) {
                    app.settingsRepository.setWasDefaultHome(true)
                }
            }
            settings.wasDefaultHome -> {
                app.settingsRepository.setWasDefaultHome(false)
                app.settingsRepository.snoozeLauncherPrompt(HomeRole.randomSnoozeDays())
                session.update { it.copy(isDefaultHome = false, showSetHomePrompt = false) }
            }
            dismissedPromptThisSession -> {
                session.update { it.copy(isDefaultHome = false, showSetHomePrompt = false) }
            }
            else -> {
                val due = settings.nextLauncherPromptAt == 0L ||
                    System.currentTimeMillis() >= settings.nextLauncherPromptAt
                session.update { it.copy(isDefaultHome = false, showSetHomePrompt = due) }
            }
        }
    }

    fun launch(target: InstalledApp) {
        if (blockForLimit(target.packageName, target.label, LaunchKind.App, target.id)) return
        app.appRepository.launch(target)
    }

    fun openAnyway() {
        val prompt = session.value.breathing ?: return
        session.update { it.copy(breathing = null) }
        when (prompt.kind) {
            LaunchKind.App -> {
                val installed = uiState.value.apps.firstOrNull { it.id == prompt.appId }
                    ?: uiState.value.apps.firstOrNull { it.packageName == prompt.packageName && !it.isWorkProfile }
                    ?: uiState.value.apps.firstOrNull { it.packageName == prompt.packageName }
                if (installed != null) {
                    app.appRepository.launch(installed)
                } else {
                    app.appRepository.launchByPackage(prompt.packageName)
                }
            }
            LaunchKind.Dialer -> app.appRepository.launchDialer()
            LaunchKind.Camera -> app.appRepository.launchCamera()
            LaunchKind.SystemSettings -> app.appRepository.launchSystemSettings()
        }
    }

    fun closeBreathing() {
        session.update { it.copy(breathing = null) }
    }

    fun openAppInfo(target: InstalledApp) {
        app.appRepository.openAppInfo(target)
    }

    fun uninstall(target: InstalledApp) {
        app.appRepository.uninstall(target)
    }

    fun canUninstall(target: InstalledApp): Boolean = app.appRepository.canUninstall(target)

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
        refreshCalmDays(usage.value, app.settingsRepository.settings.first())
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

    fun toggleHomeApp(target: InstalledApp) = viewModelScope.launch {
        val current = uiState.value.settings.homePackages.toMutableList()
        val onHome = current.any { target.matchesStored(it) }
        if (onHome) {
            current.removeAll { target.matchesStored(it) }
            val pinned = uiState.value.settings.pinnedPackages.filterNot { target.matchesStored(it) }
            app.settingsRepository.setPinnedPackages(pinned)
        } else {
            current.add(target.id)
        }
        app.settingsRepository.setHomePackages(current)
    }

    fun hideHomeApp(target: InstalledApp) = viewModelScope.launch {
        val settings = app.settingsRepository.settings.first()
        val current = settings.homePackages.toMutableList()
        val index = current.indexOfFirst { target.matchesStored(it) }
        if (index < 0) return@launch
        val stored = current.removeAt(index)
        val wasPinned = settings.pinnedPackages.any { target.matchesStored(it) }
        app.settingsRepository.setHomePackages(current)
        if (wasPinned) {
            app.settingsRepository.setPinnedPackages(
                settings.pinnedPackages.filterNot { target.matchesStored(it) }
            )
        }
        session.update {
            it.copy(undoHide = UndoHide(stored, index, target.label, wasPinned))
        }
    }

    fun undoHideHome() {
        val undo = session.value.undoHide ?: return
        session.update { it.copy(undoHide = null) }
        viewModelScope.launch {
            val settings = app.settingsRepository.settings.first()
            val current = settings.homePackages.toMutableList()
            if (current.none { it == undo.storedId }) {
                current.add(undo.index.coerceIn(0, current.size), undo.storedId)
                app.settingsRepository.setHomePackages(current)
            }
            if (undo.wasPinned && settings.pinnedPackages.none { it == undo.storedId }) {
                app.settingsRepository.setPinnedPackages(listOf(undo.storedId) + settings.pinnedPackages)
            }
        }
    }

    fun expireUndoHide() {
        session.update { it.copy(undoHide = null) }
    }

    fun showUsage(target: InstalledApp) {
        session.update { it.copy(usageHighlightPackage = target.packageName) }
    }

    fun clearUsageHighlight() {
        session.update { it.copy(usageHighlightPackage = null) }
    }

    fun togglePinnedApp(target: InstalledApp) = viewModelScope.launch {
        val settings = uiState.value.settings
        val pinned = settings.pinnedPackages.toMutableList()
        val isPinned = pinned.any { target.matchesStored(it) }
        if (isPinned) {
            pinned.removeAll { target.matchesStored(it) }
        } else {
            pinned.removeAll { target.matchesStored(it) }
            pinned.add(0, target.id)
            val home = settings.homePackages.toMutableList()
            if (home.none { target.matchesStored(it) }) {
                home.add(0, target.id)
                app.settingsRepository.setHomePackages(home)
            }
        }
        app.settingsRepository.setPinnedPackages(pinned)
    }

    fun moveHomeApp(target: InstalledApp, up: Boolean) = viewModelScope.launch {
        val current = uiState.value.settings.homePackages.toMutableList()
        val index = current.indexOfFirst { target.matchesStored(it) }
        if (index < 0) return@launch
        val targetIndex = if (up) index - 1 else index + 1
        if (targetIndex !in current.indices) return@launch
        val item = current.removeAt(index)
        current.add(targetIndex, item)
        app.settingsRepository.setHomePackages(current)
    }

    fun setAppLimit(packageName: String, minutes: Int?) = viewModelScope.launch {
        app.settingsRepository.setAppLimit(packageName, minutes)
        refreshCalmDays(usage.value, app.settingsRepository.settings.first())
    }

    fun resetAll() = viewModelScope.launch {
        app.parentalRepository.wipe()
        app.settingsRepository.resetAll()
        session.update { it.copy(parentalPanel = ParentalPanel.Hidden, parentalDraft = ParentalMode.Personal) }
        refresh()
    }

    fun openParentalControl() {
        val settings = uiState.value.settings
        val mode = ParentalMode.fromStored(settings.parentalMode)
        session.update {
            it.copy(
                parentalDraft = if (settings.parentalChoiceDone) mode else ParentalMode.Personal,
                parentalPanel = when {
                    !settings.parentalChoiceDone || mode == ParentalMode.Personal -> ParentalPanel.Who
                    settings.parentalPinSet -> ParentalPanel.PinGate
                    else -> ParentalPanel.Setup
                }
            )
        }
    }

    fun closeParentalPanel() {
        session.update { it.copy(parentalPanel = ParentalPanel.Hidden) }
    }

    fun setParentalDraft(mode: ParentalMode) {
        session.update { it.copy(parentalDraft = mode) }
    }

    fun confirmParentalRole() = viewModelScope.launch {
        val mode = session.value.parentalDraft
        app.parentalRepository.chooseMode(mode)
        session.update {
            it.copy(
                parentalPanel = when (mode) {
                    ParentalMode.Personal -> ParentalPanel.Hidden
                    else -> ParentalPanel.Setup
                }
            )
        }
        if (mode == ParentalMode.Personal && uiState.value.onboarding != OnboardingPresentation.Full) {
            app.settingsRepository.setOnboardingDone(true)
        }
    }

    fun parentalSetupStep(): ParentalSetupStep {
        val settings = uiState.value.settings
        return when (ParentalMode.fromStored(settings.parentalMode)) {
            ParentalMode.Parent -> when {
                !settings.parentalPinSet -> ParentalSetupStep.How
                !settings.parentalRecoveryShown -> ParentalSetupStep.Recovery
                else -> ParentalSetupStep.PairShow
            }
            ParentalMode.Child -> when {
                settings.parentalPaired -> ParentalSetupStep.Done
                settings.parentalPeerId.isNotBlank() -> ParentalSetupStep.PairConfirm
                else -> ParentalSetupStep.Consent
            }
            ParentalMode.Personal -> ParentalSetupStep.How
        }
    }

    suspend fun saveParentPin(pin: String) = app.parentalRepository.setPin(pin)

    suspend fun loadRecoveryCode(): String = app.parentalRepository.ensureRecoveryCode()

    suspend fun acknowledgeRecovery() = app.parentalRepository.acknowledgeRecovery()

    suspend fun pairingOffer(): String = app.parentalRepository.pairingOfferPayload()

    suspend fun pairingAck(): String = app.parentalRepository.pairingAckPayload()

    suspend fun applyPairOffer(raw: String) = app.parentalRepository.applyOfferFromParent(raw)

    suspend fun applyPairAck(raw: String) = app.parentalRepository.applyAckFromChild(raw)

    suspend fun markChildPaired() = app.parentalRepository.markChildPaired()

    fun verifyParentPin(pin: String): Boolean = app.parentalRepository.verifyPin(pin)

    fun onPinGateSuccess() {
        val settings = uiState.value.settings
        val mode = ParentalMode.fromStored(settings.parentalMode)
        session.update {
            it.copy(
                parentalPanel = when {
                    mode == ParentalMode.Parent && settings.parentalPaired -> ParentalPanel.ParentHome
                    mode == ParentalMode.Parent -> ParentalPanel.Setup
                    mode == ParentalMode.Child && settings.parentalPaired -> ParentalPanel.ChildStatus
                    else -> ParentalPanel.Setup
                }
            )
        }
    }

    fun openRecoverPin() {
        session.update { it.copy(parentalPanel = ParentalPanel.RecoverPin) }
    }

    fun finishParentalSetup() {
        val mode = ParentalMode.fromStored(uiState.value.settings.parentalMode)
        session.update {
            it.copy(
                parentalPanel = when (mode) {
                    ParentalMode.Parent -> ParentalPanel.ParentHome
                    ParentalMode.Child -> ParentalPanel.ChildStatus
                    ParentalMode.Personal -> ParentalPanel.Hidden
                }
            )
        }
        viewModelScope.launch { app.settingsRepository.setOnboardingDone(true) }
    }

    fun sessionSetup() {
        session.update { it.copy(parentalPanel = ParentalPanel.Setup) }
    }

    fun submitRecoveryAndContinue(code: String): Boolean {
        if (!app.parentalRepository.verifyRecovery(code)) return false
        val mode = ParentalMode.fromStored(uiState.value.settings.parentalMode)
        if (mode == ParentalMode.Child) {
            viewModelScope.launch {
                app.parentalRepository.repairWipeSecret()
                session.update { it.copy(parentalPanel = ParentalPanel.Setup) }
            }
        } else {
            session.update { it.copy(parentalPanel = ParentalPanel.NewPin) }
        }
        return true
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
        launchExternal(
            packageName = app.appRepository.resolveDialerPackage(),
            fallbackLabel = "Phone",
            kind = LaunchKind.Dialer
        ) { app.appRepository.launchDialer() }
    }

    fun launchCamera() {
        launchExternal(
            packageName = app.appRepository.resolveCameraPackage(),
            fallbackLabel = "Camera",
            kind = LaunchKind.Camera
        ) { app.appRepository.launchCamera() }
    }

    fun launchSystemSettings() {
        launchExternal(
            packageName = app.appRepository.resolveSystemSettingsPackage(),
            fallbackLabel = "Settings",
            kind = LaunchKind.SystemSettings
        ) { app.appRepository.launchSystemSettings() }
    }

    fun startQuickSetup() {
        session.update { it.copy(quickSetupOpen = true) }
        viewModelScope.launch { app.settingsRepository.setOnboardingOffered(true) }
    }

    fun dismissQuickSetupHint() {
        viewModelScope.launch { app.settingsRepository.setOnboardingOffered(true) }
    }

    fun finishOnboarding() {
        session.update { it.copy(quickSetupOpen = false) }
        viewModelScope.launch { app.settingsRepository.setOnboardingDone(true) }
    }

    fun applyOnboardingHome(ids: List<String>) = viewModelScope.launch {
        val capped = ids.distinct().take(ONBOARDING_HOME_CAP)
        app.settingsRepository.setHomePackages(capped)
        val pinned = app.settingsRepository.settings.first().pinnedPackages
        val kept = pinned.filter { stored -> capped.any { it == stored } }
        if (kept != pinned) app.settingsRepository.setPinnedPackages(kept)
    }

    fun openNotificationAccess() {
        val intent = android.content.Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
        intent.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
        app.startActivity(intent)
    }

    private fun launchExternal(
        packageName: String?,
        fallbackLabel: String,
        kind: LaunchKind,
        opener: () -> Unit
    ) {
        if (packageName.isNullOrBlank()) {
            opener()
            return
        }
        val label = uiState.value.apps.firstOrNull { it.packageName == packageName }?.label ?: fallbackLabel
        if (blockForLimit(packageName, label, kind, null)) return
        opener()
    }

    private fun blockForLimit(
        packageName: String,
        label: String,
        kind: LaunchKind,
        appId: String?
    ): Boolean {
        val settings = uiState.value.settings
        val snap = uiState.value.usage
        val limit = settings.appLimitsMinutes[packageName] ?: return false
        val used = snap.minutesByPackage[packageName] ?: 0
        if (!isOverAppLimit(snap.hasPermission, limit, used)) return false
        session.update {
            it.copy(
                breathing = BreathingPrompt(
                    label = label,
                    packageName = packageName,
                    usedMinutes = used,
                    limitMinutes = limit,
                    kind = kind,
                    appId = appId
                )
            )
        }
        return true
    }

    private fun signalsOf(settings: AppSettings) = OnboardingSignals(
        onboardingDone = settings.onboardingDone,
        onboardingOffered = settings.onboardingOffered,
        onboardingFresh = settings.onboardingFresh,
        seeded = settings.seeded,
        hasHomePackages = settings.homePackages.isNotEmpty(),
        hasAppLimit = settings.appLimitsMinutes.any { it.value > 0 }
    )

    private companion object {
        const val ONBOARDING_HOME_CAP = 5
    }
}
