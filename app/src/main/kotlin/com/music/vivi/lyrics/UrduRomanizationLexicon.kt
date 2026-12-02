/**
 * vivimusic Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.music.vivi.lyrics

/**
 * Curated Urdu and Punjabi (Shahmukhi) Romanization lexicons and typed verb conjugation roots.
 * Keys are stored in normalized Urdu script (ک, ی, ہ, bare diacritics stripped).
 */
internal object UrduRomanizationLexicon {

    data class VerbStem(
        val singularImperative: String,
        val obliqueStem: String = singularImperative,
    )

    val INDICATOR_WORDS: Set<String> = setOf(
        "میں", "تم", "ہم", "وہ", "یہ", "ہے", "ہیں", "ہو", "ہوں", "تھا",
        "تھی", "تھے", "کا", "کی", "کے", "کو", "سے", "پر", "اور", "نہیں",
        "بھی", "تو", "اب", "پھر", "جب", "سب", "کیا", "کیوں", "کیسے", "کہاں",
        "کوئی", "کچھ", "دل", "پیار", "محبت", "جان", "زندگی", "خواب", "رات",
        "دن", "چاند", "یاد", "ساتھ", "بات", "میرا", "میری", "میرے", "تیرا",
        "تیری", "تیرے", "تمہارا", "ہمارا", "مجھے", "تجھے", "اپنا", "مگر", "لیکن",
        "مینوں", "تینوں", "سانوں", "جدوں", "نال", "ہوندی", "لاندی", "سونیا", "سونئے",
    )

