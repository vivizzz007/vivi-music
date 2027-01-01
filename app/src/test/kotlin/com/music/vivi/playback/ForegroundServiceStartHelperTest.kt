package com.music.vivi.playback

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

class ForegroundServiceStartHelperTest {

    @Test
    fun safeStartForegroundServiceReturnsResultWhenStartSucceeds() {
        var notAllowedCalled = false

        val result = safeStartForegroundService(
            startAction = { "started-component" },
            isNotAllowedException = { false },
            onNotAllowed = { notAllowedCalled = true },
        )

        assertEquals("started-component", result)
        assertFalse(notAllowedCalled)
    }

    @Test
    fun safeStartForegroundServiceCatchesNotAllowedExceptionAndReturnsNull() {
        val expected = IllegalStateException("mAllowStartForeground false")
        var captured: Throwable? = null

        val result = safeStartForegroundService<String>(
            startAction = { throw expected },
            isNotAllowedException = { it === expected },
            onNotAllowed = { captured = it },
        )

        assertNull(result)
        assertSame(expected, captured)
    }

    @Test
    fun safeStartForegroundServiceRethrowsUnrelatedExceptions() {
        val unexpected = SecurityException("missing permission")
        var notAllowedCalled = false

        try {
            safeStartForegroundService<String>(
                startAction = { throw unexpected },
                isNotAllowedException = { false },
                onNotAllowed = { notAllowedCalled = true },
            )
            fail("Expected SecurityException to be rethrown")
        } catch (e: SecurityException) {
            assertSame(unexpected, e)
            assertFalse(notAllowedCalled)
            assertTrue(e.message == "missing permission")
        }
    }
}
