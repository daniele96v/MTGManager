package com.mtgmanager.core.network

import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import java.io.BufferedInputStream
import java.io.Closeable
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

class StreamDownloadClient(
    private val okHttpClient: OkHttpClient,
) {
    /**
     * Opens a streaming HTTP GET response with optional ETag conditional request (If-None-Match).
     * Automatically wraps GZIP streams (magic bytes 0x1F 0x8B) for zero-copy streaming parsing.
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
