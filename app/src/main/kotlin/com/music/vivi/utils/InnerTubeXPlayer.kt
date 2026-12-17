/**
 * vivimusic Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */
package com.music.vivi.utils

import android.content.Context
import android.net.ConnectivityManager
import com.music.innertube.models.Thumbnail
import com.music.innertube.models.response.PlayerResponse
import com.vivimusic.tubex.InnerTube
import com.vivimusic.tubex.InnerTubeLogLevel
import com.vivimusic.tubex.InnerTubeLogger
import com.vivimusic.tubex.cipher.PlayerConfigRepository
import com.vivimusic.tubex.cipher.RemotePlayerConfigStore
import com.vivimusic.tubex.cipher.YouTubeCipherService
import com.vivimusic.tubex.extraction.AudioQuality as InnerTubeXAudioQuality
import com.vivimusic.tubex.extraction.ContentHints
import com.vivimusic.tubex.extraction.ExtractedStream
import com.vivimusic.tubex.extraction.InnerTubeExtractor
import com.vivimusic.tubex.extraction.PoTokenResult
import com.vivimusic.tubex.extraction.StreamResolveException
import com.vivimusic.tubex.extraction.TokenProvider
import com.vivimusic.tubex.extraction.TokenProviderCapabilities
import com.vivimusic.tubex.extraction.YtConfigParserImpl
import com.vivimusic.tubex.extraction.generateClientPlaybackNonce
import com.vivimusic.tubex.extraction.strategy.PoTokenProviderKind
import com.music.innertube.models.IpVersion
import com.music.vivi.constants.AdaptiveNetworkStreamingKey
import com.music.vivi.constants.AudioQuality
import com.music.vivi.utils.potoken.PoTokenGenerator
import java.net.Inet4Address
import java.net.Inet6Address
import java.net.InetAddress
import java.net.Proxy
import java.net.ProxySelector
import java.net.SocketAddress
import java.net.URI
import java.io.IOException
import okhttp3.Dns
import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.json.Json
import timber.log.Timber
import kotlin.time.Clock

/** The sole stream extraction entry point for the Android app using innertubex back-end. */
object InnerTubeXPlayer {
    private const val TAG = "InnerTubeXPlayer"
    private const val STREAM_CLIENT_FAILURE_TTL_MS = 5 * 60 * 1000L
    private const val DEFAULT_STREAM_TTL_SECONDS = 5 * 60
    private const val POTOKEN_WARMUP_VIDEO_ID = "jNQXAC9IVRw"

    @Volatile
    private var applicationContext: Context? = null

    @Volatile
    private var currentBundle: ExtractionBundle? = null
    private val bundleMutex = Mutex()
    private val streamClientFailures = java.util.concurrent.ConcurrentHashMap<String, FailedStreamClients>()

    private data class FailedStreamClients(
        val clientNames: Set<String>,
        val failedAtMs: Long,
    )

    @Volatile
    var disabledStreamClients: Set<String> = emptySet()

    @Volatile
    private var lastKnownCookie: String? = null

    @Volatile
    private var isAccountPremiumConfirmed: Boolean? = null

    // Isolated Streaming HttpClient & InnerTube instance
    private val httpClient = HttpClient(OkHttp) {
        engine {
            config {
                dns(object : Dns {
                    override fun lookup(hostname: String): List<InetAddress> {
                        val addresses = Dns.SYSTEM.lookup(hostname)
                        return when (com.music.innertube.YouTube.ipVersion) {
                            IpVersion.IPV4 -> addresses.filterIsInstance<Inet4Address>().ifEmpty { addresses }
                            IpVersion.IPV6 -> addresses.filterIsInstance<Inet6Address>().ifEmpty { addresses }
                            IpVersion.AUTO -> addresses.sortedBy { if (it is Inet4Address) 0 else 1 }
                        }
                    }
                })
                proxySelector(object : ProxySelector() {
                    override fun select(uri: URI?): List<Proxy> = listOfNotNull(com.music.innertube.YouTube.proxy ?: Proxy.NO_PROXY)
                    override fun connectFailed(uri: URI?, sa: SocketAddress?, ioe: IOException?) { }
                })
                proxyAuthenticator { _, response ->
                    com.music.innertube.YouTube.proxyAuth?.let { auth ->
                        response.request.newBuilder()
                            .header("Proxy-Authorization", auth)
                            .build()
                    } ?: response.request
                }
            }
        }
        expectSuccess = false
        install(ContentNegotiation) {
            json(
                Json {
                    ignoreUnknownKeys = true
                    explicitNulls = false
                    encodeDefaults = true
                }
            )
        }
        install(HttpTimeout) {
            requestTimeoutMillis = 60_000
            connectTimeoutMillis = 30_000
            socketTimeoutMillis = 60_000
        }
    }
    val innerTubeX = InnerTube(httpClient)

