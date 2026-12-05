/**
 * vivimusic Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.music.vivi.ui.component

import android.annotation.SuppressLint
import android.content.Intent
import android.content.res.Configuration
import android.text.Layout
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.add
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.BasicAlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.CircularWavyProgressIndicator
import androidx.compose.animation.core.LinearEasing
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.LinearGradientShader
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.music.vivi.ui.player.lyricsanimation.rememberLyricClock
import androidx.compose.runtime.structuralEqualityPolicy
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.style.ResolvedTextDirection
import com.music.vivi.ui.player.lyricsanimation.CharGrowth
import com.music.vivi.ui.player.lyricsanimation.GLOW_RADIUS
import com.music.vivi.ui.player.lyricsanimation.GrowingWord
import com.music.vivi.ui.player.lyricsanimation.DUET_LANE
import com.music.vivi.ui.player.lyricsanimation.LyricAlignment
import com.music.vivi.ui.player.lyricsanimation.MIN_GAP_MS
import com.music.vivi.ui.player.lyricsanimation.computeLineAlignments
import com.music.vivi.ui.player.lyricsanimation.PHASE_AFTER
import com.music.vivi.ui.player.lyricsanimation.PHASE_BEFORE
import com.music.vivi.ui.player.lyricsanimation.PHASE_MOVING
import com.music.vivi.ui.player.lyricsanimation.InstrumentalCookieIndicator
import com.music.vivi.ui.player.lyricsanimation.UNSUNG_ALPHA
import com.music.vivi.ui.player.lyricsanimation.ViviLyricLine
import com.music.vivi.ui.player.lyricsanimation.WORD_RISE
import com.music.vivi.ui.player.lyricsanimation.WIPE_FEATHER
import com.music.vivi.ui.player.lyricsanimation.containsComplexIndicOrSeaScript
import com.music.vivi.ui.player.lyricsanimation.containsRtlScript
import com.music.vivi.ui.player.lyricsanimation.toViviLyricLine
import com.music.vivi.ui.player.lyricsanimation.withInstrumentalGaps
import com.music.vivi.ui.player.lyricsanimation.isInstrumental
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.palette.graphics.Palette
import coil3.ImageLoader
import coil3.request.ImageRequest
import coil3.request.allowHardware
import coil3.toBitmap
import com.music.vivi.LocalDatabase
import com.music.vivi.LocalListenTogetherManager
import com.music.vivi.LocalPlayerConnection
import com.music.vivi.R
import com.music.vivi.constants.DarkModeKey
import com.music.vivi.constants.LyricsAnimationStyle
import com.music.vivi.constants.LyricsAnimationStyleKey
import com.music.vivi.constants.LyricsBoldKey
import com.music.vivi.constants.LyricsClickKey
import com.music.vivi.constants.LyricsRomanizeAllKey
import com.music.vivi.constants.LyricsRomanizeArabicKey
import com.music.vivi.constants.LyricsRomanizeAsMainKey
import com.music.vivi.constants.LyricsRomanizeBelarusianKey
import com.music.vivi.constants.LyricsRomanizeBulgarianKey
import com.music.vivi.constants.LyricsRomanizeChineseKey
import com.music.vivi.constants.LyricsRomanizeCyrillicByLineKey
import com.music.vivi.constants.LyricsRomanizeKey
import com.music.vivi.constants.LyricsRomanizeHindiKey
import com.music.vivi.constants.LyricsRomanizePunjabiKey
import com.music.vivi.constants.LyricsRomanizeMalayalamKey
import com.music.vivi.constants.LyricsRomanizeUrduKey
import com.music.vivi.constants.LyricsRomanizeJapaneseKey
import com.music.vivi.constants.LyricsRomanizeKoreanKey
import com.music.vivi.constants.LyricsRomanizeKyrgyzKey
import com.music.vivi.constants.LyricsRomanizeMacedonianKey
import com.music.vivi.constants.LyricsRomanizeRussianKey
import com.music.vivi.constants.LyricsRomanizeSerbianKey
import com.music.vivi.constants.LyricsRomanizeUkrainianKey
import com.music.vivi.constants.LyricsScrollKey
import com.music.vivi.constants.LyricsTextPositionKey
import com.music.vivi.constants.UseNewPlayerDesignKey
import com.music.vivi.constants.PlayerBackgroundStyle
import com.music.vivi.constants.OpenRouterApiKey
import com.music.vivi.constants.TranslateLyricsKey
import com.music.vivi.constants.DeeplApiKey
import com.music.vivi.constants.AiProviderKey
import com.music.vivi.constants.AiTranscriptionActiveSongIdKey
import com.music.vivi.constants.AiTranscriptionPersistentKey
import com.music.vivi.constants.AiTranslationActiveSongIdKey
import com.music.vivi.constants.AiTranslationPersistentKey
import com.music.vivi.constants.OpenRouterBaseUrlKey
import com.music.vivi.constants.OpenRouterModelKey
import com.music.vivi.constants.EnableAiTranslationKey
import com.music.vivi.constants.EnableAiTranscriptionKey
import com.music.vivi.constants.TranslateLanguageKey
import com.music.vivi.constants.DeeplFormalityKey
import androidx.datastore.preferences.core.edit
import com.music.vivi.utils.dataStore
import com.music.vivi.constants.PlayerBackgroundStyleKey
import com.music.vivi.db.entities.LyricsEntity.Companion.LYRICS_NOT_FOUND
import com.music.vivi.lyrics.LyricsEntry
import com.music.vivi.lyrics.LyricsUtils.findCurrentLineIndex
import com.music.vivi.lyrics.LyricsUtils.findActiveLineIndices
import androidx.compose.ui.layout.layout
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.verticalDrag
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.animation.core.exponentialDecay
import androidx.compose.animation.core.AnimationState
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateDecay
import androidx.compose.animation.core.snap
import androidx.compose.foundation.layout.offset
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.graphics.CompositingStrategy
import com.music.vivi.lyrics.LyricsUtils.isBelarusian
import com.music.vivi.lyrics.LyricsUtils.isBulgarian
import com.music.vivi.lyrics.LyricsUtils.isChinese
import com.music.vivi.lyrics.LyricsUtils.isHindi
import com.music.vivi.lyrics.LyricsUtils.isPunjabi
import com.music.vivi.lyrics.LyricsUtils.isJapanese
import com.music.vivi.lyrics.LyricsUtils.isKorean
import com.music.vivi.lyrics.LyricsUtils.isKyrgyz
import com.music.vivi.lyrics.LyricsUtils.isMacedonian
import com.music.vivi.lyrics.LyricsUtils.isRussian
import com.music.vivi.lyrics.LyricsUtils.isSerbian
import com.music.vivi.lyrics.LyricsUtils.isUkrainian
import com.music.vivi.lyrics.LyricsUtils.isSyncedLyrics
import com.music.vivi.lyrics.LyricsUtils.parseLyrics
import com.music.vivi.lyrics.LyricsUtils.parsePlainLyrics
import com.music.vivi.lyrics.LyricsRomanizationHelper
import com.music.vivi.lyrics.LyricsTranslationHelper
import com.music.vivi.ui.component.shimmer.ShimmerHost
import com.music.vivi.ui.component.shimmer.TextPlaceholder
import com.music.vivi.ui.screens.settings.DarkMode
import com.music.vivi.ui.screens.settings.LyricsPosition
import com.music.vivi.ui.utils.fadingEdge
import com.music.vivi.utils.ComposeToImage
import com.music.vivi.utils.rememberEnumPreference
import com.music.vivi.utils.rememberPreference
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.compose.runtime.snapshotFlow
import com.music.vivi.lyrics.LyricsUtils
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.first
import kotlin.math.roundToInt
import kotlin.time.Duration.Companion.seconds

private const val LYRICS_ANCHOR_RATIO = 0.35f
private const val APPLE_MUSIC_ANCHOR_RATIO = 0.18f
private val LYRICS_ITEM_FALLBACK_HEIGHT_DP = 68.dp
private val LYRICS_ITEM_GAP_DP = 16.dp
private val LYRICS_FADE_TOP_DP = 130.dp
private val LYRICS_FADE_BOTTOM_DP = 160.dp
private const val LYRICS_STAGGER_DELAY_PER_DISTANCE = 20
private const val LYRICS_STAGGER_DELAY_MAX_MS = 200

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
@SuppressLint("UnusedBoxWithConstraintsScope", "StringFormatInvalid")
@Composable
fun Lyrics(
    sliderPositionProvider: () -> Long?,
    modifier: Modifier = Modifier,
    showLyrics: Boolean,
    extraBottomPadding: Dp = 0.dp
) {
    val playerConnection = LocalPlayerConnection.current ?: return
    val database = LocalDatabase.current
    val menuState = LocalMenuState.current
    val density = LocalDensity.current
    val context = LocalContext.current
    val configuration = LocalWindowInfo.current
    val listenTogetherManager = LocalListenTogetherManager.current
    val isGuest = listenTogetherManager?.isInRoom == true && !listenTogetherManager.isHost

    val lyricsTextPosition by rememberEnumPreference(LyricsTextPositionKey, LyricsPosition.LEFT)
    val lyricsBold by rememberPreference(LyricsBoldKey, true)
    val changeLyrics by rememberPreference(LyricsClickKey, true)
    val scrollLyrics by rememberPreference(LyricsScrollKey, true)
    val romanizeJapaneseLyrics by rememberPreference(LyricsRomanizeJapaneseKey, true)
    val romanizeKoreanLyrics by rememberPreference(LyricsRomanizeKoreanKey, true)
    val romanizeRussianLyrics by rememberPreference(LyricsRomanizeRussianKey, true)
    val romanizeUkrainianLyrics by rememberPreference(LyricsRomanizeUkrainianKey, true)
    val romanizeSerbianLyrics by rememberPreference(LyricsRomanizeSerbianKey, true)
    val romanizeBulgarianLyrics by rememberPreference(LyricsRomanizeBulgarianKey, true)
    val romanizeBelarusianLyrics by rememberPreference(LyricsRomanizeBelarusianKey, true)
    val romanizeKyrgyzLyrics by rememberPreference(LyricsRomanizeKyrgyzKey, true)
    val romanizeMacedonianLyrics by rememberPreference(LyricsRomanizeMacedonianKey, true)
    val romanizeCyrillicByLine by rememberPreference(LyricsRomanizeCyrillicByLineKey, false)
    val romanizeAllLyrics by rememberPreference(LyricsRomanizeAllKey, false)
    val romanizeAsMain by rememberPreference(LyricsRomanizeAsMainKey, false)
    val romanizeLyrics by rememberPreference(LyricsRomanizeKey, true)
    val romanizeChineseLyrics by rememberPreference(LyricsRomanizeChineseKey, true)
    val romanizeHindiLyrics by rememberPreference(LyricsRomanizeHindiKey, true)
    val romanizePunjabiLyrics by rememberPreference(LyricsRomanizePunjabiKey, true)
    val romanizeMalayalamLyrics by rememberPreference(LyricsRomanizeMalayalamKey, true)
    val romanizeArabicLyrics by rememberPreference(LyricsRomanizeArabicKey, true)
    val romanizeUrduLyrics by rememberPreference(LyricsRomanizeUrduKey, true)
    val lyricsAnimationStyle by rememberEnumPreference(LyricsAnimationStyleKey, LyricsAnimationStyle.VIVIMUSIC_1)
    val lyricsTextSize = 24f
    val lyricsLineSpacing = 1.3f
    
    val openRouterApiKey by rememberPreference(OpenRouterApiKey, "")
    val deeplApiKey by rememberPreference(DeeplApiKey, "")
    val aiProvider by rememberPreference(AiProviderKey, "OpenRouter")
    val openRouterBaseUrl by rememberPreference(OpenRouterBaseUrlKey, "https://openrouter.ai/api/v1/chat/completions")
    val openRouterModel by rememberPreference(OpenRouterModelKey, "google/gemini-2.5-flash-lite")
    val translateLanguage by rememberPreference(TranslateLanguageKey, "en")
    val enableAiTranslation by rememberPreference(EnableAiTranslationKey, false)
    val enableAiTranscription by rememberPreference(EnableAiTranscriptionKey, false)
    val aiTranslationPersistent by rememberPreference(AiTranslationPersistentKey, true)
    val aiTranscriptionPersistent by rememberPreference(AiTranscriptionPersistentKey, true)
    val aiTranslationActiveSongId by rememberPreference(AiTranslationActiveSongIdKey, "")
    val aiTranscriptionActiveSongId by rememberPreference(AiTranscriptionActiveSongIdKey, "")
    val deeplFormality by rememberPreference(DeeplFormalityKey, "default")
    val translateLyricsEnabled by rememberPreference(TranslateLyricsKey, defaultValue = false)

    val scope = rememberCoroutineScope()

    val mediaMetadata by playerConnection.mediaMetadata.collectAsState()
    val lyricsEntity by playerConnection.currentLyrics.collectAsState(initial = null)
    val currentSong by playerConnection.currentSong.collectAsState(initial = null)
    val isPlaying by playerConnection.isPlaying.collectAsState()
    val lyrics = remember(lyricsEntity) { lyricsEntity?.lyrics?.replace("\uFEFF", "")?.trim() }

    val activeSongId = currentSong?.id ?: mediaMetadata?.id ?: lyricsEntity?.id
    val isTranslationActive = LyricsTranslationHelper.isModeActiveForSong(
        masterEnabled = translateLyricsEnabled,
        modeEnabled = enableAiTranslation,
        isPersistent = aiTranslationPersistent,
        activeSongId = aiTranslationActiveSongId,
        currentSongId = activeSongId,
    )
    val isTranscriptionActive = LyricsTranslationHelper.isModeActiveForSong(
        masterEnabled = translateLyricsEnabled,
        modeEnabled = enableAiTranscription,
        isPersistent = aiTranscriptionPersistent,
        activeSongId = aiTranscriptionActiveSongId,
        currentSongId = activeSongId,
    )

    val playerBackground by rememberEnumPreference(
        key = PlayerBackgroundStyleKey,
        defaultValue = PlayerBackgroundStyle.LIVE_MESH
    )
    val (useNewPlayerDesign) = rememberPreference(UseNewPlayerDesignKey, defaultValue = false)
    val isLandscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
    val anchorRatio = when {
        isLandscape -> 0.5f
        useNewPlayerDesign -> LYRICS_ANCHOR_RATIO
        else -> APPLE_MUSIC_ANCHOR_RATIO
    }

    val darkTheme by rememberEnumPreference(DarkModeKey, defaultValue = DarkMode.AUTO)
    val isSystemInDarkTheme = isSystemInDarkTheme()
    val useDarkTheme = remember(darkTheme, isSystemInDarkTheme) {
        if (darkTheme == DarkMode.AUTO) isSystemInDarkTheme else darkTheme == DarkMode.ON
    }

    val isSynced =
        remember(lyrics) {
            !lyrics.isNullOrEmpty() &&
                LyricsUtils.getSyncType(lyrics) != LyricsUtils.SyncType.NONE &&
                isSyncedLyrics(lyrics)
        }

    val lines = remember(lyrics, isSynced) {
        if (lyrics == null || lyrics == LYRICS_NOT_FOUND) {
            emptyList()
        } else if (isSynced) {
            val parsedLines = parseLyrics(lyrics)
            parsedLines.map { entry ->
                LyricsEntry(entry.time, entry.text, entry.words, agent = entry.agent, isBackground = entry.isBackground)
            }.let {
                listOf(LyricsEntry.HEAD_LYRICS_ENTRY) + it
            }
        } else {
            parsePlainLyrics(lyrics)
        }
    }

    val showRomanized = romanizeLyrics && (
        romanizeAllLyrics ||
            romanizeJapaneseLyrics ||
            romanizeKoreanLyrics ||
            romanizeRussianLyrics ||
            romanizeUkrainianLyrics ||
            romanizeSerbianLyrics ||
            romanizeBulgarianLyrics ||
            romanizeBelarusianLyrics ||
            romanizeKyrgyzLyrics ||
            romanizeMacedonianLyrics ||
            romanizeChineseLyrics ||
            romanizeHindiLyrics ||
            romanizePunjabiLyrics ||
            romanizeMalayalamLyrics ||
            romanizeArabicLyrics ||
            romanizeUrduLyrics
        )

    LaunchedEffect(
        lines, currentSong?.id, romanizeLyrics, romanizeAllLyrics,
        romanizeJapaneseLyrics, romanizeKoreanLyrics, romanizeRussianLyrics,
        romanizeUkrainianLyrics, romanizeSerbianLyrics, romanizeBulgarianLyrics,
        romanizeBelarusianLyrics, romanizeKyrgyzLyrics, romanizeMacedonianLyrics,
        romanizeChineseLyrics, romanizeHindiLyrics, romanizePunjabiLyrics,
        romanizeMalayalamLyrics, romanizeArabicLyrics, romanizeUrduLyrics
    ) {
        if (lines.isEmpty()) {
            LyricsRomanizationHelper.setActiveLocalRomanization(false)
            return@LaunchedEffect
        }
        if (!showRomanized) {
            lines.forEach { it.romanizedTextFlow.value = null }
            LyricsRomanizationHelper.setActiveLocalRomanization(false)
            return@LaunchedEffect
        }
        val enabledLanguages: Set<String>? = if (romanizeAllLyrics) {
            null
        } else {
            buildSet<String> {
                if (romanizeJapaneseLyrics) add("ja")
                if (romanizeKoreanLyrics) add("ko")
                if (romanizeChineseLyrics) add("zh-CN")
                if (romanizeHindiLyrics) add("hi")
                if (romanizePunjabiLyrics) add("pa")
                if (romanizeMalayalamLyrics) add("ml")
                if (romanizeArabicLyrics) add("ar")
                if (romanizeUrduLyrics) add("ur")
                if (romanizeRussianLyrics) add("ru")
                if (romanizeUkrainianLyrics) add("uk")
                if (romanizeSerbianLyrics) add("sr")
                if (romanizeBulgarianLyrics) add("bg")
                if (romanizeBelarusianLyrics) add("be")
                if (romanizeKyrgyzLyrics) add("ky")
                if (romanizeMacedonianLyrics) add("mk")
            }
        }
        if (enabledLanguages != null && enabledLanguages.isEmpty()) {
            lines.forEach { it.romanizedTextFlow.value = null }
            LyricsRomanizationHelper.setActiveLocalRomanization(false)
            return@LaunchedEffect
        }
        LyricsRomanizationHelper.romanizeLyrics(
            lyrics = lines,
            songId = currentSong?.id ?: lyricsEntity?.id ?: "",
            context = context,
            enabledLanguages = enabledLanguages
        )
    }

    // State for AI translation & AI transcription
    val translationStatus by LyricsTranslationHelper.status.collectAsState()
    val hasActiveTranslations by LyricsTranslationHelper.hasActiveTranslations.collectAsState()
    val hasActiveTranscriptions by LyricsTranslationHelper.hasActiveTranscriptions.collectAsState()
    val isAiConfigured = LyricsTranslationHelper.isAiConfigured(
        provider = aiProvider,
        openRouterApiKey = openRouterApiKey,
        deeplApiKey = deeplApiKey,
        baseUrl = openRouterBaseUrl,
        model = openRouterModel,
    )
    
    // Track composition lifecycle
    DisposableEffect(Unit) {
        LyricsTranslationHelper.setCompositionActive(true)
        onDispose {
            LyricsTranslationHelper.setCompositionActive(false)
            LyricsTranslationHelper.cancelTranslation()
        }
    }
    LaunchedEffect(
        activeSongId,
        aiTranslationPersistent,
        aiTranscriptionPersistent,
        enableAiTranslation,
        enableAiTranscription,
    ) {
        if (activeSongId.isNullOrBlank()) return@LaunchedEffect
        context.dataStore.edit { preferences ->
            LyricsTranslationHelper.syncActiveSongForModes(preferences, activeSongId)
        }
    }

    suspend fun syncAiMode(mode: String, isActive: Boolean) {
        if (lines.isEmpty() || !isActive) {
            LyricsTranslationHelper.cancelMode(mode)
            lines.forEach { entry ->
                if (mode == LyricsTranslationHelper.MODE_TRANSCRIPTION) {
                    entry.transcribedTextFlow.value = null
                } else {
                    entry.translatedTextFlow.value = null
                }
            }
            return
        }

        val loaded = LyricsTranslationHelper.loadModeFromCacheOrDatabase(
            lyrics = lines,
            lyricsEntity = lyricsEntity,
            targetLanguage = translateLanguage,
            mode = mode,
            cacheDir = context.cacheDir,
        )
        if (!loaded && showLyrics && isAiConfigured) {
            LyricsTranslationHelper.translateLyrics(
                lyrics = lines,
                targetLanguage = translateLanguage,
                apiKey = openRouterApiKey,
                baseUrl = openRouterBaseUrl,
                model = openRouterModel,
                mode = mode,
                scope = scope,
                context = context,
                provider = aiProvider,
                deeplApiKey = deeplApiKey,
                deeplFormality = deeplFormality,
                useStreaming = true,
                songId = activeSongId ?: "",
                database = database,
            )
        }
    }

    // Persistent or song-scoped AI translation depending on persistence setting
    LaunchedEffect(
        lines,
        activeSongId,
        lyricsEntity?.id,
        lyricsEntity?.lyrics,
        showLyrics,
        isTranslationActive,
        translateLanguage,
        aiProvider,
        openRouterApiKey,
        deeplApiKey,
        openRouterBaseUrl,
        openRouterModel,
        deeplFormality,
    ) {
        syncAiMode(LyricsTranslationHelper.MODE_TRANSLATION, isTranslationActive)
    }

    // Persistent or song-scoped AI transcription depending on persistence setting
    LaunchedEffect(
        lines,
        activeSongId,
        lyricsEntity?.id,
        lyricsEntity?.lyrics,
        showLyrics,
        isTranscriptionActive,
        translateLanguage,
        aiProvider,
        openRouterApiKey,
        deeplApiKey,
        openRouterBaseUrl,
        openRouterModel,
        deeplFormality,
    ) {
        syncAiMode(LyricsTranslationHelper.MODE_TRANSCRIPTION, isTranscriptionActive && aiProvider != "DeepL")
    }

    // Listen for independent clear triggers
    LaunchedEffect(lines) {
        LyricsTranslationHelper.clearTranslationsTrigger.collect {
            lines.forEach { it.translatedTextFlow.value = null }
        }
    }

    LaunchedEffect(lines) {
        LyricsTranslationHelper.clearTranscriptionsTrigger.collect {
            lines.forEach { it.transcribedTextFlow.value = null }
        }
    }

    // Use Material 3 expressive accents and keep glow/text colors unified
    val expressiveAccent = when (playerBackground) {
        PlayerBackgroundStyle.DEFAULT -> MaterialTheme.colorScheme.primary
        PlayerBackgroundStyle.BLUR, PlayerBackgroundStyle.GRADIENT, PlayerBackgroundStyle.GLOW_ANIMATED, PlayerBackgroundStyle.APPLE_MUSIC, PlayerBackgroundStyle.LIVE_MESH -> {
            // For animated or processed backgrounds, always use light colors regardless of theme
            Color.White
        }
    }
    val textColor = expressiveAccent
    val providerTextColor = if (playerBackground == PlayerBackgroundStyle.DEFAULT) {
        MaterialTheme.colorScheme.onSurface
    } else {
        Color.White
    }

    var currentLineIndex by remember {
        mutableIntStateOf(-1)
    }
    var currentPlaybackPosition by remember {
        mutableLongStateOf(0L)
    }
    // Because LaunchedEffect has delay, which leads to inconsistent with current line color and scroll animation,
    // we use deferredCurrentLineIndex when user is scrolling
    var deferredCurrentLineIndex by rememberSaveable {
        mutableIntStateOf(0)
    }

    var previousLineIndex by rememberSaveable {
        mutableIntStateOf(0)
    }

    var lastPreviewTime by rememberSaveable {
        mutableLongStateOf(0L)
    }
    var isSeeking by remember {
        mutableStateOf(false)
    }

    var initialScrollDone by rememberSaveable {
        mutableStateOf(false)
    }

    var shouldScrollToFirstLine by rememberSaveable {
        mutableStateOf(true)
    }

    var isAppMinimized by rememberSaveable {
        mutableStateOf(false)
    }

    var showProgressDialog by remember { mutableStateOf(false) }
    var showShareDialog by remember { mutableStateOf(false) }
    var shareDialogData by remember { mutableStateOf<Triple<String, String, String>?>(null) }

    var showColorPickerDialog by remember { mutableStateOf(false) }
    var previewBackgroundColor by remember { mutableStateOf(Color(0xFF242424)) }
    var previewTextColor by remember { mutableStateOf(Color.White) }
    var previewSecondaryTextColor by remember { mutableStateOf(Color.White.copy(alpha = 0.7f)) }

    // State for multi-selection
    var isSelectionModeActive by rememberSaveable { mutableStateOf(false) }
    val selectedIndices = remember { mutableStateListOf<Int>() }
    var showMaxSelectionToast by remember { mutableStateOf(false) } // State for showing max selection toast

    val isLyricsProviderShown = lyricsEntity?.provider != null && lyricsEntity?.provider != "Unknown" && !isSelectionModeActive

    val lazyListState = rememberLazyListState()
    
    // Professional animation states for smooth vivimusic-style transitions
    var isAnimating by remember { mutableStateOf(false) }
    var isAutoScrollEnabled by rememberSaveable { mutableStateOf(true) }

    var activeLineIndices by remember { mutableStateOf(emptySet<Int>()) }
    var scrollTargetIndex by rememberSaveable { mutableIntStateOf(-1) }
    var previousScrollActiveIndices by remember { mutableStateOf(emptySet<Int>()) }
    var lastMainMaxSeen by remember(lyrics, lines) { mutableIntStateOf(-1) }

    val mergedLyricsList = remember(lines) {
        val result = mutableListOf<LyricsListItem>()
        if (lines.isEmpty()) return@remember result
        
        lines.forEachIndexed { i, entry ->
            if (entry.text.isNotBlank()) {
                result.add(LyricsListItem.Line(i, entry))
            }
            if (i < lines.size - 1) {
                val nextStart = lines[i + 1].time
                val currentEnd = if (!entry.words.isNullOrEmpty()) {
                    (entry.words.last().endTime * 1000).toLong()
                } else if (entry.text.isBlank()) {
                    entry.time
                } else {
                    null
                }

                if (currentEnd != null && currentEnd < nextStart) {
                    val gap = nextStart - currentEnd
                    if (gap > 4000L) {
                        result.add(LyricsListItem.Indicator(i, gap, currentEnd, nextStart, lines[i + 1].agent))
                    }
                }
            }
        }
        result
    }

    val activeListIndex by remember(mergedLyricsList, deferredCurrentLineIndex) {
        derivedStateOf {
            mergedLyricsList.indexOfFirst { 
                (it is LyricsListItem.Line && it.index == deferredCurrentLineIndex) ||
                (it is LyricsListItem.Indicator && it.afterLineIndex == deferredCurrentLineIndex)
            }.coerceAtLeast(0)
        }
    }

    var userManualOffset by remember { androidx.compose.runtime.mutableFloatStateOf(0f) }
    var flingJob by remember { mutableStateOf<kotlinx.coroutines.Job?>(null) }
    val velocityTracker = remember { VelocityTracker() }
    val decayAnimSpec = remember { exponentialDecay<Float>(frictionMultiplier = 1.8f) }
    val itemHeights = remember(lyrics, mergedLyricsList) { mutableStateMapOf<Int, Int>() }
    var isInitialLayout by remember(lyrics, mergedLyricsList) { mutableStateOf(true) }

    LaunchedEffect(showLyrics, lyrics, mergedLyricsList.size, lyricsAnimationStyle) {
        if (lyricsAnimationStyle == LyricsAnimationStyle.METRO_LYRICS && showLyrics && mergedLyricsList.isNotEmpty()) {
            isInitialLayout = true
            snapshotFlow { 
                val h = itemHeights.toMap()
                val windowStart = (activeListIndex - 8).coerceAtLeast(0)
                val windowEnd = (activeListIndex + 12).coerceAtMost(mergedLyricsList.size - 1)
                (windowStart..windowEnd).all { h.containsKey(it) } 
            }.first { it }
            delay(150)
            isInitialLayout = false
        } else {
            isInitialLayout = false
        }
    }

    // Handle back button press - close selection mode instead of exiting screen
    BackHandler(enabled = isSelectionModeActive) {
        isSelectionModeActive = false
        selectedIndices.clear()
    }

    // Define max selection limit
    val maxSelectionLimit = 5

    // Show toast when max selection is reached
    LaunchedEffect(showMaxSelectionToast) {
        if (showMaxSelectionToast) {
            Toast.makeText(
                context,
                context.getString(R.string.max_selection_limit, maxSelectionLimit),
                Toast.LENGTH_SHORT
            ).show()
            showMaxSelectionToast = false
        }
    }

    val lifecycleOwner = LocalLifecycleOwner.current

    // Re-enable auto-scroll when lyrics are shown (FLAG_KEEP_SCREEN_ON is managed by BottomSheetPlayer)
    LaunchedEffect(showLyrics) {
        if (showLyrics) {
            isAutoScrollEnabled = true
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) {
                val visibleItemsInfo = lazyListState.layoutInfo.visibleItemsInfo
                val isCurrentLineVisible = visibleItemsInfo.any { it.index == currentLineIndex }
                if (isCurrentLineVisible) {
                    initialScrollDone = false
                }
                isAppMinimized = true
            } else if(event == Lifecycle.Event.ON_START) {
                isAppMinimized = false
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    // Reset selection mode if lyrics change
    LaunchedEffect(lyrics, lines) {
        isAutoScrollEnabled = true
        flingJob?.cancel()
        flingJob = null
        userManualOffset = 0f
        scrollTargetIndex = -1
        deferredCurrentLineIndex = 0
        isSelectionModeActive = false
        selectedIndices.clear()
        previousScrollActiveIndices = emptySet()
        lastMainMaxSeen = -1
        lazyListState.scrollToItem(0)
    }

    LaunchedEffect(lyrics, lines, isSynced, lyricsAnimationStyle) {
        if (lyrics.isNullOrEmpty() || !isSynced) {
            currentLineIndex = -1
            activeLineIndices = emptySet()
            return@LaunchedEffect
        }
        if (lyricsAnimationStyle == LyricsAnimationStyle.METRO_LYRICS) {
            var lastPlayerPos = playerConnection.player.currentPosition
            var lastUpdateTime = System.currentTimeMillis()
            val hasWordTimings = lines.any { !it.words.isNullOrEmpty() }
            
            while (isActive) {
                withFrameNanos { _ -> }
                val now = System.currentTimeMillis()
                val sliderPosition = sliderPositionProvider()
                isSeeking = sliderPosition != null
                
                val position = if (isSeeking) {
                    sliderPosition!!
                } else {
                    val playerPos = playerConnection.player.currentPosition
                    val isPlaying = playerConnection.player.isPlaying
                    if (playerPos != lastPlayerPos || !isPlaying) {
                        lastPlayerPos = playerPos
                        lastUpdateTime = now
                    }
                    val elapsed = now - lastUpdateTime
                    lastPlayerPos + (if (isPlaying) elapsed else 0L)
                }
                
                currentPlaybackPosition = position
                val lyricsOffset = currentSong?.song?.lyricsOffset ?: 0
                val effectivePosition = position + lyricsOffset
                
                val initialActiveIndices = findActiveLineIndices(lines, effectivePosition)
                val scrollActiveIndicesRaw = findActiveLineIndices(lines, effectivePosition + (if (hasWordTimings) 0L else 250L))
                
                val scrollActiveIndices = scrollActiveIndicesRaw.toMutableSet()
                for (i in scrollActiveIndicesRaw) {
                    if (lines.getOrNull(i)?.isBackground == true) {
                        for (j in i - 1 downTo 0) {
                            if (lines.getOrNull(j)?.isBackground == false) {
                                scrollActiveIndices.add(j)
                                break
                            }
                        }
                    }
                }
                
                val newActiveIndices = initialActiveIndices.toMutableSet()
                for (i in initialActiveIndices) {
                    if (lines.getOrNull(i)?.isBackground == true) {
                        for (j in i - 1 downTo 0) {
                            if (lines.getOrNull(j)?.isBackground == false) {
                                newActiveIndices.add(j)
                                break
                            }
                        }
                    }
                }

                val scrollMax = scrollActiveIndices
                    .filter { !it.let { lines[it].isBackground } }
                    .maxOrNull() ?: (scrollActiveIndices.maxOrNull() ?: -1)

                val isCurrentTargetStillActive = scrollTargetIndex in scrollActiveIndices
                val anyStillActive = scrollActiveIndices.isNotEmpty()

                val shouldScroll = when {
                    isSeeking -> true
                    scrollTargetIndex == -1 -> true
                    !isCurrentTargetStillActive && anyStillActive && scrollMax != scrollTargetIndex -> true
                    !isCurrentTargetStillActive && !anyStillActive && previousScrollActiveIndices.isNotEmpty() -> true
                    previousScrollActiveIndices.isEmpty() && anyStillActive && scrollMax != scrollTargetIndex -> true
                    else -> false
                }

                if (shouldScroll) {
                    val targetToScroll = when {
                        (isSeeking || scrollTargetIndex == -1) && !anyStillActive -> {
                            lines.indexOfLast { !it.isBackground && it.time <= effectivePosition }
                                .coerceAtLeast(0)
                        }
                        isSeeking -> scrollMax
                        !isCurrentTargetStillActive && anyStillActive -> scrollMax
                        !isCurrentTargetStillActive && !anyStillActive -> {
                            (lastMainMaxSeen + 1 until lines.size).firstOrNull {
                                !it.let { lines[it].isBackground }
                            } ?: scrollTargetIndex
                        }
                        else -> scrollMax
                    }
                    if (targetToScroll != -1 && (isSeeking || targetToScroll != scrollTargetIndex)) {
                        scrollTargetIndex = targetToScroll
                        if (scrollMax == -1) {
                            lastMainMaxSeen = targetToScroll
                        }
                    }
                }
                
                if (scrollMax != -1) {
                    lastMainMaxSeen = scrollMax
                }
                
                previousScrollActiveIndices = scrollActiveIndices
                activeLineIndices = newActiveIndices
                currentLineIndex = scrollMax
            }
        } else {
            while (isActive) {
                delay(8)
                val sliderPosition = sliderPositionProvider()
                isSeeking = sliderPosition != null
                val position = sliderPosition ?: playerConnection.player.currentPosition
                currentPlaybackPosition = position
                val lyricsOffset = currentSong?.song?.lyricsOffset ?: 0
                currentLineIndex = findCurrentLineIndex(lines, position + lyricsOffset)
            }
        }
    }

    LaunchedEffect(isSeeking, lastPreviewTime) {
        if (isSeeking) {
            lastPreviewTime = 0L
        } else if (lastPreviewTime != 0L) {
            delay(LyricsPreviewTime)
            lastPreviewTime = 0L
            // Note: do NOT force isAutoScrollEnabled = true here — that caused
            // auto-scroll to snap back after any manual scroll. Users must tap the
            // "back to current line" button to re-enable auto-scroll.
        }
    }

    suspend fun performSmoothPageScroll(targetIndex: Int, duration: Int = 700) {
        isAnimating = true
        try {
            val safeTarget = targetIndex.coerceAtLeast(0)
            val lookUpIndex = if (isLyricsProviderShown) safeTarget + 1 else safeTarget
            val itemInfo = lazyListState.layoutInfo.visibleItemsInfo.firstOrNull { it.index == lookUpIndex }
            if (itemInfo != null) {
                if (lyricsAnimationStyle == LyricsAnimationStyle.VIVIMUSIC_1) {
                    val viewportHeight = lazyListState.layoutInfo.viewportEndOffset - lazyListState.layoutInfo.viewportStartOffset
                    val anchor = lazyListState.layoutInfo.viewportStartOffset + (viewportHeight * anchorRatio).toInt()
                    val itemCenter = itemInfo.offset + itemInfo.size / 2
                    val offset = itemCenter - anchor
                    if (kotlin.math.abs(offset) > 4) {
                        lazyListState.animateScrollBy(
                            value = offset.toFloat(),
                            animationSpec = tween(durationMillis = duration, easing = LYRIC_EASING)
                        )
                    }
                } else {
                    // Item is visible — animate directly to center with smooth deceleration
                    val viewportHeight = lazyListState.layoutInfo.viewportEndOffset - lazyListState.layoutInfo.viewportStartOffset
                    val center = lazyListState.layoutInfo.viewportStartOffset + (viewportHeight / 2)
                    val itemCenter = itemInfo.offset + itemInfo.size / 2
                    val offset = itemCenter - center
                    if (kotlin.math.abs(offset) > 10) {
                        lazyListState.animateScrollBy(
                            value = offset.toFloat(),
                            animationSpec = tween(durationMillis = duration, easing = FastOutSlowInEasing)
                        )
                    }
                }
            } else {
                // Item not visible — jump to it so next cycle can animate from a visible position
                lazyListState.scrollToItem(safeTarget)
            }
        } finally {
            isAnimating = false
        }
    }
    LaunchedEffect(scrollTargetIndex, isAutoScrollEnabled, lyricsAnimationStyle) {
        if (lyricsAnimationStyle == LyricsAnimationStyle.METRO_LYRICS && scrollTargetIndex != -1 && isAutoScrollEnabled) {
            deferredCurrentLineIndex = scrollTargetIndex
        }
    }

    LaunchedEffect(currentLineIndex, lastPreviewTime, initialScrollDone, isAutoScrollEnabled, lyricsAnimationStyle) {
        if (lyricsAnimationStyle == LyricsAnimationStyle.METRO_LYRICS || lyricsAnimationStyle == LyricsAnimationStyle.VIVIMUSIC_1) return@LaunchedEffect
        if (!isSynced) return@LaunchedEffect
        if (isAutoScrollEnabled) {
        if((currentLineIndex == 0 && shouldScrollToFirstLine) || !initialScrollDone) {
            shouldScrollToFirstLine = false
            // Initial scroll to center the first line with medium animation (600ms)
            val initialCenterIndex = kotlin.math.max(0, currentLineIndex)
            performSmoothPageScroll(initialCenterIndex, 800) // Initial scroll duration
            if(!isAppMinimized) {
                initialScrollDone = true
            }
        } else if (currentLineIndex != -1) {
            deferredCurrentLineIndex = currentLineIndex
            if (isSeeking) {
                // Fast scroll for seeking to center the target line (300ms)
                val seekCenterIndex = kotlin.math.max(0, currentLineIndex)
                performSmoothPageScroll(seekCenterIndex, 500) // Fast seek duration
            } else if ((lastPreviewTime == 0L || currentLineIndex != previousLineIndex) && scrollLyrics) {
                // Auto-scroll when lyrics settings allow it
                if (currentLineIndex != previousLineIndex) {
                    // Calculate which line should be at the top to center the active group
                    val centerTargetIndex = currentLineIndex
                    performSmoothPageScroll(centerTargetIndex, 700) // Apple Music-like smooth flow
                }
            }
        }
        }
        if(currentLineIndex > 0) {
            shouldScrollToFirstLine = true
        }
        previousLineIndex = currentLineIndex
    }

    BoxWithConstraints(
        contentAlignment = Alignment.TopCenter,
        modifier = modifier
            .fillMaxSize()
            .padding(bottom = 12.dp)
            .clipToBounds()
    ) {
        val totalMaxHeight = maxHeight
        // Status UI for translation
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .zIndex(1f)
                .padding(top = 56.dp),
            contentAlignment = Alignment.Center
        ) {
            when (val status = translationStatus) {
                is LyricsTranslationHelper.TranslationStatus.Translating -> {
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer
                        ),
                        shape = RoundedCornerShape(16.dp),
                        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            androidx.compose.material3.CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text(
                                text = stringResource(
                                    if (status.isTranscription) R.string.ai_transcribing_lyrics else R.string.ai_translating_lyrics
                                ),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                }
                is LyricsTranslationHelper.TranslationStatus.Error -> {
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.errorContainer
                        ),
                        shape = RoundedCornerShape(16.dp),
                        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.error),
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = status.message,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                        }
                    }
                }
                is LyricsTranslationHelper.TranslationStatus.Success -> {
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.tertiaryContainer
                        ),
                        shape = RoundedCornerShape(16.dp),
                        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.check),
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onTertiaryContainer,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = stringResource(
                                    if (status.isTranscription) R.string.ai_lyrics_transcribed else R.string.ai_lyrics_translated
                                ),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onTertiaryContainer
                            )
                        }
                    }
                }
                is LyricsTranslationHelper.TranslationStatus.Idle -> {
                    // No status display
                }
            }
        }

        val displayedCurrentLineIndex = if (!isAutoScrollEnabled) {
            currentLineIndex
        } else {
            if (isSeeking || isSelectionModeActive) deferredCurrentLineIndex else currentLineIndex
        }

        Box(
            modifier = Modifier.fillMaxSize()
        ) {
            if (lyrics == LYRICS_NOT_FOUND) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = stringResource(R.string.lyrics_not_found),
                    fontSize = 20.sp,
                    color = MaterialTheme.colorScheme.secondary,
                    textAlign = TextAlign.Center,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.alpha(0.5f)
                )
            }
        } else if (lyricsAnimationStyle == LyricsAnimationStyle.METRO_LYRICS) {
            val metroLyricsLineWrapper = @Composable { index: Int, item: LyricsEntry ->
                val isSelected = selectedIndices.contains(index)

                val lyricsOffset = currentSong?.song?.lyricsOffset?.toLong() ?: 0L
                val effectivePlaybackPosition = currentPlaybackPosition + lyricsOffset

                val pairedMainLineIndex = if (item.isBackground) (index - 1 downTo 0).firstOrNull { lines.getOrNull(it)?.isBackground == false } ?: -1 else -1
                val isInGapWithMain = if (item.isBackground && pairedMainLineIndex != -1) {
                    val pairedMainLine = lines[pairedMainLineIndex]
                    effectivePlaybackPosition >= pairedMainLine.time && effectivePlaybackPosition <= item.time
                } else false
                val bgVisible = !item.isBackground || (activeLineIndices.contains(pairedMainLineIndex) || activeLineIndices.contains(index) || isInGapWithMain)

                MetroLyricsLine(
                    entry = item,
                    nextEntryTime = lines.getOrNull(index + 1)?.time,
                    effectivePlaybackPosition = effectivePlaybackPosition,
                    lyricsOffset = lyricsOffset,
                    isSynced = isSynced,
                    isActive = activeLineIndices.contains(index),
                    distanceFromCurrent = kotlin.math.abs(index - deferredCurrentLineIndex),
                    lyricsTextPosition = lyricsTextPosition,
                    textColor = textColor,
                    showRomanized = showRomanized,
                    showTranscribed = hasActiveTranscriptions,
                    showTranslated = hasActiveTranslations,
                    lyricsBold = lyricsBold,
                    isAutoScrollActive = isAutoScrollEnabled,
                    isSelectionModeActive = isSelectionModeActive,
                    isSelected = isSelected,
                    expressiveAccent = expressiveAccent,
                    bgVisible = bgVisible,
                    onClick = {
                        if (isSelectionModeActive) {
                            if (isSelected) {
                                selectedIndices.remove(index)
                                if (selectedIndices.isEmpty()) isSelectionModeActive = false
                            } else {
                                if (selectedIndices.size < maxSelectionLimit) selectedIndices.add(index)
                                else showMaxSelectionToast = true
                            }
                        } else if (isSynced && changeLyrics && !isGuest) {
                            val lyricsOffsetVal = currentSong?.song?.lyricsOffset ?: 0
                            playerConnection.seekTo((item.time - lyricsOffsetVal).coerceAtLeast(0))
                            scrollTargetIndex = index
                            isAutoScrollEnabled = true
                            lastPreviewTime = 0L
                        }
                    },
                    onLongClick = {
                        if (!isSelectionModeActive) {
                            isSelectionModeActive = true
                            selectedIndices.add(index)
                        } else if (!isSelected && selectedIndices.size < maxSelectionLimit) {
                            selectedIndices.add(index)
                        } else if (!isSelected) {
                            showMaxSelectionToast = true
                        }
                    }
                )
            }

            BoxWithConstraints(
                contentAlignment = Alignment.TopCenter,
                modifier = Modifier.fillMaxSize().padding(bottom = 12.dp)
            ) {
                val maxHeightPx = constraints.maxHeight.toFloat()
                val metroAnchorRatio = if (isLandscape || useNewPlayerDesign) 0.5f else APPLE_MUSIC_ANCHOR_RATIO
                val anchorY = maxHeightPx * metroAnchorRatio
                val lineHeightPx = with(density) { LYRICS_ITEM_FALLBACK_HEIGHT_DP.toPx() }
                val constraintLineHeightPx = with(density) { 120.dp.toPx() }
                var previousActiveListIndex by remember(lyrics, lines) { mutableIntStateOf(activeListIndex) }
                val scrollingDown = activeListIndex >= previousActiveListIndex
                LaunchedEffect(activeListIndex) {
                    previousActiveListIndex = activeListIndex
                }

                val positions = remember(itemHeights.toMap(), activeListIndex, mergedLyricsList, useNewPlayerDesign) {
                    val map = mutableMapOf<Int, Float>()
                    if (activeListIndex == -1 || mergedLyricsList.isEmpty()) return@remember map
                    
                    val indicatorHeightPx = with(density) { 72.dp.toPx() }
                    val activeItem = mergedLyricsList[activeListIndex]
                    val activeHeight = itemHeights[activeListIndex]?.toFloat()
                        ?: (if (activeItem is LyricsListItem.Indicator) indicatorHeightPx else lineHeightPx)
                    val activeTopOffset = if (useNewPlayerDesign) -activeHeight / 2f else 0f
                    map[activeListIndex] = activeTopOffset
                    var currentY = activeTopOffset
                    for (i in activeListIndex - 1 downTo 0) {
                        val item = mergedLyricsList[i]
                        val height = itemHeights[i]?.toFloat() ?: (if (item is LyricsListItem.Indicator) indicatorHeightPx else lineHeightPx)
                        val noGap = (item as? LyricsListItem.Line)?.entry?.isBackground == true || item is LyricsListItem.Indicator
                        currentY -= (height + if (noGap) 0f else with(density) { LYRICS_ITEM_GAP_DP.toPx() })
                        map[i] = currentY
                    }
                    currentY = activeTopOffset
                    for (i in activeListIndex until mergedLyricsList.size - 1) {
                        val currentItem = mergedLyricsList[i]
                        val nextItem = mergedLyricsList[i + 1]
                        val height = itemHeights[i]?.toFloat() ?: (if (currentItem is LyricsListItem.Indicator) indicatorHeightPx else lineHeightPx)
                        val nextNoGap = (nextItem as? LyricsListItem.Line)?.entry?.isBackground == true || nextItem is LyricsListItem.Indicator
                        currentY += (height + if (nextNoGap) 0f else with(density) { LYRICS_ITEM_GAP_DP.toPx() })
                        map[i + 1] = currentY
                    }
                    map
                }

                val minOffset = remember(itemHeights.toMap(), mergedLyricsList, activeListIndex, anchorY) {
                    if (mergedLyricsList.isEmpty() || activeListIndex == -1) return@remember 0f
                    val indicatorHeightPx = with(density) { 72.dp.toPx() }
                    val totalBelow = (activeListIndex until mergedLyricsList.size - 1).sumOf { i ->
                        val currentItem = mergedLyricsList[i]
                        val nextItem = mergedLyricsList[i + 1]
                        val height = itemHeights[i]?.toFloat() ?: (if (currentItem is LyricsListItem.Indicator) indicatorHeightPx else constraintLineHeightPx)
                        val nextNoGap = (nextItem as? LyricsListItem.Line)?.entry?.isBackground == true || nextItem is LyricsListItem.Indicator
                        (height + if (nextNoGap) 0f else with(density) { LYRICS_ITEM_GAP_DP.toPx() }).toDouble()
                    }.toFloat()
                    val lastItem = mergedLyricsList.last()
                    val lastHeight = itemHeights[mergedLyricsList.size - 1]?.toFloat() ?: (if (lastItem is LyricsListItem.Indicator) indicatorHeightPx else constraintLineHeightPx)
                    with(density) { 100.dp.toPx() } - anchorY - totalBelow - lastHeight
                }

                val maxOffset = remember(itemHeights.toMap(), mergedLyricsList, activeListIndex, maxHeightPx, anchorY) {
                    if (mergedLyricsList.isEmpty() || activeListIndex == -1) return@remember 0f
                    val indicatorHeightPx = with(density) { 72.dp.toPx() }
                    val totalAbove = (0 until activeListIndex).sumOf { i ->
                        val item = mergedLyricsList[i]
                        val height = itemHeights[i]?.toFloat() ?: (if (item is LyricsListItem.Indicator) indicatorHeightPx else constraintLineHeightPx)
                        val noGap = (item as? LyricsListItem.Line)?.entry?.isBackground == true || item is LyricsListItem.Indicator
                        (height + if (noGap) 0f else with(density) { LYRICS_ITEM_GAP_DP.toPx() }).toDouble()
                    }.toFloat()
                    maxHeightPx - with(density) { 150.dp.toPx() } - anchorY + totalAbove
                }

                val scrollClampMin = minOf(minOffset, maxOffset)
                val scrollClampMax = maxOf(minOffset, maxOffset)
                val currentClampMin by rememberUpdatedState(scrollClampMin)
                val currentClampMax by rememberUpdatedState(scrollClampMax)

                LaunchedEffect(scrollClampMin, scrollClampMax) {
                    if (userManualOffset < scrollClampMin || userManualOffset > scrollClampMax) {
                        userManualOffset = userManualOffset.coerceIn(scrollClampMin, scrollClampMax)
                    }
                }

                LaunchedEffect(isAutoScrollEnabled, mergedLyricsList.size) {
                    if (isAutoScrollEnabled) {
                        flingJob?.cancel()
                        flingJob = null
                        val start = userManualOffset
                        if (kotlin.math.abs(start) < 1f) {
                            userManualOffset = 0f
                            return@LaunchedEffect
                        }
                        val anim = androidx.compose.animation.core.Animatable(start)
                        anim.animateTo(0f, tween((kotlin.math.abs(start) / 4f).toInt().coerceIn(200, 600), easing = METRO_LYRICS_SCROLL_EASING)) {
                            userManualOffset = value
                        }
                        userManualOffset = 0f
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .fadingEdge(
                            top = if (useNewPlayerDesign) LYRICS_FADE_TOP_DP else 48.dp,
                            bottom = LYRICS_FADE_BOTTOM_DP
                        )
                        .clipToBounds()
                        .pointerInput(Unit) {
                            coroutineScope {
                                awaitEachGesture {
                                    val down = awaitFirstDown(requireUnconsumed = false)
                                    flingJob?.cancel()
                                    velocityTracker.resetTracking()
                                    velocityTracker.addPosition(down.uptimeMillis, down.position)
                                    
                                    var dragConsumed = false
                                    verticalDrag(down.id) { change ->
                                        val dragAmount = change.positionChange().y
                                        velocityTracker.addPosition(change.uptimeMillis, change.position)
                                        
                                        val clampMin = currentClampMin
                                        val clampMax = currentClampMax
                                        val newOffset = userManualOffset + dragAmount
                                        if (newOffset in clampMin..clampMax) {
                                            userManualOffset = newOffset
                                            dragConsumed = true
                                            change.consume()
                                        } else {
                                            val overscroll = if (newOffset < clampMin) newOffset - clampMin else newOffset - clampMax
                                            val friction = 0.35f / (1f + kotlin.math.abs(overscroll) / 300f)
                                            userManualOffset = (userManualOffset + dragAmount * friction).coerceIn(
                                                clampMin - 150f,
                                                clampMax + 150f
                                            )
                                            change.consume()
                                        }
                                        isAutoScrollEnabled = false
                                        lastPreviewTime = System.currentTimeMillis()
                                    }
                                    
                                    if (isAutoScrollEnabled) return@awaitEachGesture
                                    
                                    val velocity = velocityTracker.calculateVelocity().y
                                    if (kotlin.math.abs(velocity) > 100f) {
                                        flingJob = launch {
                                            val animState = AnimationState(
                                                initialValue = userManualOffset,
                                                initialVelocity = velocity
                                            )
                                            animState.animateDecay(decayAnimSpec) {
                                                val clampMin = currentClampMin
                                                val clampMax = currentClampMax
                                                if (value in clampMin..clampMax) {
                                                    userManualOffset = value
                                                } else {
                                                    val target = value.coerceIn(clampMin, clampMax)
                                                    cancelAnimation()
                                                    launch {
                                                        androidx.compose.animation.core.Animatable(userManualOffset).animateTo(
                                                            targetValue = target,
                                                            animationSpec = androidx.compose.animation.core.spring(
                                                                dampingRatio = androidx.compose.animation.core.Spring.DampingRatioLowBouncy,
                                                                stiffness = androidx.compose.animation.core.Spring.StiffnessMedium
                                                            )
                                                        ) {
                                                            userManualOffset = value
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    } else {
                                        val clampMin = currentClampMin
                                        val clampMax = currentClampMax
                                        if (userManualOffset < clampMin || userManualOffset > clampMax) {
                                            val target = userManualOffset.coerceIn(clampMin, clampMax)
                                            flingJob = launch {
                                                androidx.compose.animation.core.Animatable(userManualOffset).animateTo(
                                                    targetValue = target,
                                                    animationSpec = tween(300, easing = METRO_LYRICS_SCROLL_EASING)
                                                ) {
                                                    userManualOffset = value
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                ) {
                    if (isLyricsProviderShown) {
                        val targetProviderBase = anchorY + (positions[0] ?: 0f) - with(density) { 32.dp.toPx() }
                        val animatedProviderBase by animateFloatAsState(
                            targetValue = targetProviderBase,
                            animationSpec = if (isInitialLayout || !isAutoScrollEnabled) snap()
                            else {
                                tween(750, 0, FastOutSlowInEasing)
                            },
                            label = "lyricsProviderOffset"
                        )
                        Text(
                            text = "Lyrics from ${lyricsEntity?.provider}",
                            fontSize = 12.sp,
                            color = providerTextColor.copy(alpha = if (isInitialLayout) 0f else 0.6f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .offset { IntOffset(0, (animatedProviderBase + userManualOffset).roundToInt()) }
                                .padding(horizontal = 24.dp, vertical = 4.dp),
                            textAlign = TextAlign.Center
                        )
                    }

                    mergedLyricsList.forEachIndexed { listIndex, listItem ->
                        key(listItem) {
                            val directionalSteps = if (scrollingDown) {
                                (listIndex - activeListIndex).coerceAtLeast(0)
                            } else {
                                (activeListIndex - listIndex).coerceAtLeast(0)
                            }
                            val targetOffset = anchorY + (positions[listIndex] ?: ((listIndex - activeListIndex) * lineHeightPx))
                            
                            val frozenOffset = remember { androidx.compose.runtime.mutableFloatStateOf(targetOffset) }
                            LaunchedEffect(isAutoScrollEnabled, targetOffset, isInitialLayout) {
                                if (isAutoScrollEnabled || isInitialLayout) {
                                    frozenOffset.floatValue = targetOffset
                                }
                            }
                            
                            val animatedOffset by animateFloatAsState(
                                targetValue = if (isAutoScrollEnabled) targetOffset else frozenOffset.floatValue,
                                animationSpec = if (isInitialLayout || !isAutoScrollEnabled) snap() 
                                                else {
                                                    tween(
                                                        durationMillis = 750,
                                                        delayMillis = (directionalSteps * LYRICS_STAGGER_DELAY_PER_DISTANCE).coerceAtMost(LYRICS_STAGGER_DELAY_MAX_MS),
                                                        easing = FastOutSlowInEasing
                                                    )
                                                },
                                label = "lyricStaggeredOffset_$listIndex"
                            )
                            
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .graphicsLayer {
                                        alpha = if (isInitialLayout) 0f else 1f
                                    }
                                    .layout { measurable, constraints ->
                                        val placeable = measurable.measure(constraints.copy(maxHeight = Constraints.Infinity))
                                        itemHeights[listIndex] = placeable.height
                                        layout(placeable.width, 0) {
                                            placeable.place(0, 0)
                                        }
                                    }
                                    .offset { IntOffset(0, (animatedOffset + userManualOffset).roundToInt()) }
                            ) {
                                when (listItem) {
                                    is LyricsListItem.Line -> {
                                        metroLyricsLineWrapper(listItem.index, listItem.entry)
                                    }
                                    is LyricsListItem.Indicator -> {
                                        val indicatorVisible = isAutoScrollEnabled &&
                                            currentPlaybackPosition >= listItem.gapStartMs &&
                                            currentPlaybackPosition <= listItem.gapEndMs - 650L
                                        IntervalIndicator(
                                            gapStartMs = listItem.gapStartMs,
                                            gapEndMs = listItem.gapEndMs - 650L,
                                            currentPositionMs = currentPlaybackPosition,
                                            visible = indicatorVisible,
                                            color = expressiveAccent,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 24.dp)
                                                .wrapContentWidth(Alignment.CenterHorizontally)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        } else {
            val lyricsOffset = currentSong?.song?.lyricsOffset?.toLong() ?: 0L
            val lyricClock = rememberLyricClock(
                trackKey = currentSong?.id,
                positionProvider = { (sliderPositionProvider() ?: playerConnection.player.currentPosition).coerceAtLeast(0L) + lyricsOffset },
                isPlaying = isPlaying,
            )

            val displayLines = remember(lines, lyricsAnimationStyle, isSynced) {
                if (lyricsAnimationStyle == LyricsAnimationStyle.VIVIMUSIC_1 && isSynced) {
                    lines.filterNot { it === LyricsEntry.HEAD_LYRICS_ENTRY }.withInstrumentalGaps()
                } else {
                    lines
                }
            }

            val lineAlignments = remember(displayLines) {
                computeLineAlignments(displayLines)
            }
            val isDuet = remember(lineAlignments) {
                lineAlignments.any { it == LyricAlignment.End }
            }

            val activeRows by remember(displayLines, isSynced, lyricClock) {
                derivedStateOf {
                    if (!isSynced) emptyList() else activeLyricRows(displayLines, lyricClock.longValue)
                }
            }
            val scrollLine = focusRowFor(displayLines, activeRows)
            val leadLine by remember(displayLines, isSynced, lyricClock) {
                derivedStateOf {
                    if (!isSynced) -1
                    else {
                        val now = lyricClock.longValue
                        focusRowFor(displayLines, activeLyricRows(displayLines, now + scrollLead(displayLines, now)))
                    }
                }
            }
            val focusLine = if (leadLine >= 0) leadLine else scrollLine

            var run by remember(displayLines) { mutableStateOf(ScrollRun(0, 0f, LYRIC_SETTLE_MS)) }
            val since = remember(displayLines) { mutableFloatStateOf(0f) }
            LaunchedEffect(run.id) {
                if (run.id == 0) return@LaunchedEffect
                animate(
                    initialValue = 0f,
                    targetValue = run.spanMs,
                    animationSpec = tween(run.spanMs.toInt(), easing = LinearEasing),
                ) { value, _ -> since.floatValue = value }
            }

            var placed by remember(currentSong?.id) { mutableStateOf(false) }

            LaunchedEffect(focusLine, showLyrics, isAutoScrollEnabled, isPlaying, displayLines, anchorRatio, isLyricsProviderShown) {
                if (lyricsAnimationStyle == LyricsAnimationStyle.VIVIMUSIC_1 &&
                    isSynced && isAutoScrollEnabled && showLyrics && focusLine >= 0 && focusLine in displayLines.indices
                ) {
                    snapshotFlow { lazyListState.layoutInfo }.first {
                        it.viewportSize.height > 0 && it.beforeContentPadding > 0
                    }
                    val targetIndex = if (isLyricsProviderShown) focusLine + 1 else focusLine
                    val visible = lazyListState.layoutInfo.visibleItemsInfo.firstOrNull { it.index == targetIndex }
                    val anchorDistance: (Int, Int) -> Float = { itemOffset, itemSize ->
                        val info = lazyListState.layoutInfo
                        val viewportHeight = info.viewportEndOffset - info.viewportStartOffset
                        val anchor = info.viewportStartOffset + (viewportHeight * anchorRatio).toInt()
                        (itemOffset + itemSize / 2 - anchor).toFloat()
                    }
                    when {
                        !placed -> {
                            lazyListState.scrollToItem(targetIndex, scrollOffset = 0)
                            lazyListState.layoutInfo.visibleItemsInfo
                                .firstOrNull { it.index == targetIndex }
                                ?.let { lazyListState.scrollBy(anchorDistance(it.offset, it.size)) }
                            placed = true
                        }
                        visible != null -> {
                            val span = scrollLead(displayLines, lyricClock.longValue).toInt()
                            val distance = anchorDistance(visible.offset, visible.size)
                            if (kotlin.math.abs(distance) > 4) {
                                run = ScrollRun(run.id + 1, distance, span)
                                lazyListState.animateScrollBy(
                                    value = distance,
                                    animationSpec = tween(durationMillis = span, easing = LYRIC_EASING)
                                )
                            }
                        }
                        else -> {
                            lazyListState.animateScrollToItem(targetIndex, scrollOffset = 0)
                            lazyListState.layoutInfo.visibleItemsInfo
                                .firstOrNull { it.index == targetIndex }
                                ?.let {
                                    val distance = anchorDistance(it.offset, it.size)
                                    if (kotlin.math.abs(distance) > 4) {
                                        lazyListState.animateScrollBy(
                                            value = distance,
                                            animationSpec = tween(durationMillis = LYRIC_SETTLE_MS, easing = LYRIC_EASING)
                                        )
                                    }
                                }
                        }
                    }
                }
            }

            LazyColumn(
            state = lazyListState,
            verticalArrangement = Arrangement.spacedBy(
                if (lyricsAnimationStyle == LyricsAnimationStyle.VIVIMUSIC_1) 6.dp else 0.dp
            ),
            contentPadding = if (lyricsAnimationStyle == LyricsAnimationStyle.VIVIMUSIC_1) {
                PaddingValues(
                    top = totalMaxHeight * anchorRatio,
                    bottom = totalMaxHeight * (1f - anchorRatio),
                    start = 0.dp,
                    end = 0.dp,
                )
            } else {
                WindowInsets.systemBars
                    .only(WindowInsetsSides.Top)
                    .add(WindowInsets(top = totalMaxHeight / 3, bottom = totalMaxHeight / 2))
                    .asPaddingValues()
            },
            modifier = Modifier
                .fadingEdge(vertical = 32.dp)
                .nestedScroll(remember {
                    object : NestedScrollConnection {
                        override fun onPostScroll(
                            consumed: Offset,
                            available: Offset,
                            source: NestedScrollSource
                        ): Offset {
                            if (source == NestedScrollSource.UserInput) {
                                isAutoScrollEnabled = false
                            }
                            if (!isSelectionModeActive) { // Only update preview time if not selecting
                                lastPreviewTime = System.currentTimeMillis()
                            }
                            return super.onPostScroll(consumed, available, source)
                        }

                        override suspend fun onPostFling(
                            consumed: Velocity,
                            available: Velocity
                        ): Velocity {
                            isAutoScrollEnabled = false
                            if (!isSelectionModeActive) { // Only update preview time if not selecting
                                lastPreviewTime = System.currentTimeMillis()
                            }
                            return super.onPostFling(consumed, available)
                        }
                    }
                })
        ) {

            // Show lyrics provider at the top, scrolling with content
            if (isLyricsProviderShown) {
                item {
                    Text(
                        text = "Lyrics from ${lyricsEntity?.provider}",
                        fontSize = 12.sp,
                        color = providerTextColor.copy(alpha = 0.6f),
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            }

            if (lyrics == null) {
                item {
                    ShimmerHost {
                        repeat(10) {
                            Box(
                                contentAlignment = when (lyricsTextPosition) {
                                    LyricsPosition.LEFT -> Alignment.CenterStart
                                    LyricsPosition.CENTER -> Alignment.Center
                                    LyricsPosition.RIGHT -> Alignment.CenterEnd
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 24.dp, vertical = 4.dp)
                            ) {
                                TextPlaceholder()
                            }
                        }
                    }
                }
            } else {
                val lyricsOffset = currentSong?.song?.lyricsOffset?.toLong() ?: 0L
                val effectivePlaybackPosition = currentPlaybackPosition + lyricsOffset

                itemsIndexed(
                    items = displayLines,
                    key = { index, item -> "$index-${item.time}" } // Add stable key
                ) { index, item ->
                    val isSelected = selectedIndices.contains(index)
                    if (lyricsAnimationStyle == LyricsAnimationStyle.VIVIMUSIC_1) {
                        val romanizedText by item.romanizedTextFlow.collectAsState()
                        val transcribedText by item.transcribedTextFlow.collectAsState()
                        val effectivePronunciationText = if (hasActiveTranscriptions && !transcribedText.isNullOrBlank()) {
                            transcribedText
                        } else if (showRomanized && !romanizedText.isNullOrBlank()) {
                            romanizedText
                        } else {
                            null
                        }
                        val isPronunciationAvailable = effectivePronunciationText != null
                        val mainText = if (romanizeAsMain && isPronunciationAvailable) effectivePronunciationText!! else item.text
                        val subText = if (romanizeAsMain && isPronunciationAvailable) item.text else effectivePronunciationText

                        val nextEntryTime = displayLines.getOrNull(index + 1)?.time
                        val lyricLine = remember(item, nextEntryTime, mainText) {
                            if (romanizeAsMain && isPronunciationAvailable) {
                                ViviLyricLine(
                                    timeMs = item.time,
                                    text = mainText,
                                    words = emptyList(),
                                    sungUntilMs = nextEntryTime
                                )
                            } else {
                                item.toViviLyricLine(nextEntryTime)
                            }
                        }

                        val isActive = isSynced && index in activeRows
                        val offset = if (scrollLine < 0) 0 else index - scrollLine
                        val distanceFromCurrent = kotlin.math.abs(offset)
                        val sung = offset < 0
                        val step = distanceFromCurrent.coerceAtMost(LINE_FALLOFF_ALPHA_PHONE.lastIndex)

                        val tail by animateFloatAsState(
                            targetValue = if (sung) 1f else UNSUNG_ALPHA,
                            label = "lyricTail_$index",
                        )

                        val targetBlur = when {
                            !isSynced || !isAutoScrollEnabled || isActive || isSelectionModeActive -> 0.dp
                            else -> LINE_FALLOFF_BLUR[step.coerceAtMost(LINE_FALLOFF_BLUR.lastIndex)]
                        }

                        val animatedBlur by animateDpAsState(
                            targetValue = targetBlur,
                            animationSpec = tween(LYRIC_SETTLE_MS, easing = LYRIC_EASING),
                            label = "lyricBlur"
                        )

                        val targetAlpha = when {
                            !isSynced || (isSelectionModeActive && isSelected) -> 1f
                            isActive -> 1f
                            else -> LINE_FALLOFF_ALPHA_PHONE[step]
                        }

                        val animatedAlpha by animateFloatAsState(
                            targetValue = targetAlpha,
                            animationSpec = tween(LYRIC_SETTLE_MS, easing = LYRIC_EASING),
                            label = "lyricAlpha"
                        )

                        val behind = if (run.delta >= 0f) index - focusLine else focusLine - index
                        val staggerDelay = behind.coerceIn(0, STAGGER_STEPS) * STAGGER_FRACTION * run.durationMs
                        val staggerModifier = Modifier.graphicsLayer {
                            translationY = if (staggerDelay <= 0f) {
                                0f
                            } else {
                                val elapsed = since.floatValue
                                run.delta * (
                                    LYRIC_EASING.transform((elapsed / run.durationMs).coerceIn(0f, 1f)) -
                                    LYRIC_EASING.transform(((elapsed - staggerDelay) / run.durationMs).coerceIn(0f, 1f))
                                )
                            }
                        }

                        val interaction = remember { MutableInteractionSource() }
                        val pressed by interaction.collectIsPressedAsState()

                        val scale by animateFloatAsState(
                            targetValue = when {
                                pressed -> PRESSED_SCALE
                                isActive -> 1f
                                else -> INACTIVE_SCALE
                            },
                            animationSpec = tween(
                                durationMillis = if (pressed) 120 else LYRIC_SETTLE_MS,
                                easing = LYRIC_EASING,
                            ),
                            label = "lyricScale"
                        )

                        val glow by animateFloatAsState(
                            targetValue = if (isActive) GLOW_ALPHA else 0f,
                            animationSpec = tween(durationMillis = 420),
                            label = "lyricGlow"
                        )

                        val alignEnd = isDuet && lineAlignments.getOrNull(index) == LyricAlignment.End
                        val isGroup = item.agent?.lowercase() in listOf("v1000", "group")

                        val agentTextAlign = when {
                            isGroup -> TextAlign.Center
                            isDuet -> if (alignEnd) TextAlign.Right else TextAlign.Left
                            else -> when (lyricsTextPosition) {
                                LyricsPosition.LEFT -> TextAlign.Left
                                LyricsPosition.CENTER -> TextAlign.Center
                                LyricsPosition.RIGHT -> TextAlign.Right
                            }
                        }

                        val agentAlignment = when (agentTextAlign) {
                            TextAlign.Center -> Alignment.CenterHorizontally
                            TextAlign.End, TextAlign.Right -> Alignment.End
                            else -> Alignment.Start
                        }

                        if (item.isInstrumental) {
                            val until = displayLines.getOrNull(index + 1)?.time ?: (item.time + 4000L)
                            if (until - item.time >= MIN_GAP_MS) {
                                InstrumentalCookieIndicator(
                                    timeMs = item.time,
                                    untilMs = until,
                                    isActive = isActive,
                                    clock = lyricClock,
                                    color = expressiveAccent,
                                    lineAlpha = animatedAlpha,
                                    blurRadius = animatedBlur,
                                    glowRoom = GLOW_ROOM,
                                    alignment = agentAlignment,
                                    modifier = staggerModifier,
                                    onSeek = {
                                        if (isSynced && changeLyrics && !isGuest) {
                                            val lyricsOffsetVal = currentSong?.song?.lyricsOffset ?: 0
                                            playerConnection.seekTo((item.time - lyricsOffsetVal).coerceAtLeast(0))
                                            isAutoScrollEnabled = true
                                            scope.launch {
                                                val targetIndex = if (isLyricsProviderShown) index + 1 else index
                                                lazyListState.animateScrollToItem(targetIndex, scrollOffset = 0)
                                            }
                                            lastPreviewTime = 0L
                                        }
                                    }
                                )
                            }
                            return@itemsIndexed
                        }

                        val transformOrigin = when (agentTextAlign) {
                            TextAlign.End, TextAlign.Right -> TransformOrigin(1f, 0.5f)
                            TextAlign.Center -> TransformOrigin(0.5f, 0.5f)
                            else -> TransformOrigin(0f, 0.5f)
                        }

                        val itemModifier = Modifier
                            .fillMaxWidth()
                            .padding(
                                start = if (isDuet && alignEnd && !isGroup) DUET_LANE else 0.dp,
                                end = if (isDuet && !alignEnd && !isGroup) DUET_LANE else 0.dp,
                            )
                            .graphicsLayer {
                                this.scaleX = scale
                                this.scaleY = scale
                                this.transformOrigin = transformOrigin
                                this.alpha = animatedAlpha
                                // translationY lives on the outer Box so it doesn't fight
                                // AnimatedVisibility's expandVertically clip region
                            }
                            .blur(animatedBlur, BlurredEdgeTreatment.Unbounded)
                            .clip(RoundedCornerShape(10.dp))
                            .combinedClickable(
                                enabled = true,
                                interactionSource = interaction,
                                indication = LocalIndication.current,
                                onClick = {
                                    if (isSelectionModeActive) {
                                        if (isSelected) {
                                            selectedIndices.remove(index)
                                            if (selectedIndices.isEmpty()) isSelectionModeActive = false
                                        } else {
                                            if (selectedIndices.size < maxSelectionLimit) selectedIndices.add(index)
                                            else showMaxSelectionToast = true
                                        }
                                    } else if (isSynced && changeLyrics && !isGuest) {
                                        val lyricsOffsetVal = currentSong?.song?.lyricsOffset ?: 0
                                        playerConnection.seekTo((item.time - lyricsOffsetVal).coerceAtLeast(0))
                                        isAutoScrollEnabled = true
                                        scope.launch {
                                            val targetIndex = if (isLyricsProviderShown) index + 1 else index
                                            val itemInfo = lazyListState.layoutInfo.visibleItemsInfo.firstOrNull { it.index == targetIndex }
                                            if (itemInfo != null) {
                                                val viewportHeight = lazyListState.layoutInfo.viewportEndOffset - lazyListState.layoutInfo.viewportStartOffset
                                                val anchor = lazyListState.layoutInfo.viewportStartOffset + (viewportHeight * anchorRatio).toInt()
                                                val itemCenter = itemInfo.offset + itemInfo.size / 2
                                                val offset = (itemCenter - anchor).toFloat()
                                                if (kotlin.math.abs(offset) > 4) {
                                                    lazyListState.animateScrollBy(
                                                        value = offset,
                                                        animationSpec = tween(durationMillis = 600, easing = LYRIC_EASING)
                                                    )
                                                }
                                            } else {
                                                lazyListState.animateScrollToItem(targetIndex, scrollOffset = 0)
                                            }
                                        }
                                        lastPreviewTime = 0L
                                    }
                                },
                                onLongClick = {
                                    if (!isSelectionModeActive) {
                                        isSelectionModeActive = true
                                        selectedIndices.add(index)
                                    } else if (!isSelected && selectedIndices.size < maxSelectionLimit) {
                                        selectedIndices.add(index)
                                    } else if (!isSelected) {
                                        showMaxSelectionToast = true
                                    }
                                }
                            )
                            .background(
                                if (isSelected && isSelectionModeActive)
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)
                                else Color.Transparent
                            )
                            .padding(vertical = 2.dp)

                        val boxAlignment = when (agentTextAlign) {
                            TextAlign.Center -> Alignment.Center
                            TextAlign.End, TextAlign.Right -> Alignment.CenterEnd
                            else -> Alignment.CenterStart
                        }

                        val lineTextColor = textColor

                        val pairedMainIndex = remember(displayLines, index) {
                            (index - 1 downTo 0).firstOrNull { !displayLines[it].isBackground && !displayLines[it].isInstrumental } ?: -1
                        }
                        val bgVisible = !item.isBackground || isSelectionModeActive ||
                            (index in activeRows || index == focusLine) ||
                            (pairedMainIndex != -1 && (pairedMainIndex in activeRows || pairedMainIndex == focusLine))
                        val closeDelayMs = if (item.isBackground && index < focusLine) run.durationMs else 0

                        AnimatedVisibility(
                            visible = bgVisible,
                            enter = fadeIn(tween(280)) + expandVertically(tween(320, easing = LYRIC_EASING)),
                            exit = fadeOut(tween(280, delayMillis = closeDelayMs)) +
                                shrinkVertically(tween(320, delayMillis = closeDelayMs, easing = LYRIC_EASING)),
                            modifier = staggerModifier
                        ) {
                            Column(
                                modifier = itemModifier,
                                horizontalAlignment = when (agentTextAlign) {
                                    TextAlign.Center -> Alignment.CenterHorizontally
                                    TextAlign.End, TextAlign.Right -> Alignment.End
                                    else -> Alignment.Start
                                }
                            ) {
                            if (lyricLine.isWordSynced) {
                                var layout by remember(lyricLine.text) { mutableStateOf<TextLayoutResult?>(null) }
                                val growth = remember { CharGrowth() }

                                val phase = remember(lyricLine, lyricClock) {
                                    derivedStateOf(structuralEqualityPolicy()) {
                                        val now = lyricClock.value
                                        when {
                                            now < lyricLine.animatesFromMs -> PHASE_BEFORE
                                            now > lyricLine.animatesUntilMs -> PHASE_AFTER
                                            else -> PHASE_MOVING
                                        }
                                    }
                                }

                                val drawnAt: () -> Long = {
                                    when (phase.value) {
                                        PHASE_MOVING -> lyricClock.value
                                        PHASE_BEFORE -> lyricLine.animatesFromMs - 1
                                        else -> lyricLine.animatesUntilMs + 1
                                    }
                                }

                                val room = Modifier.padding(GLOW_ROOM)

                                val riseAgainst: (Modifier) -> Modifier = { inner ->
                                    Modifier
                                        .drawWithContent {
                                            val measured = layout
                                            if (measured == null || lyricLine.words.isEmpty()) {
                                                drawContent()
                                            } else {
                                                riseWith(
                                                    layout = measured,
                                                    line = lyricLine,
                                                    positionMs = drawnAt(),
                                                    inset = GLOW_ROOM.toPx(),
                                                    peak = WORD_RISE.toPx(),
                                                    growth = growth,
                                                )
                                            }
                                        }
                                        .then(inner)
                                }

                                val sweep = Modifier.drawWithContent {
                                    val position = drawnAt()
                                    when {
                                        position >= lyricLine.endMs -> drawContent()
                                        position <= lyricLine.animatesFromMs -> Unit
                                        else -> layout?.let {
                                            sweepTo(
                                                layout = it,
                                                line = lyricLine,
                                                positionMs = position,
                                                revealedChars = lyricLine.revealedChars(position),
                                                spans = lyricLine.sweepSpans,
                                                feather = isActive,
                                            )
                                        }
                                    }
                                }

                                val isPureBacking = item.isBackground || (lyricLine.text.trim().startsWith("(") && lyricLine.text.trim().endsWith(")"))

                                val lyricTextDirection = remember(lyricLine.text) {
                                    resolveLyricTextDirection(lyricLine.text)
                                }
                                val isRtlLyric = remember(lyricLine.text) { lyricLine.text.containsRtlScript() }
                                val isComplexLyric = remember(lyricLine.text) { lyricLine.text.containsComplexIndicOrSeaScript() }
                                val isComplexOrRtlLyric = isRtlLyric || isComplexLyric

                                val lyricLineHeight = when {
                                    isPureBacking -> when {
                                        isRtlLyric -> BACKING_RTL_LINE_HEIGHT
                                        isComplexLyric -> BACKING_COMPLEX_LINE_HEIGHT
                                        else -> BACKING_LINE_HEIGHT
                                    }
                                    isSynced -> when {
                                        isRtlLyric -> SYNCED_RTL_LINE_HEIGHT
                                        isComplexLyric -> SYNCED_COMPLEX_LINE_HEIGHT
                                        else -> SYNCED_LINE_HEIGHT
                                    }
                                    else -> when {
                                        isRtlLyric -> UNSYNCED_RTL_LINE_HEIGHT
                                        isComplexLyric -> UNSYNCED_COMPLEX_LINE_HEIGHT
                                        else -> UNSYNCED_LINE_HEIGHT
                                    }
                                }

                                val lyricStyle = MaterialTheme.typography.headlineLarge.copy(
                                    fontSize = if (isPureBacking) BACKING_FONT_SIZE else if (isSynced) SYNCED_FONT_SIZE else UNSYNCED_FONT_SIZE,
                                    lineHeight = lyricLineHeight,
                                    letterSpacing = if (isComplexOrRtlLyric) TextUnit.Unspecified else MaterialTheme.typography.headlineLarge.letterSpacing,
                                    fontStyle = if (isPureBacking) FontStyle.Italic else FontStyle.Normal,
                                    // Cap at Bold (700) to avoid heavy ExtraBold strokes and synthetic Skia faux-bold
                                    fontWeight = if (lyricsBold) FontWeight.Bold else FontWeight.Normal,
                                    textAlign = agentTextAlign,
                                    textDirection = lyricTextDirection,
                                    platformStyle = if (isComplexOrRtlLyric) PlatformTextStyle(includeFontPadding = true) else null,
                                )

                                val effectiveColor = if (isPureBacking) lineTextColor.copy(alpha = BACKING_ALPHA) else lineTextColor

                                val styledAnnotatedText = remember(lyricLine.text, isPureBacking, effectiveColor) {
                                    if (isPureBacking) {
                                        AnnotatedString(lyricLine.text)
                                    } else {
                                        val parenRegex = Regex("\\([^)]+\\)")
                                        if (!parenRegex.containsMatchIn(lyricLine.text)) {
                                            AnnotatedString(lyricLine.text)
                                        } else {
                                            buildAnnotatedString {
                                                append(lyricLine.text)
                                                parenRegex.findAll(lyricLine.text).forEach { match ->
                                                    addStyle(
                                                        SpanStyle(
                                                            fontSize = BACKING_FONT_SIZE,
                                                            fontStyle = FontStyle.Italic,
                                                            color = effectiveColor.copy(alpha = BACKING_ALPHA)
                                                        ),
                                                        match.range.first,
                                                        match.range.last + 1
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                val styledUnlitAnnotatedText = remember(lyricLine.text, isPureBacking, effectiveColor, tail) {
                                    if (isPureBacking) {
                                        AnnotatedString(lyricLine.text)
                                    } else {
                                        val parenRegex = Regex("\\([^)]+\\)")
                                        if (!parenRegex.containsMatchIn(lyricLine.text)) {
                                            AnnotatedString(lyricLine.text)
                                        } else {
                                            buildAnnotatedString {
                                                append(lyricLine.text)
                                                parenRegex.findAll(lyricLine.text).forEach { match ->
                                                    addStyle(
                                                        SpanStyle(
                                                            fontSize = BACKING_FONT_SIZE,
                                                            fontStyle = FontStyle.Italic,
                                                            color = effectiveColor.copy(alpha = tail * 0.45f)
                                                        ),
                                                        match.range.first,
                                                        match.range.last + 1
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                Box(
                                    modifier = Modifier.fillMaxWidth(),
                                    contentAlignment = boxAlignment,
                                ) {
                                    // 1. Dim background unlit layer
                                    Text(
                                        text = styledUnlitAnnotatedText,
                                        style = lyricStyle,
                                        color = effectiveColor.copy(alpha = tail),
                                        textAlign = agentTextAlign,
                                        onTextLayout = { layout = it },
                                        modifier = riseAgainst(room),
                                    )

                                    // 2. Blooming layer on held notes
                                    if (glow > 0.01f) {
                                        Text(
                                            text = styledAnnotatedText,
                                            style = lyricStyle,
                                            color = effectiveColor,
                                            textAlign = agentTextAlign,
                                            modifier = Modifier
                                                .graphicsLayer { alpha = glow }
                                                .blur(GLOW_RADIUS, BlurredEdgeTreatment.Unbounded)
                                                .then(room)
                                                .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                                                .drawWithContent {
                                                    val measured = layout ?: return@drawWithContent
                                                    glowGrown(
                                                        layout = measured,
                                                        line = lyricLine,
                                                        positionMs = drawnAt(),
                                                        inset = GLOW_ROOM.toPx(),
                                                        peak = WORD_RISE.toPx(),
                                                        growth = growth,
                                                    )
                                                },
                                        )
                                    }

                                    // 3. Lit layer with progressive sweep
                                    Text(
                                        text = styledAnnotatedText,
                                        style = lyricStyle,
                                        color = effectiveColor,
                                        textAlign = agentTextAlign,
                                        modifier = riseAgainst(
                                            Modifier
                                                .graphicsLayer {
                                                    compositingStrategy = if (isActive) {
                                                        CompositingStrategy.Offscreen
                                                    } else {
                                                        CompositingStrategy.Auto
                                                    }
                                                }
                                                .then(room)
                                                .then(sweep)
                                        ),
                                    )
                                }
                            } else {
                                // ── Non-word-synced line (Apple Music whole sentence highlight) ──────
                                val sentenceAlpha by animateFloatAsState(
                                    targetValue = if (!isSynced || isActive) 1f else UNSUNG_ALPHA,
                                    animationSpec = tween(durationMillis = 300, easing = FastOutSlowInEasing),
                                    label = "sentenceAlpha"
                                )

                                val isPureBacking = item.isBackground || (mainText.trim().startsWith("(") && mainText.trim().endsWith(")"))

                                val lyricTextDirection = remember(mainText) {
                                    resolveLyricTextDirection(mainText)
                                }
                                val isRtlMain = remember(mainText) { mainText.containsRtlScript() }
                                val isComplexMain = remember(mainText) { mainText.containsComplexIndicOrSeaScript() }
                                val isComplexOrRtlMain = isRtlMain || isComplexMain

                                val mainLineHeight = when {
                                    isPureBacking -> when {
                                        isRtlMain -> BACKING_RTL_LINE_HEIGHT
                                        isComplexMain -> BACKING_COMPLEX_LINE_HEIGHT
                                        else -> BACKING_LINE_HEIGHT
                                    }
                                    isSynced -> when {
                                        isRtlMain -> SYNCED_RTL_LINE_HEIGHT
                                        isComplexMain -> SYNCED_COMPLEX_LINE_HEIGHT
                                        else -> SYNCED_LINE_HEIGHT
                                    }
                                    else -> when {
                                        isRtlMain -> UNSYNCED_RTL_LINE_HEIGHT
                                        isComplexMain -> UNSYNCED_COMPLEX_LINE_HEIGHT
                                        else -> UNSYNCED_LINE_HEIGHT
                                    }
                                }

                                val lyricStyle = MaterialTheme.typography.headlineLarge.copy(
                                    fontSize = if (isPureBacking) BACKING_FONT_SIZE else if (isSynced) SYNCED_FONT_SIZE else UNSYNCED_FONT_SIZE,
                                    lineHeight = mainLineHeight,
                                    letterSpacing = if (isComplexOrRtlMain) TextUnit.Unspecified else MaterialTheme.typography.headlineLarge.letterSpacing,
                                    fontStyle = if (isPureBacking) FontStyle.Italic else FontStyle.Normal,
                                    // Cap at Bold (700) to avoid heavy ExtraBold strokes and synthetic Skia faux-bold
                                    fontWeight = if (lyricsBold) FontWeight.Bold else FontWeight.Normal,
                                    textAlign = agentTextAlign,
                                    textDirection = lyricTextDirection,
                                    platformStyle = if (isComplexOrRtlMain) PlatformTextStyle(includeFontPadding = true) else null,
                                    shadow = if (sentenceAlpha > UNSUNG_ALPHA) {
                                        val factor = (sentenceAlpha - UNSUNG_ALPHA) / (1f - UNSUNG_ALPHA)
                                        Shadow(
                                            color = lineTextColor.copy(alpha = 0.5f * factor),
                                            offset = Offset.Zero,
                                            blurRadius = (10f * factor).coerceAtLeast(0.1f)
                                        )
                                    } else null
                                )

                                val styledAnnotatedMainText = remember(mainText, isPureBacking, lineTextColor, sentenceAlpha, isActive) {
                                    if (isPureBacking) {
                                        AnnotatedString(mainText)
                                    } else {
                                        val parenRegex = Regex("\\([^)]+\\)")
                                        if (!parenRegex.containsMatchIn(mainText)) {
                                            AnnotatedString(mainText)
                                        } else {
                                            val adLibAlpha = if (isActive) sentenceAlpha * BACKING_ALPHA else sentenceAlpha * 0.45f
                                            buildAnnotatedString {
                                                append(mainText)
                                                parenRegex.findAll(mainText).forEach { match ->
                                                    addStyle(
                                                        SpanStyle(
                                                            fontSize = BACKING_FONT_SIZE,
                                                            fontStyle = FontStyle.Italic,
                                                            color = lineTextColor.copy(alpha = adLibAlpha)
                                                        ),
                                                        match.range.first,
                                                        match.range.last + 1
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                Text(
                                    text = styledAnnotatedMainText,
                                    style = lyricStyle,
                                    color = lineTextColor.copy(alpha = sentenceAlpha),
                                    textAlign = agentTextAlign,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(GLOW_ROOM)
                                )
                            }

                            // ── Sub-lyrics (Romanized / Translated) tucked into glow room ─────────
                            subText?.let { sub ->
                                val isRtlSub = remember(sub) { sub.containsRtlScript() }
                                val isComplexSub = remember(sub) { sub.containsComplexIndicOrSeaScript() }
                                val isComplexOrRtlSub = isRtlSub || isComplexSub
                                Text(
                                    text = sub,
                                    style = MaterialTheme.typography.bodyLarge.copy(
                                        fontSize = SUB_LYRIC_FONT_SIZE,
                                        lineHeight = when {
                                            isRtlSub -> SUB_LYRIC_RTL_LINE_HEIGHT
                                            isComplexSub -> SUB_LYRIC_COMPLEX_LINE_HEIGHT
                                            else -> SUB_LYRIC_LINE_HEIGHT
                                        },
                                        letterSpacing = if (isComplexOrRtlSub) TextUnit.Unspecified else MaterialTheme.typography.bodyLarge.letterSpacing,
                                        fontWeight = if (lyricsBold) FontWeight.SemiBold else FontWeight.Normal,
                                        textAlign = agentTextAlign,
                                        textDirection = resolveLyricTextDirection(sub),
                                        platformStyle = if (isComplexOrRtlSub) PlatformTextStyle(includeFontPadding = true) else null,
                                    ),
                                    color = lineTextColor.copy(alpha = SUB_LYRIC_ALPHA),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = GLOW_ROOM)
                                        .offset(y = -SUB_LYRIC_TUCK)
                                )
                            }

                            if (hasActiveTranslations) {
                                val translatedText by item.translatedTextFlow.collectAsState()
                                translatedText?.let { translated ->
                                    val isRtlTranslated = remember(translated) { translated.containsRtlScript() }
                                    val isComplexTranslated = remember(translated) { translated.containsComplexIndicOrSeaScript() }
                                    val isComplexOrRtlTranslated = isRtlTranslated || isComplexTranslated
                                    Text(
                                        text = translated,
                                        style = MaterialTheme.typography.bodyLarge.copy(
                                            fontSize = SUB_LYRIC_FONT_SIZE,
                                            lineHeight = when {
                                                isRtlTranslated -> SUB_LYRIC_RTL_LINE_HEIGHT
                                                isComplexTranslated -> SUB_LYRIC_COMPLEX_LINE_HEIGHT
                                                else -> SUB_LYRIC_LINE_HEIGHT
                                            },
                                            letterSpacing = if (isComplexOrRtlTranslated) TextUnit.Unspecified else MaterialTheme.typography.bodyLarge.letterSpacing,
                                            fontWeight = if (lyricsBold) FontWeight.SemiBold else FontWeight.Normal,
                                            textAlign = agentTextAlign,
                                            textDirection = resolveLyricTextDirection(translated),
                                            platformStyle = if (isComplexOrRtlTranslated) PlatformTextStyle(includeFontPadding = true) else null,
                                        ),
                                        color = lineTextColor.copy(alpha = SUB_LYRIC_ALPHA),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = GLOW_ROOM)
                                            .offset(y = -SUB_LYRIC_TUCK)
                                    )
                                }
                            }
                        }
                    }
                    return@itemsIndexed
                    }
                }
            }
        }
        // Action buttons are now in the bottom bar
        // Removed the more button from bottom - it's now in the top header
    }
    }

    val actionBottomPadding by animateDpAsState(
        targetValue = 16.dp + extraBottomPadding,
        animationSpec = tween(durationMillis = 280, easing = FastOutSlowInEasing),
        label = "lyricsActionsBottomPadding"
    )

    Box(
        modifier = Modifier
            .align(Alignment.BottomCenter)
            .padding(bottom = actionBottomPadding)
            .zIndex(2f)
    ) {
        AnimatedVisibility(
            visible = !isAutoScrollEnabled && isSynced && !isSelectionModeActive,
            enter = slideInVertically { it } + fadeIn(),
            exit = slideOutVertically { it } + fadeOut()
        ) {
            FilledTonalButton(onClick = {
                if (lyricsAnimationStyle == LyricsAnimationStyle.METRO_LYRICS) {
                    scrollTargetIndex = currentLineIndex
                }
                isAutoScrollEnabled = true
            }) {
                Icon(
                    painter = painterResource(id = R.drawable.sync),
                    contentDescription = stringResource(R.string.auto_scroll),
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(text = stringResource(R.string.auto_scroll))
            }
        }

        AnimatedVisibility(
            visible = isSelectionModeActive,
            enter = slideInVertically { it } + fadeIn(),
            exit = slideOutVertically { it } + fadeOut()
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilledTonalButton(
                    onClick = {
                        isSelectionModeActive = false
                        selectedIndices.clear()
                    }
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.close),
                        contentDescription = stringResource(R.string.cancel),
                        modifier = Modifier.size(20.dp)
                    )
                }
                FilledTonalButton(
                    onClick = {
                        if (selectedIndices.isNotEmpty()) {
                            val sortedIndices = selectedIndices.sorted()
                            val shareSourceLines = if (lyricsAnimationStyle == LyricsAnimationStyle.VIVIMUSIC_1 && isSynced) {
                                lines.filterNot { it === LyricsEntry.HEAD_LYRICS_ENTRY }.withInstrumentalGaps()
                            } else {
                                lines
                            }
                            val selectedLyricsText = sortedIndices
                                .mapNotNull { shareSourceLines.getOrNull(it)?.text?.takeIf { text -> text.isNotBlank() } }
                                .joinToString("\n")

                            if (selectedLyricsText.isNotBlank()) {
                                shareDialogData = Triple(
                                    selectedLyricsText,
                                    mediaMetadata?.title ?: "",
                                    mediaMetadata?.artists?.joinToString { it.name } ?: ""
                                )
                                showShareDialog = true
                            }
                            isSelectionModeActive = false
                            selectedIndices.clear()
                        }
                    },
                    enabled = selectedIndices.isNotEmpty()
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.share),
                        contentDescription = stringResource(R.string.share_selected),
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(text = stringResource(R.string.share))
                }
            }
        }
    }

    if (showProgressDialog) {
        BasicAlertDialog(onDismissRequest = { /* Don't dismiss */ }) {
            Card( // Use Card for better styling
                shape = MaterialTheme.shapes.medium,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
            ) {
                Box(modifier = Modifier.padding(32.dp)) {
                    Text(
                        text = stringResource(R.string.generating_image) + "\n" + stringResource(R.string.please_wait),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }

    if (showShareDialog && shareDialogData != null) {
        val (lyricsText, songTitle, artists) = shareDialogData!! // Renamed 'lyrics' to 'lyricsText' for clarity
        BasicAlertDialog(onDismissRequest = { showShareDialog = false }) {
            Card(
                shape = MaterialTheme.shapes.medium,
                elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                ),
                modifier = Modifier
                    .padding(16.dp)
                    .fillMaxWidth(0.85f)
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Text(
                        text = stringResource(R.string.share_lyrics),
                        fontWeight = FontWeight.Bold,
                        fontSize = 20.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    // Share as Text Row
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                val shareIntent = Intent().apply {
                                    action = Intent.ACTION_SEND
                                    type = "text/plain"
                                    val songLink =
                                        "https://music.youtube.com/watch?v=${mediaMetadata?.id}"
                                    // Use the potentially multi-line lyricsText here
                                    putExtra(
                                        Intent.EXTRA_TEXT,
                                        "\"$lyricsText\"\n\n$songTitle - $artists\n$songLink"
                                    )
                                }
                                context.startActivity(
                                    Intent.createChooser(
                                        shareIntent,
                                        context.getString(R.string.share_lyrics)
                                    )
                                )
                                showShareDialog = false
                            }
                            .padding(vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.share), // Use new share icon
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = stringResource(R.string.share_as_text),
                            fontSize = 16.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    // Share as Image Row
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                // Pass the potentially multi-line lyrics to the color picker
                                shareDialogData = Triple(lyricsText, songTitle, artists)
                                showColorPickerDialog = true
                                showShareDialog = false
                            }
                            .padding(vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.share), // Use new share icon
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = stringResource(R.string.share_as_image),
                            fontSize = 16.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    // Cancel Button Row
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp, bottom = 4.dp),
                        horizontalArrangement = Arrangement.End,
                    ) {
                        Text(
                            text = stringResource(R.string.cancel),
                            fontSize = 16.sp,
                            color = MaterialTheme.colorScheme.error,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier
                                .clickable { showShareDialog = false }
                                .padding(vertical = 8.dp, horizontal = 12.dp)
                        )
                    }
                }
            }
        }
    }

    if (showColorPickerDialog && shareDialogData != null) {
        val (lyricsText, songTitle, artists) = shareDialogData!!
        val coverUrl = mediaMetadata?.thumbnailUrl
        val paletteColors = remember { mutableStateListOf<Color>() }
        
        var previewBackgroundStyle by remember { mutableStateOf(LyricsBackgroundStyle.SOLID) }

        val previewCardWidth = configuration.containerDpSize.width * 0.90f
        val previewPadding = 20.dp * 2
        val previewBoxPadding = 28.dp * 2
        val previewAvailableWidth = previewCardWidth - previewPadding - previewBoxPadding
        val previewBoxHeight = 340.dp
        val headerFooterEstimate = (48.dp + 14.dp + 16.dp + 20.dp + 8.dp + 28.dp * 2)
        val previewAvailableHeight = previewBoxHeight - headerFooterEstimate

        val lyricsTextAlign = when (lyricsTextPosition) {
            LyricsPosition.LEFT -> TextAlign.Left
            LyricsPosition.CENTER -> TextAlign.Center
            LyricsPosition.RIGHT -> TextAlign.Right
        }

        val textStyleForMeasurement = TextStyle(
            color = previewTextColor,
            fontWeight = FontWeight.Bold,
            textAlign = lyricsTextAlign
        )
        val textMeasurer = rememberTextMeasurer()

        rememberAdjustedFontSize(
            text = lyricsText,
            maxWidth = previewAvailableWidth,
            maxHeight = previewAvailableHeight,
            density = density,
            initialFontSize = 50.sp,
            minFontSize = 22.sp,
            style = textStyleForMeasurement,
            textMeasurer = textMeasurer
        )

        LaunchedEffect(coverUrl) {
            if (coverUrl != null) {
                withContext(Dispatchers.IO) {
                    try {
                        val loader = ImageLoader(context)
                        val req = ImageRequest.Builder(context).data(coverUrl).allowHardware(false).build()
                        val result = loader.execute(req)
                        val bmp = result.image?.toBitmap()
                        if (bmp != null) {
                            val palette = Palette.from(bmp).generate()
                            val swatches = palette.swatches.sortedByDescending { it.population }
                            val colors = swatches.map { Color(it.rgb) }
                                .filter { color ->
                                    val hsv = FloatArray(3)
                                    android.graphics.Color.colorToHSV(color.toArgb(), hsv)
                                    hsv[1] > 0.2f
                                }
                            paletteColors.clear()
                            paletteColors.addAll(colors.take(5))
                        }
                    } catch (_: Exception) {}
                }
            }
        }

        BasicAlertDialog(onDismissRequest = { showColorPickerDialog = false }) {
            Card(
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .verticalScroll(rememberScrollState())
                        .padding(20.dp)
                ) {
                    Text(
                        text = stringResource(id = R.string.customize_colors),
                        style = MaterialTheme.typography.headlineSmall,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Text(text = stringResource(id = R.string.player_background_style), style = MaterialTheme.typography.titleMedium)
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(vertical = 8.dp)
                    ) {
                        LyricsBackgroundStyle.entries.forEach { style ->
                            val label = when(style) {
                                LyricsBackgroundStyle.SOLID -> stringResource(R.string.player_background_solid)
                                LyricsBackgroundStyle.BLUR -> stringResource(R.string.player_background_blur)
                                LyricsBackgroundStyle.GRADIENT -> stringResource(R.string.gradient)
                            }
                            val selected = previewBackgroundStyle == style
                            
                            androidx.compose.material3.FilterChip(
                                selected = selected,
                                onClick = { previewBackgroundStyle = style },
                                label = { Text(label) }
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(1f)
                            .padding(8.dp)
                            .clip(RoundedCornerShape(12.dp))
                    ) {
                        LyricsImageCard(
                            lyricText = lyricsText,
                            mediaMetadata = mediaMetadata ?: return@Box,
                            backgroundColor = previewBackgroundColor,
                            backgroundStyle = previewBackgroundStyle,
                            textColor = previewTextColor,
                                secondaryTextColor = previewSecondaryTextColor,
                                textAlign = lyricsTextAlign
                        )
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    Text(text = stringResource(id = R.string.background_color), style = MaterialTheme.typography.titleMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(vertical = 8.dp)) {
                        (paletteColors + listOf(Color(0xFF242424), Color(0xFF121212), Color.White, Color.Black, Color(0xFFF5F5F5))).distinct().take(8).forEach { color ->
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .background(color, shape = RoundedCornerShape(8.dp))
                                    .clickable { previewBackgroundColor = color }
                                    .border(
                                        2.dp,
                                        if (previewBackgroundColor == color) MaterialTheme.colorScheme.primary else Color.Transparent,
                                        RoundedCornerShape(8.dp)
                                    )
                            )
                        }
                    }

                    Text(text = stringResource(id = R.string.text_color), style = MaterialTheme.typography.titleMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(vertical = 8.dp)) {
                        (paletteColors + listOf(Color.White, Color.Black, Color(0xFF1DB954))).distinct().take(8).forEach { color ->
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .background(color, shape = RoundedCornerShape(8.dp))
                                    .clickable { previewTextColor = color }
                                    .border(
                                        2.dp,
                                        if (previewTextColor == color) MaterialTheme.colorScheme.primary else Color.Transparent,
                                        RoundedCornerShape(8.dp)
                                    )
                            )
                        }
                    }

                    Text(text = stringResource(id = R.string.secondary_text_color), style = MaterialTheme.typography.titleMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(vertical = 8.dp)) {
                        (paletteColors.map { it.copy(alpha = 0.7f) } + listOf(Color.White.copy(alpha = 0.7f), Color.Black.copy(alpha = 0.7f), Color(0xFF1DB954))).distinct().take(8).forEach { color ->
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .background(color, shape = RoundedCornerShape(8.dp))
                                    .clickable { previewSecondaryTextColor = color }
                                    .border(
                                        2.dp,
                                        if (previewSecondaryTextColor == color) MaterialTheme.colorScheme.primary else Color.Transparent,
                                        RoundedCornerShape(8.dp)
                                    )
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Button(
                        onClick = {
                            showColorPickerDialog = false
                            showProgressDialog = true
                            scope.launch {
                                try {
                                    val screenWidth = configuration.containerSize.width
                                    val screenHeight = configuration.containerSize.height

                                    val image = ComposeToImage.createLyricsImage(
                                        context = context,
                                        coverArtUrl = coverUrl,
                                        songTitle = songTitle,
                                        artistName = artists,
                                        lyrics = lyricsText,
                                        width = (screenWidth * density.density).toInt(),
                                        height = (screenHeight * density.density).toInt(),
                                        backgroundColor = previewBackgroundColor.toArgb(),
                                        backgroundStyle = previewBackgroundStyle,
                                        textColor = previewTextColor.toArgb(),
                                        secondaryTextColor = previewSecondaryTextColor.toArgb(),
                                        lyricsAlignment = when (lyricsTextPosition) {
                                            LyricsPosition.LEFT -> Layout.Alignment.ALIGN_NORMAL
                                            LyricsPosition.CENTER -> Layout.Alignment.ALIGN_CENTER
                                            LyricsPosition.RIGHT -> Layout.Alignment.ALIGN_OPPOSITE
                                        }
                                    )
                                    val timestamp = System.currentTimeMillis()
                                    val filename = "lyrics_$timestamp"
                                    val uri = ComposeToImage.saveBitmapAsFile(context, image, filename)
                                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                        type = "image/png"
                                        putExtra(Intent.EXTRA_STREAM, uri)
                                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                    }
                                    context.startActivity(Intent.createChooser(shareIntent, context.getString(R.string.share_lyrics)))
                                } catch (e: Exception) {
                                    Toast.makeText(context, context.getString(R.string.failed_to_create_image, e.message), Toast.LENGTH_SHORT).show()
                                } finally {
                                    showProgressDialog = false
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(stringResource(id = R.string.share))
                    }
                }
            }
        }
        } //else block
    }
}

// Professional page animation constants inspired by vivimusic design - slower for smoothness
private const val vivimusic_AUTO_SCROLL_DURATION = 1500L // Much slower auto-scroll for smooth transitions
private const val vivimusic_INITIAL_SCROLL_DURATION = 1000L // Slower initial positioning
private const val vivimusic_SEEK_DURATION = 800L // Slower user interaction
private const val vivimusic_FAST_SEEK_DURATION = 600L // Less aggressive seeking

// Lyrics constants
val LyricsPreviewTime = 2.seconds

sealed class LyricsListItem {
    data class Line(val index: Int, val entry: LyricsEntry) : LyricsListItem()
    data class Indicator(
        val afterLineIndex: Int,
        val gapMs: Long,
        val gapStartMs: Long,
        val gapEndMs: Long,
        val nextAgent: String?
    ) : LyricsListItem()
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun IntervalIndicator(
    gapStartMs: Long,
    gapEndMs: Long,
    currentPositionMs: Long,
    visible: Boolean,
    color: Color,
    modifier: Modifier = Modifier
) {
    val alpha = remember { androidx.compose.animation.core.Animatable(0f) }
    val rowHeightPx = remember { androidx.compose.animation.core.Animatable(0f) }

    LaunchedEffect(visible) {
        if (visible) {
            rowHeightPx.animateTo(1f, tween(200))
            alpha.animateTo(1f, tween(200))
        } else {
            alpha.animateTo(0f, tween(200))
            rowHeightPx.animateTo(0f, tween(200))
        }
    }

    val targetHeightDp = 72.dp

    val progress = if (gapEndMs > gapStartMs) {
        ((currentPositionMs - gapStartMs).toFloat() / (gapEndMs - gapStartMs).toFloat()).coerceIn(0f, 1f)
    } else 0f

    val animatedProgress by animateFloatAsState(
        targetValue = progress,
        animationSpec = tween(durationMillis = 100, easing = LinearEasing),
        label = "intervalProgress"
    )

    Box(
        modifier = modifier
            .height(targetHeightDp * rowHeightPx.value)
            .padding(top = 16.dp * rowHeightPx.value)
            .graphicsLayer {
                this.alpha = alpha.value
                this.clip = true
            },
        contentAlignment = Alignment.Center
    ) {
        CircularWavyProgressIndicator(
            progress = { animatedProgress },
            modifier = Modifier
                .size(36.dp)
                .alpha(alpha.value),
            color = color,
            trackColor = color.copy(alpha = 0.2f),
        )
    }
}

// ── Lyrics Animation Metrics & Easing ───────────────────────────────────────────
private val LYRIC_EASING = CubicBezierEasing(0.41f, 0f, 0.12f, 0.99f)
private const val LYRIC_SETTLE_MS = 400
private const val INACTIVE_SCALE = 0.98f
private const val PRESSED_SCALE = 0.96f
private const val GLOW_ALPHA = 0.62f
private val GLOW_ROOM = 10.dp

private const val STAGGER_STEPS = 3
private const val STAGGER_FRACTION = 0.06f

private class ScrollRun(val id: Int, val delta: Float, val durationMs: Int) {
    val spanMs: Float get() = durationMs * (1f + STAGGER_FRACTION * STAGGER_STEPS)
}

private val LINE_FALLOFF_ALPHA_PHONE = floatArrayOf(1f, 0.74f, 0.6f, 0.48f, 0.4f, 0.34f)
private val LINE_FALLOFF_BLUR = arrayOf(0.dp, 1.dp, 1.dp, 1.7.dp, 2.4.dp)

private val SYNCED_FONT_SIZE = 34.sp
private val SYNCED_LINE_HEIGHT = 41.sp
private val SYNCED_COMPLEX_LINE_HEIGHT = 48.sp
private val SYNCED_RTL_LINE_HEIGHT = 51.sp
private val UNSYNCED_FONT_SIZE = 30.sp
private val UNSYNCED_LINE_HEIGHT = 38.sp
private val UNSYNCED_COMPLEX_LINE_HEIGHT = 43.sp
private val UNSYNCED_RTL_LINE_HEIGHT = 45.sp

private val BACKING_FONT_SIZE = 23.sp
private val BACKING_LINE_HEIGHT = 29.sp
private val BACKING_COMPLEX_LINE_HEIGHT = 33.sp
private val BACKING_RTL_LINE_HEIGHT = 35.sp
private const val BACKING_ALPHA = 0.72f

private val SUB_LYRIC_FONT_SIZE = 20.sp
private val SUB_LYRIC_LINE_HEIGHT = 25.sp
private val SUB_LYRIC_COMPLEX_LINE_HEIGHT = 28.sp
private val SUB_LYRIC_RTL_LINE_HEIGHT = 30.sp
private const val SUB_LYRIC_ALPHA = 0.85f
private val SUB_LYRIC_TUCK = 6.dp

private const val SCROLL_LEAD_MIN_MS = 350L
private const val SCROLL_LEAD_MAX_MS = 500L

private fun activeLyricRows(lines: List<LyricsEntry>, positionMs: Long): List<Int> {
    val rawLatest = lines.indexOfLast { it.time <= positionMs }
    if (rawLatest < 0) return emptyList()
    // Keep the current main line anchored while its backing vocals play so
    // line-synced main lyrics don't drop out of activeRows or lose focus.
    val latestMain = lines.indexOfLast { it.time <= positionMs && !it.isBackground }
        .takeIf { it >= 0 } ?: rawLatest
    // Scan only a small window behind the current line. Scanning from 0 is O(N²) per
    // frame and can mark multiple past lines active simultaneously (visible as the
    // wrong line being highlighted). Two lines of lookback covers duet backing vocals.
    val scanFrom = (latestMain - 2).coerceAtLeast(0)
    return (scanFrom..rawLatest).filter { index ->
        val line = lines[index]
        val endMs = if (!line.words.isNullOrEmpty()) {
            (line.words.last().endTime * 1000).toLong()
        } else {
            lines.getOrNull(index + 1)?.time ?: (line.time + 4000L)
        }
        index == latestMain || (!line.isInstrumental && line.time <= positionMs && positionMs < endMs)
    }
}

private fun focusRowFor(lines: List<LyricsEntry>, active: List<Int>): Int {
    val latest = active.lastOrNull() ?: return -1
    val latestTime = lines.getOrNull(latest)?.time ?: return latest
    // Prefer the main line over a simultaneous/trailing backing line so the
    // lead vocal stays anchored instead of being pushed toward the top bar.
    val sameTimeMain = active.firstOrNull {
        val entry = lines.getOrNull(it)
        entry != null && entry.time == latestTime && !entry.isBackground
    }
    if (sameTimeMain != null) return sameTimeMain
    val latestMain = active.lastOrNull { lines.getOrNull(it)?.isBackground == false }
    if (latestMain != null) return latestMain
    return active.firstOrNull { lines.getOrNull(it)?.time == latestTime } ?: latest
}

private fun scrollLead(lines: List<LyricsEntry>, positionMs: Long): Long {
    val current = lines.indexOfLast { it.time <= positionMs && !it.isBackground }
        .takeIf { it >= 0 } ?: lines.indexOfLast { it.time <= positionMs }
    if (current < 0) return SCROLL_LEAD_MIN_MS
    val next = (current + 1 until lines.size).firstOrNull { !lines[it].isBackground }?.let { lines[it] }
        ?: return SCROLL_LEAD_MIN_MS
    val currentEnd = if (!lines[current].words.isNullOrEmpty()) {
        (lines[current].words!!.last().endTime * 1000).toLong()
    } else {
        minOf(lines[current].time + 3000L, next.time)
    }
    val gap = next.time - currentEnd
    return gap.coerceIn(SCROLL_LEAD_MIN_MS, SCROLL_LEAD_MAX_MS)
}

// ── Lyrics Canvas Animation Helpers ───────────────────────────────────────────

private data class VisualWordSlice(
    val wordIndex: Int,
    val start: Int,
    val end: Int,
    val left: Float,
    val right: Float,
    val sliceLeft: Float,
    val sliceRight: Float,
    val isRtl: Boolean,
)

private fun TextLayoutResult.isLineRtl(visualLine: Int): Boolean {
    val textLen = layoutInput.text.length
    if (textLen == 0) return false
    val lineStart = getLineStart(visualLine).coerceIn(0, textLen - 1)
    return getParagraphDirection(lineStart) == ResolvedTextDirection.Rtl
}

private fun TextLayoutResult.isLineMixedBidi(visualLine: Int): Boolean {
    val text = layoutInput.text
    if (text.isEmpty()) return false
    val lineStart = getLineStart(visualLine)
    val lineEnd = getLineEnd(visualLine, visibleEnd = true).coerceAtMost(text.length)
    if (lineStart >= lineEnd) return false
    val paragraphDir = getParagraphDirection(lineStart.coerceIn(0, text.length - 1))
    for (i in lineStart until lineEnd) {
        if (text[i].isWhitespace()) continue
        if (getBidiRunDirection(i) != paragraphDir) return true
    }
    return false
}

private fun TextLayoutResult.charHorizontalBounds(
    charOffset: Int,
    visualLine: Int,
    inset: Float,
): Pair<Float, Float>? {
    val textLen = layoutInput.text.length
    if (charOffset !in 0 until textLen) return null
    val lineLeft = getLineLeft(visualLine)
    val lineRight = getLineRight(visualLine)
    val box = getBoundingBox(charOffset)
    val bLeft = minOf(box.left, box.right).coerceIn(lineLeft, lineRight)
    val bRight = maxOf(box.left, box.right).coerceIn(lineLeft, lineRight)
    if (bRight > bLeft + 0.25f) {
        return (bLeft + inset) to (bRight + inset)
    }
    val rawFrom = xOn(charOffset, visualLine, inset)
    val rawTo = xOn(charOffset + 1, visualLine, inset)
    val left = minOf(rawFrom, rawTo)
    val right = maxOf(rawFrom, rawTo)
    return if (right > left + 0.25f) left to right else null
}

private fun TextLayoutResult.spanVisualBounds(
    segStart: Int,
    segEnd: Int,
    visualLine: Int,
    inset: Float,
): Triple<Float, Float, Boolean>? {
    val textLen = layoutInput.text.length
    if (textLen == 0 || segStart >= segEnd) return null
    val lineLeft = getLineLeft(visualLine)
    val lineRight = getLineRight(visualLine)
    val lineRtl = isLineRtl(visualLine)
    val clampedEnd = segEnd.coerceAtMost(textLen)

    var minLeft = Float.POSITIVE_INFINITY
    var maxRight = Float.NEGATIVE_INFINITY
    var rtlVotes = 0
    var ltrVotes = 0

    for (c in segStart until clampedEnd) {
        if (getLineForOffset(c) != visualLine) continue
        val ch = layoutInput.text[c]
        if (!ch.isWhitespace()) {
            if (getBidiRunDirection(c) == ResolvedTextDirection.Rtl) rtlVotes++ else ltrVotes++
        }
        val box = getBoundingBox(c)
        val bLeft = minOf(box.left, box.right).coerceIn(lineLeft, lineRight)
        val bRight = maxOf(box.left, box.right).coerceIn(lineLeft, lineRight)
        if (bRight > bLeft) {
            if (bLeft < minLeft) minLeft = bLeft
            if (bRight > maxRight) maxRight = bRight
        }
    }

    val runIsRtl = when {
        rtlVotes > ltrVotes -> true
        ltrVotes > rtlVotes -> false
        else -> lineRtl
    }

    if (minLeft < maxRight) {
        return Triple(minLeft + inset, maxRight + inset, runIsRtl)
    }

    val from = xOn(segStart, visualLine, inset)
    val to = xOn(segEnd, visualLine, inset)
    val fallbackLeft = minOf(from, to)
    val fallbackRight = maxOf(from, to)
    if (fallbackRight > fallbackLeft) {
        return Triple(fallbackLeft, fallbackRight, runIsRtl)
    }

    val clusterBox = getBoundingBox(segStart.coerceIn(0, textLen - 1))
    val cLeft = minOf(clusterBox.left, clusterBox.right).coerceIn(lineLeft, lineRight)
    val cRight = maxOf(clusterBox.left, clusterBox.right).coerceIn(lineLeft, lineRight)
    return if (cRight > cLeft) Triple(cLeft + inset, cRight + inset, runIsRtl) else null
}

private fun TextLayoutResult.collectVisualLineWords(
    line: ViviLyricLine,
    visualLine: Int,
    inset: Float,
    outerLeft: Float,
    outerRight: Float,
    maxOverhangPad: Float,
): List<VisualWordSlice> {
    val lineStart = getLineStart(visualLine)
    val lineEnd = getLineEnd(visualLine, visibleEnd = true)
    if (lineStart >= lineEnd) return emptyList()
    val rtl = isLineRtl(visualLine)

    val raw = ArrayList<VisualWordSlice>(line.words.size)
    for (index in line.words.indices) {
        val span = line.wordSpans.getOrNull(index) ?: continue
        val start = maxOf(span.first, lineStart)
        val end = minOf(span.last + 1, lineEnd)
        if (start >= end) continue
        val bounds = spanVisualBounds(start, end, visualLine, inset) ?: continue
        raw.add(
            VisualWordSlice(
                wordIndex = index,
                start = start,
                end = end,
                left = bounds.first,
                right = bounds.second,
                sliceLeft = bounds.first,
                sliceRight = bounds.second,
                isRtl = bounds.third,
            )
        )
    }
    if (raw.isEmpty()) return emptyList()

    raw.sortBy { it.left }

    // Expand each word halfway into adjacent inter-word whitespace gaps (capped at maxOverhangPad)
    // so Devanagari matras and Arabic/Urdu cursive tails stay attached to their word during lift/sweep.
    val result = ArrayList<VisualWordSlice>(raw.size)
    for (i in raw.indices) {
        val cur = raw[i]
        val prev = raw.getOrNull(i - 1)
        val next = raw.getOrNull(i + 1)

        val atVisualLeftEdge = if (rtl) cur.end >= lineEnd else cur.start <= lineStart
        val atVisualRightEdge = if (rtl) cur.start <= lineStart else cur.end >= lineEnd

        val leftPad = if (prev != null) {
            val gap = (cur.left - prev.right).coerceAtLeast(0f)
            minOf(gap * 0.5f, maxOverhangPad)
        } else {
            0f
        }
        val rightPad = if (next != null) {
            val gap = (next.left - cur.right).coerceAtLeast(0f)
            minOf(gap * 0.5f, maxOverhangPad)
        } else {
            0f
        }

        val expandedLeft = if (prev == null && atVisualLeftEdge) outerLeft else (cur.left - leftPad).coerceAtLeast(outerLeft)
        val expandedRight = if (next == null && atVisualRightEdge) outerRight else (cur.right + rightPad).coerceAtMost(outerRight)
        result.add(
            cur.copy(
                sliceLeft = expandedLeft,
                sliceRight = expandedRight,
            )
        )
    }
    return result
}

private fun ContentDrawScope.glowGrown(
    layout: TextLayoutResult,
    line: ViviLyricLine,
    positionMs: Long,
    inset: Float,
    peak: Float,
    growth: CharGrowth,
) {
    if (!line.isGrowing(positionMs)) return
    val em = layout.layoutInput.style.fontSize.toPx()
    val length = layout.layoutInput.text.length
    for (word in line.growingWords) {
        if (positionMs < word.startMs || positionMs > word.restsAtMs) continue
        val span = line.wordSpans.getOrNull(word.index) ?: continue
        val fall = line.wordFall(word.index, positionMs)
        for (char in span.first..minOf(span.last, length - 1)) {
            word.sampleInto(char - span.first, positionMs, growth)
            if (growth.bloom <= 0.01f) continue
            val visualLine = layout.getLineForOffset(char)
            val (from, to) = layout.charHorizontalBounds(char, visualLine, inset) ?: continue
            val dx = growth.shift * em
            val dy = -growth.rise * peak * fall
            val rowTop = layout.getLineTop(visualLine) + inset
            val bottom = layout.getLineBottom(visualLine) + inset
            val overhang = (to - from) * (growth.scale - 1f) / 2f
            val halfVerticalExtra = (bottom - rowTop) * (growth.scale - 1f) / 2f
            val clipTop = if (visualLine == 0) 0f else (rowTop + dy - halfVerticalExtra)
            val clipBottom = if (visualLine == layout.lineCount - 1) size.height else (bottom + dy + halfVerticalExtra)
            clipRect(
                left = from - overhang + dx,
                top = clipTop,
                right = to + overhang + dx,
                bottom = clipBottom,
            ) {
                translate(left = dx, top = dy) {
                    scale(
                        growth.scale,
                        growth.scale,
                        Offset((from + to) / 2f, (rowTop + bottom) / 2f),
                    ) {
                        this@glowGrown.drawContent()
                    }
                }
                drawRect(
                    color = Color.White.copy(alpha = growth.bloom),
                    blendMode = BlendMode.DstIn,
                )
            }
        }
    }
}

private fun ContentDrawScope.riseWith(
    layout: TextLayoutResult,
    line: ViviLyricLine,
    positionMs: Long,
    inset: Float,
    peak: Float,
    growth: CharGrowth,
) {
    if (!line.isLifted(positionMs)) {
        drawContent()
        return
    }
    val em = layout.layoutInput.style.fontSize.toPx()
    val outerLeft = 0f
    val outerRight = size.width
    val maxOverhangPad = 6.dp.toPx()

    for (visualLine in 0 until layout.lineCount) {
        val lineStart = layout.getLineStart(visualLine)
        val lineEnd = layout.getLineEnd(visualLine, visibleEnd = true)
        if (lineStart >= lineEnd) continue
        val top = layout.getLineTop(visualLine) + inset
        val bottom = layout.getLineBottom(visualLine) + inset
        val baseClipTop = if (visualLine == 0) 0f else top
        val baseClipBottom = if (visualLine == layout.lineCount - 1) size.height else bottom

        val visualWords = layout.collectVisualLineWords(
            line = line,
            visualLine = visualLine,
            inset = inset,
            outerLeft = outerLeft,
            outerRight = outerRight,
            maxOverhangPad = maxOverhangPad,
        )

        var xCursor = outerLeft
        for (vw in visualWords) {
            val held = line.growingAt(vw.wordIndex)?.takeIf { positionMs in it.startMs..it.restsAtMs }
            val lift = line.wordLift(vw.wordIndex, positionMs)
            if (held == null && lift <= 0.01f) continue

            val sliceLeft = maxOf(xCursor, vw.sliceLeft)
            val sliceRight = vw.sliceRight
            if (sliceRight <= sliceLeft) continue

            if (sliceLeft > xCursor) {
                sliceRisen(xCursor, baseClipTop, sliceLeft, baseClipBottom, 0f)
            }

            if (held != null) {
                growEach(
                    layout = layout,
                    word = held,
                    line = line,
                    positionMs = positionMs,
                    visualLine = visualLine,
                    start = vw.start,
                    end = vw.end,
                    top = top,
                    bottom = bottom,
                    inset = inset,
                    peak = peak,
                    em = em,
                    growth = growth,
                )
            } else {
                val dy = -lift * peak
                val liftClipTop = if (visualLine == 0) 0f else (top + dy)
                val liftClipBottom = if (visualLine == layout.lineCount - 1) size.height else (bottom + dy)
                sliceRisen(sliceLeft, liftClipTop, sliceRight, liftClipBottom, dy)
            }
            xCursor = sliceRight
        }

        if (xCursor < outerRight) {
            sliceRisen(xCursor, baseClipTop, outerRight, baseClipBottom, 0f)
        }
    }
}

private fun ContentDrawScope.growEach(
    layout: TextLayoutResult,
    word: GrowingWord,
    line: ViviLyricLine,
    positionMs: Long,
    visualLine: Int,
    start: Int,
    end: Int,
    top: Float,
    bottom: Float,
    inset: Float,
    peak: Float,
    em: Float,
    growth: CharGrowth,
) {
    val fall = line.wordFall(word.index, positionMs)
    val first = line.wordSpans.getOrNull(word.index)?.first ?: 0
    val middle = (top + bottom) / 2f
    for (char in start until end) {
        word.sampleInto(char - first, positionMs, growth)
        val (from, to) = layout.charHorizontalBounds(char, visualLine, inset) ?: continue
        val dx = growth.shift * em
        val dy = -growth.rise * peak * fall
        val overhang = (to - from) * (growth.scale - 1f) / 2f
        val halfVerticalExtra = (bottom - top) * (growth.scale - 1f) / 2f
        val clipTop = if (visualLine == 0) 0f else (top + dy - halfVerticalExtra)
        val clipBottom = if (visualLine == layout.lineCount - 1) size.height else (bottom + dy + halfVerticalExtra)
        clipShiftedDown(
            left = from - overhang + dx,
            top = clipTop,
            right = to + overhang + dx,
            bottom = clipBottom,
            dy = dy,
        ) {
            translate(left = dx) {
                scale(growth.scale, growth.scale, Offset((from + to) / 2f, middle)) {
                    this@growEach.drawContent()
                }
            }
        }
    }
}

private fun TextLayoutResult.xOn(offset: Int, visualLine: Int, inset: Float): Float {
    val lineStart = getLineStart(visualLine)
    val lineEndVisible = getLineEnd(visualLine, visibleEnd = true)
    val lineLeft = getLineLeft(visualLine) + inset
    val lineRight = getLineRight(visualLine) + inset
    val rtl = isLineRtl(visualLine)

    return when {
        offset <= lineStart -> if (rtl) lineRight else lineLeft
        offset >= lineEndVisible -> if (rtl) lineLeft else lineRight
        else -> (getHorizontalPosition(offset, usePrimaryDirection = true) + inset)
            .coerceIn(lineLeft, lineRight)
    }
}

/**
 * Returns a monotonic horizontal X for [offset] on [visualLine], interpolating smoothly across
 * multi-code-unit grapheme clusters (e.g., Devanagari consonant + matra or Arabic letter + tashkeel)
 * where consecutive UTF-16 offsets otherwise report identical cursor X positions.
 */
private fun TextLayoutResult.clusterAwareX(offset: Int, visualLine: Int, inset: Float): Float {
    val lineStart = getLineStart(visualLine)
    val lineEndVisible = getLineEnd(visualLine, visibleEnd = true)
    if (offset <= lineStart || offset >= lineEndVisible) {
        return xOn(offset, visualLine, inset)
    }
    val xAt = xOn(offset, visualLine, inset)
    val xPrev = xOn(offset - 1, visualLine, inset)
    if (kotlin.math.abs(xAt - xPrev) > 0.25f) {
        return xAt
    }

    var clusterStart = offset - 1
    while (clusterStart > lineStart && kotlin.math.abs(xOn(clusterStart - 1, visualLine, inset) - xAt) <= 0.25f) {
        clusterStart--
    }
    var clusterEnd = offset + 1
    while (clusterEnd < lineEndVisible && kotlin.math.abs(xOn(clusterEnd, visualLine, inset) - xAt) <= 0.25f) {
        clusterEnd++
    }
    val xEnd = xOn(clusterEnd, visualLine, inset)
    val frac = (offset - clusterStart).toFloat() / (clusterEnd - clusterStart).coerceAtLeast(1)
    return xAt + (xEnd - xAt) * frac
}

private fun ContentDrawScope.sliceRisen(
    from: Float,
    top: Float,
    to: Float,
    bottom: Float,
    dy: Float,
) {
    if (to <= from || bottom <= top) return
    clipShiftedDown(left = from, top = top, right = to, bottom = bottom, dy = dy) {
        this@sliceRisen.drawContent()
    }
}

private fun DrawScope.clipShiftedDown(
    left: Float,
    top: Float,
    right: Float,
    bottom: Float,
    dy: Float,
    block: DrawScope.() -> Unit,
) {
    clipRect(left = left, top = top, right = right, bottom = bottom) {
        translate(top = dy) { block() }
    }
}

private fun horizontalAt(
    layout: TextLayoutResult,
    chars: Float,
    visualLine: Int,
    spans: List<IntRange>,
): Float {
    val lineStart = layout.getLineStart(visualLine)
    val lineEndVisible = layout.getLineEnd(visualLine, visibleEnd = true)
    val lineEndAll = layout.getLineEnd(visualLine, visibleEnd = false)
    val word = spans.firstOrNull { chars >= it.first && chars < it.last + 1 }
    if (word != null) {
        val segStart = maxOf(word.first, lineStart)
        val segEnd = minOf(word.last + 1, lineEndVisible)
        if (segStart < segEnd) {
            val from = layout.clusterAwareX(segStart, visualLine, 0f)
            val to = layout.clusterAwareX(segEnd, visualLine, 0f)
            val spanWidth = (segEnd - segStart).coerceAtLeast(1)
            val clampedChars = chars.coerceIn(segStart.toFloat(), segEnd.toFloat())
            return from + (to - from) * (clampedChars - segStart) / spanWidth
        }
    }
    val index = chars.toInt().coerceIn(lineStart, lineEndAll)
    val here = layout.clusterAwareX(index, visualLine, 0f)
    val rawNext = index + 1
    val textLen = layout.layoutInput.text.length
    val spills: Boolean = layout.getLineForOffset(rawNext.coerceIn(0, textLen)) != visualLine
    val next: Float = if (spills) {
        if (rawNext > lineEndVisible) {
            val rtl = layout.isLineRtl(visualLine)
            val farLeft = layout.getLineLeft(visualLine)
            val farRight = layout.getLineRight(visualLine)
            if (rtl) farLeft else farRight
        } else {
            layout.clusterAwareX(rawNext.coerceAtMost(lineEndVisible), visualLine, 0f)
        }
    } else {
        layout.clusterAwareX(rawNext, visualLine, 0f)
    }
    return here + (next - here) * (chars - index)
}

private fun ContentDrawScope.sweepTo(
    layout: TextLayoutResult,
    line: ViviLyricLine,
    positionMs: Long,
    revealedChars: Float,
    spans: List<IntRange>,
    feather: Boolean,
) {
    if (revealedChars <= 0f) return
    val textLen = layout.layoutInput.text.length
    if (revealedChars >= textLen) {
        drawContent()
        return
    }
    val overhangPad = GLOW_ROOM.toPx()
    val outerLeft = -overhangPad
    val outerRight = size.width + overhangPad
    val entryRampPx = 6.dp.toPx()
    val maxOverhangPad = 6.dp.toPx()

    for (visualLine in 0 until layout.lineCount) {
        val lineStart = layout.getLineStart(visualLine)
        val lineEndVisible = layout.getLineEnd(visualLine, visibleEnd = true)
        if (lineStart >= lineEndVisible) continue

        val clipTop = if (visualLine == 0) -overhangPad else layout.getLineTop(visualLine)
        val clipBottom = if (visualLine == layout.lineCount - 1) size.height + overhangPad else layout.getLineBottom(visualLine)

        if (layout.isLineMixedBidi(visualLine)) {
            if (revealedChars <= lineStart) return
            if (revealedChars >= lineEndVisible) {
                clipRect(left = outerLeft, top = clipTop, right = outerRight, bottom = clipBottom) {
                    this@sweepTo.drawContent()
                }
                continue
            }
            sweepMixedBidiLine(
                layout = layout,
                line = line,
                positionMs = positionMs,
                visualLine = visualLine,
                clipTop = clipTop,
                clipBottom = clipBottom,
                outerLeft = outerLeft,
                outerRight = outerRight,
                maxOverhangPad = maxOverhangPad,
                feather = feather,
            )
            continue
        }

        if (revealedChars <= lineStart) return

        val rtl = layout.isLineRtl(visualLine)
        val lineLeft = layout.getLineLeft(visualLine)
        val lineRight = layout.getLineRight(visualLine)

        val cut = revealedChars < lineEndVisible
        if (!cut) {
            clipRect(left = outerLeft, top = clipTop, right = outerRight, bottom = clipBottom) {
                this@sweepTo.drawContent()
            }
            continue
        }

        val charPos = horizontalAt(layout, revealedChars, visualLine, spans)
        val safeCharPos = charPos.coerceIn(lineLeft, lineRight)
        val distFromStart = if (rtl) lineRight - safeCharPos else safeCharPos - lineLeft

        val featherPx = if (feather) {
            minOf(WIPE_FEATHER.toPx(), distFromStart)
        } else {
            0f
        }
        val lead = if (rtl) {
            (safeCharPos - featherPx).coerceAtLeast(lineLeft)
        } else {
            (safeCharPos + featherPx).coerceAtMost(lineRight)
        }

        val (clipLeft, clipRight) = if (rtl) {
            val leftEdge = if (lead <= lineLeft + 0.5f) outerLeft else lead
            leftEdge to outerRight
        } else {
            val rightEdge = if (lead >= lineRight - 0.5f) outerRight else lead
            outerLeft to rightEdge
        }

        if (clipLeft >= clipRight) continue

        clipRect(
            left = clipLeft,
            top = clipTop,
            right = clipRight,
            bottom = clipBottom,
        ) {
            this@sweepTo.drawContent()
        }

        if (!feather) continue

        val entryAlpha = (distFromStart / entryRampPx).coerceIn(0f, 1f)
        clipRect(
            left = outerLeft,
            top = clipTop,
            right = outerRight,
            bottom = clipBottom,
        ) {
            if (featherPx >= 0.5f) {
                drawRect(
                    brush = Brush.horizontalGradient(
                        0f to Color.White.copy(alpha = entryAlpha),
                        1f to Color.Transparent,
                        startX = safeCharPos,
                        endX = if (rtl) safeCharPos - featherPx else safeCharPos + featherPx,
                    ),
                    topLeft = Offset(outerLeft, clipTop),
                    size = Size(outerRight - outerLeft, clipBottom - clipTop),
                    blendMode = BlendMode.DstIn,
                )
            } else {
                drawRect(
                    color = Color.White.copy(alpha = entryAlpha),
                    topLeft = Offset(outerLeft, clipTop),
                    size = Size(outerRight - outerLeft, clipBottom - clipTop),
                    blendMode = BlendMode.DstIn,
                )
            }
        }
    }
}

private fun ContentDrawScope.sweepMixedBidiLine(
    layout: TextLayoutResult,
    line: ViviLyricLine,
    positionMs: Long,
    visualLine: Int,
    clipTop: Float,
    clipBottom: Float,
    outerLeft: Float,
    outerRight: Float,
    maxOverhangPad: Float,
    feather: Boolean,
) {
    val visualWords = layout.collectVisualLineWords(
        line = line,
        visualLine = visualLine,
        inset = 0f,
        outerLeft = outerLeft,
        outerRight = outerRight,
        maxOverhangPad = maxOverhangPad,
    )
    if (visualWords.isEmpty()) return

    val maxFeatherPx = WIPE_FEATHER.toPx()
    val entryRampPx = 6.dp.toPx()

    for (vw in visualWords) {
        val word = line.words.getOrNull(vw.wordIndex) ?: continue
        val span = line.wordSpans.getOrNull(vw.wordIndex) ?: continue
        if (positionMs <= word.startMs) continue

        if (positionMs >= word.endMs) {
            clipRect(left = vw.sliceLeft, top = clipTop, right = vw.sliceRight, bottom = clipBottom) {
                this@sweepMixedBidiLine.drawContent()
            }
            continue
        }

        val totalChars = (span.last + 1 - span.first).coerceAtLeast(1).toFloat()
        val sungChars = (word.charsSungAt(positionMs) * totalChars / word.text.length.coerceAtLeast(1))
            .coerceIn(0f, totalChars)
        val segStartFrac = (vw.start - span.first) / totalChars
        val segEndFrac = (vw.end - span.first) / totalChars
        val localProgress = ((sungChars / totalChars - segStartFrac) / (segEndFrac - segStartFrac).coerceAtLeast(0.001f))
            .coerceIn(0f, 1f)
        if (localProgress <= 0f) continue

        if (localProgress >= 1f) {
            clipRect(left = vw.sliceLeft, top = clipTop, right = vw.sliceRight, bottom = clipBottom) {
                this@sweepMixedBidiLine.drawContent()
            }
            continue
        }

        val wordWidth = (vw.right - vw.left).coerceAtLeast(1f)
        val sweepPos = if (vw.isRtl) {
            vw.right - wordWidth * localProgress
        } else {
            vw.left + wordWidth * localProgress
        }
        val distFromStart = if (vw.isRtl) vw.right - sweepPos else sweepPos - vw.left
        val featherPx = if (feather) minOf(maxFeatherPx, wordWidth * 0.35f, distFromStart) else 0f
        val lead = if (vw.isRtl) {
            (sweepPos - featherPx).coerceAtLeast(vw.sliceLeft)
        } else {
            (sweepPos + featherPx).coerceAtMost(vw.sliceRight)
        }
        val drawLeft = if (vw.isRtl) lead else vw.sliceLeft
        val drawRight = if (vw.isRtl) vw.sliceRight else lead
        if (drawRight <= drawLeft) continue

        clipRect(left = drawLeft, top = clipTop, right = drawRight, bottom = clipBottom) {
            this@sweepMixedBidiLine.drawContent()
        }

        if (feather) {
            val entryAlpha = (distFromStart / entryRampPx).coerceIn(0f, 1f)
            clipRect(left = vw.sliceLeft, top = clipTop, right = vw.sliceRight, bottom = clipBottom) {
                if (featherPx >= 0.5f) {
                    drawRect(
                        brush = Brush.horizontalGradient(
                            0f to Color.White.copy(alpha = entryAlpha),
                            1f to Color.Transparent,
                            startX = sweepPos,
                            endX = if (vw.isRtl) sweepPos - featherPx else sweepPos + featherPx,
                        ),
                        topLeft = Offset(vw.sliceLeft, clipTop),
                        size = Size(vw.sliceRight - vw.sliceLeft, clipBottom - clipTop),
                        blendMode = BlendMode.DstIn,
                    )
                } else {
                    drawRect(
                        color = Color.White.copy(alpha = entryAlpha),
                        topLeft = Offset(vw.sliceLeft, clipTop),
                        size = Size(vw.sliceRight - vw.sliceLeft, clipBottom - clipTop),
                        blendMode = BlendMode.DstIn,
                    )
                }
            }
        }
    }
}
