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

        assertFalse(ArabicUrduRomanizer.classifyIsUrdu(arabicSample, defaultIsUrdu = false))
        assertTrue(ArabicUrduRomanizer.isArabic(arabicSample))

        assertTrue(ArabicUrduRomanizer.classifyIsUrdu(urduSample, defaultIsUrdu = false))
        assertTrue(ArabicUrduRomanizer.isUrdu(urduSample))
    }

    @Test
    fun detectLanguageUsesScriptMajorityInsteadOfFirstStrayChar() {
        // One stray Devanagari character should not override a full Urdu verse
        val mostlyUrduWithStrayDevanagari = "तम تم میرے دل کی روشنی ہو اور یہی میری زندگی ہے"
        assertEquals("ur", LyricsRomanizationHelper.detectLanguage(mostlyUrduWithStrayDevanagari))

        val arabicText = "أحبك كثيرا يا قمر الليل ونجوم السماء"
        assertEquals("ar", LyricsRomanizationHelper.detectLanguage(arabicText))
    }

    @Test
    fun arabicPhonologicalAndVoweledRulesWorkCleanly() {
        assertEquals("shukran", ArabicUrduRomanizer.romanizeArabic("شكراً").lowercase())
        assertEquals("qalu", ArabicUrduRomanizer.romanizeArabic("قالوا").lowercase())
        assertEquals("tawil", ArabicUrduRomanizer.romanizeArabic("طويل").lowercase())
        assertEquals("hayat", ArabicUrduRomanizer.romanizeArabic("حياة").lowercase())
        assertEquals("aref", ArabicUrduRomanizer.romanizeArabic("عارف").lowercase())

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
