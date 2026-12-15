package com.mtgmanager.platform

/**
 * App-scoped persistence for the temporary camera scan staging queue.
 * Lives outside Compose UI lifecycles so committing or discarding a session
 * (which immediately closes the scanner overlay) ALWAYS clears disk storage.
 */
interface ScanSessionStore {
    fun readSessionJson(): String?
    fun writeSessionJson(json: String)
    fun clearSession()
}

class InMemoryScanSessionStore(
    private var payload: String? = null,
) : ScanSessionStore {
    override fun readSessionJson(): String? = payload
    override fun writeSessionJson(json: String) {
        payload = json
    }

    override fun clearSession() {
        payload = null
    }
}

object NoOpScanSessionStore : ScanSessionStore {
    override fun readSessionJson(): String? = null
    override fun writeSessionJson(json: String) = Unit
    override fun clearSession() = Unit
}
