/**
 * vivimusic Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.music.vivi.lyrics

import java.text.Normalizer

/**
 * Pure offline, rule-based Arabic and Urdu lyric romanization engine.
 *
 * Designed for natural, singable Latin transliteration with zero network calls:
 * - Weighted script & lexicon classification between Arabic and Urdu
 * - Complete Arabic support: consonants, voweled hamza/ain carriers, harakat/tashkeel,
 *   tanwin silent alif, shadda doubling, ta marbuta, alif maqsura vs. Egyptian dotless ya,
 *   sun/moon definite article assimilation, attached proclitics (wa-, bi-, fa-, ka-, li-),
 *   plural waw al-jama'ah (-u), glide vs. vowel disambiguation, and C1aC2aC3 / C1aC2iC3 templates
 * - Complete Urdu support: Perso-Urdu letters, aspirated do-chashmi he (ھ) digraphs,
 *   glide vs. vowel rules for و/ی before vowel carriers, C1aC2aC3 tri-consonantal schwa insertion,
 *   compound prefixes (be-, na-, hum-, bad-, khush-), inflection suffix matching (-on/-ein/-aan),
 *   final ه after vowels vs. short consonants, hamza-e-izafat (ۂ / ئے) & kasra izafat (-e-),
 *   and an expanded poetic/filmi/pop lyric lexicon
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

    // Perso-Urdu characters common in Urdu (and occasionally Gulf/Levantine loan spellings)
    private val PERSO_URDU_CHARS = setOf(
        'پ', 'چ', 'ژ', 'گ', 'ک', 'ی'
    )

    // Arabic-exclusive orthography characters not typically written in Urdu
    private val ARABIC_EXCLUSIVE_CHARS = setOf(
        'ة', 'ى', 'ك', 'ي', 'ٱ', FATHATAN, DAMMATAN, KASRATAN
    )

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

    // Common MSA + Egyptian + Levantine + Gulf Arabic lyric words (keyed unvoweled without diacritics)
    private val ARABIC_LEXICON: Map<String, String> = mapOf(
        "الله" to "Allah", "والله" to "wallah", "بالله" to "billah", "يالله" to "yallah",
        "يا" to "ya", "يارب" to "ya rab", "ياريت" to "ya reit", "والنبي" to "wan-nabi",
        "أنا" to "ana", "انا" to "ana", "أنت" to "anta", "انت" to "anta",
        "إنت" to "inta", "إنتي" to "inti", "انتي" to "inti", "إنتى" to "inti", "انتى" to "inti", "أنتي" to "anti",
        "انتو" to "intu", "إنتو" to "intu", "أنتوا" to "antu",
        "هو" to "huwa", "هي" to "hiya", "هى" to "hiya", "نحن" to "nahnu", "إحنا" to "ihna", "احنا" to "ihna",
        "هم" to "hum", "هن" to "hunna", "أنتم" to "antum", "انتم" to "antum",
        "في" to "fi", "فى" to "fi", "من" to "min", "إلى" to "ila", "الى" to "ila",
        "على" to "ala", "علي" to "ala", "عن" to "an", "مع" to "ma'a",
        "معك" to "ma'ak", "معاك" to "ma'ak", "معاكي" to "ma'aki", "معاكى" to "ma'aki",
        "معي" to "ma'i", "معى" to "ma'i", "معايا" to "ma'aya", "وياك" to "wayyak", "ويايا" to "wayyaya",
        "فيك" to "fik", "فيكي" to "fiki", "فيا" to "fiya", "فينا" to "fina",
        "بيك" to "bik", "بيكي" to "biki", "بيا" to "biya", "بينا" to "bina",
        "ليك" to "lik", "ليكي" to "liki", "لي" to "li", "ليّا" to "liyya", "ليا" to "liyya", "لينا" to "lina",
        "عليك" to "aleik", "عليكي" to "aleiki", "عليا" to "alayya", "علينا" to "aleina",
        "منك" to "minnak", "مني" to "minni", "منى" to "minni", "عنك" to "annak", "عني" to "anni", "عنى" to "anni",
        "بين" to "bayn", "بيني" to "bayni", "بيننا" to "baynana",
        "هذا" to "hadha", "هذه" to "hadhihi", "ذلك" to "dhalika", "تلك" to "tilka",
        "دي" to "di", "دى" to "di", "ده" to "da", "دول" to "dol",
        "اللي" to "illi", "اللى" to "illi", "الذي" to "alladhi", "التي" to "allati",
        "هنا" to "huna", "هناك" to "hunak", "لا" to "la", "ولا" to "wala", "ما" to "ma",
        "لم" to "lam", "لن" to "lan", "لو" to "law", "لما" to "lamma", "إلا" to "illa", "الا" to "illa",
        "إذا" to "idha", "اذا" to "idha", "إن" to "inna", "أن" to "an", "لكن" to "lakin", "حتى" to "hatta",
        "بس" to "bas", "مش" to "mish", "موش" to "mush", "مو" to "mu", "مافي" to "mafi",
        "مفيش" to "mafish", "مافيش" to "mafish", "مبقاش" to "mabaqash", "مبقتش" to "maba'etsh",
        "إيه" to "eh", "ايه" to "eh", "ليه" to "leh", "ليش" to "lesh", "كده" to "keda", "كدى" to "keda", "كذا" to "kadha",
        "عشان" to "ashan", "علشان" to "alashan", "عشاني" to "ashani", "عشانى" to "ashani", "عشانك" to "ashanak",
        "فين" to "fein", "وين" to "wein", "شو" to "shu", "هيك" to "hek",
        "زي" to "zay", "زى" to "zay", "ازاي" to "izzay", "ازاى" to "izzay", "إزاي" to "izzay", "إزاى" to "izzay",
        "أوي" to "awi", "اوي" to "awi", "اوى" to "awi", "كتير" to "ktir", "كثير" to "kathir", "شوية" to "shwaya",
        "كمان" to "kaman", "تاني" to "tani", "تانى" to "tani", "دايما" to "dayman", "دائما" to "da'iman",
        "لسه" to "lessa", "لسة" to "lessa", "أبدا" to "abadan", "ابدا" to "abadan", "أصلا" to "aslan", "اصلا" to "aslan",
        "يعني" to "ya'ni", "يعنى" to "ya'ni", "خلاص" to "khalas", "ممكن" to "mumkin", "أكيد" to "akid", "اكيد" to "akid",
        "دلوقتي" to "delwaqti", "دلوقتى" to "delwaqti", "النهاردة" to "en-naharda", "النهارده" to "en-naharda",
        "امبارح" to "embareh", "بكرة" to "bukra", "بكره" to "bukra",
        "كل" to "kull", "كلشي" to "kulshi", "كله" to "kulluh", "بعد" to "ba'd", "قبل" to "qabl",
        "فوق" to "fawq", "تحت" to "taht", "عند" to "ind", "عندي" to "indi", "عندى" to "indi", "عندك" to "indak",
        "كان" to "kan", "كانت" to "kanat", "كنت" to "kunt", "كنتي" to "kunti", "كانوا" to "kanu",
        "يكون" to "yakun", "تكون" to "takun", "أكون" to "akun", "اكون" to "akun",
        "صار" to "sar", "صرت" to "sirt", "بقى" to "ba'a", "بقيت" to "ba'eit",
        "راح" to "rah", "راحت" to "rahat", "راحوا" to "rahu", "رايح" to "rayeh", "جاي" to "gay", "جاى" to "gay",
        "عايز" to "ayiz", "عاوز" to "awiz", "عارف" to "aref", "عارفة" to "arfa", "شايف" to "shayef", "شايفة" to "shayfa",
        "فاكر" to "faker", "فاكرة" to "fakra", "ناسي" to "nasi", "ناسى" to "nasi", "حاسس" to "hases", "حاسة" to "hassa",
        "راجع" to "rage'", "ساكت" to "saket", "ضاحك" to "dahek", "نايم" to "nayem", "صاحي" to "sahi",
        "حبيبي" to "habibi", "حبيبى" to "habibi", "حبيبتي" to "habibti", "حبيبتى" to "habibti", "حبيب" to "habib",
        "حب" to "hubb", "الحب" to "al-hubb", "حبك" to "hubbak", "حبي" to "hubbi", "حبى" to "hubbi",
        "أحبك" to "uhibbuk", "احبك" to "ahibbak", "بحبك" to "bahibbak", "بتحبني" to "bethibbeni", "أهواك" to "ahwak", "اهواك" to "ahwak",
        "قلبي" to "qalbi", "قلبى" to "qalbi", "قلبك" to "qalbak", "قلب" to "qalb", "القلب" to "al-qalb", "قلوب" to "qulub",
        "عيني" to "ayni", "عينى" to "ayni", "عين" to "ayn", "العين" to "al-ayn", "عينيك" to "aynayk", "عيوني" to "uyuni", "عيونى" to "uyuni", "عيونك" to "uyunak",
        "روحي" to "ruhi", "روحى" to "ruhi", "روحك" to "ruhak", "روح" to "ruh",
        "عمري" to "umri", "عمرى" to "umri", "عمرك" to "umrak", "عمر" to "umr",
        "حياتي" to "hayati", "حياتى" to "hayati", "حياتك" to "hayatak", "حياة" to "hayat",
        "دنيتي" to "dunyati", "دنيتى" to "dunyati", "دنيايا" to "dunyaya",
        "ليل" to "layl", "الليل" to "al-layl", "ليلي" to "layli", "ليالى" to "layali", "ليالي" to "layali",
        "يوم" to "yawm", "اليوم" to "al-yawm", "أيام" to "ayyam", "ايام" to "ayyam",
        "شمس" to "shams", "الشمس" to "ash-shams", "قمر" to "qamar", "القمر" to "al-qamar",
        "نجوم" to "nujum", "سماء" to "sama'", "السماء" to "as-sama'", "سما" to "sama",
        "دنيا" to "dunya", "الدنيا" to "ad-dunya", "زمان" to "zaman", "الزمان" to "az-zaman",
        "هوى" to "hawa", "الهوى" to "al-hawa", "غرام" to "gharam", "الغرام" to "al-gharam", "غرامك" to "gharamak", "حنانك" to "hananak",
        "شوق" to "shawq", "الشوق" to "ash-shawq", "حنين" to "hanin", "الحنين" to "al-hanin",
        "عشق" to "ishq", "العشق" to "al-ishq", "عاشق" to "ashiq", "حلم" to "hulm", "أحلام" to "ahlam", "احلام" to "ahlam",
        "دموع" to "dumu'", "دموعي" to "dumu'i", "دموعى" to "dumu'i", "فرح" to "farah", "حزن" to "huzn", "ألم" to "alam",
        "وجع" to "waja'", "جرح" to "jarh", "جرحي" to "jarhi", "سهر" to "sahar", "سهران" to "sahran", "تعب" to "ta'ab", "تعبان" to "ta'ban",
        "أمل" to "amal", "امل" to "amal", "نور" to "nur", "النور" to "an-nur", "نار" to "nar", "النار" to "an-nar",
        "بحر" to "bahr", "البحر" to "al-bahr", "ورد" to "ward", "الورد" to "al-ward", "زهر" to "zahr",
        "صوت" to "sawt", "صوتك" to "sawtak", "كلام" to "kalam", "كلامك" to "kalamak", "سلام" to "salam", "السلام" to "as-salam",
        "طويل" to "tawil", "جميل" to "jamil", "قريب" to "qarib", "بعيد" to "ba'id", "غريب" to "gharib", "نصيب" to "nasib",
        "حلو" to "helw", "حلوة" to "helwa", "أحلى" to "ahla", "احلى" to "ahla", "أغلى" to "aghla", "اغلى" to "aghla",
        "تعال" to "ta'al", "تعالي" to "ta'ali", "تعالى" to "ta'ala", "قول" to "qul", "قولي" to "quli", "قولى" to "quli", "قل" to "qul",
        "خليك" to "khallik", "خليني" to "khallini", "خلينى" to "khallini", "سامحني" to "samihni", "سامحنى" to "samihni",
        "ارجع" to "irja'", "أرجع" to "arja'", "انسى" to "insa", "أنسى" to "ansa", "تنسى" to "tansa",
        "محتاج" to "muhtaj", "مشتاق" to "mushtaq", "مستحيل" to "mustahil", "مجنون" to "majnun", "ولهان" to "walhan",
        "وحشتني" to "wahashtini", "وحشتنى" to "wahashtini", "أشوفك" to "ashufak", "اشوفك" to "ashufak", "بشوفك" to "bashufak", "شوف" to "shuf",
        "اسمع" to "isma'", "اسمعني" to "isma'ni", "بص" to "boss", "استنى" to "istanna",
        "حرام" to "haram", "كفاية" to "kefaya", "بلاش" to "balash", "غلط" to "ghalat", "صدق" to "sidq", "كذب" to "kidhb",
        "وعد" to "wa'd", "قدر" to "qadar", "ذكرى" to "dhikra", "نسيان" to "nisyan", "وداع" to "wada'", "لقاء" to "liqa'",
        "حكاية" to "hikayah", "أغنية" to "ughniyah", "بداية" to "bidayah", "نهاية" to "nihayah", "ضحكتك" to "dahketak", "نظرتك" to "nazretak",
        "واحد" to "wahid", "وحدي" to "wahdi", "وحدى" to "wahdi", "لوحدي" to "lawahdi", "لوحدى" to "lawahdi",
        "آه" to "ah", "اه" to "ah", "أوه" to "oh", "أيوه" to "aywa", "ايوه" to "aywa",
        "نعم" to "na'am", "كيف" to "kayf", "متى" to "mata", "أين" to "ayna", "لماذا" to "limadha",
        "انتهينا" to "intahayna", "بدي" to "baddi", "أبي" to "abi", "ابي" to "abi", "شكرا" to "shukran", "أهلا" to "ahlan"
    )

    // High-frequency Urdu poetic/filmi/pop lyric lexicon for natural Nastaliq transliteration
    private val URDU_LEXICON: Map<String, String> = mapOf(
        "میں" to "main", "تم" to "tum", "ہم" to "hum", "وہ" to "woh", "یہ" to "yeh",
        "ہے" to "hai", "ہیں" to "hain", "ہو" to "ho", "ہوں" to "hoon", "ہوگا" to "hoga",
        "ہوگی" to "hogi", "ہونگے" to "honge", "ہوںگے" to "honge", "ہوئے" to "huye", "ہوا" to "hua", "ہوئی" to "hui",
        "تھا" to "tha", "تھی" to "thi", "تھے" to "the", "تھیں" to "theen",
        "کا" to "ka", "کی" to "ki", "کے" to "ke", "کو" to "ko", "سے" to "se",
        "پر" to "par", "پہ" to "pe", "تک" to "tak", "نے" to "ne", "بنا" to "bina",
        "اور" to "aur", "یا" to "ya", "نہ" to "na", "نہیں" to "nahin", "نا" to "na",
        "بھی" to "bhi", "تو" to "to", "ہی" to "hi", "اب" to "ab", "پھر" to "phir",
        "جب" to "jab", "تب" to "tab", "کب" to "kab", "سب" to "sab", "کبھی" to "kabhi",
        "ابھی" to "abhi", "وہی" to "wahi", "یہی" to "yahi", "جو" to "jo", "جس" to "jis",
        "جن" to "jin", "اس" to "us", "ان" to "un", "اپنا" to "apna", "اپنی" to "apni", "اپنے" to "apne",
        "میرا" to "mera", "میری" to "meri", "میرے" to "mere",
        "تیرا" to "tera", "تیری" to "teri", "تیرے" to "tere",
        "تمہارا" to "tumhara", "تمہاری" to "tumhari", "تمہارے" to "tumhare",
        "ہمارا" to "hamara", "ہماری" to "hamari", "ہمارے" to "hamare",
        "مجھے" to "mujhe", "تجھے" to "tujhe", "ہمیں" to "humein", "تمہیں" to "tumhein", "انہیں" to "unhein", "اسے" to "use",
        "مجھ" to "mujh", "تجھ" to "tujh", "خود" to "khud",
        "کیا" to "kya", "کیوں" to "kyun", "کیسے" to "kaise", "کیسا" to "kaisa", "کیسی" to "kaisi",
        "کہاں" to "kahan", "یہاں" to "yahan", "وہاں" to "wahan", "جہاں" to "jahan",
        "کوئی" to "koi", "کچھ" to "kuch", "کون" to "kaun", "کتنا" to "kitna", "کتنی" to "kitni", "کتنے" to "kitne",
        "جیسے" to "jaise", "ویسے" to "waise", "ایسے" to "aise", "ایسا" to "aisa", "ایسی" to "aisi",
        "مگر" to "magar", "لیکن" to "lekin", "اگر" to "agar", "گر" to "gar", "کیونکہ" to "kyunke", "کہ" to "ke",
        "بہت" to "bahut", "زیادہ" to "zyada", "کم" to "kam", "بس" to "bas", "صرف" to "sirf",
        "ہر" to "har", "اک" to "ik", "ایک" to "ek", "دو" to "do", "تین" to "teen", "چار" to "chaar", "پانچ" to "paanch",
        "سو" to "sau", "ہزار" to "hazaar", "لاکھ" to "laakh", "بغیر" to "baghair", "سوا" to "siwa",
        "پاس" to "paas", "دور" to "door", "اندر" to "andar", "باہر" to "bahar",
        "اوپر" to "upar", "نیچے" to "neeche", "آگے" to "aage", "پیچھے" to "peeche",
        "سامنے" to "saamne", "ساتھ" to "saath", "سنگ" to "sang", "بیچ" to "beech",
        "ادھر" to "idhar", "جدھر" to "jidhar", "کدھر" to "kidhar",
        "دل" to "dil", "جگر" to "jigar", "عشق" to "ishq", "عاشق" to "aashiq", "عاشقی" to "aashiqui",
        "پیار" to "pyaar", "محبت" to "mohabbat", "چاہت" to "chaahat",
        "جان" to "jaan", "جاناں" to "jaanaan", "جانم" to "jaanam", "زندگی" to "zindagi",
        "خواب" to "khwaab", "خوابوں" to "khwaabon", "رات" to "raat", "راتیں" to "raatein", "راتوں" to "raaton",
        "دن" to "din", "چاند" to "chaand", "چاندنی" to "chaandni", "تارے" to "taare", "ستارے" to "sitaare",
        "سورج" to "sooraj", "آسمان" to "aasmaan", "آسماں" to "aasmaan",
        "زمین" to "zameen", "زمیں" to "zameen", "دنیا" to "dunya", "جہان" to "jahaan", "جہاں" to "jahaan",
        "آنکھ" to "aankh", "آنکھیں" to "aankhein", "آنکھوں" to "aankhon", "آنکھیاں" to "aankhiyan",
        "آنسو" to "aansoo", "اشک" to "ashk", "نظر" to "nazar", "نگاہ" to "nigaah", "چہرہ" to "chehra",
        "ہونٹ" to "hont", "لب" to "lab", "زلف" to "zulf", "زلفیں" to "zulfein", "ہاتھ" to "haath", "ہاتھوں" to "haathon",
        "یاد" to "yaad", "یادیں" to "yaadein", "یادوں" to "yaadon", "فریاد" to "fariyaad",
        "بات" to "baat", "باتیں" to "baatein", "باتوں" to "baaton", "خدا" to "khuda", "رب" to "rab", "مولا" to "maula",
        "الله" to "Allah", "اللہ" to "Allah", "وفا" to "wafa", "جفا" to "jafa", "بےوفا" to "bewafa",
        "ستم" to "sitam", "صنم" to "sanam", "سجن" to "sajan", "یار" to "yaar", "یارا" to "yaara", "دلبر" to "dilbar", "دلدار" to "dildaar",
        "ہمسفر" to "humsafar", "ہمراز" to "humraaz", "ہمدم" to "humdam", "ہمدرد" to "humdard",
        "تمنا" to "tamanna", "آرزو" to "aarzoo", "جستجو" to "justaju", "داستان" to "daastaan", "داستاں" to "daastaan",
        "کہانی" to "kahaani", "کہانیاں" to "kahaaniyan", "گیت" to "geet", "نغمہ" to "naghma", "ساز" to "saaz", "آواز" to "aawaaz",
        "موسم" to "mausam", "بارش" to "baarish", "بارشیں" to "baarishein", "ہوا" to "hawa", "ہوائیں" to "hawayein",
        "سماں" to "samaan", "شام" to "shaam", "صبح" to "subah", "سحر" to "sahar", "وقت" to "waqt",
        "لمحہ" to "lamha", "لمحے" to "lamhe", "لمحوں" to "lamhon", "پل" to "pal",
        "درد" to "dard", "غم" to "gham", "زخم" to "zakhm", "زخمی" to "zakhmi", "مرہم" to "marham",
        "خوش" to "khush", "خوشی" to "khushi", "خوشیاں" to "khushiyan", "خوشبو" to "khushboo",
        "مسکان" to "muskaan", "ہنسی" to "hansi", "سکون" to "sukoon", "جنون" to "junoon", "فتور" to "fitoor", "سرور" to "suroor",
        "نور" to "noor", "حور" to "hoor", "غرور" to "ghuroor", "قصور" to "qusoor",
        "چین" to "chain", "بےچین" to "bechain", "قرار" to "qaraar", "بےقرار" to "beqaraar",
        "تنہا" to "tanha", "تنہائی" to "tanhaai", "جدائی" to "judaai", "جدا" to "juda", "ملن" to "milan",
        "سفر" to "safar", "راستہ" to "raasta", "راستے" to "raaste", "راستوں" to "raaston", "منزل" to "manzil",
        "شہر" to "shehar", "گھر" to "ghar", "آنچل" to "aanchal", "آنگن" to "aangan", "محفل" to "mehfil", "محبوب" to "mehboob",
        "پھول" to "phool", "دھول" to "dhool", "دھوپ" to "dhoop", "رنگ" to "rang", "روشنی" to "roshni",
        "اندھیرا" to "andhera", "سایہ" to "saaya", "آگ" to "aag", "پانی" to "paani",
        "سمندر" to "samandar", "دریا" to "dariya", "کنارہ" to "kinaara", "نظارہ" to "nazaara",
        "دوست" to "dost", "افسوس" to "afsos", "خاموش" to "khamosh", "موت" to "maut", "شوق" to "shauq", "خوف" to "khauf",
        "فوج" to "fauj", "دور" to "door", "دولت" to "daulat", "رونق" to "raunaq",
        "دیر" to "der", "شیر" to "sher", "تیز" to "tez", "خیر" to "khair", "غیر" to "ghair", "قید" to "qaid", "عیش" to "aish",
        "پریشان" to "pareshan", "دیوانہ" to "deewaana", "دیوانی" to "deewaani", "دیوانے" to "deewaane",
        "زمانہ" to "zamaana", "زمانے" to "zamaane", "افسانہ" to "afsaana", "بیگانہ" to "begaana", "پروانہ" to "parwaana",
        "جلوہ" to "jalwa", "وعدہ" to "wada", "پردہ" to "parda", "نشہ" to "nasha", "قصہ" to "qissa", "شمع" to "shama",
        "گناہ" to "gunaah", "پناہ" to "panaah", "تباہ" to "tabaah", "راہ" to "raah", "چاہ" to "chaah", "گواہ" to "gawaah",
        "سوال" to "sawaal", "جواب" to "jawaab", "جواں" to "jawaan", "خیال" to "khayaal", "بیان" to "bayaan", "قیامت" to "qayaamat",
        "صبر" to "sabr", "شخص" to "shakhs", "بخت" to "bakht", "سخت" to "sakht", "تخت" to "takht", "مفت" to "muft", "جشن" to "jashn", "حسن" to "husn",
        "شرم" to "sharam", "نرم" to "naram", "گرم" to "garam", "کرم" to "karam", "چمن" to "chaman", "وطن" to "watan", "بدن" to "badan", "کفن" to "kafan",
        "قدم" to "qadam", "بھرم" to "bharam", "قسمت" to "qismat", "مقدر" to "muqaddar", "حقیقت" to "haqeeqat", "ضرورت" to "zaroorat",
        "تڑپ" to "tarap", "سمجھ" to "samajh", "چمک" to "chamak", "فلک" to "falak", "خبر" to "khabar", "اثر" to "asar", "قدر" to "qadar",
        "یقین" to "yaqeen", "حسین" to "haseen", "نصیب" to "naseeb", "قریب" to "qareeb", "غریب" to "ghareeb", "تقدیر" to "taqdeer", "تصویر" to "tasveer",
        "فقیر" to "fakeer", "اسیر" to "aseer", "نیند" to "neend", "سینہ" to "seena",
        "دیکھ" to "dekh", "دیکھا" to "dekha", "دیکھو" to "dekho", "دیکھوں" to "dekhoon", "دیکھنا" to "dekhna", "دیکھتے" to "dekhte",
        "سن" to "sun", "سنا" to "suna", "سنو" to "suno", "سننا" to "sunna", "سنایا" to "sunaaya",
        "بول" to "bol", "بولو" to "bolo", "بولنا" to "bolna", "کہو" to "kaho", "کہا" to "kaha", "کہنا" to "kehna",
        "چل" to "chal", "چلو" to "chalo", "چلا" to "chala", "چلنا" to "chalna",
        "آ" to "aa", "آؤ" to "aao", "آیا" to "aaya", "آئی" to "aayi", "آئے" to "aaye", "آنا" to "aana",
        "جا" to "jaa", "جاؤ" to "jaao", "جانا" to "jaana", "گیا" to "gaya", "گئی" to "gayi", "گئے" to "gaye",
        "رہ" to "reh", "رہا" to "raha", "رہی" to "rahi", "رہے" to "rahe", "رہنا" to "rehna", "سہنا" to "sehna",
        "کر" to "kar", "کرو" to "karo", "کرنا" to "karna", "کرتا" to "karta", "کرتی" to "karti", "کرتے" to "karte",
        "بن" to "ban", "بنایا" to "banaya", "بنانا" to "banaana", "بتاؤ" to "batao", "بتانا" to "bataana",
        "مل" to "mil", "ملا" to "mila", "ملے" to "mile", "ملنا" to "milna",
        "کھو" to "kho", "کھویا" to "khoya", "کھونا" to "khona", "سویا" to "soya", "سونا" to "sona", "رویا" to "roya",
        "پا" to "paa", "پایا" to "paaya", "پانا" to "paana", "لے" to "le", "لیا" to "liya", "لینا" to "lena",
        "دے" to "de", "دیا" to "diya", "دینا" to "dena", "دو" to "do",
        "رو" to "ro", "رونا" to "rona", "ہنس" to "hans", "ہنسنا" to "hansna",
        "جینا" to "jeena", "پینا" to "peena", "مرنا" to "marna", "چھوڑ" to "chhod", "چھوڑا" to "chhoda", "چھوڑو" to "chhodo",
        "چاہت" to "chaahat", "چاہا" to "chaaha", "چاہوں" to "chaahoon", "مانگوں" to "maangoon",
        "بھول" to "bhool", "بھولا" to "bhoola", "بھولنا" to "bhoolna", "بیٹھ" to "baith", "بیٹھا" to "baitha", "بیٹھے" to "baithe",
        "ذرا" to "zara", "سچ" to "sach", "جھوٹ" to "jhooth", "غلط" to "ghalat",
        "نیا" to "naya", "نئی" to "nayi", "نئے" to "naye", "پرانا" to "puraana",
        "اچھا" to "achha", "اچھی" to "achhi", "اچھے" to "achhe",
        "پیارا" to "pyaara", "پیاری" to "pyaari", "پیارے" to "pyaare",
        "سوہنا" to "sohna", "سوہنی" to "sohni", "کاش" to "kaash", "شاید" to "shayad", "الوداع" to "alvida",
        "او" to "o", "ہائے" to "haaye", "آہ" to "aah", "واہ" to "waah"
    )

    private val ARABIC_INDICATOR_WORDS = setOf(
        "أنا", "انا", "أنت", "انت", "إنت", "هو", "هي", "نحن", "في", "فى", "من",
        "إلى", "الى", "على", "عن", "مع", "هذا", "هذه", "ذلك", "لا", "ما",
        "لم", "لن", "يا", "حبيبي", "حبيبى", "حبيبتي", "حبيبتى", "قلبي", "قلبى", "عيني", "عينى",
        "عيوني", "عيونى", "روحي", "روحى", "عمري", "عمرى", "حياتي", "حياتى", "بحبك", "أحبك", "احبك",
        "والله", "الليل", "القمر", "الشمس", "الدنيا", "الهوى", "الغرام", "الشوق", "الحب", "مش", "ليه",
        "كده", "عشان", "فين", "وين", "شو", "هيك", "كتير", "تعال", "خليني", "عايز", "عارف", "شايف", "ازاي"
    )

    private val URDU_INDICATOR_WORDS = setOf(
        "میں", "تم", "ہم", "وہ", "یہ", "ہے", "ہیں", "ہو", "ہوں", "تھا",
        "تھی", "تھے", "کا", "کی", "کے", "کو", "سے", "پر", "اور", "نہیں",
        "بھی", "تو", "اب", "پھر", "جب", "سب", "کیا", "کیوں", "کیسے", "کہاں",
        "کوئی", "کچھ", "دل", "پیار", "محبت", "جان", "زندگی", "خواب", "رات",
        "دن", "چاند", "یاد", "ساتھ", "بات", "میرا", "میری", "میرے", "تیرا",
        "تیری", "تیرے", "تمہارا", "ہمارا", "مجھے", "تجھے", "اپنا", "مگر", "لیکن"
    )

    // True MSA / non-Egyptian words ending in alif maqsura ('ى' = 'a')
    private val MSA_ALIF_MAQSURA_WORDS = setOf(
        "على", "إلى", "الى", "متى", "هوى", "أحلى", "احلى", "أغلى", "اغلى",
        "ذكرى", "سلوى", "دعوى", "أنسى", "انسى", "تنسى", "ننسى", "يبقى", "تبقى",
        "أقوى", "اقوى", "أسوى", "أعلى", "اعلى", "أدنى", "معنى", "مرمى", "مجرى"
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
     * Classifies whether [text] is Urdu rather than Arabic, optionally using [defaultIsUrdu]
     * as a song-level prior when a short line has no decisive script or lexical cues.
     */
    fun classifyIsUrdu(text: String, defaultIsUrdu: Boolean = false): Boolean {
        if (!hasArabicScript(text)) return false
        val normalized = normalizePresentationForms(text)

        var strongUrdu = 0
        var persoUrdu = 0
        var arabicExclusive = 0
        for (c in normalized) {
            when (c) {
                in STRONG_URDU_CHARS -> strongUrdu++
                in PERSO_URDU_CHARS -> persoUrdu++
                in ARABIC_EXCLUSIVE_CHARS -> arabicExclusive++
            }
        }

        val tokens = extractScriptTokens(normalized)
        var urduScore = strongUrdu * 6 + persoUrdu * 2
        var arabicScore = arabicExclusive * 4

        for (rawToken in tokens) {
            val bare = stripDiacritics(rawToken)
            if (bare in URDU_INDICATOR_WORDS || bare in URDU_LEXICON) urduScore += 3
            if (bare in ARABIC_INDICATOR_WORDS || bare in ARABIC_LEXICON) arabicScore += 3
            if (bare.startsWith("ال") && bare.length >= 4 && bare !in URDU_LEXICON) {
                arabicScore += 3
            }
        }

        return when {
            strongUrdu > 0 && arabicExclusive == 0 && urduScore >= arabicScore -> true
            arabicExclusive > 0 && strongUrdu == 0 && arabicScore >= urduScore -> false
            urduScore > arabicScore -> true
            arabicScore > urduScore -> false
            else -> defaultIsUrdu
        }
    }

    /**
     * Classifies whether [text] is Urdu rather than Arabic.
     */
    fun isUrdu(text: String): Boolean = classifyIsUrdu(text, defaultIsUrdu = false)

    /**
     * Classifies whether [text] is Arabic (contains Arabic script and is not classified as Urdu).
     */
    fun isArabic(text: String): Boolean = hasArabicScript(text) && !isUrdu(text)

    /**
     * Offline rule-based romanization for Arabic text.
     */
    fun romanizeArabic(text: String): String {
        if (text.isBlank() || !hasArabicScript(text)) return text
        val normalized = normalizePresentationForms(text)
        return transliterateTokens(normalized, ::transliterateArabicWord)
    }

    /**
     * Offline rule-based romanization for Urdu text.
     */
    fun romanizeUrdu(text: String): String {
        if (text.isBlank() || !hasArabicScript(text)) return text
        val normalized = normalizePresentationForms(text)
        return transliterateTokens(normalized, ::transliterateUrduWord)
    }

    private fun isDiacritic(c: Char): Boolean =
        c in '\u064B'..'\u065F' || c == DAGGER_ALEF || c in '\u0610'..'\u061A'

    private fun stripDiacritics(word: String): String = buildString(word.length) {
        for (c in word) {
            if (!isDiacritic(c) && c != TATWEEL && c != '\u200C' && c != '\u200D') append(c)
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

    private fun transliterateTokens(
        text: String,
        wordConverter: (String) -> String,
    ): String {
        val out = StringBuilder(text.length + 16)
        val token = StringBuilder()

        fun flushToken() {
            if (token.isNotEmpty()) {
                out.append(wordConverter(token.toString()))
                token.setLength(0)
            }
        }

        for (c in text) {
            when {
                c == TATWEEL || c == '\u200C' || c == '\u200D' -> Unit
                isArabicLetter(c) || isDiacritic(c) -> token.append(c)
                else -> {
                    flushToken()
                    val digit = ARABIC_DIGITS_MAP[c]
                    val punct = ARABIC_PUNCTUATION_MAP[c]
                    when {
                        digit != null -> out.append(digit)
                        punct != null -> out.append(punct)
                        else -> out.append(c)
                    }
                }
            }
        }
        flushToken()
        return out.toString()
    }

    private fun transliterateArabicWord(rawWord: String): String {
        val clean = rawWord.filterNot { it == TATWEEL || it == '\u200C' || it == '\u200D' }
        if (clean.isEmpty()) return ""

        val bare = stripDiacritics(clean)
        val voweled = hasExplicitHarakat(clean)

        // Direct lexicon match for unvoweled everyday Arabic & dialect lyric words
        if (!voweled) {
            ARABIC_LEXICON[bare]?.let { return it }

            // Handle attached single-letter proclitics (و/ب/ف/ل/ك) on known lexicon stems
            if (bare.length >= 4 && bare[0] in setOf('و', 'ف', 'ب', 'ك', 'ل')) {
                val stem = bare.substring(1)
                ARABIC_LEXICON[stem]?.let { hit ->
                    val prefix = when (bare[0]) {
                        'و' -> "wa-"
                        'ف' -> "fa-"
                        'ب' -> "bi-"
                        'ك' -> "ka-"
                        else -> "li-"
                    }
                    return prefix + hit
                }
            }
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
            val proclitic = when (bare[0]) {
                'و' -> "wa-"
                'ف' -> "fa-"
                'ب' -> "bi-"
                else -> "ka-"
            }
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

        // Check lexicon on the stem after stripping definite article if unvoweled
        val remainingRaw = clean.substring(startIndex)
        val remainingBare = stripDiacritics(remainingRaw)
        if (!voweled && startIndex > 0 && remainingBare.isNotEmpty()) {
            ARABIC_LEXICON[remainingBare]?.let {
                sb.append(it)
                return sb.toString()
            }
        }

        val letters = parseLetterUnits(remainingRaw)
        if (letters.isEmpty()) return sb.toString()

        val egyptianDotlessYa = !voweled && remainingBare !in MSA_ALIF_MAQSURA_WORDS &&
            (remainingBare.endsWith("نى") || remainingBare.endsWith("تى") ||
                remainingBare.endsWith("كى") || remainingBare.endsWith("لى") ||
                remainingBare.endsWith("بى") || remainingBare.endsWith("مى") ||
                remainingBare.endsWith("حى") || remainingBare.endsWith("دى"))

        // Recognize unvoweled Fa'il active-participle shape (C1 + ا + C2 + C3), e.g., عارف -> aref
        val isActiveParticiple = !voweled && letters.size == 4 &&
            letters[1].base == 'ا' &&
            letters[0].base !in ARABIC_VOWEL_CARRIERS &&
            letters[2].base !in ARABIC_VOWEL_CARRIERS &&
            letters[3].base !in ARABIC_VOWEL_CARRIERS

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

            // When previous unit carried explicit harakat matching a mater lectionis (ِ + ي, ُ + و, َ + ا)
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

            val isVowelEmission = mapped in setOf("a", "aa", "i", "u") || (mapped.isEmpty())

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
            } else if (!voweled && !unit.hasSukun && !isVowelEmission && !isLast) {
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
                        val isPenultimateRootC = letters.size == 3 && i == 1 && next.base !in ARABIC_VOWEL_CARRIERS
                        if (consonantsSinceVowel >= 2 || (isFirst && letters.size >= 3) || isPenultimateRootC) {
                            sb.append('a')
                            consonantsSinceVowel = 0
                        }
                    }
                }
            }
        }

        return cleanTransliteratedWord(sb.toString())
    }

    private fun transliterateUrduWord(rawWord: String): String {
        val clean = rawWord.filterNot { it == TATWEEL || it == '\u200C' || it == '\u200D' }
        if (clean.isEmpty()) return ""

        val bare = stripDiacritics(clean)
        val hasIzafat = clean.endsWith(KASRA) && bare.length >= 2

        matchUrduLexiconWithInflection(bare, hasIzafat)?.let { return it }

        val voweled = hasExplicitHarakat(clean)
        if (!voweled) {
            // Handle common Urdu compound prefixes: بے (be-), نا (naa-), ہم (hum-), بد (bad-), خوش (khush-)
            tryUrduCompoundPrefix(clean, bare, hasIzafat)?.let { return it }

            // Handle hamza-e-izafat ending in ۂ (\u06C2), e.g., نغمۂ -> naghma-e
            if (bare.endsWith('ۂ') && bare.length >= 3) {
                val baseAsHe = bare.dropLast(1) + 'ہ'
                val stem = URDU_LEXICON[baseAsHe] ?: transliterateUrduUnits(baseAsHe)
                return "$stem-e"
            }

            // Handle final ئے (\u0626\u06D2) as izafat after a/o nouns or verbal ending
            if (bare.endsWith("ئے") && bare.length >= 4) {
                val stemWithoutHamzaYe = bare.dropLast(2)
                URDU_LEXICON[stemWithoutHamzaYe]?.let { return "$it-e" }
                if (stemWithoutHamzaYe.endsWith('ا') || stemWithoutHamzaYe.endsWith('و')) {
                    val stem = transliterateUrduUnits(stemWithoutHamzaYe)
                    return if (stemWithoutHamzaYe.length >= 3 && !stem.endsWith("ye")) "$stem-e" else "${stem}ye"
                }
            }
        }

        return transliterateUrduUnits(clean)
    }

    private fun matchUrduLexiconWithInflection(bare: String, hasIzafat: Boolean): String? {
        URDU_LEXICON[bare]?.let { hit ->
            return if (hasIzafat) "$hit-e" else hit
        }
        // Check common plural/oblique suffixes on known lexicon roots
        val suffixes = listOf(
            "وں" to "on",
            "یں" to "ein",
            "یاں" to "iyan",
            "اں" to "an",
        )
        for ((urduSuffix, latinSuffix) in suffixes) {
            if (bare.length > urduSuffix.length + 1 && bare.endsWith(urduSuffix)) {
                val stem = bare.removeSuffix(urduSuffix)
                val baseHit = URDU_LEXICON[stem]
                    ?: URDU_LEXICON[stem + 'ہ']
                    ?: URDU_LEXICON[stem + 'ا']
                    ?: if (stem.endsWith('ی')) URDU_LEXICON[stem.dropLast(1)] else null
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
                val remBare = stripDiacritics(remainder)
                if (remBare in URDU_LEXICON || remBare.length >= 3) {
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
        val voweled = hasExplicitHarakat(clean)
        var consonantsSinceVowel = 0

        for (i in units.indices) {
            val unit = units[i]
            val c = unit.base
            val isFirst = i == 0
            val isLast = i == units.lastIndex
            val prev = units.getOrNull(i - 1)
            val next = units.getOrNull(i + 1)
            val next2 = units.getOrNull(i + 2)

            // Handle aspirated consonant digraph (base + do-chashmi he ھ)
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
                } else if (!voweled && !unit.hasSukun && !isLast && shouldInsertUrduSchwa(units, i, consonantsSinceVowel)) {
                    sb.append('a')
                    consonantsSinceVowel = 0
                }
                continue
            }

            // Voweled long vowels: ِ + ی -> skip extra ya; ُ + و -> skip extra waw
            if (voweled && unit.vowel == null && !unit.hasShadda && !unit.hasSukun &&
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
                    // Consonant glide before vowel carrier (جواب -> jawaab, سوال -> sawaal, آواز -> aawaaz)
                    nextIsVowelGlideTarget -> "w"
                    // Closed -و-ر / -و-ل / -و-ن / -و-د roots favor 'oo' (نور, پھول, جنون)
                    i == units.lastIndex - 1 && next?.base in setOf('ر', 'ل', 'ن', 'ڑ', 'د', 'ت') &&
                        prev?.base !in setOf('د', 'س', 'ش', 'چ') -> "oo"
                    else -> "o"
                }
                'ی', 'ي' -> when {
                    isFirst || unit.vowel != null || unit.hasShadda -> "y"
                    isLast -> "i"
                    next?.base == 'ں' -> "ei"
                    // Consonant glide before vowel carrier (خوشیاں -> khushiyan, خیال -> khayaal, بیان -> bayaan)
                    nextIsVowelGlideTarget -> "y"
                    else -> "ee"
                }
                'ے' -> if (isLast && prev?.base in setOf('ئ', 'ؤ')) "e" else "e"
                'ۓ' -> if (prev?.base in setOf('ا', 'و')) "-e" else "ye"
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
                    isFirst -> "a"
                    isLast -> "a"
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
            } else if (!voweled && !unit.hasSukun && !isVowelEmission && !isLast) {
                if (shouldInsertUrduSchwa(units, i, consonantsSinceVowel)) {
                    // Medial ہ often colors preceding short vowel toward 'e' in Urdu (شہر -> shehar, مہر -> mehar)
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
        val next = units.getOrNull(index + 1) ?: return false
        val next2 = units.getOrNull(index + 2)

        // Check whether next acts as a consonant glide (و/ی before ا/آ/و/ے/ہ) rather than a pure vowel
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
                // Medial ہ inside C1-ہ-C2 (شہر, لہر, ٹہر) behaves as consonant after initial C1
                !(next.base in setOf('ہ', 'ه') && next2 != null && next2.base !in URDU_VOWEL_CARRIERS)
            }
            else -> false
        }

        // Silent-waw after خ (خواب -> khwaab, خواہش -> khwaahish) has no 'a' between خ and و
        if (current.base == 'خ' && next.base == 'و' && next2?.base in setOf('ا', 'آ')) {
            return false
        }

        if (nextIsPureVowelCarrier) return false
        if (consonantsSinceVowel >= 2) return true
        if (index == 0 && units.size >= 2) return true

        // In unvoweled 3-consonant C1-C2-C3 roots (چمن, بدن, خبر, تڑپ, سمجھ, کرم), insert vowel after C2
        val isSecondOfTriConsonant = units.size >= 3 &&
            index == units.lastIndex - 1 &&
            next.base !in URDU_VOWEL_CARRIERS
        return isSecondOfTriConsonant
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
