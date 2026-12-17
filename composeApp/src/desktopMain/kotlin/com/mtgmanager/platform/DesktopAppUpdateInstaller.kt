package com.mtgmanager.platform

import com.mtgmanager.core.model.tr
import java.awt.Desktop
import java.net.URI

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
        const val CURRENT_VERSION_CODE = 43
        const val CURRENT_VERSION_NAME = "1.20.0"
    }
}
