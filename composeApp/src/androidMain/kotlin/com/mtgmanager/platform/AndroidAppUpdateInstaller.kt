package com.mtgmanager.platform

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import com.mtgmanager.core.model.tr
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream

class AndroidAppUpdateInstaller(
    private val context: Context,
    private val okHttpClient: OkHttpClient,
) : AppUpdateInstaller {

    private val packageInfo by lazy {
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.packageManager.getPackageInfo(
                    context.packageName,
                    PackageManager.PackageInfoFlags.of(0),
                )
            } else {
                @Suppress("DEPRECATION")
                context.packageManager.getPackageInfo(context.packageName, 0)
            }
        }.getOrNull()
    }

    override val currentVersionCode: Int
        get() = packageInfo?.let { info ->
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                info.longVersionCode.toInt()
            } else {
                @Suppress("DEPRECATION")
                info.versionCode
            }
        } ?: 0

    override val currentVersionName: String
        get() = packageInfo?.versionName ?: "1.4.0"

    override val autoCheckOnStartup: Boolean = true
    override val supportsInAppInstall: Boolean = true

    override suspend fun downloadAndInstallApk(
        apkUrl: String,
        expectedVersionCode: Int,
        onProgress: (Float?) -> Unit,
    ): Result<AppInstallLaunchResult> = withContext(Dispatchers.IO) {
        runCatching {
            val updatesDir = File(context.cacheDir, "updates").apply { mkdirs() }
            val targetApk = File(updatesDir, "MTGManager-v$expectedVersionCode.apk")

            // Clean up any older cached APKs
            updatesDir.listFiles()?.forEach { file ->
                if (file.name != targetApk.name && file.name.endsWith(".apk")) {
                    file.delete()
                }
            }

            if (!targetApk.exists() || targetApk.length() < 1024L * 1024L) {
                val partFile = File(updatesDir, "MTGManager-v$expectedVersionCode.apk.part")
                val request = Request.Builder()
                    .url(apkUrl)
                    .header("User-Agent", "MTGManager-Android/$currentVersionName")
                    .build()

                okHttpClient.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) {
                        error(tr("Errore download APK (HTTP ${response.code})", "APK download error (HTTP ${response.code})"))
                    }
                    val body = response.body ?: error(
                        tr("Risposta vuota durante il download dell'APK", "Empty response while downloading APK"),
                    )
                    val totalBytes = body.contentLength()
                    onProgress(if (totalBytes > 0L) 0f else null)

                    body.byteStream().use { input ->
                        FileOutputStream(partFile).use { output ->
                            val buffer = ByteArray(16 * 1024)
                            var downloaded = 0L
                            var lastReportedPercent = -1
                            while (true) {
                                val read = input.read(buffer)
                                if (read <= 0) break
                                output.write(buffer, 0, read)
                                downloaded += read
                                if (totalBytes > 0L) {
                                    val fraction = (downloaded.toDouble() / totalBytes.toDouble()).toFloat().coerceIn(0f, 1f)
                                    val pct = (fraction * 100f).toInt()
                                    if (pct != lastReportedPercent) {
                                        lastReportedPercent = pct
                                        onProgress(fraction)
                                    }
                                }
                            }
                            output.flush()
                        }
                    }
                }

                if (targetApk.exists()) targetApk.delete()
                if (!partFile.renameTo(targetApk)) {
                    partFile.copyTo(targetApk, overwrite = true)
                    partFile.delete()
                }
            }

            onProgress(1f)

            if (!context.packageManager.canRequestPackageInstalls()) {
                val settingsIntent = Intent(
                    Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                    Uri.parse("package:${context.packageName}"),
                ).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(settingsIntent)
                return@runCatching AppInstallLaunchResult.NeedsInstallPermission
            }

            val apkUri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                targetApk,
            )
            val installIntent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(apkUri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(installIntent)
            AppInstallLaunchResult.InstallerOpened
        }
    }

    override fun openDownloadUrl(url: String): Boolean = runCatching {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
        true
    }.getOrDefault(false)
}
