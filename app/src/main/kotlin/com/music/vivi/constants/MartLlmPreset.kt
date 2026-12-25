/**
 * vivimusic Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.music.vivi.constants

/**
 * MartLLM (https://martllm.com) preset for lyrics translation.
 *
 * The API is OpenAI-compatible, so requests go through OpenRouterService /
 * OpenRouterStreamingService with this base URL and a Bearer key.
 * Model ids are "maker/model"; the full list is public at
 * https://api.martllm.com/v1/models (no key needed to read it).
 * The defaults answer without a reasoning pass, so lines × 100 tokens is enough.
 */
object MartLlmPreset {
    const val NAME = "MartLLM"
    const val BASE_URL = "https://api.martllm.com/v1/chat/completions"

    val MODELS =
        listOf(
            "anthropic/claude-haiku-5.5",
            "google/gemma-4-31b-it",
            "deepseek/deepseek-v3.1",
        )
}