    val EXACT_WORDS: Map<String, String> = mapOf(
        // Pronouns, demonstratives & particles
        "میں" to "main", "تم" to "tum", "ہم" to "hum", "وہ" to "woh", "یہ" to "yeh",
        "ہے" to "hai", "ہیں" to "hain", "ہو" to "ho", "ہوں" to "hoon", "ہوگا" to "hoga",
        "ہوگی" to "hogi", "ہونگے" to "honge", "ہوںگے" to "honge", "ہوئے" to "huye",
        "ہوا" to "hua", "ہوئی" to "hui", "ہونا" to "hona", "ہوتا" to "hota", "ہوتی" to "hoti", "ہوتے" to "hote",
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
        "مجھ" to "mujh", "تجھ" to "tujh", "خود" to "khud", "ہاں" to "haan", "جی" to "ji",
        "کیا" to "kya", "کیوں" to "kyun", "کیسے" to "kaise", "کیسا" to "kaisa", "کیسی" to "kaisi",
        "کہاں" to "kahan", "یہاں" to "yahan", "وہاں" to "wahan", "جہاں" to "jahan",
        "کوئی" to "koi", "کچھ" to "kuch", "کون" to "kaun", "کس" to "kis", "کسے" to "kise", "کسی" to "kisi",
        "کتنا" to "kitna", "کتنی" to "kitni", "کتنے" to "kitne",
        "جیسے" to "jaise", "ویسے" to "waise", "ایسے" to "aise", "ایسا" to "aisa", "ایسی" to "aisi",
        "مگر" to "magar", "لیکن" to "lekin", "اگر" to "agar", "گر" to "gar", "کیونکہ" to "kyunke", "کہ" to "ke",
        "بہت" to "bahut", "زیادہ" to "zyada", "کم" to "kam", "بس" to "bas", "صرف" to "sirf",
        "ہر" to "har", "اک" to "ik", "ایک" to "ek", "دو" to "do", "تین" to "teen", "چار" to "chaar", "پانچ" to "paanch",
        "چھ" to "chhe", "سات" to "saat", "آٹھ" to "aath", "نو" to "nau", "دس" to "das",
        "سو" to "sau", "ہزار" to "hazaar", "لاکھ" to "laakh", "بغیر" to "baghair", "سوا" to "siwa",
        "پاس" to "paas", "دور" to "door", "اندر" to "andar", "باہر" to "bahar",
        "اوپر" to "upar", "نیچے" to "neeche", "آگے" to "aage", "پیچھے" to "peeche",
        "سامنے" to "saamne", "ساتھ" to "saath", "سنگ" to "sang", "بیچ" to "beech",
        "ادھر" to "idhar", "جدھر" to "jidhar", "کدھر" to "kidhar", "گرد" to "gird", "سمت" to "simt",
        "لئے" to "liye", "لیے" to "liye", "والا" to "wala", "والی" to "wali", "والے" to "wale",
        "سا" to "sa", "سی" to "si", "دونوں" to "donon",
        "تھوڑا" to "thora", "تھوڑی" to "thori", "تھوڑے" to "thore",
        "کھڑا" to "khara", "کھڑی" to "khari", "کھڑے" to "khade", "سبھی" to "sabhi",

        // Punjabi (Shahmukhi) lyric vocabulary
        "مینوں" to "mainu", "تینوں" to "tainu", "سانوں" to "saanu", "اوہنوں" to "ohnu", "ایہنوں" to "ehnu",
        "جدوں" to "jadon", "کدوں" to "kadon", "اوہدوں" to "ohdon", "اودوں" to "odon",
        "دا" to "da", "دی" to "di", "دے" to "de", "دیاں" to "diyan",
        "نال" to "naal", "نوں" to "nu", "توں" to "ton", "وچ" to "vich", "ایہہ" to "eh", "اوہ" to "oh",
        "کدی" to "kadi", "ایویں" to "aiven", "اویں" to "oven", "کیویں" to "kiven", "جیویں" to "jiven",
        "بنیا" to "baneya", "کری" to "kari", "چکدی" to "chakdi", "چکدا" to "chakda", "چکدے" to "chakde",
        "ہوندی" to "hondi", "ہوندا" to "honda", "ہوندے" to "honde",
        "لاندی" to "laandi", "لاندا" to "laanda", "لاندے" to "laande",
        "پھردا" to "phirda", "پھردی" to "phirdi", "پھردے" to "phirde",
        "سونیا" to "soniya", "سونئے" to "sonye", "سوہنا" to "sohna", "سوہنی" to "sohni",
        "سوہنیا" to "sohniya", "سوہنئے" to "sohniye", "سجنا" to "sajna", "سجن" to "sajan",
        "ماہیا" to "mahiya", "ماہی" to "mahi", "ڈھولا" to "dhola", "ڈھولنا" to "dholna",
        "ہانیا" to "haaniya", "جند" to "jind", "جندڑی" to "jindri", "پنڈ" to "pind",
        "چن" to "chann", "چنا" to "channa", "ربا" to "rabba", "وے" to "ve", "نی" to "ni",
        "کتھے" to "kithe", "اوتھے" to "othe", "ایتھے" to "ithe", "جیندا" to "jeenda", "جیندی" to "jeendi",
        "چنگا" to "changa", "چنگی" to "changi", "چنگے" to "change", "کلا" to "kalla", "کلے" to "kalle",
        "اکھ" to "akh", "اکھاں" to "akhaan", "اکھیاں" to "akhiyan", "مکھ" to "mukh", "مکھڑا" to "mukhra",
        "ویلا" to "vela", "ویلے" to "vele", "عشقے" to "ishqe", "بولاں" to "bolan", "کجھ" to "kujh", "سبھ" to "sabh",
        "ویکھ" to "vekh", "ویکھیا" to "vekheya", "پھڑ" to "phar", "چھڈ" to "chhad", "ٹر" to "tur", "ونڈ" to "wand",
        "رزلا" to "razla", "رل" to "rul", "رليا" to "ruleya", "رلی" to "ruli",

        // High-frequency nouns, imagery & poetic/pop words
        "دل" to "dil", "جگر" to "jigar", "عشق" to "ishq", "عاشق" to "aashiq", "عاشقی" to "aashiqui",
        "پیار" to "pyaar", "محبت" to "mohabbat", "چاہت" to "chaahat",
        "جان" to "jaan", "جاناں" to "jaanaan", "جانا" to "jaana", "جانم" to "jaanam", "زندگی" to "zindagi",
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
        "ستم" to "sitam", "صنم" to "sanam", "یار" to "yaar", "یارا" to "yaara", "دلبر" to "dilbar", "دلدار" to "dildaar",
        "ہمسفر" to "humsafar", "ہمراز" to "humraaz", "ہمدم" to "humdam", "ہمدرد" to "humdard",
        "تمنا" to "tamanna", "آرزو" to "aarzoo", "جستجو" to "justaju", "داستان" to "daastaan", "داستاں" to "daastaan",
        "کہانی" to "kahaani", "کہانیاں" to "kahaaniyan", "گیت" to "geet", "نغمہ" to "naghma", "ساز" to "saaz", "آواز" to "aawaaz",
        "موسم" to "mausam", "بارش" to "baarish", "بارشیں" to "baarishein", "ہوا" to "hawa", "ہوائیں" to "hawayein",
        "سماں" to "samaan", "شام" to "shaam", "صبح" to "subah", "سحر" to "sahar", "وقت" to "waqt",
        "لمحہ" to "lamha", "لمحے" to "lamhe", "لمحوں" to "lamhon", "پل" to "pal",
        "درد" to "dard", "غم" to "gham", "زخم" to "zakhm", "زخمی" to "zakhmi", "مرہم" to "marham",
        "خوش" to "khush", "خوشی" to "khushi", "خوشیاں" to "khushiyan", "خوشبو" to "khushboo",
        "مسکان" to "muskaan", "ہنسی" to "hansi", "سکون" to "sukoon", "جنون" to "junoon", "فتور" to "fitoor", "سرور" to "suroor",
        "نور" to "noor", "حور" to "hoor", "غرور" to "ghuroor", "قصور" to "qusoor", "حضور" to "huzoor", "ضرور" to "zaroor",
        "چین" to "chain", "بےچین" to "bechain", "قرار" to "qaraar", "بےقرار" to "beqaraar",
        "تنہا" to "tanha", "تنہائی" to "tanhaai", "جدائی" to "judaai", "جدا" to "juda", "ملن" to "milan",
        "سفر" to "safar", "راستہ" to "raasta", "راستے" to "raaste", "راستوں" to "raaston", "منزل" to "manzil",
        "شہر" to "shehar", "شہروں" to "shehron", "گھر" to "ghar", "آنچل" to "aanchal", "آنگن" to "aangan",
        "محفل" to "mehfil", "محبوب" to "mehboob", "پھول" to "phool", "دھول" to "dhool", "دھوپ" to "dhoop",
        "رنگ" to "rang", "روشنی" to "roshni", "اندھیرا" to "andhera", "سایہ" to "saaya", "آگ" to "aag", "پانی" to "paani",
        "سمندر" to "samandar", "دریا" to "dariya", "کنارہ" to "kinaara", "نظارہ" to "nazaara",
        "دوست" to "dost", "افسوس" to "afsos", "خاموش" to "khamosh", "موت" to "maut", "شوق" to "shauq", "خوف" to "khauf",
        "فوج" to "fauj", "دولت" to "daulat", "رونق" to "raunaq",
        "دیر" to "der", "شیر" to "sher", "تیز" to "tez", "خیر" to "khair", "غیر" to "ghair", "قید" to "qaid", "عیش" to "aish",
        "پریشان" to "pareshan", "دیوانہ" to "deewaana", "دیوانی" to "deewaani", "دیوانے" to "deewaane",
        "زمانہ" to "zamaana", "زمانے" to "zamaane", "افسانہ" to "afsaana", "بیگانہ" to "begaana", "پروانہ" to "parwaana",
        "جلوہ" to "jalwa", "وعدہ" to "wada", "پردہ" to "parda", "پردے" to "parde", "پردوں" to "pardon",
        "نشہ" to "nasha", "نشے" to "nashe", "قصہ" to "qissa", "شمع" to "shama",
        "گناہ" to "gunaah", "پناہ" to "panaah", "تباہ" to "tabaah", "راہ" to "raah", "چاہ" to "chaah", "گواہ" to "gawaah",
        "سوال" to "sawaal", "جواب" to "jawaab", "جواں" to "jawaan", "خیال" to "khayaal", "بیان" to "bayaan", "قیامت" to "qayaamat",
        "صبر" to "sabr", "شخص" to "shakhs", "بخت" to "bakht", "سخت" to "sakht", "تخت" to "takht", "مفت" to "muft",
        "جشن" to "jashn", "حسن" to "husn", "شرم" to "sharam", "نرم" to "naram", "گرم" to "garam", "کرم" to "karam",
        "چمن" to "chaman", "وطن" to "watan", "بدن" to "badan", "کفن" to "kafan", "قدم" to "qadam", "بھرم" to "bharam",
        "قسمت" to "qismat", "مقدر" to "muqaddar", "حقیقت" to "haqeeqat", "ضرورت" to "zaroorat",
        "تڑپ" to "tarap", "چمک" to "chamak", "فلک" to "falak", "خبر" to "khabar", "اثر" to "asar", "قدر" to "qadar",
        "یقین" to "yaqeen", "حسین" to "haseen", "نصیب" to "naseeb", "قریب" to "qareeb", "غریب" to "ghareeb",
        "تقدیر" to "taqdeer", "تصویر" to "tasveer", "فقیر" to "fakeer", "اسیر" to "aseer", "نیند" to "neend", "سینہ" to "seena",
        "فکر" to "fikr", "پروا" to "parwa", "پرواہ" to "parwaah", "گم" to "gum", "صحیح" to "sahi", "سہی" to "sahi",
        "بھلا" to "bhala", "شراب" to "sharaab", "ناراض" to "naaraaz", "راز" to "raaz",
        "مسئلہ" to "masla", "اسلحہ" to "aslaha", "انجان" to "anjaan", "قافلہ" to "qafila", "بازار" to "baazaar",
        "سستا" to "sasta", "مہنگا" to "mehnga", "اشارہ" to "ishaara", "اشارے" to "ishaare", "لاپتہ" to "laapata", "پتہ" to "pata",
        "آسرا" to "aasra", "آسرے" to "aasre", "آسراے" to "aasre",
        "فاصلہ" to "faasla", "فاصلے" to "faasle", "فاصلوں" to "faaslon",
        "مشکل" to "mushkil", "مشکلیں" to "mushkilein", "مشکلوں" to "mushkilon",
        "روپ" to "roop", "دکھ" to "dukh", "سکھ" to "sukh", "ذرا" to "zara", "سچ" to "sach", "جھوٹ" to "jhooth", "غلط" to "ghalat",
        "سانس" to "saans", "سانسیں" to "saansein", "سانسوں" to "saanson", "دھڑکن" to "dhadkan", "عزت" to "izzat",
        "عادت" to "aadat", "حالت" to "haalat", "راحت" to "raahat", "اجازت" to "ijaazat", "شکایت" to "shikaayat",
        "گلا" to "gila", "شکوہ" to "shikwa", "دعا" to "dua", "دعائیں" to "duayein", "صدا" to "sada", "وفادار" to "wafadaar",
        "نیا" to "naya", "نئی" to "nayi", "نئے" to "naye", "پرانا" to "puraana", "پرانی" to "puraani", "پرانے" to "puraane",
        "اچھا" to "achha", "اچھی" to "achhi", "اچھے" to "achhe", "برا" to "bura", "بری" to "buri", "برے" to "bure",
        "پیارا" to "pyaara", "پیاری" to "pyaari", "پیارے" to "pyaare", "کاش" to "kaash", "شاید" to "shayad", "الوداع" to "alvida",
        "او" to "o", "ہائے" to "haaye", "آہ" to "aah", "واہ" to "waah", "ارے" to "arey", "کونسا" to "kaunsa",

        // Common verbs / irregular participles & forms
        "آ" to "aa", "آؤ" to "aao", "آیا" to "aaya", "آئی" to "aayi", "آئے" to "aaye", "آئیں" to "aayein", "آؤں" to "aaon", "آنا" to "aana",
        "جا" to "jaa", "جاؤ" to "jaao", "جانا" to "jaana", "جائے" to "jaaye", "جائیں" to "jaayein", "جاؤں" to "jaaon",
        "جاتا" to "jaata", "جاتی" to "jaati", "جاتے" to "jaate", "گیا" to "gaya", "گئی" to "gayi", "گئے" to "gaye",
        "آتا" to "aata", "آتی" to "aati", "آتے" to "aate",
        "کھو" to "kho", "کھویا" to "khoya", "کھوئے" to "khoye", "کھوئی" to "khoyi", "کھوئیں" to "khoyein", "کھونا" to "khona",
        "سو" to "so", "سویا" to "soya", "سوئے" to "soye", "سوئی" to "soyi", "سوئیں" to "soyein", "سونا" to "sona",
        "رو" to "ro", "رویا" to "roya", "روئے" to "roye", "روئی" to "royi", "روئیں" to "royein", "رونا" to "rona",
        "پا" to "paa", "پایا" to "paaya", "پائے" to "paaye", "پائی" to "paayi", "پائیں" to "paayein", "پانا" to "paana",
        "لا" to "laa", "لایا" to "laaya", "لائے" to "laaye", "لائی" to "laayi", "لائیں" to "laayein", "لانا" to "laana",
        "گا" to "gaa", "گایا" to "gaaya", "گائے" to "gaaye", "گانا" to "gaana",
        "لے" to "le", "لیا" to "liya", "لی" to "li", "لوں" to "loon", "لیں" to "lein", "لینا" to "lena",
        "دے" to "de", "دیا" to "diya", "دوں" to "doon", "دیں" to "dein", "دینا" to "dena",
        "پی" to "pee", "پیا" to "piya", "پینا" to "peena", "جی" to "jee", "جیا" to "jiya", "جینا" to "jeena",
        "پڑا" to "para", "پڑی" to "pari", "پڑے" to "pare", "پڑتا" to "parta",
        "لگ" to "lag", "لگا" to "laga", "لگی" to "lagi", "لگے" to "lage", "لگوں" to "lagoon", "لگیں" to "lagein",
        "بیٹھ" to "baith", "بیٹھا" to "baitha", "بیٹھی" to "baithi", "بیٹھے" to "baithe", "بیٹھوں" to "baithoon",
        "چھوڑ" to "chhod", "چھوڑا" to "chhoda", "چھوڑی" to "chhodi", "چھوڑے" to "chhode", "چھوڑو" to "chhodo", "چھوڑوں" to "chhodoon",
        "بتا" to "bata", "بتایا" to "bataaya", "بتائے" to "bataaye", "بتاؤ" to "batao", "بتاؤں" to "bataaon", "بتائیں" to "bataayein", "بتانا" to "bataana",
        "سنا" to "suna", "سنایا" to "sunaaya", "سنائے" to "sunaaye", "سنو" to "suno", "سنوں" to "sunoon", "سننا" to "sunna",
        "کہو" to "kaho", "کہا" to "kaha", "کہے" to "kahe", "کہی" to "kahi", "کہوں" to "kahoon", "کہنا" to "kehna",
        "کر" to "kar", "کرو" to "karo", "کرنا" to "karna", "کرتا" to "karta", "کرتی" to "karti", "کرتے" to "karte", "کروں" to "karoon", "کریں" to "karein", "کرے" to "kare",
        "رہ" to "reh", "رہا" to "raha", "رہی" to "rahi", "رہے" to "rahe", "رہیں" to "rahein", "رہوں" to "rahoon", "رہنا" to "rehna", "سہنا" to "sehna",

        // Common English loanwords & cities in Urdu script
        "لاہور" to "lahore", "کراچی" to "karachi", "اسلام" to "islam", "دلی" to "dilli",
        "فون" to "phone", "کال" to "call", "گلاس" to "glass", "میسج" to "message",
        "ٹی" to "tee", "وائی" to "wai", "ٹائم" to "time", "نائٹ" to "night", "لائٹ" to "light",
        "شو" to "show", "شوز" to "shows", "موڈ" to "mood", "روڈ" to "road", "زون" to "zone",
        "کار" to "car", "بیٹ" to "beat", "ریپ" to "rap", "گیم" to "game", "فیم" to "fame",
        "فلو" to "flow", "سلو" to "slow", "ہائی" to "high", "کول" to "cool", "بریک" to "break",
        "سٹائل" to "style", "سمائل" to "smile", "بلیک" to "black", "ٹریک" to "track",
    )

