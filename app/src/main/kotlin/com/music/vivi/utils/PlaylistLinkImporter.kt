/**
 * vivimusic Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.music.vivi.utils

import android.net.Uri
import com.music.innertube.YouTube
import com.music.innertube.models.SongItem
import com.music.innertube.utils.completed
import com.music.vivi.db.MusicDatabase
import com.music.vivi.db.entities.ArtistEntity
import com.music.vivi.db.entities.Playlist
import com.music.vivi.db.entities.PlaylistEntity
import com.music.vivi.db.entities.Song
import com.music.vivi.db.entities.SongEntity
import com.music.vivi.models.toMediaMetadata
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDateTime

// Imports public playlists from YouTube Music, Spotify, and Apple Music URLs without login.
object PlaylistLinkImporter {
    data class ImportedPlaylistPreview(
        val title: String,
        val thumbnailUrl: String?,
        val songs: ArrayList<Song>,
        val songItems: List<SongItem>? = null,
    )

    private val client = OkHttpClient()

    // Resolves a playlist URL into a preview (title, cover URL, and track list) without writing to the database.
    suspend fun fetchFromUrl(rawUrl: String): Result<ImportedPlaylistPreview> =
        withContext(Dispatchers.IO) {
            runCatching {
                val trimmed = rawUrl.trim()
                val normalized = if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) {
                    trimmed
                } else {
                    "https://$trimmed"
                }
                val uri = Uri.parse(normalized)
                val host = uri.host.orEmpty().lowercase()

                when {
                    host.contains("youtube.com") || host.contains("youtu.be") -> fetchYouTube(uri)
                    host.contains("spotify.com") -> fetchSpotify(uri)
                    host.contains("music.apple.com") -> fetchAppleMusic(normalized)
                    else -> throw IllegalArgumentException("Unsupported link")
                }
            }
        }

    // Inserts a new local playlist and adds all preview tracks in order while reporting 0-100% progress.
    suspend fun importPreview(
        database: MusicDatabase,
        preview: ImportedPlaylistPreview,
        onProgress: (Int) -> Unit,
    ): String = withContext(Dispatchers.IO) {
        val now = LocalDateTime.now()
        val playlistEntity = PlaylistEntity(
            name = preview.title,
            thumbnailUrl = preview.thumbnailUrl,
            createdAt = now,
            lastUpdateTime = now,
            bookmarkedAt = now,
            isEditable = true,
        )
        database.query {
            insert(playlistEntity)
        }
        val playlist = Playlist(
            playlist = playlistEntity,
            songCount = 0,
            songThumbnails = emptyList()
        )
        var addedCount = 0
        val directItems = preview.songItems
        if (directItems != null) {
            val total = directItems.size.coerceAtLeast(1)
            directItems.forEachIndexed { index, item ->
                try {
                    database.insert(item.toMediaMetadata())
                    database.addSongToPlaylist(playlist.copy(songCount = addedCount), listOf(item.id))
                    addedCount++
                } catch (e: Exception) {
                    reportException(e)
                }
                onProgress((((index + 1) * 100) / total).coerceIn(0, 100))
            }
        } else {
            val total = preview.songs.size.coerceAtLeast(1)
            preview.songs.forEachIndexed { index, song ->
                val artistsStr = song.artists.joinToString(" ") { it.name }
                val query = "${song.song.title} - $artistsStr"
                YouTube.search(query, YouTube.SearchFilter.FILTER_SONG)
                    .onSuccess { result ->
                        val firstSong = result.items.firstOrNull() as? SongItem
                        if (firstSong != null) {
                            try {
                                database.insert(firstSong.toMediaMetadata())
                                database.addSongToPlaylist(playlist.copy(songCount = addedCount), listOf(firstSong.id))
                                addedCount++
                            } catch (e: Exception) {
                                reportException(e)
                            }
                        }
                    }
                    .onFailure { reportException(it) }
                onProgress((((index + 1) * 100) / total).coerceIn(0, 100))
            }
        }
        playlistEntity.id
    }

    private suspend fun fetchYouTube(uri: Uri): ImportedPlaylistPreview {
        val listId = uri.getQueryParameter("list")?.takeIf { it.isNotBlank() }
            ?: throw IllegalArgumentException("Missing playlist ID")
        val playlistPage = YouTube.playlist(listId).completed().getOrThrow()
        val songs = ArrayList(
            playlistPage.songs.map { item ->
                Song(
                    song = SongEntity(id = item.id, title = item.title),
                    artists = item.artists.map { ArtistEntity(id = it.id ?: "", name = it.name) }
                )
            }
        )
        if (songs.isEmpty()) throw IllegalStateException("Playlist is empty")
        return ImportedPlaylistPreview(
            title = playlistPage.playlist.title,
            thumbnailUrl = playlistPage.playlist.thumbnail,
            songs = songs,
            songItems = playlistPage.songs
        )
    }

    private fun fetchSpotify(uri: Uri): ImportedPlaylistPreview {
        val segments = uri.pathSegments
        val playlistIdx = segments.indexOf("playlist")
        val playlistId = if (playlistIdx >= 0) {
            segments.getOrNull(playlistIdx + 1)?.takeIf { it.isNotBlank() }
        } else null
        if (playlistId == null) throw IllegalArgumentException("Invalid Spotify playlist link")

        val html = fetchHtml("https://open.spotify.com/embed/playlist/$playlistId")
        val match = Regex(
            """<script[^>]*id="__NEXT_DATA__"[^>]*>(.*?)</script>""",
            RegexOption.DOT_MATCHES_ALL
        ).find(html) ?: throw IllegalStateException("Unable to read Spotify playlist")

        val entity = JSONObject(match.groupValues[1])
            .getJSONObject("props")
            .getJSONObject("pageProps")
            .getJSONObject("state")
            .getJSONObject("data")
            .getJSONObject("entity")

        val title = entity.optString("name")
            .ifBlank { entity.optString("title") }
            .ifBlank { "Spotify Playlist" }
        val thumbnailUrl = entity.optJSONObject("visualIdentity")
            ?.optJSONArray("image")
            ?.optJSONObject(0)
            ?.optString("url")
            ?.takeIf { it.isNotBlank() }
            ?: entity.optJSONObject("coverArt")
                ?.optJSONArray("sources")
                ?.optJSONObject(0)
                ?.optString("url")
                ?.takeIf { it.isNotBlank() }

        val trackList = entity.optJSONArray("trackList")
            ?: throw IllegalStateException("Playlist is empty or private")
        val songs = ArrayList<Song>(trackList.length())
        for (i in 0 until trackList.length()) {
            val track = trackList.getJSONObject(i)
            val trackTitle = track.optString("title").trim()
            if (trackTitle.isEmpty()) continue
            val subtitle = track.optString("subtitle").replace('\u00a0', ' ')
            songs.add(
                Song(
                    song = SongEntity(id = "", title = trackTitle),
                    artists = parseArtists(subtitle)
                )
            )
        }
        if (songs.isEmpty()) throw IllegalStateException("Playlist is empty or private")
        return ImportedPlaylistPreview(title = title, thumbnailUrl = thumbnailUrl, songs = songs)
    }

    private fun fetchAppleMusic(url: String): ImportedPlaylistPreview {
        val html = fetchHtml(url)
        var title = ""
        var thumbnailUrl: String? = null
        val songs = ArrayList<Song>()

        val ldMatches = Regex(
            """<script[^>]*type="application/ld\+json"[^>]*>(.*?)</script>""",
            RegexOption.DOT_MATCHES_ALL
        ).findAll(html)

        for (m in ldMatches) {
            val json = runCatching { JSONObject(m.groupValues[1].trim()) }.getOrNull() ?: continue
            val tracks = json.optJSONArray("track") ?: continue
            title = json.optString("name").ifBlank { title }
            val ldImage = when (val img = json.opt("image")) {
                is String -> img
                is JSONObject -> img.optString("url").ifBlank { img.optString("contentUrl") }
                is JSONArray -> when (val first = img.opt(0)) {
                    is String -> first
                    is JSONObject -> first.optString("url").ifBlank { first.optString("contentUrl") }
                    else -> ""
                }
                else -> ""
            }.takeIf { it.startsWith("http") }
            thumbnailUrl = ldImage ?: thumbnailUrl
            for (i in 0 until tracks.length()) {
                val t = tracks.optJSONObject(i) ?: continue
                val trackTitle = t.optString("name").trim()
                if (trackTitle.isEmpty()) continue
                val artistName = when (val byArtist = t.opt("byArtist")) {
                    is JSONObject -> byArtist.optString("name").trim()
                    is JSONArray -> (0 until byArtist.length())
                        .mapNotNull { idx -> byArtist.optJSONObject(idx)?.optString("name")?.trim() }
                        .filter { it.isNotEmpty() }
                        .joinToString(", ")
                    else -> ""
                }
                songs.add(
                    Song(
                        song = SongEntity(id = "", title = trackTitle),
                        artists = parseArtists(artistName)
                    )
                )
            }
            if (songs.isNotEmpty()) break
        }

        if (songs.isEmpty()) {
            val serverMatch = Regex(
                """<script[^>]*id="serialized-server-data"[^>]*>(.*?)</script>""",
                RegexOption.DOT_MATCHES_ALL
            ).find(html)
            if (serverMatch != null) {
                val root = runCatching { JSONArray(serverMatch.groupValues[1].trim()) }.getOrNull()
                scanAppleServerData(root, songs)
            }
        }

        if (title.isBlank()) {
            title = Regex("""<meta[^>]*property="og:title"[^>]*content="([^"]+)"""")
                .find(html)?.groupValues?.getOrNull(1)?.trim()
                ?.ifBlank { "Apple Music Playlist" }
                ?: "Apple Music Playlist"
        }
        if (thumbnailUrl.isNullOrBlank()) {
            val artworkMatch = Regex(
                """"artwork"\s*:\s*\{[^}]*"url"\s*:\s*"(https://[^"]*mzstatic\.com/image/thumb/[^"]+)""""
            ).find(html)?.groupValues?.getOrNull(1)
            thumbnailUrl = artworkMatch
                ?.replace("{w}", "500")
                ?.replace("{h}", "500")
                ?.replace("{f}", "jpg")
                ?.replace("{c}", "bb")
                ?: (Regex("""<meta[^>]*property="og:image"[^>]*content="([^"]+)"""")
                    .find(html)?.groupValues?.getOrNull(1)
                    ?: Regex("""<meta[^>]*content="([^"]+)"[^>]*property="og:image"""")
                        .find(html)?.groupValues?.getOrNull(1))
                    ?.trim()
                    ?.takeIf { it.startsWith("http") }
        }
        if (songs.isEmpty()) throw IllegalStateException("Playlist is empty or unsupported Apple Music page")
        return ImportedPlaylistPreview(title = title, thumbnailUrl = thumbnailUrl, songs = songs)
    }

    private fun scanAppleServerData(node: Any?, out: MutableList<Song>) {
        when (node) {
            is JSONObject -> {
                if (node.has("title") && node.has("artistName")) {
                    val t = node.optString("title").trim()
                    val a = node.optString("artistName").trim()
                    if (t.isNotEmpty() && a.isNotEmpty()) {
                        out.add(
                            Song(
                                song = SongEntity(id = "", title = t),
                                artists = parseArtists(a)
                            )
                        )
                    }
                }
                val keys = node.keys()
                while (keys.hasNext()) {
                    scanAppleServerData(node.opt(keys.next()), out)
                }
            }
            is JSONArray -> {
                for (i in 0 until node.length()) {
                    scanAppleServerData(node.opt(i), out)
                }
            }
        }
    }

    private fun fetchHtml(url: String): String {
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36")
            .build()
        return client.newCall(request).execute().use { resp ->
            if (!resp.isSuccessful) error("HTTP ${resp.code}")
            resp.body?.string().orEmpty()
        }
    }

    private fun parseArtists(raw: String): List<ArtistEntity> =
        raw.split(",")
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .map { ArtistEntity(id = "", name = it) }
}

