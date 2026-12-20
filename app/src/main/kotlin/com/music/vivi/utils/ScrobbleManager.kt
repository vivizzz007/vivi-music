/**
 * vivimusic Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.music.vivi.utils

import android.content.Context
import com.music.lastfm.LastFM
import com.music.lastfm.models.PendingScrobble
import com.music.listenbrainz.ListenBrainz
import com.music.vivi.constants.EnableLastFMScrobblingKey
import com.music.vivi.constants.EnableListenBrainzScrobblingKey
import com.music.vivi.constants.LastFMUseSendLikes
import com.music.vivi.constants.ListenBrainzApiUrlKey
import com.music.vivi.constants.ListenBrainzTokenKey
import com.music.vivi.constants.ListenBrainzUseNowPlayingKey
import com.music.vivi.constants.ListenBrainzUseSendLikesKey
import com.music.vivi.models.MediaMetadata
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.min

class ScrobbleManager(
    private val context: Context,
    private val scope: CoroutineScope,
    var minSongDuration: Int = 30,
    var scrobbleDelayPercent: Float = 0.5f,
    var scrobbleDelaySeconds: Int = 50,
    private val isSongLiked: suspend (String) -> Boolean = { false }
) {
    private var scrobbleJob: Job? = null
    private var prefsJob: Job? = null
    private var scrobbleRemainingMillis: Long = 0L
    private var scrobbleTimerStartedAt: Long = 0L
    private var songStartedAt: Long = 0L
    private var songStarted = false
    var useNowPlaying = true
    private var lastFmEnabled = false
    private var lastFmSendLikes = false
    private var listenBrainzEnabled = false
    private var listenBrainzUseNowPlaying = false
    private var listenBrainzSendLikes = false

    init {
        prefsJob = scope.launch {
            var flushedOnStart = false
            context.dataStore.data.collect { prefs ->
                lastFmEnabled = prefs[EnableLastFMScrobblingKey] ?: false
                lastFmSendLikes = prefs[LastFMUseSendLikes] ?: false
                listenBrainzEnabled = prefs[EnableListenBrainzScrobblingKey] ?: false
                listenBrainzUseNowPlaying = prefs[ListenBrainzUseNowPlayingKey] ?: false
                listenBrainzSendLikes = prefs[ListenBrainzUseSendLikesKey] ?: false
                ListenBrainz.token = (prefs[ListenBrainzTokenKey] ?: "").ifEmpty { null }
                ListenBrainz.apiUrl = prefs[ListenBrainzApiUrlKey] ?: ""
                if (!flushedOnStart && listenBrainzEnabled && ListenBrainz.token != null) {
                    flushedOnStart = true
                    ListenBrainz.flushPending(context.filesDir)
                }
            }
        }
    }

    fun destroy() {
        prefsJob?.cancel()
        scrobbleJob?.cancel()
        scrobbleRemainingMillis = 0L
        scrobbleTimerStartedAt = 0L
        songStartedAt = 0L
        songStarted = false
    }

    fun onSongStart(metadata: MediaMetadata?, duration: Long? = null) {
        if (metadata == null) return
        songStartedAt = System.currentTimeMillis() / 1000
        songStarted = true
        startScrobbleTimer(metadata, duration)
        if (useNowPlaying || listenBrainzUseNowPlaying) {
            updateNowPlaying(metadata)
        }
    }

    fun onSongResume(metadata: MediaMetadata) {
        resumeScrobbleTimer(metadata)
    }

    fun onSongPause() {
        pauseScrobbleTimer()
    }

    fun onSongStop() {
        stopScrobbleTimer()
        songStarted = false
    }

    private fun startScrobbleTimer(metadata: MediaMetadata, duration: Long? = null) {
        scrobbleJob?.cancel()
        val duration = duration?.toInt()?.div(1000) ?: metadata.duration

        if (duration <= minSongDuration) return

        val threshold = duration * 1000L * scrobbleDelayPercent
        scrobbleRemainingMillis = min(threshold.toLong(), scrobbleDelaySeconds * 1000L)

        if (scrobbleRemainingMillis <= 0) {
            scrobbleSong(metadata)
            return
        }
        scrobbleTimerStartedAt = System.currentTimeMillis()
        scrobbleJob = scope.launch {
            delay(scrobbleRemainingMillis)
            scrobbleSong(metadata)
            scrobbleJob = null
        }
    }

    private fun pauseScrobbleTimer() {
        scrobbleJob?.cancel()
        if (scrobbleTimerStartedAt != 0L) {
            val elapsed = System.currentTimeMillis() - scrobbleTimerStartedAt
            scrobbleRemainingMillis -= elapsed
            if (scrobbleRemainingMillis < 0) scrobbleRemainingMillis = 0
            scrobbleTimerStartedAt = 0L
        } else {
        }
    }

    private fun resumeScrobbleTimer(metadata: MediaMetadata) {
        if (scrobbleRemainingMillis <= 0) return
        scrobbleJob?.cancel()
        scrobbleTimerStartedAt = System.currentTimeMillis()
        scrobbleJob = scope.launch {
            delay(scrobbleRemainingMillis)
            scrobbleSong(metadata)
            scrobbleJob = null
        }
    }

    private fun stopScrobbleTimer() {
        scrobbleJob?.cancel()
        scrobbleJob = null
        scrobbleRemainingMillis = 0
    }

    private fun scrobbleSong(metadata: MediaMetadata) {
        if (lastFmEnabled) {
            scope.launch {
                if (LastFM.sessionKey == null) return@launch
                val pending = PendingScrobble(
                    artist = metadata.artists.joinToString { it.name },
                    track = metadata.title,
                    duration = metadata.duration,
                    timestamp = songStartedAt,
                    album = metadata.album?.title,
                )
                val result = LastFM.scrobble(listOf(pending))
                if (result.isFailure) {
                    ScrobbleCache.save(context, pending)
                }
                if (lastFmSendLikes && (metadata.liked || isSongLiked(metadata.id))) {
                    LastFM.setLoveStatus(artist = pending.artist, track = pending.track, love = true)
                }
            }
        }
        if (listenBrainzEnabled) {
            scope.launch {
                val pending = PendingScrobble(
                    artist = metadata.artists.joinToString { it.name },
                    track = metadata.title,
                    duration = metadata.duration,
                    timestamp = songStartedAt,
                    album = metadata.album?.title,
                )
                ListenBrainz.scrobbleOrSave(context.filesDir, pending)
                if (listenBrainzSendLikes && (metadata.liked || isSongLiked(metadata.id))) {
                    ListenBrainz.setLoveStatus(artist = pending.artist, track = pending.track, love = true)
                }
            }
        }
    }

    private fun updateNowPlaying(metadata: MediaMetadata) {
        if (lastFmEnabled && useNowPlaying) {
            scope.launch {
                if (LastFM.sessionKey == null) return@launch
                LastFM.updateNowPlaying(
                    artist = metadata.artists.joinToString { it.name },
                    track = metadata.title,
                    album = metadata.album?.title,
                    duration = metadata.duration
                )
            }
        }
        if (listenBrainzEnabled && listenBrainzUseNowPlaying && ListenBrainz.token != null) {
            scope.launch {
                ListenBrainz.updateNowPlaying(
                    artist = metadata.artists.joinToString { it.name },
                    track = metadata.title,
                    album = metadata.album?.title,
                    duration = metadata.duration
                )
            }
        }
    }

    fun onPlayerStateChanged(isPlaying: Boolean, metadata: MediaMetadata?, duration: Long? = null) {
        if (metadata == null) return
        if (isPlaying) {
            if (!songStarted) {
                onSongStart(metadata, duration)
            } else {
                onSongResume(metadata)
            }
        } else {
            onSongPause()
        }
    }
}
