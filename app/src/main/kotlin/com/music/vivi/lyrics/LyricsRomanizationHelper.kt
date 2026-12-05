/**
 * vivimusic Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.music.vivi.lyrics

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import okhttp3.Call
import okhttp3.Callback
import okhttp3.FormBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import org.json.JSONArray
import timber.log.Timber
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.IOException
import java.security.MessageDigest
import java.util.Locale
import java.util.concurrent.TimeUnit
import java.util.zip.GZIPInputStream
import java.util.zip.GZIPOutputStream
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.suspendCancellableCoroutine

/**
 * Lightweight, on-demand lyric romanization powered by Google Translate.
 *
 * Avoids bundling heavy multi-megabyte offline dictionaries (such as Kuromoji at ~15MB).
 * Requests are batched into single HTTP requests using Unicode private-use delimiter markers,
 * and results are cached both in-memory (LRU) and on-disk (gzipped, bounded to 2MB).
 */
object LyricsRomanizationHelper {
    private const val ENDPOINT = "https://translate.googleapis.com/translate_a/single"
    private const val CACHE_DIRECTORY = "lyrics_romanization_v1"
    private const val MAX_CACHE_BYTES = 2L * 1024L * 1024L // 2 MB
    private const val MAX_BATCH_CHARS = 3_000

    private val markerRegex = Regex("\\uE000[^\\uE001]*\\uE001")
    private fun marker(index: Int): String = "\uE000${index.toString().padStart(4, '0')}\uE001"

    private val _hasActiveLocalRomanization = MutableStateFlow(false)
    val hasActiveLocalRomanization: StateFlow<Boolean> = _hasActiveLocalRomanization.asStateFlow()

    fun setActiveLocalRomanization(active: Boolean) {
        _hasActiveLocalRomanization.value = active
    }

    private val client by lazy {
        OkHttpClient.Builder()
            .callTimeout(10, TimeUnit.SECONDS)
            .connectTimeout(5, TimeUnit.SECONDS)
            .readTimeout(10, TimeUnit.SECONDS)
            .build()
    }

    private val diskMutex = Mutex()

    private val memoryCache = object {
        private val entries = LinkedHashMap<String, List<String>>(16, 0.75f, true)

        @Synchronized
        fun get(key: String): List<String>? = entries[key]

        @Synchronized
        fun put(key: String, value: List<String>) {
            entries[key] = value
            if (entries.size > 24) {
                val oldest = entries.keys.firstOrNull()
                if (oldest != null) entries.remove(oldest)
            }
        }

        @Synchronized
        fun clear() = entries.clear()
    }

    /**
     * Checks if text contains non-Latin letters (e.g. Japanese, Korean, Chinese, Cyrillic, Indic).
     */
    fun hasNonLatinLetters(text: String): Boolean {
        for (i in 0 until text.length) {
            val codePoint = text.codePointAt(i)
            if (Character.isLetter(codePoint)) {
                val script = Character.UnicodeScript.of(codePoint)
                if (script != Character.UnicodeScript.LATIN) {
                    return true
                }
            }
        }
        return false
    }

