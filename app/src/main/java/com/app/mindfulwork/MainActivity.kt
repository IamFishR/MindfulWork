package com.app.mindfulwork

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.app.mindfulwork.launcher.HomeRole
import com.app.mindfulwork.ui.apps.AllAppsScreen
import com.app.mindfulwork.ui.apps.EditAppListScreen
import com.app.mindfulwork.ui.home.HomeScreen
import com.app.mindfulwork.ui.home.SetHomePrompt
import com.app.mindfulwork.ui.settings.SettingsScreen
import com.app.mindfulwork.ui.stats.StatsScreen
import com.app.mindfulwork.ui.theme.MindfulWorkTheme

class MainActivity : ComponentActivity() {
    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent {
            val state by viewModel.uiState.collectAsStateWithLifecycle()
            RefreshOnResume(onResume = viewModel::refresh)
            MindfulWorkTheme(
                themeMode = state.settings.themeMode,
                monochrome = state.settings.monochrome
            ) {
                Surface(
                    modifier = Modifier
                        .fillMaxSize()
                        .monochrome(state.settings.monochrome),
                    color = Color.Transparent
                ) {
                    MindfulWorkNav(activity = this@MainActivity, viewModel = viewModel, state = state)
                }
            }
        }
    }
}

private fun Modifier.monochrome(enabled: Boolean): Modifier {
    if (!enabled) return this
    val matrix = ColorMatrix().apply { setToSaturation(0f) }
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
    if (state.showSetHomePrompt && !state.isDefaultHome) {
        SetHomePrompt(
            onSetAsHome = requestHome,
            onLater = viewModel::snoozeHomePrompt
        )
    }
    NavHost(navController = nav, startDestination = "home") {
        composable("home") {
            HomeScreen(
                quote = state.quote,
                apps = state.homeApps,
                hideIcons = state.settings.hideIcons,
                canUninstall = viewModel::canUninstall,
                onLaunch = viewModel::launch,
                onToggleHome = viewModel::toggleHomeApp,
                onAppInfo = viewModel::openAppInfo,
                onUninstall = viewModel::uninstall,
                onOpenSettings = { openTab("settings") },
                onOpenStats = { openTab("stats") },
                onOpenAllApps = { nav.navigate("all_apps") },
                onExpandNotifications = viewModel::expandNotifications
            )
        }
        composable("settings") {
            SettingsScreen(
                settings = state.settings,
                isDefaultHome = state.isDefaultHome,
                onBack = { nav.popBackStack() },
                onEditAppList = { nav.navigate("edit_apps") },
                onHideIcons = viewModel::setHideIcons,
                onMonochrome = viewModel::setMonochrome,
                onDailyLimit = viewModel::setDailyLimit,
                onBatchNotifications = viewModel::setBatchNotifications,
                onOpenNotificationAccess = viewModel::openNotificationAccess,
                onSetAsHome = requestHome,
                onThemeMode = viewModel::setThemeMode,
                onOpenHome = { openTab("home") },
                onOpenStats = { openTab("stats") },
                onReset = viewModel::resetAll
            )
        }
        composable("stats") {
            StatsScreen(
                usage = state.usage,
                onBack = { nav.popBackStack() },
                onRequestUsageAccess = viewModel::openUsageAccess,
                onOpenHome = { openTab("home") },
                onOpenSettings = { openTab("settings") }
            )
        }
        composable("all_apps") {
            AllAppsScreen(
                apps = state.apps,
                hideIcons = state.settings.hideIcons,
                isOnHome = state::isOnHome,
                canUninstall = viewModel::canUninstall,
                onBack = { nav.popBackStack() },
                onLaunch = viewModel::launch,
                onToggleHome = viewModel::toggleHomeApp,
                onAppInfo = viewModel::openAppInfo,
                onUninstall = viewModel::uninstall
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
