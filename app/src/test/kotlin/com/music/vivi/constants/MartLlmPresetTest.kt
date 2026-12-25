package com.music.vivi.constants

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.net.URI

class MartLlmPresetTest {
    @Test
    fun baseUrlPointsToExactMartLlmHostOverHttps() {
        val uri = URI(MartLlmPreset.BASE_URL)
        assertEquals("https", uri.scheme)
        assertEquals("api.martllm.com", uri.host)
        assertEquals(-1, uri.port)
        assertEquals("/v1/chat/completions", uri.path)
        assertEquals(null, uri.userInfo)
        assertEquals(null, uri.query)
    }

    @Test
    fun providerNameMatchesSettingsEntry() {
        assertEquals("MartLLM", MartLlmPreset.NAME)
    }

    @Test
    fun modelsAreMakerSlashModelIds() {
        val models = MartLlmPreset.MODELS
        assertTrue(models.isNotEmpty())
        assertEquals("anthropic/claude-haiku-5.5", models.first())
        assertEquals(models.size, models.toSet().size)
        models.forEach { id ->
            assertTrue("model id must be maker/model: $id", Regex("^[a-z0-9-]+/[a-z0-9][a-z0-9.-]*$").matches(id))
        }
    }
}
