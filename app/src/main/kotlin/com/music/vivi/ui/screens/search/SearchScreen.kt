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
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SearchBar
import androidx.compose.material3.SearchBarDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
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
import androidx.navigation.NavController
import com.music.innertube.models.WatchEndpoint
import com.music.innertube.utils.YouTubeUrlParser
import com.music.vivi.LocalDatabase
import com.music.vivi.LocalIsPlayerExpanded
import com.music.vivi.LocalPlayerAwareWindowInsets
import com.music.vivi.LocalPlayerConnection
import com.music.vivi.R
import com.music.vivi.constants.PauseSearchHistoryKey
import com.music.vivi.constants.SearchSource
import com.music.vivi.db.entities.SearchHistory
import com.music.vivi.playback.queues.YouTubeQueue
import com.music.vivi.ui.component.NavigationTitle
import com.music.vivi.utils.rememberPreference
import com.music.vivi.viewmodels.MoodAndGenresViewModel
import android.os.SystemClock
import kotlinx.coroutines.delay
import java.net.URLEncoder
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.toShape
import androidx.compose.ui.text.font.FontWeight
import com.music.vivi.ui.component.ExpressiveBox

import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun SearchScreen(
    navController: NavController,
    pureBlack: Boolean,
    moodAndGenresViewModel: MoodAndGenresViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val database = LocalDatabase.current
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val isPlayerExpanded = LocalIsPlayerExpanded.current
    val playerConnection = LocalPlayerConnection.current
    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current

    val moodAndGenresList by moodAndGenresViewModel.moodAndGenres.collectAsState()
    val thumbnails by moodAndGenresViewModel.thumbnails.collectAsState()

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
                val shapes = listOf(
                    MaterialShapes.Cookie6Sided.toShape(),
                    MaterialShapes.Cookie7Sided.toShape(),
                    MaterialShapes.Cookie9Sided.toShape(),
                    MaterialShapes.Cookie12Sided.toShape()
                )

                val bottomPadding = LocalPlayerAwareWindowInsets.current.asPaddingValues().calculateBottomPadding()

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = bottomPadding)
                ) {
                    moodAndGenresList?.forEachIndexed { sectionIndex, section ->
                        item(key = "mood_section_$sectionIndex") {
                            Text(
                                text = section.title,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(top = 16.dp, bottom = 12.dp, start = 4.dp)
                            )
                        }

                        val rows = section.items.chunked(2)
                        items(rows.size, key = { "mood_section_${sectionIndex}_row_$it" }) { rowIndex ->
                            val row = rows[rowIndex]
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                row.forEachIndexed { colIndex, item ->
                                    val itemIndex = rowIndex * 2 + colIndex
                                    val shape = shapes[itemIndex % shapes.size]
                                    val itemKey = if (!item.endpoint.params.isNullOrEmpty()) "${item.endpoint.browseId}_${item.endpoint.params}" else item.endpoint.browseId
                                    val thumbnail = thumbnails[itemKey]

                                    val colorScheme = MaterialTheme.colorScheme
                                    val containerColor = when (itemIndex % 3) {
                                        0 -> colorScheme.primaryContainer
                                        1 -> colorScheme.secondaryContainer
                                        else -> colorScheme.surfaceVariant
                                    }
                                    val contentColor = when (itemIndex % 3) {
                                        0 -> colorScheme.onPrimaryContainer
                                        1 -> colorScheme.onSecondaryContainer
                                        else -> colorScheme.onSurfaceVariant
                                    }
                                    val cookieColor = when (itemIndex % 3) {
                                        0 -> colorScheme.primary
                                        1 -> colorScheme.secondary
                                        else -> colorScheme.onSurfaceVariant
                                    }

                                    ExpressiveBox(
                                        title = item.title,
                                        containerColor = containerColor,
                                        contentColor = contentColor,
                                        accentShapeColor = cookieColor.copy(alpha = 0.35f),
                                        shape = shape,
                                        imageModel = thumbnail,
                                        onClick = {
                                            navController.navigate("youtube_browse/${item.endpoint.browseId}?params=${item.endpoint.params}")
                                        },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                if (row.size < 2) {
                                    Spacer(Modifier.weight(1f))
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
