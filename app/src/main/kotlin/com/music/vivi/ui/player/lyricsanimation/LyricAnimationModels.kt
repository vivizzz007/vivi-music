package com.music.vivi.ui.player.lyricsanimation

import androidx.compose.ui.unit.dp
import com.music.vivi.lyrics.LyricsEntry
import java.text.Normalizer

val WORD_RISE = 2.dp
val WIPE_FEATHER = 30.dp
val GLOW_RADIUS = 6.dp
const val GROW_HEADROOM = 1.6f
const val UNSUNG_ALPHA = 0.45f

const val PHASE_BEFORE = 0
const val PHASE_MOVING = 1
const val PHASE_AFTER = 2

data class LyricSyllable(
    val startMs: Long,
    val endMs: Long,
    val startChar: Int,
    val endChar: Int,
)

data class LyricWord(
    val startMs: Long,
    val endMs: Long,
    val text: String,
    val syllables: List<LyricSyllable> = emptyList(),
) {
    fun charsSungAt(positionMs: Long): Float {
        if (positionMs <= startMs) return 0f
        if (positionMs >= endMs) return text.length.toFloat()
        if (syllables.isEmpty()) {
            val span = (endMs - startMs).coerceAtLeast(1L)
            return (positionMs - startMs).toFloat() / span * text.length
        }
        for (syllable in syllables) {
            if (positionMs < syllable.startMs) return syllable.startChar.toFloat()
            if (positionMs < syllable.endMs) {
                val span = (syllable.endMs - syllable.startMs).coerceAtLeast(1L)
                val through = (positionMs - syllable.startMs).toFloat() / span
                return syllable.startChar + through * (syllable.endChar - syllable.startChar)
            }
        }
        return text.length.toFloat()
    }
}

class CharGrowth {
    var scale: Float = 1f
    var shift: Float = 0f
    var rise: Float = 0f
    var bloom: Float = 0f
}

class GrowingWord internal constructor(
    val index: Int,
    word: LyricWord,
) {
    val startMs: Long = word.startMs
    val endMs: Long = word.endMs

    private val chars: Int = word.text.length
    private val scalePeak = FloatArray(chars)
    private val shiftPeak = FloatArray(chars)
    private val risePeak = FloatArray(chars)
    private val bloomPeak = FloatArray(chars)

    val restsAtMs: Long

    init {
        val held = (endMs - startMs).coerceAtLeast(1L).toFloat()
        val earned = ((held - GROW_RAMP_MIN_MS) / (GROW_RAMP_MAX_MS - GROW_RAMP_MIN_MS))
            .coerceIn(0f, 1f)
            .let { it * it * it }
        val decay = decayRate(chars, held)
        val bloomPace = minOf(GROW_BLOOM_PACE_MAX, held / GROW_BLOOM_PACE_MS)
        val bloomSpread = when {
            chars <= 3 -> GROW_BLOOM_SHORT
            chars >= 6 -> GROW_BLOOM_LONG
            else -> 1f
        }
        val base = if (chars <= 3) GROW_BASE_SHORT else GROW_BASE_LONG
        val liftPace = (held / GROW_LIFT_PACE_MS).coerceIn(GROW_LIFT_FLOOR, 1f)

        for (i in 0 until chars) {
            val place = if (chars > 1) i.toFloat() / (chars - 1) else 0f
            val reach = earned * (1f - place * decay)
            val scale = 1f + base + reach * GROW_SCALE_RANGE
            scalePeak[i] = scale * GROW_SCALE_TRIM
            bloomPeak[i] = (GROW_BLOOM_FLOOR + reach * GROW_BLOOM_RANGE) * bloomPace * bloomSpread
            risePeak[i] = ((scale - 1f) / GROW_SCALE_CEILING) * liftPace
            val centre = (i + 0.5f) / chars
            shiftPeak[i] = (centre - 0.5f) * 2f * (scale - 1f) * GROW_SHIFT_EM * GROW_SCALE_TRIM
        }

        val last = (chars - 1).coerceAtLeast(0) * GROW_STAGGER + GROW_SPAN
        restsAtMs = startMs + (held * last).toLong()
    }

    fun sampleInto(charIndex: Int, positionMs: Long, into: CharGrowth) {
        val span = (endMs - startMs).coerceAtLeast(1L).toFloat()
        val elapsed = positionMs - startMs - charIndex * span * GROW_STAGGER
        val phase = (elapsed / (span * GROW_SPAN)).coerceIn(0f, 1f)
        val peakScale = scalePeak[charIndex]
        when {
            phase < GROW_IN -> {
                val t = smooth(phase / GROW_IN)
                into.scale = 1f + (peakScale - 1f) * t
                into.shift = shiftPeak[charIndex] * t
                into.rise = risePeak[charIndex] * t
                into.bloom = bloomPeak[charIndex] * t
            }
            phase < GROW_HOLD -> {
                into.scale = peakScale
                into.shift = shiftPeak[charIndex]
                into.rise = risePeak[charIndex]
                into.bloom = bloomPeak[charIndex]
            }
            phase < GROW_OUT -> {
                val t = smooth((phase - GROW_HOLD) / (GROW_OUT - GROW_HOLD))
                into.scale = peakScale + (1f - peakScale) * t
                into.shift = shiftPeak[charIndex] * (1f - t)
                into.rise = risePeak[charIndex] + (GROW_REST - risePeak[charIndex]) * t
                into.bloom = bloomPeak[charIndex] * (1f - t)
            }
            else -> {
                into.scale = 1f
                into.shift = 0f
                into.rise = GROW_REST
                into.bloom = 0f
            }
        }
    }
}

