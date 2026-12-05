package com.music.vivi.ui.component

import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PlayerSliderThicknessTest {

    @Test
    fun sanitizeClampsSnapsAndHandlesNonFiniteInputs() {
        assertEquals(1.0f, sanitizePlayerSliderThickness(1.0f), 0.0001f)
        assertEquals(1.0f, sanitizePlayerSliderThickness(0.99999f), 0.0001f)
        assertEquals(0.4f, sanitizePlayerSliderThickness(0.1f), 0.0001f)
        assertEquals(2.0f, sanitizePlayerSliderThickness(3.5f), 0.0001f)
        assertEquals(1.3f, sanitizePlayerSliderThickness(1.26f), 0.0001f)
        assertEquals(DEFAULT_PLAYER_SLIDER_THICKNESS, sanitizePlayerSliderThickness(Float.NaN), 0.0001f)
        assertEquals(DEFAULT_PLAYER_SLIDER_THICKNESS, sanitizePlayerSliderThickness(Float.POSITIVE_INFINITY), 0.0001f)
    }

    @Test
    fun defaultThicknessPreservesOriginalDimensions() {
        assertTrue(isDefaultPlayerSliderThickness(1.0f))
        assertFalse(isDefaultPlayerSliderThickness(1.2f))

        assertEquals(16.dp.value, scaledDefaultSliderTrackHeight(1.0f).value, 0.001f)
        assertEquals(4.dp.value, scaledWavySliderStrokeWidth(4.dp, 1.0f).value, 0.001f)
        assertEquals(5.dp.value, scaledWavySliderStrokeWidth(5.dp, 1.0f).value, 0.001f)
        assertEquals(8.dp.value, scaledWavySliderThumbRadius(1.0f).value, 0.001f)
        assertEquals(10.dp.value, scaledSlimSliderHeight(isActive = false, scale = 1.0f).value, 0.001f)
        assertEquals(16.dp.value, scaledSlimSliderHeight(isActive = true, scale = 1.0f).value, 0.001f)
        assertEquals(7.25.dp.value, scaledThinSliderHeight(isActive = false, scale = 1.0f).value, 0.001f)
        assertEquals(12.dp.value, scaledThinSliderHeight(isActive = true, scale = 1.0f).value, 0.001f)
    }

    @Test
    fun scaledBoundsProducePositiveProportionalDimensions() {
        assertEquals(6.4f, scaledDefaultSliderTrackHeight(0.4f).value, 0.01f)
        assertEquals(32.0f, scaledDefaultSliderTrackHeight(2.0f).value, 0.01f)
        assertEquals(2.0f, scaledWavySliderStrokeWidth(5.dp, 0.4f).value, 0.01f)
        assertEquals(10.0f, scaledWavySliderStrokeWidth(5.dp, 2.0f).value, 0.01f)
        assertEquals(4.0f, scaledSlimSliderHeight(isActive = false, scale = 0.4f).value, 0.01f)
        assertEquals(32.0f, scaledSlimSliderHeight(isActive = true, scale = 2.0f).value, 0.01f)
    }

    @Test
    fun wavyContainerHeightPreservesWaveHeadroomAcrossAllThicknesses() {
        val wavyDefault = scaledWavySliderStrokeWidth(4.dp, 1.0f)
        val wavyDouble = scaledWavySliderStrokeWidth(4.dp, 2.0f)
        val expressiveDefault = scaledWavySliderStrokeWidth(5.dp, 1.0f)
        val expressiveDouble = scaledWavySliderStrokeWidth(5.dp, 2.0f)

        assertEquals(10.dp.value, scaledWavyIndicatorContainerHeight(wavyDefault).value, 0.01f)
        assertEquals(11.dp.value, scaledWavyIndicatorContainerHeight(expressiveDefault).value, 0.01f)
        assertEquals(16.dp.value, scaledWavyIndicatorContainerHeight(wavyDouble).value, 0.01f)
        assertEquals(20.dp.value, scaledWavyIndicatorContainerHeight(expressiveDouble).value, 0.01f)

        // Ensure peak-to-peak wave room (containerHeight - strokeWidth) stays >= 6dp at every thickness
        listOf(wavyDefault, wavyDouble, expressiveDefault, expressiveDouble).forEach { stroke ->
            val room = scaledWavyIndicatorContainerHeight(stroke).value - stroke.value
            assertTrue("Expected wave room >= 6dp for $stroke but was $room", room >= 6f)
        }
    }
}
