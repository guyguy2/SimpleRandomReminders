package com.happypuppy.simplerandomreminders.util

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build

/**
 * Dynamic version formatter reading the installed PackageInfo on API 33+ and API 31-32.
 * Always produces "X.Y.Z (code)" so Settings and About stay in sync with Play Console builds.
 */
object AppVersionInfo {
    fun getFullVersionInfo(context: Context): String {
        return try {
            val packageInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.packageManager.getPackageInfo(
                    context.packageName,
                    PackageManager.PackageInfoFlags.of(0L),
                )
            } else {
                @Suppress("DEPRECATION")
                context.packageManager.getPackageInfo(context.packageName, 0)
            }
            val versionName = packageInfo.versionName ?: "1.0.0"
            val versionCode = packageInfo.longVersionCode
            "$versionName ($versionCode)"
        } catch (_: Exception) {
            "1.0.0 (1)"
        }
    }
}
