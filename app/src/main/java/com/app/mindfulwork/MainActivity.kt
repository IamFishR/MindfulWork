package com.app.mindfulwork

import android.graphics.Color as AndroidColor
import android.graphics.PixelFormat
import android.graphics.drawable.ColorDrawable
import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.app.mindfulwork.data.AppUsage
import com.app.mindfulwork.data.BuiltinQuickAction
import com.app.mindfulwork.data.ThemeMode
import com.app.mindfulwork.data.QuickApps
import com.app.mindfulwork.data.ResolvedQuickSlot
import com.app.mindfulwork.launcher.HomeRole
import com.app.mindfulwork.logic.OnboardingPresentation
import com.app.mindfulwork.ui.apps.AllAppsScreen
import com.app.mindfulwork.ui.apps.EditAppListScreen
import com.app.mindfulwork.ui.home.HomeScreen
import com.app.mindfulwork.ui.home.SetHomePrompt
import com.app.mindfulwork.ui.home.WallpaperLayer
import com.app.mindfulwork.ui.motion.LocalReducedMotion
import com.app.mindfulwork.ui.motion.isReducedMotion
import com.app.mindfulwork.ui.onboarding.OnboardingScreen
import com.app.mindfulwork.ui.pause.BreathingPauseScreen
import com.app.mindfulwork.ui.settings.QuickAppsScreen
import com.app.mindfulwork.ui.settings.SettingsScreen
import com.app.mindfulwork.ui.stats.StatsScreen
import com.app.mindfulwork.ui.LocalHazeState
import com.app.mindfulwork.ui.theme.LocalMonochrome
import com.app.mindfulwork.ui.theme.MindfulWorkTheme
import com.app.mindfulwork.ui.theme.ThemeCrossfade
import dev.chrisbanes.haze.rememberHazeState

class MainActivity : ComponentActivity() {
    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        makeWindowTranslucent()
        setContent {
            val state by viewModel.uiState.collectAsStateWithLifecycle()
            val reducedMotion = remember { isReducedMotion(contentResolver) }
            val systemDark = isSystemInDarkTheme()
            val dark = when (state.settings.themeMode) {
                ThemeMode.System -> systemDark
                ThemeMode.Light -> false
                ThemeMode.Dark -> true
            }
            RefreshOnResume(onResume = viewModel::refresh)
            CompositionLocalProvider(LocalReducedMotion provides reducedMotion) {
                ThemeCrossfade(
                    dark = dark,
                    monochrome = state.settings.monochrome
                ) { shownDark, shownMono ->
                    CompositionLocalProvider(LocalMonochrome provides shownMono) {
                        MindfulWorkTheme(
                            themeMode = if (shownDark) ThemeMode.Dark else ThemeMode.Light,
                            monochrome = shownMono,
                            statusBarDark = dark
                        ) {
                            val hazeState = rememberHazeState()
                            CompositionLocalProvider(LocalHazeState provides hazeState) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .graphicsLayer { compositingStrategy = CompositingStrategy.ModulateAlpha }
                                    .saturationMatrix(if (shownMono) 0f else 1f)
                            ) {
                                WallpaperLayer(opacityPercent = state.settings.wallpaperOpacity)
                                MindfulWorkNav(activity = this@MainActivity, viewModel = viewModel, state = state)
                                state.breathing?.let { prompt ->
                                    BreathingPauseScreen(
                                        appLabel = prompt.label,
                                        usedMinutes = prompt.usedMinutes,
                                        limitMinutes = prompt.limitMinutes,
                                        onOpenAnyway = viewModel::openAnyway,
                                        onClose = viewModel::closeBreathing
                                    )
                                }
                                if (state.onboarding == OnboardingPresentation.Full) {
                                    OnboardingScreen(
                                        apps = state.apps,
                                        selectedHomeIds = state.settings.homePackages,
                                        themeMode = state.settings.themeMode,
                                        monochrome = state.settings.monochrome,
                                        onHomeSelection = viewModel::applyOnboardingHome,
                                        onSetLimit = { pkg, minutes -> viewModel.setAppLimit(pkg, minutes) },
                                        onThemeMode = viewModel::setThemeMode,
                                        onMonochrome = viewModel::setMonochrome,
                                        onFinished = viewModel::finishOnboarding
                                    )
                                }
                            }
                            }
                        }
                    }
                }
            }
        }
        clearOpaqueViewBackgrounds()
    }

    private fun makeWindowTranslucent() {
        window.setBackgroundDrawable(ColorDrawable(AndroidColor.TRANSPARENT))
        window.addFlags(WindowManager.LayoutParams.FLAG_SHOW_WALLPAPER)
        val params = window.attributes
        params.format = PixelFormat.TRANSPARENT
        window.attributes = params
    }

    private fun clearOpaqueViewBackgrounds() {
        fun View.clearOpaque() {
            setBackgroundColor(AndroidColor.TRANSPARENT)
            if (this is ViewGroup) {
                clipChildren = false
                clipToPadding = false
                for (i in 0 until childCount) getChildAt(i).clearOpaque()
            }
        }
        window.decorView.clearOpaque()
    }
}

