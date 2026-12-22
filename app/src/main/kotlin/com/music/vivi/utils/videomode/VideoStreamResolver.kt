/**
 * vivimusic Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.music.vivi.utils.videomode

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import com.music.innertube.YouTube
import com.music.innertube.models.SongItem
import com.music.vivi.models.MediaMetadata
import com.vivimusic.tubex.TubeX
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import timber.log.Timber
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.abs

private const val TAG = "VideoScreen"
private const val MAX_VIDEO_HEIGHT = 720
private const val MAX_DURATION_DIFF_SEC = 180
private const val STREAM_CACHE_TTL_MS = 10 * 60 * 1000L

private data class CachedStream(
    val stream: ResolvedVideoStream,
    val cachedAtMs: Long,
)

private val counterpartCache = ConcurrentHashMap<String, String>()
private val streamCache = ConcurrentHashMap<String, CachedStream>()

private val DISQUALIFIED_VARIANTS = listOf(
    "remix", "cover", "karaoke", "instrumental", "slowed", "reverb", "nightcore",
    "mashup", "reaction", "lyric", "lyrics", "lyrical", "status", "whatsapp", "teaser",
    "trailer", "behind the scenes", "tutorial", "parody", "unplugged", "acoustic",
    "lofi", "lo-fi", "8d audio", "jukebox", "full album", "non stop", "nonstop",
    "subtitulado", "sub espanol", "sub español", "traducida", "legendado",
    "commercial", "halftime", "concert", "sped up", "amv", "가사", "자막", "해석",
)

private fun normalizeText(text: String, stripPipeSuffix: Boolean = true): String =
    text.lowercase()
        .replace(Regex("""\([^)]*\)|\[[^\]]*]"""), " ")
        .let { if (stripPipeSuffix) it.replace(Regex("""\|.*$"""), " ") else it }
        .replace(Regex("""[^a-z0-9\s]"""), " ")
        .replace(Regex("""\s+"""), " ")
        .trim()

private fun isDisqualifiedVariant(trackTitle: String, candidateTitle: String): Boolean {
    val trackLower = trackTitle.lowercase()
    val candLower = candidateTitle.lowercase()
    return DISQUALIFIED_VARIANTS.any { variant ->
        candLower.contains(variant) && !trackLower.contains(variant)
    }
}

data class ResolvedVideoStream(
    val url: String,
    val mimeType: String,
    val headers: Map<String, String>,
    val clientName: String,
    val itag: Int,
)

fun resolveAdaptiveVideoMaxHeight(context: Context): Int {
    val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return MAX_VIDEO_HEIGHT
    val network = cm.activeNetwork ?: return 360
    val caps = cm.getNetworkCapabilities(network) ?: return 360
    val isMetered = cm.isActiveNetworkMetered
    val downKbps = caps.linkDownstreamBandwidthKbps

    return when {
        downKbps >= 5_000 -> 720
        !isMetered -> 720
        downKbps >= 2_000 -> 480
        else -> 360
    }.also {
        Timber.tag(TAG).d("Adaptive video maxHeight=${it}p (metered=$isMetered, downKbps=$downKbps)")
    }
}

suspend fun findMusicVideoId(mediaMetadata: MediaMetadata): String? =
    withContext(Dispatchers.IO) {
        counterpartCache[mediaMetadata.id]?.let { cached ->
            Timber.tag(TAG).d("Cache hit videoId=$cached for '${mediaMetadata.title}' (${mediaMetadata.id})")
            return@withContext cached
        }

        // Run official /next counterpart and fallback search in parallel to cut startup latency.
        coroutineScope {
            val counterpartDeferred = async {
                YouTube.musicVideoCounterpart(mediaMetadata.id)
                    .onFailure { Timber.tag(TAG).d(it, "Counterpart lookup failed for ${mediaMetadata.id}") }
                    .getOrNull()
            }
            val searchDeferred = async {
                searchMusicVideoId(mediaMetadata)
            }

            val officialCounterpart = counterpartDeferred.await()
            if (!officialCounterpart.isNullOrBlank()) {
                searchDeferred.cancel()
                counterpartCache[mediaMetadata.id] = officialCounterpart
                Timber.tag(TAG).d("Matched official counterpart videoId=$officialCounterpart for '${mediaMetadata.title}' (${mediaMetadata.id})")
                return@coroutineScope officialCounterpart
            }

            val matched = searchDeferred.await()
            if (!matched.isNullOrBlank()) {
                counterpartCache[mediaMetadata.id] = matched
            }
            matched
        }
    }

private suspend fun searchMusicVideoId(mediaMetadata: MediaMetadata): String? {
    val title = mediaMetadata.title.trim()
    if (title.isBlank()) return null

    val trackArtistIds = mediaMetadata.artists.mapNotNull { it.id }.toSet()
    val trackArtistNames = mediaMetadata.artists
        .map { normalizeText(it.name) }
        .filter { it.isNotBlank() }
        .toSet()
    val artistsQuery = mediaMetadata.artists.take(3).joinToString(" ") { it.name.trim() }
    val query = listOf(title, artistsQuery, "official video").filter { it.isNotBlank() }.joinToString(" ")

    val items = YouTube.search(query, YouTube.SearchFilter.FILTER_VIDEO)
        .onFailure { Timber.tag(TAG).d(it, "Music video search failed for '$query'") }
        .getOrNull()?.items.orEmpty()
        .filterIsInstance<SongItem>()
    if (items.isEmpty()) return null

    val coreTrackTitle = normalizeText(title)
    val trackWords = coreTrackTitle.split(" ").filter { it.length >= 2 }.toSet()
    val targetDuration = mediaMetadata.duration.takeIf { it > 0 }

    val best = items
        .mapIndexedNotNull { index, item ->
            if (item.id == mediaMetadata.id) return@mapIndexedNotNull item to 100
            if (isDisqualifiedVariant(title, item.title)) return@mapIndexedNotNull null

            val itemDuration = item.duration
            if (targetDuration != null && itemDuration != null && abs(itemDuration - targetDuration) > MAX_DURATION_DIFF_SEC) {
                return@mapIndexedNotNull null
            }

            val coreCandidateTitle = normalizeText(item.title)
            val fullCandidateTitle = normalizeText(item.title, stripPipeSuffix = false)
            val titleMatches = coreCandidateTitle == coreTrackTitle ||
                coreCandidateTitle.contains(coreTrackTitle) ||
                (trackWords.isNotEmpty() && trackWords.all { coreCandidateTitle.contains(it) })
            if (!titleMatches) return@mapIndexedNotNull null

            val artistIdMatch = trackArtistIds.isNotEmpty() &&
                item.artists.any { it.id != null && it.id in trackArtistIds }
            val artistNameMatch = trackArtistNames.isNotEmpty() &&
                item.artists.any { normalizeText(it.name) in trackArtistNames }
            val artistInTitle = trackArtistNames.any { it.length >= 3 && fullCandidateTitle.contains(it) }
            if (trackArtistNames.isNotEmpty() && !artistIdMatch && !artistNameMatch && !artistInTitle) {
                return@mapIndexedNotNull null
            }

            var score = 0
            if (coreCandidateTitle == coreTrackTitle) score += 8
            else if (coreCandidateTitle.contains(coreTrackTitle)) score += 4
            else score += 2
            if (artistIdMatch) score += 12
            if (artistNameMatch) score += 8
            if (artistInTitle && !artistIdMatch && !artistNameMatch) score += 2
            if (item.title.contains("official", ignoreCase = true)) score += 4
            if (item.title.contains("video", ignoreCase = true)) score += 2
            if (index < 3) score += (3 - index)
            if (targetDuration != null && itemDuration != null) {
                val diff = abs(itemDuration - targetDuration)
                if (diff <= 5) score += 3 else if (diff <= 20) score += 1
            }
            item to score
        }
        .maxByOrNull { it.second }

    Timber.tag(TAG).d(
        "Matched videoId=${best?.first?.id} ('${best?.first?.title}', score=${best?.second}) for '${mediaMetadata.title}' (${mediaMetadata.id})"
    )
    return best?.first?.id
}

data class CachedVideoLookup(
    val targetVideoId: String,
    val stream: ResolvedVideoStream,
)

/** Synchronous 0ms cache lookup used by MusicService to merge preloaded video before playback starts. */
fun getCachedVideoStream(mediaId: String): CachedVideoLookup? {
    val targetId = counterpartCache[mediaId] ?: mediaId
    val now = System.currentTimeMillis()
    val stream = streamCache.entries
        .firstOrNull { (key, value) -> key.startsWith("${targetId}_") && now - value.cachedAtMs < STREAM_CACHE_TTL_MS }
        ?.value?.stream ?: return null
    return CachedVideoLookup(targetVideoId = targetId, stream = stream)
}

