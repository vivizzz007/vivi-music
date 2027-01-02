package com.music.vivi.constants

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.net.URI

class TrustedRouterPresetTest {
    @Test
    fun baseUrlPointsToExactTrustedRouterHostOverHttps() {
        val uri = URI(TrustedRouterPreset.BASE_URL)
        assertEquals("https", uri.scheme)
        assertEquals("api.trustedrouter.com", uri.host)
        assertEquals(-1, uri.port)
        assertEquals("/v1/chat/completions", uri.path)
        assertEquals(null, uri.userInfo)
        assertEquals(null, uri.query)
    }

    @Test
    fun providerNameMatchesSettingsEntry() {
        assertEquals("TrustedRouter", TrustedRouterPreset.NAME)
    }

    @Test
    fun modelsAreUniqueVendorPrefixedIds() {
        val models = TrustedRouterPreset.MODELS
        assertTrue(models.isNotEmpty())
        assertEquals(models.size, models.toSet().size)
        models.forEach { id ->
            assertTrue("model id must be vendor/model: $id", Regex("^[a-z0-9-]+/[a-z0-9][a-z0-9.-]*$").matches(id))
        }
    }
}
