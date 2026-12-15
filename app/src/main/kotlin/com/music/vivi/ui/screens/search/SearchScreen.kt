/**
 * vivimusic Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.music.vivi.ui.screens.search

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.widget.Toast
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SearchBar
import androidx.compose.material3.SearchBarDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.core.content.ContextCompat
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ViewModelStoreOwner
import androidx.navigation.NavController
import coil3.compose.SubcomposeAsyncImage
import com.music.innertube.models.PlaylistItem
import com.music.innertube.models.SongItem
import com.music.innertube.models.WatchEndpoint
import com.music.innertube.pages.ChartsPage
import com.music.innertube.utils.YouTubeUrlParser
import com.music.vivi.LocalDatabase
import com.music.vivi.LocalIsPlayerExpanded
import com.music.vivi.LocalPlayerAwareWindowInsets
import com.music.vivi.LocalPlayerConnection
import com.music.vivi.R
import com.music.vivi.constants.PauseSearchHistoryKey
import com.music.vivi.constants.SearchSource
import com.music.vivi.db.entities.SearchHistory
import com.music.vivi.models.toMediaMetadata
import com.music.vivi.playback.queues.YouTubeQueue
import com.music.vivi.ui.component.LocalMenuState
import com.music.vivi.ui.component.NavigationTitle
import com.music.vivi.ui.component.YouTubeGridItem
import com.music.vivi.ui.component.shimmer.ListItemPlaceHolder
import com.music.vivi.ui.component.shimmer.ShimmerHost
import com.music.vivi.ui.menu.YouTubeAlbumMenu
import com.music.vivi.ui.menu.YouTubePlaylistMenu
import com.music.vivi.ui.screens.NetworkReload
import com.music.vivi.ui.utils.resize
import com.music.vivi.utils.listItemShape
import com.music.vivi.utils.rememberPreference
import com.music.vivi.viewmodels.ChartsViewModel
import com.music.vivi.viewmodels.NewReleaseViewModel
import android.os.SystemClock
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.net.URLEncoder
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.toShape
import androidx.compose.ui.text.font.FontWeight

import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class, ExperimentalFoundationApi::class)
@Composable
fun SearchScreen(
    navController: NavController,
    pureBlack: Boolean,
    chartsViewModel: ChartsViewModel = hiltViewModel(LocalActivity.current as ViewModelStoreOwner),
    newReleaseViewModel: NewReleaseViewModel = hiltViewModel(LocalActivity.current as ViewModelStoreOwner),
) {
    val context = LocalContext.current
    val database = LocalDatabase.current
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val isPlayerExpanded = LocalIsPlayerExpanded.current
    val playerConnection = LocalPlayerConnection.current
    val menuState = LocalMenuState.current
    val haptic = LocalHapticFeedback.current
    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    val coroutineScope = rememberCoroutineScope()

    val isPlaying by (playerConnection?.isEffectivelyPlaying ?: kotlinx.coroutines.flow.MutableStateFlow(false)).collectAsState()
    val mediaMetadata by (playerConnection?.mediaMetadata ?: kotlinx.coroutines.flow.MutableStateFlow(null)).collectAsState()

    val chartsPage by chartsViewModel.chartsPage.collectAsState()
    val isChartsLoading by chartsViewModel.isLoading.collectAsState()
    val chartsError by chartsViewModel.error.collectAsState()
    val newReleaseAlbums by newReleaseViewModel.newReleaseAlbums.collectAsState()

    val suggestionSongs = remember(chartsPage) {
        val sections = chartsPage?.sections.orEmpty()
        val prioritized = sections.filter {
            it.chartType == ChartsPage.ChartType.TOP || it.chartType == ChartsPage.ChartType.TRENDING
        }
        (prioritized.ifEmpty { sections })
            .flatMap { it.items }
            .filterIsInstance<SongItem>()
            .distinctBy { it.id }
            .take(50)
    }

    NetworkReload(
        onReload = {
            if (chartsPage == null) {
                chartsViewModel.loadCharts()
            }
        }
    )

    var query by rememberSaveable(stateSaver = TextFieldValue.Saver) {
        mutableStateOf(TextFieldValue())
    }
    val pauseSearchHistory by rememberPreference(PauseSearchHistoryKey, defaultValue = false)
    var isFirstLaunch by rememberSaveable { mutableStateOf(true) }

    var searchActive by rememberSaveable { mutableStateOf(false) }
    var isNavigatingToResults by remember { mutableStateOf(false) }
    var lastSubmittedQuery by remember { mutableStateOf("") }
    var lastSubmittedAtMs by remember { mutableStateOf(0L) }
    var clearFocusRequestCount by remember { mutableIntStateOf(0) }
    var pendingSubmittedQuery by remember { mutableStateOf<String?>(null) }

    var showVoiceSheet by remember { mutableStateOf(false) }
    var voiceTranscript by remember { mutableStateOf("") }
    var isListening by remember { mutableStateOf(false) }
    var voiceError by remember { mutableStateOf<String?>(null) }
    var voiceAttempt by remember { mutableStateOf(0) }

    val searchBarHorizontalPadding by animateDpAsState(
        targetValue = if (searchActive) 0.dp else 16.dp,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "SearchBarHorizontalPadding"
    )
    val searchBarVerticalPadding by animateDpAsState(
        targetValue = if (searchActive) 0.dp else 8.dp,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "SearchBarVerticalPadding"
    )

    LaunchedEffect(clearFocusRequestCount) {
        if (clearFocusRequestCount > 0) {
            keyboardController?.hide()
            runCatching { focusManager.clearFocus() }
        }
    }

    LaunchedEffect(pendingSubmittedQuery) {
        val searchQuery = pendingSubmittedQuery ?: return@LaunchedEffect
        pendingSubmittedQuery = null

        keyboardController?.hide()
        runCatching { focusManager.clearFocus() }
        kotlinx.coroutines.yield()

        when (val parsedUrl = runCatching { YouTubeUrlParser.parse(searchQuery) }.getOrNull()) {
            is YouTubeUrlParser.ParsedUrl.Video -> {
                playerConnection?.playQueue(
                    YouTubeQueue(
                        WatchEndpoint(videoId = parsedUrl.id),
                    ),
                )
            }

            is YouTubeUrlParser.ParsedUrl.Artist -> {
                navController.navigate("artist/${parsedUrl.id}")
            }

            null -> {
                navController.navigate("search/${URLEncoder.encode(searchQuery, "UTF-8")}")
            }
        }

        delay(500L)
        isNavigatingToResults = false
    }

    val submitSearch: (String) -> Unit = remember(pauseSearchHistory) {
        { rawQuery ->
            val searchQuery = rawQuery.trim()
            val now = SystemClock.uptimeMillis()
            val isDuplicateSubmit =
                searchQuery == lastSubmittedQuery && (now - lastSubmittedAtMs) < 400L

            if (searchQuery.isNotEmpty() && !isDuplicateSubmit) {
                lastSubmittedQuery = searchQuery
                lastSubmittedAtMs = now
                isNavigatingToResults = true
                // Collapse SearchBar and defer focus clearing + navigation out of the synchronous
                // IME/onFocusChanged callback so Compose FocusTransactionManager and NavHost
                // do not collide during teardown.
                searchActive = false
                query = TextFieldValue("")
                keyboardController?.hide()

                if (!pauseSearchHistory) {
                    database.query {
                        insert(SearchHistory(query = searchQuery))
                    }
                }

                pendingSubmittedQuery = searchQuery
            }
        }
    }

    val beginVoiceListening: () -> Unit = {
        if (SpeechRecognizer.isRecognitionAvailable(context)) {
            voiceTranscript = ""
            voiceError = null
            isListening = true
            voiceAttempt++
            showVoiceSheet = true
        } else {
            Toast.makeText(context, R.string.voice_search_not_available, Toast.LENGTH_SHORT).show()
        }
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            beginVoiceListening()
        } else {
            Toast.makeText(context, R.string.voice_search_permission_denied, Toast.LENGTH_SHORT).show()
        }
    }

    Scaffold(
        topBar = {
            Row(
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(3.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        horizontal = searchBarHorizontalPadding.coerceAtLeast(0.dp),
                        vertical = searchBarVerticalPadding.coerceAtLeast(0.dp),
                    )
            ) {
                SearchBar(
                    query = query.text,
                    onQueryChange = { query = TextFieldValue(it) },
                    onSearch = { submitSearch(it) },
                    active = searchActive,
                    onActiveChange = { nextActive ->
                        if (nextActive && isNavigatingToResults) {
                            keyboardController?.hide()
                            clearFocusRequestCount++
                        } else {
                            searchActive = nextActive
                            if (!nextActive) {
                                keyboardController?.hide()
                                clearFocusRequestCount++
                            }
                        }
                    },
                    shape = if (searchActive) {
                        SearchBarDefaults.inputFieldShape
                    } else {
                        RoundedCornerShape(topStart = 28.dp, bottomStart = 28.dp, topEnd = 6.dp, bottomEnd = 6.dp)
                    },
                    placeholder = {
                        DynamicSearchPlaceholder(
                            searchSource = SearchSource.ONLINE,
                            style = TextStyle(
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                                fontSize = 16.sp
                            )
                        )
                    },
                    leadingIcon = {
                        IconButton(onClick = {
                            if (searchActive) {
                                searchActive = false
                                keyboardController?.hide()
                                clearFocusRequestCount++
                                query = TextFieldValue("") // Clear text when dismissing search
                            } else {
                                isNavigatingToResults = false
                                searchActive = true // Focus search instead of navigating back
                            }
                        }) {
                            Icon(
                                painter = painterResource(if (searchActive) R.drawable.arrow_back else R.drawable.search),
                                contentDescription = if (searchActive) stringResource(R.string.dismiss) else null,
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    },
                    trailingIcon = {
                        if (searchActive && query.text.isNotEmpty()) {
                            IconButton(onClick = { query = TextFieldValue("") }) {
                                Icon(
                                    painter = painterResource(R.drawable.close),
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    },
                    colors = SearchBarDefaults.colors(
                        containerColor = if (pureBlack) MaterialTheme.colorScheme.primary.copy(alpha = 0.15f) else MaterialTheme.colorScheme.surfaceContainerHigh
                    ),
                    modifier = Modifier.weight(1f)
                ) {
                    OnlineSearchScreen(
                        query = query.text,
                        onQueryChange = { query = it },
                        navController = navController,
                        onSearch = { submitSearch(it) },
                        onDismiss = {
                            searchActive = false
                            keyboardController?.hide()
                            clearFocusRequestCount++
                        },
                        pureBlack = pureBlack
                    )
                }

                AnimatedVisibility(
                    visible = !searchActive,
                    enter = fadeIn() + expandHorizontally(),
                    exit = fadeOut() + shrinkHorizontally()
                ) {
                    Surface(
                        onClick = {
                            if (query.text.isNotEmpty()) {
                                query = TextFieldValue("")
                            } else if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
                                beginVoiceListening()
                            } else {
                                micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            }
                        },
                        shape = RoundedCornerShape(topStart = 6.dp, bottomStart = 6.dp, topEnd = 28.dp, bottomEnd = 28.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier
                            .windowInsetsPadding(SearchBarDefaults.windowInsets.only(WindowInsetsSides.Top))
                            .size(SearchBarDefaults.InputFieldHeight)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                painter = painterResource(if (query.text.isNotEmpty()) R.drawable.close else R.drawable.mic),
                                contentDescription = if (query.text.isNotEmpty()) null else stringResource(R.string.voice_search)
                            )
                        }
                    }
                }
            }
        },
        containerColor = if (pureBlack) Color.Black else MaterialTheme.colorScheme.background
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .padding(top = paddingValues.calculateTopPadding())
                .fillMaxSize()
        ) {
            if (!searchActive) {
                val bottomPadding = LocalPlayerAwareWindowInsets.current.asPaddingValues().calculateBottomPadding()
                val pullToRefreshState = rememberPullToRefreshState()
                val isRefreshing = isChartsLoading && suggestionSongs.isNotEmpty()

                PullToRefreshBox(
                    isRefreshing = isRefreshing,
                    onRefresh = { chartsViewModel.loadCharts() },
                    state = pullToRefreshState,
                    indicator = {
                        PullToRefreshDefaults.LoadingIndicator(
                            state = pullToRefreshState,
                            isRefreshing = isRefreshing,
                            modifier = Modifier.align(Alignment.TopCenter),
                        )
                    },
                    modifier = Modifier.fillMaxSize(),
                ) {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(
                            top = 16.dp,
                            bottom = bottomPadding + 16.dp,
                        ),
                    ) {
                        if (isChartsLoading && suggestionSongs.isEmpty()) {
                            item(key = "suggestions_skeleton") {
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(2.dp),
                                    modifier = Modifier.padding(horizontal = 16.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(listItemShape(index = 0, count = 2))
                                            .background(MaterialTheme.colorScheme.surfaceContainer)
                                            .padding(16.dp),
                                    ) {
                                        Text(
                                            text = stringResource(R.string.suggestions),
                                            style = MaterialTheme.typography.titleLarge,
                                            color = Color.Transparent,
                                            modifier = Modifier.background(
                                                MaterialTheme.colorScheme.onSurface.copy(alpha = 0.2f),
                                                MaterialTheme.shapes.extraSmall,
                                            ),
                                        )
                                    }
                                    ShimmerHost(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(listItemShape(index = 1, count = 2))
                                            .background(MaterialTheme.colorScheme.surfaceContainer),
                                    ) {
                                        for (i in 0 until 5) {
                                            ListItemPlaceHolder(modifier = Modifier.fillMaxWidth())
                                        }
                                    }
                                }
                            }
                        } else if (suggestionSongs.isNotEmpty()) {
                            item(key = "suggestions_songs") {
                                val pageCount = (suggestionSongs.size + 4) / 5
                                val pagerState = rememberPagerState(pageCount = { pageCount })

                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(listItemShape(index = 0, count = 2))
                                            .background(MaterialTheme.colorScheme.surfaceContainer)
                                            .padding(16.dp),
                                    ) {
                                        Text(
                                            text = stringResource(R.string.suggestions),
                                            style = MaterialTheme.typography.titleLarge,
                                        )
                                    }

                                    Spacer(modifier = Modifier.height(2.dp))

                                    HorizontalPager(
                                        state = pagerState,
                                        verticalAlignment = Alignment.Top,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .animateContentSize(tween(300, easing = FastOutSlowInEasing)),
                                    ) { page ->
                                        val startIdx = page * 5
                                        val endIdx = minOf(startIdx + 5, suggestionSongs.size)
                                        val pageSize = endIdx - startIdx

                                        Column(
                                            verticalArrangement = Arrangement.spacedBy(2.dp),
                                            modifier = Modifier.fillMaxWidth(),
                                        ) {
                                            for (offset in 0 until pageSize) {
                                                val globalIndex = startIdx + offset
                                                val song = suggestionSongs[globalIndex]
                                                // Offset index by 1 because the header sits above as the top-curved item.
                                                val shape = listItemShape(
                                                    index = offset + 1,
                                                    count = pageSize + 1,
                                                )

                                                Surface(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    shape = shape,
                                                    color = MaterialTheme.colorScheme.surfaceContainer,
                                                ) {
                                                    ListItem(
                                                        modifier = Modifier.clickable {
                                                            playerConnection?.playQueue(
                                                                YouTubeQueue.radio(song.toMediaMetadata())
                                                            )
                                                        },
                                                        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                                                        overlineContent = {
                                                            Text(
                                                                text = "#${globalIndex + 1}",
                                                                color = MaterialTheme.colorScheme.primary,
                                                                fontWeight = FontWeight.Bold,
                                                            )
                                                        },
                                                        headlineContent = {
                                                            Text(
                                                                text = song.title,
                                                                maxLines = 1,
                                                                modifier = Modifier.basicMarquee(),
                                                            )
                                                        },
                                                        supportingContent = {
                                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                                if (song.explicit) {
                                                                    Icon(
                                                                        painter = painterResource(R.drawable.explicit),
                                                                        contentDescription = null,
                                                                        modifier = Modifier
                                                                            .size(16.dp)
                                                                            .padding(end = 4.dp),
                                                                    )
                                                                }
                                                                Text(
                                                                    text = song.artists.joinToString { it.name },
                                                                    maxLines = 1,
                                                                    modifier = Modifier.basicMarquee(),
                                                                )
                                                            }
                                                        },
                                                        trailingContent = {
                                                            SubcomposeAsyncImage(
                                                                model = song.thumbnail.resize(544, 544),
                                                                contentDescription = song.title,
                                                                contentScale = ContentScale.Crop,
                                                                loading = {
                                                                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                                                        LoadingIndicator()
                                                                    }
                                                                },
                                                                modifier = Modifier
                                                                    .size(56.dp)
                                                                    .clip(RoundedCornerShape(6.dp)),
                                                            )
                                                        },
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    if (pagerState.pageCount > 1) {
                                        Spacer(modifier = Modifier.height(12.dp))
                                        Box(
                                            modifier = Modifier.fillMaxWidth(),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(2.dp),
                                            ) {
                                                Surface(
                                                    onClick = {
                                                        coroutineScope.launch {
                                                            pagerState.animateScrollToPage(pagerState.currentPage - 1)
                                                        }
                                                    },
                                                    enabled = pagerState.currentPage > 0,
                                                    shape = RoundedCornerShape(topStart = 12.dp, bottomStart = 12.dp, topEnd = 4.dp, bottomEnd = 4.dp),
                                                    color = MaterialTheme.colorScheme.surfaceContainer,
                                                    contentColor = if (pagerState.currentPage > 0) {
                                                        MaterialTheme.colorScheme.onSurface
                                                    } else {
                                                        MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                                                    },
                                                    modifier = Modifier.size(48.dp),
                                                ) {
                                                    Box(contentAlignment = Alignment.Center) {
                                                        Icon(painterResource(R.drawable.chevron_leftpx), contentDescription = null)
                                                    }
                                                }
                                                Surface(
                                                    shape = RoundedCornerShape(4.dp),
                                                    color = MaterialTheme.colorScheme.surfaceContainer,
                                                    modifier = Modifier
                                                        .height(48.dp)
                                                        .defaultMinSize(minWidth = 88.dp),
                                                ) {
                                                    Box(
                                                        contentAlignment = Alignment.Center,
                                                        modifier = Modifier.padding(horizontal = 16.dp),
                                                    ) {
                                                        Text(
                                                            text = stringResource(
                                                                R.string.page_indicator,
                                                                pagerState.currentPage + 1,
                                                                pagerState.pageCount,
                                                            ),
                                                            style = MaterialTheme.typography.bodyMedium,
                                                            maxLines = 1,
                                                            softWrap = false,
                                                        )
                                                    }
                                                }
                                                Surface(
                                                    onClick = {
                                                        coroutineScope.launch {
                                                            pagerState.animateScrollToPage(pagerState.currentPage + 1)
                                                        }
                                                    },
                                                    enabled = pagerState.currentPage < pagerState.pageCount - 1,
                                                    shape = RoundedCornerShape(topStart = 4.dp, bottomStart = 4.dp, topEnd = 12.dp, bottomEnd = 12.dp),
                                                    color = MaterialTheme.colorScheme.surfaceContainer,
                                                    contentColor = if (pagerState.currentPage < pagerState.pageCount - 1) {
                                                        MaterialTheme.colorScheme.onSurface
                                                    } else {
                                                        MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                                                    },
                                                    modifier = Modifier.size(48.dp),
                                                ) {
                                                    Box(contentAlignment = Alignment.Center) {
                                                        Icon(painterResource(R.drawable.chevron_right_px), contentDescription = null)
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            if (newReleaseAlbums.isNotEmpty()) {
                                item(key = "new_releases_title") {
                                    NavigationTitle(
                                        title = stringResource(R.string.new_release_channel_name),
                                        onClick = { navController.navigate("new_release") },
                                        modifier = Modifier.padding(top = 8.dp),
                                    )
                                }
                                item(key = "new_releases_row") {
                                    LazyRow(
                                        contentPadding = WindowInsets.systemBars
                                            .only(WindowInsetsSides.Horizontal)
                                            .asPaddingValues(),
                                    ) {
                                        items(
                                            items = newReleaseAlbums.distinctBy { it.id },
                                            key = { it.id },
                                        ) { album ->
                                            YouTubeGridItem(
                                                item = album,
                                                isActive = mediaMetadata?.album?.id == album.id,
                                                isPlaying = isPlaying,
                                                coroutineScope = coroutineScope,
                                                modifier = Modifier.combinedClickable(
                                                    onClick = { navController.navigate("album/${album.id}") },
                                                    onLongClick = {
                                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                        menuState.show {
                                                            YouTubeAlbumMenu(
                                                                albumItem = album,
                                                                navController = navController,
                                                                onDismiss = menuState::dismiss,
                                                            )
                                                        }
                                                    },
                                                ),
                                            )
                                        }
                                    }
                                }
                            }

                            chartsPage?.sections.orEmpty().forEachIndexed { sectionIndex, section ->
                                val playlists = section.items.filterIsInstance<PlaylistItem>().distinctBy { it.id }
                                if (playlists.isNotEmpty()) {
                                    item(key = "chart_playlists_title_$sectionIndex") {
                                        NavigationTitle(
                                            title = section.title,
                                            modifier = Modifier.padding(top = 8.dp),
                                        )
                                    }
                                    item(key = "chart_playlists_row_$sectionIndex") {
                                        LazyRow(
                                            contentPadding = WindowInsets.systemBars
                                                .only(WindowInsetsSides.Horizontal)
                                                .asPaddingValues(),
                                        ) {
                                            items(
                                                items = playlists,
                                                key = { it.id },
                                            ) { playlist ->
                                                YouTubeGridItem(
                                                    item = playlist,
                                                    isActive = false,
                                                    isPlaying = isPlaying,
                                                    coroutineScope = coroutineScope,
                                                    modifier = Modifier.combinedClickable(
                                                        onClick = { navController.navigate("online_playlist/${playlist.id}") },
                                                        onLongClick = {
                                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                            menuState.show {
                                                                YouTubePlaylistMenu(
                                                                    playlist = playlist,
                                                                    coroutineScope = coroutineScope,
                                                                    onDismiss = menuState::dismiss,
                                                                )
                                                            }
                                                        },
                                                    ),
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        } else if (!isChartsLoading) {
                            item(key = "suggestions_empty") {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 100.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text(
                                            text = chartsError ?: stringResource(R.string.error_unknown),
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                        Spacer(modifier = Modifier.height(16.dp))
                                        OutlinedButton(onClick = { chartsViewModel.loadCharts() }) {
                                            Text(stringResource(R.string.retry))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showVoiceSheet) {
        DisposableEffect(voiceAttempt) {
            val recognizer = SpeechRecognizer.createSpeechRecognizer(context)
            recognizer.setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) {
                    isListening = true
                    voiceError = null
                }
                override fun onBeginningOfSpeech() {}
                override fun onRmsChanged(rmsdB: Float) {}
                override fun onBufferReceived(buffer: ByteArray?) {}
                override fun onEndOfSpeech() {
                    isListening = false
                }
                override fun onError(error: Int) {
                    isListening = false
                    voiceError = context.getString(R.string.voice_search_no_match)
                }
                override fun onResults(results: Bundle?) {
                    isListening = false
                    val spoken = results
                        ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        ?.firstOrNull { it.isNotBlank() }
                    if (!spoken.isNullOrBlank()) {
                        showVoiceSheet = false
                        submitSearch(spoken)
                    } else {
                        voiceError = context.getString(R.string.voice_search_no_match)
                    }
                }
                override fun onPartialResults(partialResults: Bundle?) {
                    val partial = partialResults
                        ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        ?.firstOrNull { it.isNotBlank() }
                    if (!partial.isNullOrBlank()) {
                        voiceTranscript = partial
                    }
                }
                override fun onEvent(eventType: Int, params: Bundle?) {}
            })
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            }
            recognizer.startListening(intent)
            onDispose {
                recognizer.destroy()
            }
        }

        ModalBottomSheet(
            onDismissRequest = { showVoiceSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
                    .padding(bottom = 28.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(MaterialShapes.Cookie9Sided.toShape())
                            .background(MaterialTheme.colorScheme.secondaryContainer)
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.mic),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.voice_search),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = voiceError ?: voiceTranscript.ifBlank { stringResource(R.string.voice_search_listening) },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                if (isListening) {
                    LinearProgressIndicator(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(4.dp),
                        strokeCap = StrokeCap.Round
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedButton(onClick = { showVoiceSheet = false }) {
                        Text(stringResource(R.string.cancel))
                    }
                    if (!isListening) {
                        Button(onClick = {
                            voiceTranscript = ""
                            voiceError = null
                            isListening = true
                            voiceAttempt++
                        }) {
                            Text(stringResource(R.string.voice_search_try_again))
                        }
                    }
                }
            }
        }
    }

    // Handle lifecycle events to manage keyboard visibility
    DisposableEffect(lifecycleOwner, isPlayerExpanded) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> {
                    isNavigatingToResults = false
                    if (isPlayerExpanded) {
                        keyboardController?.hide()
                        clearFocusRequestCount++
                    }
                    isFirstLaunch = false
                }
                Lifecycle.Event.ON_PAUSE -> {
                    // Clear focus when pausing to prevent keyboard from showing on resume
                    keyboardController?.hide()
                    clearFocusRequestCount++
                }
                else -> {}
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        
        // Initial check - hide keyboard if player is expanded
        if (isPlayerExpanded) {
            keyboardController?.hide()
            clearFocusRequestCount++
        }
        
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }
}
