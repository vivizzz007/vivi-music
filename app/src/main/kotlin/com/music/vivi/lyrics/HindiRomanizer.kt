/**
 * vivimusic Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.music.vivi.lyrics

/**
 * Strictly offline, rule-based Devanagari (Hindi) romanization engine.
 *
 * Implements full Devanagari consonant/vowel/matra mapping, composed and decomposed nukta
 * handling, conjunct clusters, contextual anusvara assimilation (m before labials, n elsewhere),
 * and Hindi schwa deletion (final & medial Ohala phonological rules) while preserving Latin/English
 * tokens and punctuation in mixed Hinglish lines.
 */
object HindiRomanizer {

    private const val CHANDRABINDU = '\u0901'
    private const val ANUSVARA = '\u0902'
    private const val VISARGA = '\u0903'
    private const val NUKTA = '\u093C'
    private const val AVAGRAHA = '\u093D'
    private const val VIRAMA = '\u094D'
    private const val DANDA = '\u0964'
    private const val DOUBLE_DANDA = '\u0965'
    private const val OM = '\u0950'

    private val INDEPENDENT_VOWELS: Map<Char, String> = mapOf(
        '\u0904' to "a",  // ऄ
        '\u0905' to "a",  // अ
        '\u0906' to "aa", // आ
        '\u0907' to "i",  // इ
        '\u0908' to "ee", // ई
        '\u0909' to "u",  // उ
        '\u090A' to "oo", // ऊ
        '\u090B' to "ri", // ऋ
        '\u090C' to "lri",// ऌ
        '\u090D' to "e",  // ऍ
        '\u090E' to "e",  // ऎ
        '\u090F' to "e",  // ए
        '\u0910' to "ai", // ऐ
        '\u0911' to "o",  // ऑ
        '\u0912' to "o",  // ऒ
        '\u0913' to "o",  // ओ
        '\u0914' to "au", // औ
        '\u0960' to "ri", // ॠ
        '\u0972' to "ae", // ॲ
        '\u0973' to "o",  // ॳ
        '\u0974' to "o",  // ॴ
        '\u0975' to "au", // ॵ
    )

    private val CONSONANTS: Map<Char, String> = mapOf(
        '\u0915' to "k",   // क
        '\u0916' to "kh",  // ख
        '\u0917' to "g",   // ग
        '\u0918' to "gh",  // घ
        '\u0919' to "ng",  // ङ
        '\u091A' to "ch",  // च
        '\u091B' to "chh", // छ
        '\u091C' to "j",   // ज
        '\u091D' to "jh",  // झ
        '\u091E' to "ny",  // ञ
        '\u091F' to "t",   // ट
        '\u0920' to "th",  // ठ
        '\u0921' to "d",   // ड
        '\u0922' to "dh",  // ढ
        '\u0923' to "n",   // ण
        '\u0924' to "t",   // त
        '\u0925' to "th",  // थ
        '\u0926' to "d",   // द
        '\u0927' to "dh",  // ध
        '\u0928' to "n",   // न
        '\u0929' to "n",   // ऩ
        '\u092A' to "p",   // प
        '\u092B' to "ph",  // फ
        '\u092C' to "b",   // ब
        '\u092D' to "bh",  // भ
        '\u092E' to "m",   // म
        '\u092F' to "y",   // य
        '\u0930' to "r",   // र
        '\u0931' to "r",   // ऱ
        '\u0932' to "l",   // ल
        '\u0933' to "l",   // ळ
        '\u0934' to "zh",  // ऴ
        '\u0935' to "v",   // व
        '\u0936' to "sh",  // श
        '\u0937' to "sh",  // ष
        '\u0938' to "s",   // स
        '\u0939' to "h",   // ह
        // Precomposed Nukta consonants
        '\u0958' to "q",   // क़
        '\u0959' to "kh",  // ख़
        '\u095A' to "g",   // ग़
        '\u095B' to "z",   // ज़
        '\u095C' to "d",   // ड़
        '\u095D' to "dh",  // ढ़
        '\u095E' to "f",   // फ़
        '\u095F' to "y",   // य़
    )

    private val NUKTA_OVERRIDES: Map<Char, String> = mapOf(
        '\u0915' to "q",  // क़
        '\u0916' to "kh", // ख़
        '\u0917' to "g",  // ग़
        '\u091C' to "z",  // ज़
        '\u0921' to "d",  // ड़
        '\u0922' to "dh", // ढ़
        '\u092B' to "f",  // फ़
        '\u092F' to "y",  // य़
    )

