/**
 * vivimusic Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.music.vivi.lyrics

import android.content.Context
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import com.music.vivi.api.DeepLService
import com.music.vivi.api.MistralService
import com.music.vivi.api.OpenRouterService
import com.music.vivi.api.OpenRouterStreamingService
import com.music.vivi.constants.AiTranscriptionActiveSongIdKey
import com.music.vivi.constants.AiTranscriptionPersistentKey
import com.music.vivi.constants.AiTranslationActiveSongIdKey
import com.music.vivi.constants.AiTranslationPersistentKey
import com.music.vivi.constants.EnableAiTranscriptionKey
import com.music.vivi.constants.EnableAiTranslationKey
import com.music.vivi.constants.LanguageCodeToName
import java.io.File
import com.music.vivi.db.MusicDatabase
import com.music.vivi.db.entities.LyricsEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import timber.log.Timber
import java.util.Locale

object LyricsTranslationHelper {
    const val MODE_TRANSLATION = "Literal"
    const val MODE_TRANSCRIPTION = "Transcribed"
    private const val MODE_DUAL_V2 = "DualV2"

    private val _status = MutableStateFlow<TranslationStatus>(TranslationStatus.Idle)
    val status: StateFlow<TranslationStatus> = _status.asStateFlow()

    // Authoritative active flags for AI translation and AI transcription
    private val _hasActiveTranslations = MutableStateFlow(false)
    val hasActiveTranslations: StateFlow<Boolean> = _hasActiveTranslations.asStateFlow()

    private val _hasActiveTranscriptions = MutableStateFlow(false)
    val hasActiveTranscriptions: StateFlow<Boolean> = _hasActiveTranscriptions.asStateFlow()

    private val _clearTranslationsTrigger = MutableSharedFlow<Unit>(
        extraBufferCapacity = 1,
        onBufferOverflow = kotlinx.coroutines.channels.BufferOverflow.DROP_OLDEST,
    )
    val clearTranslationsTrigger: SharedFlow<Unit> = _clearTranslationsTrigger.asSharedFlow()

    private val _clearTranscriptionsTrigger = MutableSharedFlow<Unit>(
        extraBufferCapacity = 1,
        onBufferOverflow = kotlinx.coroutines.channels.BufferOverflow.DROP_OLDEST,
    )
    val clearTranscriptionsTrigger: SharedFlow<Unit> = _clearTranscriptionsTrigger.asSharedFlow()

    private val _translationSaved = MutableSharedFlow<Unit>(
        extraBufferCapacity = 1,
        onBufferOverflow = kotlinx.coroutines.channels.BufferOverflow.DROP_OLDEST,
    )
    val translationSaved: SharedFlow<Unit> = _translationSaved.asSharedFlow()

    private var translationJob: Job? = null
    private var transcriptionJob: Job? = null
    private var isCompositionActive = true

    private data class AiModePreferenceSpec(
        val mode: String,
        val enabledKey: Preferences.Key<Boolean>,
        val persistentKey: Preferences.Key<Boolean>,
        val activeSongIdKey: Preferences.Key<String>,
    )

    private val aiModeSpecs = listOf(
        AiModePreferenceSpec(
            mode = MODE_TRANSLATION,
            enabledKey = EnableAiTranslationKey,
            persistentKey = AiTranslationPersistentKey,
            activeSongIdKey = AiTranslationActiveSongIdKey,
        ),
        AiModePreferenceSpec(
            mode = MODE_TRANSCRIPTION,
            enabledKey = EnableAiTranscriptionKey,
            persistentKey = AiTranscriptionPersistentKey,
            activeSongIdKey = AiTranscriptionActiveSongIdKey,
        ),
    )

    private val aiCache = LyricsAiDiskCache()

    private fun getCacheKey(lyricsText: String, mode: String, language: String): String =
        aiCache.buildKey(lyricsText, mode, language)

    fun isModeActiveForSong(
        masterEnabled: Boolean,
        modeEnabled: Boolean,
        isPersistent: Boolean,
        activeSongId: String,
        currentSongId: String?,
    ): Boolean = LyricsAiPersistencePolicy.isModeActiveForSong(
        masterEnabled = masterEnabled,
        modeEnabled = modeEnabled,
        isPersistent = isPersistent,
        activeSongId = activeSongId,
        currentSongId = currentSongId,
    )

    /**
     * Atomically updates a mode toggle and records the originating [songId] so
     * non-persistent mode automatically turns off when playback moves to another song.
     */
    fun applyModeToggle(
        preferences: MutablePreferences,
        mode: String,
        enable: Boolean,
        songId: String?,
    ) {
        val spec = aiModeSpecs.firstOrNull { it.mode == mode } ?: return
        preferences[spec.enabledKey] = enable
        if (enable && !songId.isNullOrBlank()) {
            preferences[spec.activeSongIdKey] = songId
        } else {
            preferences.remove(spec.activeSongIdKey)
        }
    }

    /**
     * Synchronizes both AI mode preferences against [currentSongId]:
     * - If non-persistent and the track changed away from the song that enabled it, turns it off.
     * - If persistent and enabled, keeps the active song ID synced so disabling persistence
     *   in settings cleanly scopes the currently playing track until the next song transition.
     */
    fun syncActiveSongForModes(
        preferences: MutablePreferences,
        currentSongId: String?,
    ): Boolean {
        var modified = false
        for (spec in aiModeSpecs) {
            val isPersistent = preferences[spec.persistentKey] ?: true
            val modeEnabled = preferences[spec.enabledKey] ?: false
            val activeSongId = preferences[spec.activeSongIdKey].orEmpty()
            if (LyricsAiPersistencePolicy.shouldResetModeOnTransition(
                    isPersistent = isPersistent,
                    modeEnabled = modeEnabled,
                    activeSongId = activeSongId,
                    newSongId = currentSongId,
                )
            ) {
                preferences[spec.enabledKey] = false
                preferences.remove(spec.activeSongIdKey)
                modified = true
            } else if (isPersistent && modeEnabled && !currentSongId.isNullOrBlank() && activeSongId != currentSongId) {
                preferences[spec.activeSongIdKey] = currentSongId
                modified = true
            }
        }
        return modified
    }

    fun isAiConfigured(
        provider: String,
        openRouterApiKey: String,
        deeplApiKey: String,
        baseUrl: String,
        model: String,
    ): Boolean = when (provider) {
        "DeepL" -> deeplApiKey.isNotBlank()
        "Custom" -> baseUrl.isNotBlank() && (openRouterApiKey.isNotBlank() || model.isNotBlank())
        else -> openRouterApiKey.isNotBlank()
    }

    /**
     * Try to parse partial JSON array from streaming content.
     * Returns whatever complete lines we can extract so far.
     */
    private fun tryParsePartialTranslation(content: String, expectedCount: Int): List<String> {
        val startIdx = content.indexOf('[')
        if (startIdx == -1) return emptyList()

        val result = mutableListOf<String>()
        var pos = startIdx + 1
        var inString = false
        var escaping = false
        val currentString = StringBuilder()

        while (pos < content.length && result.size < expectedCount) {
            val char = content[pos]

            when {
                escaping -> {
                    currentString.append(char)
                    escaping = false
                }
                char == '\\' && inString -> {
                    currentString.append(char)
                    escaping = true
                }
                char == '"' -> {
                    if (inString) {
                        result.add(currentString.toString())
                        currentString.clear()
                        inString = false
                    } else {
                        inString = true
                    }
                }
                inString -> {
                    currentString.append(char)
                }
                char == ']' -> {
                    break
                }
            }
            pos++
        }

        return result
    }

    private data class StoredAiPayloads(
        val translation: List<String>? = null,
        val transcription: List<String>? = null,
    )

    private fun decodeStoredPayloads(entity: LyricsEntity?, targetLanguage: String): StoredAiPayloads {
        if (entity == null || entity.translatedLyrics.isBlank()) return StoredAiPayloads()
        if (entity.translationLanguage != targetLanguage) return StoredAiPayloads()

        return when (entity.translationMode) {
            MODE_DUAL_V2 -> {
                try {
                    val obj = JSONObject(entity.translatedLyrics)
                    val transArr = obj.optJSONArray("translation")
                    val trscrArr = obj.optJSONArray("transcription")
                    val translation = transArr?.let { arr ->
                        List(arr.length()) { i -> arr.optString(i) }
                    }?.takeIf { it.isNotEmpty() }
                    val transcription = trscrArr?.let { arr ->
                        List(arr.length()) { i -> arr.optString(i) }
                    }?.takeIf { it.isNotEmpty() }
                    StoredAiPayloads(translation = translation, transcription = transcription)
                } catch (_: Exception) {
                    StoredAiPayloads()
                }
            }
            MODE_TRANSCRIPTION -> {
                StoredAiPayloads(transcription = entity.translatedLyrics.lines())
            }
            MODE_TRANSLATION, "" -> {
                StoredAiPayloads(translation = entity.translatedLyrics.lines())
            }
            else -> StoredAiPayloads()
        }
    }

    private fun encodeStoredPayloads(
        entity: LyricsEntity,
        targetLanguage: String,
        payloads: StoredAiPayloads,
    ): LyricsEntity {
        val hasTrans = !payloads.translation.isNullOrEmpty()
        val hasTrscr = !payloads.transcription.isNullOrEmpty()
        return when {
            !hasTrans && !hasTrscr -> entity.copy(
                translatedLyrics = "",
                translationLanguage = "",
                translationMode = "",
            )
            hasTrans && !hasTrscr -> entity.copy(
                translatedLyrics = payloads.translation!!.joinToString("\n"),
                translationLanguage = targetLanguage,
                translationMode = MODE_TRANSLATION,
            )
            !hasTrans && hasTrscr -> entity.copy(
                translatedLyrics = payloads.transcription!!.joinToString("\n"),
                translationLanguage = targetLanguage,
                translationMode = MODE_TRANSCRIPTION,
            )
            else -> {
                val obj = JSONObject().apply {
                    put("translation", JSONArray(payloads.translation!!))
                    put("transcription", JSONArray(payloads.transcription!!))
                }
                entity.copy(
                    translatedLyrics = obj.toString(),
                    translationLanguage = targetLanguage,
                    translationMode = MODE_DUAL_V2,
                )
            }
        }
    }

    private fun applyLinesToEntries(
        lyrics: List<LyricsEntry>,
        lines: List<String>,
        mode: String,
    ) {
        val nonEmptyEntries = lyrics.mapIndexedNotNull { index, entry ->
            if (entry.text.isNotBlank()) index to entry else null
        }
        nonEmptyEntries.forEachIndexed { idx, (originalIndex, _) ->
            if (idx < lines.size) {
                val value = lines[idx]
                if (mode == MODE_TRANSCRIPTION) {
                    lyrics[originalIndex].transcribedTextFlow.value = value
                } else {
                    lyrics[originalIndex].translatedTextFlow.value = value
                }
            }
        }
    }

    private fun clearEntriesForMode(lyrics: List<LyricsEntry>, mode: String) {
        if (mode == MODE_TRANSCRIPTION) {
            lyrics.forEach { it.transcribedTextFlow.value = null }
        } else {
            lyrics.forEach { it.translatedTextFlow.value = null }
        }
    }

    fun triggerClearTranslationOnly() {
        translationJob?.cancel()
        translationJob = null
        _hasActiveTranslations.value = false
        _clearTranslationsTrigger.tryEmit(Unit)
    }

    fun triggerClearTranscriptionOnly() {
        transcriptionJob?.cancel()
        transcriptionJob = null
        _hasActiveTranscriptions.value = false
        _clearTranscriptionsTrigger.tryEmit(Unit)
    }

    /** Clears both AI translation and AI transcription state (e.g., when clearing lyrics cache). */
    fun triggerClearTranslations() {
        translationJob?.cancel()
        translationJob = null
        transcriptionJob?.cancel()
        transcriptionJob = null
        _hasActiveTranslations.value = false
        _hasActiveTranscriptions.value = false
        _clearTranslationsTrigger.tryEmit(Unit)
        _clearTranscriptionsTrigger.tryEmit(Unit)
    }

    fun clearModeFromEntity(
        lyricsEntity: LyricsEntity,
        mode: String,
        targetLanguage: String,
    ): LyricsEntity {
        val existing = decodeStoredPayloads(lyricsEntity, targetLanguage)
        val updated = if (mode == MODE_TRANSCRIPTION) {
            existing.copy(transcription = null)
        } else {
            existing.copy(translation = null)
        }
        return encodeStoredPayloads(lyricsEntity, targetLanguage, updated)
    }

    fun clearTranslations(lyricsEntity: LyricsEntity): LyricsEntity =
        lyricsEntity.copy(
            translatedLyrics = "",
            translationLanguage = "",
            translationMode = "",
        )

    fun resetStatus() {
        _status.value = TranslationStatus.Idle
    }

    suspend fun getCacheSizeBytes(cacheDir: File?): Long =
        aiCache.getCacheSizeBytes(cacheDir)

    suspend fun clearCache(cacheDir: File? = null) {
        aiCache.clear(cacheDir)
    }

    fun setCompositionActive(active: Boolean) {
        isCompositionActive = active
    }

    fun cancelTranslation() {
        isCompositionActive = false
        translationJob?.cancel()
        translationJob = null
        transcriptionJob?.cancel()
        transcriptionJob = null
    }

    fun cancelMode(mode: String) {
        if (mode == MODE_TRANSCRIPTION) {
            transcriptionJob?.cancel()
            transcriptionJob = null
            _hasActiveTranscriptions.value = false
        } else {
            translationJob?.cancel()
            translationJob = null
            _hasActiveTranslations.value = false
        }
    }

    private fun setModeActive(mode: String, active: Boolean) {
        if (mode == MODE_TRANSCRIPTION) _hasActiveTranscriptions.value = active
        else _hasActiveTranslations.value = active
    }

    /**
     * Attempts to load cached (memory or gzipped disk cache) or persisted DB AI lines for [mode]
     * without triggering network calls. Returns true if valid data was loaded and applied.
     */
    suspend fun loadModeFromCacheOrDatabase(
        lyrics: List<LyricsEntry>,
        lyricsEntity: LyricsEntity?,
        targetLanguage: String,
        mode: String,
        cacheDir: File? = null,
    ): Boolean {
        val nonEmptyEntries = lyrics.mapIndexedNotNull { index, entry ->
            if (entry.text.isNotBlank()) index to entry else null
        }
        if (nonEmptyEntries.isEmpty()) {
            clearEntriesForMode(lyrics, mode)
            setModeActive(mode, false)
            return false
        }

        val lyricsText = nonEmptyEntries.joinToString("\n") { it.second.text }
        val cacheKey = getCacheKey(lyricsText, mode, targetLanguage)

        val memCached = aiCache.getMemory(cacheKey)
        if (memCached != null && memCached.size >= nonEmptyEntries.size) {
            applyLinesToEntries(lyrics, memCached, mode)
            setModeActive(mode, true)
            return true
        }

        val stored = decodeStoredPayloads(lyricsEntity, targetLanguage)
        val storedLines = if (mode == MODE_TRANSCRIPTION) stored.transcription else stored.translation
        if (!storedLines.isNullOrEmpty()) {
            applyLinesToEntries(lyrics, storedLines, mode)
            aiCache.put(cacheDir, cacheKey, storedLines)
            setModeActive(mode, true)
            return true
        }

        val diskCached = aiCache.get(cacheDir, cacheKey)
        if (diskCached != null && diskCached.size >= nonEmptyEntries.size) {
            applyLinesToEntries(lyrics, diskCached, mode)
            setModeActive(mode, true)
            return true
        }

        clearEntriesForMode(lyrics, mode)
        setModeActive(mode, false)
        return false
    }

    fun translateLyrics(
        lyrics: List<LyricsEntry>,
        targetLanguage: String,
        apiKey: String,
        baseUrl: String,
        model: String,
        mode: String,
        scope: CoroutineScope,
        context: Context,
        provider: String = "OpenRouter",
        deeplApiKey: String = "",
        deeplFormality: String = "default",
        useStreaming: Boolean = true,
        songId: String = "",
        database: MusicDatabase? = null,
    ) {
        val isTranscription = mode == MODE_TRANSCRIPTION
        if (isTranscription) {
            transcriptionJob?.cancel()
        } else {
            translationJob?.cancel()
        }

        _status.value = TranslationStatus.Translating(isTranscription = isTranscription)
        clearEntriesForMode(lyrics, mode)

        val job = scope.launch(Dispatchers.IO) {
            try {
                if (!isAiConfigured(provider, apiKey, deeplApiKey, baseUrl, model)) {
                    _status.value = TranslationStatus.Error(context.getString(com.music.vivi.R.string.ai_error_api_key_required))
                    return@launch
                }

                if (lyrics.isEmpty()) {
                    _status.value = TranslationStatus.Error(context.getString(com.music.vivi.R.string.ai_error_no_lyrics))
                    return@launch
                }

                val nonEmptyEntries = lyrics.mapIndexedNotNull { index, entry ->
                    if (entry.text.isNotBlank()) index to entry else null
                }

                if (nonEmptyEntries.isEmpty()) {
                    _status.value = TranslationStatus.Error(context.getString(com.music.vivi.R.string.ai_error_lyrics_empty))
                    return@launch
                }

                val fullText = nonEmptyEntries.joinToString("\n") { it.second.text }

                // Check memory and gzipped disk cache first
                val cacheKey = getCacheKey(fullText, mode, targetLanguage)
                val cachedLines = aiCache.get(context.cacheDir, cacheKey)
                if (cachedLines != null && cachedLines.size >= nonEmptyEntries.size) {
                    applyLinesToEntries(lyrics, cachedLines, mode)
                    if (isTranscription) _hasActiveTranscriptions.value = true
                    else _hasActiveTranslations.value = true
                    _status.value = TranslationStatus.Success(isTranscription = isTranscription)

                    persistModeToDatabase(
                        songId = songId,
                        database = database,
                        targetLanguage = targetLanguage,
                        mode = mode,
                        lines = cachedLines,
                    )

                    delay(2500)
                    if (_status.value is TranslationStatus.Success && isCompositionActive) {
                        _status.value = TranslationStatus.Idle
                    }
                    return@launch
                }

                if (targetLanguage.isBlank()) {
                    _status.value = TranslationStatus.Error(context.getString(com.music.vivi.R.string.ai_error_language_required))
                    return@launch
                }

                val fullLanguageName = LanguageCodeToName[targetLanguage]
                    ?: try {
                        Locale.forLanguageTag(targetLanguage).displayLanguage.takeIf { it.isNotBlank() && it != targetLanguage }
                    } catch (_: Exception) {
                        null
                    }
                    ?: targetLanguage

                val result = if (provider == "DeepL") {
                    Timber.d("Using DeepL for translation")
                    DeepLService.translate(
                        text = fullText,
                        targetLanguage = targetLanguage,
                        apiKey = deeplApiKey,
                        formality = deeplFormality,
                    )
                } else if (provider == "Mistral") {
                    Timber.d("Using Mistral for $mode")
                    MistralService.translate(
                        text = fullText,
                        targetLanguage = fullLanguageName,
                        apiKey = apiKey,
                        model = model,
                        mode = mode,
                    )
                } else if (useStreaming && provider != "Custom") {
                    Timber.d("Using streaming for $mode with provider: $provider")
                    var outputLines: List<String>? = null
                    var hasError = false
                    var errorMessage = ""
                    val contentAccumulator = StringBuilder()

                    OpenRouterStreamingService.streamTranslation(
                        text = fullText,
                        targetLanguage = fullLanguageName,
                        apiKey = apiKey,
                        baseUrl = baseUrl,
                        model = model,
                        mode = mode,
                    ).collect { chunk ->
                        Timber.v("Received streaming chunk: $chunk")
                        when (chunk) {
                            is OpenRouterStreamingService.StreamChunk.Content -> {
                                contentAccumulator.append(chunk.text)

                                val partialContent = contentAccumulator.toString()
                                val partialResult = tryParsePartialTranslation(partialContent, nonEmptyEntries.size)
                                if (partialResult.isNotEmpty()) {
                                    partialResult.forEachIndexed { idx, line ->
                                        if (idx < nonEmptyEntries.size && line.isNotBlank()) {
                                            val originalIndex = nonEmptyEntries[idx].first
                                            if (isTranscription) {
                                                lyrics[originalIndex].transcribedTextFlow.value = line
                                            } else {
                                                lyrics[originalIndex].translatedTextFlow.value = line
                                            }
                                        }
                                    }
                                    if (isTranscription) _hasActiveTranscriptions.value = true
                                    else _hasActiveTranslations.value = true
                                    _status.value = TranslationStatus.Translating(isTranscription = isTranscription)
                                }
                            }
                            is OpenRouterStreamingService.StreamChunk.Complete -> {
                                Timber.d("Streaming complete with ${chunk.translatedLines.size} lines")
                                outputLines = chunk.translatedLines
                            }
                            is OpenRouterStreamingService.StreamChunk.Error -> {
                                Timber.e("Streaming error: ${chunk.message}")
                                hasError = true
                                errorMessage = chunk.message
                            }
                        }
                    }

                    if (hasError) {
                        Result.failure(Exception(errorMessage))
                    } else if (outputLines != null) {
                        Result.success(outputLines!!)
                    } else {
                        Result.failure(Exception("No result received"))
                    }
                } else {
                    Timber.d("Using non-streaming for $mode")
                    OpenRouterService.translate(
                        text = fullText,
                        targetLanguage = fullLanguageName,
                        apiKey = apiKey,
                        baseUrl = baseUrl,
                        model = model,
                        mode = mode,
                    )
                }

                result.onSuccess { outputLines ->
                    if (!isCompositionActive) {
                        return@onSuccess
                    }

                    aiCache.put(context.cacheDir, cacheKey, outputLines)

                    persistModeToDatabase(
                        songId = songId,
                        database = database,
                        targetLanguage = targetLanguage,
                        mode = mode,
                        lines = outputLines,
                    )

                    applyLinesToEntries(lyrics, outputLines, mode)
                    if (isTranscription) _hasActiveTranscriptions.value = true
                    else _hasActiveTranslations.value = true
                    _status.value = TranslationStatus.Success(isTranscription = isTranscription)

                    delay(2500)
                    if (_status.value is TranslationStatus.Success && isCompositionActive) {
                        _status.value = TranslationStatus.Idle
                    }
                }.onFailure { error ->
                    if (!isCompositionActive) {
                        return@onFailure
                    }

                    val errorMessage = error.message ?: context.getString(com.music.vivi.R.string.ai_error_unknown)
                    _status.value = TranslationStatus.Error(errorMessage)
                }
            } catch (e: Exception) {
                if (e !is kotlinx.coroutines.CancellationException && isCompositionActive) {
                    val errorMessage = e.message ?: context.getString(com.music.vivi.R.string.ai_error_translation_failed)
                    _status.value = TranslationStatus.Error(errorMessage)
                }
            }
        }

        if (isTranscription) {
            transcriptionJob = job
        } else {
            translationJob = job
        }
    }

    private suspend fun persistModeToDatabase(
        songId: String,
        database: MusicDatabase?,
        targetLanguage: String,
        mode: String,
        lines: List<String>,
    ) {
        if (songId.isBlank() || database == null) return
        try {
            val currentLyrics = database.lyrics(songId).first() ?: return
            val existing = decodeStoredPayloads(currentLyrics, targetLanguage)
            val updated = if (mode == MODE_TRANSCRIPTION) {
                existing.copy(transcription = lines)
            } else {
                existing.copy(translation = lines)
            }
            val encoded = encodeStoredPayloads(currentLyrics, targetLanguage, updated)
            database.query {
                upsert(encoded)
            }
            _translationSaved.tryEmit(Unit)
        } catch (e: Exception) {
            Timber.e(e, "Failed to save AI lyrics ($mode) to database")
        }
    }

    sealed class TranslationStatus {
        data object Idle : TranslationStatus()
        data class Translating(val isTranscription: Boolean = false) : TranslationStatus()
        data class Success(val isTranscription: Boolean = false) : TranslationStatus()
        data class Error(val message: String) : TranslationStatus()
    }
}
