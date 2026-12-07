/**
 * vivimusic Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.music.vivi.constants

/**
 * WorldRouter (https://router.worldclaw.ai) preset for lyrics translation.
 *
 * The API is OpenAI-compatible, so requests go through OpenRouterService /
 * OpenRouterStreamingService with this base URL and a Bearer key.
 * Model ids are bare; the ":value-lite" suffix selects one of WorldRouter's
 * pricing routes for the same model. Other ids come from
 * https://inference-api.worldrouter.ai/v1/models.
 */
object WorldRouterPreset {
    const val NAME = "WorldRouter"
    const val BASE_URL = "https://inference-api.worldrouter.ai/v1/chat/completions"

    val MODELS =
        listOf(
            "claude-sonnet-4-6:value-lite",
            "claude-haiku-5-5:value-lite",
        )
}
