/**
 * vivimusic Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.music.vivi.constants

/**
 * Anubis Router (https://anubisrouter.com) preset for lyrics translation.
 *
 * The API is OpenAI-compatible, so requests go through OpenRouterService /
 * OpenRouterStreamingService with this base URL and a Bearer key.
 * Model ids are provider/model; the others are at https://anubisrouter.com/models.
 */
object AnubisRouterPreset {
    const val NAME = "Anubis Router"
    const val BASE_URL = "https://api.anubisrouter.com/v1/chat/completions"

    val MODELS =
        listOf(
            "anthropic/claude-sonnet-4.6",
        )
}
