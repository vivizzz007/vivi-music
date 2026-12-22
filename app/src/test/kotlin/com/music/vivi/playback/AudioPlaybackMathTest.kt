package com.music.vivi.playback

import com.music.vivi.constants.CrossfadeCurve
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AudioPlaybackMathTest {

    @Test
    fun allCrossfadeCurvesPreserveConstantPowerAndMonotonicBounds() {
        for (curve in CrossfadeCurve.entries) {
            assertEquals(1f, curve.fadeOut(0f), 1e-5f)
            assertEquals(0f, curve.fadeOut(1f), 1e-5f)
            assertEquals(0f, curve.fadeIn(0f), 1e-5f)
            assertEquals(1f, curve.fadeIn(1f), 1e-5f)

            // Out-of-range inputs must clamp safely
            assertEquals(1f, curve.fadeOut(-0.5f), 1e-5f)
            assertEquals(0f, curve.fadeIn(-0.5f), 1e-5f)
            assertEquals(0f, curve.fadeOut(1.5f), 1e-5f)
            assertEquals(1f, curve.fadeIn(1.5f), 1e-5f)

            var prevOut = 1f
            var prevIn = 0f
            for (step in 0..100) {
                val t = step / 100f
                val outGain = curve.fadeOut(t)
                val inGain = curve.fadeIn(t)

                assertTrue("$curve fadeOut in [0,1]", outGain in 0f..1f)
                assertTrue("$curve fadeIn in [0,1]", inGain in 0f..1f)
                assertTrue("$curve fadeOut monotonic", outGain <= prevOut + 1e-5f)
                assertTrue("$curve fadeIn monotonic", inGain >= prevIn - 1e-5f)

                // Constant acoustic power: out^2 + in^2 == 1.0 prevents spikes and mid-fade dips
                val power = outGain * outGain + inGain * inGain
                assertEquals("$curve constant power at t=$t", 1f, power, 1e-4f)

                prevOut = outGain
                prevIn = inGain
            }
        }
    }

    @Test
    fun normalizationAttenuatesLoudTracksViaVolumeAndBoostsQuietTracksViaEnhancer() {
        // Disabled or missing loudness -> neutral unity gain
        assertEquals(NormalizationGainResult(1f, 0), AudioNormalizationMath.compute(false, -4f))
        assertEquals(NormalizationGainResult(1f, 0), AudioNormalizationMath.compute(true, null))
        assertEquals(NormalizationGainResult(1f, 0), AudioNormalizationMath.compute(true, Float.NaN))

        // Loud track (+6 dB above target) -> negative attenuation via volumeScale, zero mB boost
        val loud = AudioNormalizationMath.compute(true, 6.0f)
        assertEquals(0, loud.enhancerGainMb)
        assertEquals(0.501187f, loud.volumeScale, 0.005f)

        // Very loud track (+20 dB) -> safely clamped to -12 dB minimum attenuation
        val extremeLoud = AudioNormalizationMath.compute(true, 20.0f)
        assertEquals(0, extremeLoud.enhancerGainMb)
        assertTrue(extremeLoud.volumeScale >= 0.25f)

        // Quiet track (-3 dB below target) -> +300 mB upward boost, unity volumeScale
        val quiet = AudioNormalizationMath.compute(true, -3.0f)
        assertEquals(1f, quiet.volumeScale, 1e-5f)
        assertEquals(300, quiet.enhancerGainMb)

        // Very quiet track (-12 dB) -> clamped to MAX_ENHANCER_GAIN_MB (500 mB)
        val veryQuiet = AudioNormalizationMath.compute(true, -12.0f)
        assertEquals(1f, veryQuiet.volumeScale, 1e-5f)
        assertEquals(AudioNormalizationMath.MAX_ENHANCER_GAIN_MB, veryQuiet.enhancerGainMb)
    }
}
