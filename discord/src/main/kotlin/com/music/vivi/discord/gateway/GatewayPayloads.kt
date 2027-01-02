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

import com.music.vivi.discord.presence.Presence
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement

@Serializable
data class Payload(
    @SerialName("t") val t: String? = null,
    @SerialName("s") val s: Int? = null,
    @SerialName("op") val op: OpCode? = null,
    @SerialName("d") val d: JsonElement? = null,
)

@Serializable
data class IdentifyProperties(
    @SerialName("os") val os: String = "Android",
    @SerialName("browser") val browser: String = "Android Chrome",
    @SerialName("device") val device: String = "",
)

@Serializable
data class ClientState(
    @SerialName("guild_versions") val guildVersions: Map<String, String> = emptyMap(),
    @SerialName("highest_last_message_id") val highestLastMessageId: String = "0",
    @SerialName("read_state_version") val readStateVersion: Int = 0,
    @SerialName("user_guild_settings_version") val userGuildSettingsVersion: Int = -1,
    @SerialName("user_settings_version") val userSettingsVersion: Int = -1,
    @SerialName("private_channels_version") val privateChannelsVersion: String = "0",
    @SerialName("api_code_version") val apiCodeVersion: Int = 0,
)

@Serializable
data class Identify(
    @SerialName("capabilities") val capabilities: Int = 16381,
    @SerialName("compress") val compress: Boolean = false,
    @SerialName("large_threshold") val largeThreshold: Int = 100,
    @SerialName("properties") val properties: IdentifyProperties,
    @SerialName("client_state") val clientState: ClientState = ClientState(),
    @SerialName("presence") val presence: Presence? = Presence(
        status = "online",
        since = 0,
        activities = emptyList(),
        afk = false,
    ),
    @SerialName("token") val token: String,
)

@Serializable
data class Resume(
    @SerialName("seq") val seq: Int,
    @SerialName("session_id") val sessionId: String?,
    @SerialName("token") val token: String,
)

@Serializable
data class Heartbeat(
    @SerialName("heartbeat_interval") val heartbeatInterval: Long,
)

@Serializable
data class Ready(
    @SerialName("resume_gateway_url") val resumeGatewayUrl: String? = null,
    @SerialName("session_id") val sessionId: String? = null,
)

