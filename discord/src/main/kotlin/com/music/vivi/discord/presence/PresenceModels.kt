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
package com.music.vivi.discord.presence

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class Presence(
    @SerialName("activities") val activities: List<Activity?>?,
    @SerialName("afk") val afk: Boolean? = true,
    @SerialName("since") val since: Long? = 0L,
    @SerialName("status") val status: String? = "online",
)

@Serializable
data class Activity(
    @SerialName("name") val name: String?,
    @SerialName("state") val state: String? = null,
    @SerialName("state_url") val stateUrl: String? = null,
    @SerialName("details") val details: String? = null,
    @SerialName("details_url") val detailsUrl: String? = null,
    @SerialName("type") val type: Int? = 0,
    @SerialName("status_display_type") val statusDisplayType: Int? = 0,
    @SerialName("timestamps") val timestamps: Timestamps? = null,
    @SerialName("assets") val assets: Assets? = null,
    @SerialName("buttons") val buttons: List<String?>? = null,
    @SerialName("metadata") val metadata: Metadata? = null,
    @SerialName("application_id") val applicationId: String? = null,
    @SerialName("url") val url: String? = null,
)

@Serializable
data class Assets(
    @SerialName("large_image") val largeImage: String? = null,
    @SerialName("small_image") val smallImage: String? = null,
    @SerialName("large_text") val largeText: String? = null,
    @SerialName("small_text") val smallText: String? = null,
)

@Serializable
data class Timestamps(
    @SerialName("start") val start: Long? = null,
    @SerialName("end") val end: Long? = null,
)

@Serializable
data class Metadata(
    @SerialName("button_urls") val buttonUrls: List<String?>? = null,
)

