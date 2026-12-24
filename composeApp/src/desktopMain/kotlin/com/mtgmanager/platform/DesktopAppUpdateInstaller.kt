package com.mtgmanager.platform

import com.mtgmanager.core.model.tr
import java.awt.Desktop
import java.net.URI
import java.util.Properties

class DesktopAppUpdateInstaller(
    override val currentVersionCode: Int = CURRENT_VERSION_CODE,
    override val currentVersionName: String = CURRENT_VERSION_NAME,
) : AppUpdateInstaller {
    override val autoCheckOnStartup: Boolean = false
    override val supportsInAppInstall: Boolean = false

    override suspend fun downloadAndInstallApk(
        apkUrl: String,
        expectedVersionCode: Int,
        onProgress: (Float?) -> Unit,
    ): Result<AppInstallLaunchResult> = Result.failure(
        UnsupportedOperationException(
            tr(
                "Usa il browser per scaricare l'installer Windows (.msi).",
                "Use your browser to download the Windows installer (.msi).",
            ),
        ),
    )

    override fun openDownloadUrl(url: String): Boolean = runCatching {
        if (Desktop.isDesktopSupported()) {
            Desktop.getDesktop().browse(URI(url))
            true
        } else {
            false
        }
    }.getOrDefault(false)

    companion object {
        private val versionProps: Properties by lazy {
            Properties().apply {
                DesktopAppUpdateInstaller::class.java
                    .getResourceAsStream("/mtgmanager-version.properties")
                    ?.use { load(it) }
            }
        }

        val CURRENT_VERSION_CODE: Int
            get() = versionProps.getProperty("versionCode")?.trim()?.toIntOrNull() ?: 0

        val CURRENT_VERSION_NAME: String
            get() = versionProps.getProperty("versionName")?.trim()?.takeIf { it.isNotEmpty() }
                ?: System.getProperty("jpackage.app-version")?.trim()?.takeIf { it.isNotEmpty() }
                ?: "0.0.0"
    }
}