    // Explicit verb stems: safely inflected with valid Urdu/Punjabi verbal suffixes
    val VERB_ROOTS: Map<String, VerbStem> = mapOf(
        "سمجھ" to VerbStem("samajh", "samjh"),
        "پھر" to VerbStem("phir"),
        "گر" to VerbStem("gir"),
        "رک" to VerbStem("ruk"),
        "لگ" to VerbStem("lag"),
        "جڑ" to VerbStem("jur"),
        "تھام" to VerbStem("thaam"),
        "بانٹ" to VerbStem("baant"),
        "ہنس" to VerbStem("hans"),
        "کھانس" to VerbStem("khaans"),
        "اٹھ" to VerbStem("uth"),
        "چک" to VerbStem("chak"),
        "مانگ" to VerbStem("maang"),
        "بھر" to VerbStem("bhar"),
        "پھنس" to VerbStem("phans"),
        "برس" to VerbStem("baras", "bars"),
        "ترس" to VerbStem("taras", "tars"),
        "چمک" to VerbStem("chamak", "chamk"),
        "دھڑک" to VerbStem("dhadak", "dhadk"),
        "مہک" to VerbStem("mehak", "mehk"),
        "بہک" to VerbStem("behak", "behk"),
        "تڑپ" to VerbStem("tarap", "tarp"),
        "نکل" to VerbStem("nikal", "nikl"),
        "بکھر" to VerbStem("bikhar", "bikhr"),
        "سمٹ" to VerbStem("simat", "simt"),
        "پگھل" to VerbStem("pighal", "pighl"),
        "گزر" to VerbStem("guzar", "guzr"),
        "ابھر" to VerbStem("ubhar", "ubhr"),
        "سنور" to VerbStem("sanwar", "sanwr"),
        "مل" to VerbStem("mil"),
        "بن" to VerbStem("ban"),
        "سن" to VerbStem("sun"),
        "چن" to VerbStem("chun"),
        "بجھ" to VerbStem("bujh"),
        "جل" to VerbStem("jal"),
        "چل" to VerbStem("chal"),
        "ہل" to VerbStem("hil"),
        "کھل" to VerbStem("khil"),
        "دکھ" to VerbStem("dikh"),
        "لکھ" to VerbStem("likh"),
        "سیکھ" to VerbStem("seekh"),
        "دیکھ" to VerbStem("dekh"),
        "پوچھ" to VerbStem("poochh"),
        "بھول" to VerbStem("bhool"),
        "ڈوب" to VerbStem("doob"),
        "ٹوٹ" to VerbStem("toot"),
        "چھوٹ" to VerbStem("chhoot"),
        "لوٹ" to VerbStem("laut"),
        "سوچ" to VerbStem("soch"),
        "روک" to VerbStem("rok"),
        "کھول" to VerbStem("khol"),
        "بول" to VerbStem("bol"),
        "تول" to VerbStem("tol"),
        "رول" to VerbStem("rol"),
        "ڈھونڈ" to VerbStem("dhoond"),
        "پہنچ" to VerbStem("pahunch"),
        "چاہ" to VerbStem("chaah"),
        "سہ" to VerbStem("seh"),
        "بہ" to VerbStem("beh"),
        "پڑھ" to VerbStem("parh"),
        "چڑھ" to VerbStem("charh"),
        "لڑ" to VerbStem("lar"),
        "مڑ" to VerbStem("mur"),
        "بڑھ" to VerbStem("barh"),
        "پکڑ" to VerbStem("pakar", "pakr"),
        "تھک" to VerbStem("thak"),
        "جگ" to VerbStem("jag"),
        "جاگ" to VerbStem("jaag"),
        "بھاگ" to VerbStem("bhaag"),
        "مار" to VerbStem("maar"),
        "ہار" to VerbStem("haar"),
        "جیت" to VerbStem("jeet"),
        "پکار" to VerbStem("pukaar"),
        "گزار" to VerbStem("guzaar"),
        "سنوار" to VerbStem("sanwaar"),
        "اتار" to VerbStem("utaar"),
        "نبھا" to VerbStem("nibha"),
        "بھلا" to VerbStem("bhula"),
        "رلا" to VerbStem("rula"),
        "جلا" to VerbStem("jala"),
        "بلا" to VerbStem("bula"),
        "مٹا" to VerbStem("mita"),
        "سجا" to VerbStem("saja"),
        "بچا" to VerbStem("bacha"),
        "چھپا" to VerbStem("chhupa"),
        "دکھا" to VerbStem("dikha"),
        "سکھا" to VerbStem("sikha"),
        "بنا" to VerbStem("bana"),
        "اڑا" to VerbStem("uda"),
        "گرا" to VerbStem("gira"),
        "آزما" to VerbStem("aazma"),
        "شرما" to VerbStem("sharma"),
        "گھبرا" to VerbStem("ghabra"),
        "مسکرا" to VerbStem("muskura"),
        "گنگنا" to VerbStem("gunguna"),
        "لڑکھڑا" to VerbStem("larkhara"),
    )