private fun Modifier.saturationMatrix(saturation: Float): Modifier {
    if (saturation >= 0.999f) return this
    val matrix = ColorMatrix().apply { setToSaturation(saturation.coerceIn(0f, 1f)) }
    return drawWithCache {
        val paint = Paint().apply {
            colorFilter = ColorFilter.colorMatrix(matrix)
        }
        onDrawWithContent {
            drawIntoCanvas { canvas ->
                canvas.saveLayer(Rect(0f, 0f, size.width, size.height), paint)
                drawContent()
                canvas.restore()
            }
        }
    }
}

@Composable
private fun RefreshOnResume(onResume: () -> Unit) {
    val owner = LocalLifecycleOwner.current
    DisposableEffect(owner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) onResume()
        }
        owner.lifecycle.addObserver(observer)
        onDispose { owner.lifecycle.removeObserver(observer) }
    }
}

@Composable
private fun MindfulWorkNav(
    activity: ComponentActivity,
    viewModel: MainViewModel,
    state: UiState
) {
    val nav = rememberNavController()
    val route = nav.currentBackStackEntryAsState().value?.destination?.route
    BackHandler(enabled = route == "home") { }
    val openTab: (String) -> Unit = { tab ->
        if (tab == "home") {
            nav.popBackStack("home", inclusive = false)
        } else {
            nav.navigate(tab) {
                popUpTo("home") { inclusive = false }
                launchSingleTop = true
            }
        }
    }
    val homeRoleLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        viewModel.onHomeRoleResult()
    }
    val requestHome = {
        homeRoleLauncher.launch(HomeRole.requestIntent(activity))
    }
    val showOnboarding = state.onboarding == OnboardingPresentation.Full
    if (state.showSetHomePrompt && !state.isDefaultHome && !showOnboarding) {
        SetHomePrompt(
            onSetAsHome = requestHome,
            onLater = viewModel::snoozeHomePrompt
        )
    }
    NavHost(
        navController = nav,
        startDestination = "home",
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer { compositingStrategy = CompositingStrategy.ModulateAlpha }
    ) {
        composable(
            route = "home",
            exitTransition = {
                if (targetState.destination.route == "all_apps") {
                    slideOutHorizontally(animationSpec = tween(280)) { -it }
                } else {
                    fadeOut(animationSpec = tween(180))
                }
            },
            popEnterTransition = {
                if (initialState.destination.route == "all_apps") {
                    slideInHorizontally(animationSpec = tween(280)) { -it }
                } else {
                    fadeIn(animationSpec = tween(180))
                }
            }
        ) {
            HomeScreen(
                quote = state.quote,
                apps = state.homeApps,
                hideIcons = state.settings.hideIcons,
                isPinned = state::isPinned,
                canUninstall = viewModel::canUninstall,
                onLaunch = viewModel::launch,
                onToggleHome = viewModel::toggleHomeApp,
                onTogglePin = viewModel::togglePinnedApp,
                onAppInfo = viewModel::openAppInfo,
                onUninstall = viewModel::uninstall,
                quickSlots = QuickApps.resolve(state.settings.quickAppTokens, state.apps),
                onQuickSlot = { slot ->
                    when (slot) {
                        is ResolvedQuickSlot.AppSlot -> viewModel.launch(slot.app)
                        is ResolvedQuickSlot.BuiltinSlot -> when (slot.action) {
                            BuiltinQuickAction.Dial -> viewModel.launchDialer()
                            BuiltinQuickAction.Camera -> viewModel.launchCamera()
                            BuiltinQuickAction.SystemSettings -> viewModel.launchSystemSettings()
                            BuiltinQuickAction.LauncherSettings -> openTab("settings")
                            BuiltinQuickAction.UsageInsights -> openTab("stats")
                        }
                    }
                },
                onOpenSettings = { openTab("settings") },
                onOpenAllApps = {
                    nav.navigate("all_apps") {
                        launchSingleTop = true
                    }
                },
                onExpandNotifications = viewModel::expandNotifications,
                nudgeText = state.nudgeText,
                nudgeBar = state.nudgeBar,
                streakText = state.streakText,
                screenTime = state.screenTime,
                showQuickSetupHint = state.onboarding == OnboardingPresentation.Hint,
                onTryQuickSetup = viewModel::startQuickSetup,
                onDismissQuickSetup = viewModel::dismissQuickSetupHint,
                onHideHome = viewModel::hideHomeApp,
                onViewUsage = { app ->
                    viewModel.showUsage(app)
                    openTab("stats")
                },
                onSetLimit = viewModel::setAppLimit,
                appLimits = state.settings.appLimitsMinutes,
                undoKey = state.undoHide?.storedId,
                undoLabel = state.undoHide?.label,
                onUndoHide = viewModel::undoHideHome,
                onExpireUndo = viewModel::expireUndoHide
            )
        }
        composable("settings") {
            SettingsScreen(
                settings = state.settings,
                isDefaultHome = state.isDefaultHome,
                onBack = { nav.popBackStack() },
                onEditAppList = { nav.navigate("edit_apps") },
                quickAppsSubtitle = QuickApps.resolve(state.settings.quickAppTokens, state.apps)
                    .joinToString(", ") { it.label },
                onEditQuickApps = { nav.navigate("quick_apps") },
                onHideIcons = viewModel::setHideIcons,
                onMonochrome = viewModel::setMonochrome,
                onWallpaperOpacity = viewModel::setWallpaperOpacity,
                onDailyLimit = viewModel::setDailyLimit,
                onBatchNotifications = viewModel::setBatchNotifications,
                onOpenNotificationAccess = viewModel::openNotificationAccess,
                onSetAsHome = requestHome,
                onThemeMode = viewModel::setThemeMode,
                onOpenHome = { openTab("home") },
                onOpenStats = {
                    viewModel.clearUsageHighlight()
                    openTab("stats")
                },
                onReset = viewModel::resetAll,
                onQuickSetup = viewModel::startQuickSetup
            )
        }
        composable("stats") {
            val highlightPkg = state.usageHighlightPackage
            val highlight = highlightPkg?.let { pkg ->
                state.usage.topApps.firstOrNull { it.packageName == pkg } ?: AppUsage(
                    packageName = pkg,
                    label = state.apps.firstOrNull { it.packageName == pkg }?.label
                        ?: pkg.substringAfterLast('.'),
                    minutes = state.usage.minutesByPackage[pkg] ?: 0,
                    limitMinutes = state.settings.appLimitsMinutes[pkg]
                )
            }
            StatsScreen(
                usage = state.usage,
                onBack = {
                    viewModel.clearUsageHighlight()
                    nav.popBackStack()
                },
                onRequestUsageAccess = viewModel::openUsageAccess,
                onOpenHome = {
                    viewModel.clearUsageHighlight()
                    openTab("home")
                },
                onOpenSettings = { openTab("settings") },
                streakText = state.streakText,
                highlight = highlight
            )
        }
        composable(
            route = "all_apps",
            enterTransition = {
                slideInHorizontally(animationSpec = tween(280)) { it }
            },
            popExitTransition = {
                slideOutHorizontally(animationSpec = tween(280)) { it }
            }
        ) {
            AllAppsScreen(
                apps = state.apps,
                recentApps = state.recent.apps,
                hasUsagePermission = state.recent.hasPermission,
                hideIcons = state.settings.hideIcons,
                wallpaperOpacity = state.settings.wallpaperOpacity,
                isOnHome = state::isOnHome,
                isPinned = state::isPinned,
                canUninstall = viewModel::canUninstall,
                onBack = { nav.popBackStack() },
                onLaunch = viewModel::launch,
                onToggleHome = viewModel::toggleHomeApp,
                onTogglePin = viewModel::togglePinnedApp,
                onAppInfo = viewModel::openAppInfo,
                onUninstall = viewModel::uninstall,
                onRequestUsageAccess = viewModel::openUsageAccess,
                onSetLimit = viewModel::setAppLimit,
                onViewUsage = { app ->
                    viewModel.showUsage(app)
                    openTab("stats")
                },
                appLimits = state.settings.appLimitsMinutes
            )
        }
        composable("quick_apps") {
            QuickAppsScreen(
                apps = state.apps,
                tokens = state.settings.quickAppTokens,
                onBack = { nav.popBackStack() },
                onSetSlot = viewModel::setQuickSlot,
                onReset = viewModel::resetQuickApps
            )
        }
        composable("edit_apps") {
            EditAppListScreen(
                apps = state.apps,
                settings = state.settings,
                onBack = { nav.popBackStack() },
                onToggle = viewModel::toggleHomeApp,
                onMove = viewModel::moveHomeApp,
                onSetLimit = viewModel::setAppLimit
            )
        }
    }
}
