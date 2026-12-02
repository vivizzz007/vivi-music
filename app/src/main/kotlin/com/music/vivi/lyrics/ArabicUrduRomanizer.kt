/**
 * vivimusic Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.music.vivi.lyrics

import java.text.Normalizer

/**
 * Pure offline, rule-based Arabic, Urdu, and Punjabi (Shahmukhi) lyric romanization engine.
 *
 * Combines curated dialectal & poetic lexicons, typed morphological verb conjugation,
 * contextual homograph disambiguation, Arabic proclitic/enclitic decomposition, and
 * syllable-aware phonological rules with zero network calls.
 */
object ArabicUrduRomanizer {

    // Arabic & Urdu diacritic code points
    private const val FATHATAN = '\u064B'
    private const val DAMMATAN = '\u064C'
    private const val KASRATAN = '\u064D'
    private const val FATHA = '\u064E'
    private const val DAMMA = '\u064F'
    private const val KASRA = '\u0650'
    private const val SHADDA = '\u0651'
    private const val SUKUN = '\u0652'
    private const val MADDAH_ABOVE = '\u0653'
    private const val HAMZA_ABOVE = '\u0654'
    private const val HAMZA_BELOW = '\u0655'
    private const val SUBSCRIPT_ALEF = '\u0656'
    private const val INVERTED_DAMMA = '\u0657'
    private const val DAGGER_ALEF = '\u0670'
    private const val TATWEEL = '\u0640'
    private const val DO_CHASHMI_HE = '\u06BE'

    // Strong Urdu-exclusive characters never used in standard Arabic
    private val STRONG_URDU_CHARS = setOf(
        'ٹ', 'ڈ', 'ڑ', 'ں', 'ہ', 'ۂ', 'ۃ', 'ھ', 'ے', 'ۓ', '۔'
    )

    // Perso-Urdu characters common in Urdu/Punjabi
    private val PERSO_URDU_CHARS = setOf(
        'پ', 'چ', 'ژ', 'گ', 'ک', 'ی'
    )

    // Strong Arabic-exclusive orthography characters (rare/absent in Urdu text)
    private val STRONG_ARABIC_CHARS = setOf(
        'ة', 'ى', 'ٱ', FATHATAN, DAMMATAN, KASRATAN
    )

    // Arabic keyboard variants that occasionally appear in imported Urdu LRC files
    private val ARABIC_KEYBOARD_CHARS = setOf('ك', 'ي')

    // Arabic sun letters (Huruf ash-Shamsiyya) that assimilate the 'l' of definite article ال
    private val ARABIC_SUN_LETTERS: Map<Char, String> = mapOf(
        'ت' to "t", 'ث' to "th", 'د' to "d", 'ذ' to "dh",
        'ر' to "r", 'ز' to "z", 'س' to "s", 'ش' to "sh",
        'ص' to "s", 'ض' to "d", 'ط' to "t", 'ظ' to "z",
        'ل' to "l", 'ن' to "n"
    )

    private val ARABIC_BASE_MAP: Map<Char, String> = mapOf(
        'ب' to "b", 'ت' to "t", 'ث' to "th", 'ج' to "j", 'ح' to "h",
        'خ' to "kh", 'د' to "d", 'ذ' to "dh", 'ر' to "r", 'ز' to "z",
        'س' to "s", 'ش' to "sh", 'ص' to "s", 'ض' to "d", 'ط' to "t",
        'ظ' to "z", 'ع' to "'", 'غ' to "gh", 'ف' to "f", 'ق' to "q",
        'ك' to "k", 'ک' to "k", 'ل' to "l", 'م' to "m", 'ن' to "n",
        'ه' to "h", 'ہ' to "h", 'ھ' to "h", 'و' to "w", 'ي' to "y",
        'ی' to "y", 'پ' to "p", 'چ' to "ch", 'ژ' to "zh", 'گ' to "g",
        'ء' to "'", 'أ' to "a", 'إ' to "i", 'آ' to "aa", 'ٱ' to "a",
        'ؤ' to "u", 'ئ' to "i", 'ا' to "a", 'ى' to "a", 'ة' to "ah"
    )

    private val URDU_ASPIRATED_MAP: Map<Char, String> = mapOf(
        'ب' to "bh", 'پ' to "ph", 'ت' to "th", 'ٹ' to "th",
        'ج' to "jh", 'چ' to "chh", 'د' to "dh", 'ڈ' to "dh",
        'ر' to "rh", 'ڑ' to "rh", 'ک' to "kh", 'ك' to "kh",
        'گ' to "gh", 'ل' to "lh", 'م' to "mh", 'ن' to "nh",
        'و' to "wh", 'ی' to "yh"
    )

    private val URDU_BASE_MAP: Map<Char, String> = mapOf(
        'ب' to "b", 'پ' to "p", 'ت' to "t", 'ٹ' to "t", 'ث' to "s",
        'ج' to "j", 'چ' to "ch", 'ح' to "h", 'خ' to "kh", 'د' to "d",
        'ڈ' to "d", 'ذ' to "z", 'ر' to "r", 'ڑ' to "r", 'ز' to "z",
        'ژ' to "zh", 'س' to "s", 'ش' to "sh", 'ص' to "s", 'ض' to "z",
        'ط' to "t", 'ظ' to "z", 'ع' to "a", 'غ' to "gh", 'ف' to "f",
        'ق' to "q", 'ک' to "k", 'ك' to "k", 'گ' to "g", 'ل' to "l",
        'م' to "m", 'ن' to "n", 'ں' to "n", 'و' to "w", 'ہ' to "h",
        'ه' to "h", 'ھ' to "h", 'ۃ' to "t", 'ة' to "t", 'ی' to "y",
        'ي' to "y", 'ے' to "e", 'ۓ' to "ye", 'ۂ' to "e", 'ى' to "a",
        'ء' to "'", 'أ' to "a", 'إ' to "i", 'آ' to "aa", 'ٱ' to "a",
        'ؤ' to "o", 'ئ' to "i", 'ا' to "a"
    )

