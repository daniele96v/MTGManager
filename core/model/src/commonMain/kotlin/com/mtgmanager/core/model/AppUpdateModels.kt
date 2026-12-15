package com.mtgmanager.core.model

import kotlinx.serialization.Serializable

@Serializable
data class RemoteAppVersionManifest(
    val versionCode: Int,
    val versionName: String,
    val apkUrl: String,
    val msiUrl: String? = null,
    val releasePageUrl: String = DEFAULT_RELEASE_PAGE_URL,
    val commit: String? = null,
    val notes: String? = null,
) {
    companion object {
        const val DEFAULT_MANIFEST_URL =
            "https://github.com/daniele96v/MTGManager-releases/releases/download/latest-android/version.json"
        const val DEFAULT_RELEASE_PAGE_URL =
            "https://github.com/daniele96v/MTGManager-releases/releases/tag/latest-android"
    }
}

data class AppUpdateUiState(
    val currentVersionCode: Int = 0,
    val currentVersionName: String = "",
    val isChecking: Boolean = false,
    val availableUpdate: RemoteAppVersionManifest? = null,
    val isDialogVisible: Boolean = false,
    val isDownloading: Boolean = false,
    val downloadProgress: Float? = null,
    val statusMessage: String? = null,
    val errorMessage: String? = null,
)

object AppVersionComparator {
    fun isRemoteNewer(
        currentVersionCode: Int,
        currentVersionName: String,
        remote: RemoteAppVersionManifest,
    ): Boolean {
        if (currentVersionCode > 0 && remote.versionCode > 0) {
            return remote.versionCode > currentVersionCode
        }
        return compareSemver(remote.versionName, currentVersionName) > 0
    }

    fun compareSemver(a: String, b: String): Int {
        val pa = parseParts(a)
        val pb = parseParts(b)
        val maxLen = maxOf(pa.size, pb.size)
        for (i in 0 until maxLen) {
            val va = pa.getOrElse(i) { 0 }
            val vb = pb.getOrElse(i) { 0 }
            if (va != vb) return va.compareTo(vb)
        }
        return 0
    }

    private fun parseParts(version: String): List<Int> =
        version.trim()
            .removePrefix("v")
            .substringBefore('-')
            .split('.')
            .map { it.filter(Char::isDigit).toIntOrNull() ?: 0 }
}
