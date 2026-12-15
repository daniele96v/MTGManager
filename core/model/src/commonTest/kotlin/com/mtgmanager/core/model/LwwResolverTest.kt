package com.mtgmanager.core.model

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class LwwResolverTest {
    @Test
    fun missingLocalRowAlwaysAcceptsRemote() {
        assertTrue(LwwResolver.remoteWins(null, null, 1000L, "android-pixel"))
    }

    @Test
    fun newerTimestampWinsDeterministically() {
        assertTrue(LwwResolver.remoteWins(1000L, "desktop-pc", 1001L, "android-a"))
        assertFalse(LwwResolver.remoteWins(2000L, "android-a", 1500L, "desktop-z"))
    }

    @Test
    fun equalTimestampBreaksTieByDeviceId() {
        assertTrue(LwwResolver.remoteWins(1000L, "android-1", 1000L, "desktop-1"))
        assertFalse(LwwResolver.remoteWins(1000L, "desktop-1", 1000L, "android-1"))
    }
}
