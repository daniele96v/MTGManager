package com.mtgmanager.core.model

import java.security.SecureRandom
import java.util.UUID

private val secureRandom = SecureRandom()

/**
 * Generates an RFC 9562 time-ordered UUIDv7 (48-bit Unix ms timestamp + 74 random bits).
 * Ideal for offline-first SQLite + PostgreSQL B-Tree index locality.
 */
actual fun generateUuidV7(): String {
    val timestamp = System.currentTimeMillis()
    val randA = secureRandom.nextInt(1 shl 12).toLong()
    val randB = secureRandom.nextLong()

    val msb = ((timestamp and 0xFFFFFFFFFFFFL) shl 16) or (0x7L shl 12) or (randA and 0xFFFL)
    val lsb = (0x8000000000000000uL.toLong()) or (randB and 0x3FFFFFFFFFFFFFFFL)
    return UUID(msb, lsb).toString()
}
