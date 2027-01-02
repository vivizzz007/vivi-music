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
package com.music.vivi.discord.gateway

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.decodeFromJsonElement

@Serializable
data class GatewaySession(
    @SerialName("session_id") val sessionId: String? = null,
    @SerialName("status") val status: String? = null,
)

private val SYNCABLE_STATUSES = setOf("online", "idle", "dnd")

/**
 * Extracts the effective status from other active Discord sessions in a
 * `SESSIONS_REPLACE` payload, ignoring [ownSessionId] to avoid feedback loops.
 */
internal fun extractExternalSessionStatus(
    payload: JsonElement?,
    ownSessionId: String?,
    json: Json,
): String? {
    if (payload == null) return null
    val sessions = runCatching {
        json.decodeFromJsonElement<List<GatewaySession>>(payload)
    }.getOrNull() ?: return null

    val externalStatuses = sessions
        .asSequence()
        .filter { it.sessionId != null && it.sessionId != ownSessionId }
        .mapNotNull { it.status }
        .filter { it in SYNCABLE_STATUSES }
        .toList()

    if (externalStatuses.isEmpty()) return null
    return when {
        "dnd" in externalStatuses -> "dnd"
        "online" in externalStatuses -> "online"
        "idle" in externalStatuses -> "idle"
        else -> null
    }
}