class ViviLyricLine(
    val timeMs: Long,
    val text: String,
    val words: List<LyricWord> = emptyList(),
    val sungUntilMs: Long? = null,
    private val precomputedSpans: List<IntRange>? = null,
) {
    val isGap: Boolean get() = text.isBlank()
    val isWordSynced: Boolean get() = words.isNotEmpty()

    val wordSpans: List<IntRange> by lazy(LazyThreadSafetyMode.NONE) {
        if (precomputedSpans != null && precomputedSpans.size == words.size) {
            precomputedSpans
        } else {
            resolveWordSpans(text, words.map { it.text })
        }
    }

    val sweepSpans: List<IntRange> by lazy(LazyThreadSafetyMode.NONE) {
        words.flatMapIndexed { index, word ->
            val span = wordSpans.getOrNull(index) ?: (0 until 0)
            if (word.syllables.isEmpty()) {
                listOf(span)
            } else {
                word.syllables.map {
                    val s = (span.first + it.startChar).coerceIn(0, text.length)
                    val e = (span.first + it.endChar).coerceIn(s, text.length)
                    s until e
                }
            }
        }
    }

    val endMs: Long
        get() = words.lastOrNull()?.endMs ?: sungUntilMs ?: timeMs

    val animatesFromMs: Long by lazy(LazyThreadSafetyMode.NONE) {
        minOf(timeMs, words.firstOrNull()?.startMs ?: timeMs)
    }

    val animatesUntilMs: Long by lazy(LazyThreadSafetyMode.NONE) {
        val settled = words.lastOrNull()?.let { it.endMs + RISE_MS.toLong() } ?: endMs
        val grown = growingWords.maxOfOrNull { it.restsAtMs } ?: Long.MIN_VALUE
        maxOf(endMs, settled, grown)
    }

    val growingWords: List<GrowingWord> by lazy(LazyThreadSafetyMode.NONE) {
        words.mapIndexedNotNull { index, word ->
            if (word.canGrow()) GrowingWord(index, word) else null
        }
    }

    fun growingAt(index: Int): GrowingWord? =
        growingWords.firstOrNull { it.index == index }

    fun isGrowing(positionMs: Long): Boolean = growingWords.any {
        positionMs >= it.startMs && positionMs <= it.restsAtMs
    }

    fun isLifted(positionMs: Long): Boolean {
        val first = words.firstOrNull() ?: return false
        if (positionMs <= first.startMs) return false
        return positionMs < (words.last().endMs + RISE_MS) || isGrowing(positionMs)
    }

    fun wordLift(index: Int, positionMs: Long): Float {
        val word = words.getOrNull(index) ?: return 0f
        val riseMs = (word.endMs - word.startMs).toFloat().coerceIn(RISE_MIN_MS, RISE_MS)
        val rising = ((positionMs - word.startMs) / riseMs).coerceIn(0f, 1f)
        val falling = (1f - (positionMs - word.endMs) / RISE_MS).coerceIn(0f, 1f)
        return liftHeight(word) * smooth(minOf(rising, falling))
    }

    fun wordFall(index: Int, positionMs: Long): Float {
        val word = words.getOrNull(index) ?: return 0f
        val falling = (1f - (positionMs - word.endMs) / RISE_MS).coerceIn(0f, 1f)
        return liftHeight(word) * smooth(falling)
    }

    fun revealedChars(positionMs: Long): Float {
        if (words.isEmpty()) return if (positionMs >= timeMs) text.length.toFloat() else 0f
        words.forEachIndexed { index, word ->
            val span = wordSpans.getOrNull(index) ?: (0 until 0)
            val start = span.first
            val end = (span.last + 1).coerceIn(start, text.length)
            if (positionMs < word.startMs) return start.toFloat()
            if (positionMs < word.endMs) {
                val spanLen = (end - start).coerceAtLeast(0)
                val wordLen = word.text.length.coerceAtLeast(1)
                val sung = word.charsSungAt(positionMs) * spanLen / wordLen
                return start + sung
            }
            val next = words.getOrNull(index + 1)
            if (next != null && positionMs < next.startMs) {
                val nextSpan = wordSpans.getOrNull(index + 1)
                val gapStart = nextSpan?.first?.coerceAtLeast(end) ?: end
                val pause = (next.startMs - word.endMs).coerceAtLeast(1L)
                val through = (positionMs - word.endMs).toFloat() / pause
                return end + through * (gapStart - end)
            }
        }
        return text.length.toFloat()
    }
}

