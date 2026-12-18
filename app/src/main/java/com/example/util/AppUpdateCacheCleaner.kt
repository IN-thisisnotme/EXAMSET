package com.example.util

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import com.example.data.ExamSetPreferences
import java.io.File

/**
 * Clears transient Android runtime caches (`cacheDir` and `codeCacheDir`) whenever
 * the installed APK version or `lastUpdateTime` changes (including same-version reinstalls).
 * User study data (Room database, `filesDir`, `SharedPreferences`, and vault files) is never touched.
 */
object AppUpdateCacheCleaner {

    fun resolveInstallSignature(context: Context): String {
        return runCatching {
            val pm = context.packageManager
            val info = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getPackageInfo(context.packageName, PackageManager.PackageInfoFlags.of(0))
            } else {
                @Suppress("DEPRECATION")
                pm.getPackageInfo(context.packageName, 0)
            }
            val versionCode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                info.longVersionCode
            } else {
                @Suppress("DEPRECATION")
                info.versionCode.toLong()
            }
            "${versionCode}:${info.lastUpdateTime}"
        }.getOrDefault("unknown")
    }

    fun decacheIfUpdated(
        context: Context,
        signatureOverride: String? = null
    ): Boolean {
        val currentSignature = signatureOverride?.takeIf { it.isNotBlank() }
            ?: resolveInstallSignature(context)
        val prefs = ExamSetPreferences(context)
        val previousSignature = prefs.getLastInstallSignature()
        if (previousSignature == currentSignature) {
            return false
        }

        clearDirectoryChildrenSafely(context.cacheDir)
        clearDirectoryChildrenSafely(context.codeCacheDir)
        prefs.setLastInstallSignature(currentSignature)
        return true
    }

    internal fun clearDirectoryChildrenSafely(dir: File?) {
        if (dir == null || !dir.exists() || !dir.isDirectory) return
        val children = runCatching { dir.listFiles() }.getOrNull() ?: return
        for (child in children) {
            runCatching {
                child.deleteRecursively()
            }
        }
    }
}
