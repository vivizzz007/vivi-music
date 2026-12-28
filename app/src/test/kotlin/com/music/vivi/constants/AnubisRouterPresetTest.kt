package com.music.vivi.constants

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.net.URI

class AnubisRouterPresetTest {
    @Test
    fun baseUrlPointsToExactAnubisRouterHostOverHttps() {
        val uri = URI(AnubisRouterPreset.BASE_URL)
        assertEquals("https", uri.scheme)
        assertEquals("api.anubisrouter.com", uri.host)
        assertEquals(-1, uri.port)
        assertEquals("/v1/chat/completions", uri.path)
        assertEquals(null, uri.userInfo)
        assertEquals(null, uri.query)
    }

    @Test
    fun providerNameMatchesSettingsEntry() {
        assertEquals("Anubis Router", AnubisRouterPreset.NAME)
    }

    @Test
    fun modelsAreProviderSlashModelIds() {
        val models = AnubisRouterPreset.MODELS
        assertEquals("anthropic/claude-sonnet-4.6", models.first())
        assertEquals(models.size, models.toSet().size)
        models.forEach { id ->
            assertTrue("model id must be provider/model: $id", Regex("^[a-z0-9-]+/[a-z0-9.-]+$").matches(id))
        }
    }
}
