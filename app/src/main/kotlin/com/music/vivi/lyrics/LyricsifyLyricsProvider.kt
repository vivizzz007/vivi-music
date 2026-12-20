/**
 * vivimusic Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */
package com.music.vivi.lyrics

import android.content.Context
import androidx.datastore.preferences.core.edit
import com.music.lyricsify.CloudflareVerificationRequiredException
import com.music.lyricsify.Lyricsify
import com.music.vivi.constants.EnableLyricsifyKey
import com.music.vivi.constants.LyricsifySessionKey
import com.music.vivi.utils.dataStore
import com.music.vivi.utils.get
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
data class LyricsifySession(
    val cookie: String = "",
    val userAgent: String = "",
    val expired: Boolean = false,
)

object LyricsifyLyricsProvider : LyricsProvider {
    override val name = "Lyricsify"

    private val json = Json { ignoreUnknownKeys = true }

    @Volatile
    private var appContext: Context? = null

    fun parseSession(raw: String): LyricsifySession =
        if (raw.isBlank()) {
            LyricsifySession()
        } else {
            runCatching { json.decodeFromString<LyricsifySession>(raw) }.getOrDefault(LyricsifySession())
        }

    fun encodeSession(session: LyricsifySession): String = json.encodeToString(session)

    override fun isEnabled(context: Context): Boolean {
        appContext = context.applicationContext
        return context.dataStore[EnableLyricsifyKey] ?: false
    }

    override suspend fun getLyrics(
        id: String,
        title: String,
        artist: String,
        duration: Int,
        album: String?,
    ): Result<String> {
        val ctx = appContext
        val session = parseSession(ctx?.dataStore?.get(LyricsifySessionKey).orEmpty())

        val result = Lyricsify.getLyrics(
            title = title,
            artist = artist,
            duration = duration,
            cookie = session.cookie.takeIf { it.isNotBlank() },
            userAgent = session.userAgent.takeIf { it.isNotBlank() },
        )

        if (ctx != null) {
            result.onFailure { error ->
                if (error is CloudflareVerificationRequiredException && !session.expired) {
                    ctx.dataStore.edit { prefs ->
                        prefs[LyricsifySessionKey] = encodeSession(session.copy(expired = true))
                    }
                }
            }.onSuccess {
                if (session.expired) {
                    ctx.dataStore.edit { prefs ->
                        prefs[LyricsifySessionKey] = encodeSession(session.copy(expired = false))
                    }
                }
            }
        }

        return result
    }

    override suspend fun getAllLyrics(
        id: String,
        title: String,
        artist: String,
        duration: Int,
        album: String?,
        callback: (String) -> Unit,
    ) {
        val ctx = appContext
        val session = parseSession(ctx?.dataStore?.get(LyricsifySessionKey).orEmpty())
        var gotAny = false

        val result = Lyricsify.getAllLyrics(
            title = title,
            artist = artist,
            duration = duration,
            cookie = session.cookie.takeIf { it.isNotBlank() },
            userAgent = session.userAgent.takeIf { it.isNotBlank() },
        ) { lyrics ->
            gotAny = true
            callback(lyrics)
        }

        if (ctx != null) {
            result.onFailure { error ->
                if (error is CloudflareVerificationRequiredException && !session.expired) {
                    ctx.dataStore.edit { prefs ->
                        prefs[LyricsifySessionKey] = encodeSession(session.copy(expired = true))
                    }
                }
            }.onSuccess {
                if (gotAny && session.expired) {
                    ctx.dataStore.edit { prefs ->
                        prefs[LyricsifySessionKey] = encodeSession(session.copy(expired = false))
                    }
                }
            }
        }
    }
}