    /**
     * Detects dominant script or language hint by majority script character count
     * so stray characters from another script don't misclassify the whole song.
     */
    fun detectLanguage(text: String): String {
        var ml = 0
        var ta = 0
        var te = 0
        var kn = 0
        var bn = 0
        var hi = 0
        var pa = 0
        var ko = 0
        var kana = 0
        var han = 0
        var cyrillic = 0
        var arabicScript = 0
        var th = 0
        var el = 0

        for (c in text) {
            when (c) {
                in '\u0D00'..'\u0D7F' -> ml++
                in '\u0B80'..'\u0BFF' -> ta++
                in '\u0C00'..'\u0C7F' -> te++
                in '\u0C80'..'\u0CFF' -> kn++
                in '\u0980'..'\u09FF' -> bn++
                in '\u0900'..'\u097F' -> hi++
                in '\u0A00'..'\u0A7F' -> pa++
                in '\uAC00'..'\uD7AF', in '\u1100'..'\u11FF', in '\u3130'..'\u318F' -> ko++
                in '\u3040'..'\u309F', in '\u30A0'..'\u30FF' -> kana++
                in '\u4E00'..'\u9FFF', in '\u3400'..'\u4DBF' -> han++
                in '\u0400'..'\u04FF' -> cyrillic++
                in '\u0E00'..'\u0E7F' -> th++
                in '\u0370'..'\u03FF' -> el++
                else -> if (ArabicUrduRomanizer.isArabicLetter(c)) arabicScript++
            }
        }

        val ja = if (kana > 0) kana + han else 0
        val zh = if (kana == 0) han else 0

        val winner = listOf(
            "ml" to ml,
            "ta" to ta,
            "te" to te,
            "kn" to kn,
            "bn" to bn,
            "hi" to hi,
            "pa" to pa,
            "ko" to ko,
            "ja" to ja,
            "zh-CN" to zh,
            "ru" to cyrillic,
            "ar_script" to arabicScript,
            "th" to th,
            "el" to el,
        ).maxByOrNull { it.second }

        if (winner == null || winner.second == 0) return "auto"
        return if (winner.first == "ar_script") {
            if (LyricsUtils.isUrdu(text)) "ur" else "ar"
        } else {
            winner.first
        }
    }

    private fun cacheKey(songId: String, dominantLanguage: String, texts: List<String>): String {
        val source = buildString {
            append(songId)
            append('\u0000')
            append(dominantLanguage)
            texts.forEach {
                append('\u0000')
                append(it)
            }
        }
        return MessageDigest.getInstance("SHA-256")
            .digest(source.toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }
    }

    private suspend fun readDiskCache(cacheDir: File?, key: String): List<String>? =
        withContext(Dispatchers.IO) {
            diskMutex.withLock {
                val root = cacheDir ?: return@withLock null
                val file = File(File(root, CACHE_DIRECTORY), "$key.gz")
                if (!file.isFile) return@withLock null
                runCatching {
                    GZIPInputStream(FileInputStream(file)).bufferedReader().use { reader ->
                        reader.readLines()
                    }
                }.getOrNull()
            }
        }

    private suspend fun writeDiskCache(cacheDir: File?, key: String, lines: List<String>) =
        withContext(Dispatchers.IO) {
            diskMutex.withLock {
                val root = cacheDir ?: return@withLock
                val directory = File(root, CACHE_DIRECTORY)
                if (!directory.exists() && !directory.mkdirs()) return@withLock
                val destination = File(directory, "$key.gz")
                val temporary = File(directory, "$key.tmp")
                runCatching {
                    GZIPOutputStream(FileOutputStream(temporary)).bufferedWriter().use { writer ->
                        lines.forEach { line ->
                            writer.write(line)
                            writer.newLine()
                        }
                    }
                    if (!temporary.renameTo(destination)) {
                        temporary.copyTo(destination, overwrite = true)
                        temporary.delete()
                    }
                    trimCache(directory)
                }.onFailure { temporary.delete() }
            }
        }

    private fun trimCache(directory: File) {
        val files = directory.listFiles { file -> file.extension == "gz" }
            ?.sortedByDescending(File::lastModified)
            .orEmpty()
        var kept = 0L
        files.forEach { file ->
            kept += file.length()
            if (kept > MAX_CACHE_BYTES) file.delete()
        }
    }

    /**
     * Returns the total size in bytes of the on-disk romanization cache directory.
     */
    suspend fun getCacheSizeBytes(cacheDir: File?): Long = withContext(Dispatchers.IO) {
        diskMutex.withLock {
            val root = cacheDir ?: return@withLock 0L
            val directory = File(root, CACHE_DIRECTORY)
            if (!directory.isDirectory) return@withLock 0L
            directory.listFiles()?.sumOf { if (it.isFile) it.length() else 0L } ?: 0L
        }
    }

