/**
 * vivimusic Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.music.vivi.playback

import androidx.media3.common.Player

// About one display frame: fine enough that the volume ramp is heard as a smooth curve rather than steps.
internal const val CROSSFADE_TICK_MS = 16L

// The UI only needs coarse progress; publishing every tick would recompose the player 60 times a second for nothing.
internal const val CROSSFADE_PROGRESS_PUBLISH_STEP = 0.02f

// The incoming track becomes the louder one around the middle of an equal fade, so the visuals follow it from there.
internal const val CROSSFADE_BEAT_HANDOVER_PROGRESS = 0.5f

// Retrying normalization setup is a session lookup; once every few ticks is plenty while the session is assigned.
internal const val CROSSFADE_ENHANCER_RETRY_MS = 100L

/**
 * Fade progress from the playing time actually spent in the crossfade. Driving the ramp from elapsed time instead of a
 * fixed step count keeps the fade length exact even when ticks arrive late on a busy main thread.
 */
internal fun crossfadeProgressAt(elapsedMs: Long, durationMs: Long): Float {
    if (durationMs <= 0L) return 1f
    return (elapsedMs.toFloat() / durationMs).coerceIn(0f, 1f)
}

/**
 * Whether a play/pause change on the new primary player should also apply to the track still fading out. Pauses from
 * the user, audio focus or unplugged headphones must silence both; only the new track reaching its own end must not
 * touch the fading one.
 */
internal fun shouldMirrorPlayWhenReadyToFadingPlayer(reason: Int): Boolean =
    reason != Player.PLAY_WHEN_READY_CHANGE_REASON_END_OF_MEDIA_ITEM

internal fun shouldPublishCrossfadeProgress(progress: Float, lastPublished: Float): Boolean = when {
    lastPublished < 0f -> true
    progress >= 1f -> lastPublished < 1f
    else -> progress - lastPublished >= CROSSFADE_PROGRESS_PUBLISH_STEP
}
