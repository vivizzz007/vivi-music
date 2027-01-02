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

import com.music.vivi.discord.gateway.DiscordGateway
import com.music.vivi.discord.gateway.IdentifyProperties
import com.music.vivi.discord.presence.Activity
import com.music.vivi.discord.presence.Assets
import com.music.vivi.discord.presence.Metadata
import com.music.vivi.discord.presence.Presence
import com.music.vivi.discord.presence.RpcImage
import com.music.vivi.discord.presence.Timestamps
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpStatusCode
import io.ktor.http.isSuccess
import org.json.JSONObject

open class DiscordClient(
    private val token: String,
    properties: IdentifyProperties = IdentifyProperties(),
    private val userAgent: String = "Discord-Android/314013;RNA",
    private val superPropertiesBase64: String? = null,
) {
    private val gateway = DiscordGateway(token, properties, userAgent)
    private val apiClient = HttpClient()
    @Volatile
    private var lastStatus: String = "online"
    @Volatile
    private var lastSyncedAccountStatus: String? = null

    fun setOnExternalStatusChanged(listener: ((String) -> Unit)?) {
        gateway.setOnExternalStatusChanged { externalStatus ->
            lastSyncedAccountStatus = externalStatus
            listener?.invoke(externalStatus)
        }
    }

    fun closeRPC() {
        gateway.close()
    }

    fun isRpcRunning(): Boolean {
        return gateway.isWebSocketConnected()
    }

    open suspend fun close() {
        try {
            if (!isRpcRunning()) {
                gateway.connect()
            }
            gateway.clearActivity(lastStatus)
        } catch (_: Exception) {
        }
    }

    suspend fun setStatus(status: String) {
        if (!isRpcRunning()) {
            gateway.connect()
        }
        lastStatus = status
        gateway.clearActivity(status)
        if (lastSyncedAccountStatus != status) {
            if (updateDiscordAccountStatus(apiClient, token, status, userAgent, superPropertiesBase64)) {
                lastSyncedAccountStatus = status
            }
        }
    }

    suspend fun setActivity(
        name: String,
        state: String?,
        stateUrl: String? = null,
        details: String?,
        detailsUrl: String? = null,
        largeImage: RpcImage?,
        smallImage: RpcImage?,
        largeText: String? = null,
        smallText: String? = null,
        buttons: List<Pair<String, String>>? = null,
        startTime: Long? = null,
        endTime: Long? = null,
        type: Type = Type.LISTENING,
        statusDisplayType: StatusDisplayType = StatusDisplayType.NAME,
        streamUrl: String? = null,
        applicationId: String? = null,
        status: String? = "online",
        since: Long? = null,
    ) {
        if (!isRpcRunning()) {
            gateway.connect()
        }

        val resolveExternal: suspend (String) -> String? = { image ->
            if (applicationId.isNullOrBlank()) null
            else fetchExternalAsset(
                client = apiClient,
                applicationId = applicationId,
                token = token,
                imageUrl = image,
                userAgent = userAgent,
                superPropertiesBase64 = superPropertiesBase64,
            )
        }

        val resolvedStatus = status ?: "online"
        lastStatus = resolvedStatus
        val presence = Presence(
            activities = listOf(
                Activity(
                    name = name,
                    state = state,
                    stateUrl = stateUrl,
                    details = details,
                    detailsUrl = detailsUrl,
                    type = type.value,
                    statusDisplayType = statusDisplayType.value,
                    timestamps = Timestamps(startTime, endTime),
                    assets = Assets(
                        largeImage = largeImage?.resolveImage(resolveExternal),
                        smallImage = smallImage?.resolveImage(resolveExternal),
                        largeText = largeText,
                        smallText = smallText,
                    ),
                    buttons = buttons?.map { it.first },
                    metadata = Metadata(buttonUrls = buttons?.map { it.second }),
                    applicationId = applicationId.takeIf { !buttons.isNullOrEmpty() },
                    url = streamUrl,
                )
            ),
            afk = resolvedStatus == "idle",
            since = if (resolvedStatus == "idle") (since ?: System.currentTimeMillis()) else 0L,
            status = resolvedStatus,
        )
        gateway.sendActivity(presence)
        if (lastSyncedAccountStatus != resolvedStatus) {
            if (updateDiscordAccountStatus(apiClient, token, resolvedStatus, userAgent, superPropertiesBase64)) {
                lastSyncedAccountStatus = resolvedStatus
            }
        }
    }

    enum class Type(val value: Int) {
        PLAYING(0),
        STREAMING(1),
        LISTENING(2),
        WATCHING(3),
        COMPETING(5),
    }

    enum class StatusDisplayType(val value: Int) {
        NAME(0),
        STATE(1),
        DETAILS(2),
    }

    companion object {
        var lastGatewayError: String?
            get() = DiscordGateway.lastGatewayError
            set(value) { DiscordGateway.lastGatewayError = value }

        suspend fun getUserInfo(
            token: String,
            userAgent: String = "Discord-Android/314013;RNA",
            superPropertiesBase64: String? = null,
        ): Result<UserInfo> = runCatching {
            val client = HttpClient()
            try {
                val response = client.get("https://discord.com/api/v9/users/@me") {
                    header("Authorization", token.trim().removeSurrounding("\""))
                    header("User-Agent", userAgent)
                    if (superPropertiesBase64 != null) {
                        header("X-Super-Properties", superPropertiesBase64)
                    }
                }
                if (response.status == HttpStatusCode.Unauthorized) {
                    throw DiscordAuthException("Invalid or expired Discord token (401)")
                }
                if (!response.status.isSuccess()) {
                    throw IllegalStateException("Discord API error: HTTP ${response.status.value}")
                }
                val json = JSONObject(response.bodyAsText())
                val id = json.getString("id")
                val username = json.getString("username")
                val name = json.optString("global_name", username)
                val avatarHash = json.optString("avatar")
                val avatar = if (avatarHash.isNotEmpty() && avatarHash != "null") {
                    "https://cdn.discordapp.com/avatars/$id/$avatarHash.png"
                } else {
                    null
                }
                UserInfo(id, username, name, avatar)
            } finally {
                client.close()
            }
        }
    }
}

