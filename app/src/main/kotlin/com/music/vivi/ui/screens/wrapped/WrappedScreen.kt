/**
 * vivimusic Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.music.vivi.ui.screens.wrapped

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import kotlin.math.absoluteValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.navigation.NavController
import com.music.vivi.R
import com.music.vivi.ui.screens.wrapped.components.WrappedBackground
import com.music.vivi.ui.screens.wrapped.pages.ConclusionPage
import com.music.vivi.ui.screens.wrapped.pages.PlaylistPage
import com.music.vivi.ui.screens.wrapped.pages.WrappedIntro
import com.music.vivi.ui.screens.wrapped.pages.WrappedMinutesScreen
import com.music.vivi.ui.screens.wrapped.pages.WrappedMinutesTease
import com.music.vivi.ui.screens.wrapped.pages.WrappedTop5AlbumsScreen
import com.music.vivi.ui.screens.wrapped.pages.WrappedTop5ArtistsScreen
import com.music.vivi.ui.screens.wrapped.pages.WrappedTop5SongsScreen
import com.music.vivi.ui.screens.wrapped.pages.WrappedTopAlbumScreen
import com.music.vivi.ui.screens.wrapped.pages.WrappedTopArtistScreen
import com.music.vivi.ui.screens.wrapped.pages.WrappedTopSongScreen
import com.music.vivi.ui.screens.wrapped.pages.WrappedTotalAlbumsScreen
import com.music.vivi.ui.screens.wrapped.pages.WrappedTotalArtistsScreen
import com.music.vivi.ui.screens.wrapped.pages.WrappedTotalSongsScreen
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch

sealed class WrappedScreenType {
    object Welcome : WrappedScreenType()
    object MinutesTease : WrappedScreenType()
    object MinutesReveal : WrappedScreenType()
    object TotalSongs : WrappedScreenType()
    object TopSongReveal : WrappedScreenType()
    object Top5Songs : WrappedScreenType()
    object TotalAlbums : WrappedScreenType()
    object TopAlbumReveal : WrappedScreenType()
    object Top5Albums : WrappedScreenType()
    object TotalArtists : WrappedScreenType()
    object TopArtistReveal : WrappedScreenType()
    object Top5Artists : WrappedScreenType()
    object Playlist : WrappedScreenType()
    object Conclusion : WrappedScreenType()
}

private data class ChapterPalette(val accent: Color, val secondary: Color)

private fun paletteForScreen(screen: WrappedScreenType): ChapterPalette = when (screen) {
    WrappedScreenType.Welcome,
    WrappedScreenType.Conclusion -> ChapterPalette(Color(0xFF0EA5E9), Color(0xFFFB7185))
    WrappedScreenType.MinutesTease,
    WrappedScreenType.MinutesReveal -> ChapterPalette(Color(0xFFE11D48), Color(0xFFF59E0B))
    WrappedScreenType.TotalSongs,
    WrappedScreenType.TopSongReveal,
    WrappedScreenType.Top5Songs -> ChapterPalette(Color(0xFF22C55E), Color(0xFF14B8A6))
    WrappedScreenType.TotalAlbums,
    WrappedScreenType.TopAlbumReveal,
    WrappedScreenType.Top5Albums -> ChapterPalette(Color(0xFF2563EB), Color(0xFF38BDF8))
    WrappedScreenType.TotalArtists,
    WrappedScreenType.TopArtistReveal,
    WrappedScreenType.Top5Artists -> ChapterPalette(Color(0xFFF97316), Color(0xFFF43F5E))
    WrappedScreenType.Playlist -> ChapterPalette(Color(0xFF06B6D4), Color(0xFF10B981))
}

@Composable
fun WrappedScreen(navController: NavController) {
    val context = LocalContext.current
    val manager = remember { provideWrappedManager(context) }

    CompositionLocalProvider(LocalWrappedManager provides manager) {
        WrappedScreenContent(navController = navController)
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun WrappedScreenContent(navController: NavController) {
    val onClose: () -> Unit = {
        navController.previousBackStackEntry?.savedStateHandle?.set("wrapped_seen", true)
        navController.popBackStack()
    }
    BackHandler(onBack = onClose)

    val messagePairSaver = Saver<MessagePair, List<Any>>(
        save = { listOf(it.range.first, it.range.last, it.tease, it.reveal) },
        restore = {
            MessagePair(
                range = (it[0] as Long)..(it[1] as Long),
                tease = it[2] as String,
                reveal = it[3] as String
            )
        }
    )
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val manager = LocalWrappedManager.current
    val audioService = remember { WrappedAudioService(view.context) }
    val lifecycleOwner = LocalLifecycleOwner.current

    DisposableEffect(Unit) {
        val window = (view.context as android.app.Activity).window
        val insetsController = WindowCompat.getInsetsController(window, view)
        insetsController.hide(WindowInsetsCompat.Type.systemBars())

        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE -> audioService.pause()
                Lifecycle.Event.ON_RESUME -> audioService.resume()
                else -> {}
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)

        onDispose {
            insetsController.show(WindowInsetsCompat.Type.systemBars())
            lifecycleOwner.lifecycle.removeObserver(observer)
            audioService.release()
        }
    }

    val screens = remember {
        listOf(
            WrappedScreenType.Welcome,
            WrappedScreenType.MinutesTease,
            WrappedScreenType.MinutesReveal,
            WrappedScreenType.TotalSongs,
            WrappedScreenType.TopSongReveal,
            WrappedScreenType.Top5Songs,
            WrappedScreenType.TotalAlbums,
            WrappedScreenType.TopAlbumReveal,
            WrappedScreenType.Top5Albums,
            WrappedScreenType.TotalArtists,
            WrappedScreenType.TopArtistReveal,
            WrappedScreenType.Top5Artists,
            WrappedScreenType.Playlist,
            WrappedScreenType.Conclusion
        )
    }
    val pagerState = rememberPagerState(pageCount = { screens.size })
    val state by manager.state.collectAsState()
    val isMuted by audioService.isMuted.collectAsState()
    val messagePair = rememberSaveable(state.totalMinutes, saver = messagePairSaver) {
        WrappedRepository.getMessage(state.totalMinutes)
    }

    LaunchedEffect(Unit) {
        manager.prepare()
    }

    LaunchedEffect(state.trackMap) {
        if (state.trackMap.isNotEmpty()) {
            audioService.prefetchTracks(state.trackMap.values)
        }
    }

    LaunchedEffect(pagerState, state.trackMap) {
        if (state.trackMap.isEmpty()) return@LaunchedEffect

        snapshotFlow { pagerState.currentPage }.distinctUntilChanged().collect { page ->
            val screen = screens.getOrNull(page)
            val currentTrack = state.trackMap[screen]
            audioService.playTrack(currentTrack)

            val nextTrack = screens.drop(page + 1)
                .mapNotNull { state.trackMap[it] }
                .firstOrNull { it != currentTrack }
            if (nextTrack != null) {
                audioService.preloadNext(nextTrack)
            }
        }
    }

    val settledPage = pagerState.settledPage
    val currentScreen = screens[pagerState.currentPage]
    val settledScreen = screens[settledPage]
    val palette = paletteForScreen(currentScreen)
    val slideSpec = remember { tween<Float>(520, easing = FastOutSlowInEasing) }
    var isPaused by remember { mutableStateOf(false) }
    val activeProgress = remember(settledPage) { Animatable(0f) }

    val shouldAutoAdvance = settledScreen !is WrappedScreenType.Welcome &&
        settledScreen !is WrappedScreenType.MinutesTease &&
        settledScreen !is WrappedScreenType.Playlist &&
        settledScreen !is WrappedScreenType.Conclusion

    LaunchedEffect(settledPage, isPaused) {
        if (!shouldAutoAdvance || isPaused) return@LaunchedEffect

        val remainingMs = ((1f - activeProgress.value) * 5000f).toInt().coerceAtLeast(1)
        activeProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = remainingMs, easing = LinearEasing)
        )
        if (activeProgress.value >= 1f && settledPage < screens.lastIndex) {
            pagerState.animateScrollToPage(settledPage + 1, animationSpec = slideSpec)
        }
    }

    WrappedBackground(
        accentColor = palette.accent,
        secondaryColor = palette.secondary
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(screens.size) {
                    detectTapGestures(
                        onPress = {
                            isPaused = true
                            try {
                                tryAwaitRelease()
                            } finally {
                                isPaused = false
                            }
                        },
                        onTap = { offset ->
                            val page = pagerState.currentPage
                            if (offset.x < size.width * 0.3f) {
                                if (page > 0) {
                                    scope.launch { pagerState.animateScrollToPage(page - 1, animationSpec = slideSpec) }
                                }
                            } else if (offset.x > size.width * 0.7f) {
                                if (page < screens.lastIndex) {
                                    scope.launch { pagerState.animateScrollToPage(page + 1, animationSpec = slideSpec) }
                                }
                            }
                        }
                    )
                }
        ) {
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxSize()
            ) { page ->
                val isVisible = pagerState.currentPage == page
                val pageOffset = ((pagerState.currentPage - page) + pagerState.currentPageOffsetFraction).absoluteValue.coerceIn(0f, 1f)
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            val scale = 1f - (pageOffset * 0.06f)
                            scaleX = scale
                            scaleY = scale
                            alpha = 1f - (pageOffset * 0.35f)
                        }
                ) {
                    when (screens[page]) {
                        is WrappedScreenType.Welcome -> WrappedIntro {
                            scope.launch { pagerState.animateScrollToPage(1, animationSpec = slideSpec) }
                        }
                        is WrappedScreenType.MinutesTease -> WrappedMinutesTease(
                            messagePair = messagePair,
                            onNavigateForward = {
                                if (pagerState.currentPage == screens.indexOf(WrappedScreenType.MinutesTease)) {
                                    scope.launch { pagerState.animateScrollToPage(2, animationSpec = slideSpec) }
                                }
                            },
                            isDataReady = state.isDataReady,
                            isVisible = isVisible
                        )
                        is WrappedScreenType.MinutesReveal -> WrappedMinutesScreen(
                            messagePair = messagePair,
                            totalMinutes = state.totalMinutes,
                            isVisible = isVisible
                        )
                        is WrappedScreenType.TotalSongs -> WrappedTotalSongsScreen(
                            uniqueSongCount = state.uniqueSongCount,
                            isVisible = isVisible
                        )
                        is WrappedScreenType.TopSongReveal -> WrappedTopSongScreen(
                            topSong = state.topSongs.firstOrNull(),
                            isVisible = isVisible
                        )
                        is WrappedScreenType.Top5Songs -> WrappedTop5SongsScreen(
                            topSongs = state.topSongs.take(5),
                            isVisible = isVisible
                        )
                        is WrappedScreenType.TotalAlbums -> WrappedTotalAlbumsScreen(
                            uniqueAlbumCount = state.totalAlbums,
                            isVisible = isVisible
                        )
                        is WrappedScreenType.TopAlbumReveal -> WrappedTopAlbumScreen(
                            topAlbum = state.topAlbum,
                            isVisible = isVisible
                        )
                        is WrappedScreenType.Top5Albums -> WrappedTop5AlbumsScreen(
                            topAlbums = state.top5Albums,
                            isVisible = isVisible
                        )
                        is WrappedScreenType.TotalArtists -> WrappedTotalArtistsScreen(
                            uniqueArtistCount = state.uniqueArtistCount,
                            isVisible = isVisible
                        )
                        is WrappedScreenType.TopArtistReveal -> WrappedTopArtistScreen(
                            topArtist = state.topArtists.firstOrNull(),
                            isVisible = isVisible
                        )
                        is WrappedScreenType.Top5Artists -> WrappedTop5ArtistsScreen(
                            topArtists = state.topArtists,
                            isVisible = isVisible
                        )
                        is WrappedScreenType.Playlist -> PlaylistPage(isVisible = isVisible)
                        is WrappedScreenType.Conclusion -> ConclusionPage(
                            state = state,
                            isVisible = isVisible,
                            onClose = onClose
                        )
                    }
                }
            }

            // Story Chrome: Segmented Progress Bar + Floating Pill Header
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter)
                    .safeDrawingPadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                StoryProgressBar(
                    totalSteps = screens.size,
                    currentStep = settledPage,
                    currentStepProgress = if (shouldAutoAdvance) activeProgress.value else 1f
                )
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = CircleShape,
                        color = Color.Black.copy(alpha = 0.35f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f))
                    ) {
                        Text(
                            text = "${WrappedConstants.YEAR}",
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                            style = MaterialTheme.typography.labelLarge.copy(
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.sp
                            )
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Surface(
                            shape = CircleShape,
                            color = Color.Black.copy(alpha = 0.35f),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f))
                        ) {
                            IconButton(
                                onClick = { audioService.toggleMute() },
                                modifier = Modifier.size(38.dp)
                            ) {
                                val icon = if (isMuted) R.drawable.volume_off else R.drawable.volume_up
                                Icon(
                                    painter = painterResource(icon),
                                    contentDescription = "Mute",
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }

                        Surface(
                            shape = CircleShape,
                            color = Color.Black.copy(alpha = 0.35f),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f))
                        ) {
                            IconButton(
                                onClick = onClose,
                                modifier = Modifier.size(38.dp)
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.close),
                                    contentDescription = "Close",
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StoryProgressBar(
    totalSteps: Int,
    currentStep: Int,
    currentStepProgress: Float
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        for (index in 0 until totalSteps) {
            val fillFraction = when {
                index < currentStep -> 1f
                index == currentStep -> currentStepProgress.coerceIn(0f, 1f)
                else -> 0f
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(3.dp)
                    .clip(RoundedCornerShape(50))
                    .background(Color.White.copy(alpha = 0.25f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            scaleX = fillFraction
                            transformOrigin = TransformOrigin(0f, 0.5f)
                        }
                        .background(Color.White)
                )
            }
        }
    }
}
