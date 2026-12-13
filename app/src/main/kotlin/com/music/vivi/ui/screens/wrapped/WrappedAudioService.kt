/**
 * vivimusic Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.music.vivi.ui.screens.wrapped

import android.content.Context
import android.net.ConnectivityManager
import android.net.Uri
import androidx.core.net.toUri
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import com.music.vivi.R
import com.music.vivi.constants.AudioQuality
import com.music.vivi.utils.YTPlayerUtils
import com.music.vivi.utils.dataStore
import com.music.vivi.utils.get
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import timber.log.Timber
import java.util.concurrent.ConcurrentHashMap

class WrappedAudioService(
    private val context: Context,
) {
    private val scope = CoroutineScope(Dispatchers.Main + SupervisorJob())
    private val connectivityManager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
    private var player: ExoPlayer? = null
    private var preloadedPlayer: ExoPlayer? = null
    private var preloadedMediaId: String? = null
    private var playbackJob: Job? = null
    private var preloadJob: Job? = null
    private val uriCache = ConcurrentHashMap<String, Uri>()
    private val prefetchJobs = ConcurrentHashMap<String, Job>()

    private val _isMuted = MutableStateFlow(true)
    val isMuted = _isMuted.asStateFlow()

    private fun createPlayer(): ExoPlayer = ExoPlayer.Builder(context).build().apply {
        volume = if (_isMuted.value) 0f else 1f
        addListener(object : Player.Listener {
            override fun onPlayerError(error: androidx.media3.common.PlaybackException) {
                Timber.tag("WrappedAudioService").e(error, "Player error")
            }
        })
    }

    private fun initPlayer() {
        if (player == null) {
            player = createPlayer()
        }
    }

    fun toggleMute() {
        _isMuted.value = !_isMuted.value
        val vol = if (_isMuted.value) 0f else 1f
        player?.volume = vol
        preloadedPlayer?.volume = vol
    }

    fun prefetchTracks(songIds: Collection<String?>) {
        songIds.filterNotNull().distinct().forEach { songId ->
            if (uriCache.containsKey(songId) || prefetchJobs.containsKey(songId)) return@forEach
            prefetchJobs[songId] = scope.launch {
                try {
                    getSongUri(songId)
                } finally {
                    prefetchJobs.remove(songId)
                }
            }
        }
    }

    fun preloadNext(songId: String?) {
        val targetMediaId = songId ?: "fallback"
        if (player?.currentMediaItem?.mediaId == targetMediaId || preloadedMediaId == targetMediaId) {
            return
        }
        preloadJob?.cancel()
        preloadJob = scope.launch {
            try {
                val songUri = getSongUri(songId)
                withContext(Dispatchers.Main) {
                    if (preloadedPlayer == null) {
                        preloadedPlayer = createPlayer()
                    }
                    val nextPlayer = preloadedPlayer ?: return@withContext
                    val mediaItem = MediaItem.Builder()
                        .setUri(songUri)
                        .setMediaId(targetMediaId)
                        .build()
                    nextPlayer.playWhenReady = false
                    nextPlayer.setMediaItem(mediaItem)
                    nextPlayer.prepare()
                    if (songId != null && songId != "2-p9DM2Xvsc") {
                        nextPlayer.seekTo(30_000)
                    } else {
                        nextPlayer.seekTo(0)
                    }
                    preloadedMediaId = targetMediaId
                }
            } catch (e: Exception) {
                Timber.tag("WrappedAudioService").e(e, "Error preloading next track")
            }
        }
    }

    suspend fun prepareTrack(songId: String?) {
        initPlayer()
        val songUri = getSongUri(songId)
        withContext(Dispatchers.Main) {
            val mediaItem = MediaItem.Builder()
                .setUri(songUri)
                .setMediaId(songId ?: "fallback")
                .build()
            player?.setMediaItem(mediaItem)
            player?.prepare()
        }
    }

    fun playTrack(songId: String?) {
        val targetMediaId = songId ?: "fallback"
        if (player?.currentMediaItem?.mediaId == targetMediaId) {
            Timber.tag("WrappedAudioService").d("Track $targetMediaId is already loaded or playing.")
            if (player?.isPlaying == false) player?.play()
            return
        }

        // Instant swap if the track was already pre-buffered in preloadedPlayer
        if (preloadedMediaId == targetMediaId && preloadedPlayer != null) {
            playbackJob?.cancel()
            val oldPlayer = player
            oldPlayer?.pause()
            player = preloadedPlayer
            preloadedPlayer = oldPlayer
            preloadedMediaId = oldPlayer?.currentMediaItem?.mediaId
            player?.volume = if (_isMuted.value) 0f else 1f
            player?.play()
            return
        }

        playbackJob?.cancel()
        playbackJob = scope.launch {
            try {
                prepareTrack(songId)
                withContext(Dispatchers.Main) {
                    if (songId != null && songId != "2-p9DM2Xvsc") {
                        player?.seekTo(30_000)
                    } else {
                        player?.seekTo(0)
                    }
                    player?.play()
                    player?.volume = if (_isMuted.value) 0f else 1f
                }
            } catch (e: Exception) {
                Timber.tag("WrappedAudioService").e(e, "Error during playback preparation")
            }
        }
    }

    private suspend fun getSongUri(songId: String?): Uri {
        val fallbackUri = "android.resource://${context.packageName}/${R.raw.wrapped_theme}".toUri()
        if (songId == null) {
            Timber.tag("WrappedAudio").i("No song ID provided, using fallback audio.")
            return fallbackUri
        }
        uriCache[songId]?.let { return it }

        return try {
            val audioQuality = context.dataStore.get(com.music.vivi.constants.AudioQualityKey).let {
                AudioQuality.valueOf(it ?: AudioQuality.AUTO.name)
            }
            val playbackData = withContext(Dispatchers.IO) {
                YTPlayerUtils.playerResponseForPlayback(
                    videoId = songId,
                    audioQuality = audioQuality,
                    connectivityManager = connectivityManager,
                ).getOrNull()
            }
            val streamUrl = playbackData?.streamUrl
            if (streamUrl.isNullOrBlank()) {
                Timber.tag("WrappedAudio")
                    .w("Resolved URL for $songId is null or blank. Using fallback.")
                fallbackUri
            } else {
                streamUrl.toUri().also { uriCache[songId] = it }
            }
        } catch (e: Exception) {
            Timber.tag("WrappedAudio").e(e, "Failed to resolve URL for $songId. Using fallback.")
            fallbackUri
        }
    }

    fun pause() {
        player?.pause()
    }

    fun resume() {
        player?.play()
    }

    fun release() {
        playbackJob?.cancel()
        preloadJob?.cancel()
        prefetchJobs.values.forEach { it.cancel() }
        prefetchJobs.clear()
        uriCache.clear()
        player?.release()
        player = null
        preloadedPlayer?.release()
        preloadedPlayer = null
        preloadedMediaId = null
        Timber.tag("WrappedAudioService").d("Player released.")
    }
}
