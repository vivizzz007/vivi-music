/**
 * vivimusic Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */
package com.music.listenbrainz

import com.music.lastfm.models.PendingScrobble
import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.parameter
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.URLProtocol
import io.ktor.http.Url
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import java.io.File

data class ListenBrainzUser(val username: String)

object ListenBrainz {
    const val DEFAULT_API_ROOT = "https://api.listenbrainz.org/1"

    @Volatile
    var token: String? = null

    @Volatile
    var apiUrl: String = ""

    private val json = Json { ignoreUnknownKeys = true }

    private val client by lazy {
        HttpClient(OkHttp) {
            expectSuccess = false
        }
    }

    /** Returns the normalized API root for [input], [DEFAULT_API_ROOT] when blank, or null if not an http(s) URL. */
    fun normalizeApiRoot(input: String): String? {
        val trimmed = input.trim().trimEnd('/')
        if (trimmed.isEmpty()) return DEFAULT_API_ROOT
        val url = runCatching { Url(trimmed) }.getOrNull() ?: return null
        if (url.protocol != URLProtocol.HTTPS && url.protocol != URLProtocol.HTTP) return null
        if (url.host.isBlank() || !trimmed.startsWith("${url.protocol.name}://", ignoreCase = true)) return null
        return trimmed
    }

    private fun currentApiRoot(): String = normalizeApiRoot(apiUrl) ?: DEFAULT_API_ROOT

    suspend fun validateToken(
        token: String,
        apiRoot: String = currentApiRoot(),
    ): Result<ListenBrainzUser> = catchingApi {
        val cleanToken = token.trim()
        check(cleanToken.isNotEmpty()) { "ListenBrainz token is empty" }
        val response = client.get("$apiRoot/validate-token") {
            header(HttpHeaders.Authorization, "Token $cleanToken")
        }
        val body = parseResponse(response.status.value, response.bodyAsText())
        check(body["valid"]?.jsonPrimitive?.content == "true") { "ListenBrainz token is invalid" }
        val username = body["user_name"]?.jsonPrimitive?.content.orEmpty()
        check(username.isNotBlank()) { "ListenBrainz response is missing the username" }
        ListenBrainzUser(username)
    }

    suspend fun updateNowPlaying(
        artist: String,
        track: String,
        album: String? = null,
        duration: Int? = null,
    ): Result<Unit> = submit(
        listenType = "playing_now",
        listens = listOf(PendingScrobble(artist = artist, track = track, timestamp = 0L, album = album, duration = duration)),
        includeTimestamp = false,
    )

    suspend fun scrobble(scrobbles: List<PendingScrobble>): Result<Unit> {
        if (scrobbles.isEmpty()) return Result.success(Unit)
        val listenType = if (scrobbles.size == 1) "single" else "import"
        return submit(listenType = listenType, listens = scrobbles, includeTimestamp = true)
    }

    private suspend fun submit(
        listenType: String,
        listens: List<PendingScrobble>,
        includeTimestamp: Boolean,
    ): Result<Unit> = catchingApi {
        val activeToken = token?.trim().orEmpty()
        check(activeToken.isNotEmpty()) { "ListenBrainz token is empty" }

        val payload = buildJsonArray {
            listens.forEach { scrobble ->
                add(
                    buildJsonObject {
                        if (includeTimestamp) put("listened_at", scrobble.timestamp)
                        put(
                            "track_metadata",
                            buildJsonObject {
                                put("artist_name", scrobble.artist)
                                put("track_name", scrobble.track)
                                scrobble.album?.takeIf { it.isNotBlank() }?.let { put("release_name", it) }
                                put(
                                    "additional_info",
                                    buildJsonObject {
                                        scrobble.duration?.takeIf { it > 0 }?.let { put("duration_ms", it * 1000L) }
                                        put("submission_client", "vivimusic")
                                    },
                                )
                            },
                        )
                    },
                )
            }
        }

        val response = client.post("${currentApiRoot()}/submit-listens") {
            header(HttpHeaders.Authorization, "Token $activeToken")
            header(HttpHeaders.ContentType, ContentType.Application.Json)
            setBody(
                buildJsonObject {
                    put("listen_type", listenType)
                    put("payload", payload)
                }.toString(),
            )
        }
        val body = parseResponse(response.status.value, response.bodyAsText())
        check(body["status"]?.jsonPrimitive?.content == "ok") { "ListenBrainz rejected the listen" }
    }