fun LyricsEntry.toViviLyricLine(nextEntryTime: Long?): ViviLyricLine {
    if (words.isNullOrEmpty()) {
        return ViviLyricLine(
            timeMs = time,
            text = text,
            words = emptyList(),
            sungUntilMs = nextEntryTime,
        )
    }

    val rawSpans = resolveWordSpans(text, words.map { it.text })
    val groupedWords = ArrayList<LyricWord>(words.size)
    val groupedSpans = ArrayList<IntRange>(words.size)

    var i = 0
    while (i < words.size) {
        val firstWt = words[i]
        val firstSpan = rawSpans[i]
        val groupStart = firstSpan.first
        var groupEnd = (firstSpan.last + 1).coerceIn(groupStart, text.length)
        val groupStartMs = (firstWt.startTime * 1000).toLong()
        var groupEndMs = maxOf(groupStartMs + 50L, (firstWt.endTime * 1000).toLong())

        var j = i + 1
        while (j < words.size) {
            val nextSpan = rawSpans[j]
            val nextStart = nextSpan.first
            val nextEnd = (nextSpan.last + 1).coerceIn(nextStart, text.length)
            if (nextStart == groupEnd && nextEnd > nextStart && groupEnd > groupStart) {
                val prevChar = text[groupEnd - 1]
                val nextChar = text[nextStart]
                val canJoin = if (prevChar.isSpacelessScript() || nextChar.isSpacelessScript()) {
                    nextChar.isCombiningMark()
                } else {
                    !prevChar.isWhitespace() && !nextChar.isWhitespace()
                }
                if (canJoin) {
                    val nextStartMs = (words[j].startTime * 1000).toLong()
                    val nextEndMs = maxOf(nextStartMs + 20L, (words[j].endTime * 1000).toLong())
                    groupEnd = nextEnd
                    groupEndMs = maxOf(groupEndMs, nextEndMs)
                    j++
                    continue
                }
            }
            break
        }

        if (j == i + 1) {
            val matchedText = if (groupEnd > groupStart) text.substring(groupStart, groupEnd) else firstWt.text
            groupedWords.add(
                LyricWord(
                    startMs = groupStartMs,
                    endMs = groupEndMs,
                    text = matchedText,
                )
            )
            groupedSpans.add(groupStart until groupEnd)
        } else {
            val mergedText = text.substring(groupStart, groupEnd)
            val syllables = ArrayList<LyricSyllable>(j - i)
            for (k in i until j) {
                val kSpan = rawSpans[k]
                val sStart = (kSpan.first - groupStart).coerceIn(0, mergedText.length)
                val sEnd = ((kSpan.last + 1) - groupStart).coerceIn(sStart, mergedText.length)
                val sStartMs = (words[k].startTime * 1000).toLong()
                val sEndMs = maxOf(sStartMs + 20L, (words[k].endTime * 1000).toLong())
                syllables.add(
                    LyricSyllable(
                        startMs = sStartMs,
                        endMs = sEndMs,
                        startChar = sStart,
                        endChar = sEnd,
                    )
                )
            }
            groupedWords.add(
                LyricWord(
                    startMs = groupStartMs,
                    endMs = maxOf(groupStartMs + 50L, groupEndMs),
                    text = mergedText,
                    syllables = syllables,
                )
            )
            groupedSpans.add(groupStart until groupEnd)
        }
        i = j
    }

    return ViviLyricLine(
        timeMs = time,
        text = text,
        words = groupedWords,
        sungUntilMs = nextEntryTime,
        precomputedSpans = groupedSpans,
    )
}

