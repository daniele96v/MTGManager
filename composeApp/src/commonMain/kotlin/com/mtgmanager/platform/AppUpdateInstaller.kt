package com.mtgmanager.platform

sealed interface AppInstallLaunchResult {
    data object InstallerOpened : AppInstallLaunchResult
    data object NeedsInstallPermission : AppInstallLaunchResult
}

interface AppUpdateInstaller {
    val currentVersionCode: Int
    val currentVersionName: String
    val autoCheckOnStartup: Boolean
    val supportsInAppInstall: Boolean

    suspend fun downloadAndInstallApk(
        apkUrl: String,
        expectedVersionCode: Int,
        onProgress: (Float?) -> Unit,
    ): Result<AppInstallLaunchResult>

    fun openDownloadUrl(url: String): Boolean
}