    private const val CACHE_FILE_NAME = "listenbrainz_pending_scrobbles.json"

    private suspend fun lookupRecordingMbid(activeToken: String, artist: String, track: String): String {
        val response = client.get("${currentApiRoot()}/metadata/lookup/") {
            header(HttpHeaders.Authorization, "Token $activeToken")
            parameter("artist_name", artist)
            parameter("recording_name", track)
        }
        val body = parseResponse(response.status.value, response.bodyAsText())
        return body["recording_mbid"]?.jsonPrimitive?.content.orEmpty()
    }

    suspend fun setLoveStatus(
        artist: String,
        track: String,
        love: Boolean,
    ): Result<Unit> = catchingApi {
        val activeToken = token?.trim().orEmpty()
        check(activeToken.isNotEmpty()) { "ListenBrainz token is empty" }
        val mbid = lookupRecordingMbid(activeToken, artist, track).ifBlank {
            val primaryArtist = artist.substringBefore(",").trim()
            if (primaryArtist != artist && primaryArtist.isNotEmpty()) lookupRecordingMbid(activeToken, primaryArtist, track) else ""
        }
        check(mbid.isNotBlank()) { "No ListenBrainz recording MBID found" }
        val response = client.post("${currentApiRoot()}/feedback/recording-feedback") {
            header(HttpHeaders.Authorization, "Token $activeToken")
            header(HttpHeaders.ContentType, ContentType.Application.Json)
            setBody(
                buildJsonObject {
                    put("recording_mbid", mbid)
                    put("score", if (love) 1 else 0)
                }.toString(),
            )
        }
        val body = parseResponse(response.status.value, response.bodyAsText())
        check(body["status"]?.jsonPrimitive?.content == "ok") { "ListenBrainz rejected feedback" }
    }

    suspend fun scrobbleOrSave(filesDir: File, scrobble: PendingScrobble) {
        if (token == null) return
        if (scrobble(listOf(scrobble)).isFailure) {
            savePending(filesDir, scrobble)
        }
    }

    suspend fun savePending(filesDir: File, scrobble: PendingScrobble) = withContext(Dispatchers.IO) {
        runCatching {
            val file = File(filesDir, CACHE_FILE_NAME)
            val existing = if (file.exists()) json.decodeFromString<List<PendingScrobble>>(file.readText()) else emptyList()
            file.writeText(json.encodeToString(existing + scrobble))
        }
    }

    suspend fun flushPending(filesDir: File) = withContext(Dispatchers.IO) {
        val file = File(filesDir, CACHE_FILE_NAME)
        if (!file.exists()) return@withContext
        val cached = runCatching { json.decodeFromString<List<PendingScrobble>>(file.readText()) }.getOrDefault(emptyList())
        if (cached.isNotEmpty() && scrobble(cached).isSuccess) {
            file.delete()
        }
    }

    private fun parseResponse(statusCode: Int, body: String) =
        runCatching { json.parseToJsonElement(body).jsonObject }
            .getOrElse { throw IllegalStateException("ListenBrainz returned an invalid response (HTTP $statusCode)") }
            .also { jsonBody ->
                if (statusCode !in 200..299) {
                    val message = jsonBody["error"]?.jsonPrimitive?.content
                        ?: jsonBody["message"]?.jsonPrimitive?.content
                        ?: "ListenBrainz request failed (HTTP $statusCode)"
                    throw IllegalStateException(message)
                }
            }

    private suspend inline fun <T> catchingApi(crossinline block: suspend () -> T): Result<T> =
        try {
            Result.success(block())
        } catch (error: CancellationException) {
            throw error
        } catch (error: Throwable) {
            Result.failure(error)
        }
}