suspend fun resolveVideoStream(
    videoId: String,
    maxHeight: Int = MAX_VIDEO_HEIGHT,
): ResolvedVideoStream? =
    withContext(Dispatchers.IO) {
        val cacheKey = "${videoId}_$maxHeight"
        val now = System.currentTimeMillis()
        streamCache[cacheKey]?.takeIf { now - it.cachedAtMs < STREAM_CACHE_TTL_MS }?.let { cached ->
            Timber.tag(TAG).d("Stream cache hit: $cacheKey")
            return@withContext cached.stream
        }

        TubeX.cookie = YouTube.cookie
        TubeX.visitorData = YouTube.visitorData
        TubeX.gl = YouTube.locale.gl
        TubeX.hl = YouTube.locale.hl
        TubeX.proxy = YouTube.proxy

        val data = TubeX.resolveVideoStream(
            videoId = videoId,
            maxHeight = maxHeight,
        ).onFailure {
            Timber.tag(TAG).w(it, "TubeX resolveVideoStream failed for $videoId")
        }.getOrNull() ?: return@withContext null

        val mimeType = data.format.mimeType.substringBefore(';').trim().ifBlank { "video/mp4" }
        Timber.tag(TAG).i(
            "VIDEO RESOLVED: $videoId | client=${data.streamClient} | itag=${data.format.itag} | ${data.format.height}p | $mimeType"
        )
        ResolvedVideoStream(
            url = data.streamUrl,
            mimeType = mimeType,
            headers = data.streamHeaders,
            clientName = data.streamClient,
            itag = data.format.itag,
        ).also { streamCache[cacheKey] = CachedStream(it, now) }
    }

