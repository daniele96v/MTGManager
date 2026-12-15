package com.mtgmanager.core.sync

import com.mtgmanager.core.model.AuthSession
import com.mtgmanager.core.model.SupabaseConfig
import kotlinx.serialization.Serializable

@Serializable
data class PersistedCloudState(
    val config: SupabaseConfig = SupabaseConfig(),
    val session: AuthSession? = null,
    val lastSyncedAt: Long? = null,
)

/**
 * Platform-specific private storage for Supabase config & Auth JWT/refresh token.
 */
interface CloudSessionStore {
    fun load(): PersistedCloudState
    fun save(state: PersistedCloudState)
}
