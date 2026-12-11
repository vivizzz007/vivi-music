package com.music.vivi.ui.screens.setup

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException

class SetupPrivacyLoaderTest {

    @Test
    fun returnsRemoteTextWhenFetchSucceeds() = runBlocking {
        val result = resolvePrivacyPolicyText(
            timeoutMs = 500L,
            remoteFetch = { "# Remote Policy" },
            bundledFallback = { "# Bundled Policy" },
        )
        assertEquals("# Remote Policy", result)
    }

    @Test
    fun fallsBackToBundledPolicyWhenRemoteFailsOrReturnsBlank() = runBlocking {
        val onException = resolvePrivacyPolicyText(
            timeoutMs = 500L,
            remoteFetch = { throw IOException("network unreachable") },
            bundledFallback = { "# Bundled Policy" },
        )
        assertEquals("# Bundled Policy", onException)

        val onBlank = resolvePrivacyPolicyText(
            timeoutMs = 500L,
            remoteFetch = { "   \n " },
            bundledFallback = { "# Bundled Policy" },
        )
        assertEquals("# Bundled Policy", onBlank)
    }

    @Test
    fun fallsBackWithoutWaitingPastTimeoutWhenRemoteStalls() = runBlocking {
        val start = System.currentTimeMillis()
        val result = resolvePrivacyPolicyText(
            timeoutMs = 150L,
            remoteFetch = {
                Thread.sleep(2_000L)
                "# Slow Remote"
            },
            bundledFallback = { "# Bundled Policy" },
        )
        val elapsedMs = System.currentTimeMillis() - start
        assertEquals("# Bundled Policy", result)
        assertTrue("Expected fast fallback under 1000ms, took ${elapsedMs}ms", elapsedMs < 1_000L)
    }

    @Test
    fun returnsNullWhenBothRemoteAndBundledFail() = runBlocking {
        val result = resolvePrivacyPolicyText(
            timeoutMs = 200L,
            remoteFetch = { null },
            bundledFallback = { throw IOException("missing asset") },
        )
        assertNull(result)
    }
}
