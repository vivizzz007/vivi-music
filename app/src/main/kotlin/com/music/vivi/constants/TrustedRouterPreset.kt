/**
 * vivimusic Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.music.vivi.constants

/**
 * TrustedRouter (https://trustedrouter.com/?utm_source=vivi-music) preset for lyrics translation.
 *
 * The API is OpenAI-compatible, so requests go through OpenRouterService /
 * OpenRouterStreamingService with this base URL and a Bearer key.
 * The catalog lists these models as not reasoning by default, so a reasoning pass
 * does not use up the translation token budget. AiModelCatalog adds the rest from
 * https://api.trustedrouter.com/v1/models, which needs no key.
 */
object TrustedRouterPreset {
    const val NAME = "TrustedRouter"
    const val BASE_URL = "https://api.trustedrouter.com/v1/chat/completions"

    val MODELS =
        listOf(
            "google/gemini-2.5-flash-lite",
            "deepseek/deepseek-v3.2",
            "anthropic/claude-haiku-5.5",
            "openai/gpt-4.1-mini",
            "x-ai/grok-4.1-fast-non-reasoning",
        )
}