internal fun resolveWordSpans(text: String, wordTexts: List<String>): List<IntRange> {
    if (wordTexts.isEmpty()) return emptyList()
    val tokenSpans = buildList {
        var idx = 0
        while (idx < text.length) {
            while (idx < text.length && text[idx].isWhitespace()) idx++
            if (idx >= text.length) break
            val start = idx
            while (idx < text.length && !text[idx].isWhitespace()) idx++
            add(start until idx)
        }
    }

    var offset = 0
    var fallbackTokenIdx = 0
    return wordTexts.map { rawWord ->
        val trimmed = rawWord.trim()
        var searchFrom = offset
        if (trimmed.isNotEmpty()) {
            while (searchFrom < text.length && text[searchFrom].isWhitespace()) searchFrom++
        }

        val directStart = if (trimmed.isNotEmpty()) {
            text.indexOf(trimmed, searchFrom, ignoreCase = true)
        } else {
            text.indexOf(rawWord, offset, ignoreCase = true)
        }

        val range: IntRange = if (directStart >= 0) {
            val len = if (trimmed.isNotEmpty()) trimmed.length else rawWord.length
            val end = (directStart + len).coerceAtMost(text.length)
            directStart until end
        } else if (trimmed.isNotEmpty()) {
            val targetNfc = normalizeForSpanMatch(trimmed)
            var matched: IntRange? = null
            for (tIdx in fallbackTokenIdx until tokenSpans.size) {
                val candidateRange = tokenSpans[tIdx]
                if (candidateRange.last + 1 <= searchFrom) continue
                val candidateText = text.substring(candidateRange.first, candidateRange.last + 1)
                val candidateNfc = normalizeForSpanMatch(candidateText)
                if (candidateNfc.equals(targetNfc, ignoreCase = true) ||
                    (targetNfc.isNotEmpty() && (candidateNfc.contains(targetNfc, ignoreCase = true) || targetNfc.contains(candidateNfc, ignoreCase = true)))
                ) {
                    matched = candidateRange
                    fallbackTokenIdx = tIdx + 1
                    break
                }
            }
            matched ?: if (wordTexts.size == tokenSpans.size && fallbackTokenIdx < tokenSpans.size) {
                val tok = tokenSpans[fallbackTokenIdx]
                fallbackTokenIdx++
                tok
            } else {
                val start = searchFrom.coerceAtMost(text.length)
                val end = (start + trimmed.length).coerceAtMost(text.length)
                start until end
            }
        } else {
            val start = offset.coerceAtMost(text.length)
            val end = (start + rawWord.length).coerceAtMost(text.length)
            start until end
        }

        val resolvedEnd = (range.last + 1).coerceIn(0, text.length)
        offset = maxOf(offset, resolvedEnd)
        while (fallbackTokenIdx < tokenSpans.size && tokenSpans[fallbackTokenIdx].last < offset) {
            fallbackTokenIdx++
        }
        range
    }
}

private fun normalizeForSpanMatch(s: String): String {
    val nfc = Normalizer.normalize(s, Normalizer.Form.NFC)
    val sb = StringBuilder(nfc.length)
    for (c in nfc) {
        val code = c.code
        // Ignore zero-width joiners and optional Arabic/Urdu harakat marks during fallback comparison
        if (code == 0x200C || code == 0x200D ||
            code in 0x064B..0x065F ||
            code == 0x0670 ||
            code in 0x06D6..0x06ED
        ) {
            continue
        }
        sb.append(c)
    }
    return sb.toString()
}

private const val RISE_MS = 700f
private const val RISE_MIN_MS = 250f
private const val LIFT_QUICK_MS = 150f
private const val LIFT_HELD_MS = 900f
private const val LIFT_FLOOR = 0.25f

private fun liftHeight(word: LyricWord): Float {
    val held = (word.endMs - word.startMs).toFloat()
    val through = ((held - LIFT_QUICK_MS) / (LIFT_HELD_MS - LIFT_QUICK_MS)).coerceIn(0f, 1f)
    return LIFT_FLOOR + (1f - LIFT_FLOOR) * smooth(through)
}