    private val ARABIC_DIGITS_MAP: Map<Char, Char> = mapOf(
        '٠' to '0', '١' to '1', '٢' to '2', '٣' to '3', '٤' to '4',
        '٥' to '5', '٦' to '6', '٧' to '7', '٨' to '8', '٩' to '9',
        '۰' to '0', '۱' to '1', '۲' to '2', '۳' to '3', '۴' to '4',
        '۵' to '5', '۶' to '6', '۷' to '7', '۸' to '8', '۹' to '9'
    )

    private val ARABIC_PUNCTUATION_MAP: Map<Char, Char> = mapOf(
        '،' to ',', '؛' to ';', '؟' to '?', '۔' to '.'
    )

    private val ARABIC_VOWEL_CARRIERS = setOf('ا', 'أ', 'إ', 'آ', 'ٱ', 'ى', 'و', 'ي', 'ی', 'ة', 'ء', 'ؤ', 'ئ')
    private val URDU_VOWEL_CARRIERS = setOf('ا', 'آ', 'ٱ', 'و', 'ی', 'ي', 'ے', 'ۓ', 'ہ', 'ه', 'ۂ', 'ئ', 'ؤ', 'ء')
    private val VOWEL_START_GLIDES = setOf('ا', 'آ', 'ٱ', 'و', 'ی', 'ي', 'ے', 'ۓ', 'ہ', 'ه', 'ۂ', 'ئ', 'ؤ', 'ء')

    // Context tokens for resolving high-frequency Urdu/Punjabi homographs (بن، میں، تو، دکھ)
    private val BIN_PREV_WORDS = setOf("میرے", "تیرے", "ہمارے", "تمہارے", "اپنے", "جس", "کس", "اس", "ان", "کے", "سب")
    private val BIN_NEXT_WORDS = setOf("میرے", "تیرے", "تمہارے", "ہمارے", "کہے", "بولے", "بتائے", "سنے", "سوچے", "سمجھے", "جانے", "کیے", "دیکھے", "چاہے", "پائے")

    private val MAIN_SUBJECT_NEXT_WORDS = setOf(
        "ہوں", "نے", "بھی", "تو", "ہی", "خود", "نہیں", "آیا", "آئی", "آؤں", "جاؤں",
        "کروں", "کری", "گرنے", "گم", "لاپتہ", "تیرا", "میرا", "تمہارا", "اور", "بنا", "بن",
        "بنیا", "رہوں", "سنوں", "بولوں", "پھرتا", "پھردا", "بیٹھا", "کھڑا",
    )
    private val MAIN_CLAUSE_OPENERS = setOf(
        "اور", "لیکن", "مگر", "پر", "کہ", "کیا", "کیونکہ", "جب", "تب", "اب", "پھر",
        "نہ", "ہاں", "تو", "دا", "دی", "دے", "جانا", "کاش", "شاید", "گر", "اگر",
    )

    private val TU_NEXT_WORDS = setOf(
        "ہی", "نے", "میرا", "میری", "میرے", "بھی", "کہ", "آ", "جا", "بتا", "سن", "دیکھ",
        "سنبھال", "کرتا", "کرتی", "کرتے", "چکدا", "چکدی", "چکدے", "ہوندا", "ہوندی",
        "لاندا", "لاندی", "ہو", "تھا", "تھی", "تھے", "ہے", "نہیں", "گیا", "گئی",
    )
    private val TU_TRAILING_VERB_PREV = setOf(
        "ہوندی", "لاندی", "آیا", "آئی", "گیا", "گئی", "کرتی", "کرتا", "سونیا", "سونئے", "سوہنیا", "سوہنئے",
    )
    private val DIKH_NEXT_WORDS = setOf(
        "جائے", "جائیں", "جا", "گیا", "گئی", "گئے", "رہا", "رہی", "رہے", "دے", "دیا", "دی", "پڑا", "پڑے",
    )

    fun isArabicScriptChar(c: Char): Boolean =
        c in '\u0600'..'\u06FF' ||
            c in '\u0750'..'\u077F' ||
            c in '\u08A0'..'\u08FF' ||
            c in '\uFB50'..'\uFDFF' ||
            c in '\uFE70'..'\uFEFF'

    fun isArabicLetter(c: Char): Boolean {
        if (!isArabicScriptChar(c)) return false
        if (c in ARABIC_DIGITS_MAP || c in ARABIC_PUNCTUATION_MAP) return false
        if (isDiacritic(c) || c == TATWEEL) return false
        return Character.isLetter(c)
    }

    fun hasArabicScript(text: String): Boolean = text.any { isArabicLetter(it) }

    /**
     * Classifies whether [text] is Urdu/Punjabi (Shahmukhi) rather than Arabic,
     * optionally using [defaultIsUrdu] as a song-level prior when a short line is ambiguous.
     */
    fun classifyIsUrdu(text: String, defaultIsUrdu: Boolean = false): Boolean {
        if (!hasArabicScript(text)) return false
        val normalized = normalizePresentationForms(text)

        var strongUrdu = 0
        var persoUrdu = 0
        var strongArabic = 0
        var arabicKeyboard = 0
        for (c in normalized) {
            when (c) {
                in STRONG_URDU_CHARS -> strongUrdu++
                in PERSO_URDU_CHARS -> persoUrdu++
                in STRONG_ARABIC_CHARS -> strongArabic++
                in ARABIC_KEYBOARD_CHARS -> arabicKeyboard++
            }
        }

        val tokens = extractScriptTokens(normalized)
        var urduScore = strongUrdu * 6 + persoUrdu * 2
        var arabicScore = strongArabic * 5 + arabicKeyboard * 2

        for (rawToken in tokens) {
            val bare = stripDiacritics(rawToken)
            val urduBare = normalizeUrduKeyboardVariants(bare)
            if (urduBare in UrduRomanizationLexicon.INDICATOR_WORDS ||
                urduBare in UrduRomanizationLexicon.EXACT_WORDS ||
                UrduRomanizationLexicon.conjugateVerb(urduBare) != null
            ) {
                urduScore += 3
            }
            if (bare in ArabicRomanizationLexicon.INDICATOR_WORDS ||
                bare in ArabicRomanizationLexicon.EXACT_WORDS
            ) {
                arabicScore += 3
            }
            if (bare.startsWith("ال") && bare.length >= 4 && urduBare !in UrduRomanizationLexicon.EXACT_WORDS) {
                arabicScore += 3
            }
        }

        return when {
            strongUrdu > 0 && strongArabic == 0 && urduScore >= arabicScore -> true
            strongArabic > 0 && strongUrdu == 0 && arabicScore >= urduScore -> false
            urduScore > arabicScore -> true
            arabicScore > urduScore -> false
            else -> defaultIsUrdu
        }
    }

