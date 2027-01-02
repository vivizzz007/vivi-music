package com.music.vivi.api

import com.music.vivi.constants.AimlApiPreset
import com.music.vivi.constants.LlmHubPreset
import com.music.vivi.constants.MartLlmPreset
import com.music.vivi.constants.WorldRouterPreset
import kotlinx.coroutines.runBlocking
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
    fun llmHubUsesTheChatEndpointAndRequiresAKeyForDiscovery() = runBlocking {
        assertEquals("LLM Hub", LlmHubPreset.NAME)
        assertEquals("qwen4-max", LlmHubPreset.MODELS.first())
        assertEquals("https://api.llmhub.com.cn/v1/chat/completions", LlmHubPreset.BASE_URL)
        assertEquals(
            "https://api.llmhub.com.cn/v1/models",
            AiModelCatalog.modelsEndpoint(LlmHubPreset.NAME, LlmHubPreset.BASE_URL),
        )
        assertEquals(
            "https://api.llmhub.com.cn/v1/models",
            AiModelCatalog.modelsEndpoint(LlmHubPreset.NAME, "https://previous.invalid/v1/chat/completions"),
        )
        val result = AiModelCatalog.fetchModels(LlmHubPreset.NAME, "   ", LlmHubPreset.BASE_URL)
        assertEquals("API key required", result.exceptionOrNull()?.message)
    }

    @Test
    fun llmHubListsOnlyChatRoutesAndPreservesBareIds() {
        val json = """
            {"data": [
              {"id": "qwen4-max", "supported_endpoint_types": ["openai"]},
              {"id": "mixed", "supported_endpoint_types": ["openai-response", "openai"]},
              {"id": "other", "supported_endpoint_types": ["openai-response"]},
              {"id": "gemini-nano-banana-pro", "supported_endpoint_types": ["openai"]},
              {"id": "gemini-3-pro-image", "supported_endpoint_types": ["openai"]},
              {"id": "visual", "supported_endpoint_types": ["openai"], "architecture": {"output_modalities": ["image"]}},
              {"id": null, "supported_endpoint_types": ["openai"]},
              {"id": "missing-types"},
              {"id": "qwen4-max", "supported_endpoint_types": ["openai"]}
            ]}
        """.trimIndent()
        assertEquals(listOf("qwen4-max", "mixed"), AiModelCatalog.parseModels(LlmHubPreset.NAME, json))
        assertEquals(emptyList<String>(), AiModelCatalog.parseModels(LlmHubPreset.NAME, """{"data":[]}"""))
        assertEquals(
            listOf("missing-types"),
            AiModelCatalog.parseModels("OpenAI", """{"data":[{"id":"missing-types"}]}"""),
        )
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

