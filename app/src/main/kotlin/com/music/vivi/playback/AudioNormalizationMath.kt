/**
 * vivimusic Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.music.vivi.playback

import kotlin.math.pow

internal data class NormalizationGainResult(
    val volumeScale: Float,
    val enhancerGainMb: Int,
)

/**
 * Computes Android-safe audio normalization parameters from YouTube's track
 * loudness offset (`loudnessDb` relative to 0 dB target).
 *
 * Quiet tracks (`loudnessDb < 0`) receive positive boost via [enhancerGainMb]
 * (`LoudnessEnhancer`, capped safely to avoid limiter pumping). Loud tracks
 * (`loudnessDb > 0`) are attenuated cleanly via linear PCM [volumeScale]
 * (`player.volume`) instead of negative `LoudnessEnhancer` values, avoiding
 * Android AOSP/vendor driver bugs where negative mB mutes playback.
 */
internal object AudioNormalizationMath {
    const val MAX_ENHANCER_GAIN_MB = 500 // +5.0 dB max upward boost
    const val MIN_ENHANCER_GAIN_MB = 0   // LoudnessEnhancer must stay >= 0 mB per AOSP spec
    const val MIN_ATTENUATION_DB = -12f  // -12.0 dB max downward attenuation (~0.251x amplitude)

    fun compute(enabled: Boolean, loudnessDb: Float?): NormalizationGainResult {
        if (!enabled || loudnessDb == null || !loudnessDb.isFinite()) {
            return NormalizationGainResult(volumeScale = 1f, enhancerGainMb = 0)
        }

        val desiredGainDb = -loudnessDb
        return when {
            desiredGainDb < -0.05f -> {
                val clampedDb = desiredGainDb.coerceAtLeast(MIN_ATTENUATION_DB)
                val linearScale = 10f.pow(clampedDb / 20f).coerceIn(0.25f, 1f)
                NormalizationGainResult(volumeScale = linearScale, enhancerGainMb = 0)
            }
            desiredGainDb > 0.05f -> {
                val gainMb = (desiredGainDb * 100f).toInt()
                    .coerceIn(MIN_ENHANCER_GAIN_MB, MAX_ENHANCER_GAIN_MB)
                NormalizationGainResult(volumeScale = 1f, enhancerGainMb = gainMb)
            }
            else -> NormalizationGainResult(volumeScale = 1f, enhancerGainMb = 0)
        }
    }
}
