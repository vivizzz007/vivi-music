package com.music.vivi.ui.theme

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class CustomFontMetadataTest {

    private fun bundledFont(name: String): File {
        val candidates = listOf(
            File("src/main/res/font/$name"),
            File("app/src/main/res/font/$name"),
        )
        return candidates.firstOrNull { it.exists() }
            ?: error("Bundled font not found for test: $name")
    }

    @Test
    fun variableBundledFontsExposeWghtAxes() {
        val outfitMeta = inspectFontFile(bundledFont("outfit.ttf"))
        assertNotNull(outfitMeta)
        assertTrue(outfitMeta!!.isVariableWeight)
        assertEquals(100f, outfitMeta.wghtAxis!!.min, 0.01f)
        assertEquals(900f, outfitMeta.wghtAxis!!.max, 0.01f)
        assertEquals(
            listOf(100, 200, 300, 400, 500, 600, 700, 800, 900),
            resolveVariableWeights(outfitMeta.wghtAxis!!)
        )

        val jakartaMeta = inspectFontFile(bundledFont("plus_jakarta_sans.ttf"))
        assertNotNull(jakartaMeta)
        assertTrue(jakartaMeta!!.isVariableWeight)
        assertEquals(200f, jakartaMeta.wghtAxis!!.min, 0.01f)
        assertEquals(800f, jakartaMeta.wghtAxis!!.max, 0.01f)
        assertEquals(
            listOf(200, 300, 400, 500, 600, 700, 800),
            resolveVariableWeights(jakartaMeta.wghtAxis!!)
        )
    }

    @Test
    fun staticBundledFontsReportExactOs2Weights() {
        val cases = listOf(
            "poppins_w300.ttf" to 300,
            "poppins_w400.ttf" to 400,
            "poppins_w500.ttf" to 500,
            "poppins_w600.ttf" to 600,
            "poppins_w700.ttf" to 700,
            "bbh_bartle_regular.ttf" to 400,
        )
        for ((fileName, expectedWeight) in cases) {
            val file = bundledFont(fileName)
            val meta = inspectFontFile(file)
            assertNotNull("Expected metadata for $fileName", meta)
            assertFalse(meta!!.isVariableWeight)
            assertEquals(expectedWeight, meta.weightClass)
            assertEquals(expectedWeight, resolveStaticFontWeight(file, meta))
        }
    }

    @Test
    fun resolvesNonMultipleVariableBoundsCleanly() {
        val narrow = AxisRange(min = 250f, default = 400f, max = 650f)
        assertEquals(
            listOf(250, 300, 400, 500, 600, 650),
            resolveVariableWeights(narrow)
        )
    }

    @Test
    fun infersWeightsFromStaticFilenamesBeforeFallingBack() {
        assertEquals(600, inferWeightFromFileName("Inter-SemiBold.ttf"))
        assertEquals(800, inferWeightFromFileName("PlusJakartaSans-ExtraBold.ttf"))
        assertEquals(200, inferWeightFromFileName("SFPro-UltraLight.ttf"))
        assertEquals(500, inferWeightFromFileName("Roboto_Medium.otf"))
        assertEquals(700, inferWeightFromFileName("GoogleSans-Bold.ttf"))
        assertEquals(300, inferWeightFromFileName("Outfit-Light.ttf"))
        assertEquals(400, inferWeightFromFileName("Custom-Regular.ttf"))
        assertNull(inferWeightFromFileName("MyCoolDisplayFont.ttf"))
    }

    @Test
    fun invalidFontFilesReturnNullSafely() {
        val tmp = File.createTempFile("not_a_font", ".ttf")
        try {
            tmp.writeText("definitely not sfnt bytes")
            assertNull(inspectFontFile(tmp))
        } finally {
            tmp.delete()
        }
    }
}
