package com.mtgmanager.core.sync

import android.content.Context
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

class AndroidCloudSessionStore(
    context: Context,
) : CloudSessionStore {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    override fun load(): PersistedCloudState {
        val raw = prefs.getString(KEY_STATE, null) ?: return PersistedCloudState()
        return runCatching { json.decodeFromString<PersistedCloudState>(raw) }
            .getOrDefault(PersistedCloudState())
    }

    override fun save(state: PersistedCloudState) {
        prefs.edit().putString(KEY_STATE, json.encodeToString(state)).apply()
    }

    companion object {
        private const val PREFS_NAME = "mtgmanager_cloud_auth"
        private const val KEY_STATE = "persisted_cloud_state_v1"
    }
}
