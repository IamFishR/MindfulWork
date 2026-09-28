package com.app.mindfulwork.data

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ApplicationInfo
import android.content.pm.LauncherActivityInfo
import android.content.pm.LauncherApps
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.Process
import android.os.UserHandle
import android.os.UserManager
import android.provider.MediaStore
import android.provider.Settings
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Locale
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger

class AppRepository(private val context: Context) {

    private val launcherApps = context.getSystemService(LauncherApps::class.java)
    private val userManager = context.getSystemService(UserManager::class.java)
    private val packageManager = context.packageManager
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val watching = AtomicBoolean(false)
    private val reloadGeneration = AtomicInteger(0)

    private val _apps = MutableStateFlow<List<InstalledApp>>(emptyList())
    val apps: StateFlow<List<InstalledApp>> = _apps.asStateFlow()

    private val launcherCallback = object : LauncherApps.Callback() {
        override fun onPackageAdded(packageName: String, user: UserHandle) {
            mergePackageAsync(packageName, user)
            requestReload(retry = true)
        }

        override fun onPackageRemoved(packageName: String, user: UserHandle) {
            dropPackage(packageName, user)
            requestReload(retry = true)
        }

        override fun onPackageChanged(packageName: String, user: UserHandle) {
            mergePackageAsync(packageName, user)
            requestReload(retry = true)
        }

        override fun onPackagesAvailable(
            packageNames: Array<out String>?,
            user: UserHandle?,
            replacing: Boolean
        ) {
            if (user != null) {
                packageNames?.forEach { mergePackageAsync(it, user) }
            }
            requestReload(retry = true)
        }

        override fun onPackagesUnavailable(
            packageNames: Array<out String>?,
            user: UserHandle?,
            replacing: Boolean
        ) {
            if (!replacing && user != null) {
                packageNames?.forEach { dropPackage(it, user) }
            }
            requestReload(retry = true)
        }

        override fun onPackagesSuspended(packageNames: Array<out String>?, user: UserHandle?) {
            requestReload(retry = true)
        }

        override fun onPackagesUnsuspended(packageNames: Array<out String>?, user: UserHandle?) {
            if (user != null) {
                packageNames?.forEach { mergePackageAsync(it, user) }
            }
            requestReload(retry = true)
        }

        override fun onPackageLoadingProgressChanged(
            packageName: String,
            user: UserHandle,
            progress: Float
        ) {
            if (progress >= 1f) {
                mergePackageAsync(packageName, user)
                requestReload(retry = true)
            }
        }
    }

    private val packageReceiver = object : BroadcastReceiver() {
        override fun onReceive(ctx: Context?, intent: Intent?) {
            val action = intent?.action ?: return
            val replacing = intent.getBooleanExtra(Intent.EXTRA_REPLACING, false)
            val pkg = intent.data?.schemeSpecificPart
            val user = userFromIntent(intent)
            when (action) {
                Intent.ACTION_PACKAGE_REMOVED,
                Intent.ACTION_PACKAGE_FULLY_REMOVED -> {
                    if (!replacing && !pkg.isNullOrEmpty()) {
                        dropPackage(pkg, user)
                    }
                    requestReload(retry = true)
                }
                Intent.ACTION_PACKAGE_ADDED -> {
                    if (!replacing && !pkg.isNullOrEmpty()) {
                        mergePackageAsync(pkg, user ?: Process.myUserHandle())
                    }
                    requestReload(retry = true)
                }
                else -> requestReload(retry = true)
            }
        }
    }

    fun startWatching() {
        if (!watching.compareAndSet(false, true)) return
        launcherApps.registerCallback(launcherCallback, Handler(Looper.getMainLooper()))
        val packageFilter = IntentFilter().apply {
            addAction(Intent.ACTION_PACKAGE_ADDED)
            addAction(Intent.ACTION_PACKAGE_REMOVED)
            addAction(Intent.ACTION_PACKAGE_CHANGED)
            addAction(Intent.ACTION_PACKAGE_REPLACED)
            addAction(Intent.ACTION_PACKAGE_FULLY_REMOVED)
            addDataScheme("package")
        }
        ContextCompat.registerReceiver(
            context,
            packageReceiver,
            packageFilter,
            ContextCompat.RECEIVER_NOT_EXPORTED
        )
        requestReload(retry = true)
    }

    fun requestReload(retry: Boolean = false) {
        val gen = if (retry) reloadGeneration.incrementAndGet() else reloadGeneration.get()
        scope.launch {
            publishScan()
            if (!retry) return@launch
            for (wait in RETRY_DELAYS_MS) {
                delay(wait)
                if (gen != reloadGeneration.get()) return@launch
                publishScan()
            }
        }
    }

    fun launchableApps(): List<InstalledApp> = scanLaunchableApps()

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

    fun launchDialer(): Boolean = launchIntent(Intent(Intent.ACTION_DIAL))

    fun launchSystemSettings(): Boolean = launchIntent(Intent(Settings.ACTION_SETTINGS))