    /**
     * Clears both the in-memory LRU cache and all gzipped on-disk romanization cache files.
     */
    suspend fun clearCache(cacheDir: File?) = withContext(Dispatchers.IO) {
        memoryCache.clear()
        diskMutex.withLock {
            val root = cacheDir ?: return@withLock
            val directory = File(root, CACHE_DIRECTORY)
            if (directory.isDirectory) {
                directory.listFiles()?.forEach { file ->
                    runCatching { file.delete() }
                }
            }
        }
    }

    private suspend fun Call.awaitBody(): String = suspendCancellableCoroutine { continuation ->
        continuation.invokeOnCancellation { cancel() }
        enqueue(object : Callback {
            override fun onFailure(call: Call, error: IOException) {
                if (continuation.isActive) continuation.resumeWithException(error)
            }

            override fun onResponse(call: Call, response: Response) {
                response.use {
                    val body = if (it.isSuccessful) it.body?.string() else null
                    if (!continuation.isActive) return
                    if (body != null) {
                        continuation.resume(body)
                    } else {
                        continuation.resumeWithException(IOException("Romanization HTTP ${it.code}"))
                    }
                }
            }
        })
    }

    private suspend fun requestRomanization(payload: String, sourceLanguage: String): String? {
        val body = FormBody.Builder()
            .add("client", "dict-chrome-ex")
            .add("sl", sourceLanguage)
            .add("tl", "en")
            .add("dt", "rm")
            .add("q", payload)
            .build()
        val request = Request.Builder()
            .url(ENDPOINT)
            .header("User-Agent", "vivi-music/1.0")
            .header("Accept", "application/json")
            .post(body)
            .build()

        val response = try {
            client.newCall(request).awaitBody()
        } catch (_: Exception) {
            return null
        }

        return runCatching {
            val root = JSONArray(response)
            val segments = root.optJSONArray(0) ?: return@runCatching null
            val sb = StringBuilder()
            for (i in 0 until segments.length()) {
                val segment = segments.optJSONArray(i)
                val rm = segment?.optString(3)?.takeIf { it != "null" && it.isNotBlank() }
                if (rm != null) {
                    sb.append(rm)
                }
            }
            sb.toString().takeIf { it.isNotBlank() }
        }.getOrNull()
    }

    private suspend fun romanizeArabicOrUrduLine(
        text: String,
        defaultIsUrdu: Boolean,
        arEnabled: Boolean,
        urEnabled: Boolean,
    ): String {
        val lineIsUrdu = ArabicUrduRomanizer.classifyIsUrdu(text, defaultIsUrdu = defaultIsUrdu)
        return when {
            lineIsUrdu && urEnabled -> LyricsUtils.romanizeUrdu(text).trim()
            !lineIsUrdu && arEnabled -> LyricsUtils.romanizeArabic(text).trim()
            defaultIsUrdu && urEnabled -> LyricsUtils.romanizeUrdu(text).trim()
            !defaultIsUrdu && arEnabled -> LyricsUtils.romanizeArabic(text).trim()
            else -> text
        }
    }

    /**
     * Romanizes a single line of text on demand (used as a fallback or for individual lines).
     */
    suspend fun romanizeText(text: String, languageHint: String? = null, context: Context? = null): String =
        withContext(Dispatchers.IO) {
            if (text.isBlank() || !hasNonLatinLetters(text)) return@withContext text
            val lang = languageHint ?: detectLanguage(text)
            if (lang == "hi") return@withContext LyricsUtils.romanizeHindi(text).trim()
            if (lang == "ar") return@withContext LyricsUtils.romanizeArabic(text).trim()
            if (lang == "ur") return@withContext LyricsUtils.romanizeUrdu(text).trim()
            val result = requestRomanization(text, lang)
            result?.trim() ?: text
        }

