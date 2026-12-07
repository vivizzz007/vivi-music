package com.music.vivi.constants

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.net.URI

class WorldRouterPresetTest {
    @Test
    fun baseUrlPointsToExactWorldRouterHostOverHttps() {
        val uri = URI(WorldRouterPreset.BASE_URL)
        assertEquals("https", uri.scheme)
        assertEquals("inference-api.worldrouter.ai", uri.host)
        assertEquals(-1, uri.port)
        assertEquals("/v1/chat/completions", uri.path)
        assertEquals(null, uri.userInfo)
        assertEquals(null, uri.query)
    }

    @Test
    fun providerNameMatchesSettingsEntry() {
        assertEquals("WorldRouter", WorldRouterPreset.NAME)
    }

    @Test
    fun modelsAreBareChatModelIds() {
        val models = WorldRouterPreset.MODELS
        assertTrue(models.isNotEmpty())
        assertEquals("claude-sonnet-4-6:value-lite", models.first())
        assertEquals(models.size, models.toSet().size)
        models.forEach { id ->
            assertTrue("model id must be bare: $id", Regex("^[a-z0-9][a-z0-9.-]*(:[a-z-]+)?$").matches(id))
            assertFalse("blank model id", id.isBlank())
        }
    }
}
