package com.app.mindfulwork.parental

object ChildLockGate {
    @Volatile
    var snapshot: Snapshot = Snapshot()

    data class Snapshot(
        val childActive: Boolean = false,
        val locked: Boolean = false,
        val allowedPackages: Set<String> = emptySet(),
        val blockedPackages: Set<String> = emptySet(),
        val overLimitPackages: Set<String> = emptySet(),
        val selfPackage: String = ""
    )

    fun shouldReturnHome(packageName: String): Boolean {
        val snap = snapshot
        if (!snap.childActive) return false
        if (packageName.isBlank()) return false
        if (packageName == snap.selfPackage) return false
        if (packageName in snap.allowedPackages) return false
        if (packageName.startsWith("com.android.systemui")) return false
        if (packageName == "com.android.phone" || packageName == "com.samsung.android.incallui") return false
        if (snap.locked) return true
        if (packageName in snap.blockedPackages) return true
        if (packageName in snap.overLimitPackages) return true
        return false
    }
}