    fun isUrdu(text: String): Boolean = classifyIsUrdu(text, defaultIsUrdu = false)

    fun isArabic(text: String): Boolean = hasArabicScript(text) && !isUrdu(text)

    /**
     * Offline rule-based romanization for Arabic text.
     */
    fun romanizeArabic(text: String): String {
        if (text.isBlank() || !hasArabicScript(text)) return text
        val normalized = normalizePresentationForms(text)
        return transliterateSegmented(normalized) { _, word, _ ->
            transliterateArabicWord(word)
        }
    }

    /**
     * Offline rule-based romanization for Urdu & Punjabi (Shahmukhi) text.
     */
    fun romanizeUrdu(text: String): String {
        if (text.isBlank() || !hasArabicScript(text)) return text
        val normalized = normalizePresentationForms(text)
        return transliterateSegmented(normalized) { prevBare, word, nextBare ->
            transliterateUrduWord(word, prevBare, nextBare)
        }
    }

    private fun isDiacritic(c: Char): Boolean =
        c in '\u064B'..'\u065F' || c == DAGGER_ALEF || c in '\u0610'..'\u061A'

    private fun stripDiacritics(word: String): String = buildString(word.length) {
        for (c in word) {
            if (!isDiacritic(c) && c != TATWEEL && c != '\u200C' && c != '\u200D') append(c)
        }
    }

    private fun normalizeUrduKeyboardVariants(word: String): String = buildString(word.length) {
        for (c in word) {
            append(
                when (c) {
                    'ك' -> 'ک'
                    'ي' -> 'ی'
                    'ه' -> 'ہ'
                    else -> c
                }
            )
        }
    }

    private fun hasExplicitHarakat(word: String): Boolean = word.any {
        it == FATHA || it == DAMMA || it == KASRA ||
            it == FATHATAN || it == DAMMATAN || it == KASRATAN ||
            it == SUKUN || it == DAGGER_ALEF
    }

    private fun normalizePresentationForms(text: String): String {
        val sb = StringBuilder(text.length)
        for (c in text) {
            when {
                c == '\uFDF2' -> sb.append("الله")
                c in '\uFB50'..'\uFDFF' || c in '\uFE70'..'\uFEFF' -> {
                    sb.append(Normalizer.normalize(c.toString(), Normalizer.Form.NFKC))
                }
                else -> sb.append(c)
            }
        }
        return sb.toString()
    }

    private fun extractScriptTokens(text: String): List<String> {
        val tokens = mutableListOf<String>()
        val current = StringBuilder()
        for (c in text) {
            if (isArabicLetter(c) || isDiacritic(c)) {
                current.append(c)
            } else if (current.isNotEmpty()) {
                tokens.add(current.toString())
                current.setLength(0)
            }
        }
        if (current.isNotEmpty()) tokens.add(current.toString())
        return tokens
    }

    private fun transliterateSegmented(
        text: String,
        wordConverter: (prevBare: String?, word: String, nextBare: String?) -> String,
    ): String {
        val segments = mutableListOf<Pair<Boolean, String>>() // isScriptToken to text
        val tokenBareKeys = mutableListOf<String>()
        val tokenSegmentIndices = mutableListOf<Int>()

        val current = StringBuilder()
        var currentIsToken = false

        fun flush() {
            if (current.isEmpty()) return
            val s = current.toString()
            if (currentIsToken) {
                tokenSegmentIndices.add(segments.size)
                tokenBareKeys.add(normalizeUrduKeyboardVariants(stripDiacritics(s)))
            }
            segments.add(currentIsToken to s)
            current.setLength(0)
        }

        for (c in text) {
            if (c == TATWEEL || c == '\u200C' || c == '\u200D') continue
            val isTokenChar = isArabicLetter(c) || isDiacritic(c)
            if (current.isNotEmpty() && isTokenChar != currentIsToken) {
                flush()
            }
            currentIsToken = isTokenChar
            if (isTokenChar) {
                current.append(c)
            } else {
                val digit = ARABIC_DIGITS_MAP[c]
                val punct = ARABIC_PUNCTUATION_MAP[c]
                current.append(digit ?: punct ?: c)
            }
        }
        flush()

        val resolved = Array<String?>(segments.size) { null }
        for (k in tokenSegmentIndices.indices) {
            val segIdx = tokenSegmentIndices[k]
            val prevBare = tokenBareKeys.getOrNull(k - 1)
            val nextBare = tokenBareKeys.getOrNull(k + 1)
            resolved[segIdx] = wordConverter(prevBare, segments[segIdx].second, nextBare)
        }

        val out = StringBuilder(text.length + 16)
        for (i in segments.indices) {
            out.append(resolved[i] ?: segments[i].second)
        }
        return out.toString()
    }

