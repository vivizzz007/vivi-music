/**
 * vivimusic Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.music.vivi.ui.screens.playlist

import android.content.res.Configuration
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ContainedLoadingIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.toMutableStateList
import androidx.compose.runtime.derivedStateOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.fastAny
import androidx.compose.ui.util.fastForEachReversed
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.navigation.NavController
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import com.music.innertube.models.PlaylistItem
import com.music.innertube.models.SongItem
import com.music.innertube.models.ArtistItem
import com.music.innertube.models.AlbumItem
import com.music.innertube.models.WatchEndpoint
import com.music.vivi.LocalDatabase
import com.music.vivi.LocalPlayerAwareWindowInsets
import com.music.vivi.LocalPlayerConnection
import com.music.vivi.R
import com.music.vivi.constants.HideExplicitKey
import com.music.vivi.db.entities.Playlist
import com.music.vivi.db.entities.PlaylistEntity
import com.music.vivi.db.entities.PlaylistSongMap
import com.music.vivi.models.toMediaMetadata
import com.music.vivi.playback.queues.YouTubePlaylistQueue
import com.music.vivi.ui.component.ExpressiveConnectedButtonGroup
import com.music.vivi.ui.component.ExpressiveConnectedButtonItem
import com.music.vivi.ui.component.IconButton
import com.music.vivi.ui.component.LocalMenuState
import com.music.vivi.ui.component.NavigationTitle
import com.music.vivi.ui.component.YouTubeGridItem
import com.music.vivi.ui.component.YouTubeListItem
import com.music.vivi.ui.menu.YouTubeAlbumMenu
import com.music.vivi.ui.menu.YouTubeArtistMenu
import com.music.vivi.ui.menu.YouTubePlaylistMenu
import com.music.vivi.ui.menu.YouTubeSelectionSongMenu
import com.music.vivi.ui.menu.YouTubeSongMenu
import com.music.vivi.ui.utils.backToMain
import com.music.vivi.utils.listItemShape
import com.music.vivi.utils.makeTimeString
import com.music.vivi.utils.rememberPreference
import com.music.vivi.viewmodels.OnlinePlaylistViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

import com.music.vivi.playback.queues.YouTubeQueue
import com.music.vivi.ui.component.ExpandableText
import com.music.vivi.ui.component.OnlineBlur
import com.music.vivi.constants.AppBarHeight
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.systemBars
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun OnlinePlaylistScreen(
    navController: NavController,
    scrollBehavior: TopAppBarScrollBehavior,
    viewModel: OnlinePlaylistViewModel = hiltViewModel(),
) {
    val menuState = LocalMenuState.current
    val database = LocalDatabase.current
    val haptic = LocalHapticFeedback.current
    val playerConnection = LocalPlayerConnection.current ?: return
    val coroutineScope = rememberCoroutineScope()

    val isPlaying by playerConnection.isEffectivelyPlaying.collectAsState()
    val mediaMetadata by playerConnection.mediaMetadata.collectAsState()

    val playlist by viewModel.playlist.collectAsState()
    val songs by viewModel.playlistSongs.collectAsState()
    val dbPlaylist by viewModel.dbPlaylist.collectAsState()
    val relatedItems by viewModel.relatedItems.collectAsState()
    val relatedTitle by viewModel.relatedTitle.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val isLoadingMore by viewModel.isLoadingMore.collectAsState()
    val error by viewModel.error.collectAsState()

    val hideExplicit by rememberPreference(key = HideExplicitKey, defaultValue = false)

    val lazyListState = rememberLazyListState()
    val topBarHazeState = rememberHazeState()
    val isLandscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
    val snackbarHostState = remember { SnackbarHostState() }

    var isSearching by rememberSaveable { mutableStateOf(false) }
    var query by rememberSaveable(stateSaver = TextFieldValue.Saver) { mutableStateOf(TextFieldValue()) }

    val filteredSongs = remember(songs, query) {
        if (query.text.isEmpty()) songs.mapIndexed { i, s -> i to s }
        else songs.mapIndexed { i, s -> i to s }.filter {
            it.second.title.contains(query.text, true) ||
                    it.second.artists.fastAny { a -> a.name.contains(query.text, true) }
        }
    }

    var inSelectMode by rememberSaveable { mutableStateOf(false) }
    val selection = rememberSaveable(
        saver = listSaver<MutableList<String>, String>(
            save = { it.toList() },
            restore = { it.toMutableStateList() }
        )
    ) { mutableStateListOf() }
    val onExitSelectionMode = {
        inSelectMode = false
        selection.clear()
    }

    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(isSearching) { if (isSearching) focusRequester.requestFocus() }

    LaunchedEffect(filteredSongs) {
        selection.fastForEachReversed { songId ->
            if (filteredSongs.find { it.second.id == songId } == null) {
                selection.remove(songId)
            }
        }
    }

    val transparentAppBar by remember {
        derivedStateOf {
            lazyListState.firstVisibleItemIndex == 0 && lazyListState.firstVisibleItemScrollOffset < 150
        }
    }

    if (isSearching) {
        BackHandler {
            isSearching = false
            query = TextFieldValue()
        }
    } else if (inSelectMode) {
        BackHandler(onBack = onExitSelectionMode)
    }

    Box(Modifier.fillMaxSize()) {
        val currentPlaylist = playlist
        if (isLandscape && currentPlaylist != null && songs.isNotEmpty()) {
            val systemBarsInsets = WindowInsets.systemBars.asPaddingValues()
            val playerInsets = LocalPlayerAwareWindowInsets.current.union(WindowInsets.ime).asPaddingValues()
            val topOffset = systemBarsInsets.calculateTopPadding() + AppBarHeight
            val layoutDirection = LocalLayoutDirection.current

            LazyColumn(
                state = lazyListState,
                contentPadding = PaddingValues(
                    top = topOffset,
                    start = playerInsets.calculateLeftPadding(layoutDirection),
                    end = playerInsets.calculateRightPadding(layoutDirection),
                    bottom = playerInsets.calculateBottomPadding(),
                ),
                modifier = Modifier
                    .fillMaxSize()
                    .hazeSource(topBarHazeState),
            ) {
                item(key = "landscape_split") {
                    Row(modifier = Modifier.fillMaxWidth()) {
                        // Left side: artwork + title, author, track count, actions, description
                        Column(
                            modifier = Modifier
                                .weight(0.45f)
                                .padding(
                                    top = 8.dp,
                                    bottom = 16.dp,
                                    start = 16.dp,
                                    end = 12.dp,
                                ),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(0.75f)
                                    .widthIn(max = 200.dp)
                                    .aspectRatio(1f)
                                    .clip(RoundedCornerShape(8.dp)),
                            ) {
                                AsyncImage(
                                    model = ImageRequest.Builder(LocalContext.current).data(currentPlaylist.thumbnail).build(),
                                    contentDescription = null,
                                    modifier = Modifier.fillMaxSize(),
                                    contentScale = ContentScale.Crop,
                                )
                            }

                            Spacer(Modifier.height(14.dp))

                            Text(
                                text = currentPlaylist.title,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.SemiBold,
                                textAlign = TextAlign.Center,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )

                            currentPlaylist.author?.name?.let { authorName ->
                                Spacer(Modifier.height(6.dp))
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center,
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .clickable(enabled = currentPlaylist.author?.id != null) {
                                            currentPlaylist.author?.id?.let { authorId ->
                                                navController.navigate("artist/$authorId")
                                            }
                                        }
                                        .padding(horizontal = 8.dp, vertical = 4.dp),
                                ) {
                                    if (currentPlaylist.authorThumbnail != null) {
                                        AsyncImage(
                                            model = currentPlaylist.authorThumbnail,
                                            contentDescription = null,
                                            modifier = Modifier.size(22.dp).clip(CircleShape),
                                            contentScale = ContentScale.Crop,
                                        )
                                        Spacer(Modifier.width(8.dp))
                                    }
                                    Text(
                                        text = authorName,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.primary,
                                        textAlign = TextAlign.Center,
                                    )
                                }
                            }

                            Spacer(Modifier.height(6.dp))

                            val hasExplicitContent = remember(songs) { songs.any { it.explicit } }
                            val totalDuration = songs.sumOf { it.duration ?: 0 }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                if (hasExplicitContent) {
                                    Icon(
                                        painter = painterResource(R.drawable.explicit),
                                        contentDescription = "Explicit",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(14.dp),
                                    )
                                    Spacer(Modifier.width(4.dp))
                                }
                                Text(
                                    text = buildString {
                                        append(pluralStringResource(R.plurals.n_song, songs.size, songs.size))
                                        if (totalDuration > 0) {
                                            append(" • ")
                                            val hours = totalDuration / 3600
                                            val minutes = (totalDuration % 3600) / 60
                                            append(if (hours > 0) "${hours}h ${minutes}m" else "${minutes}m")
                                        }
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center,
                                )
                            }

                            Spacer(Modifier.height(16.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Surface(
                                    onClick = {
                                        coroutineScope.launch(Dispatchers.IO) {
                                            if (dbPlaylist != null) {
                                                database.withTransaction {
                                                    val dbPl = dbPlaylist!!.playlist
                                                    update(dbPl, currentPlaylist)
                                                    update(dbPl.toggleLike())
                                                }
                                            } else {
                                                database.withTransaction {
                                                    val playlistEntity = PlaylistEntity(
                                                        name = currentPlaylist.title,
                                                        browseId = currentPlaylist.id,
                                                        thumbnailUrl = currentPlaylist.thumbnail,
                                                        isEditable = currentPlaylist.isEditable,
                                                        remoteSongCount = currentPlaylist.songCountText?.let {
                                                            Regex("""\d+""").find(it)?.value?.toIntOrNull()
                                                        },
                                                        playEndpointParams = currentPlaylist.playEndpoint?.params,
                                                        shuffleEndpointParams = currentPlaylist.shuffleEndpoint?.params,
                                                        radioEndpointParams = currentPlaylist.radioEndpoint?.params,
                                                    ).toggleLike()
                                                    insert(playlistEntity)
                                                    songs.map { it.toMediaMetadata() }
                                                        .onEach { insert(it) }
                                                        .mapIndexed { idx, song ->
                                                            PlaylistSongMap(
                                                                songId = song.id,
                                                                playlistId = playlistEntity.id,
                                                                position = idx,
                                                                setVideoId = song.setVideoId,
                                                            )
                                                        }
                                                        .forEach { insert(it) }
                                                }
                                            }
                                        }
                                    },
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                                    modifier = Modifier.size(44.dp),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            painter = painterResource(if (dbPlaylist?.playlist?.bookmarkedAt != null) R.drawable.favorite else R.drawable.favorite_border),
                                            contentDescription = null,
                                            modifier = Modifier.size(20.dp),
                                            tint = if (dbPlaylist?.playlist?.bookmarkedAt != null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }

                                Button(
                                    onClick = {
                                        if (songs.isNotEmpty()) {
                                            val isRadio = currentPlaylist.id.startsWith("RD") || currentPlaylist.id.startsWith("VLRD")
                                            val queue = if (isRadio) {
                                                YouTubeQueue(
                                                    endpoint = WatchEndpoint(videoId = songs.firstOrNull()?.id, playlistId = currentPlaylist.id),
                                                    preloadItem = songs.firstOrNull()?.toMediaMetadata(),
                                                )
                                            } else {
                                                YouTubePlaylistQueue(
                                                    playlistId = currentPlaylist.id,
                                                    playlistTitle = currentPlaylist.title,
                                                    initialSongs = songs,
                                                    initialContinuation = viewModel.continuation,
                                                )
                                            }
                                            playerConnection.playQueue(queue)
                                        }
                                    },
                                    shape = CircleShape,
                                    modifier = Modifier.height(44.dp).weight(1f),
                                ) {
                                    Icon(
                                        painter = painterResource(if (isPlaying && mediaMetadata?.album?.id == currentPlaylist.id) R.drawable.pause else R.drawable.play),
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = if (isPlaying && mediaMetadata?.album?.id == currentPlaylist.id) stringResource(R.string.pause) else stringResource(R.string.play),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }

                                Surface(
                                    onClick = {
                                        if (songs.isNotEmpty()) {
                                            val isRadio = currentPlaylist.id.startsWith("RD") || currentPlaylist.id.startsWith("VLRD")
                                            val queue = if (isRadio) {
                                                val randomSong = songs.randomOrNull()
                                                YouTubeQueue(
                                                    endpoint = WatchEndpoint(videoId = randomSong?.id, playlistId = currentPlaylist.id),
                                                    preloadItem = randomSong?.toMediaMetadata(),
                                                )
                                            } else {
                                                YouTubePlaylistQueue(
                                                    playlistId = currentPlaylist.id,
                                                    playlistTitle = currentPlaylist.title,
                                                    initialSongs = songs.shuffled(),
                                                    initialContinuation = viewModel.continuation,
                                                )
                                            }
                                            playerConnection.playQueue(queue)
                                        }
                                    },
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                                    modifier = Modifier.size(44.dp),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            painter = painterResource(R.drawable.shuffle),
                                            contentDescription = stringResource(R.string.shuffle_content_desc),
                                            modifier = Modifier.size(20.dp),
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }

                            val description = currentPlaylist.description
                            if (!description.isNullOrBlank()) {
                                Spacer(Modifier.height(14.dp))
                                ExpandableText(
                                    text = description,
                                    collapsedMaxLines = 3,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                        }

                        // Right side: songs list
                        Column(modifier = Modifier.weight(0.55f)) {
                            filteredSongs.forEachIndexed { index, (_, songItem) ->
                                val onCheckedChange: (Boolean) -> Unit = {
                                    if (it) selection.add(songItem.id) else selection.remove(songItem.id)
                                }
                                YouTubeListItem(
                                    item = songItem,
                                    isActive = mediaMetadata?.id == songItem.id,
                                    isPlaying = isPlaying,
                                    isSelected = inSelectMode && songItem.id in selection,
                                    shape = listItemShape(index, filteredSongs.size),
                                    modifier = Modifier.combinedClickable(
                                        enabled = !hideExplicit || !songItem.explicit,
                                        onClick = {
                                            if (inSelectMode) {
                                                onCheckedChange(songItem.id !in selection)
                                            } else if (songItem.id == mediaMetadata?.id) {
                                                playerConnection.togglePlayPause()
                                            } else {
                                                val isRadio = currentPlaylist.id.startsWith("RD") || currentPlaylist.id.startsWith("VLRD")
                                                val queue = if (isRadio) {
                                                    YouTubeQueue(
                                                        endpoint = WatchEndpoint(videoId = songItem.id, playlistId = currentPlaylist.id),
                                                        preloadItem = songItem.toMediaMetadata(),
                                                    )
                                                } else {
                                                    YouTubePlaylistQueue(
                                                        playlistId = currentPlaylist.id,
                                                        playlistTitle = currentPlaylist.title,
                                                        initialSongs = filteredSongs.map { it.second },
                                                        initialContinuation = viewModel.continuation,
                                                        startIndex = index,
                                                    )
                                                }
                                                playerConnection.playQueue(queue)
                                            }
                                        },
                                        onLongClick = {
                                            if (!inSelectMode) {
                                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                inSelectMode = true
                                                onCheckedChange(true)
                                            }
                                        },
                                    ),
                                    trailingContent = {
                                        if (inSelectMode) {
                                            Checkbox(checked = songItem.id in selection, onCheckedChange = onCheckedChange)
                                        } else {
                                            IconButton(onClick = {
                                                menuState.show { YouTubeSongMenu(songItem, navController, menuState::dismiss) }
                                            }) {
                                                Icon(painterResource(R.drawable.more_vert), null)
                                            }
                                        }
                                    },
                                )
                            }
                            if (isLoadingMore) {
                                Box(
                                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    ContainedLoadingIndicator()
                                }
                            }
                        }
                    }
                }

                if (relatedItems.isNotEmpty()) {
                    item(key = "related_title") {
                        NavigationTitle(
                            title = relatedTitle ?: stringResource(R.string.you_might_also_like),
                            modifier = Modifier.animateItem(),
                        )
                    }
                    item(key = "related_items") {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            modifier = Modifier.fillMaxWidth().animateItem(),
                        ) {
                            items(items = relatedItems, key = { it.id }) { item ->
                                YouTubeGridItem(
                                    item = item,
                                    isActive = when (item) {
                                        is SongItem -> mediaMetadata?.id == item.id
                                        is AlbumItem -> mediaMetadata?.album?.id == item.id
                                        else -> false
                                    },
                                    isPlaying = isPlaying,
                                    coroutineScope = coroutineScope,
                                    thumbnailRatio = 1f,
                                    modifier = Modifier.combinedClickable(
                                        onClick = {
                                            when (item) {
                                                is PlaylistItem -> navController.navigate("online_playlist/${item.id}")
                                                is AlbumItem -> navController.navigate("album/${item.id}")
                                                is ArtistItem -> navController.navigate("artist/${item.id}")
                                                is SongItem -> playerConnection.playQueue(YouTubeQueue(WatchEndpoint(videoId = item.id)))
                                            }
                                        },
                                        onLongClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            menuState.show {
                                                when (item) {
                                                    is PlaylistItem -> YouTubePlaylistMenu(playlist = item, coroutineScope = coroutineScope, onDismiss = menuState::dismiss)
                                                    is SongItem -> YouTubeSongMenu(song = item, navController = navController, onDismiss = menuState::dismiss)
                                                    is AlbumItem -> YouTubeAlbumMenu(albumItem = item, navController = navController, onDismiss = menuState::dismiss)
                                                    is ArtistItem -> YouTubeArtistMenu(artist = item, onDismiss = menuState::dismiss)
                                                }
                                            }
                                        },
                                    ),
                                )
                            }
                        }
                    }
                }

                item(key = "bottom_spacer") {
                    Spacer(Modifier.height(50.dp))
                }
            }
        } else {
        LazyColumn(
            state = lazyListState,
            contentPadding = LocalPlayerAwareWindowInsets.current.union(WindowInsets.ime).asPaddingValues(),
            modifier = Modifier.hazeSource(topBarHazeState),
        ) {
            if (playlist == null || songs.isEmpty()) {
                if (isLoading) {
                    item(key = "loading_placeholder") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(32.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            ContainedLoadingIndicator()
                        }
                    }
                }
            } else {
                playlist?.let { playlist ->
                    if (!isSearching) {
                        item(key = "playlist_header") {
                            OnlinePlaylistHeader(
                                playlist = playlist,
                                songs = songs,
                                dbPlaylist = dbPlaylist,
                                navController = navController,
                                coroutineScope = coroutineScope,
                                continuation = viewModel.continuation
                            )
                        }
                    }

                    itemsIndexed(filteredSongs) { index, (_, songItem) ->
                        val onCheckedChange: (Boolean) -> Unit = {
                            if (it) {
                                selection.add(songItem.id)
                            } else {
                                selection.remove(songItem.id)
                            }
                        }

                        YouTubeListItem(
                            item = songItem,
                            isActive = mediaMetadata?.id == songItem.id,
                            isPlaying = isPlaying,
                            isSelected = inSelectMode && songItem.id in selection,
                            shape = listItemShape(index, filteredSongs.size),
                            modifier = Modifier
                                .combinedClickable(
                                    enabled = !hideExplicit || !songItem.explicit,
                                    onClick = {
                                        if (inSelectMode) {
                                            onCheckedChange(songItem.id !in selection)
                                        } else if (songItem.id == mediaMetadata?.id) {
                                            playerConnection.togglePlayPause()
                                        } else {
                                            val isRadio = playlist.id.startsWith("RD") || playlist.id.startsWith("VLRD") 
                                            val queue = if (isRadio) {
                                                YouTubeQueue(
                                                    endpoint = WatchEndpoint(
                                                        videoId = songItem.id,
                                                        playlistId = playlist.id
                                                    ),
                                                    preloadItem = songItem.toMediaMetadata()
                                                )
                                            } else {
                                                YouTubePlaylistQueue(
                                                    playlistId = playlist.id,
                                                    playlistTitle = playlist.title,
                                                    initialSongs = filteredSongs.map { it.second },
                                                    initialContinuation = viewModel.continuation,
                                                    startIndex = index
                                                )
                                            }
                                            playerConnection.playQueue(queue)
                                        }
                                    },
                                    onLongClick = {
                                        if (!inSelectMode) {
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            inSelectMode = true
                                            onCheckedChange(true)
                                        }
                                    }
                                )
                                .animateItem(),
                            trailingContent = {
                                if (inSelectMode) {
                                    Checkbox(
                                        checked = songItem.id in selection,
                                        onCheckedChange = onCheckedChange
                                    )
                                } else {
                                    IconButton(onClick = {
                                        menuState.show {
                                            YouTubeSongMenu(songItem, navController, menuState::dismiss)
                                        }
                                    }) {
                                        Icon(painterResource(R.drawable.more_vert), null)
                                    }
                                }
                            }
                        )
                    }

                    if (isLoadingMore) {
                        item(key = "loading_more") {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                ContainedLoadingIndicator()
                            }
                        }
                    }

                    if (relatedItems.isNotEmpty() && !isSearching) {
                        item(key = "related_title") {
                            NavigationTitle(
                                title = relatedTitle ?: stringResource(R.string.you_might_also_like),
                                modifier = Modifier.animateItem()
                            )
                        }

                        item(key = "related_items") {
                            LazyRow(
                                contentPadding = WindowInsets.systemBars.only(WindowInsetsSides.Horizontal).asPaddingValues(),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .animateItem()
                            ) {
                                items(
                                    items = relatedItems,
                                    key = { it.id }
                                ) { item ->
                                    YouTubeGridItem(
                                        item = item,
                                        isActive = when (item) {
                                            is SongItem -> mediaMetadata?.id == item.id
                                            is AlbumItem -> mediaMetadata?.album?.id == item.id
                                            else -> false
                                        },
                                        isPlaying = isPlaying,
                                        coroutineScope = coroutineScope,
                                        thumbnailRatio = 1f,
                                        modifier = Modifier.combinedClickable(
                                            onClick = {
                                                when (item) {
                                                    is PlaylistItem -> navController.navigate("online_playlist/${item.id}")
                                                    is AlbumItem -> navController.navigate("album/${item.id}")
                                                    is ArtistItem -> navController.navigate("artist/${item.id}")
                                                    is SongItem -> playerConnection.playQueue(
                                                        YouTubeQueue(WatchEndpoint(videoId = item.id))
                                                    )
                                                }
                                            },
                                            onLongClick = {
                                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                menuState.show {
                                                    when (item) {
                                                        is PlaylistItem -> YouTubePlaylistMenu(
                                                            playlist = item,
                                                            coroutineScope = coroutineScope,
                                                            onDismiss = menuState::dismiss
                                                        )
                                                        is SongItem -> YouTubeSongMenu(
                                                            song = item,
                                                            navController = navController,
                                                            onDismiss = menuState::dismiss
                                                        )
                                                        is AlbumItem -> YouTubeAlbumMenu(
                                                            albumItem = item,
                                                            navController = navController,
                                                            onDismiss = menuState::dismiss
                                                        )
                                                        is ArtistItem -> YouTubeArtistMenu(
                                                            artist = item,
                                                            onDismiss = menuState::dismiss
                                                        )
                                                    }
                                                }
                                            }
                                        )
                                    )
                                }
                            }
                        }
                    }

                    item(key = "bottom_spacer") {
                        Spacer(Modifier.height(50.dp))
                    }
                }
            }
        }
        }

        val isFloating = transparentAppBar && !isSearching && !inSelectMode
        val buttonContainerColor by animateColorAsState(
            targetValue = if (isFloating) {
                MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.6f)
            } else {
                Color.Transparent
            },
            label = "topBarButtonContainerColor"
        )
        val buttonBorderColor by animateColorAsState(
            targetValue = if (isFloating) {
                MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)
            } else {
                Color.Transparent
            },
            label = "topBarButtonBorderColor"
        )

        TopAppBar(
            title = {
                if (inSelectMode) {
                    Text(
                        text = pluralStringResource(R.plurals.n_song, selection.size, selection.size),
                        style = MaterialTheme.typography.titleLarge
                    )
                } else if (isSearching) {
                    TextField(
                        value = query,
                        onValueChange = { query = it },
                        placeholder = {
                            Text(
                                text = stringResource(R.string.search),
                                style = MaterialTheme.typography.titleLarge
                            )
                        },
                        singleLine = true,
                        textStyle = MaterialTheme.typography.titleLarge,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = Color.Transparent,
                            unfocusedContainerColor = Color.Transparent,
                            focusedIndicatorColor = Color.Transparent,
                            unfocusedIndicatorColor = Color.Transparent,
                            disabledIndicatorColor = Color.Transparent,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusRequester(focusRequester)
                    )
                } else {
                    AnimatedContent(
                        targetState = !transparentAppBar,
                        transitionSpec = {
                            fadeIn().togetherWith(fadeOut())
                        },
                        label = "TopAppBarTitle"
                    ) { show ->
                        if (show) {
                            Text(
                                text = playlist?.title ?: "",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                modifier = Modifier.basicMarquee()
                            )
                        }
                    }
                }
            },
            navigationIcon = {
                if (inSelectMode || isSearching) {
                    IconButton(
                        onClick = {
                            if (isSearching) {
                                isSearching = false
                                query = TextFieldValue()
                            } else {
                                onExitSelectionMode()
                            }
                        },
                    ) {
                        Icon(
                            painter = painterResource(if (inSelectMode) R.drawable.close else R.drawable.arrow_back),
                            contentDescription = null
                        )
                    }
                } else {
                    ExpressiveConnectedButtonGroup(
                        modifier = Modifier
                            .padding(start = 8.dp)
                            .width(44.dp),
                        accentLast = false,
                        hazeState = if (isFloating) topBarHazeState else null,
                        items = listOf(
                            ExpressiveConnectedButtonItem(
                                onClick = { navController.navigateUp() },
                                onLongClick = { navController.backToMain() },
                                containerColor = if (isFloating) null else Color.Transparent,
                                contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.arrow_back),
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp),
                                )
                            },
                        ),
                    )
                }
            },
            actions = {
                if (inSelectMode) {
                    Checkbox(
                        checked = selection.size == filteredSongs.size && selection.isNotEmpty(),
                        onCheckedChange = {
                            if (selection.size == filteredSongs.size) {
                                selection.clear()
                            } else {
                                selection.clear()
                                selection.addAll(filteredSongs.map { it.second.id })
                            }
                        }
                    )
                    IconButton(
                        enabled = selection.isNotEmpty(),
                        onClick = {
                            menuState.show {
                                YouTubeSelectionSongMenu(
                                    songSelection = filteredSongs.filter { it.second.id in selection }
                                        .map { it.second },
                                    onDismiss = menuState::dismiss,
                                    clearAction = onExitSelectionMode
                                )
                            }
                        }
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.more_vert),
                            contentDescription = null
                        )
                    }
                } else if (!isSearching) {
                    playlist?.let { playlist ->
                        ExpressiveConnectedButtonGroup(
                            modifier = Modifier
                                .padding(end = 8.dp)
                                .width(88.dp),
                            accentLast = false,
                            hazeState = if (isFloating) topBarHazeState else null,
                            items = listOf(
                                ExpressiveConnectedButtonItem(
                                    onClick = { isSearching = true },
                                    containerColor = if (isFloating) null else Color.Transparent,
                                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                ) {
                                    Icon(
                                        painter = painterResource(R.drawable.search),
                                        contentDescription = stringResource(R.string.search),
                                        modifier = Modifier.size(20.dp),
                                    )
                                },
                                ExpressiveConnectedButtonItem(
                                    onClick = {
                                        menuState.show {
                                            YouTubePlaylistMenu(
                                                playlist = playlist,
                                                songs = songs,
                                                coroutineScope = coroutineScope,
                                                onDismiss = menuState::dismiss,
                                            )
                                        }
                                    },
                                    containerColor = if (isFloating) null else Color.Transparent,
                                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                ) {
                                    Icon(
                                        painter = painterResource(R.drawable.more_vert),
                                        contentDescription = stringResource(R.string.more_options),
                                        modifier = Modifier.size(20.dp),
                                    )
                                },
                            ),
                        )
                    }
                }
            },
            colors = if (transparentAppBar && !isSearching && !inSelectMode) {
                androidx.compose.material3.TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent)
            } else {
                androidx.compose.material3.TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
            }
        )

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier.align(Alignment.BottomCenter)
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun OnlinePlaylistHeader(
    playlist: PlaylistItem,
    songs: List<SongItem>,
    dbPlaylist: Playlist?,
    navController: NavController,
    coroutineScope: CoroutineScope,
    continuation: String?,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val playerConnection = LocalPlayerConnection.current ?: return
    val database = LocalDatabase.current
    val menuState = LocalMenuState.current
    val isPlaying by playerConnection.isEffectivelyPlaying.collectAsState()
    val mediaMetadata by playerConnection.mediaMetadata.collectAsState()

    val hasExplicitContent = remember(songs) {
        songs.any { it.explicit }
    }

    val density = LocalDensity.current
    val systemBarsTopPadding = WindowInsets.systemBars.asPaddingValues().calculateTopPadding()
    val headerOffset = with(density) {
        -(systemBarsTopPadding + AppBarHeight).roundToPx()
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
    ) {
        OnlineBlur(
            thumbnailUrl = playlist.thumbnail,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .offset { IntOffset(0, headerOffset) }
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.height(20.dp)) // Space for top app bar

            // Artwork - Large and centered
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 48.dp)
            ) {
                AsyncImage(
                    model = ImageRequest.Builder(LocalContext.current).data(playlist.thumbnail)
                        .build(),
                    contentDescription = null,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1f)
                        .clip(RoundedCornerShape(8.dp)),
                    contentScale = ContentScale.Crop
                )
            }

            Spacer(Modifier.height(32.dp))

            // Title
            Text(
                text = playlist.title,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 32.dp)
            )

            // Author Name
            playlist.author?.name?.let { authorName ->
                Spacer(Modifier.height(4.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier
                        .padding(horizontal = 32.dp)
                        .clip(CircleShape)
                        .clickable(enabled = playlist.author?.id != null) {
                            playlist.author?.id?.let { authorId ->
                                navController.navigate("artist/$authorId")
                            }
                        }
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    if (playlist.authorThumbnail != null) {
                        AsyncImage(
                            model = playlist.authorThumbnail,
                            contentDescription = null,
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape),
                            contentScale = ContentScale.Crop
                        )
                        Spacer(Modifier.width(8.dp))
                    }
                    Text(
                        text = authorName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.primary,
                        textAlign = TextAlign.Center
                    )
                }
            }

            Spacer(Modifier.height(8.dp))

            // Total Song and Time Row (Plain Text, no badges)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 32.dp),
            ) {
                if (hasExplicitContent) {
                    Icon(
                        painter = painterResource(R.drawable.explicit),
                        contentDescription = "Explicit",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                }

                val totalDuration = songs.sumOf { it.duration ?: 0 }
                Text(
                    text = buildString {
                        append(pluralStringResource(R.plurals.n_song, songs.size, songs.size))
                        if (totalDuration > 0) {
                            append(" • ")
                            val hours = totalDuration / 3600
                            val minutes = (totalDuration % 3600) / 60
                            if (hours > 0) {
                                append("${hours}h ${minutes}m")
                            } else {
                                append("${minutes}m")
                            }
                        }
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }

            Spacer(Modifier.height(12.dp))

            // Action Buttons Row (Save, Play, Shuffle) - Expressive Design
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 32.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Save Button
                Surface(
                    onClick = {
                        coroutineScope.launch(Dispatchers.IO) {
                            if (dbPlaylist != null) {
                                database.withTransaction {
                                    val currentPlaylist = dbPlaylist.playlist
                                    update(currentPlaylist, playlist)
                                    update(currentPlaylist.toggleLike())
                                }
                            } else {
                                database.withTransaction {
                                    val playlistEntity = PlaylistEntity(
                                        name = playlist.title,
                                        browseId = playlist.id,
                                        thumbnailUrl = playlist.thumbnail,
                                        isEditable = playlist.isEditable,
                                        remoteSongCount = playlist.songCountText?.let {
                                            Regex("""\d+""").find(it)?.value?.toIntOrNull()
                                        },
                                        playEndpointParams = playlist.playEndpoint?.params,
                                        shuffleEndpointParams = playlist.shuffleEndpoint?.params,
                                        radioEndpointParams = playlist.radioEndpoint?.params
                                    ).toggleLike()
                                    insert(playlistEntity)
                                    songs.map { it.toMediaMetadata() }
                                        .onEach { insert(it) }
                                        .mapIndexed { index, song ->
                                            PlaylistSongMap(
                                                songId = song.id,
                                                playlistId = playlistEntity.id,
                                                position = index,
                                                setVideoId = song.setVideoId
                                            )
                                        }
                                        .forEach { insert(it) }
                                }
                            }
                        }
                    },
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                    modifier = Modifier.size(52.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.fillMaxSize()
                    ) {
                        Icon(
                            painter = painterResource(
                                if (dbPlaylist?.playlist?.bookmarkedAt != null) R.drawable.favorite else R.drawable.favorite_border
                            ),
                            contentDescription = null,
                            modifier = Modifier.size(22.dp),
                            tint = if (dbPlaylist?.playlist?.bookmarkedAt != null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Play Button (Large Pill-Shaped Capsule)
                Box(
                    modifier = Modifier
                        .height(52.dp)
                        .weight(1.5f)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary)
                        .clickable {
                            if (songs.isNotEmpty()) {
                                val isRadio = playlist.id.startsWith("RD") || playlist.id.startsWith("VLRD") 
                                val queue = if (isRadio) {
                                    YouTubeQueue(
                                        endpoint = WatchEndpoint(
                                            videoId = songs.firstOrNull()?.id,
                                            playlistId = playlist.id
                                        ),
                                        preloadItem = songs.firstOrNull()?.toMediaMetadata()
                                    )
                                } else {
                                    YouTubePlaylistQueue(
                                        playlistId = playlist.id,
                                        playlistTitle = playlist.title,
                                        initialSongs = songs,
                                        initialContinuation = continuation
                                    )
                                }
                                playerConnection.playQueue(queue)
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            painter = painterResource(
                                if (isPlaying && mediaMetadata?.album?.id == playlist.id) R.drawable.pause else R.drawable.play
                            ),
                            contentDescription = null,
                            modifier = Modifier.size(24.dp),
                            tint = MaterialTheme.colorScheme.onPrimary
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (isPlaying && mediaMetadata?.album?.id == playlist.id) stringResource(
                                R.string.pause
                            ) else stringResource(R.string.play),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    }
                }

                // Shuffle Button
                Surface(
                    onClick = {
                        if (songs.isNotEmpty()) {
                            val isRadio = playlist.id.startsWith("RD") || playlist.id.startsWith("VLRD") 
                            val queue = if (isRadio) {
                                val randomSong = songs.randomOrNull()
                                YouTubeQueue(
                                    endpoint = WatchEndpoint(
                                        videoId = randomSong?.id,
                                        playlistId = playlist.id
                                    ),
                                    preloadItem = randomSong?.toMediaMetadata()
                                )
                            } else {
                                YouTubePlaylistQueue(
                                    playlistId = playlist.id,
                                    playlistTitle = playlist.title,
                                    initialSongs = songs.shuffled(),
                                    initialContinuation = continuation
                                )
                            }
                            playerConnection.playQueue(queue)
                        }
                    },
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                    modifier = Modifier.size(52.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.fillMaxSize()
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.shuffle),
                            contentDescription = stringResource(R.string.shuffle_content_desc),
                            modifier = Modifier.size(22.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Spacer(Modifier.height(16.dp))


            // Description
            val description = playlist.description
            if (!description.isNullOrBlank()) {
                Spacer(Modifier.height(12.dp))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                ) {
                    ExpandableText(
                        text = description,
                        collapsedMaxLines = 3,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}