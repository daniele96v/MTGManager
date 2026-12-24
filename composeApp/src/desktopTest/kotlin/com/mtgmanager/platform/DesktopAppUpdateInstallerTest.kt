package com.mtgmanager.platform

import kotlin.test.Test
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

class DesktopAppUpdateInstallerTest {
    @Test
    fun readsGeneratedVersionFromBuildResources() {
        val installer = DesktopAppUpdateInstaller()
        assertTrue(installer.currentVersionCode >= 52, "Expected versionCode >= 52, got ${installer.currentVersionCode}")
        assertNotEquals("0.0.0", installer.currentVersionName)
        assertTrue(
            Regex("""^\d+\.\d+\.\d+""").containsMatchIn(installer.currentVersionName),
            "Unexpected versionName: ${installer.currentVersionName}",
        )
    }
}
