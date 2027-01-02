/**
 * vivimusic Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

@file:Suppress("DEPRECATION")

package com.music.vivi.playback

import android.app.ForegroundServiceStartNotAllowedException
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.database.SQLException
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.audiofx.AudioEffect
import android.media.audiofx.LoudnessEnhancer
import android.net.ConnectivityManager
import android.os.Binder
import android.os.Build
import android.os.SystemClock
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.getSystemService
import androidx.core.net.toUri
import androidx.datastore.preferences.core.edit
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.Player.EVENT_POSITION_DISCONTINUITY
import androidx.media3.common.Player.EVENT_TIMELINE_CHANGED
import androidx.media3.common.Player.REPEAT_MODE_ALL
import androidx.media3.common.Player.REPEAT_MODE_OFF
import androidx.media3.common.Player.REPEAT_MODE_ONE
import androidx.media3.common.Player.STATE_IDLE
import androidx.media3.common.Timeline
import androidx.media3.common.audio.SonicAudioProcessor
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.HttpDataSource
import androidx.media3.datasource.ResolvingDataSource
import androidx.media3.datasource.cache.CacheDataSource
import androidx.media3.datasource.cache.CacheDataSource.FLAG_IGNORE_CACHE_ON_ERROR
import androidx.media3.datasource.cache.CacheWriter
import androidx.media3.datasource.cache.SimpleCache
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.common.Format
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.Renderer
import androidx.media3.exoplayer.analytics.AnalyticsListener
import androidx.media3.exoplayer.analytics.PlaybackStats
import androidx.media3.exoplayer.analytics.PlaybackStatsListener
import androidx.media3.exoplayer.audio.AudioRendererEventListener
import androidx.media3.exoplayer.audio.AudioSink
import androidx.media3.exoplayer.audio.DefaultAudioSink
import androidx.media3.exoplayer.audio.MediaCodecAudioRenderer
import androidx.media3.exoplayer.audio.SilenceSkippingAudioProcessor
import androidx.media3.exoplayer.mediacodec.MediaCodecSelector
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
// Video mode: single-player MergingMediaSource support
import androidx.media3.exoplayer.source.MediaSource
import androidx.media3.exoplayer.source.MergingMediaSource
// End video mode
import androidx.media3.exoplayer.source.ShuffleOrder.DefaultShuffleOrder
import androidx.media3.extractor.ExtractorsFactory
import androidx.media3.extractor.mkv.MatroskaExtractor
import androidx.media3.extractor.mp4.FragmentedMp4Extractor
import androidx.media3.extractor.mp4.Mp4Extractor
import androidx.media3.session.CommandButton
import androidx.media3.session.DefaultMediaNotificationProvider
import androidx.media3.session.MediaController
import androidx.media3.session.MediaLibraryService
import androidx.media3.session.MediaSession
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.MoreExecutors
import com.music.innertube.YouTube
import com.music.innertube.SmartDns
import com.music.innertube.models.SongItem
import com.music.innertube.models.WatchEndpoint
import com.music.innertube.pages.RadioChip
import com.music.lastfm.LastFM
import com.music.lastfm.models.PendingFavorite
import com.music.listenbrainz.ListenBrainz
import com.music.vivi.MainActivity
import com.music.vivi.R
import com.music.vivi.constants.AudioNormalizationKey
import com.music.vivi.constants.AdaptiveNetworkStreamingKey
import com.music.vivi.constants.AudioOffload
import com.music.vivi.constants.AudioTrackPlaybackParamsKey
import com.music.vivi.constants.MaxMusicVideoCacheSizeKey
import com.music.vivi.constants.PlaybackPitchKey
import com.music.vivi.constants.PlaybackTempoKey
import com.music.vivi.constants.AudioQualityKey
import com.music.vivi.constants.AutoDownloadOnLikeKey
import com.music.vivi.constants.AutoLoadMoreKey
import com.music.vivi.constants.AutoSkipNextOnErrorKey
import com.music.vivi.constants.CrossfadeCurve
import com.music.vivi.constants.CrossfadeCurveKey
import com.music.vivi.constants.CrossfadeDurationKey
import com.music.vivi.constants.CrossfadeEnabledKey
import com.music.vivi.constants.CrossfadeGaplessKey
import com.music.vivi.constants.CrossfadeManualSkipKey
import com.music.vivi.constants.DisableLoadMoreWhenRepeatAllKey
import android.os.Handler
import android.os.Looper
import android.widget.Toast
import com.music.vivi.constants.DiscordActivityNameKey
import com.music.vivi.constants.DiscordActivityTypeKey
import com.music.vivi.constants.DiscordAdvancedModeKey
import com.music.vivi.constants.DiscordButton1TextKey
import com.music.vivi.constants.DiscordButton1VisibleKey
import com.music.vivi.constants.DiscordButton2TextKey
import com.music.vivi.constants.DiscordButton2VisibleKey
import com.music.vivi.constants.DiscordStatusKey
import com.music.vivi.constants.DiscordTokenKey
import com.music.vivi.constants.DiscordUseDetailsKey
import com.music.vivi.constants.EnableDiscordRPCKey
import com.music.vivi.constants.EnableLastFMScrobblingKey
import com.music.vivi.constants.EnableListenBrainzScrobblingKey
import com.music.vivi.constants.HideExplicitKey
import com.music.vivi.constants.HideVideoSongsKey
import com.music.vivi.constants.HistoryDuration
import com.music.vivi.constants.LastFMSessionKey
import com.music.vivi.constants.LastFMUseNowPlaying
import com.music.vivi.constants.StopMusicOnTaskClearKey
import com.music.vivi.constants.MediaSessionConstants.CommandToggleLike
import com.music.vivi.constants.MediaSessionConstants.CommandToggleRepeatMode
import com.music.vivi.constants.MediaSessionConstants.CommandToggleShuffle
import com.music.vivi.constants.MediaSessionConstants.CommandToggleStartRadio
import com.music.vivi.constants.PauseListenHistoryKey
import com.music.vivi.constants.PauseOnMute
import com.music.vivi.constants.PersistentQueueKey
import com.music.vivi.constants.PersistentShuffleAcrossQueuesKey
import com.music.vivi.constants.PlayerVolumeKey
import com.music.vivi.constants.RememberShuffleAndRepeatKey
import com.music.vivi.constants.RepeatModeKey
import com.music.vivi.constants.ResumeOnBluetoothConnectKey
import com.music.vivi.constants.ScrobbleDelayPercentKey
import com.music.vivi.constants.ScrobbleDelaySecondsKey
import com.music.vivi.constants.ScrobbleMinSongDurationKey
import com.music.vivi.constants.ShowLyricsKey
import com.music.vivi.constants.ShuffleModeKey
import com.music.vivi.constants.ShufflePlaylistFirstKey
import com.music.vivi.constants.PreventDuplicateTracksInQueueKey
import com.music.vivi.constants.SimilarContent
import com.music.vivi.constants.SkipSilenceInstantKey
import com.music.vivi.constants.SkipSilenceKey
import com.music.vivi.constants.EnableSponsorBlockKey
import com.music.vivi.constants.SponsorBlockServerUrlKey
import com.music.vivi.constants.SponsorBlockSkipNonMusicKey
import com.music.vivi.constants.SponsorBlockSkipSponsorKey
import com.music.vivi.constants.SponsorBlockSkipSelfPromoKey
import com.music.vivi.constants.SponsorBlockSkipInteractionKey
import com.music.vivi.constants.SponsorBlockSkipIntroOutroKey
import com.music.vivi.constants.SponsorBlockSkipPreviewFillerKey
import com.music.vivi.constants.SponsorBlockShowToastKey
import com.music.vivi.sponsorblock.SponsorBlockApi
import com.music.vivi.sponsorblock.SponsorSegment
import com.music.vivi.constants.IpVersionKey
import com.music.innertube.models.IpVersion
import okhttp3.Dns
import java.net.InetAddress
import java.net.Inet4Address
import java.net.Inet6Address
import com.music.vivi.db.MusicDatabase
import com.music.vivi.db.entities.Event
import com.music.vivi.db.entities.FormatEntity
import com.music.vivi.db.entities.LyricsEntity
import com.music.vivi.db.entities.RelatedSongMap
import com.music.vivi.db.entities.Song
import com.music.vivi.di.DownloadCache
import com.music.vivi.di.MotionArtworkCache
import com.music.vivi.di.MusicVideoCache
import com.music.vivi.di.PlayerCache
import com.music.vivi.di.SpotifyCanvasCache
import com.music.vivi.eq.EqualizerService
import com.music.vivi.eq.audio.CustomEqualizerAudioProcessor
import com.music.vivi.eq.data.EQProfileRepository
import com.music.vivi.extensions.SilentHandler
import com.music.vivi.extensions.collect
import com.music.vivi.extensions.collectLatest
import com.music.vivi.extensions.currentMetadata
import com.music.vivi.extensions.findNextMediaItemById
import com.music.vivi.extensions.mediaItems
import com.music.vivi.extensions.metadata
import com.music.vivi.extensions.setOffloadEnabled
import com.music.vivi.extensions.toEnum
import com.music.vivi.extensions.toMediaItem
import com.music.vivi.extensions.toPersistQueue
import com.music.vivi.extensions.toQueue
import com.music.vivi.lyrics.LyricsHelper
import com.music.vivi.models.MediaMetadata
import com.music.vivi.models.PersistPlayerState
import com.music.vivi.models.PersistQueue
import com.music.vivi.models.toMediaMetadata
import com.music.vivi.playback.audio.SilenceDetectorAudioProcessor
import com.music.vivi.playback.queues.EmptyQueue
import com.music.vivi.playback.queues.ListQueue
import com.music.vivi.playback.queues.Queue
import com.music.vivi.playback.queues.YouTubeQueue
import com.music.vivi.playback.queues.filterExplicit
import com.music.vivi.playback.queues.filterVideoSongs
import com.music.vivi.utils.CoilBitmapLoader
import com.music.vivi.utils.DiscordRPC
import com.music.vivi.utils.InnerTubeXPlayer
import com.music.vivi.utils.NetworkStreamingProfile
import com.music.vivi.utils.NetworkConnectivityObserver
import com.music.vivi.utils.FavoriteCache
import com.music.vivi.utils.ScrobbleCache
import com.music.vivi.utils.ScrobbleManager
import com.music.vivi.utils.SyncUtils
import com.music.vivi.utils.YTPlayerUtils
import com.music.vivi.utils.videomode.ResolvedVideoStream
import com.music.vivi.utils.videomode.getCachedVideoStream
import com.music.vivi.utils.dataStore
import com.music.vivi.utils.get
import com.music.vivi.utils.reportException
import com.music.vivi.widget.vivimusicWidgetManager
import com.music.vivi.widget.MusicWidgetReceiver
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.distinctUntilChangedBy
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.plus
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import timber.log.Timber
import java.io.ObjectInputStream
import java.io.ObjectOutputStream
import java.time.LocalDateTime
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import kotlin.coroutines.coroutineContext
import kotlin.math.pow
import kotlin.time.Duration.Companion.seconds

private const val INSTANT_SILENCE_SKIP_STEP_MS = 15_000L
private const val INSTANT_SILENCE_SKIP_SETTLE_MS = 350L

@OptIn(ExperimentalCoroutinesApi::class, FlowPreview::class)
@androidx.annotation.OptIn(UnstableApi::class)
@AndroidEntryPoint
class MusicService :
    MediaLibraryService(),
    Player.Listener,
    PlaybackStatsListener.Callback {
    @Inject
    lateinit var database: MusicDatabase

    @Inject
    lateinit var lyricsHelper: LyricsHelper

    @Inject
    lateinit var syncUtils: SyncUtils

    @Inject
    lateinit var mediaLibrarySessionCallback: MediaLibrarySessionCallback

    @Inject
    lateinit var equalizerService: EqualizerService

    @Inject
    lateinit var eqProfileRepository: EQProfileRepository

    @Inject
    lateinit var widgetManager: vivimusicWidgetManager

    @Inject
    lateinit var listenTogetherManager: com.music.vivi.listentogether.ListenTogetherManager

    private lateinit var audioManager: AudioManager
    private var audioFocusRequest: AudioFocusRequest? = null
    private var lastAudioFocusState = AudioManager.AUDIOFOCUS_NONE
    private var wasPlayingBeforeAudioFocusLoss = false
    private var hasAudioFocus = false
    private var reentrantFocusGain = false
    private var wasPlayingBeforeVolumeMute = false
    private var isPausedByVolumeMute = false
    var preferredDeviceId: Int? = null //added for audio device switching
        private set//improvement
    val preferredDeviceIdFlow = MutableStateFlow<Int?>(null)

    private var crossfadeEnabled = false
    private var crossfadeDuration = 6000f
    private var crossfadeGapless = true
    private var crossfadeManualSkipEnabled = false
    private var crossfadeCurve = CrossfadeCurve.EASE_OUT_QUAD
    private var crossfadeTriggerJob: Job? = null

    /** Holds the combined crossfade-related settings emitted from DataStore. */
    private data class CrossfadeSettings(
        val enabled: Boolean,
        val durationSeconds: Float,
        val gapless: Boolean,
        val manualSkip: Boolean,
        val curve: CrossfadeCurve,
    )

    /**
     * Distinguishes *why* a crossfade transition is starting so [startCrossfade]
     * knows which media item to target (natural end-of-track vs. a manual
     * next/previous press).
     */
    private enum class CrossfadeTrigger {
        AUTO,
        MANUAL_NEXT,
        MANUAL_PREVIOUS,
    }

    private val secondaryPlayerListener = object : Player.Listener {
        override fun onAudioSessionIdChanged(audioSessionId: Int) {
            secondaryPlayer?.let { setupSecondaryLoudnessEnhancer(it) }
        }

        override fun onPlayerError(error: PlaybackException) {
            Timber.tag(TAG).e(error, "Secondary player error")
            crossfadeJob?.cancel()
            crossfadeJob = null
            secondaryNormalizationJob?.cancel()
            secondaryNormalizationJob = null
            secondaryPlayer?.stop()
            secondaryPlayer?.clearMediaItems()
            secondaryPlayer?.let { releaseExoPlayer(it) }
            releaseSecondaryLoudnessEnhancer()
            secondaryPlayer = null
            secondaryNormalizationFactor = 1f
            secondaryCrossfadeFactor = 0f
            primaryCrossfadeFactor = 1f
            isCrossfading = false
            isCrossfadingFlow.value = false
            crossfadeOutgoingItem.value = null
            crossfadeIncomingItem.value = null
            crossfadeProgressFlow.value = 0f
            applyPrimaryVolume()
        }
    }

    private var scope = CoroutineScope(Dispatchers.Main) + Job()

    private val binder = MusicBinder()

    inner class MusicBinder : Binder() {
        val service: MusicService
            get() = this@MusicService
    }

    private lateinit var connectivityManager: ConnectivityManager
    lateinit var connectivityObserver: NetworkConnectivityObserver
    val waitingForNetworkConnection = MutableStateFlow(false)
    private val isNetworkConnected = MutableStateFlow(false)

    private lateinit var audioQuality: com.music.vivi.constants.AudioQuality
    private lateinit var ipVersion: IpVersion

    var currentQueue: Queue = EmptyQueue
    var queueTitle: String? = null
    val radioChips = MutableStateFlow<List<RadioChip>>(emptyList())
    private var radioChipsJob: Job? = null
    private var playQueueJob: Job? = null

    val currentMediaMetadata = MutableStateFlow<MediaMetadata?>(null)
    private val currentSong =
        currentMediaMetadata
            .flatMapLatest { mediaMetadata ->
                database.song(mediaMetadata?.id)
            }.stateIn(scope, SharingStarted.Lazily, null)
    private val currentFormat =
        currentMediaMetadata.flatMapLatest { mediaMetadata ->
            database.format(mediaMetadata?.id)
        }

    lateinit var playerVolume: MutableStateFlow<Float>
    val isMuted = MutableStateFlow(false)

    fun toggleMute() {
        val newMutedState = !isMuted.value
        isMuted.value = newMutedState
        // Immediately update player volumes so mute takes effect without waiting for flow emission
        applyPrimaryVolume()
        applySecondaryVolume()
    }

    fun setMuted(muted: Boolean) {
        isMuted.value = muted
        // Immediately update player volumes to ensure it takes effect even across player swaps
        applyPrimaryVolume()
        applySecondaryVolume()
    }

    private fun masterVolume(): Float =
        if (isMuted.value) 0f else if (::playerVolume.isInitialized) playerVolume.value else 1f

    private fun applyPrimaryVolume() {
        if (!::player.isInitialized) return
        val target = (masterVolume() * audioFocusDuckFactor * primaryNormalizationFactor * primaryCrossfadeFactor)
            .coerceIn(0f, 1f)
        try {
            player.volume = target
        } catch (_: Exception) {}
    }

    private fun applySecondaryVolume() {
        val sec = secondaryPlayer ?: return
        val target = (masterVolume() * audioFocusDuckFactor * secondaryNormalizationFactor * secondaryCrossfadeFactor)
            .coerceIn(0f, 1f)
        try {
            sec.volume = target
        } catch (_: Exception) {}
    }

    fun setPreferredAudioDevice(deviceId: Int?) { // this helps us to change between devices
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            val devices = audioManager.getDevices(AudioManager.GET_DEVICES_OUTPUTS)
            val deviceInfo = devices.find { it.id == deviceId }
            player.setPreferredAudioDevice(deviceInfo)
            preferredDeviceId = deviceId
            preferredDeviceIdFlow.value = deviceId
        }
    }