    fun launchCamera(): Boolean =
        launchIntent(Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA))

    fun resolveDialerPackage(): String? = resolvePackage(Intent(Intent.ACTION_DIAL))

    fun resolveCameraPackage(): String? =
        resolvePackage(Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA))

    fun resolveSystemSettingsPackage(): String? = resolvePackage(Intent(Settings.ACTION_SETTINGS))

    private fun launchIntent(intent: Intent): Boolean {
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (!canResolve(intent)) return false
        return runCatching {
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }

    private fun canResolve(intent: Intent): Boolean = resolvePackage(intent) != null

    private fun resolvePackage(intent: Intent): String? {
        val info = runCatching {
            if (Build.VERSION.SDK_INT >= 33) {
                packageManager.resolveActivity(
                    intent,
                    PackageManager.ResolveInfoFlags.of(PackageManager.MATCH_DEFAULT_ONLY.toLong())
                )
            } else {
                @Suppress("DEPRECATION")
                packageManager.resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY)
            }
        }.getOrNull()
        return info?.activityInfo?.packageName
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

    private fun publishScan() {
        _apps.value = scanLaunchableApps()
    }

    private fun scanLaunchableApps(): List<InstalledApp> {
        val myHandle = Process.myUserHandle()
        val mySerial = userManager.getSerialNumberForUser(myHandle)
        val profiles = runCatching { launcherApps.profiles }.getOrDefault(listOf(myHandle))
        val fromLauncher = profiles.flatMap { user ->
            val serial = userManager.getSerialNumberForUser(user)
            val isWork = serial != mySerial
            runCatching { launcherApps.getActivityList(null, user) }.getOrDefault(emptyList())
                .mapNotNull { info -> toInstalledApp(info, serial, isWork) }
        }
        val fromPm = queryLauncherActivities(packageName = null, userSerial = mySerial)
        return (fromLauncher + fromPm)
            .distinctBy { it.id }
            .sortedBy { it.label.lowercase(Locale.getDefault()) }
    }

    private fun mergePackageAsync(packageName: String, user: UserHandle) {
        scope.launch {
            val added = appsForPackage(packageName, user)
            if (added.isEmpty()) return@launch
            _apps.update { current ->
                val ids = added.map { it.id }.toSet()
                (current.filterNot { it.id in ids } + added)
                    .sortedBy { it.label.lowercase(Locale.getDefault()) }
            }
        }
    }

    private fun dropPackage(packageName: String, user: UserHandle?) {
        val serial = user?.let { userManager.getSerialNumberForUser(it) }
        _apps.update { current ->
            current.filterNot { app ->
                app.packageName == packageName && (serial == null || app.userSerial == serial)
            }
        }
    }

    private fun appsForPackage(packageName: String, user: UserHandle): List<InstalledApp> {
        val mySerial = userManager.getSerialNumberForUser(Process.myUserHandle())
        val serial = userManager.getSerialNumberForUser(user)
        val isWork = serial != mySerial
        val fromLauncher = runCatching { launcherApps.getActivityList(packageName, user) }
            .getOrDefault(emptyList())
            .mapNotNull { info -> toInstalledApp(info, serial, isWork) }
        val fromPm = if (!isWork) queryLauncherActivities(packageName, mySerial) else emptyList()
        return (fromLauncher + fromPm).distinctBy { it.id }
    }

    private fun toInstalledApp(
        info: LauncherActivityInfo,
        serial: Long,
        isWork: Boolean
    ): InstalledApp? {
        val packageName = info.applicationInfo?.packageName ?: return null
        if (packageName == context.packageName) return null
        val baseLabel = info.label?.toString()?.trim().orEmpty()
        if (baseLabel.isEmpty()) return null
        return InstalledApp(
            packageName = packageName,
            label = if (isWork) "$baseLabel (Work)" else baseLabel,
            icon = runCatching { info.getBadgedIcon(0) }.getOrNull(),
            userSerial = serial,
            isWorkProfile = isWork
        )
    }

    private fun queryLauncherActivities(packageName: String?, userSerial: Long): List<InstalledApp> {
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        if (!packageName.isNullOrEmpty()) intent.setPackage(packageName)
        val resolved = runCatching {
            if (Build.VERSION.SDK_INT >= 33) {
                packageManager.queryIntentActivities(
                    intent,
                    PackageManager.ResolveInfoFlags.of(0)
                )
            } else {
                @Suppress("DEPRECATION")
                packageManager.queryIntentActivities(intent, 0)
            }
        }.getOrDefault(emptyList())
        return resolved.mapNotNull { ri ->
            val info = ri.activityInfo ?: return@mapNotNull null
            val pkg = info.packageName ?: return@mapNotNull null
            if (pkg == context.packageName) return@mapNotNull null
            val label = ri.loadLabel(packageManager)?.toString()?.trim().orEmpty()
            if (label.isEmpty()) return@mapNotNull null
            InstalledApp(
                packageName = pkg,
                label = label,
                icon = runCatching { ri.loadIcon(packageManager) }.getOrNull(),
                userSerial = userSerial,
                isWorkProfile = false
            )
        }
    }

    private fun userFromIntent(intent: Intent): UserHandle? {
        val uid = intent.getIntExtra(Intent.EXTRA_UID, -1)
        return if (uid >= 0) UserHandle.getUserHandleForUid(uid) else null
    }

    private fun userHandle(app: InstalledApp): UserHandle? =
        userManager.getUserForSerialNumber(app.userSerial) ?: Process.myUserHandle()

    private data class Keyword(val labels: List<String>, val packages: List<String>)

    companion object {
        private val RETRY_DELAYS_MS = longArrayOf(400L, 1_500L, 3_000L)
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