private fun smooth(fraction: Float): Float = fraction * fraction * (3f - 2f * fraction)

private fun LyricWord.canGrow(): Boolean {
    val length = text.length
    if (length == 0 || length > GROW_MAX_CHARS) return false
    if ('-' in text || text.any { it.isBlockScript() || it.isJoinedScript() }) return false
    val held = endMs - startMs
    return when {
        length == 1 -> held >= GROW_MIN_SOLO_MS
        length <= 3 -> held >= GROW_MIN_SHORT_MS + (length - 2) * GROW_SHORT_STEP_MS
        length == 4 -> held >= GROW_MIN_FOUR_MS
        else -> held >= GROW_MIN_LONG_MS && held >= length * GROW_MS_PER_CHAR
    }
}

private fun decayRate(length: Int, heldMs: Float): Float {
    val long = length > GROW_DECAY_LONG_CHARS
    val quick = heldMs < GROW_DECAY_QUICK_MS
    if (!long && !quick) return 0f
    var strength = 0f
    if (long) {
        strength += minOf((length - GROW_DECAY_LONG_CHARS) / 5f, 1f) * GROW_DECAY_LONG
    }
    if (quick) {
        val short = maxOf(0f, 1f - (heldMs - GROW_DECAY_QUICK_FLOOR_MS) / 400f)
        strength += short * if (length > 3) GROW_DECAY_QUICK else GROW_DECAY_QUICK_TINY
    }
    return minOf(strength, GROW_DECAY_MAX)
}

internal fun String.containsRtlScript(): Boolean {
    for (c in this) {
        val dir = Character.getDirectionality(c)
        if (dir == Character.DIRECTIONALITY_RIGHT_TO_LEFT ||
            dir == Character.DIRECTIONALITY_RIGHT_TO_LEFT_ARABIC
        ) {
            return true
        }
    }
    return false
}

internal fun String.containsComplexIndicOrSeaScript(): Boolean {
    for (c in this) {
        val code = c.code
        if (code in 0x0900..0x0FFF || // Devanagari, Bengali, Gurmukhi, Gujarati, Oriya, Tamil, Telugu, Kannada, Malayalam, Sinhala, Thai, Lao, Tibetan
            code in 0x1000..0x109F || // Myanmar
            code in 0x1780..0x17FF || // Khmer
            code in 0x1CD0..0x1CFF || // Vedic Extensions
            code in 0xA8E0..0xA8FF    // Devanagari Extended
        ) {
            return true
        }
    }
    return false
}

private fun Char.isBlockScript(): Boolean =
    this in '一'..'鿿' || this in '぀'..'ゟ' ||
        this in '゠'..'ヿ' || this in '가'..'힯'

private fun Char.isSpacelessScript(): Boolean =
    isBlockScript() ||
        this in '\u0E00'..'\u0FFF' || // Thai, Lao, Tibetan
        this in '\u1000'..'\u109F' || // Myanmar
        this in '\u1780'..'\u17FF'    // Khmer

private fun Char.isCombiningMark(): Boolean {
    val type = Character.getType(this)
    return type == Character.NON_SPACING_MARK.toInt() ||
        type == Character.COMBINING_SPACING_MARK.toInt() ||
        type == Character.ENCLOSING_MARK.toInt()
}

private fun Char.isJoinedScript(): Boolean =
    this in '\u0300'..'\u036F' ||
        this in '\u0590'..'\u08FF' ||
        this in '\u0900'..'\u0FFF' ||
        this in '\u1000'..'\u109F' ||
        this in '\u1780'..'\u17FF' ||
        this in '\u1CD0'..'\u1CFF' ||
        this in '\uA8E0'..'\uA8FF' ||
        this in '\uFB50'..'\uFDFF' ||
        this in '\uFE70'..'\uFEFF' ||
        this == '\u200C' ||
        this == '\u200D' ||
        isSurrogate()

private const val GROW_MAX_CHARS = 7
private const val GROW_MIN_SOLO_MS = 1_100L
private const val GROW_MIN_SHORT_MS = 1_360L
private const val GROW_SHORT_STEP_MS = 140L
private const val GROW_MIN_FOUR_MS = 1_050L
private const val GROW_MIN_LONG_MS = 900L
private const val GROW_MS_PER_CHAR = 200L