    private fun transliterateArabicWord(rawWord: String): String {
        val clean = rawWord.filterNot { it == TATWEEL || it == '\u200C' || it == '\u200D' }
        if (clean.isEmpty()) return ""

        val bare = stripDiacritics(clean)
        val voweled = hasExplicitHarakat(clean)

        if (!voweled) {
            lookupArabicWithAffixes(bare)?.let { return it }
        }

        val sb = StringBuilder(clean.length * 2)
        var startIndex = 0

        // Handle attached proclitics + definite article: والـ, بالـ, فالـ, كالـ, للـ
        if (bare.length >= 4 && bare.startsWith("لل")) {
            val afterPrefix = bare.substring(2)
            val sun = ARABIC_SUN_LETTERS[afterPrefix.firstOrNull()]
            sb.append(if (sun != null) "li$sun-" else "lil-")
            startIndex = advancePastBaseLetters(clean, 2)
        } else if (bare.length >= 5 && bare[0] in setOf('و', 'ف', 'ب', 'ك') && bare[1] == 'ا' && bare[2] == 'ل') {
            val proclitic = procliticPrefix(bare[0])
            sb.append(proclitic)
            val afterAl = bare.substring(3)
            val sun = ARABIC_SUN_LETTERS[afterAl.firstOrNull()]
            sb.append(if (sun != null) "a$sun-" else "al-")
            startIndex = advancePastBaseLetters(clean, 3)
        } else if (bare.length >= 4 && (bare.startsWith("ال") || bare.startsWith("أل"))) {
            val afterAl = bare.substring(2)
            val sun = ARABIC_SUN_LETTERS[afterAl.firstOrNull()]
            sb.append(if (sun != null) "a$sun-" else "al-")
            startIndex = advancePastBaseLetters(clean, 2)
        }

        val remainingRaw = clean.substring(startIndex)
        val remainingBare = stripDiacritics(remainingRaw)
        if (!voweled && startIndex > 0 && remainingBare.isNotEmpty()) {
            lookupArabicWithAffixes(remainingBare)?.let {
                sb.append(it)
                return sb.toString()
            }
        }

        val letters = parseLetterUnits(remainingRaw)
        if (letters.isEmpty()) return sb.toString()

        val egyptianDotlessYa = !voweled && remainingBare !in ArabicRomanizationLexicon.MSA_ALIF_MAQSURA_WORDS &&
            (remainingBare.endsWith("نى") || remainingBare.endsWith("تى") ||
                remainingBare.endsWith("كى") || remainingBare.endsWith("لى") ||
                remainingBare.endsWith("بى") || remainingBare.endsWith("مى") ||
                remainingBare.endsWith("حى") || remainingBare.endsWith("دى"))

        // Recognize unvoweled standalone Fa'il active participle (C1 + ا + C2 + C3), avoiding pronoun-suffixed verbs
        val lastBase = letters.lastOrNull()?.base
        val isActiveParticiple = !voweled && letters.size == 4 &&
            letters[1].base == 'ا' &&
            letters[0].base !in ARABIC_VOWEL_CARRIERS &&
            letters[2].base !in ARABIC_VOWEL_CARRIERS &&
            letters[3].base !in ARABIC_VOWEL_CARRIERS &&
            lastBase !in setOf('ك', 'ه', 'ي', 'ى', 'ن')

        var consonantsSinceVowel = 0

        for (i in letters.indices) {
            val unit = letters[i]
            val c = unit.base
            val isFirst = i == 0
            val isFirstWordChar = i == 0 && startIndex == 0
            val isLast = i == letters.lastIndex
            val prev = letters.getOrNull(i - 1)
            val next = letters.getOrNull(i + 1)

            // Silent trailing alif after fathatan (e.g. شُكْراً -> shukran)
            if (isLast && (c == 'ا' || c == 'ى') && unit.vowel == null && prev?.rawVowelChar == FATHATAN) {
                continue
            }

            // Silent alif al-wiqaya after plural verb ending -وا / ـُوا (e.g. قالوا -> qalu)
            val isPluralWawEnd = letters.size >= 4 &&
                i == letters.lastIndex - 1 &&
                c == 'و' &&
                next?.base == 'ا' &&
                next.vowel == null &&
                prev != null
            if (isLast && c == 'ا' && unit.vowel == null &&
                (prev?.rawVowelChar == DAMMA || (letters.size >= 4 && prev?.base == 'و' && letters.getOrNull(i - 2)?.base != null))
            ) {
                continue
            }

            // Explicit harakat matching mater lectionis (ِ + ي, ُ + و, َ + ا)
            val absorbsPrevVowel = unit.vowel == null && !unit.hasShadda && !unit.hasSukun && (
                (c in setOf('ي', 'ی') && prev?.rawVowelChar == KASRA) ||
                    (c == 'و' && prev?.rawVowelChar == DAMMA && next?.base != 'ا') ||
                    ((c == 'ا' || c == 'ى') && prev?.rawVowelChar == FATHA && isLast)
                )
            if (absorbsPrevVowel) {
                consonantsSinceVowel = 0
                continue
            }

            val nextBreaksLongVowel = next != null &&
                next.base in setOf('ا', 'آ', 'ة', 'و', 'ي', 'ی', 'ى', 'أ', 'إ', 'ئ', 'ؤ')

            val mapped = when (c) {
                'ا', 'ٱ' -> if (isFirst && unit.vowel != null) "" else "a"
                'أ', 'إ' -> when {
                    unit.vowel != null -> if (isFirst) "" else "'"
                    isFirst -> if (c == 'إ') "i" else "a"
                    else -> "'"
                }
                'آ' -> "aa"
                'ى' -> if (isLast && egyptianDotlessYa) "i" else "a"
                'ة' -> if (isLast) "ah" else "at"
                'و' -> when {
                    isPluralWawEnd -> "u"
                    !isFirst && unit.vowel == null && !unit.hasShadda && !unit.hasSukun &&
                        !nextBreaksLongVowel && consonantsSinceVowel > 0 -> "u"
                    else -> "w"
                }
                'ي', 'ی' -> {
                    val actsAsVowel = !isFirst && unit.vowel == null && !unit.hasShadda && !unit.hasSukun &&
                        !nextBreaksLongVowel && consonantsSinceVowel > 0
                    if (actsAsVowel) "i" else "y"
                }
                'ع' -> when {
                    isFirst && unit.vowel != null -> if (isFirstWordChar) "" else "'"
                    isFirstWordChar -> "a"
                    else -> "'"
                }
                else -> ARABIC_BASE_MAP[c] ?: c.toString()
            }

            val isVowelEmission = mapped in setOf("a", "aa", "i", "u") || mapped.isEmpty()

            if (unit.hasShadda && mapped.isNotEmpty() && !isVowelEmission) {
                sb.append(doubleConsonant(mapped))
            } else {
                sb.append(mapped)
            }

            if (isVowelEmission) {
                consonantsSinceVowel = 0
            } else {
                consonantsSinceVowel++
            }

            if (unit.vowel != null) {
                sb.append(unit.vowel)
                consonantsSinceVowel = 0
            } else if (!unit.hasSukun && !isVowelEmission && !isLast) {
                if (isActiveParticiple && i == 2) {
                    sb.append('e')
                    consonantsSinceVowel = 0
                } else {
                    val nextIsLongVowel = next != null && (
                        next.base == 'ا' || next.base == 'ى' || next.base == 'آ' ||
                            (next.base == 'و' && !next.hasShadda && letters.getOrNull(i + 2)?.base !in ARABIC_VOWEL_CARRIERS) ||
                            (next.base == 'ي' && !next.hasShadda && letters.getOrNull(i + 2)?.base !in ARABIC_VOWEL_CARRIERS)
                        )
                    if (!nextIsLongVowel && next != null && next.base != 'ة') {
                        val isTwoConsonantRoot = letters.size == 2 && isFirst && next.base !in ARABIC_VOWEL_CARRIERS
                        val isPenultimateRootC = letters.size == 3 && i == 1 && next.base !in ARABIC_VOWEL_CARRIERS
                        if (consonantsSinceVowel >= 2 || (isFirst && letters.size >= 3) || isTwoConsonantRoot || isPenultimateRootC) {
                            sb.append('a')
                            consonantsSinceVowel = 0
                        }
                    }
                }
            }
        }

        return cleanTransliteratedWord(sb.toString())
    }

