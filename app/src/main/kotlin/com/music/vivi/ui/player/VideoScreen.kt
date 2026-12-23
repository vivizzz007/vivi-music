/**
 * vivimusic Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.music.vivi.ui.player

import android.graphics.Color as AndroidColor
import android.view.TextureView
import android.view.ViewGroup
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LoadingIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.VideoSize
import androidx.media3.ui.AspectRatioFrameLayout
import com.music.vivi.LocalPlayerConnection
import com.music.vivi.constants.VideoQuality
import com.music.vivi.constants.VideoQualityKey
import com.music.vivi.models.MediaMetadata
import com.music.vivi.utils.rememberEnumPreference
import com.music.vivi.utils.videomode.findMusicVideoId
import com.music.vivi.utils.videomode.resolveAdaptiveVideoMaxHeight
import com.music.vivi.utils.videomode.resolveVideoStream
import timber.log.Timber

private const val TAG = "VideoScreen"

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun VideoScreen(
    mediaMetadata: MediaMetadata?,
    isPlaying: Boolean,
    modifier: Modifier = Modifier,
    onUnavailable: () -> Unit = {},
) {
    val context = LocalContext.current
    val playerConnection = LocalPlayerConnection.current ?: return
    val musicService = playerConnection.service
    val activePlayer by musicService.playerFlow.collectAsState()
    val exoPlayer = activePlayer ?: playerConnection.player
    val videoId = mediaMetadata?.id
    val (videoQuality) = rememberEnumPreference(VideoQualityKey, defaultValue = VideoQuality.AUTO)
    val streamKey = "${videoId}_${videoQuality.name}"

    val hasActiveVideoTrack = exoPlayer.currentMediaItem?.mediaId == videoId &&
        exoPlayer.videoSize.width > 0 && exoPlayer.videoSize.height > 0
    val alreadyAttached = videoId != null &&
        musicService.hasAttachedVideo(videoId, streamKey) &&
        hasActiveVideoTrack
    var isLoading by remember(videoId) { mutableStateOf(!alreadyAttached && videoId != null) }
    var isVideoReady by remember(videoId) { mutableStateOf(alreadyAttached) }
    val currentVideoId by rememberUpdatedState(videoId)
    val currentStreamKey by rememberUpdatedState(streamKey)
    val currentOnUnavailable by rememberUpdatedState(onUnavailable)
    var videoAspectRatio by remember(videoId) {
        val size = exoPlayer.videoSize
        val initial = if (alreadyAttached && size.width > 0 && size.height > 0) {
            (size.width * size.pixelWidthHeightRatio) / size.height
        } else {
            16f / 9f
        }
        mutableFloatStateOf(initial)
    }
    var textureViewRef by remember { mutableStateOf<TextureView?>(null) }

    LaunchedEffect(videoId, videoQuality) {
        if (videoId.isNullOrBlank()) {
            isLoading = false
            onUnavailable()
            return@LaunchedEffect
        }
        // Single ExoPlayer keeps playing seamlessly across portrait/landscape rotations.
        val isTrackRenderingVideo = exoPlayer.currentMediaItem?.mediaId == videoId &&
            exoPlayer.videoSize.width > 0 && exoPlayer.videoSize.height > 0
        if (musicService.hasAttachedVideo(videoId, streamKey) && isTrackRenderingVideo) {
            isLoading = false
            isVideoReady = true
            return@LaunchedEffect
        }

        isLoading = true
        isVideoReady = false
        val targetHeight = if (videoQuality == VideoQuality.AUTO) {
            resolveAdaptiveVideoMaxHeight(context)
        } else {
            videoQuality.maxHeight
        }
        val targetVideoId = mediaMetadata?.let { findMusicVideoId(it) } ?: videoId
        val primaryStream = resolveVideoStream(targetVideoId, maxHeight = targetHeight)
        val offlineTarget = if (primaryStream == null) musicService.findCachedVideoStream(targetVideoId) else null
        val fallbackOnline = if (primaryStream == null && offlineTarget == null && targetVideoId != videoId) {
            resolveVideoStream(videoId, maxHeight = targetHeight)
        } else null
        val offlineOriginal = if (primaryStream == null && offlineTarget == null && fallbackOnline == null && targetVideoId != videoId) {
            musicService.findCachedVideoStream(videoId)
        } else null
        val stream = primaryStream ?: offlineTarget ?: fallbackOnline ?: offlineOriginal
        val effectiveVideoId = if (primaryStream != null || offlineTarget != null) targetVideoId else videoId
        isLoading = false
        if (stream == null) {
            musicService.attachVideoStream(videoId, null, null, null)
            onUnavailable()
            return@LaunchedEffect
        }
        // Merge video directly onto MusicService.player — one clock, 0ms lip-sync drift.
        musicService.attachVideoStream(
            originalMediaId = videoId,
            targetVideoId = if (effectiveVideoId != videoId) effectiveVideoId else null,
            stream = stream,
            key = streamKey,
            onFailed = { currentOnUnavailable() },
        )
    }

    // Video mode: pre-resolve next track's video into cache for instant crossfade/Next transitions.
    LaunchedEffect(videoId, videoQuality, isVideoReady) {
        if (!isVideoReady) return@LaunchedEffect
        val nextMeta = playerConnection.getNextMediaMetadata() ?: return@LaunchedEffect
        val nextHeight = if (videoQuality == VideoQuality.AUTO) {
            resolveAdaptiveVideoMaxHeight(context)
        } else {
            videoQuality.maxHeight
        }
        val nextVideoId = findMusicVideoId(nextMeta) ?: nextMeta.id
        resolveVideoStream(nextVideoId, maxHeight = nextHeight)
    }
    // End video mode

    DisposableEffect(exoPlayer) {
        val listener = object : Player.Listener {
            override fun onRenderedFirstFrame() {
                isVideoReady = true
            }

            override fun onVideoSizeChanged(videoSize: VideoSize) {
                if (videoSize.width > 0 && videoSize.height > 0) {
                    videoAspectRatio = (videoSize.width * videoSize.pixelWidthHeightRatio) / videoSize.height
                }
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                val vid = currentVideoId
                val hasVideoSize = exoPlayer.videoSize.width > 0 && exoPlayer.videoSize.height > 0
                if (playbackState == Player.STATE_READY && vid != null &&
                    musicService.hasAttachedVideo(vid, currentStreamKey) && hasVideoSize
                ) {
                    isVideoReady = true
                }
            }

            override fun onPlayerError(error: PlaybackException) {
                Timber.tag(TAG).e(error, "Video playback error")
                currentVideoId?.let { musicService.attachVideoStream(it, null, null, null) }
                currentOnUnavailable()
            }
        }
        exoPlayer.addListener(listener)
        textureViewRef?.let { exoPlayer.setVideoTextureView(it) }
        onDispose {
            exoPlayer.removeListener(listener)
            textureViewRef?.let { exoPlayer.clearVideoTextureView(it) }
        }
    }

    val videoAlpha by animateFloatAsState(
        targetValue = if (isVideoReady) 1f else 0f,
        animationSpec = tween(durationMillis = if (alreadyAttached) 0 else 200),
        label = "videoFadeIn",
    )

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black),
    ) {
        AndroidView(
            factory = { viewContext ->
                AspectRatioFrameLayout(viewContext).apply {
                    layoutParams = ViewGroup.LayoutParams(MATCH_PARENT, MATCH_PARENT)
                    resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                    setAspectRatio(videoAspectRatio)
                    val textureView = TextureView(viewContext).apply {
                        layoutParams = ViewGroup.LayoutParams(MATCH_PARENT, MATCH_PARENT)
                    }
                    textureViewRef = textureView
                    addView(textureView)
                    exoPlayer.setVideoTextureView(textureView)
                    setBackgroundColor(AndroidColor.BLACK)
                }
            },
            update = { view ->
                if (videoAspectRatio > 0f) {
                    view.setAspectRatio(videoAspectRatio)
                }
            },
            modifier = Modifier.alpha(videoAlpha),
        )

        if (isLoading || !isVideoReady) {
            LoadingIndicator(
                color = Color.White,
                modifier = Modifier.size(36.dp),
            )
        }
    }
}
