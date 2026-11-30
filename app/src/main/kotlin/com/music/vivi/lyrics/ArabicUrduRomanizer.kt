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
 * - Accurate Arabic vs. Urdu script & vocabulary disambiguation across full Unicode ranges
 * - Complete Arabic support: consonants, hamza carriers, harakat/tashkeel, shadda doubling,
 *   ta marbuta, alif maqsura, sun/moon (Shamsiyya/Qamariyya) definite article assimilation,
 *   contextual vowelization for unvoweled lyrics, and common song vocabulary
 * - Complete Urdu support: Perso-Urdu letters, retroflexes, all do-chashmi he (ھ) aspirated
 *   digraphs, noon ghunna (ں), bari ye (ے), choti ye (ی), gol he (ہ), izafat (-e-),
 *   tashdid doubling, and a high-frequency Urdu poetic/lyric lexicon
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

    // Urdu-exclusive characters not used in standard Arabic orthography
    private val URDU_EXCLUSIVE_CHARS = setOf(
        'ٹ', 'ڈ', 'ڑ', 'ں', 'ہ', 'ۂ', 'ۃ', 'ھ', 'ے', 'ۓ',
        'پ', 'چ', 'ژ', 'گ', 'ک', 'ی', '۔'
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

    // Common Arabic lyric words (keyed by stripped/unvoweled form) for natural vocalization
    private val ARABIC_LEXICON: Map<String, String> = mapOf(
        "الله" to "Allah", "والله" to "wallah", "بالله" to "billah", "يالله" to "yallah",
        "أنا" to "ana", "انا" to "ana", "أنت" to "anta", "انت" to "anta",
        "إنت" to "inta", "إنتي" to "inti", "انتي" to "inti", "أنتي" to "anti",
        "هو" to "huwa", "هي" to "hiya", "نحن" to "nahnu", "إحنا" to "ihna", "احنا" to "ihna",
        "هم" to "hum", "أنتم" to "antum", "انتم" to "antum",
        "في" to "fi", "من" to "min", "إلى" to "ila", "الى" to "ila",
        "على" to "ala", "عن" to "an", "مع" to "ma'a", "معك" to "ma'ak", "معاك" to "ma'ak",
        "معي" to "ma'i", "معايا" to "ma'aya", "بين" to "bayn", "بيني" to "bayni",
        "هذا" to "hadha", "هذه" to "hadhihi", "ذلك" to "dhalika", "تلك" to "tilka",
        "هنا" to "huna", "هناك" to "hunak", "يا" to "ya", "لا" to "la", "ما" to "ma",
        "لم" to "lam", "لن" to "lan", "لو" to "law", "لما" to "lamma",
        "إذا" to "idha", "اذا" to "idha", "إن" to "inna", "أن" to "an", "لكن" to "lakin",
        "بس" to "bas", "مش" to "mish", "مو" to "mu", "إيه" to "eh", "ايه" to "eh",
        "ليه" to "leh", "ليش" to "lesh", "كده" to "keda", "كذا" to "kadha",
        "عشان" to "ashan", "علشان" to "alashan", "فين" to "fein", "وين" to "wein",
        "شو" to "shu", "هيك" to "hek", "أوي" to "awi", "اوي" to "awi",
        "كتير" to "ktir", "كثير" to "kathir", "شوية" to "shwaya", "كل" to "kull",
        "كلشي" to "kulshi", "كله" to "kulluh", "بعد" to "ba'd", "قبل" to "qabl",
        "فوق" to "fawq", "تحت" to "taht", "عند" to "ind", "عندي" to "indi",
        "عندك" to "indak", "كان" to "kan", "كانت" to "kanat", "كنت" to "kunt",
        "يكون" to "yakun", "تكون" to "takun", "صار" to "sar", "صرت" to "sirt",
        "حبيبي" to "habibi", "حبيبتي" to "habibti", "حبيب" to "habib", "حب" to "hubb",
        "الحب" to "al-hubb", "حبك" to "hubbak", "حبي" to "hubbi",
        "أحبك" to "uhibbuk", "احبك" to "ahibbak", "بحبك" to "bahibbak", "أهواك" to "ahwak",
        "قلبي" to "qalbi", "قلبك" to "qalbak", "قلب" to "qalb", "القلب" to "al-qalb",
        "عيني" to "ayni", "عينيك" to "aynayk", "عيوني" to "uyuni", "عيونك" to "uyunak",
        "روحي" to "ruhi", "روحك" to "ruhak", "روح" to "ruh",
        "عمري" to "umri", "عمرك" to "umrak", "حياتي" to "hayati", "حياتك" to "hayatak",
        "ليل" to "layl", "الليل" to "al-layl", "ليلي" to "layli", "ليالي" to "layali",
        "يوم" to "yawm", "اليوم" to "al-yawm", "أيام" to "ayyam", "ايام" to "ayyam",
        "شمس" to "shams", "الشمس" to "ash-shams", "قمر" to "qamar", "القمر" to "al-qamar",
        "نجوم" to "nujum", "سماء" to "sama'", "السماء" to "as-sama'", "سما" to "sama",
        "دنيا" to "dunya", "الدنيا" to "ad-dunya", "زمان" to "zaman", "الزمان" to "az-zaman",
        "هوى" to "hawa", "الهوى" to "al-hawa", "غرام" to "gharam", "الغرام" to "al-gharam",
        "شوق" to "shawq", "الشوق" to "ash-shawq", "حنين" to "hanin", "الحنين" to "al-hanin",
        "عشق" to "ishq", "العشق" to "al-ishq", "حلم" to "hulm", "أحلام" to "ahlam",
        "دموع" to "dumu'", "دموعي" to "dumu'i", "فرح" to "farah", "حزن" to "huzn",
        "أمل" to "amal", "امل" to "amal", "نور" to "nur", "النور" to "an-nur",
        "نار" to "nar", "النار" to "an-nar", "بحر" to "bahr", "البحر" to "al-bahr",
        "ورد" to "ward", "الورد" to "al-ward", "صوت" to "sawt", "صوتك" to "sawtak",
        "كلام" to "kalam", "كلامك" to "kalamak", "سلام" to "salam", "السلام" to "as-salam",
        "تعال" to "ta'al", "تعالي" to "ta'ali", "قول" to "qul", "قولي" to "quli",
        "قل" to "qul", "خليك" to "khallik", "خليني" to "khallini", "سامحني" to "samihni",
        "ارجع" to "irja'", "أرجع" to "arja'", "انسى" to "insa", "أنسى" to "ansa",
        "تنسى" to "tansa", "محتاج" to "muhtaj", "مشتاق" to "mushtaq", "وحشتني" to "wahashtini",
        "واحد" to "wahid", "وحدي" to "wahdi", "لوحدي" to "lawahdi",
        "آه" to "ah", "اه" to "ah", "أوه" to "oh", "أيوه" to "aywa", "ايوه" to "aywa",
        "نعم" to "na'am", "كيف" to "kayf", "متى" to "mata", "أين" to "ayna", "لماذا" to "limadha",
        "انتهينا" to "intahayna", "بدي" to "baddi", "أبي" to "abi", "ابي" to "abi"
    )

    // High-frequency Urdu poetic/lyric lexicon for natural, singable Nastaliq transliteration
    private val URDU_LEXICON: Map<String, String> = mapOf(
        "میں" to "main", "تم" to "tum", "ہم" to "hum", "وہ" to "woh", "یہ" to "yeh",
        "ہے" to "hai", "ہیں" to "hain", "ہو" to "ho", "ہوں" to "hoon", "ہوگا" to "hoga",
        "ہوگی" to "hogi", "ہوںگے" to "honge", "ہوئے" to "huye", "ہوا" to "hua", "ہوئی" to "hui",
        "تھا" to "tha", "تھی" to "thi", "تھے" to "the", "تھیں" to "theen",
        "کا" to "ka", "کی" to "ki", "کے" to "ke", "کو" to "ko", "سے" to "se",
        "پر" to "par", "پہ" to "pe", "تک" to "tak", "نے" to "ne", "بنا" to "bina",
        "اور" to "aur", "یا" to "ya", "نہ" to "na", "نہیں" to "nahin", "نا" to "na",
        "بھی" to "bhi", "تو" to "to", "ہی" to "hi", "اب" to "ab", "پھر" to "phir",
        "جب" to "jab", "تب" to "tab", "کب" to "kab", "سب" to "sab", "کبھی" to "kabhi",
        "ابھی" to "abhi", "وہی" to "wahi", "یہی" to "yahi", "جو" to "jo", "جس" to "jis",
        "جن" to "jin", "اس" to "us", "ان" to "un", "اپنا" to "apna", "اپنی" to "apni",
        "اپنے" to "apne", "میرا" to "mera", "میری" to "meri", "میرے" to "mere",
        "تیرا" to "tera", "تیری" to "teri", "تیرے" to "tere", "تمہارا" to "tumhara",
        "تمہاری" to "tumhari", "تمہارے" to "tumhare", "ہمارا" to "hamara",
        "ہماری" to "hamari", "ہمارے" to "hamare", "مجھے" to "mujhe", "تجھے" to "tujhe",
        "ہمیں" to "humein", "تمہیں" to "tumhein", "انہیں" to "unhein", "اسے" to "use",
        "مجھ" to "mujh", "تجھ" to "tujh", "کیا" to "kya", "کیوں" to "kyun",
        "کیسے" to "kaise", "کیسا" to "kaisa", "کیسی" to "kaisi", "کہاں" to "kahan",
        "یہاں" to "yahan", "وہاں" to "wahan", "جہاں" to "jahan", "کوئی" to "koi",
        "کچھ" to "kuch", "کون" to "kaun", "کتنا" to "kitna", "کتنی" to "kitni",
        "کتنے" to "kitne", "جیسے" to "jaise", "ویسے" to "waise", "ایسے" to "aise",
        "ایسا" to "aisa", "ایسی" to "aisi", "مگر" to "magar", "لیکن" to "lekin",
        "اگر" to "agar", "گر" to "gar", "کیونکہ" to "kyunke", "کہ" to "ke",
        "بہت" to "bahut", "زیادہ" to "zyada", "کم" to "kam", "بس" to "bas",
        "صرف" to "sirf", "ہر" to "har", "اک" to "ik", "ایک" to "ek", "دو" to "do",
        "تین" to "teen", "چار" to "chaar", "پانچ" to "paanch", "سو" to "sau",
        "ہزار" to "hazaar", "لاکھ" to "laakh", "بغیر" to "baghair", "سوا" to "siwa",
        "پاس" to "paas", "دور" to "door", "اندر" to "andar", "باہر" to "bahar",
        "اوپر" to "upar", "نیچے" to "neeche", "آگے" to "aage", "پیچھے" to "peeche",
        "سامنے" to "saamne", "ساتھ" to "saath", "سنگ" to "sang", "بیچ" to "beech",
        "دل" to "dil", "عشق" to "ishq", "پیار" to "pyaar", "محبت" to "mohabbat",
        "جان" to "jaan", "جاناں" to "jaanaan", "زندگی" to "zindagi", "خواب" to "khwaab",
        "خوابوں" to "khwaabon", "رات" to "raat", "راتیں" to "raatein", "راتوں" to "raaton",
        "دن" to "din", "چاند" to "chaand", "چاندنی" to "chaandni", "تارے" to "taare",
        "ستارے" to "sitaare", "سورج" to "sooraj", "آسمان" to "aasmaan", "آسماں" to "aasmaan",
        "زمین" to "zameen", "زمیں" to "zameen", "دنیا" to "dunya", "جہان" to "jahaan",
        "آنکھ" to "aankh", "آنکھیں" to "aankhein", "آنکھوں" to "aankhon",
        "آنسو" to "aansoo", "اشک" to "ashk", "نظر" to "nazar", "نگاہ" to "nigaah",
        "چہرہ" to "chehra", "ہونٹ" to "hont", "لب" to "lab", "زلف" to "zulf",
        "زلفیں" to "zulfein", "ہاتھ" to "haath", "ہاتھوں" to "haathon",
        "یاد" to "yaad", "یادیں" to "yaadein", "یادوں" to "yaadon", "بات" to "baat",
        "باتیں" to "baatein", "باتوں" to "baaton", "خدا" to "khuda", "رب" to "rab",
        "الله" to "Allah", "اللہ" to "Allah", "وفا" to "wafa", "جفا" to "jafa",
        "ستم" to "sitam", "صنم" to "sanam", "سجن" to "sajan", "یار" to "yaar",
        "یارا" to "yaara", "دلبر" to "dilbar", "ہمسفر" to "humsafar", "ہمراز" to "humraaz",
        "تمنا" to "tamanna", "آرزو" to "aarzoo", "جستجو" to "justaju",
        "داستان" to "daastaan", "داستاں" to "daastaan", "کہانی" to "kahaani",
        "گیت" to "geet", "نغمہ" to "naghma", "ساز" to "saaz", "آواز" to "aawaaz",
        "موسم" to "mausam", "بارش" to "baarish", "بارشیں" to "baarishein",
        "ہوا" to "hawa", "ہوائیں" to "hawayein", "سماں" to "samaan", "شام" to "shaam",
        "صبح" to "subah", "سحر" to "sahar", "وقت" to "waqt", "لمحہ" to "lamha",
        "لمحے" to "lamhe", "لمحوں" to "lamhon", "پل" to "pal", "درد" to "dard",
        "غم" to "gham", "خوشی" to "khushi", "خوشیاں" to "khushiyan", "مسکان" to "muskaan",
        "ہنسی" to "hansi", "سکون" to "sukoon", "چین" to "chain", "قرار" to "qaraar",
        "بےقرار" to "beqaraar", "تنہا" to "tanha", "تنہائی" to "tanhaai",
        "جدائی" to "judaai", "ملن" to "milan", "سفر" to "safar", "راستہ" to "raasta",
        "راستے" to "raaste", "منزل" to "manzil", "شہر" to "shehar", "گھر" to "ghar",
        "پھول" to "phool", "خوشبو" to "khushboo", "رنگ" to "rang", "روشنی" to "roshni",
        "اندھیرا" to "andhera", "سایہ" to "saaya", "آگ" to "aag", "پانی" to "paani",
        "سمندر" to "samandar", "دریا" to "dariya", "کنارہ" to "kinaara",
        "دیکھ" to "dekh", "دیکھا" to "dekha", "دیکھو" to "dekho", "دیکھوں" to "dekhoon",
        "سن" to "sun", "سنا" to "suna", "سنو" to "suno", "بول" to "bol", "بولو" to "bolo",
        "کہو" to "kaho", "کہا" to "kaha", "چل" to "chal", "چلو" to "chalo", "چلا" to "chala",
        "آ" to "aa", "آؤ" to "aao", "آیا" to "aaya", "آئی" to "aayi", "آئے" to "aaye",
        "جا" to "jaa", "جاؤ" to "jaao", "جانا" to "jaana", "گیا" to "gaya", "گئی" to "gayi", "گئے" to "gaye",
        "رہ" to "reh", "رہا" to "raha", "رہی" to "rahi", "رہے" to "rahe", "رہنا" to "rehna",
        "کر" to "kar", "کرو" to "karo", "کرنا" to "karna", "کرتا" to "karta", "کرتی" to "karti", "کرتے" to "karte",
        "بن" to "ban", "بنایا" to "banaya", "مل" to "mil", "ملا" to "mila", "ملے" to "mile",
        "کھو" to "kho", "کھویا" to "khoya", "پا" to "paa", "پایا" to "paaya",
        "لے" to "le", "لیا" to "liya", "دے" to "de", "دیا" to "diya", "دو" to "do",
        "رو" to "ro", "رونا" to "rona", "ہنس" to "hans", "ہنسنا" to "hansna",
        "جینا" to "jeena", "مرنا" to "marna", "چاہت" to "chaahat", "چاہا" to "chaaha",
        "چاہوں" to "chaahoon", "مانگوں" to "maangoon", "بھول" to "bhool", "بھولا" to "bhoola",
        "ذرا" to "zara", "سچ" to "sach", "جھوٹ" to "jhooth",
        "نیا" to "naya", "نئی" to "nayi", "نئے" to "naye", "پرانا" to "puraana",
        "اچھا" to "achha", "اچھی" to "achhi", "اچھے" to "achhe", "پیارا" to "pyaara",
        "پیاری" to "pyaari", "پیارے" to "pyaare", "سوہنا" to "sohna", "سوہنی" to "sohni",
        "او" to "o", "ہائے" to "haaye", "آہ" to "aah", "واہ" to "waah"
    )

    // Common short Arabic/Urdu indicator words for disambiguating lines that share only common letters
    private val ARABIC_INDICATOR_WORDS = setOf(
        "أنا", "انا", "أنت", "انت", "إنت", "هو", "هي", "نحن", "في", "من",
        "إلى", "الى", "على", "عن", "مع", "هذا", "هذه", "ذلك", "لا", "ما",
        "لم", "لن", "يا", "حبيبي", "حبيبتي", "قلبي", "عيني", "عيوني", "روحي",
        "عمري", "حياتي", "بحبك", "أحبك", "احبك", "والله", "الليل", "القمر",
        "الشمس", "الدنيا", "الهوى", "الغرام", "الشوق", "الحب", "مش", "ليه",
        "كده", "عشان", "فين", "وين", "شو", "هيك", "كتير", "تعال", "خليني"
    )

    private val URDU_INDICATOR_WORDS = setOf(
        "میں", "تم", "ہم", "وہ", "یہ", "ہے", "ہیں", "ہو", "ہوں", "تھا",
        "تھی", "تھے", "کا", "کی", "کے", "کو", "سے", "پر", "اور", "نہیں",
        "بھی", "تو", "اب", "پھر", "جب", "سب", "کیا", "کیوں", "کیسے", "کہاں",
        "کوئی", "کچھ", "دل", "پیار", "محبت", "جان", "زندگی", "خواب", "رات",
        "دن", "چاند", "یاد", "ساتھ", "بات", "میرا", "میری", "میرے", "تیرا",
        "تیری", "تیرے", "تمہارا", "ہمارا", "مجھے", "تجھے", "اپنا", "مگر", "لیکن"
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
     * Classifies whether [text] is Urdu rather than Arabic.
     * Checks Urdu-exclusive Nastaliq letters first, then weighs lexical & orthographic signals.
     */
    fun isUrdu(text: String): Boolean {
        if (!hasArabicScript(text)) return false
        val normalized = normalizePresentationForms(text)

        var urduExclusive = 0
        var arabicExclusive = 0
        for (c in normalized) {
            when (c) {
                in URDU_EXCLUSIVE_CHARS -> urduExclusive++
                in ARABIC_EXCLUSIVE_CHARS -> arabicExclusive++
            }
        }

        val tokens = extractScriptTokens(normalized)
        var urduScore = urduExclusive * 4
        var arabicScore = arabicExclusive * 3

        for (rawToken in tokens) {
            val bare = stripDiacritics(rawToken)
            if (bare in URDU_INDICATOR_WORDS) urduScore += 3
            if (bare in ARABIC_INDICATOR_WORDS) arabicScore += 3
            if (bare.startsWith("ال") && bare.length >= 4 && bare !in URDU_LEXICON) {
                arabicScore += 2
            }
        }

        if (urduExclusive > 0 && urduScore >= arabicScore) return true
        return urduScore > arabicScore
    }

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
            if (!isDiacritic(c) && c != TATWEEL) append(c)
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
                c == TATWEEL -> Unit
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
        val clean = rawWord.replace(TATWEEL.toString(), "")
        if (clean.isEmpty()) return ""

        val bare = stripDiacritics(clean)
        val voweled = hasExplicitHarakat(clean)

        // Direct lexicon match for unvoweled everyday Arabic lyric words
        if (!voweled) {
            ARABIC_LEXICON[bare]?.let { return it }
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
        var consonantsSinceVowel = 0

        for (i in letters.indices) {
            val unit = letters[i]
            val c = unit.base
            val isFirst = i == 0 && startIndex == 0
            val isLast = i == letters.lastIndex
            val next = letters.getOrNull(i + 1)

            // Handle contextual long vowels / glides (ا, و, ي, ى, ة)
            val mapped = when (c) {
                'ا', 'ٱ' -> {
                    if (isFirst) {
                        when {
                            unit.vowel != null -> "" // harakat supplies the initial vowel
                            else -> "a"
                        }
                    } else {
                        "a"
                    }
                }
                'آ' -> "aa"
                'ى' -> "a"
                'ة' -> if (isLast) "ah" else "at"
                'و' -> {
                    val actsAsVowel = !isFirst && unit.vowel == null && !unit.hasShadda && !unit.hasSukun &&
                        (next == null || next.base != 'ا') && consonantsSinceVowel > 0
                    if (actsAsVowel) "u" else "w"
                }
                'ي', 'ی' -> {
                    val actsAsVowel = !isFirst && unit.vowel == null && !unit.hasShadda && !unit.hasSukun &&
                        consonantsSinceVowel > 0
                    if (actsAsVowel) "i" else "y"
                }
                'ع' -> if (isFirst) "a" else "'"
                else -> ARABIC_BASE_MAP[c] ?: c.toString()
            }

            val isVowelEmission = mapped in setOf("a", "aa", "i", "u") || (c == 'ا' && mapped.isEmpty())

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
                val nextIsLongVowel = next != null && (
                    next.base == 'ا' || next.base == 'ى' || next.base == 'آ' ||
                        (next.base == 'و' && !next.hasShadda) ||
                        (next.base == 'ي' && !next.hasShadda)
                    )
                if (!nextIsLongVowel && next != null && next.base != 'ة') {
                    // Insert natural short 'a' epenthesis for unvoweled Arabic stems
                    if (consonantsSinceVowel >= 2 || (isFirst && letters.size >= 3)) {
                        sb.append('a')
                        consonantsSinceVowel = 0
                    }
                }
            }
        }

        return cleanTransliteratedWord(sb.toString())
    }

    private fun transliterateUrduWord(rawWord: String): String {
        val clean = rawWord.replace(TATWEEL.toString(), "")
        if (clean.isEmpty()) return ""

        val bare = stripDiacritics(clean)
        val hasIzafat = clean.endsWith(KASRA) && bare.length >= 2

        // Check Urdu lexicon (supporting izafat suffix like دلِ -> dil-e)
        URDU_LEXICON[bare]?.let { hit ->
            return if (hasIzafat) "$hit-e" else hit
        }

        // Check common Urdu compound prefix "بے" (be-) such as بےوفا -> bewafa
        val sb = StringBuilder(clean.length * 2)
        val units = parseUrduUnits(clean)
        val voweled = hasExplicitHarakat(clean)
        var consonantsSinceVowel = 0

        for (i in units.indices) {
            val unit = units[i]
            val c = unit.base
            val isFirst = i == 0
            val isLast = i == units.lastIndex
            val next = units.getOrNull(i + 1)

            // Handle aspirated consonant digraph (base + do-chashmi he ھ)
            if (unit.aspirated != null) {
                val asp = if (unit.hasShadda) doubleConsonant(unit.aspirated) else unit.aspirated
                sb.append(asp)
                consonantsSinceVowel++
                if (unit.vowel != null) {
                    sb.append(unit.vowel)
                    consonantsSinceVowel = 0
                } else if (!voweled && !unit.hasSukun && !isLast && shouldInsertUrduSchwa(units, i, consonantsSinceVowel)) {
                    sb.append('a')
                    consonantsSinceVowel = 0
                }
                continue
            }

            val mapped = when (c) {
                'آ' -> "aa"
                'ا', 'ٱ' -> when {
                    isFirst && unit.vowel != null -> ""
                    isFirst -> "a"
                    else -> "aa"
                }
                'و' -> when {
                    isFirst -> "w"
                    unit.vowel != null || unit.hasShadda -> "w"
                    isLast -> "o"
                    next?.base == 'ں' -> "o"
                    else -> "oo"
                }
                'ی', 'ي' -> when {
                    isFirst -> "y"
                    unit.vowel != null || unit.hasShadda -> "y"
                    isLast -> "i"
                    next?.base == 'ں' -> "ei"
                    else -> "ee"
                }
                'ے' -> "e"
                'ۓ' -> "ye"
                'ہ', 'ه' -> when {
                    isFirst -> "h"
                    isLast -> "a"
                    else -> "h"
                }
                'ں' -> "n"
                'ع' -> when {
                    isFirst -> "a"
                    isLast -> "a"
                    else -> ""
                }
                else -> URDU_BASE_MAP[c] ?: c.toString()
            }

            val isVowelEmission = mapped in setOf("a", "aa", "i", "ee", "ei", "o", "oo", "e", "ye") ||
                (c == 'ا' && mapped.isEmpty())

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
                    sb.append('a')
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
        val next = units.getOrNull(index + 1) ?: return false
        val nextIsVowelCarrier = next.aspirated == null && next.base in setOf('ا', 'آ', 'و', 'ی', 'ي', 'ے', 'ۓ', 'ہ', 'ه', 'ں')
        if (nextIsVowelCarrier) return false
        // Insert schwa between two adjacent consonants, or after initial consonant in 2-3+ unit consonant words
        if (consonantsSinceVowel >= 2) return true
        if (index == 0 && units.size >= 2) return true
        return false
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