    private fun lookupArabicWithAffixes(bare: String): String? {
        ArabicRomanizationLexicon.EXACT_WORDS[bare]?.let { return it }

        // Single-letter proclitics (و/ف/ب/ك/ل) on lexicon stems
        if (bare.length >= 4 && bare[0] in setOf('و', 'ف', 'ب', 'ك', 'ل')) {
            val stem = bare.substring(1)
            ArabicRomanizationLexicon.EXACT_WORDS[stem]?.let { return procliticPrefix(bare[0]) + it }
        }

        // Enclitic pronoun suffix decomposition on stems >= 4 letters
        val enclitics = listOf(
            "ني" to "ni", "نى" to "ni",
            "كم" to "kum", "هم" to "hum",
            "ها" to "ha", "نا" to "na",
            "ك" to "ak", "ه" to "uh",
            "ي" to "i", "ى" to "i",
        )
        for ((suffix, latinSuffix) in enclitics) {
            if (bare.length > suffix.length + 2 && bare.endsWith(suffix)) {
                if ((suffix == "ى" || suffix == "ي") && bare in ArabicRomanizationLexicon.MSA_ALIF_MAQSURA_WORDS) {
                    continue
                }
                val root = bare.removeSuffix(suffix)
                val hit = ArabicRomanizationLexicon.EXACT_WORDS[root]
                    ?: ArabicRomanizationLexicon.EXACT_WORDS[root + 'ة']
                    ?: if (root.endsWith('ت')) ArabicRomanizationLexicon.EXACT_WORDS[root.dropLast(1) + 'ة'] else null
                if (hit != null) {
                    val base = when {
                        hit.endsWith("ah") -> hit.dropLast(2) + "et"
                        (latinSuffix == "i" || latinSuffix == "ak" || latinSuffix == "uh") && hit.endsWith("a") -> hit.dropLast(1)
                        else -> hit
                    }
                    return base + latinSuffix
                }
                if (root.length >= 4 && root[0] in setOf('و', 'ف', 'ب', 'ك', 'ل')) {
                    val inner = root.substring(1)
                    ArabicRomanizationLexicon.EXACT_WORDS[inner]?.let { hitInner ->
                        val base = if (hitInner.endsWith("ah")) hitInner.dropLast(2) + "et" else hitInner
                        return procliticPrefix(root[0]) + base + latinSuffix
                    }
                }
            }
        }
        return null
    }

    private fun procliticPrefix(c: Char): String = when (c) {
        'و' -> "wa-"
        'ف' -> "fa-"
        'ب' -> "bi-"
        'ك' -> "ka-"
        else -> "li-"
    }

    private fun transliterateUrduWord(
        rawWord: String,
        prevBare: String? = null,
        nextBare: String? = null,
    ): String {
        val clean = rawWord.filterNot { it == TATWEEL || it == '\u200C' || it == '\u200D' }
        if (clean.isEmpty()) return ""

        val bare = stripDiacritics(clean)
        val urduBare = normalizeUrduKeyboardVariants(bare)
        val hasIzafat = clean.endsWith(KASRA) && bare.length >= 2

        resolveUrduContextOverride(prevBare, urduBare, nextBare)?.let { hit ->
            return if (hasIzafat) "$hit-e" else hit
        }

        matchUrduLexiconWithInflection(urduBare, hasIzafat)?.let { return it }

        if (!hasExplicitHarakat(clean)) {
            // Compound prefixes: بے (be-), نا (naa-), ہم (hum-), بد (bad-), خوش (khush-)
            tryUrduCompoundPrefix(clean, urduBare, hasIzafat)?.let { return it }

            // Hamza-e-izafat ending in ۂ (\u06C2), e.g., نغمۂ -> naghma-e
            if (urduBare.endsWith('ۂ') && urduBare.length >= 3) {
                val baseAsHe = urduBare.dropLast(1) + 'ہ'
                val stem = UrduRomanizationLexicon.EXACT_WORDS[baseAsHe] ?: transliterateUrduUnits(baseAsHe)
                return "$stem-e"
            }

            // Explicit izafat -ائے / -وئے ONLY for nouns (verbs already match VERB_ROOTS/EXACT_WORDS as -ye)
            if (urduBare.endsWith("ئے") && urduBare.length >= 4) {
                val stemWithoutHamzaYe = urduBare.dropLast(2)
                if (stemWithoutHamzaYe.endsWith('ا') || stemWithoutHamzaYe.endsWith('و')) {
                    val stem = transliterateUrduUnits(stemWithoutHamzaYe)
                    return if (stem.endsWith("ye")) stem else "${stem}ye"
                }
            }
        }

        return transliterateUrduUnits(clean)
    }