    val VERB_SUFFIXES: List<Pair<String, Boolean>> = listOf(
        // suffix to usesObliqueStem (true for vowel-initial / short endings)
        "نا" to false, "نی" to false, "نے" to false,
        "تا" to false, "تی" to false, "تے" to false,
        "دا" to false, "دی" to false, "دے" to false, "دیاں" to false,
        "یا" to true, "ئی" to true, "ئے" to true, "ئیں" to true,
        "وں" to true, "ؤں" to true, "یں" to true,
        "ا" to true, "ی" to true, "ے" to true, "و" to true,
    )

    fun conjugateVerb(bare: String): String? {
        VERB_ROOTS[bare]?.let { return it.singularImperative }
        for ((suffix, useOblique) in VERB_SUFFIXES) {
            if (bare.length > suffix.length && bare.endsWith(suffix)) {
                val stemKey = bare.removeSuffix(suffix)
                val stem = VERB_ROOTS[stemKey] ?: continue
                val base = if (useOblique) stem.obliqueStem else stem.singularImperative
                val endsInVowel = base.lastOrNull() in setOf('a', 'e', 'i', 'o', 'u')
                val latinSuffix = when (suffix) {
                    "نا" -> "na"
                    "نی" -> "ni"
                    "نے" -> "ne"
                    "تا" -> "ta"
                    "تی" -> "ti"
                    "تے" -> "te"
                    "دا" -> "da"
                    "دی" -> "di"
                    "دے" -> "de"
                    "دیاں" -> "diyan"
                    "یا" -> if (endsInVowel) "ya" else "eya"
                    "ئی" -> if (endsInVowel) "yi" else "i"
                    "ئے" -> "ye"
                    "ئیں" -> "yein"
                    "وں" -> if (endsInVowel) "oon" else "oon"
                    "ؤں" -> if (base.endsWith("a")) "on" else "aon"
                    "یں" -> if (endsInVowel) "yein" else "ein"
                    "ا" -> if (endsInVowel) "ya" else "a"
                    "ی" -> if (endsInVowel) "yi" else "i"
                    "ے" -> if (endsInVowel) "ye" else "e"
                    "و" -> if (endsInVowel) "o" else "o"
                    else -> ""
                }
                return if (base.endsWith("a") && latinSuffix == "a") base else base + latinSuffix
            }
        }
        return null
    }
}
