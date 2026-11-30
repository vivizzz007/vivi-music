/**
 * vivimusic Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.music.vivi.lyrics

import android.content.Context
import android.util.LruCache

import com.music.vivi.constants.LyricsPrioritizeSyncAccuracyKey
import com.music.vivi.constants.LyricsProviderOrderKey
import com.music.vivi.constants.PreferredLyricsProvider
import com.music.vivi.constants.PreferredLyricsProviderKey
import com.music.vivi.db.entities.LyricsEntity.Companion.LYRICS_NOT_FOUND
import com.music.vivi.extensions.toEnum
import com.music.vivi.models.MediaMetadata
import com.music.vivi.utils.NetworkConnectivityObserver
import com.music.vivi.utils.dataStore
import com.music.vivi.utils.reportException
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeoutOrNull
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class LyricsHelper
@Inject
constructor(
    @ApplicationContext private val context: Context,
    private val networkConnectivity: NetworkConnectivityObserver,
) {
    /**
     * Resolves the ordered list of lyrics providers from the user's saved priority order.
     * Falls back to migrating the legacy [PreferredLyricsProvider] enum if the new order
     * preference has not been written yet, ensuring a smooth upgrade for existing users.
     */
    private suspend fun resolveLyricsProviders(): List<LyricsProvider> {
        val preferences = context.dataStore.data.first()
        val orderString = preferences[LyricsProviderOrderKey].orEmpty()

        if (orderString.isNotBlank()) {
            return LyricsProviderRegistry.getOrderedProviders(orderString)
        }

        // Migration path: place the old preferred provider first in the default order
        val preferredEnum = preferences[PreferredLyricsProviderKey]
            .toEnum(PreferredLyricsProvider.LRC_RED)
        val preferredName = LyricsProviderRegistry.getProviderNameForEnum(preferredEnum)
        val defaultOrder = LyricsProviderRegistry.getDefaultProviderOrder()
        val migratedOrder = listOf(preferredName) + defaultOrder.filter { it != preferredName }
        return migratedOrder.mapNotNull { LyricsProviderRegistry.getProviderByName(it) }
    }



    private val cache = LruCache<String, List<LyricsResult>>(MAX_CACHE_SIZE)
    private val isrcs: MutableMap<String, String> = java.util.Collections.synchronizedMap(
        object : LinkedHashMap<String, String>(100, 0.75f, true) {
            override fun removeEldestEntry(eldest: Map.Entry<String, String>) = size > 100
        }
    )
    private var currentLyricsJob: Job? = null

    private val helperScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val activeFetches = mutableMapOf<String, Deferred<LyricsWithProvider>>()
    private val fetchesMutex = Mutex()

    fun clearCache(mediaId: String) {
        cache.remove(mediaId)
        isrcs.remove(mediaId)
        helperScope.launch {
            fetchesMutex.withLock {
                activeFetches.remove(mediaId)?.cancel()
            }
        }
    }

    fun clearAllCache() {
        cache.evictAll()
        isrcs.clear()
        helperScope.launch {
            fetchesMutex.withLock {
                activeFetches.values.forEach { it.cancel() }
                activeFetches.clear()
            }
        }
    }

    suspend fun getLyrics(mediaMetadata: MediaMetadata): LyricsWithProvider {
        currentLyricsJob?.cancel()

        val cached = cache.get(mediaMetadata.id)?.firstOrNull()
        if (cached != null) {
            return LyricsWithProvider(cached.lyrics, cached.providerName)
        }

        // Check network connectivity before making network requests
        // Use synchronous check as fallback if flow doesn't emit
        val isNetworkAvailable = try {
            networkConnectivity.isCurrentlyConnected()
        } catch (e: Exception) {
            // If network check fails, try to proceed anyway
            true
        }
        
        if (!isNetworkAvailable) {
            // Still proceed but return not found to avoid hanging
            return LyricsWithProvider(LYRICS_NOT_FOUND, "Unknown")
        }

        val cacheKey = mediaMetadata.id
        val deferred = fetchesMutex.withLock {
            activeFetches.getOrPut(cacheKey) {
                helperScope.async {
                    val preferences = context.dataStore.data.first()
                    val prioritizeSync = preferences[LyricsPrioritizeSyncAccuracyKey] ?: true
                    
                    val providers = resolveLyricsProviders()
                    val artistsStr = mediaMetadata.artists.joinToString { it.name }

                    // Resolve ISRC for exact recording match if BiniLyrics is enabled
                    val resolvedIsrc = isrcs[mediaMetadata.id] ?: withTimeoutOrNull(2500L) {
                        if (providers.any { it.name == "BiniLyrics" || it.name == "Bini Lyrics" }) {
                            BiniLyricsProvider.identify(
                                mediaMetadata.title,
                                artistsStr,
                                mediaMetadata.duration,
                                mediaMetadata.album?.title,
                            )
                        } else null
                    }?.also { if (it.isNotBlank()) isrcs[mediaMetadata.id] = it }

                    val channel = kotlinx.coroutines.channels.Channel<Triple<Int, String, String>>(kotlinx.coroutines.channels.Channel.UNLIMITED)
                    
                    // Genius is kept lazy and executed only as a fallback if all synced providers miss
                    val syncedProviders = providers.filter { it.name != "Genius" }
                    val jobs = syncedProviders.mapIndexedNotNull { index, provider ->
                        if (provider.isEnabled(context)) {
                            launch {
                                try {
                                    withTimeoutOrNull(3500L) {
                                        val isrcResult = if (provider.name == "LrcRed" && !resolvedIsrc.isNullOrBlank()) {
                                            LrcRedLyricsProvider.getLyricsByIsrc(resolvedIsrc)
                                        } else null

                                        // If ISRC lookup failed or wasn't attempted, fall back to regular search
                                        val result = if (isrcResult != null && isrcResult.isSuccess) {
                                            isrcResult
                                        } else {
                                            provider.getLyrics(
                                                mediaMetadata.id,
                                                mediaMetadata.title,
                                                artistsStr,
                                                mediaMetadata.duration,
                                                mediaMetadata.album?.title,
                                            )
                                        }
                                        result.onSuccess { lyrics ->
                                            if (lyrics.isNotBlank() && lyrics != LYRICS_NOT_FOUND) {
                                                channel.send(Triple(index, provider.name, lyrics))
                                            }
                                        }.onFailure {
                                            reportException(it)
                                        }
                                    }
                                } catch (e: Exception) {
                                    reportException(e)
                                }
                            }
                        } else null
                    }

                    launch {
                        kotlinx.coroutines.joinAll(*jobs.toTypedArray())
                        channel.close()
                    }

                    var bestLyrics = LYRICS_NOT_FOUND
                    var bestProvider = "Unknown"
                    var bestSyncType = LyricsUtils.SyncType.NONE
                    var bestIndex = Int.MAX_VALUE

                    try {
                        var deadline = System.currentTimeMillis() + 5000L

                        while (System.currentTimeMillis() < deadline) {
                            val remainingTime = (deadline - System.currentTimeMillis()).coerceAtLeast(1L)
                            val item = withTimeoutOrNull(remainingTime) {
                                channel.receiveCatching()
                            } ?: break

                            val triple = item.getOrNull() ?: break
                            val (index, providerName, lyrics) = triple

                            if (!prioritizeSync) {
                                if (index < bestIndex) {
                                    bestLyrics = lyrics
                                    bestProvider = providerName
                                    bestIndex = index
                                    if (index == 0) break
                                    deadline = minOf(deadline, System.currentTimeMillis() + 500L)
                                }
                            } else {
                                val syncType = try {
                                    LyricsUtils.getSyncType(lyrics)
                                } catch (e: Exception) {
                                    reportException(e)
                                    LyricsUtils.SyncType.NONE
                                }

                                if (syncType == LyricsUtils.SyncType.WORD) {
                                    if (bestSyncType != LyricsUtils.SyncType.WORD || index < bestIndex) {
                                        bestLyrics = lyrics
                                        bestProvider = providerName
                                        bestSyncType = syncType
                                        bestIndex = index
                                    }
                                    if (index == 0) break
                                    deadline = minOf(deadline, System.currentTimeMillis() + 400L)
                                } else if (syncType == LyricsUtils.SyncType.LINE) {
                                    val isBetter = bestSyncType == LyricsUtils.SyncType.NONE ||
                                        (bestSyncType == LyricsUtils.SyncType.LINE && index < bestIndex)
                                    if (isBetter) {
                                        bestLyrics = lyrics
                                        bestProvider = providerName
                                        bestSyncType = syncType
                                        bestIndex = index
                                    }
                                    if (bestSyncType == LyricsUtils.SyncType.LINE) {
                                        if (index == 0) {
                                            deadline = minOf(deadline, System.currentTimeMillis() + 500L)
                                        } else {
                                            deadline = minOf(deadline, System.currentTimeMillis() + 2500L)
                                        }
                                    }
                                } else {
                                    if (bestLyrics == LYRICS_NOT_FOUND) {
                                        bestLyrics = lyrics
                                        bestProvider = providerName
                                        bestSyncType = syncType
                                        bestIndex = index
                                        deadline = minOf(deadline, System.currentTimeMillis() + 1200L)
                                    } else if (bestSyncType == LyricsUtils.SyncType.NONE && index < bestIndex) {
                                        bestLyrics = lyrics
                                        bestProvider = providerName
                                        bestIndex = index
                                    }
                                }
                            }
                        }
                    } catch (e: Exception) {
                        reportException(e)
                    } finally {
                        jobs.forEach { it.cancel() }
                        channel.close()
                    }

                    // Lazy fallback: Genius plain text scraper only if all synced providers missed
                    if (bestLyrics == LYRICS_NOT_FOUND) {
                        val genius = providers.firstOrNull { it.name == "Genius" }
                        if (genius != null && genius.isEnabled(context)) {
                            try {
                                withTimeoutOrNull(4000L) {
                                    val result = genius.getLyrics(
                                        mediaMetadata.id,
                                        mediaMetadata.title,
                                        artistsStr,
                                        mediaMetadata.duration,
                                        mediaMetadata.album?.title,
                                    )
                                    result.onSuccess { lyrics ->
                                        if (lyrics.isNotBlank() && lyrics != LYRICS_NOT_FOUND) {
                                            bestLyrics = lyrics
                                            bestProvider = "Genius"
                                        }
                                    }
                                }
                            } catch (e: Exception) {
                                reportException(e)
                            }
                        }
                    }

                    if (bestLyrics != LYRICS_NOT_FOUND) {
                        cache.put(cacheKey, listOf(LyricsResult(bestProvider, bestLyrics)))
                    }
                    LyricsWithProvider(bestLyrics, bestProvider)
                }
            }
        }

        return try {
            val result = deferred.await()
            if (result.lyrics != LYRICS_NOT_FOUND) {
                cache.put(cacheKey, listOf(LyricsResult(result.provider, result.lyrics)))
            }
            result
        } finally {
            fetchesMutex.withLock {
                activeFetches.remove(cacheKey)
            }
        }
    }

    suspend fun getAllLyrics(
        mediaId: String,
        songTitle: String,
        songArtists: String,
        duration: Int,
        album: String? = null,
        callback: (LyricsResult) -> Unit,
    ) {
        currentLyricsJob?.cancel()

        // Independent cache key for getAllLyrics (separate from getLyrics's mediaMetadata.id key)
        val cacheKey = "$songArtists-$songTitle".replace(" ", "")
        cache.get(cacheKey)?.let { results ->
            results.forEach {
                callback(it)
            }
            return
        }

        // Check network connectivity before making network requests
        // Use synchronous check as fallback if flow doesn't emit
        val isNetworkAvailable = try {
            networkConnectivity.isCurrentlyConnected()
        } catch (e: Exception) {
            // If network check fails, try to proceed anyway
            true
        }
        
        if (!isNetworkAvailable) {
            // Still try to proceed in case of false negative
            return
        }

        val allResult = mutableListOf<LyricsResult>()
        val providers = resolveLyricsProviders()
        currentLyricsJob = CoroutineScope(SupervisorJob()).launch {
            providers.forEach { provider ->
                if (provider.isEnabled(context)) {
                    try {
                        provider.getAllLyrics(mediaId, songTitle, songArtists, duration, album) { lyrics ->
                            val result = LyricsResult(provider.name, lyrics)
                            allResult += result
                            callback(result)
                        }
                    } catch (e: Exception) {
                        // Catch network-related exceptions like UnresolvedAddressException
                        reportException(e)
                    }
                }
            }
            cache.put(cacheKey, allResult)
        }

        currentLyricsJob?.join()
    }

    fun cancelCurrentLyricsJob() {
        currentLyricsJob?.cancel()
        currentLyricsJob = null
    }

    companion object {
        private const val MAX_CACHE_SIZE = 50
    }
}

data class LyricsResult(
    val providerName: String,
    val lyrics: String,
)

data class LyricsWithProvider(
    val lyrics: String,
    val provider: String,
)