    private fun resolveUrduContextOverride(
        prevBare: String?,
        bare: String,
        nextBare: String?,
    ): String? = when (bare) {
        "بن" -> {
            if (prevBare in BIN_PREV_WORDS || nextBare in BIN_NEXT_WORDS) "bin" else "ban"
        }
        "میں" -> {
            val prevIsFirstPersonVerb = prevBare != null &&
                (prevBare.endsWith("وں") || prevBare.endsWith("ؤں")) &&
                (prevBare.endsWith("ؤں") || UrduRomanizationLexicon.conjugateVerb(prevBare) != null)
            val isSubject = prevBare == null ||
                prevBare in MAIN_CLAUSE_OPENERS ||
                prevIsFirstPersonVerb ||
                (nextBare in MAIN_SUBJECT_NEXT_WORDS && !(nextBare == "تو" && prevBare !in MAIN_CLAUSE_OPENERS))
            if (isSubject) "main" else "mein"
        }
        "تو" -> {
            val isSecondPersonTu = nextBare in TU_NEXT_WORDS ||
                (prevBare == null && nextBare != null && nextBare !in setOf("کر", "بھر", "سن", "بتا")) ||
                (prevBare == "نہ" && nextBare in setOf("مینوں", "تینوں", "اسے", "مجھے")) ||
                (prevBare in TU_TRAILING_VERB_PREV && nextBare == null)
            if (isSecondPersonTu) "tu" else "to"
        }
        "دکھ" -> {
            if (nextBare in DIKH_NEXT_WORDS) "dikh" else "dukh"
        }
        else -> null
    }

    private fun matchUrduLexiconWithInflection(bare: String, hasIzafat: Boolean): String? {
        UrduRomanizationLexicon.EXACT_WORDS[bare]?.let { hit ->
            return if (hasIzafat) "$hit-e" else hit
        }

        UrduRomanizationLexicon.conjugateVerb(bare)?.let { conjugated ->
            return if (hasIzafat) "$conjugated-e" else conjugated
        }

        // Noun/adjective plural & oblique inflections (-on / -ein / -iyan / -an) on registered EXACT_WORDS only
        val suffixes = listOf(
            "وں" to "on",
            "یں" to "ein",
            "یاں" to "iyan",
            "اں" to "an",
        )
        for ((urduSuffix, latinSuffix) in suffixes) {
            if (bare.length > urduSuffix.length + 1 && bare.endsWith(urduSuffix)) {
                val stem = bare.removeSuffix(urduSuffix)
                val baseHit = UrduRomanizationLexicon.EXACT_WORDS[stem]
                    ?: UrduRomanizationLexicon.EXACT_WORDS[stem + 'ہ']
                    ?: if (stem.endsWith('ی')) UrduRomanizationLexicon.EXACT_WORDS[stem.dropLast(1)] else null
                if (baseHit != null) {
                    val merged = mergeUrduStemAndSuffix(baseHit, latinSuffix)
                    return if (hasIzafat) "$merged-e" else merged
                }
            }
        }
        return null
    }

    private fun mergeUrduStemAndSuffix(stem: String, suffix: String): String {
        val trimmed = when {
            suffix == "iyan" && stem.endsWith("i") -> stem.dropLast(1)
            (suffix == "on" || suffix == "ein") && (stem.endsWith("a") || stem.endsWith("e") || stem.endsWith("i")) ->
                if (stem.endsWith("aa") || stem.endsWith("i")) stem else stem.dropLast(1)
            else -> stem
        }
        return trimmed + suffix
    }

    private fun tryUrduCompoundPrefix(clean: String, bare: String, hasIzafat: Boolean): String? {
        val prefixes = listOf(
            "بے" to "be",
            "نا" to "naa",
            "ہم" to "hum",
            "بد" to "bad",
            "خوش" to "khush",
        )
        for ((urduPrefix, latinPrefix) in prefixes) {
            if (bare.startsWith(urduPrefix) && bare.length >= urduPrefix.length + 2) {
                val remainder = clean.substring(advancePastBaseLetters(clean, urduPrefix.length))
                val remBare = normalizeUrduKeyboardVariants(stripDiacritics(remainder))
                if (remBare in UrduRomanizationLexicon.EXACT_WORDS ||
                    UrduRomanizationLexicon.conjugateVerb(remBare) != null ||
                    remBare.length >= 3
                ) {
                    val rhs = matchUrduLexiconWithInflection(remBare, hasIzafat)
                        ?: transliterateUrduUnits(remainder)
                    if (rhs.isNotEmpty()) return latinPrefix + rhs
                }
            }
        }
        return null
    }