private const val GROW_DECAY_LONG_CHARS = 5
private const val GROW_DECAY_QUICK_MS = 1_200f
private const val GROW_DECAY_QUICK_FLOOR_MS = 800f
private const val GROW_DECAY_LONG = 0.4f
private const val GROW_DECAY_QUICK = 0.3f
private const val GROW_DECAY_QUICK_TINY = 0.1f
private const val GROW_DECAY_MAX = 0.7f

private const val GROW_STAGGER = 0.09f
private const val GROW_SPAN = 1.5f
private const val GROW_IN = 0.25f
private const val GROW_HOLD = 0.30f
private const val GROW_OUT = 0.75f
private const val GROW_REST = 1f
private const val GROW_RAMP_MIN_MS = 400f
private const val GROW_RAMP_MAX_MS = 3_000f
private const val GROW_BASE_SHORT = 0.05f
private const val GROW_BASE_LONG = 0.04f
private const val GROW_SCALE_RANGE = 0.08f
private const val GROW_SCALE_CEILING = 0.1f
private const val GROW_SCALE_TRIM = 0.98f
private const val GROW_SHIFT_EM = 25f / 34f
private const val GROW_BLOOM_FLOOR = 0.35f
private const val GROW_BLOOM_RANGE = 0.45f
private const val GROW_BLOOM_PACE_MS = 1_500f
private const val GROW_BLOOM_PACE_MAX = 1.1f
private const val GROW_BLOOM_SHORT = 0.85f
private const val GROW_BLOOM_LONG = 1.1f
private const val GROW_LIFT_PACE_MS = 2_000f
private const val GROW_LIFT_FLOOR = 0.3f

const val MIN_GAP_MS = 4_000L

val LyricsEntry.isInstrumental: Boolean
    get() {
        val trimmed = text.trim()
        return trimmed.isBlank() ||
            trimmed == "♪" ||
            trimmed == "♪♪" ||
            trimmed == "♪ Instrumental ♪" ||
            trimmed.equals("instrumental", ignoreCase = true) ||
            trimmed.equals("[instrumental]", ignoreCase = true) ||
            trimmed.equals("(instrumental)", ignoreCase = true)
    }

fun List<LyricsEntry>.withInstrumentalGaps(): List<LyricsEntry> {
    if (isEmpty()) return this
    val out = ArrayList<LyricsEntry>(size + 8)
    if (first().time >= MIN_GAP_MS && !first().isInstrumental) {
        out += LyricsEntry(time = 0L, text = "")
    }
    forEachIndexed { index, line ->
        out += line
        val next = getOrNull(index + 1) ?: return@forEachIndexed
        if (line.isInstrumental || next.isInstrumental) return@forEachIndexed

        val lineEnd = if (!line.words.isNullOrEmpty()) {
            (line.words.last().endTime * 1000).toLong()
        } else {
            val estimatedDurationMs = (line.text.length * 120L).coerceIn(2_000L, 4_500L)
            line.time + estimatedDurationMs
        }

        val silence = next.time - lineEnd
        if (silence >= MIN_GAP_MS && lineEnd > line.time && lineEnd < next.time) {
            out += LyricsEntry(time = lineEnd, text = "")
        }
    }
    return out
}

enum class LyricAlignment { Start, End }

val DUET_LANE = 44.dp

private const val GROUP = "group"
private const val OTHER = "other"
private const val GROUP_AGENT = "v1000"
private const val OTHER_AGENT = "v2000"
private const val MOSTLY_RIGHT = 0.85f

fun computeLineAlignments(lines: List<LyricsEntry>): List<LyricAlignment> {
    var left = true
    var lastVoice: String? = null
    var rightward = 0
    var placed = 0

    val sides = lines.map { entry ->
        val rawSinger = entry.agent
        if (rawSinger.isNullOrBlank() || entry.text.isBlank()) return@map LyricAlignment.Start
        val singer = rawSinger.trim()
        val type = when (singer.lowercase()) {
            GROUP_AGENT, "group" -> GROUP
            OTHER_AGENT, "other" -> OTHER
            else -> "person"
        }
        placed += 1
        if (type == GROUP) return@map LyricAlignment.Start

        when {
            lastVoice == null -> left = type != OTHER
            singer != lastVoice -> left = !left
        }
        lastVoice = singer

        if (!left) rightward += 1
        if (left) LyricAlignment.Start else LyricAlignment.End
    }

    if (placed == 0 || rightward.toFloat() / placed < MOSTLY_RIGHT) return sides
    return sides.map {
        if (it == LyricAlignment.Start) LyricAlignment.End else LyricAlignment.Start
    }
}


