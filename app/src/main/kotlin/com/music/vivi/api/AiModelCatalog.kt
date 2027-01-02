/**
 * vivimusic Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.music.vivi.api

import com.music.vivi.constants.AimlApiPreset
import com.music.vivi.constants.LlmHubPreset
import com.music.vivi.constants.MartLlmPreset
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

/**
 * Fetches and caches available chat-completion model IDs from supported AI providers.
 */
object AiModelCatalog {
    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .build()

    private val cache = mutableMapOf<String, List<String>>()
    private val cacheMutex = Mutex()

    private val excludedModelPattern = Regex(
        "embed|whisper|tts|dall-e|image|moderation|realtime|audio|transcri|safeguard|prompt-guard",
        RegexOption.IGNORE_CASE,
    )

    fun modelsEndpoint(provider: String, baseUrl: String): String? =
        when (provider) {
            "OpenRouter" -> "https://openrouter.ai/api/v1/models"
            AimlApiPreset.NAME -> "https://api.aimlapi.com/v1/models"
            LlmHubPreset.NAME -> LlmHubPreset.MODELS_URL
            "Claude" -> "https://api.anthropic.com/v1/models?limit=1000"
            "Gemini" -> "https://generativelanguage.googleapis.com/v1beta/models?pageSize=1000"
            "OpenAI", "XAi", "Mistral", "WorldRouter", MartLlmPreset.NAME ->
                baseUrl.takeIf { it.isNotBlank() }?.replace(Regex("/chat/completions$"), "/models")
            else -> null
        }

    private fun requiresApiKey(provider: String): Boolean =
        provider != "OpenRouter" && provider != AimlApiPreset.NAME && provider != MartLlmPreset.NAME

    suspend fun fetchModels(
        provider: String,
        apiKey: String,
        baseUrl: String,
        forceRefresh: Boolean = false,
    ): Result<List<String>> {
        val url = modelsEndpoint(provider, baseUrl)
            ?: return Result.failure(IllegalArgumentException("No models endpoint for $provider"))

        val trimmedKey = apiKey.trim()
        if (trimmedKey.isEmpty() && requiresApiKey(provider)) {
            return Result.failure(IllegalStateException("API key required"))
        }

        val cacheKey = "$provider|$url|${trimmedKey.hashCode()}"
        if (!forceRefresh) {
            cacheMutex.withLock { cache[cacheKey] }?.let { return Result.success(it) }
        }

        return withContext(Dispatchers.IO) {
            runCatching {
                val requestBuilder = Request.Builder().url(url).get()
                if (provider == "OpenRouter") {
                    requestBuilder
                        .addHeader("HTTP-Referer", "https://github.com/vivizzz007/vivi-music")
                        .addHeader("X-Title", "vivimusic")
                }
                if (trimmedKey.isNotEmpty()) {
                    when (provider) {
                        "Claude" -> {
                            requestBuilder
                                .addHeader("x-api-key", trimmedKey)
                                .addHeader("anthropic-version", "2023-06-01")
                        }
                        "Gemini" -> requestBuilder.addHeader("x-goog-api-key", trimmedKey)
                        else -> requestBuilder.addHeader("Authorization", "Bearer $trimmedKey")
                    }
                }

                client.newCall(requestBuilder.build()).execute().use { response ->
                    val body = response.body?.string().orEmpty()
                    if (!response.isSuccessful) {
                        error("HTTP ${response.code}: ${response.message}")
                    }
                    val models = parseModels(provider, body)
                    if (models.isEmpty()) error("Empty model list")
                    models
                }
            }.onSuccess { models ->
                cacheMutex.withLock { cache[cacheKey] = models }
            }
        }
    }

    internal fun parseModels(provider: String, body: String): List<String> =
        when (provider) {
            "Claude" -> parseAnthropicModels(body)
            "Gemini" -> parseGeminiModels(body)
            AimlApiPreset.NAME -> parseAimlApiModels(body)
            else -> parseOpenAiModels(body, provider)
        }

    private fun parseOpenAiModels(body: String, provider: String): List<String> {
        val data = JSONObject(body).optJSONArray("data") ?: return emptyList()
        val requireTextModality = provider == "OpenRouter" || provider == LlmHubPreset.NAME
        return buildList {
            for (i in 0 until data.length()) {
                val obj = data.optJSONObject(i) ?: continue
                val id = obj.optString("id").takeIf { it.isNotBlank() } ?: continue
                if (provider == LlmHubPreset.NAME) {
                    // LLM Hub lists Responses-only routes and image generators in the same catalog.
                    if (obj.opt("id") !is String) continue
                    if (!obj.optJSONArray("supported_endpoint_types").containsString("openai")) continue
                    if (id.startsWith("gemini-nano-banana", ignoreCase = true)) continue
                }
                if (excludedModelPattern.containsMatchIn(id)) continue
                if (requireTextModality && !hasTextOutputModality(obj)) continue
                add(id)
            }
        }.distinct()
    }

    internal fun parseAnthropicModels(body: String): List<String> {
        val data = JSONObject(body).optJSONArray("data") ?: return emptyList()
        return buildList {
            for (i in 0 until data.length()) {
                val id = data.optJSONObject(i)?.optString("id")?.takeIf { it.isNotBlank() } ?: continue
                add(id)
            }
        }.distinct()
    }

    internal fun parseGeminiModels(body: String): List<String> {
        val models = JSONObject(body).optJSONArray("models") ?: return emptyList()
        return buildList {
            for (i in 0 until models.length()) {
                val obj = models.optJSONObject(i) ?: continue
                val methods = obj.optJSONArray("supportedGenerationMethods")
                if (!methods.containsString("generateContent")) continue
                val id = obj.optString("name").removePrefix("models/").takeIf { it.isNotBlank() } ?: continue
                if (excludedModelPattern.containsMatchIn(id)) continue
                add(id)
            }
        }.distinct()
    }

    internal fun parseAimlApiModels(body: String): List<String> {
        val data = JSONObject(body).optJSONArray("data") ?: return emptyList()
        return buildList {
            for (i in 0 until data.length()) {
                val obj = data.optJSONObject(i) ?: continue
                val type = obj.optString("type")
                if (type.isNotBlank() && type != "chat-completion" && type != "openai/chat-completions") continue
                val id = obj.optString("id").takeIf { it.isNotBlank() } ?: continue
                if (excludedModelPattern.containsMatchIn(id)) continue
                add(id)
            }
        }.distinct()
    }

    private fun hasTextOutputModality(obj: JSONObject): Boolean {
        val arch = obj.optJSONObject("architecture") ?: return true
        val output = arch.optJSONArray("output_modalities") ?: return true
        return output.containsString("text")
    }

    private fun JSONArray?.containsString(target: String): Boolean {
        if (this == null) return false
        for (i in 0 until length()) {
            if (optString(i) == target) return true
        }
        return false
    }
}

