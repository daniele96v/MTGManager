package com.mtgmanager.core.network

import com.mtgmanager.core.model.RemoteAppVersionManifest
import com.mtgmanager.core.model.tr
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.statement.bodyAsText
import io.ktor.http.isSuccess
import kotlinx.serialization.json.Json

/**
 * Checks the public `MTGManager-releases` CDN `version.json` manifest (zero GitHub API rate limits)
 * to detect newer Android / Desktop releases.
 */
class AppUpdateClient(
    private val httpClient: HttpClient,
    private val manifestUrl: String = RemoteAppVersionManifest.DEFAULT_MANIFEST_URL,
) {
    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    suspend fun fetchLatestManifest(): Result<RemoteAppVersionManifest> = runCatching {
        val response = httpClient.get(manifestUrl)
        if (!response.status.isSuccess()) {
            error(tr("HTTP ${response.status.value} nel controllo aggiornamenti", "HTTP ${response.status.value} while checking for updates"))
        }
        parseManifest(response.bodyAsText())
    }

    internal fun parseManifest(rawJson: String): RemoteAppVersionManifest =
        json.decodeFromString<RemoteAppVersionManifest>(rawJson)
}
