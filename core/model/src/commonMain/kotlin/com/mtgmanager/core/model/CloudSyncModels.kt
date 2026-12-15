package com.mtgmanager.core.model

import kotlinx.serialization.Serializable

@Serializable
data class SupabaseConfig(
    val projectUrl: String = DEFAULT_SUPABASE_URL,
    val publishableKey: String = DEFAULT_PUBLISHABLE_KEY,
) {
    val normalizedUrl: String
        get() = projectUrl.trim().trimEnd('/')

    val isConfigured: Boolean
        get() = normalizedUrl.startsWith("https://") && publishableKey.trim().length >= 20

    fun withDefaultsIfBlank(): SupabaseConfig = copy(
        projectUrl = projectUrl.ifBlank { DEFAULT_SUPABASE_URL },
        publishableKey = publishableKey.ifBlank { DEFAULT_PUBLISHABLE_KEY },
    )

    companion object {
        const val DEFAULT_SUPABASE_URL: String = "https://culhncyoalwsurwjpokl.supabase.co"
        const val DEFAULT_PUBLISHABLE_KEY: String = "sb_publishable_l_8dgN_FxwoWjbUOxjJYmw_dafAMo8_"
    }
}

@Serializable
data class AuthSession(
    val accessToken: String,
    val refreshToken: String,
    val userId: String,
    val email: String,
    val expiresAtEpochSec: Long,
) {
    fun isExpiringSoon(nowEpochMillis: Long, leewaySeconds: Long = 90L): Boolean {
        val nowSec = nowEpochMillis / 1000L
        return expiresAtEpochSec <= (nowSec + leewaySeconds)
    }
}

enum class LocalMigrationChoice {
    MERGE_LOCAL_AND_CLOUD,
    KEEP_CLOUD_ONLY,
}

data class CloudSyncStatus(
    val connectionState: SyncConnectionState = SyncConnectionState.LOCAL_ONLY,
    val config: SupabaseConfig = SupabaseConfig(),
    val userEmail: String? = null,
    val userId: String? = null,
    val isSignedIn: Boolean = false,
    val isAuthBusy: Boolean = false,
    val isSyncing: Boolean = false,
    val pendingMigrationPrompt: Boolean = false,
    val localDataSummary: String? = null,
    val cloudDataSummary: String? = null,
    val lastSyncedAt: Long? = null,
    val lastSummary: String? = null,
    val lastError: String? = null,
)

/**
 * Deterministic Last-Write-Wins (LWW) conflict resolver shared across Android & Desktop.
 * Ties on equal client timestamp are broken deterministically by lexicographical `updatedByDevice`.
 */
object LwwResolver {
    fun remoteWins(
        localUpdatedAt: Long?,
        localUpdatedByDevice: String?,
        remoteUpdatedAt: Long,
        remoteUpdatedByDevice: String,
    ): Boolean {
        if (localUpdatedAt == null) return true
        if (remoteUpdatedAt != localUpdatedAt) {
            return remoteUpdatedAt > localUpdatedAt
        }
        return remoteUpdatedByDevice >= (localUpdatedByDevice ?: "")
    }
}