    private fun transliterateUrduUnits(clean: String): String {
        val sb = StringBuilder(clean.length * 2)
        val units = parseUrduUnits(clean)
        if (units.isEmpty()) return ""
        var consonantsSinceVowel = 0

        for (i in units.indices) {
            val unit = units[i]
            val c = unit.base
            val isFirst = i == 0
            val isLast = i == units.lastIndex
            val prev = units.getOrNull(i - 1)
            val next = units.getOrNull(i + 1)
            val next2 = units.getOrNull(i + 2)

            // Aspirated consonant digraph (base + do-chashmi he ھ)
            if (unit.aspirated != null) {
                val asp = if (unit.hasShadda) doubleConsonant(unit.aspirated) else unit.aspirated
                sb.append(asp)
                consonantsSinceVowel++
                if (unit.vowel != null) {
                    if (isLast && unit.rawVowelChar == KASRA) {
                        sb.append("-e")
                    } else {
                        sb.append(unit.vowel)
                    }
                    consonantsSinceVowel = 0
                } else if (!unit.hasSukun && !isLast && shouldInsertUrduSchwa(units, i, consonantsSinceVowel)) {
                    sb.append('a')
                    consonantsSinceVowel = 0
                }
                continue
            }

            // Explicit harakat + mater lectionis absorption: ِ + ی, ُ + و
            if (unit.vowel == null && !unit.hasShadda && !unit.hasSukun &&
                ((c in setOf('ی', 'ي') && prev?.rawVowelChar == KASRA) ||
                    (c == 'و' && prev?.rawVowelChar == DAMMA))
            ) {
                consonantsSinceVowel = 0
                continue
            }

            val nextIsVowelGlideTarget = next != null && next.base in VOWEL_START_GLIDES &&
                next.base !in setOf('ں')

            val mapped = when (c) {
                'آ' -> "aa"
                'ا', 'ٱ' -> when {
                    isFirst && unit.vowel != null -> ""
                    isFirst -> "a"
                    isLast -> if (units.size <= 2 && prev?.aspirated == null) "aa" else "a"
                    else -> "aa"
                }
                'و' -> when {
                    isFirst || unit.vowel != null || unit.hasShadda -> "w"
                    isLast -> "o"
                    next?.base == 'ں' -> "o"
                    // و + ی + ا pattern (رویا -> roya, سویا -> soya, کھویا -> khoya)
                    next?.base in setOf('ی', 'ي') && next2?.base == 'ا' -> "o"
                    // Consonant glide before vowel carrier (جواب -> jawaab, سوال -> sawaal)
                    nextIsVowelGlideTarget -> "w"
                    // Closed -و-C roots favoring 'oo' (نور, پھول, روپ, خوب)
                    i == units.lastIndex - 1 && next?.base in setOf('ر', 'ل', 'ن', 'ڑ', 'د', 'ت', 'پ', 'ب', 'م', 'ھ') &&
                        prev?.base !in setOf('د', 'س', 'ش', 'چ') -> "oo"
                    else -> "o"
                }
                'ی', 'ي' -> when {
                    isFirst || unit.vowel != null || unit.hasShadda -> "y"
                    isLast -> "i"
                    next?.base == 'ں' -> "ei"
                    // Consonant glide before vowel carrier (خوشیاں -> khushiyan, خیال -> khayaal)
                    nextIsVowelGlideTarget -> "y"
                    else -> "ee"
                }
                'ے' -> "e"
                'ۓ' -> "ye"
                'ئ' -> if (next?.base in setOf('ی', 'ي', 'ے', 'ا', 'و') || prev?.base in setOf('ا', 'آ', 'و', 'ی')) "y" else "i"
                'ہ', 'ه' -> when {
                    isFirst -> "h"
                    isLast -> when {
                        prev?.base in setOf('ا', 'آ', 'و', 'ی', 'ي', 'ے') -> "h"
                        units.size == 2 -> "eh"
                        else -> "a"
                    }
                    else -> "h"
                }
                'ۂ' -> if (isLast) "-e" else "e"
                'ں' -> "n"
                'ع' -> when {
                    isFirst && unit.vowel != null -> ""
                    isFirst || isLast -> "a"
                    else -> ""
                }
                else -> URDU_BASE_MAP[c] ?: c.toString()
            }

            val isVowelEmission = mapped in setOf("a", "aa", "i", "ee", "ei", "o", "oo", "e", "ye", "-e") ||
                mapped.isEmpty()

            if (unit.hasShadda && mapped.isNotEmpty() && !isVowelEmission) {
                sb.append(doubleConsonant(mapped))
            } else {
                sb.append(mapped)
            }

            if (isVowelEmission) {
                consonantsSinceVowel = 0
            } else {
                consonantsSinceVowel++
            }

            if (unit.vowel != null) {
                if (isLast && unit.rawVowelChar == KASRA) {
                    sb.append("-e")
                } else {
                    sb.append(unit.vowel)
                }
                consonantsSinceVowel = 0
            } else if (!unit.hasSukun && !isVowelEmission && !isLast) {
                if (shouldInsertUrduSchwa(units, i, consonantsSinceVowel)) {
                    // Medial ہ often colors preceding short vowel toward 'e' (شہر -> shehar)
                    val vowel = if (isFirst && next?.base in setOf('ہ', 'ه') && units.size >= 3) 'e' else 'a'
                    sb.append(vowel)
                    consonantsSinceVowel = 0
                }
            }
        }

        return cleanTransliteratedWord(sb.toString())
    }

    private fun shouldInsertUrduSchwa(
        units: List<LetterUnit>,
        index: Int,
        consonantsSinceVowel: Int,
    ): Boolean {
        val current = units[index]
        val prev = units.getOrNull(index - 1)
        val next = units.getOrNull(index + 1) ?: return false
        val next2 = units.getOrNull(index + 2)

        val nextIsPureVowelCarrier = when {
            next.aspirated != null -> false
            next.base == 'و' -> {
                val isGlide = (next2 != null && next2.base in VOWEL_START_GLIDES && next2.base != 'ں' &&
                    !(next2.base in setOf('ی', 'ي') && units.getOrNull(index + 3)?.base == 'ا'))
                !isGlide
            }
            next.base in setOf('ی', 'ي') -> {
                val isGlide = next2 != null && next2.base in VOWEL_START_GLIDES && next2.base != 'ں'
                !isGlide
            }
            next.base in URDU_VOWEL_CARRIERS -> {
                !(next.base in setOf('ہ', 'ه') && next2 != null && next2.base !in URDU_VOWEL_CARRIERS)
            }
            else -> false
        }

        // Silent-waw after خ (خواب -> khwaab) has no 'a' between خ and و
        if (current.base == 'خ' && next.base == 'و' && next2?.base in setOf('ا', 'آ')) {
            return false
        }

        if (nextIsPureVowelCarrier) return false

        // Keep nasal/liquid coda clusters intact before a voweled syllable (ہنستے -> hanste, کھانستے -> khaanste)
        if (consonantsSinceVowel == 2 &&
            prev?.base in setOf('ن', 'ں', 'م', 'ر') &&
            next2 != null && next2.base in URDU_VOWEL_CARRIERS
        ) {
            return false
        }

        if (consonantsSinceVowel >= 2) return true
        if (index == 0 && units.size >= 2) return true

        // Pure 3-consonant C1-C2-C3 roots (تڑپ -> tarap, چمن -> chaman, سمجھ -> samajh)
        val isPureTriConsonant = units.size == 3 &&
            index == 1 &&
            units[0].base !in URDU_VOWEL_CARRIERS &&
            current.base !in URDU_VOWEL_CARRIERS &&
            next.base !in URDU_VOWEL_CARRIERS
        return isPureTriConsonant
    }

