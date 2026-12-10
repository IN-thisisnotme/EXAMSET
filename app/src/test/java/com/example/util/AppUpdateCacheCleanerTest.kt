package com.example.util

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.ExamSetPreferences
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AppUpdateCacheCleanerTest {

    @Test
    fun decacheIfUpdated_clearsCacheAndCodeCacheOnSignatureChange_preservesFilesAndPrefs() {
        val context: Context = ApplicationProvider.getApplicationContext()
        val prefs = ExamSetPreferences(context)
        prefs.setDailyGoalMinutes(75)

        val staleCacheFile = File(context.cacheDir, "temp_render_123.pdf").apply {
            parentFile?.mkdirs()
            writeText("stale-pdf")
        }
        val staleCodeCacheFile = File(context.codeCacheDir, "shader_cache.bin").apply {
            parentFile?.mkdirs()
            writeText("stale-code")
        }
        val userVaultFile = File(context.filesDir, "user_vault.json").apply {
            parentFile?.mkdirs()
            writeText("keep-me")
        }

        // First install or update clears caches and records signature
        val clearedOnFirst = AppUpdateCacheCleaner.decacheIfUpdated(context, signatureOverride = "10:1000")
        assertTrue(clearedOnFirst)
        assertFalse(staleCacheFile.exists())
        assertFalse(staleCodeCacheFile.exists())
        assertTrue(userVaultFile.exists())
        assertEquals(75, prefs.getDailyGoalMinutes())
        assertEquals("10:1000", prefs.getLastInstallSignature())

        // Recreate runtime cache file; subsequent launch with same signature keeps it
        val activeCacheFile = File(context.cacheDir, "active_export.zip").apply { writeText("active") }
        val clearedOnRepeat = AppUpdateCacheCleaner.decacheIfUpdated(context, signatureOverride = "10:1000")
        assertFalse(clearedOnRepeat)
        assertTrue(activeCacheFile.exists())

        // Reinstall with same versionCode but newer lastUpdateTime clears caches again
        val clearedOnReinstall = AppUpdateCacheCleaner.decacheIfUpdated(context, signatureOverride = "10:2000")
        assertTrue(clearedOnReinstall)
        assertFalse(activeCacheFile.exists())
        assertTrue(userVaultFile.exists())
        assertEquals(75, prefs.getDailyGoalMinutes())
        assertEquals("10:2000", prefs.getLastInstallSignature())
    }
}
