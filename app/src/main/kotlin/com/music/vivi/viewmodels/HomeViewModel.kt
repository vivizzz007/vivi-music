/**
 * vivimusic Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.music.vivi.viewmodels

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.music.innertube.YouTube
import com.music.innertube.models.AlbumItem
import com.music.innertube.models.Artist
import com.music.innertube.models.ArtistItem
import com.music.innertube.models.PlaylistItem
import com.music.innertube.models.SongItem
import kotlinx.coroutines.flow.combine
import com.music.innertube.models.WatchEndpoint
import com.music.innertube.models.BrowseEndpoint
import com.music.innertube.models.YTItem
import com.music.innertube.models.filterExplicit
import com.music.innertube.models.filterVideoSongs
import com.music.innertube.models.filterYoutubeShorts
import com.music.innertube.pages.ExplorePage
import com.music.innertube.pages.HomePage
import com.music.innertube.utils.completed
import com.music.vivi.constants.HideExplicitKey
import com.music.vivi.constants.HideVideoSongsKey
import com.music.vivi.constants.HideYoutubeShortsKey
import com.music.vivi.constants.InnerTubeCookieKey
import com.music.vivi.constants.QuickPicks
import com.music.vivi.constants.QuickPicksKey
import com.music.vivi.constants.ShowWrappedCardKey
import com.music.vivi.constants.WrappedSeenKey
import com.music.vivi.db.MusicDatabase
import com.music.vivi.db.entities.Album
import com.music.vivi.db.entities.LocalItem
import com.music.vivi.db.entities.Song
import com.music.vivi.db.entities.SpeedDialItem
import com.music.vivi.extensions.filterVideoSongs
import com.music.vivi.extensions.toEnum
import com.music.vivi.models.SimilarRecommendation
import com.music.vivi.ui.screens.wrapped.WrappedAudioService
import com.music.vivi.ui.screens.wrapped.WrappedManager
import com.music.vivi.utils.SyncUtils
import com.music.vivi.utils.dataStore
import com.music.vivi.utils.get
import com.music.vivi.utils.reportException
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject
import kotlin.random.Random
import com.music.vivi.github.news.network.AnnouncementRepository
import com.music.vivi.models.toMediaMetadata

data class DailyDiscoverItem(
    val seed: Song,
    val recommendation: YTItem,
    val relatedEndpoint: BrowseEndpoint?
)

data class CommunityPlaylistItem(
    val playlist: PlaylistItem,
    val songs: List<SongItem>
)

private const val QUICK_PICKS_MIN_LOCAL = 8

// A single forgotten favourite used to block every fallback, so the section showed one song.
internal fun needsQuickPicksTopUp(size: Int): Boolean = size < QUICK_PICKS_MIN_LOCAL

internal fun <T> mergeQuickPicks(current: List<T>, extra: List<T>, key: (T) -> Any): List<T> =
    (current + extra).distinctBy(key).take(20)

internal enum class ChipToggleAction { RESTORE, LOAD }

// Tapping the active chip, or the one still loading, always returns to the general feed; only other chips load.
internal fun <T> chipToggleAction(chip: T?, selected: T?, pending: T?): ChipToggleAction =
    if (chip == null || chip == selected || chip == pending) ChipToggleAction.RESTORE else ChipToggleAction.LOAD
@HiltViewModel
class HomeViewModel @Inject constructor(
    @ApplicationContext val context: Context,
    val database: MusicDatabase,
    val syncUtils: SyncUtils,
    val wrappedManager: WrappedManager,
    private val wrappedAudioService: WrappedAudioService,
    val announcementRepository: AnnouncementRepository,
) : ViewModel() {
    val isRefreshing = MutableStateFlow(false)
    val isLoading = MutableStateFlow(false)
    val isRandomizing = MutableStateFlow(false)
    val announcement = announcementRepository.currentAnnouncement

    private val quickPicksEnum = context.dataStore.data.map {
        it[QuickPicksKey].toEnum(QuickPicks.QUICK_PICKS)
    }.distinctUntilChanged()

    val quickPicks = MutableStateFlow<List<Song>?>(null)
    val dailyDiscover = MutableStateFlow<List<DailyDiscoverItem>?>(null)
    val forgottenFavorites = MutableStateFlow<List<Song>?>(null)
    val keepListening = MutableStateFlow<List<LocalItem>?>(null)
    val similarRecommendations = MutableStateFlow<List<SimilarRecommendation>?>(null)
    val accountPlaylists = MutableStateFlow<List<PlaylistItem>?>(null)
    val homePage = MutableStateFlow<HomePage?>(null)
    val explorePage = MutableStateFlow<ExplorePage?>(null)
    val communityPlaylists = MutableStateFlow<List<PlaylistItem>?>(null)
    val coversAndRemixes = MutableStateFlow<HomePage.Section?>(null)
    val selectedChip = MutableStateFlow<HomePage.Chip?>(null)
    private val previousHomePage = MutableStateFlow<HomePage?>(null)
    private var pendingChip: HomePage.Chip? = null

    val allLocalItems = MutableStateFlow<List<LocalItem>>(emptyList())
    val allYtItems = MutableStateFlow<List<YTItem>>(emptyList())

    val speedDialItems: StateFlow<List<YTItem>> =
        combine(
            database.speedDialDao.getAll(),
            keepListening,
            quickPicks
        ) { pinned, keepListening, quick ->
            val pinnedItems = pinned.map { it.toYTItem() }
            val filled = pinnedItems.toMutableList()
            val targetSize = 27

            if (filled.size < targetSize) {
                // Keep Listening (History/Heavy Rotation)
                keepListening?.let { k ->
                    val needed = targetSize - filled.size
                    val available = k.filter { item ->
                        filled.none { p -> p.id == item.id }
                    }.mapNotNull { item ->
                        when (item) {
                            is Song -> SongItem(
                                id = item.id,
                                title = item.title,
                                artists = item.artists.map { Artist(name = it.name, id = it.id) },
                                thumbnail = item.thumbnailUrl ?: "",
                                explicit = false
                            )
                            is Album -> AlbumItem(
                                browseId = item.id,
                                playlistId = item.album.playlistId ?: "",
                                title = item.title,
                                artists = item.artists.map { Artist(name = it.name, id = it.id) },
                                year = item.album.year,
                                thumbnail = item.thumbnailUrl ?: ""
                            )
                            is com.music.vivi.db.entities.Artist -> ArtistItem(
                                id = item.id,
                                title = item.title,
                                thumbnail = item.thumbnailUrl,
                                shuffleEndpoint = null,
                                radioEndpoint = null
                            )
                            else -> null
                        }
                    }
                    filled.addAll(available.take(needed))
                }
            }

            if (filled.size < targetSize) {
                // Quick Picks
                quick?.let { q ->
                    val needed = targetSize - filled.size
                    val available = q.filter { song ->
                        filled.none { p -> p.id == song.id }
                    }.map { song ->
                        SongItem(
                            id = song.id,
                            title = song.title,
                            artists = song.artists.map { Artist(name = it.name, id = it.id) },
                            thumbnail = song.thumbnailUrl ?: "",
                            explicit = false
                        )
                    }
                    filled.addAll(available.take(needed))
                }
            }

            filled.take(targetSize)
        }.stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    val pinnedSpeedDialItems: StateFlow<List<SpeedDialItem>> =
        database.speedDialDao.getAll()
            .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    suspend fun getRandomItem(): YTItem? {
        try {
            isRandomizing.value = true
            // Visual feedback for the animation
            kotlinx.coroutines.delay(1000)

            val userSongs = mutableListOf<YTItem>()
            val otherSources = mutableListOf<YTItem>()

            quickPicks.value?.let { songs ->
                userSongs.addAll(songs.map { song ->
                    SongItem(
                        id = song.id,
                        title = song.title,
                        artists = song.artists.map { Artist(name = it.name, id = it.id) },
                        thumbnail = song.thumbnailUrl ?: "",
                        explicit = false
                    )
                })
            }

            keepListening.value?.let { items ->
                items.forEach { item ->
                    when (item) {
                        is Song -> userSongs.add(SongItem(
                            id = item.id,
                            title = item.title,
                            artists = item.artists.map { Artist(name = it.name, id = it.id) },
                            thumbnail = item.thumbnailUrl ?: "",
                            explicit = false
                        ))
                        is Album -> otherSources.add(AlbumItem(
                            browseId = item.id,
                            playlistId = item.album.playlistId ?: "",
                            title = item.title,
                            artists = item.artists.map { Artist(name = it.name, id = it.id) },
                            year = item.album.year,
                            thumbnail = item.thumbnailUrl ?: ""
                        ))
                        is com.music.vivi.db.entities.Artist -> otherSources.add(ArtistItem(
                            id = item.id,
                            title = item.title,
                            thumbnail = item.thumbnailUrl,
                            shuffleEndpoint = null,
                            radioEndpoint = null
                        ))
                        else -> {}
                    }
                }
            }

            otherSources.addAll(allYtItems.value)

            // Probability: 80% User Songs, 20% Other Sources
            val item = if (userSongs.isNotEmpty() && (otherSources.isEmpty() || Random.nextFloat() < 0.8f)) {
                userSongs.distinctBy { it.id }.shuffled().firstOrNull()
            } else {
                otherSources.distinctBy { it.id }.shuffled().firstOrNull()
            } ?: userSongs.firstOrNull() ?: otherSources.firstOrNull()

            return item
        } finally {
            isRandomizing.value = false
        }
    }

    val accountName = MutableStateFlow("Guest")
    val accountImageUrl = MutableStateFlow<String?>(null)

    val showWrappedCard: StateFlow<Boolean> = context.dataStore.data.map { prefs ->
        val showWrappedPref = prefs[ShowWrappedCardKey] ?: false
        val seen = prefs[WrappedSeenKey] ?: false
        val isBeforeDate = LocalDate.now().isBefore(LocalDate.of(2026, 2, 1))

        isBeforeDate && (!seen || showWrappedPref)
    }.stateIn(viewModelScope, SharingStarted.Lazily, false)

    val wrappedSeen: StateFlow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[WrappedSeenKey] ?: false
    }.stateIn(viewModelScope, SharingStarted.Lazily, false)

    fun togglePin(item: YTItem) {
        viewModelScope.launch(Dispatchers.IO) {
            val speedDialItem = SpeedDialItem.fromYTItem(item)
            val isPinned = database.speedDialDao.isPinned(speedDialItem.id).first()
            if (isPinned) {
                database.speedDialDao.delete(speedDialItem.id)
            } else {
                database.speedDialDao.insert(speedDialItem)
            }
        }
    }

    fun markWrappedAsSeen() {
        viewModelScope.launch(Dispatchers.IO) {
            context.dataStore.edit {
                it[WrappedSeenKey] = true
            }
        }
    }
    // Track last processed cookie to avoid unnecessary updates
    private var lastProcessedCookie: String? = null
    // Track if we're currently processing account data
    private var isProcessingAccountData = false

    private suspend fun getDailyDiscover() {
        android.util.Log.d("DailyDiscover", "getDailyDiscover started")
        val hideVideoSongs = context.dataStore.get(HideVideoSongsKey, false)
        val likedSongs = database.likedSongsByCreateDateAsc().first()
        
        var seeds = likedSongs.shuffled().distinctBy { it.id }.take(5)
        android.util.Log.d("DailyDiscover", "Liked seeds count: ${seeds.size}")
        
        if (seeds.isEmpty()) {
            // First fallback: Recent listening history
            seeds = database.events().first().map { it.song }.shuffled().distinctBy { it.id }.take(5)
            android.util.Log.d("DailyDiscover", "History seeds count: ${seeds.size}")
        }

        if (seeds.isEmpty()) {
            // Final fallback: Use backend to request generic top songs to seed a discovery mix for new users
            val fallbackSeeds = mutableListOf<Song>()
            android.util.Log.d("DailyDiscover", "Requesting top songs from backend as fallback seeds")
            com.music.innertube.YouTube.searchSummary("top songs").onSuccess { result ->
                val songs = result.summaries.flatMap { it.items }.filterIsInstance<com.music.innertube.models.SongItem>()
                android.util.Log.d("DailyDiscover", "Backend search returned ${songs.size} SongItems")
                songs.filter { !hideVideoSongs || !it.isVideoSong }.shuffled().take(5).forEach { song ->
                    fallbackSeeds.add(
                        Song(
                            song = com.music.vivi.db.entities.SongEntity(
                                id = song.id,
                                title = song.title,
                                duration = -1,
                                thumbnailUrl = song.thumbnail
                            ),
                            artists = song.artists.map { com.music.vivi.db.entities.ArtistEntity(id = it.id ?: "", name = it.name) }
                        )
                    )
                }
            }.onFailure {
                android.util.Log.e("DailyDiscover", "Backend search failed", it)
            }
            seeds = fallbackSeeds
            android.util.Log.d("DailyDiscover", "Final fallback seeds count: ${seeds.size}")
        }

        if (seeds.isEmpty()) {
            android.util.Log.e("DailyDiscover", "All seed sources empty, aborting")
            return // Last resort fail safe
        }

        // Use a synchronized list to collect results safely from concurrent coroutines
        val items = java.util.Collections.synchronizedList(mutableListOf<DailyDiscoverItem>())

        kotlinx.coroutines.coroutineScope {
            seeds.map { seed ->
                launch(Dispatchers.IO) {
                    val nextResult = com.music.innertube.YouTube.next(com.music.innertube.models.WatchEndpoint(videoId = seed.id)).getOrNull()
                    if (nextResult != null && nextResult.items.isNotEmpty()) {
                        val recommendations = nextResult.items
                            .filter { item ->
                                if (hideVideoSongs && item.isVideoSong) return@filter false
                                if (item.explicit) return@filter false
                                true
                            }
                            .shuffled()

                        // Simple check to avoid immediate duplicate of seed
                        val recommendation = recommendations.firstOrNull { rec ->
                            rec.id != seed.id
                        }

                        if (recommendation != null) {
                            items.add(
                                DailyDiscoverItem(
                                    seed = seed,
                                    recommendation = recommendation,
                                    relatedEndpoint = nextResult.relatedEndpoint
                                )
                            )
                        }
                    } else {
                        android.util.Log.d("DailyDiscover", "No next endpoint or items for seed ${seed.id}")
                    }
                }
            }.forEach { it.join() }
        }

        val finalizedItems = items.toList().distinctBy { it.recommendation.id }.shuffled()
        android.util.Log.d("DailyDiscover", "Finalized dailyDiscover items size: ${finalizedItems.size}")
        dailyDiscover.value = finalizedItems
    }

    /**
     * Phase 1 quick picks: purely local DB, zero network calls.
     * Publishes immediately so the UI always has something to show on launch.
     */
    private suspend fun getQuickPicksLocal() {
        val t0 = System.currentTimeMillis()
        android.util.Log.d("QP_TIMING", "[Phase1] getQuickPicksLocal() START")

        val hideVideoSongs = context.dataStore.get(HideVideoSongsKey, false)
        android.util.Log.d("QP_TIMING", "[Phase1] prefs read in ${System.currentTimeMillis() - t0}ms")

        when (quickPicksEnum.first()) {
            QuickPicks.QUICK_PICKS -> {
                val tRelated = System.currentTimeMillis()
                val relatedSongs = database.quickPicks().first().filterVideoSongs(hideVideoSongs)
                android.util.Log.d("QP_TIMING", "[Phase1] quickPicks DB query: ${System.currentTimeMillis() - tRelated}ms | count=${relatedSongs.size}")

                val tForgotten = System.currentTimeMillis()
                val forgotten = database.forgottenFavorites().first().filterVideoSongs(hideVideoSongs).take(8)
                android.util.Log.d("QP_TIMING", "[Phase1] forgottenFavorites DB query: ${System.currentTimeMillis() - tForgotten}ms | count=${forgotten.size}")

                // Only local sources — no network calls here
                var combined = (relatedSongs + forgotten)
                    .distinctBy { it.id }
                    .shuffled()
                    .take(20)

                // ── Fallback Tier 1: liked songs ──────────────────────────────────────
                // quickPicks uses related_song_map which is empty until songs are played
                // via the related pipeline. Fall back to liked songs for new/fresh users.
                if (needsQuickPicksTopUp(combined.size)) {
                    val tLiked = System.currentTimeMillis()
                    val likedSongs = database.likedSongsByCreateDateAsc().first()
                        .filterVideoSongs(hideVideoSongs).shuffled().take(20)
                    android.util.Log.d("QP_TIMING", "[Phase1][FALLBACK-1] liked songs: ${System.currentTimeMillis() - tLiked}ms | count=${likedSongs.size}")
                    combined = mergeQuickPicks(combined, likedSongs) { it.id }
                }

                // ── Fallback Tier 2: most-played songs (any time window) ───────────────
                // If the user still has too few picks, top up from play history.
                if (needsQuickPicksTopUp(combined.size)) {
                    val tPlayed = System.currentTimeMillis()
                    val fromTimeStamp = System.currentTimeMillis() - 86400000L * 365 // past year
                    val mostPlayed = database.mostPlayedSongs(fromTimeStamp, limit = 20).first()
                        .filterVideoSongs(hideVideoSongs).shuffled().take(20)
                    android.util.Log.d("QP_TIMING", "[Phase1][FALLBACK-2] mostPlayed songs: ${System.currentTimeMillis() - tPlayed}ms | count=${mostPlayed.size}")
                    combined = mergeQuickPicks(combined, mostPlayed) { it.id }
                }

                // ── Fallback Tier 3: any song in library ─────────────────────────────
                // Last resort — at minimum show something from the library.
                if (needsQuickPicksTopUp(combined.size)) {
                    val tLib = System.currentTimeMillis()
                    val librarySongs = database.songsByCreateDateAsc().first()
                        .filterVideoSongs(hideVideoSongs).shuffled().take(20)
                    android.util.Log.d("QP_TIMING", "[Phase1][FALLBACK-3] library songs: ${System.currentTimeMillis() - tLib}ms | count=${librarySongs.size}")
                    combined = mergeQuickPicks(combined, librarySongs) { it.id }
                }

                android.util.Log.d("QP_TIMING", "[Phase1] final source for combined: ${combined.size} songs")

                quickPicks.value = combined.ifEmpty { relatedSongs.shuffled().take(20) }
                android.util.Log.d("QP_TIMING", "[Phase1] quickPicks.value SET with ${quickPicks.value?.size} items — total elapsed ${System.currentTimeMillis() - t0}ms")
            }
            QuickPicks.LAST_LISTEN -> {
                val tEvent = System.currentTimeMillis()
                val song = database.events().first().firstOrNull()?.song
                android.util.Log.d("QP_TIMING", "[Phase1][LAST_LISTEN] events query: ${System.currentTimeMillis() - tEvent}ms | recentSong=${song?.id}")

                if (song != null && database.hasRelatedSongs(song.id)) {
                    val tRelated = System.currentTimeMillis()
                    quickPicks.value = database.getRelatedSongs(song.id).first().filterVideoSongs(hideVideoSongs).shuffled().take(20)
                    android.util.Log.d("QP_TIMING", "[Phase1][LAST_LISTEN] relatedSongs query: ${System.currentTimeMillis() - tRelated}ms | count=${quickPicks.value?.size}")
                } else {
                    android.util.Log.w("QP_TIMING", "[Phase1][LAST_LISTEN] no related songs found for song=${song?.id} — quickPicks stays null")
                }
            }
        }
        android.util.Log.d("QP_TIMING", "[Phase1] getQuickPicksLocal() END — total ${System.currentTimeMillis() - t0}ms")
    }

    /**
     * Phase 2 quick picks enrichment: fetches YouTube-similar songs and merges
     * them into the already-displayed local quick picks list, silently in background.
     */
    private suspend fun enrichQuickPicksFromNetwork() {
        val t0 = System.currentTimeMillis()
        android.util.Log.d("QP_TIMING", "[Phase2] enrichQuickPicksFromNetwork() START — quickPicks already has ${quickPicks.value?.size} items")

        val hideVideoSongs = context.dataStore.get(HideVideoSongsKey, false)
        if (quickPicksEnum.first() != QuickPicks.QUICK_PICKS) {
            android.util.Log.d("QP_TIMING", "[Phase2] skipped — mode is not QUICK_PICKS")
            return
        }

        val recentSong = database.events().first().firstOrNull()?.song
        if (recentSong == null) {
            android.util.Log.w("QP_TIMING", "[Phase2] no recent song in events — skipping network enrichment")
            return
        }
        android.util.Log.d("QP_TIMING", "[Phase2] seed song=${recentSong.id} (${recentSong.title})")

        val tNext = System.currentTimeMillis()
        val ytSimilarSongs = mutableListOf<Song>()
        val endpoint = YouTube.next(WatchEndpoint(videoId = recentSong.id)).getOrNull()?.relatedEndpoint
        android.util.Log.d("QP_TIMING", "[Phase2] YouTube.next() took ${System.currentTimeMillis() - tNext}ms | endpoint=${endpoint?.browseId}")

        if (endpoint == null) {
            android.util.Log.w("QP_TIMING", "[Phase2] no relatedEndpoint returned — skipping")
            return
        }

        val tRelated = System.currentTimeMillis()
        YouTube.related(endpoint).onSuccess { page ->
            android.util.Log.d("QP_TIMING", "[Phase2] YouTube.related() took ${System.currentTimeMillis() - tRelated}ms | page.songs=${page.songs.size}")
            page.songs.take(10).forEach { ytSong ->
                val localSong = database.song(ytSong.id).first() ?: run {
                    database.insert(ytSong.toMediaMetadata())
                    database.song(ytSong.id).first()
                }
                if (localSong != null && (!hideVideoSongs || !localSong.song.isVideo)) {
                    ytSimilarSongs.add(localSong)
                }
            }
        }.onFailure {
            android.util.Log.e("QP_TIMING", "[Phase2] YouTube.related() FAILED after ${System.currentTimeMillis() - tRelated}ms", it)
        }

        if (ytSimilarSongs.isNotEmpty()) {
            // Merge enriched network songs into the already-visible local list
            val existing = quickPicks.value.orEmpty()
            quickPicks.value = (existing + ytSimilarSongs)
                .distinctBy { it.id }
                .shuffled()
                .take(20)
            android.util.Log.d("QP_TIMING", "[Phase2] quickPicks enriched → ${quickPicks.value?.size} items total")
        } else {
            android.util.Log.w("QP_TIMING", "[Phase2] no new local matches from YT results — quickPicks unchanged")
        }
        android.util.Log.d("QP_TIMING", "[Phase2] enrichQuickPicksFromNetwork() END — total ${System.currentTimeMillis() - t0}ms")
    }

    private suspend fun getCommunityPlaylists() {
        val fromTimeStamp = System.currentTimeMillis() - 86400000L * 7 * 4
        var artistSeeds = database.mostPlayedArtists(fromTimeStamp, limit = 10).first()
            .filter { it.artist.isYouTubeArtist }
            .map { it.artist.name }
        if (artistSeeds.isEmpty()) {
            artistSeeds = database.artistsByCreateDateAsc().first().take(5).map { it.artist.name }
        }

        var songSeeds = database.mostPlayedSongs(fromTimeStamp, limit = 5).first()
        if (songSeeds.isEmpty()) {
            songSeeds = database.likedSongsByCreateDateAsc().first().take(5)
        }

        val candidatePlaylists = java.util.Collections.synchronizedList(mutableListOf<PlaylistItem>())

        val queries = mutableListOf<String>()
        if (artistSeeds.isNotEmpty()) {
            queries.addAll(artistSeeds.shuffled().take(3).map { "$it playlist" })
        }
        if (songSeeds.isNotEmpty()) {
            queries.addAll(songSeeds.shuffled().take(2).map { it.title })
        }

        kotlinx.coroutines.coroutineScope {
            queries.map { query ->
                launch(Dispatchers.IO) {
                    YouTube.search(query, YouTube.SearchFilter.FILTER_COMMUNITY_PLAYLIST).onSuccess { result ->
                        result.items.filterIsInstance<PlaylistItem>().forEach { playlist ->
                            if (playlist.author?.name != "YouTube Music" &&
                                playlist.author?.name != "YouTube" &&
                                playlist.author?.name != "Playlist" &&
                                !playlist.id.startsWith("RD") &&
                                !playlist.id.startsWith("OLAK")
                            ) {
                                candidatePlaylists.add(playlist)
                            }
                        }
                    }
                }
            }

            songSeeds.shuffled().take(2).map { seed ->
                launch(Dispatchers.IO) {
                    val endpoint = YouTube.next(WatchEndpoint(videoId = seed.id)).getOrNull()?.relatedEndpoint
                    if (endpoint != null) {
                        YouTube.related(endpoint).onSuccess { page ->
                            page.playlists.forEach { playlist ->
                                if (playlist.author?.name != "YouTube Music" &&
                                    playlist.author?.name != "YouTube" &&
                                    playlist.author?.name != "Playlist" &&
                                    !playlist.id.startsWith("RD") &&
                                    !playlist.id.startsWith("OLAK")
                                ) {
                                    candidatePlaylists.add(playlist)
                                }
                            }
                        }
                    }
                }
            }
        }

        if (candidatePlaylists.size < 20) {
            val fallbackQueries = listOf("top playlist", "hits playlist", "best music playlist", "chill playlist").shuffled()
            for (fallbackQuery in fallbackQueries) {
                if (candidatePlaylists.size >= 25) break
                YouTube.search(fallbackQuery, YouTube.SearchFilter.FILTER_COMMUNITY_PLAYLIST).onSuccess { result ->
                    result.items.filterIsInstance<PlaylistItem>().forEach { playlist ->
                        if (playlist.author?.name != "YouTube Music" &&
                            playlist.author?.name != "YouTube" &&
                            playlist.author?.name != "Playlist" &&
                            !playlist.id.startsWith("RD") &&
                            !playlist.id.startsWith("OLAK")
                        ) {
                            candidatePlaylists.add(playlist)
                        }
                    }
                }
            }
        }

        if (candidatePlaylists.isEmpty()) {
            YouTube.searchSummary("top playlists").getOrNull()?.let { result ->
                candidatePlaylists.addAll(
                    result.summaries.flatMap { it.items }.filterIsInstance<PlaylistItem>()
                        .filter { it.author?.name != "YouTube Music" && it.author?.name != "YouTube" && it.author?.name != "Playlist" && !it.id.startsWith("RD") && !it.id.startsWith("OLAK") }
                )
            }
        }

        communityPlaylists.value = candidatePlaylists.distinctBy { it.id }.shuffled().take(25)
    }

    /**
     * Phase 1: Reads all local DB data and immediately drops the loading indicator.
     * Guarantees the UI shows real content before any network call is made.
     */
    private suspend fun loadLocalDataPhase() {
        val t0 = System.currentTimeMillis()
        android.util.Log.d("QP_TIMING", "[Phase1] loadLocalDataPhase() START")

        val hideVideoSongs = context.dataStore.get(HideVideoSongsKey, false)

        // DB-only — no network, publishes quickPicks instantly
        getQuickPicksLocal()
        android.util.Log.d("QP_TIMING", "[Phase1] getQuickPicksLocal() returned at ${System.currentTimeMillis() - t0}ms — quickPicks=${quickPicks.value?.size} items")

        val tForgotten = System.currentTimeMillis()
        forgottenFavorites.value = database.forgottenFavorites().first()
            .filterVideoSongs(hideVideoSongs).shuffled().take(20)
        android.util.Log.d("QP_TIMING", "[Phase1] forgottenFavorites loaded in ${System.currentTimeMillis() - tForgotten}ms")

        val fromTimeStamp = System.currentTimeMillis() - 86400000L * 7 * 2
        val tKeep = System.currentTimeMillis()
        val keepListeningSongs = database.mostPlayedSongs(fromTimeStamp, limit = 15, offset = 5).first()
            .filterVideoSongs(hideVideoSongs).shuffled().take(10)
        val keepListeningAlbums = database.mostPlayedAlbums(fromTimeStamp, limit = 8, offset = 2).first()
            .filter { it.album.thumbnailUrl != null }.shuffled().take(5)
        val keepListeningArtists = database.mostPlayedArtists(fromTimeStamp).first()
            .filter { it.artist.isYouTubeArtist && it.artist.thumbnailUrl != null }.shuffled().take(5)
        keepListening.value = (keepListeningSongs + keepListeningAlbums + keepListeningArtists).shuffled()
        android.util.Log.d("QP_TIMING", "[Phase1] keepListening loaded in ${System.currentTimeMillis() - tKeep}ms")

        allLocalItems.value = (quickPicks.value.orEmpty() + forgottenFavorites.value.orEmpty() + keepListening.value.orEmpty())
            .filter { it is Song || it is Album }

        android.util.Log.d("QP_TIMING", "[Phase1] loadLocalDataPhase() END — total ${System.currentTimeMillis() - t0}ms — quickPicks is ${if (quickPicks.value.isNullOrEmpty()) "EMPTY ⚠️" else "OK (${quickPicks.value?.size} items) ✓"}")
    }

    /**
     * Fetches all three recommendation sources (artists, songs, albums) concurrently
     * using async/awaitAll, replacing the previous sequential mapNotNull chains.
     */
    private suspend fun loadSimilarRecommendations() {
        val hideExplicit = context.dataStore.get(HideExplicitKey, false)
        val hideVideoSongs = context.dataStore.get(HideVideoSongsKey, false)
        val fromTimeStamp = System.currentTimeMillis() - 86400000L * 7 * 2

        coroutineScope {
            val artistDeferreds = database.mostPlayedArtists(fromTimeStamp, limit = 15).first()
                .filter { it.artist.isYouTubeArtist }
                .shuffled().take(4)
                .map { artist ->
                    async(Dispatchers.IO) {
                        val items = mutableListOf<YTItem>()
                        YouTube.artist(artist.id).onSuccess { page ->
                            page.sections.takeLast(3).forEach { section -> items += section.items }
                        }
                        SimilarRecommendation(
                            title = artist,
                            items = items
                                .distinctBy { item -> item.id }
                                .filterExplicit(hideExplicit)
                                .filterVideoSongs(hideVideoSongs)
                                .shuffled()
                                .take(12)
                                .ifEmpty { return@async null }
                        )
                    }
                }

            val songDeferreds = database.mostPlayedSongs(fromTimeStamp, limit = 15).first()
                .filter { it.album != null }
                .shuffled().take(3)
                .map { song ->
                    async(Dispatchers.IO) {
                        val endpoint = YouTube.next(WatchEndpoint(videoId = song.id)).getOrNull()?.relatedEndpoint
                            ?: return@async null
                        val page = YouTube.related(endpoint).getOrNull() ?: return@async null
                        SimilarRecommendation(
                            title = song,
                            items = (page.songs.shuffled().take(10) +
                                    page.albums.shuffled().take(5) +
                                    page.artists.shuffled().take(3) +
                                    page.playlists.shuffled().take(3))
                                .distinctBy { it.id }
                                .filterExplicit(hideExplicit)
                                .filterVideoSongs(hideVideoSongs)
                                .shuffled()
                                .ifEmpty { return@async null }
                        )
                    }
                }

            val albumDeferreds = database.mostPlayedAlbums(fromTimeStamp, limit = 10).first()
                .filter { it.album.thumbnailUrl != null }
                .shuffled().take(2)
                .map { album ->
                    async(Dispatchers.IO) {
                        val items = mutableListOf<YTItem>()
                        YouTube.album(album.id).onSuccess { page ->
                            page.otherVersions.let { items += it }
                        }
                        album.artists.firstOrNull()?.id?.let { artistId ->
                            YouTube.artist(artistId).onSuccess { page ->
                                page.sections.lastOrNull()?.items?.let { items += it }
                            }
                        }
                        SimilarRecommendation(
                            title = album,
                            items = items
                                .distinctBy { it.id }
                                .filterExplicit(hideExplicit)
                                .filterVideoSongs(hideVideoSongs)
                                .shuffled()
                                .take(10)
                                .ifEmpty { return@async null }
                        )
                    }
                }

            val results = (artistDeferreds + songDeferreds + albumDeferreds).awaitAll()
            similarRecommendations.value = results.filterNotNull().shuffled()
        }
    }

    /**
     * Phase 2: Fires all network sections concurrently.
     * Because isLoading is already false, each section streams into the UI
     * as its data arrives — no spinner blocking the user.
     */
    private suspend fun loadNetworkDataPhase() {
        val hideExplicit = context.dataStore.get(HideExplicitKey, false)
        val hideVideoSongs = context.dataStore.get(HideVideoSongsKey, false)
        val hideYoutubeShorts = context.dataStore.get(HideYoutubeShortsKey, false)

        coroutineScope {
            // Enrich Quick Picks with network-similar songs in background
            // (local picks are already visible from Phase 1)
            launch(Dispatchers.IO) { enrichQuickPicksFromNetwork() }
            launch(Dispatchers.IO) { getDailyDiscover() }
            launch(Dispatchers.IO) { getCommunityPlaylists() }
            launch(Dispatchers.IO) { loadSimilarRecommendations() }
            launch(Dispatchers.IO) {
                YouTube.home().onSuccess { initialPage ->
                    val initialCnrSection = initialPage.sections.find { it.title.contains("cover", true) && it.title.contains("remix", true) }
                    if (initialCnrSection != null) {
                        val filteredItems = initialCnrSection.items
                            .filterExplicit(hideExplicit)
                            .filterYoutubeShorts(hideYoutubeShorts)
                        if (filteredItems.isNotEmpty()) {
                            coversAndRemixes.value = initialCnrSection.copy(items = filteredItems)
                        }
                    } else {
                        // Force fetch backend if not returned in initial home page natively
                        launch(Dispatchers.IO) { loadFallbackCoversAndRemixes() }
                    }

                    // Set initial home structure so UI resolves instantly
                    homePage.value = initialPage.copy(
                        sections = initialPage.sections.mapNotNull { section ->
                            if (section == initialCnrSection) return@mapNotNull null
                            val filteredItems = section.items
                                .filterExplicit(hideExplicit)
                                .filterVideoSongs(hideVideoSongs)
                                .filterYoutubeShorts(hideYoutubeShorts)
                            if (filteredItems.isEmpty()) null else section.copy(items = filteredItems)
                        }
                    )
                    
                    // Asynchronously fetch continuations if "Quick picks" is missing 
                    // This way it won't block the rest of the home sections from rendering!
                    launch(Dispatchers.IO) {
                        var hasQuickPicks = initialPage.sections.any {
                            it.title.equals("Quick picks", ignoreCase = true) ||
                            it.label?.contains("START RADIO", ignoreCase = true) == true ||
                            (it.items.isNotEmpty() && it.items.all { item -> item is SongItem } && it.label != null)
                        }
                        var currentContinuation = initialPage.continuation
                        var fetchCount = 0
                        
                        while (currentContinuation != null && fetchCount < 2) {
                            val nextSectionsResponse = YouTube.home(currentContinuation).getOrNull() ?: break
                            
                            val nextCnrSection = nextSectionsResponse.sections.find { it.title.contains("cover", true) && it.title.contains("remix", true) }
                            if (nextCnrSection != null && coversAndRemixes.value == null) {
                                val filteredItems = nextCnrSection.items.filterExplicit(hideExplicit).filterYoutubeShorts(hideYoutubeShorts)
                                if (filteredItems.isNotEmpty()) coversAndRemixes.value = nextCnrSection.copy(items = filteredItems)
                            }

                            homePage.value = nextSectionsResponse.copy(
                                chips = homePage.value?.chips,
                                sections = (homePage.value?.sections.orEmpty() + nextSectionsResponse.sections).mapNotNull { section ->
                                    if (section == nextCnrSection) return@mapNotNull null
                                    val filteredItems = section.items.filterExplicit(hideExplicit).filterVideoSongs(hideVideoSongs).filterYoutubeShorts(hideYoutubeShorts)
                                    if (filteredItems.isEmpty()) null else section.copy(items = filteredItems)
                                }
                            )
                            
                            hasQuickPicks = nextSectionsResponse.sections.any {
                                it.title.equals("Quick picks", ignoreCase = true) ||
                                it.label?.contains("START RADIO", ignoreCase = true) == true ||
                                (it.items.isNotEmpty() && it.items.all { item -> item is SongItem } && it.label != null)
                            }
                            currentContinuation = nextSectionsResponse.continuation
                            fetchCount++
                        }
                    }
                }.onFailure { reportException(it) }
            }
            launch(Dispatchers.IO) {
                YouTube.explore().onSuccess { page ->
                    explorePage.value = page.copy(
                        newReleaseAlbums = page.newReleaseAlbums.filterExplicit(hideExplicit)
                    )
                }.onFailure { reportException(it) }
            }
            if (YouTube.cookie != null) {
                launch(Dispatchers.IO) { loadAccountPlaylists() }
            }
        }

        // Update combined YT items once all network data has settled
        allYtItems.value = similarRecommendations.value?.flatMap { it.items }.orEmpty() +
                homePage.value?.sections?.flatMap { it.items }.orEmpty()
    }

    private suspend fun load() {
        val t0 = System.currentTimeMillis()
        android.util.Log.d("QP_TIMING", "========================================")
        android.util.Log.d("QP_TIMING", "load() START — isLoading=true")

        isLoading.value = true

        // Phase 1: Local DB only — UI renders immediately after this
        loadLocalDataPhase()
        isLoading.value = false
        android.util.Log.d("QP_TIMING", "load() Phase1 complete at ${System.currentTimeMillis() - t0}ms — isLoading=false — quickPicks=${quickPicks.value?.size} items")
        android.util.Log.d("QP_TIMING", ">>> UI should now show Quick Picks at this point <<<")

        // Phase 2: All network sections in parallel — streams in progressively
        loadNetworkDataPhase()
        android.util.Log.d("QP_TIMING", "load() Phase2 complete at ${System.currentTimeMillis() - t0}ms — total load done")
        android.util.Log.d("QP_TIMING", "========================================")
    }

    private val _isLoadingMore = MutableStateFlow(false)
    private suspend fun loadFallbackCoversAndRemixes() {
        YouTube.searchSummary("music covers and remixes").onSuccess { result ->
            val songs = result.summaries.find { it.title == "Songs" }?.items?.filterIsInstance<SongItem>().orEmpty()
            val videos = result.summaries.find { it.title == "Videos" }?.items?.filterIsInstance<SongItem>().orEmpty()
            
            // Aggressively strip out Podcasts which YT Search often incorrectly mixes in
            val combined = (songs + videos)
                .filter { !it.musicVideoType.toString().contains("PODCAST", ignoreCase = true) }
                .filter { (it.duration ?: 0) < 600 } // Exclude anything longer than 10 minutes
                .distinctBy { it.id }
                .shuffled()
            
            if (combined.isNotEmpty()) {
                coversAndRemixes.value = HomePage.Section(
                    title = "Covers and remixes",
                    label = null,
                    thumbnail = null,
                    endpoint = null,
                    items = combined.take(20) // max 20 covers like other standard shelves
                )
            }
        }.onFailure { reportException(it) }
    }

    fun loadMoreYouTubeItems(continuation: String?) {
        if (continuation == null || _isLoadingMore.value) return
        val hideExplicit = context.dataStore.get(HideExplicitKey, false)
        val hideVideoSongs = context.dataStore.get(HideVideoSongsKey, false)
        val hideYoutubeShorts = context.dataStore.get(HideYoutubeShortsKey, false)

        viewModelScope.launch(Dispatchers.IO) {
            _isLoadingMore.value = true
            val nextSections = YouTube.home(continuation).getOrNull() ?: run {
                _isLoadingMore.value = false
                return@launch
            }

            val cnrSection = nextSections.sections.find { it.title.contains("cover", true) && it.title.contains("remix", true) }
            if (cnrSection != null && coversAndRemixes.value == null) {
                val filteredItems = cnrSection.items
                    .filterExplicit(hideExplicit)
                    .filterYoutubeShorts(hideYoutubeShorts)
                if (filteredItems.isNotEmpty()) {
                    coversAndRemixes.value = cnrSection.copy(items = filteredItems)
                }
            }

            homePage.value = nextSections.copy(
                chips = homePage.value?.chips,
                sections = (homePage.value?.sections.orEmpty() + nextSections.sections).mapNotNull { section ->
                    if (section == cnrSection) return@mapNotNull null
                    val filteredItems = section.items.filterExplicit(hideExplicit).filterVideoSongs(hideVideoSongs).filterYoutubeShorts(hideYoutubeShorts)
                    if (filteredItems.isEmpty()) null else section.copy(items = filteredItems)
                }
            )
            _isLoadingMore.value = false
        }
    }

    fun toggleChip(chip: HomePage.Chip?) {
        if (chipToggleAction(chip, selectedChip.value, pendingChip) == ChipToggleAction.RESTORE) {
            pendingChip = null
            val restored = previousHomePage.value
            previousHomePage.value = null
            selectedChip.value = null
            if (restored != null) homePage.value = restored else refresh()
            return
        }

        if (selectedChip.value == null) {
            previousHomePage.value = homePage.value
        }
        pendingChip = chip

        viewModelScope.launch(Dispatchers.IO) {
            val hideExplicit = context.dataStore.get(HideExplicitKey, false)
            val hideVideoSongs = context.dataStore.get(HideVideoSongsKey, false)
            val hideYoutubeShorts = context.dataStore.get(HideYoutubeShortsKey, false)
            val nextSections = YouTube.home(params = chip?.endpoint?.params).getOrNull()
            if (pendingChip != chip) return@launch
            if (nextSections == null) {
                pendingChip = null
                return@launch
            }

            homePage.value = nextSections.copy(
                chips = homePage.value?.chips,
                sections = nextSections.sections.map { section ->
                    section.copy(items = section.items.filterExplicit(hideExplicit).filterVideoSongs(hideVideoSongs).filterYoutubeShorts(hideYoutubeShorts))
                }
            )
            selectedChip.value = chip
            pendingChip = null
        }
    }

    private suspend fun loadAccountPlaylists() {
        val hideYoutubeShorts = context.dataStore.get(HideYoutubeShortsKey, false)
        YouTube.library("FEmusic_liked_playlists").completed().onSuccess {
            accountPlaylists.value = it.items.filterIsInstance<PlaylistItem>()
                .filterNot { it.id == "SE" }
                .filterYoutubeShorts(hideYoutubeShorts)
        }.onFailure {
            reportException(it)
        }
    }

    fun refresh() {
        if (isRefreshing.value) return
        viewModelScope.launch(Dispatchers.IO) {
            try {
                isRefreshing.value = true
                load()
            } finally {
                isRefreshing.value = false
            }
        }
        // Run sync when user manually refreshes
        viewModelScope.launch(Dispatchers.IO) {
            syncUtils.tryAutoSync()
        }
        viewModelScope.launch(Dispatchers.IO) {
            announcementRepository.refreshAnnouncement(context, force = true)
        }
    }

    fun dismissAnnouncement(id: String) {
        viewModelScope.launch(Dispatchers.IO) {
            announcementRepository.dismissAnnouncement(context, id)
        }
    }

    init {
        viewModelScope.launch(Dispatchers.IO) {
            announcementRepository.refreshAnnouncement(context)
        }

        viewModelScope.launch(Dispatchers.IO) {
            android.util.Log.d("QP_TIMING", "init: ViewModel created — waiting for cookie")
            val cookie = context.dataStore.data.map { it[InnerTubeCookieKey] }.firstOrNull()
            if (!cookie.isNullOrEmpty()) {
                YouTube.cookie = cookie
            }
            val tInit = System.currentTimeMillis()
            load()
            android.util.Log.d("QP_TIMING", "init: load() fully completed in ${System.currentTimeMillis() - tInit}ms")
        }

        // Dynamically update Quick Picks whenever a new listening event is recorded
        viewModelScope.launch(Dispatchers.IO) {
            database.events()
                .drop(1)
                .mapNotNull { it.firstOrNull()?.event?.id }
                .distinctUntilChanged()
                .collect {
                    loadLocalDataPhase()
                    enrichQuickPicksFromNetwork()
                }
        }

        // Dynamically update Quick Picks if the user switches Quick Picks preference
        viewModelScope.launch(Dispatchers.IO) {
            quickPicksEnum
                .drop(1)
                .collect {
                    loadLocalDataPhase()
                    enrichQuickPicksFromNetwork()
                }
        }

        // Run sync in separate coroutine with cooldown to avoid blocking UI
        viewModelScope.launch(Dispatchers.IO) {
            syncUtils.tryAutoSync()
        }

        // Prepare wrapped data in background
        viewModelScope.launch(Dispatchers.IO) {
            showWrappedCard.collect { shouldShow ->
                if (shouldShow && !wrappedManager.state.value.isDataReady) {
                    try {
                        wrappedManager.prepare()
                        val state = wrappedManager.state.first { it.isDataReady }
                        val trackMap = state.trackMap
                        if (trackMap.isNotEmpty()) {
                            val firstTrackId = trackMap.entries.first().value
                            wrappedAudioService.prepareTrack(firstTrackId)
                        }
                    } catch (e: Exception) {
                        reportException(e)
                    }
                }
            }
        }

        // Listen for cookie changes and reload account data
        viewModelScope.launch(Dispatchers.IO) {
            context.dataStore.data
                .map { it[InnerTubeCookieKey] }
                .collect { cookie ->
                    // Avoid processing if already processing
                    if (isProcessingAccountData) return@collect

                    // Always process cookie changes, even if same value (for logout/login scenarios)
                    lastProcessedCookie = cookie
                    isProcessingAccountData = true

                    try {
                        if (cookie != null && cookie.isNotEmpty()) {

                            // Update YouTube.cookie manually to ensure it's set
                            YouTube.cookie = cookie

                            // Fetch new account data
                            YouTube.accountInfo().onSuccess { info ->
                                accountName.value = info.name
                                accountImageUrl.value = info.thumbnailUrl
                            }.onFailure {
                                reportException(it)
                            }
                        } else {
                            accountName.value = "Guest"
                            accountImageUrl.value = null
                            accountPlaylists.value = null
                        }
                    } finally {
                        isProcessingAccountData = false
                    }
                }
        }

        // Listen for HideYoutubeShorts preference changes and reload account playlists instantly
        viewModelScope.launch(Dispatchers.IO) {
            context.dataStore.data
                .map { it[HideYoutubeShortsKey] ?: false }
                .distinctUntilChanged()
                .collect {
                    if (YouTube.cookie != null && accountPlaylists.value != null) {
                        loadAccountPlaylists()
                    }
                }
        }
    }

    override fun onCleared() {
        super.onCleared()
        wrappedAudioService.release()
    }
}
