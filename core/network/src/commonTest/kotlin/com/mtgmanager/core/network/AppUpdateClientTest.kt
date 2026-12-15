package com.mtgmanager.core.network

import com.mtgmanager.core.model.AppVersionComparator
import io.ktor.client.HttpClient
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class AppUpdateClientTest {
    @Test
    fun `parses version json manifest and compares version codes accurately`() {
        val raw = """
            {
              "versionCode": 18,
              "versionName": "1.4.0",
              "apkUrl": "https://github.com/daniele96v/MTGManager-releases/releases/download/latest-android/MTGManager-debug.apk",
              "msiUrl": "https://github.com/daniele96v/MTGManager-releases/releases/download/latest-android/MTGManager-Windows-x64.msi",
              "releasePageUrl": "https://github.com/daniele96v/MTGManager-releases/releases/tag/latest-android",
              "commit": "abc1234",
              "notes": "Controllo automatico aggiornamenti Android"
            }
        """.trimIndent()

        val manifest = AppUpdateClient(HttpClient()).parseManifest(raw)
        assertEquals(18, manifest.versionCode)
        assertEquals("1.4.0", manifest.versionName)
        assertTrue(AppVersionComparator.isRemoteNewer(17, "1.3.0", manifest))
        assertFalse(AppVersionComparator.isRemoteNewer(18, "1.4.0", manifest))
        assertFalse(AppVersionComparator.isRemoteNewer(19, "1.5.0", manifest))
        assertTrue(AppVersionComparator.isRemoteNewer(0, "1.3.0", manifest))
        assertFalse(AppVersionComparator.isRemoteNewer(0, "1.4.0", manifest))
    }
}