    /**
     * Romanizes all lines in a song's lyrics in batches.
     * Hindi (Devanagari), Arabic, and Urdu are transliterated strictly offline using rule-based transliteration.
     * Other supported scripts are batched via Unicode private-use markers and cached in memory/disk.
     */
    suspend fun romanizeLyrics(
        lyrics: List<LyricsEntry>,
        songId: String,
        context: Context,
        enabledLanguages: Set<String>? = null,
        force: Boolean = false,
    ) = withContext(Dispatchers.IO) {
        if (lyrics.isEmpty()) {
            _hasActiveLocalRomanization.value = false
            return@withContext
        }

        // Identify non-empty entries and filter out lines that have no non-Latin characters
        val nonBlankEntries = lyrics.filter { it.text.isNotBlank() }
        if (nonBlankEntries.isEmpty()) {
            _hasActiveLocalRomanization.value = false
            return@withContext
        }

        // Check if any line has non-Latin text
        val hasAnyNonLatin = nonBlankEntries.any { hasNonLatinLetters(it.text) }
        if (!hasAnyNonLatin) {
            lyrics.forEach { it.romanizedTextFlow.value = null }
            _hasActiveLocalRomanization.value = false
            return@withContext
        }

        val allTexts = nonBlankEntries.map { it.text }
        val dominantLanguage = detectLanguage(allTexts.joinToString(" "))

        // Strictly offline rule-based romanization for Hindi (Devanagari) and mixed Hindi/Urdu lines (zero network calls)
        if (dominantLanguage == "hi") {
            val isEnabled = enabledLanguages == null || "hi" in enabledLanguages
            val arEnabled = enabledLanguages == null || "ar" in enabledLanguages
            val urEnabled = enabledLanguages == null || "ur" in enabledLanguages
            if (!isEnabled && !arEnabled && !urEnabled) {
                lyrics.forEach { it.romanizedTextFlow.value = null }
                _hasActiveLocalRomanization.value = false
                return@withContext
            }
            nonBlankEntries.forEach { entry ->
                var processed = entry.text
                if (isEnabled && LyricsUtils.isHindi(processed)) {
                    processed = LyricsUtils.romanizeHindi(processed).trim()
                }
                if (LyricsUtils.hasArabicScript(processed) && (urEnabled || arEnabled)) {
                    processed = romanizeArabicOrUrduLine(processed, defaultIsUrdu = true, arEnabled = arEnabled, urEnabled = urEnabled)
                }
                entry.romanizedTextFlow.value =
                    processed.takeIf { it.isNotBlank() && it != entry.text && !LyricsUtils.isHindi(it) && !ArabicUrduRomanizer.hasArabicScript(it) }
            }
            _hasActiveLocalRomanization.value = nonBlankEntries.any { !it.romanizedTextFlow.value.isNullOrBlank() }
            return@withContext
        }

        // Strictly offline rule-based romanization for Arabic and Urdu (zero network calls)
        if (dominantLanguage == "ar" || dominantLanguage == "ur") {
            val defaultIsUrdu = dominantLanguage == "ur"
            val arEnabled = enabledLanguages == null || "ar" in enabledLanguages
            val urEnabled = enabledLanguages == null || "ur" in enabledLanguages
            val hiEnabled = enabledLanguages == null || "hi" in enabledLanguages
            if (!arEnabled && !urEnabled) {
                lyrics.forEach { it.romanizedTextFlow.value = null }
                _hasActiveLocalRomanization.value = false
                return@withContext
            }
            nonBlankEntries.forEach { entry ->
                var processed = entry.text
                if (hiEnabled && LyricsUtils.isHindi(processed)) {
                    processed = LyricsUtils.romanizeHindi(processed).trim()
                }
                if (LyricsUtils.hasArabicScript(processed)) {
                    processed = romanizeArabicOrUrduLine(processed, defaultIsUrdu = defaultIsUrdu, arEnabled = arEnabled, urEnabled = urEnabled)
                }
                entry.romanizedTextFlow.value =
                    processed.takeIf { it.isNotBlank() && it != entry.text && !ArabicUrduRomanizer.hasArabicScript(it) }
            }
            _hasActiveLocalRomanization.value = nonBlankEntries.any { !it.romanizedTextFlow.value.isNullOrBlank() }
            return@withContext
        }

        // If enabledLanguages is provided, check if the dominant language is enabled
        if (enabledLanguages != null && dominantLanguage != "auto" && !enabledLanguages.contains(dominantLanguage)) {
            val matchingLangs = enabledLanguages.filter { lang ->
                when (lang) {
                    "ja" -> allTexts.any { it.any { c -> c in '\u3040'..'\u309F' || c in '\u30A0'..'\u30FF' } }
                    "ko" -> allTexts.any { it.any { c -> c in '\uAC00'..'\uD7AF' || c in '\u1100'..'\u11FF' || c in '\u3130'..'\u318F' } }
                    "zh-CN" -> allTexts.any { it.any { c -> c in '\u4E00'..'\u9FFF' } }
                    "ml" -> allTexts.any { it.any { c -> c in '\u0D00'..'\u0D7F' } }
                    "ta" -> allTexts.any { it.any { c -> c in '\u0B80'..'\u0BFF' } }
                    "te" -> allTexts.any { it.any { c -> c in '\u0C00'..'\u0C7F' } }
                    "kn" -> allTexts.any { it.any { c -> c in '\u0C80'..'\u0CFF' } }
                    "bn" -> allTexts.any { it.any { c -> c in '\u0980'..'\u09FF' } }
                    "hi" -> allTexts.any { LyricsUtils.isHindi(it) }
                    "pa" -> allTexts.any { it.any { c -> c in '\u0A00'..'\u0A7F' } }
                    "ar" -> allTexts.any { LyricsUtils.isArabic(it) }
                    "ur" -> allTexts.any { LyricsUtils.isUrdu(it) }
                    "th" -> allTexts.any { it.any { c -> c in '\u0E00'..'\u0E7F' } }
                    "el" -> allTexts.any { it.any { c -> c in '\u0370'..'\u03FF' } }
                    "ru", "uk", "be", "sr", "bg", "ky", "mk" -> allTexts.any { it.any { c -> c in '\u0400'..'\u04FF' } }
                    else -> false
                }
            }
            if (matchingLangs.isEmpty()) {
                lyrics.forEach { it.romanizedTextFlow.value = null }
                _hasActiveLocalRomanization.value = false
                return@withContext
            }
            // If only strictly offline languages (Hindi/Arabic/Urdu) are enabled in a mixed-script song, handle offline
            if (matchingLangs.all { it == "hi" || it == "ar" || it == "ur" }) {
                val hiOn = "hi" in matchingLangs
                val arOn = "ar" in matchingLangs
                val urOn = "ur" in matchingLangs
                nonBlankEntries.forEach { entry ->
                    var processed = entry.text
                    if (hiOn && LyricsUtils.isHindi(processed)) {
                        processed = LyricsUtils.romanizeHindi(processed).trim()
                    }
                    if (LyricsUtils.hasArabicScript(processed)) {
                        val lineIsUrdu = LyricsUtils.isUrdu(processed)
                        if (lineIsUrdu && urOn) {
                            processed = LyricsUtils.romanizeUrdu(processed).trim()
                        } else if (!lineIsUrdu && arOn) {
                            processed = LyricsUtils.romanizeArabic(processed).trim()
                        }
                    }
                    entry.romanizedTextFlow.value =
                        processed.takeIf { it.isNotBlank() && it != entry.text }
                }
                _hasActiveLocalRomanization.value = nonBlankEntries.any { !it.romanizedTextFlow.value.isNullOrBlank() }
                return@withContext
            }
        }

        val hindiEnabled = enabledLanguages == null || "hi" in enabledLanguages
        val cacheKey = cacheKey(songId, dominantLanguage, allTexts)

        fun isCacheValid(cached: List<String>): Boolean {
            if (cached.size != nonBlankEntries.size) return false
            // Reject stale/poisoned caches where every non-Latin line equals the raw source text
            val hasEffectiveChange = nonBlankEntries.indices.any { idx ->
                val src = nonBlankEntries[idx].text
                val dst = cached[idx]
                hasNonLatinLetters(src) && dst.isNotBlank() && !dst.equals(src, ignoreCase = true)
            }
            return hasEffectiveChange
        }

        suspend fun applyLineResult(entry: LyricsEntry, rawCandidate: String) {
            var candidate = rawCandidate.trim()
            if (hindiEnabled && LyricsUtils.isHindi(candidate)) {
                candidate = LyricsUtils.romanizeHindi(candidate).trim()
            }
            entry.romanizedTextFlow.value = candidate.takeIf {
                hasNonLatinLetters(entry.text) && it.isNotBlank() && !it.equals(entry.text, ignoreCase = true)
            }
        }

        // 1. Check in-memory cache
        val memCached = if (!force) memoryCache.get(cacheKey) else null
        if (memCached != null && isCacheValid(memCached)) {
            nonBlankEntries.forEachIndexed { index, entry ->
                applyLineResult(entry, memCached[index])
            }
            _hasActiveLocalRomanization.value = nonBlankEntries.any { !it.romanizedTextFlow.value.isNullOrBlank() }
            return@withContext
        }

        // 2. Check disk cache
        val diskCached = if (!force) readDiskCache(context.cacheDir, cacheKey) else null
        if (diskCached != null && isCacheValid(diskCached)) {
            memoryCache.put(cacheKey, diskCached)
            nonBlankEntries.forEachIndexed { index, entry ->
                applyLineResult(entry, diskCached[index])
            }
            _hasActiveLocalRomanization.value = nonBlankEntries.any { !it.romanizedTextFlow.value.isNullOrBlank() }
            return@withContext
        }

        // 3. Request romanization from network in batches
        val results = mutableListOf<String>()
        var currentBatch = mutableListOf<String>()
        var currentBatchLength = 0
        var allBatchesSucceeded = true

        suspend fun flushBatch() {
            if (currentBatch.isEmpty()) return
            val payload = buildString {
                currentBatch.forEachIndexed { index, text ->
                    if (index > 0) append('\n').append(marker(index)).append('\n')
                    append(text)
                }
            }
            val romanizedBody = requestRomanization(payload, dominantLanguage)
            if (romanizedBody != null) {
                val parts = romanizedBody.split(markerRegex).map { it.trim() }
                if (parts.size == currentBatch.size) {
                    results.addAll(parts)
                } else {
                    allBatchesSucceeded = false
                    results.addAll(currentBatch)
                }
            } else {
                allBatchesSucceeded = false
                results.addAll(currentBatch)
            }
            currentBatch.clear()
            currentBatchLength = 0
        }

        for (text in allTexts) {
            val added = text.length + 8
            if (currentBatch.isNotEmpty() && currentBatchLength + added > MAX_BATCH_CHARS) {
                flushBatch()
            }
            currentBatch.add(text)
            currentBatchLength += added
        }
        flushBatch()

        if (results.size == nonBlankEntries.size) {
            val sanitizedResults = MutableList(nonBlankEntries.size) { index ->
                var line = results[index].trim()
                if (hindiEnabled && LyricsUtils.isHindi(line)) {
                    line = LyricsUtils.romanizeHindi(line).trim()
                }
                line
            }
            nonBlankEntries.forEachIndexed { index, entry ->
                val romanized = sanitizedResults[index]
                entry.romanizedTextFlow.value = romanized.takeIf {
                    hasNonLatinLetters(entry.text) && it.isNotBlank() && !it.equals(entry.text, ignoreCase = true)
                }
            }
            // Only cache when network batches succeeded and produced genuine romanized text
            if (allBatchesSucceeded && isCacheValid(sanitizedResults)) {
                memoryCache.put(cacheKey, sanitizedResults)
                writeDiskCache(context.cacheDir, cacheKey, sanitizedResults)
            }
        }
        _hasActiveLocalRomanization.value = nonBlankEntries.any { !it.romanizedTextFlow.value.isNullOrBlank() }
    }
}
