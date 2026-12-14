package com.mtgmanager.core.network

import com.mtgmanager.core.model.currentEpochMillis
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Enforces Scryfall's API rate-limit etiquette (minimum 100ms spacing between single API requests).
 */
class ScryfallRateLimiter(
    private val minIntervalMillis: Long = 100L,
    private val clockMillis: () -> Long = ::currentEpochMillis,
) {
    private val mutex = Mutex()
    private var lastRequestAt: Long = 0L

    suspend fun <T> throttle(block: suspend () -> T): T {
        mutex.withLock {
            val now = clockMillis()
            val elapsed = now - lastRequestAt
            if (lastRequestAt > 0L && elapsed < minIntervalMillis) {
                delay(minIntervalMillis - elapsed)
            }
            lastRequestAt = clockMillis()
        }
        return block()
    }
}