    @Synchronized
    fun initialize(context: Context) {
        if (applicationContext == null) applicationContext = context.applicationContext
    }

    suspend fun prewarm() {
        val youtube = com.music.innertube.YouTube
        innerTubeX.cookie = youtube.cookie
        innerTubeX.visitorData = youtube.visitorData
        innerTubeX.locale = com.vivimusic.tubex.models.YouTubeLocale(
            gl = youtube.locale.gl,
            hl = youtube.locale.hl
        )
        bundle().extractor.prewarm()
        tokenProvider.prewarm(youtube.cookie)

        // Warm up connection, ClientHealthTracker, and Premium status in background before first song click
        try {
            val isLoggedIn = !youtube.cookie.isNullOrBlank()
            if (isLoggedIn && isAccountPremiumConfirmed == null) {
                val candidate = bundle().extractor.extract(
                    videoId = POTOKEN_WARMUP_VIDEO_ID,
                    hints = ContentHints(playbackClientOverrideId = "WEB_REMIX").withPremium(true),
                    excludedClients = disabledStreamClients,
                    audioQuality = InnerTubeXAudioQuality.HIGH,
                )
                isAccountPremiumConfirmed = candidate != null && (candidate.itag == 141 || (candidate.bitrate ?: 0) >= 250_000)
            }
            if (isAccountPremiumConfirmed != true) {
                bundle().extractor.extract(
                    videoId = POTOKEN_WARMUP_VIDEO_ID,
                    excludedClients = disabledStreamClients + "WEB_REMIX",
                    audioQuality = InnerTubeXAudioQuality.AUTO,
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
        }
    }

    suspend fun playerResponseForPlayback(
        videoId: String,
        playlistId: String? = null,
        audioQuality: AudioQuality,
        connectivityManager: ConnectivityManager,
        contentHints: ContentHints = ContentHints(),
        allowBoundedRange: Boolean = true,
    ): Result<PlaybackData> =
        try {
            // 🔥 Inject YouTube auth & network context before extraction
            val youtube = com.music.innertube.YouTube
            innerTubeX.cookie = youtube.cookie
            innerTubeX.visitorData = youtube.visitorData
            innerTubeX.locale = com.vivimusic.tubex.models.YouTubeLocale(
                gl = youtube.locale.gl,
                hl = youtube.locale.hl
            )

            val isHighQualityWanted = audioQuality != AudioQuality.LOW
            val isUserLoggedIn = !youtube.cookie.isNullOrBlank()
            if (youtube.cookie != lastKnownCookie) {
                lastKnownCookie = youtube.cookie
                isAccountPremiumConfirmed = null
            }
            val failedClients = failedStreamClients(videoId)
            val shouldTryPremium =
                isHighQualityWanted &&
                    isUserLoggedIn &&
                    isAccountPremiumConfirmed != false &&
                    "WEB_REMIX" !in failedClients

            var stream: ExtractedStream? = null

            if (shouldTryPremium) {
                val premiumHints =
                    contentHints.copy(
                        isUploaded =
                            contentHints.isUploaded == true ||
                                playlistId == "MLPT" ||
                                playlistId?.contains("MLPT") == true,
                        playbackClientOverrideId = "WEB_REMIX",
                    ).withStreamCapabilities(
                        allowHls = false,
                        allowSabr = false,
                        allowBoundedRange = allowBoundedRange,
                    ).withPremium(true)

                try {
                    val candidate =
                        bundle().extractor.extract(
                            videoId = videoId,
                            hints = premiumHints,
                            excludedClients = failedClients + disabledStreamClients,
                            audioQuality = InnerTubeXAudioQuality.HIGH,
                            clientPlaybackNonce = generateClientPlaybackNonce(),
                        )
                    // Only accept WEB_REMIX if it actually returned a Premium 256+ kbps stream (itag 141 or >= 250kbps)
                    // Free accounts or videos lacking 256k return itag 251/140 on WEB_REMIX, which fail with 403 on Google Video CDN
                    if (candidate != null && (candidate.itag == 141 || (candidate.bitrate ?: 0) >= 250_000)) {
                        isAccountPremiumConfirmed = true
                        stream = candidate
                        Timber.tag(TAG).i("Extracted YouTube Premium 256+ kbps stream for $videoId (client=${candidate.clientName}, itag=${candidate.itag}, bitrate=${candidate.bitrate})")
                    } else {
                        if (candidate != null) {
                            isAccountPremiumConfirmed = false
                            Timber.tag(TAG).d("WEB_REMIX returned non-premium stream (itag=${candidate.itag}, bitrate=${candidate.bitrate}); falling back to standard extraction")
                        }
                        markStreamClientFailed(videoId, "WEB_REMIX")
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Timber.tag(TAG).w(e, "WEB_REMIX extraction failed for $videoId; falling back to standard extraction")
                    markStreamClientFailed(videoId, "WEB_REMIX")
                }
            }

            if (stream == null) {
                val standardHints =
                    contentHints.copy(
                        isUploaded =
                            contentHints.isUploaded == true ||
                                playlistId == "MLPT" ||
                                playlistId?.contains("MLPT") == true,
                    ).withStreamCapabilities(
                        allowHls = false,
                        allowSabr = false,
                        allowBoundedRange = allowBoundedRange,
                    )
                val standardExcludedClients = failedStreamClients(videoId) + disabledStreamClients + "WEB_REMIX"
                stream =
                    try {
                        requireNotNull(
                            bundle().extractor.extract(
                                videoId = videoId,
                                hints = standardHints,
                                excludedClients = standardExcludedClients,
                                audioQuality = audioQuality.toInnerTubeX(connectivityManager),
                                clientPlaybackNonce = generateClientPlaybackNonce(),
                            ),
                        ) { "InnerTubeX returned no playable stream" }
                    } catch (e: CancellationException) {
                        throw e
                    } catch (standardErr: Exception) {
                        // Last-resort WEB_REMIX fallback if all standard clients failed (e.g. music.youtube.com-only tracks)
                        if ("WEB_REMIX" in failedClients || "WEB_REMIX" in disabledStreamClients) throw standardErr
                        runCatching {
                            bundle().extractor.extract(
                                videoId = videoId,
                                hints = standardHints.copy(playbackClientOverrideId = "WEB_REMIX"),
                                excludedClients = failedClients + disabledStreamClients,
                                audioQuality = audioQuality.toInnerTubeX(connectivityManager),
                                clientPlaybackNonce = generateClientPlaybackNonce(),
                            )
                        }.getOrNull() ?: throw standardErr
                    }
            }

            check(stream.sabrBootstrap == null) { "SABR is not supported by this playback engine" }
            Result.success(stream.toPlaybackData())
        } catch (error: CancellationException) {
            throw error
        } catch (error: StreamResolveException) {
            val cause = error.cause
            Result.failure(
                if (error.reason == StreamResolveException.Reason.NETWORK && cause != null) {
                    cause
                } else {
                    error
                },
            )
        } catch (error: Exception) {
            Result.failure(error)
        }

    fun markStreamClientFailed(
        videoId: String,
        clientName: String,
        nowMs: Long = System.currentTimeMillis(),
    ) {
        streamClientFailures.compute(videoId) { _, failures ->
            FailedStreamClients(failures?.clientNames.orEmpty() + clientName, nowMs)
        }
    }

    fun clearStreamClientFailures() {
        streamClientFailures.clear()
    }

    suspend fun refreshAfterStreamRejection(): Boolean = bundle().cipherService.refreshAfterStreamRejection()

    fun failedStreamClients(
        videoId: String,
        nowMs: Long = System.currentTimeMillis(),
    ): Set<String> {
        val failures = streamClientFailures[videoId] ?: return emptySet()
        if ((nowMs - failures.failedAtMs) !in 0 until STREAM_CLIENT_FAILURE_TTL_MS) {
            streamClientFailures.remove(videoId, failures)
            return emptySet()
        }
        return failures.clientNames
    }

    private suspend fun bundle(): ExtractionBundle {
        val currentGeneration = 0L // Hardcode logic generation since we don't hot-reload proxies in this hybrid mode
        currentBundle?.let { return it }
        return bundleMutex.withLock {
            currentBundle?.let { return@withLock it }
            try {
                currentBundle?.cipherService?.dispose()
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                logger.log(
                    com.vivimusic.tubex.InnerTubeLogEvent(
                        level = InnerTubeLogLevel.WARN,
                        tag = TAG,
                        message = "old cipher disposal failed",
                        details = mapOf("exceptionType" to (error::class.simpleName ?: "unknown")),
                    ),
                )
            }

            val remoteStore = RemotePlayerConfigStore(httpClient, configRepository, logger)
            val cipherService = YouTubeCipherService(httpClient, remoteStore, logger)
            val extractor =
                InnerTubeExtractor(
                    configParser =
                        YtConfigParserImpl(
                            httpClient,
                            innerTubeX,
                            remoteStore,
                            logger,
                        ),
                    cipherService = cipherService,
                    innerTube = innerTubeX,
                    tokenProvider = tokenProvider,
                    logger = logger,
                )
            ExtractionBundle(currentGeneration, cipherService, extractor).also { currentBundle = it }
        }
    }

    private val configRepository: PlayerConfigRepository by lazy {
        AndroidPlayerConfigRepository(requireNotNull(applicationContext) { "InnerTubeXPlayer is not initialized" })
    }

    private val poTokenGenerator: PoTokenGenerator by lazy {
        PoTokenGenerator(requireNotNull(applicationContext) { "InnerTubeXPlayer is not initialized" })
    }

    private val tokenProvider =
        object : TokenProvider {
            override val capabilities =
                TokenProviderCapabilities(
                    providers = setOf(PoTokenProviderKind.WEB_BOTGUARD),
                    usesWebView = true,
                )

            override suspend fun getPoToken(
                videoId: String,
                visitorData: String,
                cookie: String?,
            ): PoTokenResult? {
                val effectiveVisitorData = visitorData.ifBlank {
                    innerTubeX.visitorData ?: com.music.innertube.YouTube.visitorData.orEmpty()
                }
                return poTokenGenerator.getWebClientPoToken(videoId, effectiveVisitorData)?.let { token ->
                    PoTokenResult(
                        playerRequestToken = token.playerRequestPoToken,
                        streamingDataToken = token.streamingDataPoToken,
                        visitorData = effectiveVisitorData,
                    )
                }
            }

            override suspend fun prewarm(cookie: String?) {
                val visitorData = innerTubeX.visitorData ?: com.music.innertube.YouTube.visitorData
                if (!visitorData.isNullOrBlank()) {
                    poTokenGenerator.getWebClientPoToken(POTOKEN_WARMUP_VIDEO_ID, visitorData)
                }
            }

            override suspend fun close() {
                poTokenGenerator.close()
            }
        }

    private val logger =
        InnerTubeLogger { event ->
            val details = event.details.entries.joinToString(prefix = " [", postfix = "]") { "${it.key}=${it.value}" }
            val message = event.message + details.takeUnless { event.details.isEmpty() }.orEmpty()
            when (event.level) {
                InnerTubeLogLevel.DEBUG -> Timber.tag(event.tag).d(message)
                InnerTubeLogLevel.INFO -> Timber.tag(event.tag).i(message)
                InnerTubeLogLevel.WARN -> Timber.tag(event.tag).w(message)
                InnerTubeLogLevel.ERROR -> Timber.tag(event.tag).e(message)
            }
        }

    class PlaybackData(
        val audioConfig: PlayerResponse.PlayerConfig.AudioConfig?,
        val videoDetails: PlayerResponse.VideoDetails?,
        val playbackTracking: PlayerResponse.PlaybackTracking?,
        val format: PlayerResponse.StreamingData.Format,
        val streamUrl: String,
        val streamExpiresInSeconds: Int,
        val streamClient: String,
        val streamHeaders: Map<String, String>,
        val requireBoundedRange: Boolean,
        val rangeChunkSizeBytes: Long,
        val useRangeChunks: Boolean,
        val isSaavnStream: Boolean = false,
    )

    private data class ExtractionBundle(
        val transportGeneration: Long,
        val cipherService: YouTubeCipherService,
        val extractor: InnerTubeExtractor,
    )

    private class AndroidPlayerConfigRepository(context: Context) : PlayerConfigRepository {
        override val enabled: Boolean = false
        override val sourceUrl: String = ""
        override val defaultSourceUrl: String = ""
        override var cachedJson: String = ""
        override var cachedAtMs: Long = 0L
        override var cachedSourceUrl: String = ""
        override var cachedEtag: String = ""
    }

    private fun AudioQuality.toInnerTubeX(connectivityManager: ConnectivityManager): InnerTubeXAudioQuality =
        when (this) {
            AudioQuality.HIGH -> InnerTubeXAudioQuality.HIGH
            AudioQuality.LOW -> InnerTubeXAudioQuality.LOW
            AudioQuality.AUTO -> {
                val adaptive = applicationContext?.let {
                    kotlinx.coroutines.runBlocking { it.dataStore.get(AdaptiveNetworkStreamingKey, true) }
                } == true
                if (adaptive) NetworkStreamingProfile.current(connectivityManager).autoQuality else InnerTubeXAudioQuality.AUTO
            }
        }


    private fun ExtractedStream.toPlaybackData(): PlaybackData {
        val metadata = mediaMetadata
        val tracking = playbackTracking
        val fullMimeType =
            if (codecs.isNullOrBlank()) {
                mimeType.orEmpty()
            } else {
                "${mimeType.orEmpty()}; codecs=\"$codecs\""
            }
        return PlaybackData(
            audioConfig =
                if (loudnessDb != null || perceptualLoudnessDb != null) {
                    PlayerResponse.PlayerConfig.AudioConfig(loudnessDb, perceptualLoudnessDb)
                } else {
                    null
                },
            videoDetails =
                metadata?.let {
                    PlayerResponse.VideoDetails(
                        videoId = videoId,
                        title = it.title,
                        author = it.author,
                        channelId = it.channelId.orEmpty(),
                        lengthSeconds = it.durationSeconds?.toString().orEmpty(),
                        musicVideoType = it.musicVideoType,
                        viewCount = it.viewCount,
                        thumbnail = com.music.innertube.models.Thumbnails(
                            it.thumbnails.map { thumbnail ->
                                Thumbnail(thumbnail.url, thumbnail.width, thumbnail.height)
                            },
                        )
                    )
                },
            playbackTracking =
                tracking?.let {
                    PlayerResponse.PlaybackTracking(
                        videostatsPlaybackUrl =
                            it.playbackUrl?.let(PlayerResponse.PlaybackTracking::VideostatsPlaybackUrl),
                        videostatsWatchtimeUrl =
                            it.watchtimeUrl?.let(PlayerResponse.PlaybackTracking::VideostatsWatchtimeUrl),
                        atrUrl = null,
                    )
                },
            format =
                PlayerResponse.StreamingData.Format(
                    itag = itag,
                    url = audioUrl,
                    mimeType = fullMimeType,
                    bitrate = bitrate ?: 0,
                    width = null,
                    height = null,
                    contentLength = contentLengthBytes,
                    quality = "",
                    fps = null,
                    qualityLabel = null,
                    averageBitrate = bitrate,
                    audioQuality = null,
                    approxDurationMs = metadata?.durationSeconds?.times(1000)?.toString(),
                    audioSampleRate = sampleRate,
                    audioChannels = null,
                    loudnessDb = loudnessDb,
                    lastModified = null,
                    signatureCipher = null,
                    cipher = null,
                    audioTrack = null,
                ),
            streamUrl = audioUrl,
            streamExpiresInSeconds =
                expiresAt
                    ?.let { ((it.toEpochMilliseconds() - Clock.System.now().toEpochMilliseconds()) / 1000L).toInt() }
                    ?.coerceAtLeast(1)
                    ?: DEFAULT_STREAM_TTL_SECONDS,
            streamClient = clientName,
            streamHeaders = headers,
            requireBoundedRange = this.requireBoundedRange,
            rangeChunkSizeBytes = this.rangeChunkSizeBytes,
            useRangeChunks = this.useRangeChunks,
        )
    }
}