    private val MATRAS: Map<Char, String> = mapOf(
        '\u093E' to "aa", // ा
        '\u093F' to "i",  // ि
        '\u0940' to "ee", // ी
        '\u0941' to "u",  // ु
        '\u0942' to "oo", // ू
        '\u0943' to "ri", // ृ
        '\u0944' to "ri", // ॄ
        '\u0945' to "e",  // ॅ
        '\u0946' to "e",  // ॆ
        '\u0947' to "e",  // े
        '\u0948' to "ai", // ै
        '\u0949' to "o",  // ॉ
        '\u094A' to "o",  // ॊ
        '\u094B' to "o",  // ो
        '\u094C' to "au", // ौ
        '\u094E' to "e",  // ॎ
        '\u094F' to "au", // ॏ
    )

    private val DIGITS: Map<Char, Char> = mapOf(
        '\u0966' to '0', '\u0967' to '1', '\u0968' to '2', '\u0969' to '3', '\u096A' to '4',
        '\u096B' to '5', '\u096C' to '6', '\u096D' to '7', '\u096E' to '8', '\u096F' to '9',
    )

    private val LABIAL_CONSONANTS = setOf('\u092A', '\u092B', '\u092C', '\u092D', '\u092E') // प फ ब भ म

    // Word-final consonants that keep a final schwa when closing a consonant cluster (e.g. मित्र -> mitra, सत्य -> satya)
    private val FINAL_CLUSTER_SCHWA_KEEPERS = setOf('\u092F', '\u0930', '\u0932', '\u0935', '\u0923') // य र ल व ण

    private data class UnitToken(
        val isConsonant: Boolean,
        val baseChar: Char,
        val roman: String,
        val matraChar: Char? = null,
        val matraRoman: String? = null,
        val hasHalant: Boolean = false,
        val hasAnusvara: Boolean = false,
        val hasChandrabindu: Boolean = false,
        val hasVisarga: Boolean = false,
        val isSpecialFinalSchwaCluster: Boolean = false,
    ) {
        val isBareConsonant: Boolean
            get() = isConsonant && !hasHalant && matraRoman == null

        val hasExplicitVowel: Boolean
            get() = !isConsonant || matraRoman != null

        val hasNasalOrVisarga: Boolean
            get() = hasAnusvara || hasChandrabindu || hasVisarga
    }

    fun hasDevanagari(text: String): Boolean = text.any { isDevanagariChar(it) }

    fun romanize(text: String): String {
        if (text.isBlank() || !hasDevanagari(text)) return text

        val result = StringBuilder(text.length * 2)
        var i = 0
        while (i < text.length) {
            val ch = text[i]
            when {
                isDevanagariWordChar(ch) -> {
                    val start = i
                    while (i < text.length && isDevanagariWordChar(text[i])) {
                        i++
                    }
                    result.append(romanizeWord(text.substring(start, i)))
                }

                ch == DANDA -> {
                    result.append('.')
                    i++
                }

                ch == DOUBLE_DANDA -> {
                    result.append("..")
                    i++
                }

                ch == '\u0970' -> { // Devanagari abbreviation sign ॰
                    result.append('.')
                    i++
                }

                ch in DIGITS -> {
                    result.append(DIGITS[ch]!!)
                    i++
                }

                ch == OM -> {
                    result.append("Om")
                    i++
                }

                else -> {
                    result.append(ch)
                    i++
                }
            }
        }
        return result.toString()
    }

    private fun isDevanagariChar(ch: Char): Boolean =
        ch in '\u0900'..'\u097F' || ch in '\uA8E0'..'\uA8FF'

    private fun isDevanagariWordChar(ch: Char): Boolean {
        if (ch == DANDA || ch == DOUBLE_DANDA || ch == '\u0970' || ch in DIGITS || ch == OM) {
            return false
        }
        return isDevanagariChar(ch) || ch == '\u200C' || ch == '\u200D'
    }

