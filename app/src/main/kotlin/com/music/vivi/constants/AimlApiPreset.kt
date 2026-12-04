/**
 * vivimusic Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.music.vivi.constants

/**
 * AI/ML API (https://aimlapi.com) preset for lyrics translation.
 *
 * The API is OpenAI-compatible, so requests go through OpenRouterService /
 * OpenRouterStreamingService with this base URL and a Bearer key.
 * Model ids come from https://api.aimlapi.com/v1/models (type openai/chat-completions).
 */
object AimlApiPreset {
    const val NAME = "AI/ML API"
    const val BASE_URL = "https://api.aimlapi.com/v1/chat/completions"

    val MODELS =
        listOf(
            "google/gemini-2.5-flash-lite",
            "google/gemini-2.5-flash",
            "openai/gpt-4o-mini",
            "openai/gpt-4.1-mini",
            "deepseek/deepseek-chat",
            "x-ai/grok-4-1-fast-non-reasoning",
        )
}
