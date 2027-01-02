/**
 * vivimusic Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */
package com.music.vivi.utils

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import androidx.core.content.getSystemService
import com.vivimusic.tubex.extraction.AudioQuality as InnerTubeXAudioQuality

/**
 * Lightweight network tier helper that tunes startup buffer, next-track audio prefetch,
 * and AUTO stream quality to match Low, Normal, and High network conditions.
 */
object NetworkStreamingProfile {
    enum class Tier { LOW, NORMAL, HIGH }

    data class Config(
        val tier: Tier,
        val prefetchAudioBytes: Long,
        val bufferForPlaybackMs: Int,
        val bufferForPlaybackAfterRebufferMs: Int,
        val autoQuality: InnerTubeXAudioQuality,
    )

    private val LOW_CONFIG = Config(
        tier = Tier.LOW,
        prefetchAudioBytes = 0L,
        bufferForPlaybackMs = 500,
        bufferForPlaybackAfterRebufferMs = 2_000,
        autoQuality = InnerTubeXAudioQuality.LOW,
    )

    private val NORMAL_CONFIG = Config(
        tier = Tier.NORMAL,
        prefetchAudioBytes = 128L * 1024L,
        bufferForPlaybackMs = 250,
        bufferForPlaybackAfterRebufferMs = 1_000,
        autoQuality = InnerTubeXAudioQuality.AUTO,
    )

    private val HIGH_CONFIG = Config(
        tier = Tier.HIGH,
        prefetchAudioBytes = 512L * 1024L,
        bufferForPlaybackMs = 250,
        bufferForPlaybackAfterRebufferMs = 1_000,
        autoQuality = InnerTubeXAudioQuality.AUTO,
    )

    fun current(connectivityManager: ConnectivityManager): Config {
        val caps = connectivityManager.getNetworkCapabilities(connectivityManager.activeNetwork)
        val downKbps = caps?.linkDownstreamBandwidthKbps ?: 0
        val isWifiOrEthernet = caps?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true ||
            caps?.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) == true
        val isMetered = connectivityManager.isActiveNetworkMetered

        return when {
            downKbps in 1..1_500 || (isMetered && !isWifiOrEthernet && downKbps in 1..3_000) -> LOW_CONFIG
            (!isMetered && isWifiOrEthernet) || downKbps >= 15_000 -> HIGH_CONFIG
            else -> NORMAL_CONFIG
        }
    }

    /**
     * Returns the target player artwork dimension (px) adapted to the current network tier.
     */
    fun playerArtworkSize(context: Context): Int {
        val cm = context.getSystemService<ConnectivityManager>() ?: return 1200
        return when (current(cm).tier) {
            Tier.HIGH -> 1200
            Tier.NORMAL -> 800
            Tier.LOW -> 400
        }
    }
}