    private fun romanizeWord(rawWord: String): String {
        // Strip zero-width joiners/non-joiners that only affect Devanagari glyph shaping
        val word = rawWord.filter { it != '\u200C' && it != '\u200D' }
        if (word.isEmpty()) return ""

        val tokens = parseWordTokens(word)
        if (tokens.isEmpty()) return ""

        val n = tokens.size
        // Decide inherent schwa ('a') retention for every bare consonant
        val keepSchwa = BooleanArray(n) { false }

        // Pass 1: Initial / single-token / final rules
        for (idx in 0 until n) {
            val tok = tokens[idx]
            if (!tok.isBareConsonant) continue

            keepSchwa[idx] = when {
                // Single-consonant words always keep inherent 'a' (e.g. न -> na)
                n == 1 -> true
                // Word-initial bare consonant always keeps inherent 'a' (e.g. कमल -> kamal)
                idx == 0 -> true
                // Word-final bare consonant drops schwa by default, except Sanskritic clusters
                // ending in य/र/ल/व/ण or त्र/ज्ञ (e.g. मित्र -> mitra, सत्य -> satya)
                idx == n - 1 -> {
                    val prevIsHalant = tokens[idx - 1].hasHalant
                    tok.isSpecialFinalSchwaCluster ||
                        (prevIsHalant && tok.baseChar in FINAL_CLUSTER_SCHWA_KEEPERS)
                }
                else -> true
            }
        }

        // Pass 2: Medial Hindi schwa deletion (right-to-left / left-to-right Ohala rule)
        // A medial bare consonant drops its schwa when:
        //  - Preceded by an open vowel (not a halant cluster, not a nasal/visarga coda, and not an already-deleted schwa)
        //  - Not carrying a nasal/visarga itself
        //  - Followed by a syllable that has an audible vowel (explicit vowel or retained schwa)
        //    and is not starting a consonant cluster (next.hasHalant == false)
        for (idx in 1 until n - 1) {
            val tok = tokens[idx]
            if (!tok.isBareConsonant || !keepSchwa[idx]) continue
            if (tok.hasNasalOrVisarga) continue

            val prev = tokens[idx - 1]
            val next = tokens[idx + 1]

            val prevHasAudibleOpenVowel =
                !prev.hasHalant &&
                    !prev.hasNasalOrVisarga &&
                    (prev.hasExplicitVowel || keepSchwa[idx - 1])

            // Special handling for 4+ syllable patterns like धड़कन (dhadkan), बचपन (bachpan), मतलब (matlab):
            // if next is a bare consonant whose own follower is a dropped word-final consonant,
            // next retains its schwa, making idx eligible to delete its schwa.
            val nextHasAudibleVowel =
                !next.hasHalant && (next.hasExplicitVowel || keepSchwa[idx + 1])

            if (prevHasAudibleOpenVowel && nextHasAudibleVowel) {
                keepSchwa[idx] = false
            }
        }

        // Render tokens to Latin string
        val sb = StringBuilder(word.length * 2)
        for (idx in 0 until n) {
            val tok = tokens[idx]
            val isLast = idx == n - 1

            sb.append(tok.roman)

            if (tok.isConsonant) {
                val matra = tok.matraRoman
                if (matra != null) {
                    val renderedMatra = when {
                        // In natural Hinglish, word-final ा in multi-syllable words reads cleanly as 'a'
                        // (e.g. मेरा -> mera, करना -> karna, दुनिया -> duniya), while single-syllable
                        // words keep 'aa' (e.g. जा -> jaa, हाँ -> haan, माँ -> maa)
                        tok.matraChar == '\u093E' && isLast && n > 1 && !tok.hasChandrabindu && !tok.hasAnusvara -> "a"
                        // Word-final ी reads cleanly as 'i' (e.g. तेरी -> teri, ज़िंदगी -> zindagi, भी -> bhi)
                        tok.matraChar == '\u0940' && isLast && !(n == 1 && tok.baseChar == '\u091C') -> "i"
                        // Word-final ू in single-syllable तू -> tu
                        tok.matraChar == '\u0942' && isLast && n == 1 && !tok.hasChandrabindu -> "u"
                        else -> matra
                    }
                    sb.append(renderedMatra)
                } else if (!tok.hasHalant && keepSchwa[idx]) {
                    sb.append('a')
                }
            }

            if (tok.hasAnusvara) {
                val nextConsonant = tokens.getOrNull(idx + 1)?.takeIf { it.isConsonant }?.baseChar
                sb.append(if (nextConsonant != null && nextConsonant in LABIAL_CONSONANTS) 'm' else 'n')
            }
            if (tok.hasChandrabindu) {
                // Suppress redundant 'n' only for standalone माँ -> maa; keep 'n' for हाँ -> haan, चाँद -> chaand, हूँ -> hoon
                if (!(n == 1 && tok.baseChar == '\u092E' && tok.matraChar == '\u093E')) {
                    sb.append('n')
                }
            }
            if (tok.hasVisarga) {
                sb.append('h')
            }
        }

        return sb.toString()
    }

