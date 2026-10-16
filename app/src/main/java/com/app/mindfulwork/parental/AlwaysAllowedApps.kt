package com.app.mindfulwork.parental

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.MediaStore

object AlwaysAllowedApps {
    fun packages(context: Context, extra: List<String>): Set<String> {
        val pm = context.packageManager
        val found = mutableSetOf<String>()
        found += extra
        resolve(pm, Intent(Intent.ACTION_DIAL))?.let { found += it }
        resolve(pm, Intent("android.intent.action.CALL_EMERGENCY"))?.let { found += it }
        resolve(pm, Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA))?.let { found += it }
        resolve(pm, Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:")))?.let { found += it }
        return found
    }

    fun isAllowed(context: Context, packageName: String, extra: List<String>): Boolean {
        if (packageName in extra) return true
        return packageName in packages(context, extra)
    }

    private fun resolve(pm: android.content.pm.PackageManager, intent: Intent): String? =
        intent.resolveActivity(pm)?.packageName
}
