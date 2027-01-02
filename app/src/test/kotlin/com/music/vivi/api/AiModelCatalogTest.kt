package com.music.vivi.api

import com.music.vivi.constants.AimlApiPreset
import com.music.vivi.constants.TrustedRouterPreset
import com.music.vivi.constants.MartLlmPreset
import com.music.vivi.constants.WorldRouterPreset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AiModelCatalogTest {
    @Test
    fun modelsEndpointDerivesExpectedUrls() {
        assertEquals(
            "https://openrouter.ai/api/v1/models",
            AiModelCatalog.modelsEndpoint("OpenRouter", "https://openrouter.ai/api/v1/chat/completions"),
        )
        assertEquals(
            "https://api.aimlapi.com/v1/models",
            AiModelCatalog.modelsEndpoint(AimlApiPreset.NAME, AimlApiPreset.BASE_URL),
        )
        assertEquals(
            "https://api.anthropic.com/v1/models?limit=1000",
            AiModelCatalog.modelsEndpoint("Claude", "https://api.anthropic.com/v1/messages"),
        )
        assertEquals(
            "https://generativelanguage.googleapis.com/v1beta/models?pageSize=1000",
            AiModelCatalog.modelsEndpoint("Gemini", "https://generativelanguage.googleapis.com/v1beta/openai/chat/completions"),
        )
        assertEquals(
            "https://api.openai.com/v1/models",
            AiModelCatalog.modelsEndpoint("OpenAI", "https://api.openai.com/v1/chat/completions"),
        )
        assertNull(AiModelCatalog.modelsEndpoint("Perplexity", "https://api.perplexity.ai/chat/completions"))
        assertNull(AiModelCatalog.modelsEndpoint("DeepL", ""))
        assertNull(AiModelCatalog.modelsEndpoint("Custom", ""))
    }

    @Test
    fun martLlmDiscoveryUsesPublicModelsList() {
        assertEquals(
            "https://api.martllm.com/v1/models",
            AiModelCatalog.modelsEndpoint(MartLlmPreset.NAME, MartLlmPreset.BASE_URL),
        )
        assertEquals(
            listOf("deepseek/deepseek-v3.1"),
            AiModelCatalog.parseModels(
                MartLlmPreset.NAME,
                """{"data":[{"id":"deepseek/deepseek-v3.1","type":"chat"}]}""",
            ),
        )
    }

    @Test
    fun worldRouterDiscoveryPreservesRoutingSuffixes() {
        assertEquals(
            "https://inference-api.worldrouter.ai/v1/models",
            AiModelCatalog.modelsEndpoint(WorldRouterPreset.NAME, WorldRouterPreset.BASE_URL),
        )
        assertEquals(
            listOf("sonnet-4-6:value-lite"),
            AiModelCatalog.parseModels(
                WorldRouterPreset.NAME,
                """{"data":[{"id":"sonnet-4-6:value-lite"}]}""",
            ),
        )
    }

    @Test
    fun trustedRouterUsesItsModelListAndKeepsTextModels() {
        assertEquals(
            "https://api.trustedrouter.com/v1/models",
            AiModelCatalog.modelsEndpoint(TrustedRouterPreset.NAME, TrustedRouterPreset.BASE_URL),
        )
        val json = """
            {
              "data": [
                {"id": "deepseek/deepseek-v4-flash", "architecture": {"output_modalities": ["text"]}},
                {"id": "openai/text-embedding-3-small", "architecture": {"output_modalities": ["text"]}},
                {"id": "google/veo-3.1", "architecture": {"output_modalities": ["video"]}},
                {"id": "qwen/qwen3-reranker-4b", "architecture": {"output_modalities": ["scores"]}}
              ]
            }
        """.trimIndent()

        assertEquals(
            listOf("deepseek/deepseek-v4-flash"),
            AiModelCatalog.parseModels(TrustedRouterPreset.NAME, json),
        )
    }

    @Test
    fun parseOpenRouterModelsFiltersNonTextOutputs() {
        val json = """
            {
              "data": [
                {"id": "qwen/qwen3.7-flash", "architecture": {"output_modalities": ["text"]}},
                {"id": "openai/text-embedding-3-small", "architecture": {"output_modalities": ["embeddings"]}},
                {"id": "stabilityai/image-gen", "architecture": {"output_modalities": ["image"]}},
                {"id": "google/gemma-4-26b-a4b-it:free"}
              ]
            }
        """.trimIndent()

        assertEquals(
            listOf("qwen/qwen3.7-flash", "google/gemma-4-26b-a4b-it:free"),
            AiModelCatalog.parseModels("OpenRouter", json),
        )
    }

    @Test
    fun parseAnthropicModelsReadsDataIds() {
        val json = """
            {
              "data": [
                {"id": "claude-haiku-5-5", "display_name": "Claude Haiku 5.5"},
                {"id": "claude-sonnet-5-5", "display_name": "Claude Sonnet 5.5"}
              ]
            }
        """.trimIndent()

        assertEquals(
            listOf("claude-haiku-5-5", "claude-sonnet-5-5"),
            AiModelCatalog.parseModels("Claude", json),
        )
    }

    @Test
    fun parseGeminiModelsFiltersGenerateContentAndStripsPrefix() {
        val json = """
            {
              "models": [
                {"name": "models/gemini-flash-lite-latest", "supportedGenerationMethods": ["generateContent"]},
                {"name": "models/text-embedding-004", "supportedGenerationMethods": ["embedContent"]},
                {"name": "models/gemini-2.5-flash-tts", "supportedGenerationMethods": ["generateContent"]}
              ]
            }
        """.trimIndent()

        assertEquals(
            listOf("gemini-flash-lite-latest"),
            AiModelCatalog.parseModels("Gemini", json),
        )
    }
}

