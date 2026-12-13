package com.music.vivi.constants

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.net.URI

class AimlApiPresetTest {
    @Test
    fun baseUrlPointsToExactAimlApiHostOverHttps() {
        val uri = URI(AimlApiPreset.BASE_URL)
        assertEquals("https", uri.scheme)
        assertEquals("api.aimlapi.com", uri.host)
        assertEquals(-1, uri.port)
        assertEquals("/v1/chat/completions", uri.path)
        assertEquals(null, uri.userInfo)
        assertEquals(null, uri.query)
    }

    @Test
    fun providerNameMatchesSettingsEntry() {
        assertEquals("AI/ML API", AimlApiPreset.NAME)
    }

    @Test
    fun modelsAreNamespacedChatModelIds() {
        val models = AimlApiPreset.MODELS
        assertTrue(models.isNotEmpty())
        assertEquals("google/gemini-2.5-flash-lite", models.first())
        assertEquals(models.size, models.toSet().size)
        models.forEach { id ->
            assertTrue("model id must be vendor/model: $id", Regex("^[a-z0-9-]+/[A-Za-z0-9.:_-]+$").matches(id))
            assertFalse("blank model id", id.isBlank())
        }
    }
}
