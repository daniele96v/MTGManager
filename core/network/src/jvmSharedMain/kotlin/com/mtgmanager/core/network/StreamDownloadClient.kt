package com.mtgmanager.core.network

import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import java.io.BufferedInputStream
import java.io.Closeable
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.InputStream
import java.util.zip.GZIPInputStream

sealed class StreamDownloadResult : Closeable {
    data object NotModified : StreamDownloadResult() {
        override fun close() = Unit
    }

    class Opened(
        private val response: Response,
        val inputStream: InputStream,
        val contentLength: Long,
        val etag: String?,
        val lastModified: String?,
    ) : StreamDownloadResult() {
        override fun close() {
            runCatching { inputStream.close() }
            runCatching { response.close() }
        }
    }
}

sealed class FileDownloadResult {
    data object NotModified : FileDownloadResult()
    data class Downloaded(
        val file: File,
        val bytesDownloaded: Long,
        val etag: String?,
        val lastModified: String?,
    ) : FileDownloadResult()
}

class StreamDownloadClient(
    private val okHttpClient: OkHttpClient,
    private val tempDirectory: File? = null,
) {
    /**
     * Downloads a remote resource at full network speed into a local temporary file, closing the HTTP
     * socket immediately so slow downstream DB imports can never hit HTTP idle timeouts or socket resets.
     */
    suspend fun downloadToTempFile(
        url: String,
        prefix: String,
        ifNoneMatch: String? = null,
        onProgress: (bytesRead: Long, totalBytes: Long) -> Unit = { _, _ -> },
    ): FileDownloadResult {
        val requestBuilder = Request.Builder()
            .url(url)
            .header("User-Agent", NetworkConfig.USER_AGENT)
            .header("Accept", NetworkConfig.ACCEPT_JSON)
            .header("Accept-Encoding", "identity")

        if (!ifNoneMatch.isNullOrBlank()) {
            requestBuilder.header("If-None-Match", ifNoneMatch)
        }

        val response = okHttpClient.newCall(requestBuilder.build()).execute()
        response.use { resp ->
            if (resp.code == 304) {
                return FileDownloadResult.NotModified
            }
            if (!resp.isSuccessful) {
                error("Download fallito per $url: HTTP ${resp.code} ${resp.message}")
            }
            val body = resp.body ?: error("Body vuoto per $url")
            val totalBytes = body.contentLength()
            val dir = tempDirectory?.apply { mkdirs() }
            val tempFile = if (dir != null) {
                File.createTempFile(prefix, ".tmp", dir)
            } else {
                File.createTempFile(prefix, ".tmp")
            }
            try {
                var bytesRead = 0L
                var lastReportedAt = 0L
                body.byteStream().use { input ->
                    FileOutputStream(tempFile).use { output ->
                        val buffer = ByteArray(64 * 1024)
                        while (true) {
                            currentCoroutineContext().ensureActive()
                            val n = input.read(buffer)
                            if (n < 0) break
                            output.write(buffer, 0, n)
                            bytesRead += n
                            if (bytesRead - lastReportedAt >= 512 * 1024) {
                                lastReportedAt = bytesRead
                                onProgress(bytesRead, totalBytes)
                            }
                        }
                    }
                }
                onProgress(bytesRead, totalBytes)
                return FileDownloadResult.Downloaded(
                    file = tempFile,
                    bytesDownloaded = bytesRead,
                    etag = resp.header("ETag"),
                    lastModified = resp.header("Last-Modified"),
                )
            } catch (t: Throwable) {
                runCatching { tempFile.delete() }
                throw t
            }
        }
    }

    /**
     * Opens a local file with automatic GZIP detection (magic bytes 0x1F 0x8B).
     */
    fun openDecodedFile(file: File): InputStream {
        val buffered = BufferedInputStream(FileInputStream(file), 64 * 1024)
        buffered.mark(2)
        val b0 = buffered.read()
        val b1 = buffered.read()
        buffered.reset()
        return if (b0 == 0x1F && b1 == 0x8B) {
            GZIPInputStream(buffered, 64 * 1024)
        } else {
            buffered
        }
    }

    /**
     * Legacy direct streaming helper retained for small endpoints.
     */
    fun openStream(
        url: String,
        ifNoneMatch: String? = null,
    ): StreamDownloadResult {
        val requestBuilder = Request.Builder()
            .url(url)
            .header("User-Agent", NetworkConfig.USER_AGENT)
            .header("Accept", NetworkConfig.ACCEPT_JSON)
            .header("Accept-Encoding", "identity")

        if (!ifNoneMatch.isNullOrBlank()) {
            requestBuilder.header("If-None-Match", ifNoneMatch)
        }

        val response = okHttpClient.newCall(requestBuilder.build()).execute()
        if (response.code == 304) {
            response.close()
            return StreamDownloadResult.NotModified
        }
        if (!response.isSuccessful) {
            val code = response.code
            val message = response.message
            response.close()
            error("Download fallito per $url: HTTP $code $message")
        }

        val body = response.body ?: run {
            response.close()
            error("Body vuoto per $url")
        }

        val buffered = BufferedInputStream(body.byteStream(), 64 * 1024)
        buffered.mark(2)
        val b0 = buffered.read()
        val b1 = buffered.read()
        buffered.reset()

        val isGzip = (b0 == 0x1F && b1 == 0x8B)
        val decodedStream: InputStream = if (isGzip) {
            GZIPInputStream(buffered, 64 * 1024)
        } else {
            buffered
        }

        return StreamDownloadResult.Opened(
            response = response,
            inputStream = decodedStream,
            contentLength = body.contentLength(),
            etag = response.header("ETag"),
            lastModified = response.header("Last-Modified"),
        )
    }
}
