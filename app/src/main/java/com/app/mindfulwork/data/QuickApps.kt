package com.app.mindfulwork.data

import java.util.Locale

enum class BuiltinQuickAction(val token: String, val label: String) {
    Dial("dial", "Phone"),
    Camera("camera", "Camera"),
    SystemSettings("system_settings", "System Settings"),
    LauncherSettings("launcher_settings", "Settings"),
    UsageInsights("usage", "Usage Insights");

    companion object {
        fun fromToken(token: String): BuiltinQuickAction? =
            entries.firstOrNull { it.token == token }
    }
}

sealed class ResolvedQuickSlot {
    abstract val label: String

    data class AppSlot(
        val app: InstalledApp,
        val roleIcon: BuiltinQuickAction? = null
    ) : ResolvedQuickSlot() {
        override val label: String get() = app.label
    }

    data class BuiltinSlot(val action: BuiltinQuickAction) : ResolvedQuickSlot() {
        override val label: String get() = action.label
    }
}

object QuickApps {
    const val SLOT_COUNT = 3

    private const val APP_PREFIX = "app:"
    private const val BUILTIN_PREFIX = "builtin:"

    fun appToken(app: InstalledApp): String = APP_PREFIX + app.id

    fun builtinToken(action: BuiltinQuickAction): String = BUILTIN_PREFIX + action.token

    fun parseStored(raw: String?): List<String?>? {
        if (raw == null) return null
        val parts = raw.split('\n')
        return List(SLOT_COUNT) { index ->
            parts.getOrNull(index)?.trim()?.ifEmpty { null }
        }
    }

    fun encode(tokens: List<String?>): String? {
        val padded = List(SLOT_COUNT) { index ->
            tokens.getOrNull(index)?.trim()?.ifEmpty { null }
        }
        if (padded.all { it == null }) return null
        return padded.joinToString("\n") { it.orEmpty() }
    }

    fun isAppToken(token: String): Boolean = token.startsWith(APP_PREFIX)

    fun matchesApp(token: String, app: InstalledApp): Boolean {
        if (!isAppToken(token)) return false
        val id = token.removePrefix(APP_PREFIX)
        return app.id == id || app.matchesStored(id)
    }

    fun resolve(stored: List<String?>?, apps: List<InstalledApp>): List<ResolvedQuickSlot> =
        List(SLOT_COUNT) { index ->
            resolveToken(stored?.getOrNull(index), apps) ?: defaultSlot(index, apps)
        }

    fun resolveToken(token: String?, apps: List<InstalledApp>): ResolvedQuickSlot? {
        if (token.isNullOrBlank()) return null
        if (token.startsWith(BUILTIN_PREFIX)) {
            val action = BuiltinQuickAction.fromToken(token.removePrefix(BUILTIN_PREFIX))
                ?: return null
            return ResolvedQuickSlot.BuiltinSlot(action)
        }
        if (token.startsWith(APP_PREFIX)) {
            val id = token.removePrefix(APP_PREFIX)
            val app = apps.firstOrNull { it.id == id || it.matchesStored(id) } ?: return null
            return ResolvedQuickSlot.AppSlot(app)
        }
        return null
    }

    fun defaultSlot(index: Int, apps: List<InstalledApp>): ResolvedQuickSlot {
        val personal = apps.filter { !it.isWorkProfile }
        return when (index) {
            0 -> findPhone(personal)?.let {
                ResolvedQuickSlot.AppSlot(it, roleIcon = BuiltinQuickAction.Dial)
            } ?: ResolvedQuickSlot.BuiltinSlot(BuiltinQuickAction.Dial)
            1 -> ResolvedQuickSlot.BuiltinSlot(BuiltinQuickAction.LauncherSettings)
            else -> findCamera(personal)?.let {
                ResolvedQuickSlot.AppSlot(it, roleIcon = BuiltinQuickAction.Camera)
            } ?: ResolvedQuickSlot.BuiltinSlot(BuiltinQuickAction.Camera)
        }
    }

    private fun findPhone(apps: List<InstalledApp>): InstalledApp? = bestMatch(
        apps,
        exactPackages = listOf(
            "com.google.android.dialer",
            "com.android.dialer",
            "com.samsung.android.dialer",
            "com.android.phone"
        ),
        packageParts = listOf("dialer"),
        labels = listOf("phone", "dialer")
    )

    private fun findCamera(apps: List<InstalledApp>): InstalledApp? = bestMatch(
        apps,
        exactPackages = listOf(
            "com.google.android.GoogleCamera",
            "com.android.camera",
            "com.android.camera2",
            "com.sec.android.app.camera",
            "com.huawei.camera",
            "com.oppo.camera",
            "com.oneplus.camera",
            "org.codeaurora.snapcam"
        ),
        packageParts = listOf("camera", "camera2"),
        labels = listOf("camera")
    )

    private fun bestMatch(
        apps: List<InstalledApp>,
        exactPackages: List<String>,
        packageParts: List<String>,
        labels: List<String>
    ): InstalledApp? {
        var best: InstalledApp? = null
        var bestScore = 0
        for (app in apps) {
            val score = score(app, exactPackages, packageParts, labels)
            if (score > bestScore) {
                bestScore = score
                best = app
            }
        }
        return best
    }

    private fun score(
        app: InstalledApp,
        exactPackages: List<String>,
        packageParts: List<String>,
        labels: List<String>
    ): Int {
        val pkg = app.packageName.lowercase(Locale.getDefault())
        val label = app.label.lowercase(Locale.getDefault())
        if (exactPackages.any { it.equals(app.packageName, ignoreCase = true) }) return 100
        if (labels.any { label == it }) return 70
        val segments = pkg.split('.', '_', '-')
        if (packageParts.any { it in segments }) return 65
        val words = label.split(' ', '-', '_')
        if (labels.any { word -> words.any { it == word } }) return 60
        return 0
    }
}
