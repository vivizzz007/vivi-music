/**
 * vivimusic Project (C) 2027
 * Licensed under GPL-3.0 | See git history for contributors
 */
/*
 *  ******************************************************************
 *  * Copyright (C) 2027 vivimusic Project
 *  *
 *  * This file is part of the :discord module, created and maintained
 *  * exclusively for vivimusic. Any reuse, modification, or distribution
 *  * of this module or its source files must retain this notice and
 *  * explicitly credit the original developer (vivimusic) in every
 *  * .kt file and in your project's documentation.
 *  *
 *  * Distributed under the GNU General Public License v3.0 (GPL-3.0),
 *  * "AS IS" without warranty of any kind.
 *  ******************************************************************
 */
package com.music.vivi.discord.rpc

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
private data class ExternalAssetResponse(
    val url: String? = null,
    @SerialName("external_asset_path") val externalAssetPath: String? = null,
)

private val lenientJson = Json { ignoreUnknownKeys = true }

internal suspend fun fetchExternalAsset(
    client: HttpClient,
    applicationId: String,
    token: String,
    imageUrl: String,
    userAgent: String,
    superPropertiesBase64: String? = null,
): String? {
    if (imageUrl.startsWith("mp:")) return imageUrl
    val api = "https://discord.com/api/v9/applications/$applicationId/external-assets"
    return runCatching {
        val response = client.post(api) {
            header("Authorization", token)
            header("User-Agent", userAgent)
            if (superPropertiesBase64 != null) header("X-Super-Properties", superPropertiesBase64)
            header("Content-Type", "application/json")
            setBody("{\"urls\":[\"$imageUrl\"]}")
        }
        val list = lenientJson.decodeFromString<List<ExternalAssetResponse>>(response.body<String>())
        list.firstOrNull()?.externalAssetPath?.let { "mp:$it" }
    }.getOrNull()
}