    private fun parseWordTokens(word: String): List<UnitToken> {
        val tokens = mutableListOf<UnitToken>()
        var i = 0
        val len = word.length

        while (i < len) {
            val ch = word[i]

            if (ch == AVAGRAHA || ch == NUKTA) {
                i++
                continue
            }

            // Independent vowel
            val independentVowel = INDEPENDENT_VOWELS[ch]
            if (independentVowel != null) {
                i++
                var hasAnusvara = false
                var hasChandrabindu = false
                var hasVisarga = false
                while (i < len) {
                    when (word[i]) {
                        ANUSVARA -> { hasAnusvara = true; i++ }
                        CHANDRABINDU -> { hasChandrabindu = true; i++ }
                        VISARGA -> { hasVisarga = true; i++ }
                        else -> break
                    }
                }
                tokens.add(
                    UnitToken(
                        isConsonant = false,
                        baseChar = ch,
                        roman = independentVowel,
                        hasAnusvara = hasAnusvara,
                        hasChandrabindu = hasChandrabindu,
                        hasVisarga = hasVisarga,
                    )
                )
                continue
            }

            // Consonant (including special conjuncts क्ष, त्र, ज्ञ, श्र and decomposed nukta)
            val baseRoman = CONSONANTS[ch]
            if (baseRoman != null) {
                var roman: String = baseRoman
                var baseChar: Char = ch
                var isSpecialFinalSchwaCluster = false

                // Check 3-char standard conjuncts: क्ष, त्र, ज्ञ, श्र
                if (i + 2 < len && word[i + 1] == VIRAMA) {
                    val second = word[i + 2]
                    val conjunct = when {
                        ch == '\u0915' && second == '\u0937' -> "ksh" to false // क्ष
                        ch == '\u0924' && second == '\u0930' -> "tr" to true   // त्र
                        ch == '\u091C' && second == '\u091E' -> "gy" to true   // ज्ञ
                        ch == '\u0936' && second == '\u0930' -> "shr" to false // श्र
                        else -> null
                    }
                    if (conjunct != null) {
                        roman = conjunct.first
                        baseChar = second
                        isSpecialFinalSchwaCluster = conjunct.second
                        i += 3
                    } else {
                        i++
                    }
                } else {
                    i++
                }

                // Consume decomposed nukta immediately following a consonant
                if (i < len && word[i] == NUKTA) {
                    val nuktaOverride = NUKTA_OVERRIDES[ch]
                    if (nuktaOverride != null) {
                        roman = nuktaOverride
                    }
                    i++
                }

                var hasHalant = false
                var matraChar: Char? = null
                var matraRoman: String? = null
                var hasAnusvara = false
                var hasChandrabindu = false
                var hasVisarga = false

                while (i < len) {
                    val next = word[i]
                    when {
                        next == VIRAMA -> {
                            hasHalant = true
                            i++
                            break
                        }

                        next in MATRAS -> {
                            matraChar = next
                            matraRoman = MATRAS[next]
                            i++
                        }

                        next == ANUSVARA -> {
                            hasAnusvara = true
                            i++
                        }

                        next == CHANDRABINDU -> {
                            hasChandrabindu = true
                            i++
                        }

                        next == VISARGA -> {
                            hasVisarga = true
                            i++
                        }

                        next == NUKTA -> {
                            i++
                        }

                        else -> break
                    }
                }

                tokens.add(
                    UnitToken(
                        isConsonant = true,
                        baseChar = baseChar,
                        roman = roman,
                        matraChar = matraChar,
                        matraRoman = matraRoman,
                        hasHalant = hasHalant,
                        hasAnusvara = hasAnusvara,
                        hasChandrabindu = hasChandrabindu,
                        hasVisarga = hasVisarga,
                        isSpecialFinalSchwaCluster = isSpecialFinalSchwaCluster,
                    )
                )
                continue
            }

            // Standalone modifier or unrecognized Devanagari sign: skip gracefully
            i++
        }

        return tokens
    }
}
