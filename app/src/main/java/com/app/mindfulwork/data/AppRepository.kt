package com.app.mindfulwork.data

import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.LauncherApps
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.os.Process
import android.os.UserHandle
import android.os.UserManager
import android.provider.Settings
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import java.util.Locale

class AppRepository(private val context: Context) {

    private val launcherApps = context.getSystemService(LauncherApps::class.java)
    private val userManager = context.getSystemService(UserManager::class.java)

    val packageChanges: Flow<Unit> = callbackFlow {
        val callback = object : LauncherApps.Callback() {
            private fun emit() {
                trySend(Unit)
            }

            override fun onPackageAdded(packageName: String, user: UserHandle) = emit()
            override fun onPackageRemoved(packageName: String, user: UserHandle) = emit()
            override fun onPackageChanged(packageName: String, user: UserHandle) = emit()
            override fun onPackagesAvailable(
                packageNames: Array<out String>?,
                user: UserHandle?,
                replacing: Boolean
            ) = emit()

            override fun onPackagesUnavailable(
                packageNames: Array<out String>?,
                user: UserHandle?,
                replacing: Boolean
            ) = emit()
        }
        launcherApps.registerCallback(callback, Handler(Looper.getMainLooper()))
        awaitClose { launcherApps.unregisterCallback(callback) }
    }

    fun launchableApps(): List<InstalledApp> {
        val mySerial = userManager.getSerialNumberForUser(Process.myUserHandle())
        val profiles = runCatching { launcherApps.profiles }.getOrDefault(listOf(Process.myUserHandle()))
        return profiles.flatMap { user ->
            val serial = userManager.getSerialNumberForUser(user)
            val isWork = serial != mySerial
            runCatching { launcherApps.getActivityList(null, user) }.getOrDefault(emptyList())
                .mapNotNull { info ->
                    val packageName = info.applicationInfo?.packageName ?: return@mapNotNull null
                    if (packageName == context.packageName) return@mapNotNull null
                    val baseLabel = info.label?.toString()?.trim().orEmpty()
                    if (baseLabel.isEmpty()) return@mapNotNull null
                    InstalledApp(
                        packageName = packageName,
                        label = if (isWork) "$baseLabel (Work)" else baseLabel,
                        icon = runCatching { info.getBadgedIcon(0) }.getOrNull(),
                        userSerial = serial,
                        isWorkProfile = isWork
                    )
                }
        }.distinctBy { it.id }
            .sortedBy { it.label.lowercase(Locale.getDefault()) }
    }

    fun launch(app: InstalledApp): Boolean {
        val user = userHandle(app) ?: return launchByPackage(app.packageName)
        val activity = runCatching {
            launcherApps.getActivityList(app.packageName, user).firstOrNull()
        }.getOrNull() ?: return launchByPackage(app.packageName)
        return runCatching {
            launcherApps.startMainActivity(activity.componentName, user, null, null)
            true
        }.getOrDefault(false)
    }

    fun launchByPackage(packageName: String): Boolean {
        val launch = context.packageManager.getLaunchIntentForPackage(packageName) ?: return false
        launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return runCatching {
            context.startActivity(launch)
            true
        }.getOrDefault(false)
    }

    fun openAppInfo(app: InstalledApp) {
        val user = userHandle(app)
        val activity = user?.let {
            runCatching { launcherApps.getActivityList(app.packageName, it).firstOrNull() }.getOrNull()
        }
        if (user != null && activity != null) {
            runCatching {
                launcherApps.startAppDetailsActivity(activity.componentName, user, null, null)
            }.onSuccess { return }
        }
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.fromParts("package", app.packageName, null)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }

    fun uninstall(app: InstalledApp) {
        val intent = Intent(Intent.ACTION_DELETE).apply {
            data = Uri.fromParts("package", app.packageName, null)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            userHandle(app)?.let { putExtra(Intent.EXTRA_USER, it) }
        }
        runCatching { context.startActivity(intent) }
    }

    fun canUninstall(app: InstalledApp): Boolean {
        val user = userHandle(app) ?: return true
        val info = runCatching {
            launcherApps.getApplicationInfo(app.packageName, 0, user)
        }.getOrNull() ?: return true
        return info.flags and ApplicationInfo.FLAG_SYSTEM == 0
    }

    fun seedHomePackages(apps: List<InstalledApp>): List<String> {
        val remaining = apps.filter { !it.isWorkProfile }.toMutableList()
        val picked = mutableListOf<String>()
        for (keyword in DEFAULT_HOME_KEYWORDS) {
            val match = remaining.firstOrNull { app ->
                val label = app.label.lowercase(Locale.getDefault())
                val pkg = app.packageName.lowercase(Locale.getDefault())
                keyword.labels.any { label.contains(it) } || keyword.packages.any { pkg.contains(it) }
            } ?: continue
            picked += match.id
            remaining.removeAll { it.packageName == match.packageName }
            if (picked.size >= 6) break
        }
        if (picked.size < 4) {
            picked += remaining.take(6 - picked.size).map { it.id }
        }
        return picked.distinct()
    }

    private fun userHandle(app: InstalledApp): UserHandle? =
        userManager.getUserForSerialNumber(app.userSerial) ?: Process.myUserHandle()

    private data class Keyword(val labels: List<String>, val packages: List<String>)

    companion object {
        private val DEFAULT_HOME_KEYWORDS = listOf(
            Keyword(listOf("messages", "messaging", "sms"), listOf("messaging", "mms", "sms")),
            Keyword(listOf("phone", "dialer", "call"), listOf("dialer", "contacts")),
            Keyword(listOf("chrome", "browser", "firefox", "edge"), listOf("browser", "chrome", "firefox")),
            Keyword(listOf("calendar"), listOf("calendar")),
            Keyword(listOf("camera"), listOf("camera")),
            Keyword(listOf("notes", "keep", "notepad"), listOf("keep", "notes", "notepad"))
        )
    }
}