//

    lateinit var sleepTimer: SleepTimer

    @Inject
    @PlayerCache
    lateinit var playerCache: SimpleCache

    @Inject
    @DownloadCache
    lateinit var downloadCache: SimpleCache

    @Inject
    @SpotifyCanvasCache
    lateinit var spotifyCanvasCache: SimpleCache

    @Inject
    @MotionArtworkCache
    lateinit var motionArtworkCache: SimpleCache

    @Inject
    @MusicVideoCache
    lateinit var musicVideoCache: SimpleCache

    lateinit var player: ExoPlayer
        private set
    private var secondaryPlayer: ExoPlayer? = null
    private var fadingPlayer: ExoPlayer? = null
    private var isCrossfading = false
    val isCrossfadingFlow = MutableStateFlow(false)
    val crossfadeOutgoingItem = MutableStateFlow<MediaMetadata?>(null)
    val crossfadeIncomingItem = MutableStateFlow<MediaMetadata?>(null)
    val crossfadeProgressFlow = MutableStateFlow(0f)
    private var crossfadeJob: Job? = null

    private lateinit var mediaSession: MediaLibrarySession

    // Tracks if player has been properly initilized
    private val playerInitialized = MutableStateFlow(false)
    val isPlayerReady: kotlinx.coroutines.flow.StateFlow<Boolean> = playerInitialized.asStateFlow()

    // Expose active player flow for UI/Connection updates
    private val _playerFlow = MutableStateFlow<ExoPlayer?>(null)
    val playerFlow = _playerFlow.asStateFlow()

    private val playerSilenceProcessors = HashMap<Player, SilenceDetectorAudioProcessor>()
    private val playerEqualizerProcessors = HashMap<Player, CustomEqualizerAudioProcessor>()


    private val instantSilenceSkipEnabled = MutableStateFlow(false)

    private var isAudioEffectSessionOpened = false
    private var loudnessEnhancer: LoudnessEnhancer? = null

    // A LoudnessEnhancer is bound to ONE audio session, and every ExoPlayer has its own.
    // Crossfade swaps `player` for a different ExoPlayer, so the enhancer has to follow it:
    // remember which session the current one was created for, and keep the outgoing
    // player's enhancer alive (as `fadingLoudnessEnhancer`) until its fade-out is done.
    private var loudnessEnhancerSessionId = C.AUDIO_SESSION_ID_UNSET
    private var secondaryLoudnessEnhancer: LoudnessEnhancer? = null
    private var secondaryLoudnessEnhancerSessionId = C.AUDIO_SESSION_ID_UNSET
    private var fadingLoudnessEnhancer: LoudnessEnhancer? = null
    private val trackLoudnessCache = ConcurrentHashMap<String, Float>()
    @Volatile
    private var audioNormalizationEnabled = true
    private var audioFocusDuckFactor = 1f
    private var primaryNormalizationFactor = 1f
    private var secondaryNormalizationFactor = 1f
    private var primaryCrossfadeFactor = 1f
    private var secondaryCrossfadeFactor = 0f
    private var primaryNormalizationJob: Job? = null
    private var secondaryNormalizationJob: Job? = null

    private var discordRpc: DiscordRPC? = null
    private var lastPlaybackSpeed = 1.0f
    private var discordUpdateJob: kotlinx.coroutines.Job? = null

    private var scrobbleManager: ScrobbleManager? = null

    val automixItems = MutableStateFlow<List<MediaItem>>(emptyList())

    /**
     * Emits the video ID of a song immediately after [YouTube.registerPlayback] succeeds.
     * [HistoryViewModel] collects this to auto-refresh remote history without any
     * timing-based delays or tab-state checks.
     */
    val playbackRegistered = MutableSharedFlow<String>(extraBufferCapacity = 1)

    // Tracks the original queue size to distinguish original items from auto-added ones
    private var originalQueueSize: Int = 0

    private var consecutivePlaybackErr = 0
    private var retryJob: Job? = null
    private var retryCount = 0
    private var silenceSkipJob: Job? = null
    /** Background job that pre-resolves the next track's stream URL into [songUrlCache]. */
    private var prefetchJob: Job? = null
    private var duckRestoreJob: Job? = null

    private data class CachedStream(
        val url: String,
        val expiresAtMs: Long,
        val requestHeaders: Map<String, String>,
        val clientName: String,
        val requireBoundedRange: Boolean = false,
        val rangeChunkSizeBytes: Long = 0L,
        val useRangeChunks: Boolean = false,
    )

    private fun DataSpec.withResolvedStream(stream: CachedStream): DataSpec {
        val combinedHeaders = if (stream.requestHeaders.isNotEmpty()) {
            httpRequestHeaders + stream.requestHeaders
        } else {
            httpRequestHeaders
        }
        val resolved = withUri(stream.url.toUri())
            .buildUpon()
            .setHttpRequestHeaders(combinedHeaders)
            .build()
        if ((!stream.requireBoundedRange && !stream.useRangeChunks) || stream.rangeChunkSizeBytes <= 0L) {
            return resolved
        }
        val boundedLength = if (length == C.LENGTH_UNSET.toLong()) {
            stream.rangeChunkSizeBytes
        } else {
            minOf(length, stream.rangeChunkSizeBytes)
        }
        return resolved.subrange(0, boundedLength)
    }

    // URL cache for stream URLs - class-level so it can be invalidated on errors
    private val songUrlCache = HashMap<String, CachedStream>()
    private val contentLengthCache = androidx.collection.LruCache<String, Long>(200)

    private val streamOkHttpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectionPool(okhttp3.ConnectionPool(10, 5, java.util.concurrent.TimeUnit.MINUTES))
            .connectTimeout(5, java.util.concurrent.TimeUnit.SECONDS)
            .retryOnConnectionFailure(true)
            .dns(object : Dns {
                override fun lookup(hostname: String): List<InetAddress> {
                    val addresses = Dns.SYSTEM.lookup(hostname)
                    return when (this@MusicService.ipVersion) {
                        IpVersion.IPV4 -> addresses.filter { it is Inet4Address }.ifEmpty { addresses }
                        IpVersion.IPV6 -> addresses.filter { it is Inet6Address }.ifEmpty { addresses }
                        IpVersion.AUTO -> SmartDns.resolveAuto(hostname, addresses)
                    }
                }
            })
            .proxy(YouTube.proxy)
            .proxyAuthenticator { _, response ->
                YouTube.proxyAuth?.let { auth ->
                    response.request.newBuilder()
                        .header("Proxy-Authorization", auth)
                        .build()
                } ?: response.request
            }
            .build()
    }

    // Flag to bypass cache when quality changes - forces fresh stream fetch
    private val bypassCacheForQualityChange = mutableSetOf<String>()

    // Active video-mode override for the current song (maps queue mediaId -> videoId).
    private val videoAudioOverrides = java.util.concurrent.ConcurrentHashMap<String, String>()
    private val attachedVideoKeys = java.util.concurrent.ConcurrentHashMap<String, String>()
    private var videoSwapJob: Job? = null
    private var videoStagingPlayer: ExoPlayer? = null
    private val videoOkHttpClient: OkHttpClient by lazy {
        OkHttpClient.Builder().proxy(YouTube.proxy).build()
    }
    @Volatile var isVideoModeActive: Boolean = false

    private fun createVideoMediaSource(videoId: String, stream: ResolvedVideoStream): MediaSource {
        val upstream = DefaultDataSource.Factory(
            this,
            OkHttpDataSource.Factory(videoOkHttpClient).setDefaultRequestProperties(stream.headers),
        )
        val maxCacheSize = dataStore.get(MaxMusicVideoCacheSizeKey, -1)
        val dataSourceFactory = if (maxCacheSize == 0) {
            upstream
        } else {
            CacheDataSource.Factory()
                .setCache(musicVideoCache)
                .setUpstreamDataSourceFactory(upstream)
                .setFlags(FLAG_IGNORE_CACHE_ON_ERROR)
        }
        return DefaultMediaSourceFactory(dataSourceFactory).createMediaSource(
            MediaItem.Builder()
                .setUri(stream.url)
                .setMimeType(stream.mimeType)
                .setCustomCacheKey("${videoId}_${stream.itag}")
                .build()
        )
    }

    fun hasAttachedVideo(originalMediaId: String, key: String): Boolean =
        attachedVideoKeys[originalMediaId]?.let { it == key || it == "${originalMediaId}_cached" } == true

    fun hasVideoFor(originalMediaId: String): Boolean =
        attachedVideoKeys.containsKey(originalMediaId)

    fun findCachedVideoStream(videoId: String): ResolvedVideoStream? {
        val prefix = "${videoId}_"
        val key = try {
            musicVideoCache.keys.firstOrNull { it.startsWith(prefix) && musicVideoCache.isCached(it, 0L, 1L) }
        } catch (_: Exception) {
            null
        } ?: return null
        val itag = key.removePrefix(prefix).toIntOrNull() ?: return null
        return ResolvedVideoStream(
            url = "https://offline.invalid/$key",
            mimeType = if (itag in setOf(242, 243, 244, 247, 248)) "video/webm" else "video/mp4",
            headers = emptyMap(),
            clientName = "CACHE",
            itag = itag,
        )
    }

    fun attachVideoStream(
        originalMediaId: String,
        targetVideoId: String?,
        stream: ResolvedVideoStream?,
        key: String? = null,
        onFailed: (() -> Unit)? = null,
    ) {
        val overrideTarget = targetVideoId?.takeIf { it.isNotBlank() && it != originalMediaId }
        val prevOverride = videoAudioOverrides[originalMediaId]
        val prevKey = attachedVideoKeys[originalMediaId]
        val nextKey = if (stream == null) null else (key ?: "${originalMediaId}_cached")
        val playerHasVideo = player.currentMediaItem?.mediaId == originalMediaId &&
            player.videoSize.width > 0 && player.videoSize.height > 0
        if (prevOverride == overrideTarget && prevKey == nextKey && (stream == null || playerHasVideo)) return

        // Video mode: stage the swap on a muted ExoPlayer so playing audio never cuts out during decoder/buffer init.
        videoSwapJob?.cancel()
        videoStagingPlayer?.let {
            it.stop()
            it.clearMediaItems()
            releaseExoPlayer(it)
            videoStagingPlayer = null
        }

        val oldPlayer = player
        val currentItem = oldPlayer.currentMediaItem?.takeIf { it.mediaId == originalMediaId } ?: return
        val wasPlaying = oldPlayer.playWhenReady

        if (overrideTarget == null) videoAudioOverrides.remove(originalMediaId)
        else videoAudioOverrides[originalMediaId] = overrideTarget

        if (nextKey == null) attachedVideoKeys.remove(originalMediaId)
        else attachedVideoKeys[originalMediaId] = nextKey

        videoSwapJob = scope.launch {
            val cacheKey = overrideTarget ?: originalMediaId
            if (prevOverride != overrideTarget && songUrlCache[cacheKey]?.let { it.expiresAtMs > System.currentTimeMillis() } != true) {
                val prefetched = withContext(Dispatchers.IO) {
                    YTPlayerUtils.playerResponseForPlayback(
                        cacheKey,
                        audioQuality = audioQuality,
                        connectivityManager = connectivityManager,
                        context = this@MusicService,
                    ).getOrNull()
                }
                if (prefetched != null) {
                    songUrlCache[cacheKey] = CachedStream(
                        url = prefetched.streamUrl,
                        expiresAtMs = System.currentTimeMillis() + (prefetched.streamExpiresInSeconds * 1000L),
                        requestHeaders = prefetched.streamHeaders,
                        clientName = prefetched.streamClient,
                        requireBoundedRange = prefetched.requireBoundedRange,
                        rangeChunkSizeBytes = prefetched.rangeChunkSizeBytes,
                        useRangeChunks = prefetched.useRangeChunks,
                    )
                }
            }

            if (!isActive || player !== oldPlayer || oldPlayer.currentMediaItem?.mediaId != originalMediaId) {
                if (prevOverride == null) videoAudioOverrides.remove(originalMediaId) else videoAudioOverrides[originalMediaId] = prevOverride
                if (prevKey == null) attachedVideoKeys.remove(originalMediaId) else attachedVideoKeys[originalMediaId] = prevKey
                return@launch
            }

            val curIndex = oldPlayer.currentMediaItemIndex
            val startPos = oldPlayer.currentPosition.coerceAtLeast(0L)
            val mediaItems = List(oldPlayer.mediaItemCount) { oldPlayer.getMediaItemAt(it) }
            val repeatMode = oldPlayer.repeatMode
            val shuffleModeEnabled = oldPlayer.shuffleModeEnabled
            val playbackParameters = oldPlayer.playbackParameters

            val staging = createExoPlayer()
            videoStagingPlayer = staging
            staging.volume = 0f
            staging.repeatMode = repeatMode
            staging.shuffleModeEnabled = shuffleModeEnabled
            staging.playbackParameters = playbackParameters

            val audioFactory = createAudioMediaSourceFactory()
            val sources = mediaItems.mapIndexed { idx, item ->
                if (idx == curIndex) {
                    val audioSource = audioFactory.createMediaSource(currentItem)
                    if (stream != null) MergingMediaSource(audioSource, createVideoMediaSource(cacheKey, stream)) else audioSource
                } else {
                    audioFactory.createMediaSource(item)
                }
            }
            staging.setMediaSources(sources, curIndex, startPos)
            staging.prepare()
            staging.playWhenReady = false

            val waitStartMs = SystemClock.elapsedRealtime()
            while (
                isActive &&
                videoStagingPlayer === staging &&
                player === oldPlayer &&
                oldPlayer.currentMediaItem?.mediaId == originalMediaId &&
                staging.playbackState != Player.STATE_READY &&
                staging.playbackState != Player.STATE_IDLE &&
                SystemClock.elapsedRealtime() - waitStartMs < 15_000L
            ) {
                delay(20L)
            }

            val readyToSwap = isActive &&
                videoStagingPlayer === staging &&
                player === oldPlayer &&
                oldPlayer.currentMediaItem?.mediaId == originalMediaId &&
                staging.playbackState == Player.STATE_READY

            if (!readyToSwap) {
                val stillCurrent = isActive &&
                    player === oldPlayer &&
                    oldPlayer.currentMediaItem?.mediaId == originalMediaId
                if (videoStagingPlayer === staging) videoStagingPlayer = null
                staging.stop()
                staging.clearMediaItems()
                releaseExoPlayer(staging)
                if (player === oldPlayer && oldPlayer.currentMediaItem?.mediaId == originalMediaId) {
                    if (prevOverride == null) videoAudioOverrides.remove(originalMediaId) else videoAudioOverrides[originalMediaId] = prevOverride
                    if (prevKey == null) attachedVideoKeys.remove(originalMediaId) else attachedVideoKeys[originalMediaId] = prevKey
                }
                if (stillCurrent) {
                    onFailed?.invoke()
                }
                return@launch
            }

            videoStagingPlayer = null
            if (wasPlaying) {
                staging.playWhenReady = true
                staging.play()
                delay(20L)
            }
            oldPlayer.removeListener(this@MusicService)
            oldPlayer.removeListener(sleepTimer)

            staging.addListener(this@MusicService)
            staging.addListener(sleepTimer)
            sleepTimer.player = staging
            try {
                (mediaSession as MediaSession).player = staging
            } catch (e: Exception) {
                Timber.tag(TAG).e(e, "Failed to swap player in MediaSession")
            }

            player = staging
            previousMediaItemIndex = curIndex
            setupLoudnessEnhancer()
            applyPrimaryVolume()

            _playerFlow.value = null
            _playerFlow.value = staging

            oldPlayer.stop()
            oldPlayer.clearMediaItems()
            releaseExoPlayer(oldPlayer)
        }
    }
    // End video mode

    // Enhanced error tracking for strict retry management
    private var currentMediaIdRetryCount = mutableMapOf<String, Int>()
    private val MAX_RETRY_PER_SONG = 3
    private val RETRY_DELAY_MS = 1000L

    // Track failed songs to prevent infinite retry loops
    private val recentlyFailedSongs = mutableSetOf<String>()
    private var failedSongsClearJob: Job? = null

    fun clearStreamCache() {
        synchronized(songUrlCache) {
            songUrlCache.clear()
        }
        recentlyFailedSongs.clear()
        currentMediaIdRetryCount.clear()
    }

    // Google Cast support
    var castConnectionHandler: CastConnectionHandler? = null
        private set

    private val screenStateReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            when (intent.action) {
                Intent.ACTION_SCREEN_OFF -> {
                    if (!player.isPlaying) {
                        scope.launch(Dispatchers.IO) {
                            discordRpc?.closeRPC()
                        }
                    }
                }
                Intent.ACTION_SCREEN_ON -> {
                    if (player.isPlaying) {
                        scope.launch {
                            currentSong.value?.let { song ->
                                updateDiscordRPC(song)
                            }
                        }
                    }
                }
            }
        }
    }

    private val audioDeviceCallback = object : AudioDeviceCallback() {
        override fun onAudioDevicesAdded(addedDevices: Array<out AudioDeviceInfo>?) {
            super.onAudioDevicesAdded(addedDevices)
            val hasBluetooth = addedDevices?.any {
                it.type == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP ||
                it.type == AudioDeviceInfo.TYPE_BLUETOOTH_SCO
            } == true

            if (hasBluetooth) {
                if (dataStore.get(ResumeOnBluetoothConnectKey, false)) {
                    if (player.playbackState == Player.STATE_READY && !player.isPlaying) {
                        player.play()
                    }
                }
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        isRunning = true

        // Player rediness reset to false
        playerInitialized.value = false

        // 3. Connect the processor to the service
        // handled in createExoPlayer

        try {
            val nm = getSystemService(NotificationManager::class.java)
            nm?.createNotificationChannel(
                NotificationChannel(
                    CHANNEL_ID,
                    getString(R.string.music_player),
                    NotificationManager.IMPORTANCE_LOW
                )
            )
            val pending = PendingIntent.getActivity(
                this,
                0,
                Intent(this, MainActivity::class.java),
                PendingIntent.FLAG_IMMUTABLE
            )
            val notification: Notification = NotificationCompat.Builder(this, CHANNEL_ID)
                .setContentTitle(getString(R.string.music_player))
                .setContentText("")
                .setSmallIcon(R.drawable.vivimusicnotification)  //vivimusicnotification
                .setContentIntent(pending)
                .setOngoing(true)
                .build()
            startForeground(NOTIFICATION_ID, notification)
        } catch (e: Exception) {
            Timber.tag(TAG).e(e, "Failed to create foreground notification")
            reportException(e)
        }

        setMediaNotificationProvider(
            DefaultMediaNotificationProvider(
                this,
                { NOTIFICATION_ID },
                CHANNEL_ID,
                R.string.music_player
            )
                .apply {
                    setSmallIcon(R.drawable.vivimusicnotification)
                },
        )
        player = createExoPlayer()
        player.addListener(this@MusicService)
        sleepTimer = SleepTimer(scope, player)
        player.addListener(sleepTimer)

        // Mark player as initialized after successful creation
        playerInitialized.value = true
        _playerFlow.value = player
        Timber.tag(TAG).d("Player successfully initialized")

        audioManager = getSystemService(Context.AUDIO_SERVICE) as AudioManager
        setupAudioFocusRequest()

        mediaLibrarySessionCallback.apply {
            service = this@MusicService
            toggleLike = ::toggleLike
            toggleStartRadio = ::toggleStartRadio
            toggleLibrary = ::toggleLibrary
        }
        mediaSession =
            MediaLibrarySession
                .Builder(this, player, mediaLibrarySessionCallback)
                .setSessionActivity(
                    PendingIntent.getActivity(
                        this,
                        0,
                        Intent(this, MainActivity::class.java),
                        PendingIntent.FLAG_IMMUTABLE,
                    ),
                ).setBitmapLoader(CoilBitmapLoader(this, scope))
                .build()
        player.repeatMode = dataStore.get(RepeatModeKey, REPEAT_MODE_OFF)

        // Restore shuffle mode if remember option is enabled
        if (dataStore.get(RememberShuffleAndRepeatKey, true)) {
            player.shuffleModeEnabled = dataStore.get(ShuffleModeKey, false)
        }

        // Keep a connected controller so that notification works
        val sessionToken = SessionToken(this, ComponentName(this, MusicService::class.java))
        val controllerFuture = MediaController.Builder(this, sessionToken).buildAsync()
        controllerFuture.addListener({ controllerFuture.get() }, MoreExecutors.directExecutor())

        connectivityManager = getSystemService()!!
        connectivityObserver = NetworkConnectivityObserver(this)

        // Restore LastFM session key from DataStore so scrobbles work on cold start
        val savedLastFMSession = dataStore.get(LastFMSessionKey, "")
        if (savedLastFMSession.isNotEmpty()) {
            LastFM.sessionKey = savedLastFMSession
        }

        // Reactively keep LastFM.sessionKey in sync with DataStore (handles login/logout from settings)
        scope.launch {
            dataStore.data
                .map { it[LastFMSessionKey] ?: "" }
                .distinctUntilChanged()
                .collect { key ->
                    LastFM.sessionKey = key.ifEmpty { null }
                }
        }

        val screenStateFilter = IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_ON)
            addAction(Intent.ACTION_SCREEN_OFF)
        }
        registerReceiver(screenStateReceiver, screenStateFilter)

        audioManager.registerAudioDeviceCallback(audioDeviceCallback, null)

        audioQuality = dataStore.get(AudioQualityKey).toEnum(com.music.vivi.constants.AudioQuality.AUTO)
        ipVersion = dataStore.get(IpVersionKey).toEnum(IpVersion.AUTO)
        audioNormalizationEnabled = dataStore.get(AudioNormalizationKey, true)
        playerVolume = MutableStateFlow(dataStore.get(PlayerVolumeKey, 1f).coerceIn(0f, 1f))
        applyPrimaryVolume()

        // Initialize Google Cast
        initializeCast()

        // 4. Watch for EQ profile changes
        scope.launch {
            eqProfileRepository.activeProfile.collect { profile ->
                if (profile != null) {
                    val result = equalizerService.applyProfile(profile)
                    if (result.isSuccess && player.playbackState == Player.STATE_READY && player.isPlaying) {
                        // Instant update: flush buffers and seek slightly to re-process audio
                        // Small seek to force re-buffer through the new EQ settings
                        // Seek to current position effectively resets the pipeline
                        player.seekTo(player.currentPosition)
                    }
                } else {
                    equalizerService.disable()
                    if (player.playbackState == Player.STATE_READY && player.isPlaying) {
                        player.seekTo(player.currentPosition)
                    }
                }
            }
        }

        scope.launch {
            connectivityObserver.networkStatus.collect { isConnected ->
                isNetworkConnected.value = isConnected
                if (isConnected) {
                    SmartDns.reset()
                }
                if (isConnected && waitingForNetworkConnection.value) {
                    triggerRetry()
                }
                // Update Discord RPC when network becomes available
                if (isConnected && discordRpc != null && player.isPlaying) {
                    val mediaId = player.currentMetadata?.id
                    if (mediaId != null) {
                        database.song(mediaId).first()?.let { song ->
                            updateDiscordRPC(song)
                        }
                    }
                }
                
                // Sync pending scrobbles if logged in
                if (isConnected && LastFM.sessionKey != null) {
                    launch(Dispatchers.IO) {
                        val cached = ScrobbleCache.read(this@MusicService)
                        if (cached.isNotEmpty()) {
                            val result = LastFM.scrobble(cached)
                            if (result.isSuccess) {
                                ScrobbleCache.clear(this@MusicService)
                            }
                        }
                        
                        // Sync pending favorites
                        val pendingFavorites = FavoriteCache.read(this@MusicService)
                        if (pendingFavorites.isNotEmpty()) {
                            val successes = mutableListOf<PendingFavorite>()
                            for (fav in pendingFavorites) {
                                val result = LastFM.setLoveStatus(fav.artist, fav.track, fav.isFavorite)
                                if (result.isSuccess) {
                                    successes.add(fav)
                                }
                            }
                            if (successes.isNotEmpty()) {
                                FavoriteCache.remove(this@MusicService, successes)
                            }
                        }
                    }
                }
                if (isConnected && ListenBrainz.token != null) {
                    launch(Dispatchers.IO) {
                        ListenBrainz.flushPending(this@MusicService.filesDir)
                    }
                }
            }
        }

        // Watch for audio quality setting changes
        var isFirstQualityEmit = true
        scope.launch {
            dataStore.data
                .map { it[AudioQualityKey]?.let { value ->
                    com.music.vivi.constants.AudioQuality.entries.find { it.name == value }
                } ?: com.music.vivi.constants.AudioQuality.AUTO }
                .distinctUntilChanged()
                .collect { newQuality ->
                    val oldQuality = audioQuality
                    audioQuality = newQuality

                    // Skip reload on first emit (app startup)
                    if (isFirstQualityEmit) {
                        isFirstQualityEmit = false
                        Timber.tag("MusicService").i("QUALITY INIT: $newQuality")
                        return@collect
                    }

                    Timber.tag("MusicService").i("QUALITY CHANGED: $oldQuality -> $newQuality")

                    // Reload current song with new quality
                    val mediaId = player.currentMediaItem?.mediaId ?: return@collect
                    val currentPosition = player.currentPosition
                    val wasPlaying = player.isPlaying
                    val currentIndex = player.currentMediaItemIndex

                    Timber.tag("MusicService").i("RELOADING STREAM: $mediaId at position ${currentPosition}ms")

                    // Clear cached URL to force fresh fetch
                    songUrlCache.remove(mediaId)

                    // CRITICAL: Clear caches synchronously to prevent format parsing errors
                    runBlocking(Dispatchers.IO) {
                        try {
                            playerCache.removeResource(mediaId)
                            downloadCache.removeResource(mediaId)
                            Timber.tag("MusicService").d("Cleared player and download cache for $mediaId")
                        } catch (e: Exception) {
                            Timber.tag("MusicService").e(e, "Failed to clear cache for $mediaId")
                        }
                    }

                    // Set bypass flag so resolver skips cache checks
                    bypassCacheForQualityChange.add(mediaId)
                    Timber.tag("MusicService").d("Set bypass cache flag for $mediaId")

                    // Reload player at same position
                    player.stop()
                    player.seekTo(currentIndex, currentPosition)
                    player.prepare()
                    if (wasPlaying) {
                        player.play()
                    }
                }
        }

        // Watch for IP version changes
        scope.launch {
            dataStore.data
                .map { it[IpVersionKey]?.toEnum(IpVersion.AUTO) ?: IpVersion.AUTO }
                .distinctUntilChanged()
                .collect { newIpVersion ->
                    val oldIpVersion = ipVersion
                    ipVersion = newIpVersion

                    if (isFirstQualityEmit) return@collect

                    Timber.tag("MusicService").i("IP VERSION CHANGED: $oldIpVersion -> $newIpVersion")

                    // Reload player to apply new DNS filter
                    val mediaId = player.currentMediaItem?.mediaId ?: return@collect
                    val currentPosition = player.currentPosition
                    val currentIndex = player.currentMediaItemIndex
                    val wasPlaying = player.isPlaying

                    // Clear cached URL
                    songUrlCache.remove(mediaId)

                    // Reload player
                    player.stop()
                    player.seekTo(currentIndex, currentPosition)
                    player.prepare()
                    if (wasPlaying) {
                        player.play()
                    }
                }
        }

        combine(playerVolume, isMuted) { _, _ -> Unit }
            .collectLatest(scope) {
                applyPrimaryVolume()
                applySecondaryVolume()
            }

        playerVolume.debounce(1000).collect(scope) { volume ->
            dataStore.edit { settings ->
                settings[PlayerVolumeKey] = volume
            }
        }

        currentSong.debounce(1000).collect(scope) { song ->
            updateNotification()
            updateWidgetUI(player.isPlaying)
        }

        combine(
            currentMediaMetadata.distinctUntilChangedBy { it?.id },
            dataStore.data.map { it[ShowLyricsKey] ?: false }.distinctUntilChanged(),
        ) { mediaMetadata, showLyrics ->
            mediaMetadata to showLyrics
        }.collectLatest(scope) { (mediaMetadata, showLyrics) ->
            if (showLyrics && mediaMetadata != null && database.lyrics(mediaMetadata.id)
                    .first() == null
            ) {
                val lyricsWithProvider = lyricsHelper.getLyrics(mediaMetadata)
                database.query {
                    upsert(
                        LyricsEntity(
                            id = mediaMetadata.id,
                            lyrics = lyricsWithProvider.lyrics,
                            provider = lyricsWithProvider.provider,
                        ),
                    )
                }
            }
        }

        dataStore.data
            .map { (it[SkipSilenceKey] ?: false) to (it[SkipSilenceInstantKey] ?: false) }
            .distinctUntilChanged()
            .collectLatest(scope) { (skipSilence, instantSkip) ->
                player.skipSilenceEnabled = skipSilence
                secondaryPlayer?.skipSilenceEnabled = skipSilence

                val enableInstant = skipSilence && instantSkip
                instantSilenceSkipEnabled.value = enableInstant

                playerSilenceProcessors.values.forEach { processor ->
                    processor.instantModeEnabled = enableInstant
                    if (!enableInstant) {
                        processor.resetTracking()
                    }
                }

                if (!enableInstant) {
                    silenceSkipJob?.cancel()
                }
            }

        // SponsorBlock automatic segment skipping flow
        var sponsorBlockJob: Job? = null
        combine(
            currentMediaMetadata,
            dataStore.data.map { prefs ->
                SponsorBlockConfig(
                    enabled = prefs[EnableSponsorBlockKey] ?: false,
                    serverUrl = prefs[SponsorBlockServerUrlKey] ?: "https://sponsor.ajay.app",
                    skipNonMusic = prefs[SponsorBlockSkipNonMusicKey] ?: true,
                    skipSponsor = prefs[SponsorBlockSkipSponsorKey] ?: true,
                    skipSelfPromo = prefs[SponsorBlockSkipSelfPromoKey] ?: true,
                    skipInteraction = prefs[SponsorBlockSkipInteractionKey] ?: true,
                    skipIntroOutro = prefs[SponsorBlockSkipIntroOutroKey] ?: true,
                    skipPreviewFiller = prefs[SponsorBlockSkipPreviewFillerKey] ?: false,
                    showToast = prefs[SponsorBlockShowToastKey] ?: true
                )
            }.distinctUntilChanged()
        ) { metadata, config ->
            metadata to config
        }.collectLatest(scope) { (metadata, config) ->
            sponsorBlockJob?.cancel()
            sponsorBlockJob = null

            if (!config.enabled || metadata == null) {
                return@collectLatest
            }

            val categories = mutableListOf<String>()
            if (config.skipNonMusic) categories.add("music_offtopic")
            if (config.skipSponsor) categories.add("sponsor")
            if (config.skipSelfPromo) categories.add("selfpromo")
            if (config.skipInteraction) categories.add("interaction")
            if (config.skipIntroOutro) {
                categories.add("intro")
                categories.add("outro")
            }
            if (config.skipPreviewFiller) {
                categories.add("preview")
                categories.add("filler")
            }

            if (categories.isEmpty()) {
                return@collectLatest
            }

            val result = SponsorBlockApi.getSkipSegments(metadata.id, categories, config.serverUrl)
            val segments = result.getOrDefault(emptyList())

            if (segments.isNotEmpty()) {
                sponsorBlockJob = scope.launch {
                    val skippedUuids = mutableSetOf<String>()
                    while (isActive) {
                        if (player.isPlaying) {
                            val currentPos = player.currentPosition
                            val segmentToSkip = segments.find { segment ->
                                currentPos >= segment.startMs && currentPos < (segment.endMs - 300) && !skippedUuids.contains(segment.uuid)
                            }

                            if (segmentToSkip != null) {
                                skippedUuids.add(segmentToSkip.uuid)
                                withContext(Dispatchers.Main) {
                                    player.seekTo(segmentToSkip.endMs)
                                    if (config.showToast) {
                                        val messageRes = when (segmentToSkip.category) {
                                            "music_offtopic" -> R.string.sponsorblock_skipped_non_music
                                            "sponsor" -> R.string.sponsorblock_skipped_sponsor
                                            "selfpromo" -> R.string.sponsorblock_skipped_selfpromo
                                            "interaction" -> R.string.sponsorblock_skipped_interaction
                                            "intro" -> R.string.sponsorblock_skipped_intro
                                            "outro" -> R.string.sponsorblock_skipped_outro
                                            else -> R.string.sponsorblock_skipped_segment
                                        }
                                        Toast.makeText(this@MusicService, getString(messageRes), Toast.LENGTH_SHORT).show()
                                    }
                                }
                            }
                        }
                        delay(250)
                    }
                }
            }
        }
        // end of sponser block

        combine(
            currentFormat,
            dataStore.data
                .map { it[AudioNormalizationKey] ?: true }
                .distinctUntilChanged(),
        ) { format, normalizeAudio ->
            format to normalizeAudio
        }.collectLatest(scope) { (format, normalizeAudio) ->
            audioNormalizationEnabled = normalizeAudio
            if (format != null) {
                val resolvedLoudness = (format.loudnessDb ?: format.perceptualLoudnessDb)?.toFloat()
                if (resolvedLoudness != null) {
                    trackLoudnessCache[format.id] = resolvedLoudness
                }
            }
            setupLoudnessEnhancer()
            secondaryPlayer?.let { setupSecondaryLoudnessEnhancer(it) }
        }

        combine(
            dataStore.data.map { it[AudioOffload] ?: false },
            dataStore.data.map { it[CrossfadeEnabledKey] ?: false }
        ) { offloadPref, crossfadeEnabled ->
             // Force disable offload if crossfade is enabled to prevent volume ramp issues
             if (crossfadeEnabled) false else offloadPref
        }.distinctUntilChanged()
        .collectLatest(scope) { useOffload ->
             player.setOffloadEnabled(useOffload)
             secondaryPlayer?.setOffloadEnabled(useOffload)
        }

        var isFirstAudioTrackParamsEmit = true
        dataStore.data
            .map { it[AudioTrackPlaybackParamsKey] ?: true }
            .distinctUntilChanged()
            .collectLatest(scope) { useAudioTrackParams ->
                if (isFirstAudioTrackParamsEmit) {
                    isFirstAudioTrackParamsEmit = false
                    return@collectLatest
                }

                Timber.tag("MusicService").i("AudioTrackPlaybackParams changed to: $useAudioTrackParams")

                val currentIndex = player.currentMediaItemIndex
                val currentPosition = player.currentPosition
                val playWhenReady = player.playWhenReady
                val repeatMode = player.repeatMode
                val shuffleModeEnabled = player.shuffleModeEnabled
                val playbackParameters = player.playbackParameters
                val volume = player.volume
                val mediaItems = List(player.mediaItemCount) { index ->
                    player.getMediaItemAt(index)
                }

                player.removeListener(this)
                sleepTimer.let { player.removeListener(it) }
                releaseExoPlayer(player)

                val newPlayer = createExoPlayer()
                newPlayer.addListener(this@MusicService)
                sleepTimer.let { newPlayer.addListener(it) }

                sleepTimer.player = newPlayer

                try {
                    mediaSession.player = newPlayer
                } catch (e: Exception) {
                    Timber.tag(TAG).e(e, "Failed to swap player in MediaSession")
                }

                newPlayer.setMediaItems(mediaItems, currentIndex, currentPosition)
                newPlayer.repeatMode = repeatMode
                newPlayer.shuffleModeEnabled = shuffleModeEnabled
                newPlayer.playbackParameters = playbackParameters
                newPlayer.volume = volume
                newPlayer.playWhenReady = playWhenReady
                newPlayer.prepare()

                player = newPlayer
                setupLoudnessEnhancer()
                applyPrimaryVolume()
                _playerFlow.value = newPlayer

                Timber.tag("MusicService").i("Player recreated with AudioTrackPlaybackParams: $useAudioTrackParams")
            }

        dataStore.data
            .map { (it[DiscordTokenKey] ?: "") to (it[EnableDiscordRPCKey] ?: true) }
            .debounce(300)
            .distinctUntilChanged()
            .collect(scope) { (key, enabled) ->
                discordRpc?.closeRPC()
                discordRpc = null
                if (key.isNotEmpty() && enabled) {
                    discordRpc = createDiscordRpc(key)
                    if (player.playbackState == Player.STATE_READY && player.playWhenReady) {
                        currentSong.value?.let {
                            updateDiscordRPC(it, true)
                        }
                    }
                }
            }

        // Watch all Discord customization preferences
        dataStore.data
            .map {
                listOf(
                    it[DiscordUseDetailsKey],
                    it[DiscordAdvancedModeKey],
                    it[DiscordStatusKey],
                    it[DiscordButton1TextKey],
                    it[DiscordButton1VisibleKey],
                    it[DiscordButton2TextKey],
                    it[DiscordButton2VisibleKey],
                    it[DiscordActivityTypeKey],
                    it[DiscordActivityNameKey]
                )
            }
            .debounce(300)
            .distinctUntilChanged()
            .collect(scope) {
                if (player.playbackState == Player.STATE_READY && player.playWhenReady) {
                    currentSong.value?.let { song ->
                        updateDiscordRPC(song, true)
                    }
                } else {
                    val token = dataStore.get(DiscordTokenKey, "")
                    val enabled = dataStore.get(EnableDiscordRPCKey, true)
                    val advancedMode = dataStore.get(DiscordAdvancedModeKey, false)
                    if (enabled && token.isNotEmpty()) {
                        if (discordRpc == null) {
                            discordRpc = createDiscordRpc(token)
                        }
                        val status = if (advancedMode) dataStore.get(DiscordStatusKey, "online") else "online"
                        discordUpdateJob?.cancel()
                        discordUpdateJob = scope.launch {
                            discordRpc?.setStatus(status)
                        }
                    }
                }
            }

        dataStore.data
            .map { (it[EnableLastFMScrobblingKey] ?: false) || (it[EnableListenBrainzScrobblingKey] ?: false) }
            .debounce(300)
            .distinctUntilChanged()
            .collect(scope) { enabled ->
                if (enabled && scrobbleManager == null) {
                    val delayPercent = dataStore.get(ScrobbleDelayPercentKey, LastFM.DEFAULT_SCROBBLE_DELAY_PERCENT)
                    val minSongDuration = dataStore.get(ScrobbleMinSongDurationKey, LastFM.DEFAULT_SCROBBLE_MIN_SONG_DURATION)
                    val delaySeconds = dataStore.get(ScrobbleDelaySecondsKey, LastFM.DEFAULT_SCROBBLE_DELAY_SECONDS)
                    scrobbleManager = ScrobbleManager(
                        context = this@MusicService,
                        scope = scope,
                        minSongDuration = minSongDuration,
                        scrobbleDelayPercent = delayPercent,
                        scrobbleDelaySeconds = delaySeconds,
                        isSongLiked = { id -> database.song(id).first()?.song?.liked == true }
                    )
                    scrobbleManager?.useNowPlaying = dataStore.get(LastFMUseNowPlaying, false)
                } else if (!enabled && scrobbleManager != null) {
                    scrobbleManager?.destroy()
                    scrobbleManager = null
                }
            }

        dataStore.data
            .map { it[LastFMUseNowPlaying] ?: false }
            .distinctUntilChanged()
            .collectLatest(scope) {
                scrobbleManager?.useNowPlaying = it
            }

        dataStore.data
            .map { prefs ->
                Triple(
                    prefs[ScrobbleDelayPercentKey] ?: LastFM.DEFAULT_SCROBBLE_DELAY_PERCENT,
                    prefs[ScrobbleMinSongDurationKey] ?: LastFM.DEFAULT_SCROBBLE_MIN_SONG_DURATION,
                    prefs[ScrobbleDelaySecondsKey] ?: LastFM.DEFAULT_SCROBBLE_DELAY_SECONDS
                )
            }
            .distinctUntilChanged()
            .collect(scope) { (delayPercent, minSongDuration, delaySeconds) ->
                scrobbleManager?.let {
                    it.scrobbleDelayPercent = delayPercent
                    it.minSongDuration = minSongDuration
                    it.scrobbleDelaySeconds = delaySeconds
                }
            }

        combine(
            dataStore.data.map { prefs ->
                CrossfadeSettings(
                    enabled = prefs[CrossfadeEnabledKey] ?: false,
                    durationSeconds = prefs[CrossfadeDurationKey] ?: 6f,
                    gapless = prefs[CrossfadeGaplessKey] ?: true,
                    manualSkip = prefs[CrossfadeManualSkipKey] ?: false,
                    curve = prefs[CrossfadeCurveKey].toEnum(CrossfadeCurve.EASE_OUT_QUAD),
                )
            },
            listenTogetherManager.roomState
        ) { settings, roomState ->
            // Disable crossfade if user is in a listen together room
            settings.copy(enabled = settings.enabled && roomState == null)
        }
            .distinctUntilChanged()
            .collect(scope) { settings ->
                crossfadeEnabled = settings.enabled
                crossfadeDuration = settings.durationSeconds * 1000f // Convert to ms
                crossfadeGapless = settings.gapless
                crossfadeManualSkipEnabled = settings.manualSkip
                crossfadeCurve = settings.curve
            }

        if (dataStore.get(PersistentQueueKey, true)) {
            val queueFile = filesDir.resolve(PERSISTENT_QUEUE_FILE)
            if (queueFile.exists()) {
                runCatching {
                    queueFile.inputStream().use { fis ->
                        ObjectInputStream(fis).use { oos ->
                            oos.readObject() as PersistQueue
                        }
                    }
                }.onSuccess { queue ->
                    runCatching {
                        // Convert back to proper queue type
                        val restoredQueue = queue.toQueue()
                        // Wait for player initialization before playing
                        scope.launch {
                            playerInitialized.first { it }
                            if (isActive) {
                                playQueue(
                                    queue = restoredQueue,
                                    playWhenReady = false,
                                )
                            }
                        }
                    }.onFailure { error ->
                        Timber.tag(TAG).w(error, "Failed to restore persisted queue, clearing data")
                        clearPersistedQueueFiles()
                    }
                }.onFailure { error ->
                    Timber.tag(TAG).w(error, "Failed to read persisted queue, clearing data")
                    clearPersistedQueueFiles()
                }
            }

            val automixFile = filesDir.resolve(PERSISTENT_AUTOMIX_FILE)
            if (automixFile.exists()) {
                runCatching {
                    automixFile.inputStream().use { fis ->
                        ObjectInputStream(fis).use { oos ->
                            oos.readObject() as PersistQueue
                        }
                    }
                }.onSuccess { queue ->
                    runCatching {
                        automixItems.value = queue.items.map { it.toMediaItem() }
                    }.onFailure { error ->
                        Timber.tag(TAG).w(error, "Failed to restore automix queue, clearing data")
                        clearPersistedQueueFiles()
                    }
                }.onFailure { error ->
                    Timber.tag(TAG).w(error, "Failed to read automix queue, clearing data")
                    clearPersistedQueueFiles()
                }
            }

            // Restore player state
            val playerStateFile = filesDir.resolve(PERSISTENT_PLAYER_STATE_FILE)
            if (playerStateFile.exists()) {
                runCatching {
                    playerStateFile.inputStream().use { fis ->
                        ObjectInputStream(fis).use { oos ->
                            oos.readObject() as PersistPlayerState
                        }
                    }
                }.onSuccess { playerState ->
                    // Restore player settings after queue is loaded
                    scope.launch {
                        delay(1000) // Wait for queue to be loaded
                        // Don't restore repeat/shuffle from playerState as they are already set from DataStore (source of truth)
                        // player.repeatMode = playerState.repeatMode
                        // player.shuffleModeEnabled = playerState.shuffleModeEnabled
                        playerVolume.value = playerState.volume

                        // Restore position if it's still valid
                        if (playerState.currentMediaItemIndex < player.mediaItemCount) {
                            player.seekTo(playerState.currentMediaItemIndex, playerState.currentPosition)
                        }

                        // Trigger initial load of radio filter chips for the restored song
                        refreshChipsForCurrentSong()
                    }
                }.onFailure { error ->
                    Timber.tag(TAG).w(error, "Failed to read player state, clearing data")
                    clearPersistedQueueFiles()
                }
            }
        }

        // Save queue periodically to prevent queue loss from crash or force kill
        scope.launch {
            while (isActive) {
                delay(30.seconds)
                if (dataStore.get(PersistentQueueKey, true)) {
                    saveQueueToDisk()
                }
            }
        }

        // Save queue more frequently when playing to ensure state is preserved
        scope.launch {
            while (isActive) {
                delay(10.seconds)
                if (dataStore.get(PersistentQueueKey, true) && player.isPlaying) {
                    saveQueueToDisk()
                }
            }
        }
    }

    private fun createExoPlayer(): ExoPlayer {
        val eqProcessor = CustomEqualizerAudioProcessor()
        equalizerService.addAudioProcessor(eqProcessor)

        val silenceProcessor = SilenceDetectorAudioProcessor { handleLongSilenceDetected() }

        // Set initial state
        runBlocking {
            val skipSilence = dataStore.get(SkipSilenceKey, false)
            val instantSkip = dataStore.get(SkipSilenceInstantKey, false)
            silenceProcessor.instantModeEnabled = skipSilence && instantSkip
        }

        val useAudioTrackParams = runBlocking {
            dataStore.get(AudioTrackPlaybackParamsKey, true)
        }

        val player = ExoPlayer.Builder(this)
            .setMediaSourceFactory(createMediaSourceFactory())
            .setRenderersFactory(createRenderersFactory(eqProcessor, silenceProcessor, useAudioTrackParams))
            .setHandleAudioBecomingNoisy(true)
            .setWakeMode(C.WAKE_MODE_NETWORK)
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(C.USAGE_MEDIA)
                    .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
                    .build(),
                false,
            )
            .setSeekBackIncrementMs(5000)
            .setSeekForwardIncrementMs(5000)
            .setDeviceVolumeControlEnabled(true)
            // Generous buffer so short connectivity drops are ridden out from
            // buffered audio instead of ending in an underrun glitch.
            .setLoadControl(
                run {
                    val adaptive = runBlocking { dataStore.get(AdaptiveNetworkStreamingKey, true) }
                    val profile = if (adaptive) getSystemService<ConnectivityManager>()?.let(NetworkStreamingProfile::current) else null
                    DefaultLoadControl.Builder()
                        .setBufferDurationsMs(
                            /* minBufferMs = */ 60_000,
                            /* maxBufferMs = */ 120_000,
                            /* bufferForPlaybackMs = */ profile?.bufferForPlaybackMs ?: 250,
                            /* bufferForPlaybackAfterRebufferMs = */ profile?.bufferForPlaybackAfterRebufferMs ?: 1_000,
                        ).build()
                },
            )
            .build()

        playerSilenceProcessors[player] = silenceProcessor
        playerEqualizerProcessors[player] = eqProcessor

        player.apply {
                runBlocking {
                    volume = if (isMuted.value) 0f else dataStore.get(PlayerVolumeKey, 1f).coerceIn(0f, 1f)
                    val offload = dataStore.get(AudioOffload, false)
                    val crossfade = dataStore.get(CrossfadeEnabledKey, false)
                    setOffloadEnabled(if (crossfade) false else offload)
                    skipSilenceEnabled = dataStore.get(SkipSilenceKey, false)
                    val tempo = dataStore.get(PlaybackTempoKey, 1.0f)
                    val pitchSemitones = dataStore.get(PlaybackPitchKey, 0)
                    playbackParameters = PlaybackParameters(tempo, 2f.pow(pitchSemitones.toFloat() / 12))
                }
                addAnalyticsListener(PlaybackStatsListener(false, this@MusicService))

                // Cleanup handled manually in onDestroy/release
            }
        return player
    }

    private fun setupAudioFocusRequest() {
        audioFocusRequest = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
            .setAudioAttributes(
                android.media.AudioAttributes.Builder()
                    .setUsage(android.media.AudioAttributes.USAGE_MEDIA)
                    .setContentType(android.media.AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build()
            )
            .setOnAudioFocusChangeListener { focusChange ->
                handleAudioFocusChange(focusChange)
            }
            .setAcceptsDelayedFocusGain(true)
            .build()
    }

    private fun handleAudioFocusChange(focusChange: Int) {
        when (focusChange) {

            AudioManager.AUDIOFOCUS_GAIN,
            AudioManager.AUDIOFOCUS_GAIN_TRANSIENT -> {
                duckRestoreJob?.cancel()
                duckRestoreJob = null
                hasAudioFocus = true

                if (wasPlayingBeforeAudioFocusLoss && !player.isPlaying && !reentrantFocusGain) {
                    reentrantFocusGain = true
                    scope.launch {
                        delay(300)
                        if (hasAudioFocus && wasPlayingBeforeAudioFocusLoss && !player.isPlaying) {
                            // Don't start local playback if casting
                            if (castConnectionHandler?.isCasting?.value != true) {
                                player.play()
                            }
                            wasPlayingBeforeAudioFocusLoss = false
                        }
                        reentrantFocusGain = false
                    }
                }

                audioFocusDuckFactor = 1f
                applyPrimaryVolume()
                applySecondaryVolume()
                lastAudioFocusState = focusChange
            }

            AudioManager.AUDIOFOCUS_LOSS -> {
                duckRestoreJob?.cancel()
                duckRestoreJob = null
                hasAudioFocus = false
                wasPlayingBeforeAudioFocusLoss = player.isPlaying
                if (player.isPlaying) {
                    player.pause()
                }
                abandonAudioFocus()
                lastAudioFocusState = focusChange
            }

            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT -> {
                duckRestoreJob?.cancel()
                duckRestoreJob = null
                hasAudioFocus = false
                wasPlayingBeforeAudioFocusLoss = player.isPlaying
                if (player.isPlaying) {
                    player.pause()
                }
                lastAudioFocusState = focusChange
            }

            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK -> {
                hasAudioFocus = false
                wasPlayingBeforeAudioFocusLoss = player.isPlaying
                if (player.isPlaying) {
                    audioFocusDuckFactor = 0.2f
                    applyPrimaryVolume()
                    applySecondaryVolume()
                }
                lastAudioFocusState = focusChange
                duckRestoreJob?.cancel()
                duckRestoreJob = scope.launch {
                    delay(3500)
                    if (lastAudioFocusState == AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK && player.isPlaying) {
                        audioFocusDuckFactor = 1f
                        applyPrimaryVolume()
                        applySecondaryVolume()
                        Timber.tag(TAG).d("Restored ducked volume after timeout")
                    }
                }
            }

            AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK -> {
                duckRestoreJob?.cancel()
                duckRestoreJob = null
                hasAudioFocus = true
                audioFocusDuckFactor = 1f
                applyPrimaryVolume()
                applySecondaryVolume()
                lastAudioFocusState = focusChange
            }
        }
    }

    private fun requestAudioFocus(): Boolean {
        if (hasAudioFocus) return true

        audioFocusRequest?.let { request ->
            val result = audioManager.requestAudioFocus(request)
            hasAudioFocus = result == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
            return hasAudioFocus
        }
        return false
    }

    private fun abandonAudioFocus() {
        if (hasAudioFocus) {
            audioFocusRequest?.let { request ->
                audioManager.abandonAudioFocusRequest(request)
                hasAudioFocus = false
            }
        }
    }

    private fun clearPersistedQueueFiles() {
        runCatching { filesDir.resolve(PERSISTENT_QUEUE_FILE).delete() }
        runCatching { filesDir.resolve(PERSISTENT_AUTOMIX_FILE).delete() }
        runCatching { filesDir.resolve(PERSISTENT_PLAYER_STATE_FILE).delete() }
    }

    fun hasAudioFocusForPlayback(): Boolean {
        return hasAudioFocus
    }

    private fun waitOnNetworkError() {
        if (waitingForNetworkConnection.value) return

        // Check if we've exceeded max retry attempts
        if (retryCount >= MAX_RETRY_COUNT) {
            Timber.tag(TAG).w("Max retry count ($MAX_RETRY_COUNT) reached, stopping playback")
            stopOnError()
            retryCount = 0
            return
        }

        waitingForNetworkConnection.value = true

        // Start a retry timer with exponential backoff
        retryJob?.cancel()
        retryJob = scope.launch {
            // Exponential backoff: 3s, 6s, 12s, 24s... max 30s
            val delayMs = minOf(3000L * (1 shl retryCount), 30000L)
            Timber.tag(TAG).d("Waiting ${delayMs}ms before retry attempt ${retryCount + 1}/$MAX_RETRY_COUNT")
            delay(delayMs)

            if (isNetworkConnected.value && waitingForNetworkConnection.value) {
                retryCount++
                triggerRetry()
            }
        }
    }

    private fun triggerRetry() {
        waitingForNetworkConnection.value = false
        retryJob?.cancel()

        if (player.currentMediaItem != null) {
            // After 3+ failed retries, try to refresh the stream URL by seeking to current position
            // This forces ExoPlayer to re-resolve the data source and get a fresh URL
            if (retryCount > 3) {
                Timber.tag(TAG).d("Retry count > 3, attempting to refresh stream URL")
                val currentPosition = player.currentPosition
                player.seekTo(player.currentMediaItemIndex, currentPosition)
            }
            player.prepare()
            // Don't call play() here - let the player auto-resume via playWhenReady
            // This avoids stealing audio focus during retry attempts
        }
    }

    private fun skipOnError() {
        /**
         * Auto skip to the next media item on error.
         *
         * To prevent a "runaway diesel engine" scenario, force the user to take action after
         * too many errors come up too quickly. Pause to show player "stopped" state
         */
        consecutivePlaybackErr += 2
        val nextWindowIndex = player.nextMediaItemIndex

        if (consecutivePlaybackErr <= MAX_CONSECUTIVE_ERR && nextWindowIndex != C.INDEX_UNSET) {
            player.seekTo(nextWindowIndex, C.TIME_UNSET)
            player.prepare()
            // Don't start local playback if casting
            if (castConnectionHandler?.isCasting?.value != true) {
                player.play()
            }
            return
        }

        player.pause()
        consecutivePlaybackErr = 0
    }

    private fun stopOnError() {
        player.pause()
    }

    private fun updateNotification() {
        mediaSession.setCustomLayout(
            listOf(
                CommandButton
                    .Builder()
                    .setDisplayName(
                        getString(
                            if (currentSong.value?.song?.liked ==
                                true
                            ) {
                                R.string.action_remove_like
                            } else {
                                R.string.action_like
                            },
                        ),
                    )
                    .setIconResId(if (currentSong.value?.song?.liked == true) R.drawable.ic_heart else R.drawable.ic_heart_outline)
                    .setSessionCommand(CommandToggleLike)
                    .setEnabled(currentSong.value != null)
                    .build(),
                CommandButton
                    .Builder()
                    .setDisplayName(
                        getString(
                            when (player.repeatMode) {
                                REPEAT_MODE_OFF -> R.string.repeat_mode_off
                                REPEAT_MODE_ONE -> R.string.repeat_mode_one
                                REPEAT_MODE_ALL -> R.string.repeat_mode_all
                                else -> throw IllegalStateException()
                            },
                        ),
                    ).setIconResId(
                        when (player.repeatMode) {
                            REPEAT_MODE_OFF -> R.drawable.repeat
                            REPEAT_MODE_ONE -> R.drawable.repeat_one_on
                            REPEAT_MODE_ALL -> R.drawable.repeat_on
                            else -> throw IllegalStateException()
                        },
                    ).setSessionCommand(CommandToggleRepeatMode)
                    .build(),
                CommandButton
                    .Builder()
                    .setDisplayName(getString(if (player.shuffleModeEnabled) R.string.action_shuffle_off else R.string.action_shuffle_on))
                    .setIconResId(if (player.shuffleModeEnabled) R.drawable.shuffle_on else R.drawable.shuffle)
                    .setSessionCommand(CommandToggleShuffle)
                    .build(),
                CommandButton.Builder()
                    .setDisplayName(getString(R.string.start_radio))
                    .setIconResId(R.drawable.radio)
                    .setSessionCommand(CommandToggleStartRadio)
                    .setEnabled(currentSong.value != null)
                    .build(),
            ),
        )
    }

    private suspend fun recoverSong(
        mediaId: String,
        playbackData: InnerTubeXPlayer.PlaybackData? = null
    ) {
        val song = database.song(mediaId).first()
        val mediaMetadata = withContext(Dispatchers.Main) {
            player.findNextMediaItemById(mediaId)?.metadata
        } ?: return
        val duration = song?.song?.duration?.takeIf { it != -1 }
            ?: mediaMetadata.duration.takeIf { it != -1 }
            ?: (playbackData?.videoDetails ?: YTPlayerUtils.playerResponseForMetadata(mediaId)
                .getOrNull()?.videoDetails)?.lengthSeconds?.toInt()
            ?: -1
        database.query {
            if (song == null) insert(mediaMetadata.copy(duration = duration))
            else {
                var updatedSong = song.song
                if (song.song.duration == -1) {
                    updatedSong = updatedSong.copy(duration = duration)
                }
                // Update isVideo flag if it's different from the current value
                if (song.song.isVideo != mediaMetadata.isVideoSong) {
                    updatedSong = updatedSong.copy(isVideo = mediaMetadata.isVideoSong)
                }
                if (updatedSong != song.song) {
                    update(updatedSong)
                }
            }
        }
        if (!database.hasRelatedSongs(mediaId)) {
            val nextResult = YouTube.next(WatchEndpoint(videoId = mediaId)).getOrNull()
            val candidateSongs = mutableListOf<SongItem>()

            nextResult?.relatedEndpoint?.let { endpoint ->
                YouTube.related(endpoint).getOrNull()?.songs?.let { candidateSongs.addAll(it) }
            }

            if (candidateSongs.isEmpty() && nextResult != null && nextResult.items.isNotEmpty()) {
                candidateSongs.addAll(nextResult.items.filter { it.id != mediaId })
            }

            if (candidateSongs.isNotEmpty()) {
                database.query {
                    candidateSongs
                        .map(SongItem::toMediaMetadata)
                        .onEach(::insert)
                        .map {
                            RelatedSongMap(
                                songId = mediaId,
                                relatedSongId = it.id
                            )
                        }
                        .forEach(::insert)
                }
            }
        }
    }

    fun playQueue(
        queue: Queue,
        playWhenReady: Boolean = true,
    ) {
        if (!scope.isActive) scope = CoroutineScope(Dispatchers.Main) + Job()

        // Safety Check : Ensuring player is initilized
        if (!playerInitialized.value) {
            Timber.tag(TAG).w("playQueue called before player initialization, queuing request")
            scope.launch {
                playerInitialized.first { it }
                playQueue(queue, playWhenReady)
            }
            return
        }

        playQueueJob?.cancel()
        playQueueJob = null

        // Manually switching to a different song — tapping a track in a
        // playlist/album/queue, not just pressing next/previous — is still a
        // manual navigation action, so it crossfades under the same
        // conditions as manual next/previous. This now also covers queues that
        // start from a single "preload" item (Charts, Explore, Stats, Listen
        // Together sync, and "Start radio"): we crossfade into the preload item
        // on the secondary player immediately, then let the background
        // coroutine fill in the rest of the queue around it once resolved.
        // Requires the player to actually be playing, since the fade ramp
        // pauses while the primary player is paused.
        val canAttemptQueueCrossfade =
            crossfadeEnabled &&
                crossfadeManualSkipEnabled &&
                !isCrossfading &&
                castConnectionHandler?.isCasting?.value != true &&
                player.duration != C.TIME_UNSET &&
                player.playbackState != STATE_IDLE &&
                player.isPlaying

        Timber.tag(TAG).d(
            "playQueue: canAttemptQueueCrossfade=%s (preloadItem=%s crossfadeEnabled=%s manualSkip=%s isCrossfading=%s casting=%s duration=%s playbackState=%s)",
            canAttemptQueueCrossfade,
            queue.preloadItem != null,
            crossfadeEnabled,
            crossfadeManualSkipEnabled,
            isCrossfading,
            castConnectionHandler?.isCasting?.value,
            player.duration,
            player.playbackState,
        )

        currentQueue = queue
        queueTitle = null
        radioChipsJob?.cancel()
        radioChipsJob = null
        radioChips.value = emptyList()
        automixItems.value = emptyList()
        val persistShuffleAcrossQueues = dataStore.get(PersistentShuffleAcrossQueuesKey, false)
        val previousShuffleEnabled = player.shuffleModeEnabled
        if (!canAttemptQueueCrossfade) {
            cancelCrossfadeIfActive()
            if (!persistShuffleAcrossQueues) {
                player.shuffleModeEnabled = false
            }
        }
        // Reset original queue size when starting a new queue
        originalQueueSize = 0
        // When crossfade is on and the queue starts from a preload item, begin
        // the fade immediately against just that item on the secondary player
        // (instead of the synchronous instant-replace below). The background
        // coroutine then inserts the rest of the queue around the now-playing
        // preload item once it resolves. Falls back to the instant preload if a
        // crossfade is already in flight or couldn't start.
        var preloadQueueCrossfadeStarted = false
        if (canAttemptQueueCrossfade && queue.preloadItem != null) {
            preloadQueueCrossfadeStarted =
                startQueueCrossfadeWithPreload(queue, persistShuffleAcrossQueues)
            if (!preloadQueueCrossfadeStarted && !persistShuffleAcrossQueues) {
                player.shuffleModeEnabled = false
            }
        }
        if (!preloadQueueCrossfadeStarted && queue.preloadItem != null) {
            player.setMediaItem(queue.preloadItem!!.toMediaItem())
            player.prepare()
            player.playWhenReady = playWhenReady
        }
        playQueueJob = scope.launch(SilentHandler) {
            val initialStatusResult =
                withContext(Dispatchers.IO) {
                    runCatching {
                        queue.getInitialStatus()
                            .filterExplicit(dataStore.get(HideExplicitKey, false))
                            .filterVideoSongs(dataStore.get(HideVideoSongsKey, false))
                    }
                }
            if (!isActive || currentQueue != queue) return@launch
            if (queue.preloadItem != null && player.playbackState == STATE_IDLE) return@launch

            val initialStatus = initialStatusResult.getOrNull()
            if (initialStatus == null || initialStatus.items.isEmpty()) {
                Timber.tag(TAG).w(
                    initialStatusResult.exceptionOrNull(),
                    "playQueue: getInitialStatus() failed or returned 0 items — queue remaining items: %d",
                    player.mediaItemCount,
                )
                if (queue.preloadItem != null && player.mediaItemCount <= 1) {
                    Timber.tag(TAG).i("playQueue: Attempting seamless radio fallback for preload item")
                    startRadioSeamlessly()
                }
                return@launch
            }

            if (initialStatus.title != null) {
                queueTitle = initialStatus.title
            }

            if (queue.radioChips != null) {
                radioChipsJob = scope.launch {
                    queue.radioChips!!.collect {
                        timber.log.Timber.tag("Chippy").e("MusicService collected chips from Queue! Size: ${it.size}")
                        radioChips.value = it
                    }
                }
            }
            // Track original queue size for shuffle playlist first feature
            originalQueueSize = initialStatus.items.size

            // Full-queue crossfade path: only when there was no preload item
            // (the preload path already started its fade above). Guarding here
            // prevents a second crossfade attempt once the full queue resolves.
            if (canAttemptQueueCrossfade && queue.preloadItem == null) {
                Timber.tag(TAG).d(
                    "playQueue: attempting queue crossfade (items=%d targetIndex=%d)",
                    initialStatus.items.size,
                    initialStatus.mediaItemIndex,
                )
                if (startQueueCrossfade(initialStatus, persistShuffleAcrossQueues)) {
                    Timber.tag(TAG).d("playQueue: queue crossfade started successfully")
                    return@launch
                } else {
                    Timber.tag(TAG).d("playQueue: startQueueCrossfade returned false, falling back to instant replace")
                }
            }

            if (!isActive || currentQueue != queue) return@launch

            if (queue.preloadItem != null) {
                val actualIndex = initialStatus.items.indexOfFirst { it.mediaId == queue.preloadItem!!.id }
                val targetIndex = if (actualIndex != -1) actualIndex else initialStatus.mediaItemIndex.coerceIn(0, initialStatus.items.size)

                if (player.mediaItemCount > 1) {
                    player.removeMediaItems(1, player.mediaItemCount)
                }

                if (targetIndex < initialStatus.items.size) {
                    player.addMediaItems(0, initialStatus.items.subList(0, targetIndex))
                    player.addMediaItems(initialStatus.items.subList(targetIndex + 1, initialStatus.items.size))
                    if (actualIndex != -1) {
                        player.replaceMediaItem(targetIndex, initialStatus.items[targetIndex])
                    }
                } else {
                    player.addMediaItems(0, initialStatus.items)
                }
            } else {
                player.setMediaItems(
                    initialStatus.items,
                    if (initialStatus.mediaItemIndex >
                        0
                    ) {
                        initialStatus.mediaItemIndex
                    } else {
                        0
                    },
                    initialStatus.position,
                )
                player.prepare()
                player.playWhenReady = playWhenReady
            }

            // Rebuild shuffle order if shuffle is enabled
            if (player.shuffleModeEnabled) {
                val shufflePlaylistFirst = dataStore.get(ShufflePlaylistFirstKey, false)
                applyShuffleOrder(player.currentMediaItemIndex, player.mediaItemCount, shufflePlaylistFirst)
            }
        }
    }

    fun startRadioSeamlessly() {
        // Safety Check: Ensure Player is initilized
        if (!playerInitialized.value) {
            Timber.tag(TAG).w("startRadioSeamlessly called before player initialization")
            return
        }

        val currentMediaMetadata = player.currentMetadata ?: return

        val currentIndex = player.currentMediaItemIndex
        val currentMediaId = currentMediaMetadata.id

        playQueueJob = scope.launch(SilentHandler) {
            // Use simple videoId to let YouTube personalize recommendations
            val radioQueue = YouTubeQueue(
                endpoint = WatchEndpoint(
                    videoId = currentMediaId,
                    playlistId = "RDAMVM$currentMediaId"
                )
            )

            try {
                val initialStatus = withContext(Dispatchers.IO) {
                    radioQueue.getInitialStatus()
                        .filterExplicit(dataStore.get(HideExplicitKey, false))
                        .filterVideoSongs(dataStore.get(HideVideoSongsKey, false))
                }

                if (initialStatus.title != null) {
                    queueTitle = initialStatus.title
                }

                if (radioQueue.radioChips != null) {
                    radioChipsJob?.cancel()
                    radioChipsJob = scope.launch {
                        radioQueue.radioChips!!.collect {
                            radioChips.value = it
                        }
                    }
                }

                // Filter radio items to exclude current media item
                val radioItems = initialStatus.items.filter { item ->
                    item.mediaId != currentMediaId
                }

                if (radioItems.isNotEmpty()) {
                    val itemCount = player.mediaItemCount

                    if (itemCount > currentIndex + 1) {
                        player.removeMediaItems(currentIndex + 1, itemCount)
                    }

                    player.addMediaItems(currentIndex + 1, radioItems)
                    if (player.shuffleModeEnabled) {
                        val shufflePlaylistFirst = dataStore.get(ShufflePlaylistFirstKey, false)
                        applyShuffleOrder(player.currentMediaItemIndex, player.mediaItemCount, shufflePlaylistFirst)
                    }
                }

                currentQueue = radioQueue
            } catch (e: Exception) {
                // Fallback: try with related endpoint
                try {
                    val nextResult = withContext(Dispatchers.IO) {
                        YouTube.next(WatchEndpoint(videoId = currentMediaId)).getOrNull()
                    }
                    nextResult?.relatedEndpoint?.let { relatedEndpoint ->
                        val relatedPage = withContext(Dispatchers.IO) {
                            YouTube.related(relatedEndpoint).getOrNull()
                        }
                        relatedPage?.songs?.let { songs ->
                            val radioItems = songs
                                .filter { it.id != currentMediaId }
                                .map { it.toMediaItem() }
                                .filterExplicit(dataStore.get(HideExplicitKey, false))
                                .filterVideoSongs(dataStore.get(HideVideoSongsKey, false))

                            if (radioItems.isNotEmpty()) {
                                val itemCount = player.mediaItemCount
                                if (itemCount > currentIndex + 1) {
                                    player.removeMediaItems(currentIndex + 1, itemCount)
                                }
                                player.addMediaItems(currentIndex + 1, radioItems)
                                if (player.shuffleModeEnabled) {
                                    val shufflePlaylistFirst = dataStore.get(ShufflePlaylistFirstKey, false)
                                    applyShuffleOrder(player.currentMediaItemIndex, player.mediaItemCount, shufflePlaylistFirst)
                                }
                            }
                        }
                    }
                } catch (_: Exception) {
                    // Silent fail
                }
            }
        }
    }

    fun applyRadioChip(chip: RadioChip) {
        val currentMediaMetadata = player.currentMetadata ?: return
        val currentMediaId = currentMediaMetadata.id
        val currentIndex = player.currentMediaItemIndex

        val endpoint = (currentQueue as? YouTubeQueue)?.endpoint?.copy(params = chip.params)
            ?: com.music.innertube.models.WatchEndpoint(
                videoId = currentMediaId,
                playlistId = "RDAMVM$currentMediaId",
                params = chip.params
            )

        playQueueJob = scope.launch(SilentHandler) {
            val radioQueue = YouTubeQueue(
                endpoint = endpoint
            )

            try {
                val initialStatus = withContext(Dispatchers.IO) {
                    radioQueue.getInitialStatus()
                        .filterExplicit(dataStore.get(HideExplicitKey, false))
                        .filterVideoSongs(dataStore.get(HideVideoSongsKey, false))
                }

                if (initialStatus.title != null) {
                    queueTitle = initialStatus.title
                }

                if (radioQueue.radioChips != null) {
                    radioChipsJob?.cancel()
                    radioChipsJob = scope.launch {
                        radioQueue.radioChips!!.collect {
                            radioChips.value = it.map { rc -> 
                                if (rc.title == chip.title) rc.copy(isSelected = true) else rc.copy(isSelected = false)
                            }
                        }
                    }
                }

                // Filter radio items to exclude current media item
                val radioItems = initialStatus.items.filter { item ->
                    item.mediaId != currentMediaId
                }

                if (radioItems.isNotEmpty()) {
                    val itemCount = player.mediaItemCount

                    if (itemCount > currentIndex + 1) {
                        player.removeMediaItems(currentIndex + 1, itemCount)
                    }

                    player.addMediaItems(currentIndex + 1, radioItems)
                    if (player.shuffleModeEnabled) {
                        val shufflePlaylistFirst = dataStore.get(ShufflePlaylistFirstKey, false)
                        applyShuffleOrder(player.currentMediaItemIndex, player.mediaItemCount, shufflePlaylistFirst)
                    }
                }

                this@MusicService.currentQueue = radioQueue
            } catch (e: Exception) {
                timber.log.Timber.tag(TAG).e(e, "Failed to apply radio chip")
            }
        }
    }

    fun refreshChipsForCurrentSong() {
        val currentQueue = currentQueue // Use smart cast via local variable
        if (currentQueue != null && currentQueue !is YouTubeQueue) {
            val isRestoredRadio = (currentQueue as? ListQueue)?.isRadio == true
            if (!isRestoredRadio) {
                radioChips.value = emptyList()
                return
            }
        }
        
        val currentMediaMetadata = player.currentMetadata ?: return
        val currentMediaId = currentMediaMetadata.id

        // Only auto-refresh when in a radio-style queue (RDAMVM or similar)
        // so we don't override chips for a chip-filtered queue the user selected
        scope.launch(SilentHandler) {
            val radioQueue = YouTubeQueue(
                endpoint = WatchEndpoint(
                    videoId = currentMediaId,
                    playlistId = "RDAMVM$currentMediaId"
                )
            )
            try {
                var nextResult = withContext(Dispatchers.IO) {
                    com.music.innertube.YouTube.next(
                        radioQueue.endpoint
                    ).getOrNull()
                }

                if (nextResult == null || nextResult.radioChips.isEmpty()) {
                    nextResult = withContext(Dispatchers.IO) {
                        com.music.innertube.YouTube.next(
                            WatchEndpoint(videoId = currentMediaId)
                        ).getOrNull()
                    }
                }

                if (nextResult != null && nextResult.radioChips.isNotEmpty()) {
                    radioChipsJob?.cancel()
                    // We directly update the chips' value from the nextResult
                    // no need to collect the dummy radioQueue stateflow
                    radioChips.value = nextResult.radioChips
                    timber.log.Timber.tag("Chippy").d("refreshChipsForCurrentSong: pushed ${nextResult.radioChips.size} chips for $currentMediaId")
                } else if (currentQueue == null) {
                    // No chips from API and no existing radio queue - clear chips
                    radioChips.value = emptyList()
                }
            } catch (_: Exception) {
                // Silently fail — chips are optional UX enhancement
            }
        }
    }

    fun getAutomixAlbum(albumId: String) {
        scope.launch(SilentHandler) {
            YouTube
                .album(albumId)
                .onSuccess {
                    getAutomix(it.album.playlistId)
                }
        }
    }

    fun getAutomix(playlistId: String) {
        if (dataStore.get(SimilarContent, true) &&
            !(dataStore.get(DisableLoadMoreWhenRepeatAllKey, false) && player.repeatMode == REPEAT_MODE_ALL)) {
            scope.launch(SilentHandler) {
                try {
                    // Try primary method
                    YouTube.next(WatchEndpoint(playlistId = playlistId))
                        .onSuccess { firstResult ->
                            YouTube.next(WatchEndpoint(playlistId = firstResult.endpoint.playlistId))
                                .onSuccess { secondResult ->
                                    automixItems.value = secondResult.items.map { song ->
                                        song.toMediaItem()
                                    }
                                }
                                .onFailure {
                                    // Fallback: use first result items
                                    if (firstResult.items.isNotEmpty()) {
                                        automixItems.value = firstResult.items.map { song ->
                                            song.toMediaItem()
                                        }
                                    }
                                }
                        }
                        .onFailure {
                            // Fallback: try with radio format
                            val currentSong = player.currentMetadata
                            if (currentSong != null) {
                                // Use simple videoId for better personalized recommendations
                                YouTube.next(WatchEndpoint(
                                    videoId = currentSong.id
                                )).onSuccess { radioResult ->
                                    val filteredItems = radioResult.items
                                        .filter { it.id != currentSong.id }
                                        .map { it.toMediaItem() }
                                    if (filteredItems.isNotEmpty()) {
                                        automixItems.value = filteredItems
                                    }
                                }.onFailure {
                                    // Final fallback: try related endpoint
                                    YouTube.next(WatchEndpoint(videoId = currentSong.id)).getOrNull()?.relatedEndpoint?.let { relatedEndpoint ->
                                        YouTube.related(relatedEndpoint).onSuccess { relatedPage ->
                                            val relatedItems = relatedPage.songs
                                                .filter { it.id != currentSong.id }
                                                .map { it.toMediaItem() }
                                            if (relatedItems.isNotEmpty()) {
                                                automixItems.value = relatedItems

                                            }
                                        }
                                    }
                                }
                            }
                        }
                } catch (_: Exception) {
                    // Silent fail
                }
            }
        }
    }

    fun addToQueueAutomix(
        item: MediaItem,
        position: Int,
    ) {
        automixItems.value =
            automixItems.value.toMutableList().apply {
                removeAt(position)
            }
        addToQueue(listOf(item))
    }

    fun playNextAutomix(
        item: MediaItem,
        position: Int,
    ) {
        automixItems.value =
            automixItems.value.toMutableList().apply {
                removeAt(position)
            }
        playNext(listOf(item))
    }

    fun clearAutomix() {
        automixItems.value = emptyList()
    }

    fun playNext(items: List<MediaItem>) {
        // If queue is empty or player is idle, play immediately instead
        if (player.mediaItemCount == 0 || player.playbackState == STATE_IDLE) {
            player.setMediaItems(items)
            player.prepare()
            // Don't start local playback if casting
            if (castConnectionHandler?.isCasting?.value != true) {
                player.play()
            }
            return
        }

        // Remove duplicates if enabled
        if (dataStore.get(PreventDuplicateTracksInQueueKey, false)) {
            val itemIds = items.map { it.mediaId }.toSet()
            val indicesToRemove = mutableListOf<Int>()
            val currentIndex = player.currentMediaItemIndex

            for (i in 0 until player.mediaItemCount) {
                if (i != currentIndex && player.getMediaItemAt(i).mediaId in itemIds) {
                    indicesToRemove.add(i)
                }
            }

            // Remove from highest index to lowest to maintain index stability
            indicesToRemove.sortedDescending().forEach { index ->
                player.removeMediaItem(index)
            }
        }

        val insertIndex = player.currentMediaItemIndex + 1
        val shuffleEnabled = player.shuffleModeEnabled

        // Insert items immediately after the current item in the window/index space
        player.addMediaItems(insertIndex, items)
        player.prepare()

        if (shuffleEnabled) {
            // Rebuild shuffle order so that newly inserted items are played next
            val timeline = player.currentTimeline
            if (!timeline.isEmpty) {
                val size = timeline.windowCount
                val currentIndex = player.currentMediaItemIndex

                // Newly inserted indices are a contiguous range [insertIndex, insertIndex + items.size)
                val newIndices = (insertIndex until (insertIndex + items.size)).toSet()

                // Collect existing shuffle traversal order excluding current index
                val orderAfter = mutableListOf<Int>()
                var idx = currentIndex
                while (true) {
                    idx = timeline.getNextWindowIndex(idx, Player.REPEAT_MODE_OFF, /*shuffleModeEnabled=*/true)
                    if (idx == C.INDEX_UNSET) break
                    if (idx != currentIndex) orderAfter.add(idx)
                }

                val prevList = mutableListOf<Int>()
                var pIdx = currentIndex
                while (true) {
                    pIdx = timeline.getPreviousWindowIndex(pIdx, Player.REPEAT_MODE_OFF, /*shuffleModeEnabled=*/true)
                    if (pIdx == C.INDEX_UNSET) break
                    if (pIdx != currentIndex) prevList.add(pIdx)
                }
                prevList.reverse() // preserve original forward order

                // Build new shuffle order: played -> current -> newly inserted -> remaining
                val nextBlock = (insertIndex until (insertIndex + items.size)).toList()
                val finalOrder = IntArray(size)
                var pos = 0
                prevList
                    .filter { it !in newIndices }
                    .forEach { if (it in 0 until size) finalOrder[pos++] = it }
                finalOrder[pos++] = currentIndex
                nextBlock.forEach { if (it in 0 until size) finalOrder[pos++] = it }
                orderAfter
                    .filter { it !in newIndices }
                    .forEach { if (pos < size) finalOrder[pos++] = it }

                // Fill any missing indices (safety) to ensure a full permutation
                if (pos < size) {
                    for (i in 0 until size) {
                        if (!finalOrder.contains(i)) {
                            finalOrder[pos++] = i
                            if (pos == size) break
                        }
                    }
                }

                player.setShuffleOrder(DefaultShuffleOrder(finalOrder, System.currentTimeMillis()))
            }
        }
    }

    
    /**
     * Marks [mediaId] as belonging to the Cache Playlist by setting [dateDownload],
     * but ONLY if the full file (byte 0 through contentLength) is actually present
     * in playerCache. This must only be called from a genuine "track finished
     * naturally" signal (see onMediaItemTransition's AUTO-reason handling) —
     * never from raw dataSpec/chunk resolution, since the player's background
     * prefetch can finish downloading a short file in seconds, long before the
     * user has actually listened to it (or even if they skipped away early).
     *
     * No-op if already marked downloaded, or if we don't yet know the file's
     * contentLength (FormatEntity not fetched yet).
     */

    private suspend fun markCachedIfFullyDownloaded(mediaId: String) {
        val song = database.song(mediaId).first() ?: return
        if (song.song.dateDownload != null || song.song.isDownloaded) return
        val contentLength = song.format?.contentLength ?: return
        // Do not use runBlocking here, just suspend function call
        if (!playerCache.isCached(mediaId, 0, contentLength)) return
        database.query {
            update(song.song.copy(dateDownload = java.time.LocalDateTime.now()))
        }
    }

    fun addToQueue(items: List<MediaItem>) {
        // Remove duplicates if enabled
        if (dataStore.get(PreventDuplicateTracksInQueueKey, false)) {
            val itemIds = items.map { it.mediaId }.toSet()
            val indicesToRemove = mutableListOf<Int>()
            val currentIndex = player.currentMediaItemIndex

            for (i in 0 until player.mediaItemCount) {
                if (i != currentIndex && player.getMediaItemAt(i).mediaId in itemIds) {
                    indicesToRemove.add(i)
                }
            }

            // Remove from highest index to lowest to maintain index stability
            indicesToRemove.sortedDescending().forEach { index ->
                player.removeMediaItem(index)
            }
        }

        player.addMediaItems(items)
        if (player.shuffleModeEnabled) {
            val shufflePlaylistFirst = dataStore.get(ShufflePlaylistFirstKey, false)
            applyShuffleOrder(player.currentMediaItemIndex, player.mediaItemCount, shufflePlaylistFirst)
        }
        player.prepare()
    }

    fun toggleLibrary() {
        scope.launch {
            val songToToggle = currentSong.first()
            songToToggle?.let {
                val isInLibrary = it.song.inLibrary != null
                val token = if (isInLibrary) it.song.libraryRemoveToken else it.song.libraryAddToken

                // Call YouTube API with feedback token if available
                token?.let { feedbackToken ->
                    YouTube.feedback(listOf(feedbackToken))
                }

                // Update local database
                database.query {
                    update(it.song.toggleLibrary())
                }
                currentMediaMetadata.value = player.currentMetadata
            }
        }
    }

    fun toggleLike() {
        scope.launch {
            val songToToggle = currentSong.first()
            songToToggle?.let {
                val song = it.song.toggleLike()
                database.query {
                    update(song)
                    syncUtils.likeSong(song)

                    // Check if auto-download on like is enabled and the song is now liked
                    if (dataStore.get(AutoDownloadOnLikeKey, false) && song.liked) {
                        // Trigger download for the liked song
                        val downloadRequest =
                            androidx.media3.exoplayer.offline.DownloadRequest
                                .Builder(song.id, song.id.toUri())
                                .setCustomCacheKey(song.id)
                                .setData(song.title.toByteArray())
                                .build()
                        androidx.media3.exoplayer.offline.DownloadService.sendAddDownload(
                            this@MusicService,
                            ExoDownloadService::class.java,
                            downloadRequest,
                            false
                        )
                    }
                }
                currentMediaMetadata.value = player.currentMetadata
            }
        }
    }

    fun toggleStartRadio() {
        startRadioSeamlessly()
    }

    private fun applyEnhancerResult(enhancer: LoudnessEnhancer?, result: NormalizationGainResult): Boolean =
        try {
            if (enhancer != null) {
                enhancer.setTargetGain(result.enhancerGainMb)
                enhancer.enabled = result.enhancerGainMb > 0
            }
            true
        } catch (e: Exception) {
            Timber.tag(TAG).e(e, "Failed to apply LoudnessEnhancer gain=${result.enhancerGainMb} mB")
            reportException(e)
            false
        }

    private fun ensurePrimaryEnhancer(audioSessionId: Int): LoudnessEnhancer? {
        if (audioSessionId == C.AUDIO_SESSION_ID_UNSET || audioSessionId <= 0) return null
        if (loudnessEnhancer != null && loudnessEnhancerSessionId != audioSessionId) {
            Timber.tag(TAG).d("LoudnessEnhancer session changed ($loudnessEnhancerSessionId -> $audioSessionId), recreating")
            releaseLoudnessEnhancer()
        }
        if (loudnessEnhancer == null) {
            try {
                loudnessEnhancer = LoudnessEnhancer(audioSessionId)
                loudnessEnhancerSessionId = audioSessionId
                Timber.tag(TAG).d("LoudnessEnhancer created for sessionId=$audioSessionId")
            } catch (e: Exception) {
                reportException(e)
                loudnessEnhancer = null
                loudnessEnhancerSessionId = C.AUDIO_SESSION_ID_UNSET
            }
        }
        return loudnessEnhancer
    }

    private fun setupLoudnessEnhancer() {
        val targetPlayer = player
        val audioSessionId = targetPlayer.audioSessionId
        val currentMediaId = targetPlayer.currentMediaItem?.mediaId
        val normalizeAudio = audioNormalizationEnabled

        primaryNormalizationJob?.cancel()
        primaryNormalizationJob = null

        if (!normalizeAudio || currentMediaId == null) {
            primaryNormalizationFactor = 1f
            applyPrimaryVolume()
            if (!applyEnhancerResult(loudnessEnhancer, NormalizationGainResult(1f, 0))) {
                releaseLoudnessEnhancer()
            }
            return
        }

        val cachedLoudness = trackLoudnessCache[currentMediaId]
        if (cachedLoudness != null) {
            val result = AudioNormalizationMath.compute(true, cachedLoudness)
            primaryNormalizationFactor = result.volumeScale
            applyPrimaryVolume()
            val enhancer = ensurePrimaryEnhancer(audioSessionId)
            if (enhancer != null && !applyEnhancerResult(enhancer, result)) {
                releaseLoudnessEnhancer()
            }
            return
        }

        // Prevent stale boost or attenuation from the previous song bleeding into startup
        primaryNormalizationFactor = 1f
        applyPrimaryVolume()
        if (!applyEnhancerResult(loudnessEnhancer, NormalizationGainResult(1f, 0))) {
            releaseLoudnessEnhancer()
        }

        primaryNormalizationJob = scope.launch {
            try {
                val format = withContext(Dispatchers.IO) {
                    database.format(currentMediaId).first()
                }
                val resolvedLoudness = (format?.loudnessDb ?: format?.perceptualLoudnessDb)?.toFloat()
                if (resolvedLoudness != null) {
                    trackLoudnessCache[currentMediaId] = resolvedLoudness
                }

                if (player !== targetPlayer || targetPlayer.currentMediaItem?.mediaId != currentMediaId) {
                    return@launch
                }

                val result = AudioNormalizationMath.compute(audioNormalizationEnabled, resolvedLoudness)
                primaryNormalizationFactor = result.volumeScale
                applyPrimaryVolume()

                val enhancer = ensurePrimaryEnhancer(targetPlayer.audioSessionId)
                if (enhancer != null && !applyEnhancerResult(enhancer, result)) {
                    releaseLoudnessEnhancer()
                }
            } catch (e: Exception) {
                if (e !is kotlinx.coroutines.CancellationException) {
                    reportException(e)
                }
            }
        }
    }

    private fun releaseLoudnessEnhancer() {
        try {
            loudnessEnhancer?.release()
            Timber.tag(TAG).d("LoudnessEnhancer released")
        } catch (e: Exception) {
            reportException(e)
            Timber.tag(TAG).e(e, "Error releasing LoudnessEnhancer: ${e.message}")
        } finally {
            loudnessEnhancer = null
            loudnessEnhancerSessionId = C.AUDIO_SESSION_ID_UNSET
        }
    }

    /** Releases the enhancer that was kept alive for the outgoing player during a crossfade. */
    private fun releaseFadingLoudnessEnhancer() {
        try {
            fadingLoudnessEnhancer?.release()
        } catch (e: Exception) {
            reportException(e)
            Timber.tag(TAG).e(e, "Error releasing fading LoudnessEnhancer: ${e.message}")
        } finally {
            fadingLoudnessEnhancer = null
        }
    }

    private fun ensureSecondaryEnhancer(audioSessionId: Int): LoudnessEnhancer? {
        if (audioSessionId == C.AUDIO_SESSION_ID_UNSET || audioSessionId <= 0) return null
        if (secondaryLoudnessEnhancer != null && secondaryLoudnessEnhancerSessionId != audioSessionId) {
            releaseSecondaryLoudnessEnhancer()
        }
        if (secondaryLoudnessEnhancer == null) {
            try {
                secondaryLoudnessEnhancer = LoudnessEnhancer(audioSessionId)
                secondaryLoudnessEnhancerSessionId = audioSessionId
                Timber.tag(TAG).d("Secondary LoudnessEnhancer created for sessionId=$audioSessionId")
            } catch (e: Exception) {
                reportException(e)
                secondaryLoudnessEnhancer = null
                secondaryLoudnessEnhancerSessionId = C.AUDIO_SESSION_ID_UNSET
            }
        }
        return secondaryLoudnessEnhancer
    }

    private fun setupSecondaryLoudnessEnhancer(targetPlayer: ExoPlayer) {
        val currentMediaId = targetPlayer.currentMediaItem?.mediaId
        val normalizeAudio = audioNormalizationEnabled

        secondaryNormalizationJob?.cancel()
        secondaryNormalizationJob = null

        if (!normalizeAudio || currentMediaId == null) {
            secondaryNormalizationFactor = 1f
            applySecondaryVolume()
            if (!applyEnhancerResult(secondaryLoudnessEnhancer, NormalizationGainResult(1f, 0))) {
                releaseSecondaryLoudnessEnhancer()
            }
            return
        }

        val cachedLoudness = trackLoudnessCache[currentMediaId]
        if (cachedLoudness != null) {
            val result = AudioNormalizationMath.compute(true, cachedLoudness)
            secondaryNormalizationFactor = result.volumeScale
            applySecondaryVolume()
            val enhancer = ensureSecondaryEnhancer(targetPlayer.audioSessionId)
            if (enhancer != null && !applyEnhancerResult(enhancer, result)) {
                releaseSecondaryLoudnessEnhancer()
            }
            return
        }

        secondaryNormalizationFactor = 1f
        applySecondaryVolume()
        if (!applyEnhancerResult(secondaryLoudnessEnhancer, NormalizationGainResult(1f, 0))) {
            releaseSecondaryLoudnessEnhancer()
        }

        secondaryNormalizationJob = scope.launch {
            try {
                val format = withContext(Dispatchers.IO) {
                    database.format(currentMediaId).first()
                }
                val resolvedLoudness = (format?.loudnessDb ?: format?.perceptualLoudnessDb)?.toFloat()
                if (resolvedLoudness != null) {
                    trackLoudnessCache[currentMediaId] = resolvedLoudness
                }

                if (secondaryPlayer !== targetPlayer || targetPlayer.currentMediaItem?.mediaId != currentMediaId) {
                    return@launch
                }

                val result = AudioNormalizationMath.compute(audioNormalizationEnabled, resolvedLoudness)
                secondaryNormalizationFactor = result.volumeScale
                applySecondaryVolume()

                val enhancer = ensureSecondaryEnhancer(targetPlayer.audioSessionId)
                if (enhancer != null && !applyEnhancerResult(enhancer, result)) {
                    releaseSecondaryLoudnessEnhancer()
                }
            } catch (e: Exception) {
                if (e !is kotlinx.coroutines.CancellationException) {
                    reportException(e)
                }
            }
        }
    }

    private fun releaseSecondaryLoudnessEnhancer() {
        try {
            secondaryLoudnessEnhancer?.release()
            Timber.tag(TAG).d("Secondary LoudnessEnhancer released")
        } catch (e: Exception) {
            reportException(e)
            Timber.tag(TAG).e(e, "Error releasing secondary LoudnessEnhancer: ${e.message}")
        } finally {
            secondaryLoudnessEnhancer = null
            secondaryLoudnessEnhancerSessionId = C.AUDIO_SESSION_ID_UNSET
        }
    }

    private fun openAudioEffectSession() {
        if (isAudioEffectSessionOpened) return
        isAudioEffectSessionOpened = true
        setupLoudnessEnhancer()
        sendBroadcast(
            Intent(AudioEffect.ACTION_OPEN_AUDIO_EFFECT_CONTROL_SESSION).apply {
                putExtra(AudioEffect.EXTRA_AUDIO_SESSION, player.audioSessionId)
                putExtra(AudioEffect.EXTRA_PACKAGE_NAME, packageName)
                putExtra(AudioEffect.EXTRA_CONTENT_TYPE, AudioEffect.CONTENT_TYPE_MUSIC)
            },
        )
    }

    private fun closeAudioEffectSession() {
        if (!isAudioEffectSessionOpened) return
        isAudioEffectSessionOpened = false
        sendBroadcast(
            Intent(AudioEffect.ACTION_CLOSE_AUDIO_EFFECT_CONTROL_SESSION).apply {
                putExtra(AudioEffect.EXTRA_AUDIO_SESSION, player.audioSessionId)
                putExtra(AudioEffect.EXTRA_PACKAGE_NAME, packageName)
            },
        )
    }

    private var previousMediaItemIndex = C.INDEX_UNSET

    override fun onMediaItemTransition(
        mediaItem: MediaItem?,
        reason: Int,
    ) {
        // Force Repeat One if the player ignored it and auto-advanced
        if (reason == Player.MEDIA_ITEM_TRANSITION_REASON_AUTO) {
            if (previousMediaItemIndex != C.INDEX_UNSET && previousMediaItemIndex < player.mediaItemCount) {
                val finishedMediaId = player.getMediaItemAt(previousMediaItemIndex).mediaId
                scope.launch(Dispatchers.IO) { markCachedIfFullyDownloaded(finishedMediaId) }
            }

            val repeatMode = runBlocking { dataStore.get(RepeatModeKey, REPEAT_MODE_OFF) }
            if (repeatMode == REPEAT_MODE_ONE &&
                previousMediaItemIndex != C.INDEX_UNSET &&
                previousMediaItemIndex != player.currentMediaItemIndex) {

                player.seekTo(previousMediaItemIndex, 0)
            }
        }
        previousMediaItemIndex = player.currentMediaItemIndex
        currentMediaMetadata.value = player.currentMetadata

        lastPlaybackSpeed = -1.0f // force update song

        // Ensure volume & normalization reflect the incoming track synchronously
        if (!isCrossfading) {
            primaryCrossfadeFactor = 1f
        }
        setupLoudnessEnhancer()
        applyPrimaryVolume()

        discordUpdateJob?.cancel()

        scrobbleManager?.onSongStop()
        if (player.playWhenReady && player.playbackState == Player.STATE_READY) {
            scrobbleManager?.onSongStart(player.currentMetadata, duration = player.duration)
        }

        // Sync Cast when media changes and Cast is connected
        // Skip if this change was triggered by Cast sync (to prevent loops)
        if (castConnectionHandler?.isCasting?.value == true &&
            castConnectionHandler?.isSyncingFromCast != true &&
            mediaItem != null) {
            val metadata = mediaItem.metadata
            if (metadata != null) {
                // Try to navigate to the item if it's already in Cast queue
                // This avoids a full reload which causes the widget to refresh
                val navigated = castConnectionHandler?.navigateToMediaIfInQueue(metadata.id) ?: false
                if (!navigated) {
                    // Item not in Cast queue, need to reload
                    castConnectionHandler?.loadMedia(metadata)
                }
            }
        }

        // Auto load more songs from queue
        maybeLoadMore(reason)

        // Pre-resolve the next track's stream URL so the transition feels instant
        prefetchNextTrack()

        // Save state when media item changes
        if (dataStore.get(PersistentQueueKey, true)) {
            saveQueueToDisk()
        }
    }

    /**
     * Appends the next page of the current queue when playback is close to its end.
     *
     * Called from [onMediaItemTransition] and from [performCrossfadeSwap]: a crossfade hands
     * playback to a player that was already seeked to its target before this service attached
     * itself as listener, so that player never reports a transition here and, without the
     * explicit call, auto-load-more would silently stop working while crossfade is on.
     */
    private fun maybeLoadMore(reason: Int) {
        val queueAtScheduleTime = currentQueue
        if (dataStore.get(AutoLoadMoreKey, true) &&
            reason != Player.MEDIA_ITEM_TRANSITION_REASON_REPEAT &&
            player.mediaItemCount - player.currentMediaItemIndex <= 5 &&
            queueAtScheduleTime.hasNextPage() &&
            !(dataStore.get(DisableLoadMoreWhenRepeatAllKey, false) && player.repeatMode == REPEAT_MODE_ALL)
        ) {
            scope.launch(SilentHandler) {
                val mediaItems = withContext(Dispatchers.IO) {
                    queueAtScheduleTime.nextPage()
                        .filterExplicit(dataStore.get(HideExplicitKey, false))
                        .filterVideoSongs(dataStore.get(HideVideoSongsKey, false))
                }
                // The user may have started a different queue while this page was in flight;
                // appending the old queue's songs onto the new one would mix both.
                if (currentQueue !== queueAtScheduleTime) return@launch
                if (player.playbackState != STATE_IDLE && mediaItems.isNotEmpty()) {
                    player.addMediaItems(mediaItems)
                    if (player.shuffleModeEnabled) {
                        val shufflePlaylistFirst = dataStore.get(ShufflePlaylistFirstKey, false)
                        applyShuffleOrder(player.currentMediaItemIndex, player.mediaItemCount, shufflePlaylistFirst)
                    }
                }
            }
        }
    }

    /**
     * Look-ahead stream prefetcher.
     *
     * Resolves the next queued track's signed CDN stream URL in the background and stores it
     * in [songUrlCache].  When ExoPlayer later transitions to that track, [createDataSourceFactory]
     * reads the cached URL instantly — eliminating the 500 ms–2 s network round-trip that would
     * otherwise cause an audible gap between songs.
     *
     * Only the **immediate next** track is prefetched to keep bandwidth usage minimal.  The job is
     * cancelled and restarted on every track change, so stale URLs from shuffle/queue edits are
     * automatically discarded.
     *
     * Note: this only resolves a small InnerTube JSON response (~10–30 KB).  No audio bytes are
     * downloaded here — that is handled by ExoPlayer's own CacheDataSource pipeline.
     */
    private fun prefetchNextTrack() {
        // Cancel any in-flight prefetch from the previous song
        prefetchJob?.cancel()

        val nextIndex = player.nextMediaItemIndex
        if (nextIndex == C.INDEX_UNSET) return  // no next track (end of queue / repeat-one)

        val nextMediaId = player.getMediaItemAt(nextIndex).mediaId

        // Nothing to do — URL is already cached and hasn't expired
        val cachedEntry = songUrlCache[nextMediaId]
        if (cachedEntry != null && cachedEntry.expiresAtMs > System.currentTimeMillis()) return

        prefetchJob = scope.launch(Dispatchers.IO + SilentHandler) {
            Timber.tag(TAG).d("[Prefetch] Resolving stream URL for next track: $nextMediaId")
            val result = runCatching {
                YTPlayerUtils.playerResponseForPlayback(
                    videoId = nextMediaId,
                    audioQuality = audioQuality,
                    connectivityManager = connectivityManager,
                    context = this@MusicService,
                )
            }
            result.getOrNull()?.getOrNull()?.let { playbackData ->
                // Only write to cache if the job wasn't cancelled while we were resolving
                if (isActive) {
                    songUrlCache[nextMediaId] =
                        CachedStream(
                            url = playbackData.streamUrl,
                            expiresAtMs = System.currentTimeMillis() + (playbackData.streamExpiresInSeconds * 1000L),
                            requestHeaders = playbackData.streamHeaders,
                            clientName = playbackData.streamClient,
                            requireBoundedRange = playbackData.requireBoundedRange,
                            rangeChunkSizeBytes = playbackData.rangeChunkSizeBytes,
                            useRangeChunks = playbackData.useRangeChunks,
                        )
                    Timber.tag(TAG).d("[Prefetch] Cached stream URL for $nextMediaId (expires in ${playbackData.streamExpiresInSeconds}s)")

                    playbackData.format?.let { format ->
                        format.contentLength?.takeIf { it > 0L }?.let { len ->
                            contentLengthCache.put(nextMediaId, len)
                        }
                        val loudnessDb = playbackData.audioConfig?.loudnessDb
                        val perceptualLoudnessDb = playbackData.audioConfig?.perceptualLoudnessDb
                        val resolvedLoudness = (loudnessDb ?: perceptualLoudnessDb)?.toFloat()
                        if (resolvedLoudness != null) {
                            trackLoudnessCache[nextMediaId] = resolvedLoudness
                        }
                        database.query {
                            upsert(
                                FormatEntity(
                                    id = nextMediaId,
                                    itag = format.itag,
                                    mimeType = format.mimeType.split(";")[0],
                                    codecs = format.mimeType.split("codecs=").getOrNull(1)?.removeSurrounding("\"") ?: "mp3",
                                    bitrate = format.bitrate,
                                    sampleRate = format.audioSampleRate,
                                    contentLength = format.contentLength ?: 0L,
                                    loudnessDb = loudnessDb,
                                    perceptualLoudnessDb = perceptualLoudnessDb,
                                    playbackUrl = playbackData.playbackTracking?.videostatsPlaybackUrl?.baseUrl
                                )
                            )
                        }
                        scope.launch {
                            if (nextMediaId == player.currentMediaItem?.mediaId) {
                                setupLoudnessEnhancer()
                            }
                        }
                    }
                    // Pre-buffer the next track's initial bytes into playerCache so track transitions start instantly.
                    val adaptive = dataStore.get(AdaptiveNetworkStreamingKey, true)
                    val prefetchBytes = if (adaptive) {
                        NetworkStreamingProfile.current(connectivityManager).prefetchAudioBytes
                    } else {
                        PREFETCH_AUDIO_BYTES
                    }
                    if (isActive &&
                        prefetchBytes > 0L &&
                        !downloadCache.isCached(nextMediaId, 0L, 1L) &&
                        !playerCache.isCached(nextMediaId, 0L, prefetchBytes)
                    ) {
                        runCatching {
                            val cacheDs = CacheDataSource.Factory()
                                .setCache(playerCache)
                                .setUpstreamDataSourceFactory(OkHttpDataSource.Factory(streamOkHttpClient))
                                .setFlags(FLAG_IGNORE_CACHE_ON_ERROR)
                                .createDataSource()
                            val spec = DataSpec.Builder()
                                .setUri(playbackData.streamUrl.toUri())
                                .setKey(nextMediaId)
                                .setPosition(0L)
                                .setLength(prefetchBytes)
                                .setHttpRequestHeaders(playbackData.streamHeaders)
                                .build()
                            CacheWriter(cacheDs, spec, null, null).cache()
                            Timber.tag(TAG).d("[Prefetch] Pre-buffered ${prefetchBytes / 1024} KiB for $nextMediaId")
                        }
                    }
                }
            } ?: Timber.tag(TAG).d("[Prefetch] Could not resolve stream URL for $nextMediaId — will resolve on demand")
        }
    }

    override fun onPlaybackStateChanged(
        @Player.State playbackState: Int,
    ) {
        // Force Repeat All if the player ignored it and ended playback
        if (playbackState == Player.STATE_ENDED) {
            val repeatMode = runBlocking { dataStore.get(RepeatModeKey, REPEAT_MODE_OFF) }
            if (repeatMode == REPEAT_MODE_ALL && player.mediaItemCount > 0) {
                player.seekTo(0, 0)
                player.prepare()
                player.play()
            }
        }

        // Save state when playback state changes (but not during silence skipping)
        if (dataStore.get(PersistentQueueKey, true) && !isSilenceSkipping) {
            saveQueueToDisk()
        }

        if (playbackState == Player.STATE_READY) {
            consecutivePlaybackErr = 0
            retryCount = 0
            waitingForNetworkConnection.value = false
            retryJob?.cancel()

            // Reset retry count for current song on successful playback
            player.currentMediaItem?.mediaId?.let { mediaId ->
                resetRetryCount(mediaId)
                Timber.tag(TAG).d("Playback successful for $mediaId, reset retry count")
            }
            scheduleCrossfade()
        }

        if (playbackState == Player.STATE_IDLE || playbackState == Player.STATE_ENDED) {
            scrobbleManager?.onSongStop()
        }
    }

    override fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) {
        // Safety net: if local player tries to start while casting, immediately pause it
        if (playWhenReady && castConnectionHandler?.isCasting?.value == true) {
            player.pause()
            return
        }

        if (reason == Player.PLAY_WHEN_READY_CHANGE_REASON_USER_REQUEST) {
            if (playWhenReady) {
                isPausedByVolumeMute = false
            }

            if (!playWhenReady && !isPausedByVolumeMute) {
                wasPlayingBeforeVolumeMute = false
            }
        }

        if (playWhenReady) {
            setupLoudnessEnhancer()
        }
    }

    override fun onAudioSessionIdChanged(audioSessionId: Int) {
        setupLoudnessEnhancer()
    }

    override fun onEvents(
        player: Player,
        events: Player.Events,
    ) {
        if (events.containsAny(
                Player.EVENT_PLAYBACK_STATE_CHANGED,
                Player.EVENT_PLAY_WHEN_READY_CHANGED,
                Player.EVENT_TIMELINE_CHANGED,
                Player.EVENT_TRACKS_CHANGED
            )
        ) {
            scheduleCrossfade()
            val isBufferingOrReady =
                player.playbackState == Player.STATE_BUFFERING || player.playbackState == Player.STATE_READY
            if (isBufferingOrReady && player.playWhenReady) {
                val focusGranted = requestAudioFocus()
                if (focusGranted) {
                    openAudioEffectSession()
                }
            } else {
                closeAudioEffectSession()
            }
        }
        if (events.containsAny(EVENT_TIMELINE_CHANGED, EVENT_POSITION_DISCONTINUITY)) {
            currentMediaMetadata.value = player.currentMetadata
        }

        // Widget updates
        if (events.containsAny(Player.EVENT_IS_PLAYING_CHANGED)) {
            updateWidgetUI(player.isPlaying)
            if (player.isPlaying) {
                startWidgetUpdates()
            } else {
                stopWidgetUpdates()
            }
        }

        // Clear Discord RPC when paused
        if (events.containsAny(Player.EVENT_IS_PLAYING_CHANGED, Player.EVENT_PLAY_WHEN_READY_CHANGED) &&
            !player.playWhenReady &&
            !isCrossfading
        ) {
            discordUpdateJob?.cancel()
            discordUpdateJob = scope.launch {
                try {
                    discordRpc?.close()
                } catch (e: Exception) {
                    Timber.w(e, "Failed to close Discord RPC")
                }
            }
        }

        // Update Discord RPC when media item changes or playback starts
        if (events.containsAny(Player.EVENT_MEDIA_ITEM_TRANSITION, Player.EVENT_IS_PLAYING_CHANGED, Player.EVENT_PLAYBACK_STATE_CHANGED) && player.isPlaying) {
            val mediaId = player.currentMetadata?.id
            if (mediaId != null) {
                scope.launch {
                    // Fetch song from database to get full info
                    database.song(mediaId).first()?.let { song ->
                        updateDiscordRPC(song)
                    }
                }
            }
        }

        // Scrobbling
        if (events.containsAny(Player.EVENT_IS_PLAYING_CHANGED)) {
            scrobbleManager?.onPlayerStateChanged(player.isPlaying, player.currentMetadata, duration = player.duration)
        }

    }

    override fun onShuffleModeEnabledChanged(shuffleModeEnabled: Boolean) {
        updateNotification()
        if (shuffleModeEnabled) {
            // If queue is empty, don't shuffle
            if (player.mediaItemCount == 0) return

            val shufflePlaylistFirst = dataStore.get(ShufflePlaylistFirstKey, false)
            val currentIndex = player.currentMediaItemIndex
            val totalCount = player.mediaItemCount

            applyShuffleOrder(currentIndex, totalCount, shufflePlaylistFirst)
        } else if (player.mediaItemCount > 1) {
            reorderQueueAfterShuffleDisable()
        }

        // Save shuffle mode to preferences
        if (dataStore.get(RememberShuffleAndRepeatKey, true)) {
            scope.launch {
                dataStore.edit { settings ->
                    settings[ShuffleModeKey] = shuffleModeEnabled
                }
            }
        }

        // Save state when shuffle mode changes
        if (dataStore.get(PersistentQueueKey, true)) {
            saveQueueToDisk()
        }
    }

    override fun onRepeatModeChanged(repeatMode: Int) {
        updateNotification()
        scope.launch {
            dataStore.edit { settings ->
                settings[RepeatModeKey] = repeatMode
            }
        }

        // Save state when repeat mode changes
        if (dataStore.get(PersistentQueueKey, true)) {
            saveQueueToDisk()
        }
    }

    /**
     * Reads the primary player's currently-active shuffle traversal order
     * straight from its [Timeline] (using getNext/getPreviousWindowIndex
     * with shuffle enabled, the same trick [playNext] uses) and returns it as an
     * explicit index array reproducing the full active traversal order, with
     * the current item at its real position (not necessarily first).
     *
     * ExoPlayer has no public getter for the live [ShuffleOrder], so this is how
     * we capture it just before a crossfade player swap in order to replay the
     * *same* order on the secondary player — instead of calling
     * [applyShuffleOrder], which regenerates a fresh random order and was the
     * cause of shuffle re-randomizing on every skip / song selection (and of
     * already-played tracks reappearing).
     */
    private fun getCurrentShuffleOrderIndices(sourcePlayer: Player): IntArray? {
        val timeline = sourcePlayer.currentTimeline
        if (timeline.isEmpty) return null
        val currentIndex = sourcePlayer.currentMediaItemIndex
        if (currentIndex == C.INDEX_UNSET) return null

        val before = mutableListOf<Int>()
        var prev = currentIndex
        while (true) {
            prev = timeline.getPreviousWindowIndex(prev, Player.REPEAT_MODE_OFF, true)
            if (prev == C.INDEX_UNSET) break
            before.add(prev)
        }
        before.reverse()

        val after = mutableListOf<Int>()
        var next = currentIndex
        while (true) {
            next = timeline.getNextWindowIndex(next, Player.REPEAT_MODE_OFF, true)
            if (next == C.INDEX_UNSET) break
            after.add(next)
        }

        return (before + currentIndex + after).toIntArray()
    }

    /**
     * Moves previously-played shuffled items and the current item to the front of the timeline
     * when shuffle is disabled so unlistened songs stay queued after the current track.
     */
    private fun reorderQueueAfterShuffleDisable() {
        val shuffleOrder = getCurrentShuffleOrderIndices(player) ?: return
        val currentIndex = player.currentMediaItemIndex
        val currentPosInShuffle = shuffleOrder.indexOf(currentIndex)
        if (currentPosInShuffle <= 0) return

        val playedAndCurrent = shuffleOrder.sliceArray(0..currentPosInShuffle)
        val tracking = MutableList(player.mediaItemCount) { it }
        for (dest in playedAndCurrent.indices) {
            val originalIdx = playedAndCurrent[dest]
            val currentPos = tracking.indexOf(originalIdx)
            if (currentPos != -1 && currentPos != dest) {
                player.moveMediaItem(currentPos, dest)
                tracking.add(dest, tracking.removeAt(currentPos))
            }
        }
    }

    /**
     * Applies a new shuffle order to the player, maintaining the current item's position.
     * If `shufflePlaylistFirst` is true, it attempts to shuffle original items separately from added items.
     */
    private fun applyShuffleOrder(
        currentIndex: Int,
        totalCount: Int,
        shufflePlaylistFirst: Boolean
    ) {
        if (totalCount == 0) return

        if (shufflePlaylistFirst && originalQueueSize > 0 && originalQueueSize < totalCount) {
            // Shuffle original items and added items separately
            val originalIndices = (0 until originalQueueSize).filter { it != currentIndex }.toMutableList()
            val addedIndices = (originalQueueSize until totalCount).filter { it != currentIndex }.toMutableList()

            originalIndices.shuffle()
            addedIndices.shuffle()

            val shuffledIndices = IntArray(totalCount)
            var pos = 0
            shuffledIndices[pos++] = currentIndex

            if (currentIndex < originalQueueSize) {
                originalIndices.forEach { shuffledIndices[pos++] = it }
                addedIndices.forEach { shuffledIndices[pos++] = it }
            } else {
                (0 until originalQueueSize).shuffled().forEach { shuffledIndices[pos++] = it }
                addedIndices.forEach { shuffledIndices[pos++] = it }
            }
            player.setShuffleOrder(DefaultShuffleOrder(shuffledIndices, System.currentTimeMillis()))
        } else {
            val shuffledIndices = IntArray(totalCount) { it }
            shuffledIndices.shuffle()
            // Ensure current item is first in the shuffle order
            val currentItemIndexInShuffled = shuffledIndices.indexOf(currentIndex)
            if (currentItemIndexInShuffled != -1) { // Should always be true if totalCount > 0
                val temp = shuffledIndices[0]
                shuffledIndices[0] = shuffledIndices[currentItemIndexInShuffled]
                shuffledIndices[currentItemIndexInShuffled] = temp
            }
            player.setShuffleOrder(DefaultShuffleOrder(shuffledIndices, System.currentTimeMillis()))
        }
    }

    override fun onPlaybackParametersChanged(playbackParameters: PlaybackParameters) {
        super.onPlaybackParametersChanged(playbackParameters)
        if (playbackParameters.speed != lastPlaybackSpeed) {
            lastPlaybackSpeed = playbackParameters.speed
            discordUpdateJob?.cancel()

            // update scheduling thingy
            discordUpdateJob = scope.launch {
                delay(1000)
                if (player.playWhenReady && player.playbackState == Player.STATE_READY) {
                    currentSong.value?.let { song ->
                        updateDiscordRPC(song)
                    }
                }
            }
        }
    }

    /**
     * Extracts the HTTP response code from an error's cause chain.
     * Returns null if no HTTP response code is found.
     */
    private fun getHttpResponseCode(error: PlaybackException): Int? {
        var cause: Throwable? = error.cause
        while (cause != null) {
            if (cause is HttpDataSource.InvalidResponseCodeException) {
                return cause.responseCode
            }
            cause = cause.cause
        }
        return null
    }

    /**
     * Checks if the error is caused by an expired/forbidden URL (HTTP 403).
     * This typically happens when a YouTube stream URL expires.
     */
    private fun isExpiredUrlError(error: PlaybackException): Boolean {
        val responseCode = getHttpResponseCode(error)
        return responseCode == 403
    }

    /**
     * Checks if the error is a Range Not Satisfiable error (HTTP 416).
     * This happens when cached data doesn't match the actual stream size.
     */
    private fun isRangeNotSatisfiableError(error: PlaybackException): Boolean {
        val responseCode = getHttpResponseCode(error)
        return responseCode == 416
    }

    /**
     * Checks if the error is a "page needs to be reloaded" error.
     * This is a YouTube-specific error that requires refreshing the stream.
     */
    private fun isPageReloadError(error: PlaybackException): Boolean {
        val errorMessage = error.message?.lowercase() ?: ""
        val causeMessage = error.cause?.message?.lowercase() ?: ""
        val innerCauseMessage = error.cause?.cause?.message?.lowercase() ?: ""

        val reloadKeywords = listOf(
            "page needs to be reloaded",
            "pagina deve essere ricaricata",
            "la pagina deve essere ricaricata",
            "page must be reloaded",
            "reload",
            "ricaricata"
        )

        return reloadKeywords.any { keyword ->
            errorMessage.contains(keyword) ||
            causeMessage.contains(keyword) ||
            innerCauseMessage.contains(keyword)
        }
    }

    private fun isNetworkRelatedError(error: PlaybackException): Boolean {
        // Don't treat specific errors as network errors - they need special handling
        if (isExpiredUrlError(error) || isRangeNotSatisfiableError(error) || isPageReloadError(error)) {
            return false
        }
        return error.errorCode == PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED ||
                error.errorCode == PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT ||
                error.errorCode == PlaybackException.ERROR_CODE_IO_INVALID_HTTP_CONTENT_TYPE ||
                error.cause is java.net.ConnectException ||
                error.cause is java.net.UnknownHostException ||
                (error.cause as? PlaybackException)?.errorCode == PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED
    }

    /**
     * Checks if the error is caused by AudioTrack write or initialization failures.
     * These errors indicate the audio renderer is in a corrupted/invalid state.
     */
    private fun isAudioRendererError(error: PlaybackException): Boolean {
        return error.errorCode == PlaybackException.ERROR_CODE_AUDIO_TRACK_WRITE_FAILED ||
                error.errorCode == PlaybackException.ERROR_CODE_AUDIO_TRACK_INIT_FAILED ||
                (error.cause as? PlaybackException)?.errorCode == PlaybackException.ERROR_CODE_AUDIO_TRACK_WRITE_FAILED ||
                (error.cause as? PlaybackException)?.errorCode == PlaybackException.ERROR_CODE_AUDIO_TRACK_INIT_FAILED
    }

    /**
     * Returns true if the root cause is a StreamResolveException — meaning InnerTubeX
     * exhausted every client and cannot provide a playable stream URL.
     * Retrying via the normal IO-error path is pointless in this case.
     */
    private fun isStreamResolveFailure(error: PlaybackException): Boolean {
        var cause: Throwable? = error.cause
        while (cause != null) {
            if (cause.javaClass.name.contains("StreamResolveException")) return true
            cause = cause.cause
        }
        return false
    }

    override fun onPlayerError(error: PlaybackException) {
        super.onPlayerError(error)

        // Safety check : ensuring player is still initialized
        if (!playerInitialized.value) {
            Timber.tag(TAG).e(error, "Player error occurred but player not initialized")
            return
        }

        val mediaId = player.currentMediaItem?.mediaId
        val failedClient = mediaId?.let { songUrlCache[it]?.clientName }
        Timber.tag(TAG).w(error, "Player error occurred for $mediaId: errorCode=${error.errorCode}, message=${error.message}")
        reportException(error)

        // Check if this song has failed too many times
        if (mediaId != null && hasExceededRetryLimit(mediaId)) {
            Timber.tag(TAG).w("Song $mediaId has exceeded retry limit, skipping")
            markSongAsFailed(mediaId)
            handleFinalFailure()
            return
        }

        // Aggressive cache clearing for all playback errors
        if (mediaId != null) {
            performAggressiveCacheClear(mediaId)
        }

        // Handle specific error types with strict strategies
        when {
            isStreamResolveFailure(error) -> {
                // All InnerTubeX clients were exhausted — no stream is available.
                // Retrying would just repeat the same full client sweep with the same result.
                Timber.tag(TAG).e(
                    "Stream resolution failed for $mediaId — all clients exhausted. " +
                    "Stopping immediately (skipping retry loop)."
                )
                if (mediaId != null) markSongAsFailed(mediaId)
                handleFinalFailure()
                return
            }
            isAudioRendererError(error) -> {
                Timber.tag(TAG).d("AudioTrack error detected (${error.errorCode}), performing safe recovery")
                handleAudioRendererError(mediaId)
                return
            }
            isRangeNotSatisfiableError(error) -> {
                Timber.tag(TAG).d("Range Not Satisfiable (416) detected, performing strict recovery")
                handleRangeNotSatisfiableError(mediaId)
                return
            }
            isPageReloadError(error) -> {
                Timber.tag(TAG).d("Page reload error detected, performing strict recovery")
                handlePageReloadError(mediaId)
                return
            }
            isExpiredUrlError(error) -> {
                Timber.tag(TAG).d("Expired URL (403) detected for $mediaId (client=$failedClient), refreshing stream URL")
                handleExpiredUrlError(mediaId, failedClient)
                return
            }

            !isNetworkConnected.value || isNetworkRelatedError(error) -> {
                Timber.tag(TAG).d("Network-related error detected, waiting for connection")
                waitOnNetworkError()
                return
            }
        }

        // For IO_UNSPECIFIED and IO_BAD_HTTP_STATUS, try recovery first
        if (error.errorCode == PlaybackException.ERROR_CODE_IO_UNSPECIFIED ||
            error.errorCode == PlaybackException.ERROR_CODE_IO_BAD_HTTP_STATUS) {
            Timber.tag(TAG).d("IO error detected (${error.errorCode}), attempting recovery")
            handleGenericIOError(mediaId)
            return
        }

        // Final fallback
        if (dataStore.get(AutoSkipNextOnErrorKey, false)) {
            Timber.tag(TAG).d("Auto-skipping to next track due to unrecoverable error")
            skipOnError()
        } else {
            Timber.tag(TAG).d("Stopping playback due to unrecoverable error")
            stopOnError()
        }
    }

    /**
     * Performs aggressive cache clearing for a media item.
     * Clears both player cache and download cache, plus URL cache.
     */
    private fun performAggressiveCacheClear(mediaId: String) {
        Timber.tag(TAG).d("Performing aggressive cache clear for $mediaId")

        // Clear URL cache
        songUrlCache.remove(mediaId)

        // Clear player cache
        try {
            playerCache.removeResource(mediaId)
            Timber.tag(TAG).d("Cleared player cache for $mediaId")
        } catch (e: Exception) {
            Timber.tag(TAG).e(e, "Failed to clear player cache for $mediaId")
        }


    }

    /**
     * Stops the player, clears all caches for the current song on the IO thread,
     * then restarts playback — ensuring no stale cache data causes parse errors.
     * Safe to call from the main thread (UI).
     */
    fun retryCurrentStream() {
        val mediaId = player.currentMediaItem?.mediaId ?: return

        // Stop player before touching the cache so ExoPlayer isn't mid-read
        player.stop()

        // Clear all caches synchronously on IO — must finish before prepare()
        runBlocking(Dispatchers.IO) {
            performAggressiveCacheClear(mediaId)
        }

        // Now safe to restart — ExoPlayer will fetch a fresh stream
        player.seekTo(0)
        player.prepare()
        player.play()
    }

    /**
     * Checks if a song has exceeded the retry limit.
     */
    private fun hasExceededRetryLimit(mediaId: String): Boolean {
        val currentRetries = currentMediaIdRetryCount[mediaId] ?: 0
        return currentRetries >= MAX_RETRY_PER_SONG
    }

    /**
     * Increments the retry count for a song.
     */
    private fun incrementRetryCount(mediaId: String) {
        val currentRetries = currentMediaIdRetryCount[mediaId] ?: 0
        currentMediaIdRetryCount[mediaId] = currentRetries + 1
        Timber.tag(TAG).d("Retry count for $mediaId: ${currentRetries + 1}/$MAX_RETRY_PER_SONG")
    }

    /**
     * Resets the retry count for a song (called on successful playback).
     */
    private fun resetRetryCount(mediaId: String) {
        currentMediaIdRetryCount.remove(mediaId)
        recentlyFailedSongs.remove(mediaId)
    }

    /**
     * Marks a song as failed to prevent further retry attempts.
     */
    private fun markSongAsFailed(mediaId: String) {
        recentlyFailedSongs.add(mediaId)
        currentMediaIdRetryCount.remove(mediaId)

        // Schedule cleanup of failed songs list after 5 minutes
        failedSongsClearJob?.cancel()
        failedSongsClearJob = scope.launch {
            delay(5 * 60 * 1000L) // 5 minutes
            recentlyFailedSongs.clear()
            Timber.tag(TAG).d("Cleared recently failed songs list")
        }
    }

    /**
     * Handles AudioTrack errors (write failed, init failed) with safe recovery.
     * These errors indicate the audio renderer is corrupted and needs careful reset.
     */
    private fun handleAudioRendererError(mediaId: String?) {
        if (mediaId == null) {
            handleFinalFailure()
            return
        }

        incrementRetryCount(mediaId)

        retryJob?.cancel()
        retryJob = scope.launch {
            try {
                // Pause playback immediately to stop the renderer
                player.pause()
                Timber.tag(TAG).d("Paused playback due to AudioTrack error")

                // Wait longer for audio renderer to settle before retry
                // This prevents the renderer from continuing to fail in a loop
                delay(RETRY_DELAY_MS * 3) // 3 seconds instead of 1 second

                // Check if player is still initialized before attempting recovery
                if (!playerInitialized.value) {
                    Timber.tag(TAG).w("Player no longer initialized, aborting AudioTrack recovery")
                    return@launch
                }

                val currentIndex = player.currentMediaItemIndex
                if (currentIndex != C.INDEX_UNSET) {
                    // Seek to current position to force a clean audio renderer reinit
                    val currentPosition = player.currentPosition
                    player.seekTo(currentIndex, currentPosition)
                    player.prepare()

                    Timber.tag(TAG).d("Retrying playback for $mediaId after AudioTrack error")

                    // Resume playback if it wasn't paused by user
                    if (wasPlayingBeforeAudioFocusLoss) {
                        delay(500) // Brief delay to allow renderer to be ready
                        if (hasAudioFocus && playerInitialized.value) {
                            if (castConnectionHandler?.isCasting?.value != true) {
                                player.play()
                            }
                        }
                    }
                } else {
                    Timber.tag(TAG).w("Invalid media item index during AudioTrack recovery")
                    handleFinalFailure()
                }
            } catch (e: Exception) {
                Timber.tag(TAG).e(e, "Error during AudioTrack error recovery")
                handleFinalFailure()
            }
        }
    }

    /**
     * Handles Range Not Satisfiable (416) errors with strict recovery.
     * This error occurs when cached data doesn't match the actual stream size.
     */
    private fun handleRangeNotSatisfiableError(mediaId: String?) {
        if (mediaId == null) {
            handleFinalFailure()
            return
        }

        incrementRetryCount(mediaId)

        retryJob?.cancel()
        retryJob = scope.launch {
            // Clear all caches aggressively
            performAggressiveCacheClear(mediaId)

            // Wait before retry
            delay(RETRY_DELAY_MS)

            // Force re-prepare from position 0 to avoid range issues
            val currentIndex = player.currentMediaItemIndex
            player.seekTo(currentIndex, 0)
            player.prepare()

            Timber.tag(TAG).d("Retrying playback for $mediaId after 416 error (from position 0)")
        }
    }

    /**
     * Handles "page needs to be reloaded" errors with strict recovery.
     * This requires clearing decryption caches and getting fresh stream URLs.
     */
    private fun handlePageReloadError(mediaId: String?) {
        if (mediaId == null) {
            handleFinalFailure()
            return
        }

        incrementRetryCount(mediaId)

        retryJob?.cancel()
        retryJob = scope.launch {
            Timber.tag(TAG).d("Handling page reload error for $mediaId")

            // Clear all caches including decryption caches
            performAggressiveCacheClear(mediaId)

            // Short delay - the cipher JS is cached after the first attempt, 
            // so the second attempt resolves quickly.
            delay(RETRY_DELAY_MS)

            // Re-prepare the player
            val currentPosition = player.currentPosition
            val currentIndex = player.currentMediaItemIndex
            player.seekTo(currentIndex, currentPosition)
            player.prepare()

            Timber.tag(TAG).d("Retrying playback for $mediaId after page reload error")
        }
    }

    /**
     * Handles expired URL (403) errors by clearing caches and retrying.
     */
    private fun handleExpiredUrlError(mediaId: String?, failedStreamClient: String? = null) {
        if (mediaId == null) {
            handleFinalFailure()
            return
        }

        incrementRetryCount(mediaId)

        val client = failedStreamClient ?: songUrlCache[mediaId]?.clientName
        client?.let { InnerTubeXPlayer.markStreamClientFailed(mediaId, it) }

        // Clear the cached URL
        songUrlCache.remove(mediaId)
        Timber.tag(TAG).d("Cleared cached URL for $mediaId (client=$client)")

        scope.launch {
            if (InnerTubeXPlayer.refreshAfterStreamRejection()) {
                Timber.tag(TAG).d("Player config refreshed after stream rejection")
            }
        }

        retryJob?.cancel()
        retryJob = scope.launch {
            delay(RETRY_DELAY_MS)

            // Seek to current position to force URL re-resolution
            val currentPosition = player.currentPosition
            val currentIndex = player.currentMediaItemIndex
            player.seekTo(currentIndex, currentPosition)
            player.prepare()

            Timber.tag(TAG).d("Retrying playback for $mediaId after 403 error")
        }
    }

    /**
     * Handles generic IO errors with recovery attempt.
     */
    private fun handleGenericIOError(mediaId: String?) {
        if (mediaId == null) {
            handleFinalFailure()
            return
        }

        incrementRetryCount(mediaId)

        retryJob?.cancel()
        retryJob = scope.launch {
            performAggressiveCacheClear(mediaId)
            delay(RETRY_DELAY_MS)

            val currentPosition = player.currentPosition
            val currentIndex = player.currentMediaItemIndex
            player.seekTo(currentIndex, currentPosition)
            player.prepare()

            Timber.tag(TAG).d("Retrying playback for $mediaId after generic IO error")
        }
    }

    /**
     * Handles final failure when all recovery attempts have been exhausted.
     */
    private fun handleFinalFailure() {
        if (dataStore.get(AutoSkipNextOnErrorKey, false)) {
            Timber.tag(TAG).d("All recovery attempts exhausted, auto-skipping to next track")
            skipOnError()
        } else {
            Timber.tag(TAG).d("All recovery attempts exhausted, stopping playback")
            stopOnError()
        }
    }

    override fun onDeviceVolumeChanged(volume: Int, muted: Boolean) {
        super.onDeviceVolumeChanged(volume, muted)
        val pauseOnMute = dataStore.get(PauseOnMute, false)

        if ((volume == 0 || muted) && pauseOnMute) {
            if (player.isPlaying) {
                wasPlayingBeforeVolumeMute = true
                isPausedByVolumeMute = true
                player.pause()
            }
        } else if (volume > 0 && !muted && pauseOnMute) {
            if (wasPlayingBeforeVolumeMute && !player.isPlaying && castConnectionHandler?.isCasting?.value != true) {
                wasPlayingBeforeVolumeMute = false
                isPausedByVolumeMute = false
                player.play()
            }
        }
    }

    private fun createCacheDataSource(): CacheDataSource.Factory =
        CacheDataSource
            .Factory()
            .setCache(downloadCache)
            .setUpstreamDataSourceFactory(
                CacheDataSource
                    .Factory()
                    .setCache(playerCache)
                    .setUpstreamDataSourceFactory(
                        DefaultDataSource.Factory(
                            this,
                            OkHttpDataSource.Factory(streamOkHttpClient),
                        ),
                    ),
            ).setCacheWriteDataSinkFactory(null)
            .setFlags(FLAG_IGNORE_CACHE_ON_ERROR)

    // Flag to prevent queue saving during silence skip operations
    private var isSilenceSkipping = false

    private fun handleLongSilenceDetected() {
        if (!instantSilenceSkipEnabled.value) return
        if (silenceSkipJob?.isActive == true) return

        silenceSkipJob = scope.launch {
            // Debounce so short fades or transitions do not trigger a jump.
            delay(200)
            performInstantSilenceSkip()
        }
    }

    private suspend fun performInstantSilenceSkip() {
        val duration = player.duration.takeIf { it != C.TIME_UNSET && it > 0 } ?: return
        if (duration <= INSTANT_SILENCE_SKIP_STEP_MS) return
        // Never seek-hop unless the player is actually rendering audio. During a
        // network stall (BUFFERING) seeks reset the renderer and splice partial
        // buffers, which is heard as a glitch.
        if (player.playbackState != Player.STATE_READY) return

        isSilenceSkipping = true
        try {
            var hops = 0
            val silenceProcessor = playerSilenceProcessors[player] ?: return
            while (coroutineContext.isActive && instantSilenceSkipEnabled.value && silenceProcessor.isCurrentlySilent() && player.playbackState == Player.STATE_READY) {
                val current = player.currentPosition
                val target = (current + INSTANT_SILENCE_SKIP_STEP_MS).coerceAtMost(duration - 500)

                if (target <= current) break

                // Reset silence tracking before seeking to prevent immediate re-trigger
                silenceProcessor.resetTracking()
                player.seekTo(target)
                hops++

                if (hops >= 80 || target >= duration - 500) break

                delay(INSTANT_SILENCE_SKIP_SETTLE_MS)
            }
            if (hops > 0) {
                Timber.tag(TAG).d("Silence skip: jumped $hops times")
            }
        } finally {
            isSilenceSkipping = false
        }
    }

    private fun createDiscordRpc(token: String): DiscordRPC {
        return DiscordRPC(this, token).apply {
            setOnExternalStatusChanged { externalStatus ->
                scope.launch {
                    if (dataStore.get(DiscordStatusKey, "online") != externalStatus) {
                        dataStore.edit { it[DiscordStatusKey] = externalStatus }
                    }
                }
            }
        }
    }

    private fun updateDiscordRPC(song: Song, showFeedback: Boolean = false) {
        if (!player.playWhenReady) return
        val token = dataStore.get(DiscordTokenKey, "")
        val enabled = dataStore.get(EnableDiscordRPCKey, true)
        if (!enabled || token.isEmpty()) return

        if (discordRpc == null) {
            discordRpc = createDiscordRpc(token)
        }

        val useDetails = dataStore.get(DiscordUseDetailsKey, false)
        val advancedMode = dataStore.get(DiscordAdvancedModeKey, false)

        val status = if (advancedMode) dataStore.get(DiscordStatusKey, "online") else "online"
        val b1Text = if (advancedMode) dataStore.get(DiscordButton1TextKey, "") else ""
        val b1Visible = if (advancedMode) dataStore.get(DiscordButton1VisibleKey, true) else true
        val b2Text = if (advancedMode) dataStore.get(DiscordButton2TextKey, "") else ""
        val b2Visible = if (advancedMode) dataStore.get(DiscordButton2VisibleKey, true) else true
        val activityType = if (advancedMode) dataStore.get(DiscordActivityTypeKey, "listening") else "listening"
        val activityName = if (advancedMode) dataStore.get(DiscordActivityNameKey, "") else ""

        discordUpdateJob?.cancel()
        discordUpdateJob = scope.launch {
            discordRpc?.updateSong(
                song,
                player.currentPosition,
                player.playbackParameters.speed,
                useDetails,
                status,
                b1Text,
                b1Visible,
                b2Text,
                b2Visible,
                activityType,
                activityName
            )?.onFailure {
                // Rate limited or error
                if (showFeedback) {
                    Handler(Looper.getMainLooper()).post {
                        Toast.makeText(this@MusicService, "Discord RPC update failed: ${it.message}", Toast.LENGTH_SHORT).show()
                    }
                }
            }
        }
    }

    private fun createDataSourceFactory(): DataSource.Factory {
        return ResolvingDataSource.Factory(createCacheDataSource()) { dataSpec ->
            val mediaId = dataSpec.key ?: error("No media id")
            // Video mode: fetch audio from the matched official videoId when overridden
            val overrideVideoId = videoAudioOverrides[mediaId]
            val cacheKey = overrideVideoId ?: mediaId
            // Isolate cache key when overridden so song prefetch bytes never splice with video audio.
            val resolvedSpec = if (overrideVideoId != null) {
                dataSpec.buildUpon().setKey(cacheKey).build()
            } else {
                dataSpec
            }

            // Check if we need to bypass cache for quality change
            val shouldBypassCache = overrideVideoId == null && bypassCacheForQualityChange.contains(mediaId)

            if (!shouldBypassCache) {
                if (overrideVideoId == null) {
                    val contentLength = contentLengthCache[mediaId] ?: runBlocking(Dispatchers.IO) {
                        database.song(mediaId).first()?.format?.contentLength?.also { len ->
                            if (len > 0L) contentLengthCache.put(mediaId, len)
                        }
                    }
                    val requiredLength = when {
                        dataSpec.length >= 0 -> dataSpec.length
                        contentLength != null -> (contentLength - dataSpec.position).coerceAtLeast(1)
                        else -> CHUNK_LENGTH
                    }

                    if (downloadCache.isCached(mediaId, dataSpec.position, requiredLength) ||
                        playerCache.isCached(mediaId, dataSpec.position, CHUNK_LENGTH)
                    ) {
                        scope.launch(Dispatchers.IO) { recoverSong(mediaId) }
                        return@Factory dataSpec
                    }
                }

                songUrlCache[cacheKey]?.takeIf { it.expiresAtMs > System.currentTimeMillis() }?.let { cached ->
                    if (overrideVideoId == null) {
                        scope.launch(Dispatchers.IO) { recoverSong(mediaId) }
                    }
                    return@Factory resolvedSpec.withResolvedStream(cached)
                }
            } else {
                Timber.tag("MusicService").i("BYPASSING CACHE for $mediaId due to quality change")
            }

            Timber.tag("MusicService").i("FETCHING STREAM: ${overrideVideoId ?: mediaId} | quality=$audioQuality")
            val playbackData = runBlocking(Dispatchers.IO) {
                YTPlayerUtils.playerResponseForPlayback(
                    overrideVideoId ?: mediaId,
                    audioQuality = audioQuality,
                    connectivityManager = connectivityManager,
                    context = this@MusicService,
                )
            }.getOrElse { throwable ->
                when (throwable) {
                    is PlaybackException -> throw throwable

                    is java.net.ConnectException, is java.net.UnknownHostException -> {
                        throw PlaybackException(
                            getString(R.string.error_no_internet),
                            throwable,
                            PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED
                        )
                    }

                    is java.net.SocketTimeoutException -> {
                        throw PlaybackException(
                            getString(R.string.error_timeout),
                            throwable,
                            PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT
                        )
                    }

                    else -> throw PlaybackException(
                        getString(R.string.error_unknown),
                        throwable,
                        PlaybackException.ERROR_CODE_REMOTE_ERROR
                    )
                }
            }

            val nonNullPlayback = requireNotNull(playbackData) {
                getString(R.string.error_unknown)
            }
            run {
                val format = nonNullPlayback.format
                val loudnessDb = nonNullPlayback.audioConfig?.loudnessDb
                val perceptualLoudnessDb = nonNullPlayback.audioConfig?.perceptualLoudnessDb
                val resolvedLoudness = (loudnessDb ?: perceptualLoudnessDb)?.toFloat()
                if (resolvedLoudness != null) {
                    trackLoudnessCache[mediaId] = resolvedLoudness
                }

                Timber.tag(TAG).d("Storing format for $mediaId with loudnessDb: $loudnessDb, perceptualLoudnessDb: $perceptualLoudnessDb")
                if (loudnessDb == null && perceptualLoudnessDb == null) {
                    Timber.tag(TAG).w("No loudness data available from YouTube for video: $mediaId")
                }

                // Video mode: keep album track's saved DB format untouched while overridden
                if (overrideVideoId == null) {
                    database.query {
                        upsert(
                            FormatEntity(
                                id = mediaId,
                                itag = format.itag,
                                mimeType = format.mimeType.split(";")[0],
                                codecs = format.mimeType.split("codecs=").getOrNull(1)?.removeSurrounding("\"") ?: "mp3",
                                bitrate = format.bitrate,
                                sampleRate = format.audioSampleRate,
                                contentLength = format.contentLength ?: 0L,
                                loudnessDb = loudnessDb,
                                perceptualLoudnessDb = perceptualLoudnessDb,
                                playbackUrl = nonNullPlayback.playbackTracking?.videostatsPlaybackUrl?.baseUrl
                            )
                        )
                    }
                    scope.launch(Dispatchers.IO) { recoverSong(mediaId, nonNullPlayback) }
                }
                scope.launch {
                    if (mediaId == player.currentMediaItem?.mediaId) {
                        setupLoudnessEnhancer()
                    }
                }

                // Clear bypass flag now that we've fetched fresh stream
                if (bypassCacheForQualityChange.remove(mediaId)) {
                    Timber.tag("MusicService").d("Cleared bypass cache flag for $mediaId after fresh fetch")
                }

                Timber.tag("MusicService").i("STREAM RESOLVED: $mediaId | client=${nonNullPlayback.streamClient} | itag=${nonNullPlayback.format.itag} | bitrate=${nonNullPlayback.format.bitrate} | bounded=${nonNullPlayback.requireBoundedRange}")

                if (overrideVideoId == null) {
                    format.contentLength?.takeIf { it > 0L }?.let { len ->
                        contentLengthCache.put(mediaId, len)
                    }
                }
                val cached = CachedStream(
                    url = nonNullPlayback.streamUrl,
                    expiresAtMs = System.currentTimeMillis() + (nonNullPlayback.streamExpiresInSeconds * 1000L),
                    requestHeaders = nonNullPlayback.streamHeaders,
                    clientName = nonNullPlayback.streamClient,
                    requireBoundedRange = nonNullPlayback.requireBoundedRange,
                    rangeChunkSizeBytes = nonNullPlayback.rangeChunkSizeBytes,
                    useRangeChunks = nonNullPlayback.useRangeChunks,
                )
                songUrlCache[cacheKey] = cached
                return@Factory resolvedSpec.withResolvedStream(cached)
            }
        }
    }

    private fun createAudioMediaSourceFactory() =
        DefaultMediaSourceFactory(
            createDataSourceFactory(),
            ExtractorsFactory {
                arrayOf(
                    MatroskaExtractor(),        // .webm / Opus
                    FragmentedMp4Extractor(),   // fragmented .mp4 / AAC (YouTube)
                    Mp4Extractor(),             // regular .mp4 / AAC (JioSaavn)
                )
            },
        )

    private fun createMediaSourceFactory(): MediaSource.Factory {
        val audioFactory = createAudioMediaSourceFactory()
        return object : MediaSource.Factory {
            override fun setDrmSessionManagerProvider(drmSessionManagerProvider: androidx.media3.exoplayer.drm.DrmSessionManagerProvider) =
                apply { audioFactory.setDrmSessionManagerProvider(drmSessionManagerProvider) }

            override fun setLoadErrorHandlingPolicy(loadErrorHandlingPolicy: androidx.media3.exoplayer.upstream.LoadErrorHandlingPolicy) =
                apply { audioFactory.setLoadErrorHandlingPolicy(loadErrorHandlingPolicy) }

            override fun getSupportedTypes(): IntArray = audioFactory.supportedTypes

            override fun createMediaSource(mediaItem: MediaItem): MediaSource {
                // Video mode: merge preloaded video upfront so crossfade/Next has 0ms pause or buffer reset.
                val cached = if (isVideoModeActive) getCachedVideoStream(mediaItem.mediaId) else null
                if (cached == null) return audioFactory.createMediaSource(mediaItem)

                val overrideTarget = cached.targetVideoId.takeIf { it != mediaItem.mediaId }
                if (overrideTarget != null) {
                    videoAudioOverrides[mediaItem.mediaId] = overrideTarget
                }
                attachedVideoKeys[mediaItem.mediaId] = "${mediaItem.mediaId}_cached"
                return MergingMediaSource(
                    audioFactory.createMediaSource(mediaItem),
                    createVideoMediaSource(cached.targetVideoId, cached.stream),
                )
            }
        }
    }

    private fun createRenderersFactory(
        eqProcessor: CustomEqualizerAudioProcessor,
        silenceProcessor: SilenceDetectorAudioProcessor,
        useAudioTrackPlaybackParams: Boolean,
    ) =
        object : DefaultRenderersFactory(this) {
            override fun buildAudioRenderers(
                context: Context,
                extensionRendererMode: Int,
                mediaCodecSelector: MediaCodecSelector,
                enableDecoderFallback: Boolean,
                audioSink: AudioSink,
                eventHandler: Handler,
                eventListener: AudioRendererEventListener,
                out: ArrayList<Renderer>,
            ) {
                super.buildAudioRenderers(
                    context,
                    extensionRendererMode,
                    mediaCodecSelector,
                    enableDecoderFallback,
                    audioSink,
                    eventHandler,
                    eventListener,
                    out,
                )
                val coreRendererIndex = out.indexOfFirst { it is MediaCodecAudioRenderer }
                if (coreRendererIndex == -1) return
                out[coreRendererIndex] =
                    object : MediaCodecAudioRenderer(
                        context,
                        mediaCodecSelector,
                        enableDecoderFallback,
                        eventHandler,
                        eventListener,
                        audioSink,
                    ) {
                        override fun getCodecOperatingRateV23(
                            targetPlaybackSpeed: Float,
                            format: Format,
                            streamFormats: Array<Format>,
                        ): Float =
                            super.getCodecOperatingRateV23(
                                if (targetPlaybackSpeed in 0.95f..1.05f) 1f else targetPlaybackSpeed,
                                format,
                                streamFormats,
                            )
                    }
            }

            override fun buildAudioSink(
                context: Context,
                enableFloatOutput: Boolean,
                enableAudioTrackPlaybackParams: Boolean,
            ) = DefaultAudioSink
                .Builder(this@MusicService)
                .setEnableFloatOutput(enableFloatOutput)
                .setEnableAudioTrackPlaybackParams(useAudioTrackPlaybackParams)
                .setAudioProcessorChain(
                    DefaultAudioSink.DefaultAudioProcessorChain(
                        // 2. Inject processor into audio pipeline
                        arrayOf(
                            eqProcessor,
                            silenceProcessor,
                        ),
                        SilenceSkippingAudioProcessor(2_000_000, 20_000, 256),
                        SonicAudioProcessor(),
                    ),
                ).build()
        }


    override fun onPlaybackStatsReady(
        eventTime: AnalyticsListener.EventTime,
        playbackStats: PlaybackStats,
    ) {
        val mediaItem = eventTime.timeline.getWindow(eventTime.windowIndex, Timeline.Window()).mediaItem
        val historyDurationMs = dataStore[HistoryDuration]?.times(1000f) ?: 30000f

        if (playbackStats.totalPlayTimeMs >= historyDurationMs &&
            !dataStore.get(PauseListenHistoryKey, false)
        ) {
            database.query {
                incrementTotalPlayTime(mediaItem.mediaId, playbackStats.totalPlayTimeMs)
                try {
                    insert(
                        Event(
                            songId = mediaItem.mediaId,
                            timestamp = LocalDateTime.now(),
                            playTime = playbackStats.totalPlayTimeMs,
                        ),
                    )
                } catch (_: SQLException) {
                }
            }
        }

        if (playbackStats.totalPlayTimeMs >= historyDurationMs) {
            CoroutineScope(Dispatchers.IO).launch {
                // Must fetch a FRESH playback tracking object. Cached `playbackUrl`s from the database
                // have expired security nonces/signatures and will result in YouTube silently ignoring the
                // history registration despite returning an HTTP 200/204 response.
                val freshPlayerResponse = YTPlayerUtils.playerResponseForMetadata(mediaItem.mediaId, null).getOrNull()
                
                val playbackUrl = freshPlayerResponse?.playbackTracking?.videostatsPlaybackUrl?.baseUrl
                val watchtimeUrl = freshPlayerResponse?.playbackTracking?.videostatsWatchtimeUrl?.baseUrl
                
                playbackUrl?.let { baseUrl ->
                    val cpn = YouTube.generateCpn()
                    val playTimeSeconds = playbackStats.totalPlayTimeMs / 1000f

                    YouTube.registerPlayback(
                        url = baseUrl,
                        playlistId = null,
                        cpn = cpn
                    ).onSuccess {
                        // Also ping watchtime with matching cpn and play time duration so YouTube's recommendation engine accurately registers user's hearing
                        watchtimeUrl?.let { wtUrl -> 
                            YouTube.registerPlayback(
                                url = wtUrl,
                                playlistId = null,
                                cpn = cpn,
                                cmt = playTimeSeconds,
                                st = 0f,
                                et = playTimeSeconds,
                                state = "playing"
                            )
                        }
                        playbackRegistered.tryEmit(mediaItem.mediaId)
                    }.onFailure {
                        reportException(it)
                    }
                }
            }
        }
    }

    private fun saveQueueToDisk() {
        if (player.mediaItemCount == 0) {
            Timber.tag(TAG).d("Skipping queue save - no media items")
            return
        }

        try {
            // Save current queue with proper type information
            val persistQueue = currentQueue.toPersistQueue(
                title = queueTitle,
                items = player.mediaItems.mapNotNull { it.metadata },
                mediaItemIndex = player.currentMediaItemIndex,
                position = player.currentPosition
            )

            val persistAutomix =
                PersistQueue(
                    title = "automix",
                    items = automixItems.value.mapNotNull { it.metadata },
                    mediaItemIndex = 0,
                    position = 0,
                )

            // Save player state
            val persistPlayerState = PersistPlayerState(
                playWhenReady = player.playWhenReady,
                repeatMode = player.repeatMode,
                shuffleModeEnabled = player.shuffleModeEnabled,
                volume = playerVolume.value,
                currentPosition = player.currentPosition,
                currentMediaItemIndex = player.currentMediaItemIndex,
                playbackState = player.playbackState
            )

            scope.launch(Dispatchers.IO) {
                runCatching {
                    filesDir.resolve(PERSISTENT_QUEUE_FILE).outputStream().use { fos ->
                        ObjectOutputStream(fos).use { oos ->
                            oos.writeObject(persistQueue)
                        }
                    }
                    Timber.tag(TAG).d("Queue saved successfully")
                }.onFailure {
                    Timber.tag(TAG).e(it, "Failed to save queue")
                    reportException(it)
                }

                runCatching {
                    filesDir.resolve(PERSISTENT_AUTOMIX_FILE).outputStream().use { fos ->
                        ObjectOutputStream(fos).use { oos ->
                            oos.writeObject(persistAutomix)
                        }
                    }
                    Timber.tag(TAG).d("Automix saved successfully")
                }.onFailure {
                    Timber.tag(TAG).e(it, "Failed to save automix")
                    reportException(it)
                }

                runCatching {
                    filesDir.resolve(PERSISTENT_PLAYER_STATE_FILE).outputStream().use { fos ->
                        ObjectOutputStream(fos).use { oos ->
                            oos.writeObject(persistPlayerState)
                        }
                    }
                    Timber.tag(TAG).d("Player state saved successfully")
                }.onFailure {
                    Timber.tag(TAG).e(it, "Failed to save player state")
                    reportException(it)
                }
            }
        } catch (e: Exception) {
            Timber.tag(TAG).e(e, "Error during queue save operation")
            reportException(e)
        }
    }

    override fun onDestroy() {
        isRunning = false

        try {
            unregisterReceiver(screenStateReceiver)
        } catch (e: Exception) {
            // Ignore
        }
        audioManager.unregisterAudioDeviceCallback(audioDeviceCallback)
        castConnectionHandler?.release()
        if (dataStore.get(PersistentQueueKey, true)) {
            saveQueueToDisk()
        }
        discordRpc?.closeRPC()
        discordRpc = null
        connectivityObserver.unregister()
        abandonAudioFocus()
        releaseLoudnessEnhancer()
        releaseSecondaryLoudnessEnhancer()
        releaseFadingLoudnessEnhancer()
        mediaSession.release()
        // If the service goes away mid-crossfade, the outgoing (and any not-yet-swapped
        // incoming) player is not `player`, so it would keep playing as an orphan and the
        // fade coroutine would wait forever on the released primary. Tear all of it down.
        playQueueJob?.cancel()
        playQueueJob = null
        crossfadeTriggerJob?.cancel()
        crossfadeTriggerJob = null
        crossfadeJob?.cancel()
        crossfadeJob = null
        fadingPlayer?.let {
            try {
                it.stop()
                it.release()
            } catch (e: Exception) {
                Timber.tag(TAG).e(e, "Error releasing fading player")
            }
            playerSilenceProcessors.remove(it)
        }
        fadingPlayer = null
        secondaryPlayer?.let {
            try {
                it.stop()
                releaseExoPlayer(it)
            } catch (e: Exception) {
                Timber.tag(TAG).e(e, "Error releasing secondary player")
            }
        }
        primaryNormalizationJob?.cancel()
        primaryNormalizationJob = null
        secondaryNormalizationJob?.cancel()
        secondaryNormalizationJob = null
        secondaryPlayer = null
        isCrossfading = false
        isCrossfadingFlow.value = false
        crossfadeOutgoingItem.value = null
        crossfadeIncomingItem.value = null
        crossfadeProgressFlow.value = 0f
        player.removeListener(this)
        player.removeListener(sleepTimer)
        releaseExoPlayer(player)
        discordUpdateJob?.cancel()
        super.onDestroy()
    }

    private fun releaseExoPlayer(player: ExoPlayer) {
        playerSilenceProcessors.remove(player)
        playerEqualizerProcessors.remove(player)?.let(equalizerService::removeAudioProcessor)
        player.release()
    }


    override fun onBind(intent: Intent?) = super.onBind(intent) ?: binder

    override fun onTaskRemoved(rootIntent: Intent?) {
        if (dataStore.get(StopMusicOnTaskClearKey, false)) {
            if (!::player.isInitialized) {
                stopSelf()
                return
            }
            runCatching {
                if (castConnectionHandler?.isCasting?.value == true) {
                    castConnectionHandler?.disconnect()
                }
                player.stop()
                ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
                pauseAllPlayersAndStopSelf()
            }.onFailure { e ->
                Timber.tag(TAG).e(e, "Failed to stop playback on task clear")
                runCatching { pauseAllPlayersAndStopSelf() }.onFailure { stopSelf() }
            }
            return
        }
        super.onTaskRemoved(rootIntent)
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo) = mediaSession

    override fun startForegroundService(service: Intent?): ComponentName? {
        return try {
            super.startForegroundService(service)
        } catch (e: Exception) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                e is ForegroundServiceStartNotAllowedException
            ) {
                Timber.tag(TAG).w(
                    e,
                    "startForegroundService not allowed from background; skipping"
                )
                null
            } else {
                throw e
            }
        }
    }

    override fun onUpdateNotification(
        session: MediaSession,
        startInForegroundRequired: Boolean,
    ) {
        try {
            super.onUpdateNotification(session, startInForegroundRequired)
        } catch (e: Exception) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                e is ForegroundServiceStartNotAllowedException
            ) {
                Timber.tag(TAG).w(
                    e,
                    "Foreground service start not allowed from background; falling back to non-foreground notification"
                )
                if (startInForegroundRequired) {
                    runCatching {
                        super.onUpdateNotification(session, false)
                    }.onFailure { fallbackError ->
                        Timber.tag(TAG).w(fallbackError, "Fallback notification update failed")
                    }
                }
            } else {
                throw e
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            MusicWidgetReceiver.ACTION_PLAY_PAUSE -> {
                val castHandler = castConnectionHandler
                if (castHandler?.isCasting?.value == true) {
                    val wasPlaying = castHandler.castIsPlaying.value
                    if (wasPlaying) castHandler.pause() else castHandler.play()
                    updateWidgetUI(!wasPlaying)
                } else {
                    if (player.isPlaying) player.pause() else player.play()
                    updateWidgetUI(player.isPlaying)
                }
            }
            MusicWidgetReceiver.ACTION_LIKE -> {
                toggleLike()
            }
            MusicWidgetReceiver.ACTION_NEXT -> {
                if (!manualSkipToNextWithCrossfade()) {
                    cancelCrossfadeIfActive()
                    player.seekToNext()
                }
                updateWidgetUI(player.isPlaying)
            }
            MusicWidgetReceiver.ACTION_PREVIOUS -> {
                if (!manualSkipToPreviousWithCrossfade()) {
                    cancelCrossfadeIfActive()
                    player.seekToPrevious()
                }
                updateWidgetUI(player.isPlaying)
            }
            MusicWidgetReceiver.ACTION_UPDATE_WIDGET -> {
                updateWidgetUI(player.isPlaying)
            }
        }

        return super.onStartCommand(intent, flags, startId)
    }

    /**
     * Updates all app widgets with current playback state
     */
    private fun updateWidgetUI(isPlaying: Boolean) {
        scope.launch {
            try {
                val songData = currentSong.value
                val song = songData?.song
                val songTitle = song?.title ?: getString(R.string.no_song_playing)
                val artistName = songData?.artists?.joinToString(", ") { it.name } ?: getString(R.string.tap_to_open)
                val isLiked = songData?.song?.liked == true

                widgetManager.updateWidgets(
                    title = songTitle,
                    artist = artistName,
                    artworkUri = song?.thumbnailUrl,
                    isPlaying = isPlaying,
                    isLiked = isLiked,
                    duration = if (player.duration != C.TIME_UNSET) player.duration else 0,
                    currentPosition = player.currentPosition
                )
            } catch (e: Exception) {
                // Widget not added to home screen or other error
            }
        }
    }

    private var widgetUpdateJob: Job? = null

    private fun startWidgetUpdates() {
        widgetUpdateJob?.cancel()
        widgetUpdateJob = scope.launch {
            while (isActive) {
                if (player.isPlaying) {
                    updateWidgetUI(true)
                }
                delay(200)
            }
        }
    }

    private fun stopWidgetUpdates() {
        widgetUpdateJob?.cancel()
        widgetUpdateJob = null
    }

    private fun shareSong() {
        val songData = currentSong.value
        val songId = songData?.song?.id ?: return

        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, "https://music.youtube.com/watch?v=$songId")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        startActivity(Intent.createChooser(shareIntent, null).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        })
    }

    /**
     * Get the stream URL and MIME type for a given media ID.
     * This is used for Google Cast to send the audio URL and content type to Chromecast.
     */
    suspend fun getStreamUrl(mediaId: String): Pair<String, String>? {
        return withContext(Dispatchers.IO) {
            try {
                val playbackData = YTPlayerUtils.playerResponseForPlayback(
                    videoId = mediaId,
                    audioQuality = audioQuality,
                    connectivityManager = connectivityManager,
                    context = this@MusicService,
                ).getOrNull() ?: return@withContext null
                val mimeType = playbackData.format.mimeType
                    .substringBefore(";")
                    .trim()
                    .ifEmpty { "audio/mp4" }
                playbackData.streamUrl to mimeType
            } catch (e: Exception) {
                timber.log.Timber.e(e, "Failed to get stream URL for Cast")
                null
            }
        }
    }

    /**
     * Initialize Google Cast support
     */
    private fun initializeCast() {
        if (dataStore.get(com.music.vivi.constants.EnableGoogleCastKey, true)) {
            try {
                castConnectionHandler = CastConnectionHandler(this, scope, this)
                castConnectionHandler?.initialize()
                timber.log.Timber.d("Google Cast initialized")
            } catch (e: Exception) {
                timber.log.Timber.e(e, "Failed to initialize Google Cast")
            }
        }
    }


    override fun onPositionDiscontinuity(
        oldPosition: Player.PositionInfo,
        newPosition: Player.PositionInfo,
        reason: Int
    ) {
        if (reason == Player.DISCONTINUITY_REASON_SEEK) {
            scheduleCrossfade()
        }
    }

    private fun scheduleCrossfade() {
        crossfadeTriggerJob?.cancel()
        crossfadeTriggerJob = null
        if (isCrossfading) return
        if (!crossfadeEnabled || crossfadeDuration <= 0f || player.duration == C.TIME_UNSET || player.duration <= crossfadeDuration) return
        if (!player.hasNextMediaItem() && player.repeatMode != REPEAT_MODE_ONE) return

        val triggerTime = player.duration - crossfadeDuration.toLong()
        val delayMs = triggerTime - player.currentPosition
        if (delayMs <= 0) {
            if (player.isPlaying && player.currentPosition < player.duration - 400L && !sleepTimer.pauseWhenSongEnd) {
                startCrossfade()
            }
            return
        }

        val targetMediaId = player.currentMediaItem?.mediaId

        crossfadeTriggerJob = scope.launch {
            delay(delayMs)
            if (isActive && player.isPlaying && player.currentMediaItem?.mediaId == targetMediaId && !sleepTimer.pauseWhenSongEnd) {
                startCrossfade()
            }
        }
    }

    private fun isNextItemGapless(): Boolean {
        val current = player.currentMediaItem?.mediaMetadata ?: return false
        val nextIndex = player.nextMediaItemIndex
        if (nextIndex == C.INDEX_UNSET) return false
        val next = player.getMediaItemAt(nextIndex).mediaMetadata
        return current.albumTitle != null && current.albumTitle == next.albumTitle
    }

    private fun startCrossfade(trigger: CrossfadeTrigger = CrossfadeTrigger.AUTO) {
        if (isCrossfading) return

        // Preserve player state before creating the secondary player
        // Use runBlocking to ensure we get the correct state from DataStore
        val savedRepeatMode = runBlocking { dataStore.get(RepeatModeKey, REPEAT_MODE_OFF) }
        val savedShuffleEnabled = player.shuffleModeEnabled

        val targetIndex = when {
            // Manual "previous" skip: crossfade back into the previous track.
            trigger == CrossfadeTrigger.MANUAL_PREVIOUS -> {
                if (!player.hasPreviousMediaItem()) return
                player.previousMediaItemIndex
            }
            // For repeat-one at the natural end of the track, crossfade back into the same track.
            trigger == CrossfadeTrigger.AUTO && savedRepeatMode == REPEAT_MODE_ONE -> player.currentMediaItemIndex
            // Natural end-of-track advance, or a manual "next" skip.
            else -> player.nextMediaItemIndex
        }
        if (targetIndex == C.INDEX_UNSET) return

        secondaryPlayer = createExoPlayer()
        val secPlayer = secondaryPlayer!!
        secPlayer.addListener(secondaryPlayerListener)

        val itemCount = player.mediaItemCount
        val items = mutableListOf<MediaItem>()
        // Copy entire queue history + future
        for (i in 0 until itemCount) {
            items.add(player.getMediaItemAt(i))
        }

        // Capture the primary's current shuffle traversal before the swap.
        // Regenerating a fresh random order here was what caused shuffle to
        // re-randomize on every skip / song selection.
        val preservedShuffleOrder =
            if (savedShuffleEnabled) getCurrentShuffleOrderIndices(player) else null

        secPlayer.setMediaItems(items)
        // Seek to target track (next track, or current track for repeat-one)
        secPlayer.seekTo(targetIndex, 0)
        secPlayer.volume = 0f

        // Copy repeat and shuffle state to the new player
        secPlayer.repeatMode = savedRepeatMode
        secPlayer.shuffleModeEnabled = savedShuffleEnabled

        // Replay the captured shuffle order (same items, same order) instead
        // of generating a new random one. Track whether it was actually applied
        // so we can fall back to a fresh order below if it wasn't.
        val restoredShuffleOrder = savedShuffleEnabled &&
            preservedShuffleOrder != null &&
            preservedShuffleOrder.size == secPlayer.mediaItemCount

        if (restoredShuffleOrder) {
            secPlayer.setShuffleOrder(
                DefaultShuffleOrder(preservedShuffleOrder!!, System.currentTimeMillis())
            )
        }

        secPlayer.prepare()
        secPlayer.playWhenReady = true

        performCrossfadeSwap(trigger)

        // If we couldn't carry the order over (e.g. a size mismatch), build a
        // fresh shuffle order on the new primary player as a fallback.
        if (savedShuffleEnabled && !restoredShuffleOrder) {
            val shufflePlaylistFirst = dataStore.get(ShufflePlaylistFirstKey, false)
            applyShuffleOrder(player.currentMediaItemIndex, player.mediaItemCount, shufflePlaylistFirst)
        }
    }

    /**
     * Attempts a crossfaded manual skip to the next track, in response to the
     * user pressing "next" (in-app button/gesture, notification, widget,
     * Bluetooth/headset button, Android Auto, etc.) rather than the track
     * ending naturally.
     *
     * Returns `true` if the crossfade transition was started, meaning the
     * caller should NOT also perform an instant [Player.seekToNext]. Returns
     * `false` when crossfade (or crossfade-on-manual-skip) is disabled, when
     * a crossfade is already in progress, or when there is no next item to
     * crossfade into — in which case the caller should fall back to its
     * normal instant-skip behavior.
     */
    fun manualSkipToNextWithCrossfade(): Boolean {
        if (!crossfadeEnabled || !crossfadeManualSkipEnabled) return false
        if (isCrossfading) return false
        if (castConnectionHandler?.isCasting?.value == true) return false
        if (!player.hasNextMediaItem()) return false
        if (player.duration == C.TIME_UNSET) return false
        if (crossfadeGapless && isNextItemGapless()) return false

        playQueueJob?.cancel()
        playQueueJob = null
        crossfadeTriggerJob?.cancel()
        crossfadeTriggerJob = null
        startCrossfade(CrossfadeTrigger.MANUAL_NEXT)
        return isCrossfading
    }

    /**
     * Attempts a crossfaded manual skip to the previous track. Same contract
     * as [manualSkipToNextWithCrossfade], but for the "previous" direction.
     * Callers that implement a "restart the current song if we're more than
     * a few seconds in" behavior should only call this from the branch that
     * actually moves to the previous track, not the restart branch.
     */
    fun manualSkipToPreviousWithCrossfade(): Boolean {
        // Apple Music AutoMix is strictly forward-facing; skipping to previous track
        // should instantly jump back without waiting for a crossfade dissolve.
        cancelCrossfadeIfActive()
        return false
    }

    /**
     * Attempts a crossfaded jump to an arbitrary track already loaded in the
     * current queue — e.g. tapping an upcoming song in the queue/playlist view
     * (which otherwise does an instant [Player.seekToDefaultPosition] and cuts
     * the audio). Behaves like [manualSkipToNextWithCrossfade] but targets an
     * explicit media-item index instead of the next/previous one.
     *
     * Returns `true` if the crossfade was started, meaning the caller should
     * NOT also perform an instant seek. Returns `false` when crossfade (or
     * crossfade-on-manual-skip) is disabled, when a crossfade is already in
     * progress, when [targetIndex] is the current item or out of range, or when
     * the player isn't actually playing — in which case the caller should fall
     * back to its normal instant-seek behavior.
     */
    fun manualSeekToIndexWithCrossfade(targetIndex: Int): Boolean {
        if (!crossfadeEnabled || !crossfadeManualSkipEnabled) return false
        if (isCrossfading) return false
        if (castConnectionHandler?.isCasting?.value == true) return false
        if (targetIndex < 0 || targetIndex >= player.mediaItemCount) return false
        if (targetIndex == player.currentMediaItemIndex) return false
        if (player.duration == C.TIME_UNSET) return false
        if (!player.isPlaying) return false

        playQueueJob?.cancel()
        playQueueJob = null
        crossfadeTriggerJob?.cancel()
        crossfadeTriggerJob = null
        startCrossfadeToIndex(targetIndex)
        return isCrossfading
    }

    /**
     * Like [startCrossfade], but crossfades into an explicit [targetIndex]
     * within the current queue (the item the user tapped in the queue view)
     * instead of the next/previous item. Copies the primary player's existing
     * (already-resolved) media items onto the secondary player so the target
     * track can start buffering immediately, then swaps and fades.
     */
    private fun startCrossfadeToIndex(targetIndex: Int) {
        if (isCrossfading) return
        if (targetIndex < 0 || targetIndex >= player.mediaItemCount) return

        val savedRepeatMode = runBlocking { dataStore.get(RepeatModeKey, REPEAT_MODE_OFF) }
        val savedShuffleEnabled = player.shuffleModeEnabled

        secondaryPlayer = createExoPlayer()
        val secPlayer = secondaryPlayer!!
        secPlayer.addListener(secondaryPlayerListener)

        val itemCount = player.mediaItemCount
        val items = mutableListOf<MediaItem>()
        for (i in 0 until itemCount) {
            items.add(player.getMediaItemAt(i))
        }

        // Capture the primary's current shuffle traversal before the swap so we
        // can replay it on the secondary player instead of re-randomizing.
        val preservedShuffleOrder =
            if (savedShuffleEnabled) getCurrentShuffleOrderIndices(player) else null

        secPlayer.setMediaItems(items)
        secPlayer.seekTo(targetIndex, 0)
        secPlayer.volume = 0f

        secPlayer.repeatMode = savedRepeatMode
        secPlayer.shuffleModeEnabled = savedShuffleEnabled

        val restoredShuffleOrder = savedShuffleEnabled &&
            preservedShuffleOrder != null &&
            preservedShuffleOrder.size == secPlayer.mediaItemCount

        if (restoredShuffleOrder) {
            secPlayer.setShuffleOrder(
                DefaultShuffleOrder(preservedShuffleOrder!!, System.currentTimeMillis())
            )
        }

        secPlayer.prepare()
        secPlayer.playWhenReady = true

        performCrossfadeSwap(CrossfadeTrigger.MANUAL_NEXT)

        if (savedShuffleEnabled && !restoredShuffleOrder) {
            val shufflePlaylistFirst = dataStore.get(ShufflePlaylistFirstKey, false)
            applyShuffleOrder(player.currentMediaItemIndex, player.mediaItemCount, shufflePlaylistFirst)
        }
    }

    /**
     * Attempts to crossfade from the currently playing track directly into a
     * manually selected queue — e.g. tapping a song in a playlist, album, or
     * queue screen — instead of abruptly cutting to it. Reuses the same
     * player-swap/fade mechanism as [startCrossfade], but loads a brand new
     * queue on the secondary player instead of items already queued on the
     * primary one.
     *
     * Returns `true` if the crossfade was started, meaning the caller should
     * skip the normal instant-replace path. Returns `false` if a crossfade
     * couldn't be started (e.g. one is already in flight), in which case the
     * caller should fall back to its normal instant-replace behavior.
     */
    private fun startQueueCrossfade(
        status: Queue.Status,
        persistShuffleAcrossQueues: Boolean,
    ): Boolean {
        if (isCrossfading || secondaryPlayer != null) {
            Timber.tag(TAG).d(
                "startQueueCrossfade: aborting, isCrossfading=%s secondaryPlayer!=null=%s",
                isCrossfading,
                secondaryPlayer != null,
            )
            return false
        }

        val savedRepeatMode = runBlocking { dataStore.get(RepeatModeKey, REPEAT_MODE_OFF) }
        val targetIndex = if (status.mediaItemIndex > 0) status.mediaItemIndex else 0

        // If the new queue is actually the same items as the current queue,
        // preserve the existing shuffle traversal instead of re-randomizing.
        val sameQueue = status.items.size == player.mediaItemCount &&
            status.items.indices.all { i ->
                status.items[i].mediaId == player.getMediaItemAt(i).mediaId
            }
        val carryingShuffle = persistShuffleAcrossQueues && player.shuffleModeEnabled
        val preservedShuffleOrder =
            if (carryingShuffle && sameQueue) getCurrentShuffleOrderIndices(player) else null

        secondaryPlayer = createExoPlayer()
        val secPlayer = secondaryPlayer!!
        secPlayer.addListener(secondaryPlayerListener)

        secPlayer.setMediaItems(status.items, targetIndex, status.position)
        secPlayer.volume = 0f
        secPlayer.repeatMode = savedRepeatMode
        secPlayer.shuffleModeEnabled = carryingShuffle

        val restoredShuffleOrder = carryingShuffle && preservedShuffleOrder != null &&
            preservedShuffleOrder.size == secPlayer.mediaItemCount

        if (restoredShuffleOrder) {
            secPlayer.setShuffleOrder(
                DefaultShuffleOrder(preservedShuffleOrder!!, System.currentTimeMillis())
            )
        }

        secPlayer.prepare()
        secPlayer.playWhenReady = true

        performCrossfadeSwap(CrossfadeTrigger.MANUAL_NEXT)

        // If shuffle is on but the order wasn't carried over (a genuinely
        // different queue, or a same-queue size mismatch), build a fresh order.
        if (player.shuffleModeEnabled && !restoredShuffleOrder) {
            val shufflePlaylistFirst = dataStore.get(ShufflePlaylistFirstKey, false)
            applyShuffleOrder(player.currentMediaItemIndex, player.mediaItemCount, shufflePlaylistFirst)
        }
        return true
    }

    /**
     * Preload variant of [startQueueCrossfade] for queues that begin from a
     * single "preload" item (Charts, Explore, Stats, Listen Together sync,
     * "Start radio", etc.) whose full contents resolve asynchronously.
     *
     * Instead of waiting for the whole queue, we load just the preload item on
     * the secondary player and start the fade immediately. The caller still
     * runs the background coroutine that resolves the full queue; once it
     * arrives, the existing preload-merge logic inserts the remaining items
     * around the now-playing preload item on the new primary player (which is
     * the former secondary), preserving playback position.
     *
     * Returns `true` if the crossfade was started, meaning the caller should
     * skip the synchronous instant-replace of the preload item. Returns `false`
     * if a crossfade is already in flight, in which case the caller falls back
     * to the normal instant-preload behavior.
     */
    private fun startQueueCrossfadeWithPreload(
        queue: Queue,
        persistShuffleAcrossQueues: Boolean,
    ): Boolean {
        val preloadItem = queue.preloadItem ?: return false
        if (isCrossfading || secondaryPlayer != null) {
            Timber.tag(TAG).d(
                "startQueueCrossfadeWithPreload: aborting, isCrossfading=%s secondaryPlayer!=null=%s",
                isCrossfading,
                secondaryPlayer != null,
            )
            return false
        }

        val savedRepeatMode = runBlocking { dataStore.get(RepeatModeKey, REPEAT_MODE_OFF) }

        secondaryPlayer = createExoPlayer()
        val secPlayer = secondaryPlayer!!
        secPlayer.addListener(secondaryPlayerListener)

        secPlayer.setMediaItem(preloadItem.toMediaItem())
        secPlayer.volume = 0f
        secPlayer.repeatMode = savedRepeatMode
        secPlayer.shuffleModeEnabled = persistShuffleAcrossQueues && player.shuffleModeEnabled

        secPlayer.prepare()
        secPlayer.playWhenReady = true

        Timber.tag(TAG).d("startQueueCrossfadeWithPreload: starting crossfade into preload item")
        performCrossfadeSwap(CrossfadeTrigger.MANUAL_NEXT)

        // Rebuild shuffle order on the new primary player if it carried shuffle over
        if (player.shuffleModeEnabled) {
            val shufflePlaylistFirst = dataStore.get(ShufflePlaylistFirstKey, false)
            applyShuffleOrder(player.currentMediaItemIndex, player.mediaItemCount, shufflePlaylistFirst)
        }
        return true
    }

    private fun performCrossfadeSwap(trigger: CrossfadeTrigger = CrossfadeTrigger.AUTO) {
        val nextPlayer = secondaryPlayer ?: return
        val currentPlayer = player

        // Start incoming player silently and initialize its loudness normalization before fade-in
        primaryCrossfadeFactor = 1f
        secondaryCrossfadeFactor = 0f
        applyPrimaryVolume()
        applySecondaryVolume()
        setupSecondaryLoudnessEnhancer(nextPlayer)

        isCrossfading = true
        crossfadeOutgoingItem.value = currentPlayer.currentMetadata
        crossfadeIncomingItem.value = nextPlayer.currentMetadata
        crossfadeProgressFlow.value = 0f
        isCrossfadingFlow.value = true

        currentPlayer.pauseAtEndOfMediaItems = true

        // Add listener to sync play/pause state from primary to incoming player only on user request
        val playPauseListener = object : Player.Listener {
            override fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) {
                if (isCrossfading && secondaryPlayer != null) {
                    if (reason == Player.PLAY_WHEN_READY_CHANGE_REASON_USER_REQUEST) {
                        secondaryPlayer?.playWhenReady = playWhenReady
                    }
                }
            }
        }
        currentPlayer.addListener(playPauseListener)

        crossfadeJob?.cancel()
        crossfadeJob = scope.launch {
            val configuredDurationMs = crossfadeDuration.toLong().coerceAtLeast(300L)
            var secondaryEnhancerReady = secondaryLoudnessEnhancer != null

            // Wait until incoming player is actually ready/buffered before fading out outgoing,
            // preventing Song A from fading into silence or Song B bursting in mid-curve.
            val waitStartMs = SystemClock.elapsedRealtime()
            val maxWaitMs = if (trigger == CrossfadeTrigger.AUTO && currentPlayer.duration != C.TIME_UNSET) {
                (currentPlayer.duration - currentPlayer.currentPosition - 400L).coerceIn(0L, 4000L)
            } else {
                4000L
            }
            while (
                isActive &&
                secondaryPlayer === nextPlayer &&
                nextPlayer.playbackState != Player.STATE_READY &&
                nextPlayer.playbackState != STATE_IDLE &&
                currentPlayer.playbackState != Player.STATE_ENDED
            ) {
                if (!secondaryEnhancerReady) {
                    setupSecondaryLoudnessEnhancer(nextPlayer)
                    secondaryEnhancerReady = secondaryLoudnessEnhancer != null
                }
                if (SystemClock.elapsedRealtime() - waitStartMs >= maxWaitMs) {
                    break
                }
                if (trigger == CrossfadeTrigger.AUTO &&
                    currentPlayer.duration != C.TIME_UNSET &&
                    currentPlayer.currentPosition >= (currentPlayer.duration - 350L).coerceAtLeast(0L)
                ) {
                    break
                }
                delay(25L)
            }

            // Re-sync effective fade duration to whatever tail remains after buffering on AUTO transitions
            val effectiveDurationMs = if (trigger == CrossfadeTrigger.AUTO && currentPlayer.duration != C.TIME_UNSET) {
                val remaining = currentPlayer.duration - currentPlayer.currentPosition
                remaining.coerceIn(300L, configuredDurationMs)
            } else {
                configuredDurationMs
            }

            var activeElapsedMs = 0L
            var lastTickAtMs = SystemClock.elapsedRealtime()
            while (isActive && secondaryPlayer === nextPlayer) {
                while (!currentPlayer.playWhenReady && !nextPlayer.playWhenReady && isActive &&
                    currentPlayer.playbackState != Player.STATE_ENDED
                ) {
                    delay(80L)
                    lastTickAtMs = SystemClock.elapsedRealtime()
                }

                if (!secondaryEnhancerReady) {
                    setupSecondaryLoudnessEnhancer(nextPlayer)
                    secondaryEnhancerReady = secondaryLoudnessEnhancer != null
                }

                // If outgoing track reached the end, stop waiting and finalize cleanly
                if (currentPlayer.playbackState == Player.STATE_ENDED ||
                    (!currentPlayer.isPlaying && currentPlayer.duration != C.TIME_UNSET &&
                        currentPlayer.currentPosition >= (currentPlayer.duration - 250L).coerceAtLeast(0L))
                ) {
                    Timber.tag(TAG).d("Crossfade: Song A reached end at elapsed=${activeElapsedMs}ms, finalizing")
                    break
                }

                val nowMs = SystemClock.elapsedRealtime()
                activeElapsedMs += (nowMs - lastTickAtMs).coerceAtLeast(0L)
                lastTickAtMs = nowMs

                val progress = (activeElapsedMs.toFloat() / effectiveDurationMs.toFloat()).coerceIn(0f, 1f)
                crossfadeProgressFlow.value = progress

                primaryCrossfadeFactor = crossfadeCurve.fadeOut(progress)
                secondaryCrossfadeFactor = crossfadeCurve.fadeIn(progress)
                applyPrimaryVolume()
                applySecondaryVolume()

                if (progress >= 1f) {
                    break
                }
                delay(33L)
            }

            try {
                currentPlayer.removeListener(playPauseListener)
                if (secondaryPlayer === nextPlayer) {
                    finalizeCrossfadeSwap(currentPlayer, nextPlayer)
                }
            } catch (e: Exception) {
                Timber.tag(TAG).e(e, "Error finalizing crossfade swap")
            }
        }
    }

    private fun finalizeCrossfadeSwap(oldPlayer: ExoPlayer, newPlayer: ExoPlayer) {
        val incomingMeta = newPlayer.currentMetadata
        Timber.tag(TAG).d("finalizeCrossfadeSwap: swapping to ${incomingMeta?.title} (id=${incomingMeta?.id})")

        fadingPlayer = oldPlayer
        player = newPlayer
        secondaryPlayer = null

        // Audio normalization handover:
        // Promote Song B's pre-initialized loudness enhancer and volume attenuation scale directly.
        releaseFadingLoudnessEnhancer()
        fadingLoudnessEnhancer = loudnessEnhancer

        loudnessEnhancer = secondaryLoudnessEnhancer
        loudnessEnhancerSessionId = secondaryLoudnessEnhancerSessionId
        secondaryLoudnessEnhancer = null
        secondaryLoudnessEnhancerSessionId = C.AUDIO_SESSION_ID_UNSET

        primaryNormalizationFactor = secondaryNormalizationFactor
        secondaryNormalizationFactor = 1f
        primaryCrossfadeFactor = 1f
        secondaryCrossfadeFactor = 0f

        oldPlayer.removeListener(this)
        oldPlayer.removeListener(sleepTimer)

        newPlayer.removeListener(secondaryPlayerListener)
        newPlayer.addListener(this)
        newPlayer.addListener(sleepTimer)

        sleepTimer.player = player

        try {
            (mediaSession as MediaSession).player = player
        } catch (e: Exception) {
            Timber.tag(TAG).e(e, "Failed to swap player in MediaSession")
        }

        previousMediaItemIndex = player.currentMediaItemIndex
        currentMediaMetadata.value = incomingMeta
        Timber.tag(TAG).d("finalizeCrossfadeSwap: currentMediaMetadata updated to ${incomingMeta?.title}")

        try {
            applyPrimaryVolume()
            player.pauseAtEndOfMediaItems = false
            player.playWhenReady = true
            player.play()
        } catch (_: Exception) {}

        // Refresh or create enhancer if session ID differs or was not yet ready
        if (loudnessEnhancer == null || loudnessEnhancerSessionId != player.audioSessionId) {
            setupLoudnessEnhancer()
        }

        // Emit new player FIRST so PlayerConnection attaches to newPlayer before oldPlayer is cleared
        _playerFlow.value = null
        _playerFlow.value = player
        Timber.tag(TAG).d("finalizeCrossfadeSwap: _playerFlow emitted for new player: ${player.currentMetadata?.title}")

        cleanupCrossfade()

        updateNotification()
        updateWidgetUI(player.isPlaying)

        scheduleCrossfade()
        maybeLoadMore(Player.MEDIA_ITEM_TRANSITION_REASON_AUTO)
        prefetchNextTrack()
        if (dataStore.get(PersistentQueueKey, true)) {
            saveQueueToDisk()
        }
        scrobbleManager?.onSongStop()
        if (player.playWhenReady && player.playbackState == Player.STATE_READY) {
            scrobbleManager?.onSongStart(player.currentMetadata, duration = player.duration)
            incomingMeta?.id?.let { mediaId ->
                scope.launch {
                    database.song(mediaId).first()?.let { song ->
                        updateDiscordRPC(song)
                    }
                }
            }
        }
    }

    private fun cleanupCrossfade() {
        fadingPlayer?.stop()
        fadingPlayer?.clearMediaItems()
        fadingPlayer?.let { releaseExoPlayer(it) }
        fadingPlayer = null
        releaseFadingLoudnessEnhancer()
        releaseSecondaryLoudnessEnhancer()
        primaryCrossfadeFactor = 1f
        secondaryCrossfadeFactor = 0f
        secondaryNormalizationFactor = 1f
        isCrossfading = false
        isCrossfadingFlow.value = false
        crossfadeOutgoingItem.value = null
        crossfadeIncomingItem.value = null
        crossfadeProgressFlow.value = 0f
        sleepTimer.notifySongTransition()
    }

    fun cancelCrossfadeIfActive() {
        if (!isCrossfading && secondaryPlayer == null) return
        crossfadeJob?.cancel()
        crossfadeJob = null
        secondaryNormalizationJob?.cancel()
        secondaryNormalizationJob = null
        cleanupCrossfade()
        releaseSecondaryLoudnessEnhancer()
        secondaryPlayer?.let {
            try {
                it.stop()
                it.clearMediaItems()
                releaseExoPlayer(it)
            } catch (_: Exception) {}
        }
        secondaryPlayer = null
        primaryCrossfadeFactor = 1f
        applyPrimaryVolume()
    }

    companion object {
        const val ROOT = "root"
        const val SONG = "song"
        const val ARTIST = "artist"
        const val ALBUM = "album"
        const val PLAYLIST = "playlist"
        const val YOUTUBE_PLAYLIST = "youtube_playlist"
        const val SEARCH = "search"
        const val SHUFFLE_ACTION = "__shuffle__"

        const val CHANNEL_ID = "music_channel_01"
        const val NOTIFICATION_ID = 888
        const val ERROR_CODE_NO_STREAM = 1000001
        const val CHUNK_LENGTH = 512 * 1024L
        const val PREFETCH_AUDIO_BYTES = 256 * 1024L
        const val PERSISTENT_QUEUE_FILE = "persistent_queue.data"
        const val PERSISTENT_AUTOMIX_FILE = "persistent_automix.data"
        const val PERSISTENT_PLAYER_STATE_FILE = "persistent_player_state.data"
        const val MAX_CONSECUTIVE_ERR = 5
        const val MAX_RETRY_COUNT = 10

        private const val TAG = "MusicService"

        @Volatile
        var isRunning = false
            private set
    }
}

private data class SponsorBlockConfig(
    val enabled: Boolean,
    val serverUrl: String,
    val skipNonMusic: Boolean,
    val skipSponsor: Boolean,
    val skipSelfPromo: Boolean,
    val skipInteraction: Boolean,
    val skipIntroOutro: Boolean,
    val skipPreviewFiller: Boolean,
    val showToast: Boolean,
)
