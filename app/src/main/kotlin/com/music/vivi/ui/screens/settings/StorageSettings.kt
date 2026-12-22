/**
 * vivimusic Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.music.vivi.ui.screens.settings

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import coil3.SingletonImageLoader
import coil3.annotation.DelicateCoilApi
import coil3.annotation.ExperimentalCoilApi
import coil3.imageLoader
import com.music.vivi.LocalDatabase
import com.music.vivi.LocalPlayerAwareWindowInsets
import com.music.vivi.LocalPlayerConnection
import com.music.vivi.R
import com.music.vivi.constants.MaxImageCacheSizeKey
import com.music.vivi.constants.MaxMotionArtworkCacheSizeKey
import com.music.vivi.constants.MaxMusicVideoCacheSizeKey
import com.music.vivi.constants.MaxSongCacheSizeKey
import com.music.vivi.constants.MaxSpotifyCanvasCacheSizeKey
import com.music.vivi.extensions.tryOrNull
import com.music.vivi.ui.component.ActionPromptDialog
import com.music.vivi.ui.component.IconButton
import com.music.vivi.ui.component.ExpressiveSettingGroup
import com.music.vivi.ui.component.Material3SettingsItem
import com.music.vivi.ui.player.MotionartworkPlaybackCache
import com.music.vivi.ui.utils.backToMain
import com.music.vivi.ui.utils.formatFileSize
import com.music.vivi.utils.rememberPreference
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import okio.ByteString.Companion.encodeUtf8
import timber.log.Timber
import kotlin.math.roundToInt

@OptIn(ExperimentalCoilApi::class, ExperimentalMaterial3Api::class, DelicateCoilApi::class)
@Composable
fun StorageSettings(
    navController: NavController,
    scrollBehavior: TopAppBarScrollBehavior,
) {
    val context = LocalContext.current
    val database = LocalDatabase.current
    val imageDiskCache = context.imageLoader.diskCache ?: return
    val playerCache = LocalPlayerConnection.current?.service?.playerCache ?: return
    val downloadCache = LocalPlayerConnection.current?.service?.downloadCache ?: return

    val coroutineScope = rememberCoroutineScope()
    val songCacheString = stringResource(R.string.song_cache).lowercase()
    val imageCacheString = stringResource(R.string.image_cache).lowercase()
    val (maxImageCacheSize, onMaxImageCacheSizeChange) = rememberPreference(
        key = MaxImageCacheSizeKey,
        defaultValue = 512
    )
    val (maxSongCacheSize, onMaxSongCacheSizeChange) = rememberPreference(
        key = MaxSongCacheSizeKey,
        defaultValue = 1024
    )
    val (maxSpotifyCanvasCacheSize, onMaxSpotifyCanvasCacheSizeChange) = rememberPreference(
        key = MaxSpotifyCanvasCacheSizeKey,
        defaultValue = 512
    )
    val (maxMotionArtworkCacheSize, onMaxMotionArtworkCacheSizeChange) = rememberPreference(
        key = MaxMotionArtworkCacheSizeKey,
        defaultValue = 512
    )
    val (maxMusicVideoCacheSize, onMaxMusicVideoCacheSizeChange) = rememberPreference(
        key = MaxMusicVideoCacheSizeKey,
        defaultValue = -1
    )
    val musicVideoCacheString = stringResource(R.string.music_video_cache).lowercase()
    
    val spotifyCanvasCache = LocalPlayerConnection.current?.service?.spotifyCanvasCache
    val motionArtworkCache = LocalPlayerConnection.current?.service?.motionArtworkCache
    val musicVideoCache = LocalPlayerConnection.current?.service?.musicVideoCache

    var clearDownloads by remember { mutableStateOf(false) }
    var clearCacheDialog by remember { mutableStateOf(false) }
    var clearImageCacheDialog by remember { mutableStateOf(false) }
    android.util.Log.d("StorageSettings", "Recomposed: clearImageCacheDialog = $clearImageCacheDialog")

    // State for the confirmation dialog
    var showCacheWarningDialog by remember { mutableStateOf(false) }
    var cacheType by remember { mutableStateOf("") }
    var cacheUsage by remember { androidx.compose.runtime.mutableLongStateOf(0L) }
    var onConfirmAction by remember { mutableStateOf<() -> Unit>({}) }


    var imageCacheSize by remember {
        androidx.compose.runtime.mutableLongStateOf(imageDiskCache.size)
    }
    var playerCacheSize by remember {
        androidx.compose.runtime.mutableLongStateOf(tryOrNull { playerCache.cacheSpace } ?: 0)
    }
    var downloadCacheSize by remember {
        mutableLongStateOf(tryOrNull { downloadCache.cacheSpace } ?: 0)
    }
    val imageCacheProgress by animateFloatAsState(
        targetValue = (imageCacheSize.toFloat() / (maxImageCacheSize * 1024 * 1024L)).coerceIn(
            0f,
            1f
        ),
        label = "imageCacheProgress",
    )
    val playerCacheProgress by animateFloatAsState(
        targetValue = (playerCacheSize.toFloat() / (maxSongCacheSize * 1024 * 1024L)).coerceIn(
            0f,
            1f
        ),
        label = "playerCacheProgress",
    )

    LaunchedEffect(maxImageCacheSize) {
        SingletonImageLoader.reset()
        if (maxImageCacheSize == 0) {
            coroutineScope.launch(Dispatchers.IO) {
                imageDiskCache.clear()
            }
        }
    }
    LaunchedEffect(maxSongCacheSize) {
        if (maxSongCacheSize == 0) {
            coroutineScope.launch(Dispatchers.IO) {
                playerCache.keys.forEach { key ->
                    playerCache.removeResource(key)
                }
            }
        }
    }
    LaunchedEffect(maxSpotifyCanvasCacheSize) {
        if (maxSpotifyCanvasCacheSize == 0 && spotifyCanvasCache != null) {
            coroutineScope.launch(Dispatchers.IO) {
                spotifyCanvasCache.keys.forEach { key ->
                    spotifyCanvasCache.removeResource(key)
                }
            }
        }
    }
    LaunchedEffect(maxMotionArtworkCacheSize) {
        if (maxMotionArtworkCacheSize == 0) {
            coroutineScope.launch(Dispatchers.IO) {
                motionArtworkCache?.keys?.forEach { key ->
                    motionArtworkCache.removeResource(key)
                }
                MotionartworkPlaybackCache.clear(context)
            }
        }
    }
    LaunchedEffect(maxMusicVideoCacheSize) {
        if (maxMusicVideoCacheSize == 0 && musicVideoCache != null) {
            coroutineScope.launch(Dispatchers.IO) {
                musicVideoCache.keys.forEach { key ->
                    musicVideoCache.removeResource(key)
                }
            }
        }
    }

    LaunchedEffect(imageDiskCache) {
        while (isActive) {
            delay(500)
            imageCacheSize = imageDiskCache.size
        }
    }
    LaunchedEffect(playerCache) {
        while (isActive) {
            delay(500)
            playerCacheSize = tryOrNull { playerCache.cacheSpace } ?: 0
        }
    }
    var spotifyCanvasCacheSize by remember {
        mutableLongStateOf(tryOrNull { spotifyCanvasCache?.cacheSpace } ?: 0L)
    }
    var motionArtworkCacheSize by remember {
        mutableLongStateOf(tryOrNull { motionArtworkCache?.cacheSpace } ?: 0L)
    }
    var musicVideoCacheSize by remember {
        mutableLongStateOf(tryOrNull { musicVideoCache?.cacheSpace } ?: 0L)
    }

    LaunchedEffect(downloadCache) {
        while (isActive) {
            delay(500)
            downloadCacheSize = tryOrNull { downloadCache.cacheSpace } ?: 0
            spotifyCanvasCacheSize = tryOrNull { spotifyCanvasCache?.cacheSpace } ?: 0
            motionArtworkCacheSize = tryOrNull { motionArtworkCache?.cacheSpace } ?: 0
            musicVideoCacheSize = tryOrNull { musicVideoCache?.cacheSpace } ?: 0
        }
    }

    if (clearDownloads) {
        ActionPromptDialog(
            title = stringResource(R.string.clear_all_downloads),
            onDismiss = { clearDownloads = false },
            onConfirm = {
                coroutineScope.launch(Dispatchers.IO) {
                    downloadCache.keys.forEach { key ->
                        downloadCache.removeResource(key)
                    }
                }
                clearDownloads = false
            },
            onCancel = { clearDownloads = false },
            content = {
                Text(text = stringResource(R.string.clear_downloads_dialog))
            }
        )
    }
    var clearSpotifyCanvasCacheDialog by remember { mutableStateOf(false) }
    var clearMotionArtworkCacheDialog by remember { mutableStateOf(false) }
    var clearMusicVideoCacheDialog by remember { mutableStateOf(false) }

    if (clearCacheDialog) {
        ActionPromptDialog(
            title = stringResource(R.string.clear_song_cache),
            onDismiss = { clearCacheDialog = false },
            onConfirm = {
                coroutineScope.launch(Dispatchers.IO) {
                    playerCache.keys.forEach { key ->
                        playerCache.removeResource(key)
                    }
                }
                clearCacheDialog = false
            },
            onCancel = { clearCacheDialog = false },
            content = {
                Text(text = stringResource(R.string.clear_song_cache_dialog))
            }
        )
    }
    if (clearSpotifyCanvasCacheDialog) {
        ActionPromptDialog(
            title = stringResource(R.string.clear_spotify_canvas_cache),
            onDismiss = { clearSpotifyCanvasCacheDialog = false },
            onConfirm = {
                coroutineScope.launch(Dispatchers.IO) {
                    spotifyCanvasCache?.keys?.forEach { key ->
                        spotifyCanvasCache.removeResource(key)
                    }
                    context.getSharedPreferences("spotify_canvas_url_map", android.content.Context.MODE_PRIVATE)
                        .edit()
                        .clear()
                        .apply()
                }
                clearSpotifyCanvasCacheDialog = false
            },
            onCancel = { clearSpotifyCanvasCacheDialog = false },
            content = {
                Text(text = stringResource(R.string.clear_spotify_canvas_cache_dialog))
            }
        )
    }
    if (clearMotionArtworkCacheDialog) {
        ActionPromptDialog(
            title = stringResource(R.string.clear_motion_artwork_cache),
            onDismiss = { clearMotionArtworkCacheDialog = false },
            onConfirm = {
                coroutineScope.launch(Dispatchers.IO) {
                    motionArtworkCache?.keys?.forEach { key ->
                        motionArtworkCache.removeResource(key)
                    }
                    MotionartworkPlaybackCache.clear(context)
                }
                clearMotionArtworkCacheDialog = false
            },
            onCancel = { clearMotionArtworkCacheDialog = false },
            content = {
                Text(text = stringResource(R.string.clear_motion_artwork_cache_dialog))
            }
        )
    }
    if (clearMusicVideoCacheDialog) {
        ActionPromptDialog(
            title = stringResource(R.string.clear_music_video_cache),
            onDismiss = { clearMusicVideoCacheDialog = false },
            onConfirm = {
                coroutineScope.launch(Dispatchers.IO) {
                    musicVideoCache?.keys?.forEach { key ->
                        musicVideoCache.removeResource(key)
                    }
                }
                clearMusicVideoCacheDialog = false
            },
            onCancel = { clearMusicVideoCacheDialog = false },
            content = {
                Text(text = stringResource(R.string.clear_music_video_cache_dialog))
            }
        )
    }
    if (clearImageCacheDialog) {
        ActionPromptDialog(
            title = stringResource(R.string.clear_image_cache),
            onDismiss = { clearImageCacheDialog = false },
            onConfirm = {
                coroutineScope.launch(Dispatchers.IO) {
                    val urlsToPreserve = mutableSetOf<String>()
                    val downloadedSongs = try {
                        database.downloadedSongsByNameAsc().first()
                    } catch (e: Exception) {
                        emptyList()
                    }
                    downloadedSongs.forEach { song ->
                        song.song.thumbnailUrl?.let { urlsToPreserve.add(it.encodeUtf8().sha256().hex()) }
                        song.album?.thumbnailUrl?.let { urlsToPreserve.add(it.encodeUtf8().sha256().hex()) }
                    }
                    val directory = imageDiskCache.directory.toFile()
                    if (directory.exists() && directory.isDirectory) {
                        directory.listFiles()?.forEach { file ->
                            if (file.isFile && !file.name.startsWith("journal")) {
                                val isPreserved = urlsToPreserve.any { hash -> file.name.startsWith(hash) }
                                if (!isPreserved) {
                                    file.delete()
                                }
                            }
                        }
                    }
                    imageDiskCache.clear()
                }
                clearImageCacheDialog = false
            },
            onCancel = { clearImageCacheDialog = false },
            content = {
                Text(text = stringResource(R.string.clear_image_cache_dialog))
            }
        )
    }

    // Confirmation Dialog
    if (showCacheWarningDialog) {
        AlertDialog(
            onDismissRequest = { showCacheWarningDialog = false },
            title = { Text(stringResource(R.string.cache_size_warning_title)) },
            text = {
                Text(
                    stringResource(
                        R.string.cache_size_warning_message,
                        formatFileSize(cacheUsage),
                        cacheType
                    )
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onConfirmAction()
                        showCacheWarningDialog = false
                    }
                ) {
                    Text(
                        stringResource(R.string.cache_size_warning_confirm),
                        color = MaterialTheme.colorScheme.error
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showCacheWarningDialog = false }) {
                    Text(stringResource(id = android.R.string.cancel))
                }
            }
        )
    }

    Column(
        Modifier
            .verticalScroll(rememberScrollState())
            .windowInsetsPadding(
                LocalPlayerAwareWindowInsets.current.only(
                    WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom
                )
            )
            .padding(horizontal = 16.dp)
    ) {
        Spacer(
            Modifier.windowInsetsPadding(
                LocalPlayerAwareWindowInsets.current.only(
                    WindowInsetsSides.Top
                )
            )
        )
        ExpressiveSettingGroup(
            title = stringResource(R.string.storage),
            items = listOf(
                Material3SettingsItem(
                    icon = painterResource(R.drawable.storage),
                    title = { Text(stringResource(R.string.downloaded_songs)) },
                    searchKey = R.string.downloaded_songs,
                    trailingContent = {
                        Text(text = formatFileSize(downloadCacheSize))
                    }
                ),
                Material3SettingsItem(
                    icon = painterResource(R.drawable.clear_all),
                    title = { Text(stringResource(R.string.clear_all_downloads)) },
                    searchKey = R.string.clear_all_downloads,
                    onClick = {
                        clearDownloads = true
                    }
                )
            )
        )

        ExpressiveSettingGroup(
            title = stringResource(R.string.song_cache),
            items = listOf(
                Material3SettingsItem(
                    icon = painterResource(R.drawable.cached),
                    title = { Text(stringResource(R.string.max_song_cache_size)) },
                    searchKey = R.string.max_song_cache_size,
                    description = {
                        val songCacheValues =
                            remember { listOf(0, 128, 256, 512, 1024, 2048, 4096, 8192, -1) }
                        Column {
                            Text(
                                text = when (maxSongCacheSize) {
                                    0 -> stringResource(R.string.disable)
                                    -1 -> stringResource(R.string.unlimited)
                                    else -> formatFileSize(maxSongCacheSize * 1024 * 1024L)
                                }
                            )
                            Slider(
                                value = songCacheValues.indexOf(maxSongCacheSize).toFloat(),
                                onValueChange = {
                                    val newValue = songCacheValues[it.roundToInt()]
                                    val newLimitInBytes = if (newValue == -1) {
                                        Long.MAX_VALUE
                                    } else {
                                        newValue * 1024 * 1024L
                                    }

                                    if (newLimitInBytes < playerCacheSize) {
                                        cacheUsage = playerCacheSize
                                        cacheType = songCacheString
                                        onConfirmAction = { onMaxSongCacheSizeChange(newValue) }
                                        showCacheWarningDialog = true
                                    } else {
                                        onMaxSongCacheSizeChange(newValue)
                                    }
                                },
                                steps = songCacheValues.size - 2,
                                valueRange = 0f..(songCacheValues.size - 1).toFloat()
                            )
                            LinearProgressIndicator(
                                progress = { playerCacheProgress },
                                modifier = Modifier.fillMaxWidth(),
                                strokeCap = StrokeCap.Round
                            )
                            Spacer(modifier = Modifier.padding(2.dp))
                            Text(
                                text = if (maxSongCacheSize == -1) {
                                    formatFileSize(playerCacheSize)
                                } else {
                                    "${formatFileSize(playerCacheSize)} / ${
                                        formatFileSize(
                                            maxSongCacheSize * 1024 * 1024L
                                        )
                                    }"
                                },
                                style = MaterialTheme.typography.bodyMedium,
                             )
                        }
                    }
                ),
                Material3SettingsItem(
                    icon = painterResource(R.drawable.clear_all),
                    title = { Text(stringResource(R.string.clear_song_cache)) },
                    searchKey = R.string.clear_song_cache,
                    onClick = {
                        clearCacheDialog = true
                    }
                )
            )
        )
        ExpressiveSettingGroup(
            title = stringResource(R.string.spotify_canvas_cache),
            items = listOf(
                Material3SettingsItem(
                    icon = painterResource(R.drawable.cached),
                    title = { Text(stringResource(R.string.max_spotify_canvas_cache_size)) },
                    searchKey = R.string.max_spotify_canvas_cache_size,
                    description = {
                        val canvasCacheValues = remember { listOf(0, 128, 256, 512, 1024, 2048, -1) }
                        Column {
                            Text(
                                text = when (maxSpotifyCanvasCacheSize) {
                                    0 -> stringResource(R.string.disable)
                                    -1 -> stringResource(R.string.unlimited)
                                    else -> formatFileSize(maxSpotifyCanvasCacheSize * 1024 * 1024L)
                                }
                            )
                            Slider(
                                value = canvasCacheValues.indexOf(maxSpotifyCanvasCacheSize).toFloat(),
                                onValueChange = {
                                    val newValue = canvasCacheValues[it.roundToInt()]
                                    onMaxSpotifyCanvasCacheSizeChange(newValue)
                                },
                                steps = canvasCacheValues.size - 2,
                                valueRange = 0f..(canvasCacheValues.size - 1).toFloat()
                            )
                            val canvasCacheProgress = (spotifyCanvasCacheSize.toFloat() / (maxSpotifyCanvasCacheSize * 1024 * 1024L)).coerceIn(0f, 1f)
                            LinearProgressIndicator(
                                progress = { canvasCacheProgress },
                                modifier = Modifier.fillMaxWidth(),
                                strokeCap = StrokeCap.Round
                            )
                            Spacer(modifier = Modifier.padding(2.dp))
                            Text(
                                text = if (maxSpotifyCanvasCacheSize == -1) {
                                    formatFileSize(spotifyCanvasCacheSize)
                                } else {
                                    "${formatFileSize(spotifyCanvasCacheSize)} / ${formatFileSize(maxSpotifyCanvasCacheSize * 1024 * 1024L)}"
                                },
                                style = MaterialTheme.typography.bodyMedium,
                             )
                        }
                    }
                ),
                Material3SettingsItem(
                    icon = painterResource(R.drawable.clear_all),
                    title = { Text(stringResource(R.string.clear_spotify_canvas_cache)) },
                    searchKey = R.string.clear_spotify_canvas_cache,
                    onClick = { clearSpotifyCanvasCacheDialog = true }
                )
            )
        )

        ExpressiveSettingGroup(
            title = stringResource(R.string.motion_artwork_cache),
            items = listOf(
                Material3SettingsItem(
                    icon = painterResource(R.drawable.cached),
                    title = { Text(stringResource(R.string.max_motion_artwork_cache_size)) },
                    searchKey = R.string.max_motion_artwork_cache_size,
                    description = {
                        val motionCacheValues = remember { listOf(0, 128, 256, 512, 1024, 2048, -1) }
                        Column {
                            Text(
                                text = when (maxMotionArtworkCacheSize) {
                                    0 -> stringResource(R.string.disable)
                                    -1 -> stringResource(R.string.unlimited)
                                    else -> formatFileSize(maxMotionArtworkCacheSize * 1024 * 1024L)
                                }
                            )
                            Slider(
                                value = motionCacheValues.indexOf(maxMotionArtworkCacheSize).coerceAtLeast(0).toFloat(),
                                onValueChange = {
                                    val newValue = motionCacheValues[it.roundToInt()]
                                    onMaxMotionArtworkCacheSizeChange(newValue)
                                },
                                steps = motionCacheValues.size - 2,
                                valueRange = 0f..(motionCacheValues.size - 1).toFloat()
                            )
                            val motionCacheProgress = if (maxMotionArtworkCacheSize > 0) {
                                (motionArtworkCacheSize.toFloat() / (maxMotionArtworkCacheSize * 1024 * 1024L)).coerceIn(0f, 1f)
                            } else {
                                0f
                            }
                            LinearProgressIndicator(
                                progress = { motionCacheProgress },
                                modifier = Modifier.fillMaxWidth(),
                                strokeCap = StrokeCap.Round
                            )
                            Spacer(modifier = Modifier.padding(2.dp))
                            Text(
                                text = if (maxMotionArtworkCacheSize == -1) {
                                    formatFileSize(motionArtworkCacheSize)
                                } else {
                                    "${formatFileSize(motionArtworkCacheSize)} / ${formatFileSize(maxMotionArtworkCacheSize * 1024 * 1024L)}"
                                },
                                style = MaterialTheme.typography.bodyMedium,
                            )
                        }
                    }
                ),
                Material3SettingsItem(
                    icon = painterResource(R.drawable.clear_all),
                    title = { Text(stringResource(R.string.clear_motion_artwork_cache)) },
                    searchKey = R.string.clear_motion_artwork_cache,
                    onClick = { clearMotionArtworkCacheDialog = true }
                )
            )
        )

        ExpressiveSettingGroup(
            title = stringResource(R.string.music_video_cache),
            items = listOf(
                Material3SettingsItem(
                    icon = painterResource(R.drawable.cached),
                    title = { Text(stringResource(R.string.max_music_video_cache_size)) },
                    searchKey = R.string.max_music_video_cache_size,
                    description = {
                        val musicVideoCacheValues = remember { listOf(0, 512, 1024, 2048, 4096, 8192, -1) }
                        Column {
                            Text(
                                text = when (maxMusicVideoCacheSize) {
                                    0 -> stringResource(R.string.disable)
                                    -1 -> stringResource(R.string.unlimited)
                                    else -> formatFileSize(maxMusicVideoCacheSize * 1024 * 1024L)
                                }
                            )
                            Slider(
                                value = musicVideoCacheValues.indexOf(maxMusicVideoCacheSize).coerceAtLeast(0).toFloat(),
                                onValueChange = {
                                    val newValue = musicVideoCacheValues[it.roundToInt()]
                                    val newLimitInBytes = if (newValue == -1) {
                                        Long.MAX_VALUE
                                    } else {
                                        newValue * 1024 * 1024L
                                    }
                                    if (newLimitInBytes < musicVideoCacheSize) {
                                        cacheUsage = musicVideoCacheSize
                                        cacheType = musicVideoCacheString
                                        onConfirmAction = { onMaxMusicVideoCacheSizeChange(newValue) }
                                        showCacheWarningDialog = true
                                    } else {
                                        onMaxMusicVideoCacheSizeChange(newValue)
                                    }
                                },
                                steps = musicVideoCacheValues.size - 2,
                                valueRange = 0f..(musicVideoCacheValues.size - 1).toFloat()
                            )
                            val musicVideoCacheProgress = if (maxMusicVideoCacheSize > 0) {
                                (musicVideoCacheSize.toFloat() / (maxMusicVideoCacheSize * 1024 * 1024L)).coerceIn(0f, 1f)
                            } else {
                                0f
                            }
                            LinearProgressIndicator(
                                progress = { musicVideoCacheProgress },
                                modifier = Modifier.fillMaxWidth(),
                                strokeCap = StrokeCap.Round
                            )
                            Spacer(modifier = Modifier.padding(2.dp))
                            Text(
                                text = if (maxMusicVideoCacheSize == -1) {
                                    formatFileSize(musicVideoCacheSize)
                                } else {
                                    "${formatFileSize(musicVideoCacheSize)} / ${formatFileSize(maxMusicVideoCacheSize * 1024 * 1024L)}"
                                },
                                style = MaterialTheme.typography.bodyMedium,
                            )
                        }
                    }
                ),
                Material3SettingsItem(
                    icon = painterResource(R.drawable.clear_all),
                    title = { Text(stringResource(R.string.clear_music_video_cache)) },
                    searchKey = R.string.clear_music_video_cache,
                    onClick = { clearMusicVideoCacheDialog = true }
                )
            )
        )

        ExpressiveSettingGroup(
            title = stringResource(R.string.image_cache),
            items = listOf(
                Material3SettingsItem(
                    icon = painterResource(R.drawable.manage_search),
                    title = { Text(stringResource(R.string.max_image_cache_size)) },
                    searchKey = R.string.max_image_cache_size,
                    description = {
                        val imageCacheValues =
                            remember { listOf(0, 128, 256, 512, 1024, 2048, 4096, 8192) }
                        Column {
                            Text(
                                text = when (maxImageCacheSize) {
                                    0 -> stringResource(R.string.disable)
                                    else -> formatFileSize(maxImageCacheSize * 1024 * 1024L)
                                }
                            )
                            Slider(
                                value = imageCacheValues.indexOf(maxImageCacheSize).toFloat(),
                                onValueChange = {
                                    val newValue = imageCacheValues[it.roundToInt()]
                                    val newLimitInBytes = newValue * 1024 * 1024L

                                    if (newLimitInBytes < imageCacheSize) {
                                        cacheUsage = imageCacheSize
                                        cacheType = imageCacheString
                                        onConfirmAction = { onMaxImageCacheSizeChange(newValue) }
                                        showCacheWarningDialog = true
                                    } else {
                                        onMaxImageCacheSizeChange(newValue)
                                    }
                                },
                                steps = imageCacheValues.size - 2,
                                valueRange = 0f..(imageCacheValues.size - 1).toFloat()
                            )
                            LinearProgressIndicator(
                                progress = { imageCacheProgress },
                                modifier = Modifier.fillMaxWidth(),
                                strokeCap = StrokeCap.Round
                            )
                            Spacer(modifier = Modifier.padding(2.dp))
                            Text(
                                text = "${formatFileSize(imageCacheSize)} / ${
                                    formatFileSize(
                                        maxImageCacheSize * 1024 * 1024L
                                    )
                                }",
                                style = MaterialTheme.typography.bodyMedium,
                            )
                        }
                    }
                ),
                Material3SettingsItem(
                    icon = painterResource(R.drawable.clear_all),
                    title = { Text(stringResource(R.string.clear_image_cache)) },
                    searchKey = R.string.clear_image_cache,
                    onClick = {
                        android.util.Log.d("StorageSettings", "Clear image cache button clicked!")
                        clearImageCacheDialog = true
                    }
                )
            )
        )
        Spacer(Modifier.padding(bottom = 30.dp))
    }

    TopAppBar(
        title = { Text(stringResource(R.string.storage)) },
        navigationIcon = {
            IconButton(
                onClick = navController::navigateUp,
                onLongClick = navController::backToMain,
            ) {
                Icon(
                    painterResource(R.drawable.arrow_back),
                    contentDescription = null,
                )
            }
        }
    )
}
