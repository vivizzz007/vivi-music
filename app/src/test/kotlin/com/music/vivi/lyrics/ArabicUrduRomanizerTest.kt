package com.music.vivi.lyrics

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ArabicUrduRomanizerTest {

    @Test
    fun classifiesArabicVsUrduAccurately() {
        val arabicSample = "حبيبي نور العين والليلة فرحة الكبيرة"
        val urduSample = "تم میرے دل کی روشنی ہو اور یہی میرا سہارا ہے"
        val punjabiUrduSample = "جدوں دا میں بنیا رزلا نہ فکر نہ کوئی پروا"

        assertFalse(ArabicUrduRomanizer.classifyIsUrdu(arabicSample, defaultIsUrdu = false))
        assertTrue(ArabicUrduRomanizer.isArabic(arabicSample))

        assertTrue(ArabicUrduRomanizer.classifyIsUrdu(urduSample, defaultIsUrdu = false))
        assertTrue(ArabicUrduRomanizer.isUrdu(urduSample))
        assertTrue(ArabicUrduRomanizer.isUrdu(punjabiUrduSample))
    }

    @Test
    fun detectLanguageUsesScriptMajorityInsteadOfFirstStrayChar() {
        val mostlyUrduWithStrayDevanagari = "तम تم میرے دل کی روشنی ہو اور یہی میری زندگی ہے"
        assertEquals("ur", LyricsRomanizationHelper.detectLanguage(mostlyUrduWithStrayDevanagari))

        val arabicText = "أحبك كثيرا يا قمر الليل ونجوم السماء"
        assertEquals("ar", LyricsRomanizationHelper.detectLanguage(arabicText))
    }

    @Test
    fun arabicPhonologicalAffixesAndDialectLinesWorkCleanly() {
        assertEquals("shukran", ArabicUrduRomanizer.romanizeArabic("شكراً").lowercase())
        assertEquals("qalu", ArabicUrduRomanizer.romanizeArabic("قالوا").lowercase())
        assertEquals("tawil", ArabicUrduRomanizer.romanizeArabic("طويل").lowercase())
        assertEquals("hayat", ArabicUrduRomanizer.romanizeArabic("حياة").lowercase())
        assertEquals("aref", ArabicUrduRomanizer.romanizeArabic("عارف").lowercase())

        assertEquals(
            "habibi nur al-ayn as-saken khayali",
            ArabicUrduRomanizer.romanizeArabic("حبيبي نور العين الساكن خيالي")
        )
        assertEquals(
            "ashiq baqali sinin wala ghayrak fi bali",
            ArabicUrduRomanizer.romanizeArabic("عاشق بقالي سنين ولا غيرك في بالي")
        )
        assertEquals(
            "qalbi daqq lamma shafak",
            ArabicUrduRomanizer.romanizeArabic("قلبي دق لما شافك")
        )
        assertEquals(
            "mushtaq lak mawt ya aghla nasi",
            ArabicUrduRomanizer.romanizeArabic("مشتاقلك موت يا أغلى ناسي")
        )
        assertEquals(
            "kull ma ufakkir fik taruh al-humum",
            ArabicUrduRomanizer.romanizeArabic("كل ما أفكر فيك تروح الهموم")
        )

        val egyptianSample = "قولتلى حبيبى وحشتنى يا قلبى"
        val romanized = ArabicUrduRomanizer.romanizeArabic(egyptianSample)
        assertFalse(ArabicUrduRomanizer.hasArabicScript(romanized))
        assertTrue(romanized.contains("habibi", ignoreCase = true))
    }

    @Test
    fun urduSchwaGlidesAndSuffixRulesWorkCleanly() {
        assertEquals("tarap", ArabicUrduRomanizer.romanizeUrdu("تڑپ").lowercase())
        assertEquals("samajh", ArabicUrduRomanizer.romanizeUrdu("سمجھ").lowercase())
        assertEquals("sawaal", ArabicUrduRomanizer.romanizeUrdu("سوال").lowercase())
        assertEquals("khushiyan", ArabicUrduRomanizer.romanizeUrdu("خوشیاں").lowercase())
        assertEquals("shehar", ArabicUrduRomanizer.romanizeUrdu("شہر").lowercase())
        assertEquals("gunaah", ArabicUrduRomanizer.romanizeUrdu("گناہ").lowercase())
        assertEquals("tabaah", ArabicUrduRomanizer.romanizeUrdu("تباہ").lowercase())
        assertEquals("khwaab", ArabicUrduRomanizer.romanizeUrdu("خواب").lowercase())
        assertEquals("roya", ArabicUrduRomanizer.romanizeUrdu("رویا").lowercase())
    }

    @Test
    fun colloquialUrduAndPunjabiLyricLinesRomanizeNaturally() {
        val expectedPairs = listOf(
            "مینوں سمجھا" to "mainu samjha",
            "نہ تو مینوں آزما" to "na tu mainu aazma",
            "جدوں دا میں بنیا رزلا" to "jadon da main baneya razla",
            "نہ فکر نہ کوئی پروا" to "na fikr na koi parwa",
            "تھام ہاتھ ہوں کھڑا" to "thaam haath hoon khara",
            "تیرے نال ہے نصیب جُڑا" to "tere naal hai naseeb jura",
            "میں آیا تھا لاہور" to "main aaya tha lahore",
            "میں کری تینوں کال" to "main kari tainu call",
            "تو چکدی نہیں فون میرا" to "tu chakdi nahin phone mera",
            "ہنستے یا زیادہ کھانستے ہم" to "hanste ya zyada khaanste hum",
            "سوئے مشکلوں سے اٹھیں، بات بات پہ ہم" to "soye mushkilon se uthein, baat baat pe hum",
            "اور میں گرنے لگوں" to "aur main girne lagoon",
            "اور میرا دل رک جائے" to "aur mera dil ruk jaaye",
            "ایک پل میں یار کے سو روپ دکھ جائیں" to "ek pal mein yaar ke sau roop dikh jaayein",
            "ہم تو کھوئے ہیں شہر میں، یہ شہر کس کا ہے" to "hum to khoye hain shehar mein, yeh shehar kis ka hai",
            "ایک انجان سا قافلہ میرے گرد پھرتا ہے" to "ek anjaan sa qafila mere gird phirta hai",
            "حسن کے بازار میں تو عشق سستا ہے" to "husn ke baazaar mein to ishq sasta hai",
            "کوئی اشارہ آئے کہ ہم کس سمت جائیں" to "koi ishaara aaye ke hum kis simt jaayein",
            "کیا بتاؤں میں کہاں" to "kya bataaon main kahan",
            "ہاں میں گم ہوں، جانا میں ہوں لاپتہ" to "haan main gum hoon, jaana main hoon laapata",
            "تو ہی زمین میری، تو ہی آسماں" to "tu hi zameen meri, tu hi aasmaan",
            "کاش میرے نال ہوندی تو" to "kaash mere naal hondi tu",
            "دل میرے نال لاندی تو" to "dil mere naal laandi tu",
            "تیرے بن تنہا پھِردا" to "tere bin tanha phirda",
            "آ جا سونئے تو آ" to "aa jaa sonye tu aa",
        )

        expectedPairs.forEach { (source, expected) ->
            val actual = ArabicUrduRomanizer.romanizeUrdu(source)
            assertEquals("Mismatch for: $source", expected, actual)
            assertFalse("Unexpected Arabic script left in: $actual", ArabicUrduRomanizer.hasArabicScript(actual))
        }
    }

    @Test
    fun romanizeTextStripsAllArabicScriptCleanly() = runBlocking {
        val lines = listOf(
            "تم میرے دل کی روشنی ہو",
            "تڑپ رہا ہے دل میرا"
        )
        lines.forEach { line ->
            val result = LyricsRomanizationHelper.romanizeText(
                text = line,
                languageHint = "ur",
                context = null
            )
            assertFalse("Expected zero remaining Arabic chars in: $result", ArabicUrduRomanizer.hasArabicScript(result))
            assertTrue("Expected non-blank romanized line", result.isNotBlank())
        }
    }
}