    private data class LetterUnit(
        val base: Char,
        val aspirated: String? = null,
        val vowel: String? = null,
        val rawVowelChar: Char? = null,
        val hasShadda: Boolean = false,
        val hasSukun: Boolean = false,
    )

    private fun parseLetterUnits(word: String): List<LetterUnit> {
        val units = mutableListOf<LetterUnit>()
        var i = 0
        while (i < word.length) {
            val base = word[i]
            if (isDiacritic(base)) {
                i++
                continue
            }
            var vowel: String? = null
            var rawVowel: Char? = null
            var shadda = false
            var sukun = false
            var j = i + 1
            while (j < word.length && isDiacritic(word[j])) {
                when (word[j]) {
                    FATHA -> { vowel = "a"; rawVowel = FATHA }
                    KASRA -> { vowel = "i"; rawVowel = KASRA }
                    DAMMA -> { vowel = "u"; rawVowel = DAMMA }
                    FATHATAN -> { vowel = "an"; rawVowel = FATHATAN }
                    KASRATAN -> { vowel = "in"; rawVowel = KASRATAN }
                    DAMMATAN -> { vowel = "un"; rawVowel = DAMMATAN }
                    DAGGER_ALEF, MADDAH_ABOVE -> { vowel = "aa"; rawVowel = word[j] }
                    INVERTED_DAMMA -> { vowel = "oo"; rawVowel = INVERTED_DAMMA }
                    SUBSCRIPT_ALEF -> { vowel = "ee"; rawVowel = SUBSCRIPT_ALEF }
                    SHADDA -> shadda = true
                    SUKUN -> sukun = true
                }
                j++
            }
            units.add(LetterUnit(base = base, vowel = vowel, rawVowelChar = rawVowel, hasShadda = shadda, hasSukun = sukun))
            i = j
        }
        return units
    }

    private fun parseUrduUnits(word: String): List<LetterUnit> {
        val units = mutableListOf<LetterUnit>()
        var i = 0
        while (i < word.length) {
            val base = word[i]
            if (isDiacritic(base)) {
                i++
                continue
            }
            var aspirated: String? = null
            var j = i + 1

            // Combine consonant + do-chashmi he (ھ) into aspirated digraph
            if (j < word.length && word[j] == DO_CHASHMI_HE && base in URDU_ASPIRATED_MAP) {
                aspirated = URDU_ASPIRATED_MAP[base]
                j++
            }

            var vowel: String? = null
            var rawVowel: Char? = null
            var shadda = false
            var sukun = false
            while (j < word.length && isDiacritic(word[j])) {
                when (word[j]) {
                    FATHA -> { vowel = "a"; rawVowel = FATHA }
                    KASRA -> { vowel = "i"; rawVowel = KASRA }
                    DAMMA -> { vowel = "u"; rawVowel = DAMMA }
                    FATHATAN -> { vowel = "an"; rawVowel = FATHATAN }
                    KASRATAN -> { vowel = "in"; rawVowel = KASRATAN }
                    DAMMATAN -> { vowel = "un"; rawVowel = DAMMATAN }
                    DAGGER_ALEF, MADDAH_ABOVE -> { vowel = "aa"; rawVowel = word[j] }
                    INVERTED_DAMMA -> { vowel = "oo"; rawVowel = INVERTED_DAMMA }
                    SUBSCRIPT_ALEF -> { vowel = "ee"; rawVowel = SUBSCRIPT_ALEF }
                    SHADDA -> shadda = true
                    SUKUN -> sukun = true
                }
                j++
            }
            units.add(
                LetterUnit(
                    base = base,
                    aspirated = aspirated,
                    vowel = vowel,
                    rawVowelChar = rawVowel,
                    hasShadda = shadda,
                    hasSukun = sukun
                )
            )
            i = j
        }
        return units
    }

    private fun advancePastBaseLetters(word: String, baseCount: Int): Int {
        var seen = 0
        var idx = 0
        while (idx < word.length && seen < baseCount) {
            if (!isDiacritic(word[idx])) seen++
            idx++
        }
        while (idx < word.length && isDiacritic(word[idx])) {
            idx++
        }
        return idx
    }

    private fun doubleConsonant(mapped: String): String = when (mapped) {
        "chh" -> "cchh"
        "ch" -> "cch"
        "sh" -> "ssh"
        "kh" -> "kkh"
        "gh" -> "ggh"
        "th" -> "tth"
        "dh" -> "ddh"
        "bh" -> "bbh"
        "ph" -> "pph"
        "jh" -> "jjh"
        "zh" -> "zzh"
        "'" -> "'"
        else -> mapped + mapped
    }

    private fun cleanTransliteratedWord(word: String): String {
        if (word.isEmpty()) return word
        return word
            .replace("aaa", "aa")
            .replace("ooo", "oo")
            .replace("eee", "ee")
            .replace("iii", "ii")
    }
}
