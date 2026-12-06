package com.music.vivi.playback

import androidx.media3.common.Player
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CrossfadeRampTest {
    @Test
    fun progressStartsAtZero() {
        assertEquals(0f, crossfadeProgressAt(elapsedMs = 0L, durationMs = 6000L), 0f)
    }

    @Test
    fun progressFollowsElapsedTimeLinearly() {
        assertEquals(0.5f, crossfadeProgressAt(elapsedMs = 3000L, durationMs = 6000L), 1e-6f)
        assertEquals(0.25f, crossfadeProgressAt(elapsedMs = 1500L, durationMs = 6000L), 1e-6f)
    }

    @Test
    fun progressIsClampedToOneAfterTheFade() {
        assertEquals(1f, crossfadeProgressAt(elapsedMs = 6000L, durationMs = 6000L), 0f)
        assertEquals(1f, crossfadeProgressAt(elapsedMs = 9000L, durationMs = 6000L), 0f)
    }

    @Test
    fun negativeElapsedTimeIsTreatedAsTheStart() {
        assertEquals(0f, crossfadeProgressAt(elapsedMs = -50L, durationMs = 6000L), 0f)
    }

    @Test
    fun zeroOrNegativeDurationFinishesImmediately() {
        assertEquals(1f, crossfadeProgressAt(elapsedMs = 0L, durationMs = 0L), 0f)
        assertEquals(1f, crossfadeProgressAt(elapsedMs = 0L, durationMs = -10L), 0f)
    }

    @Test
    fun lateTicksDoNotStretchTheFade() {
        // Ticks delayed by a busy main thread still land on the right curve point, unlike counting fixed steps.
        val durationMs = 6000L
        var elapsed = 0L
        var ticks = 0
        while (crossfadeProgressAt(elapsed, durationMs) < 1f) {
            elapsed += CROSSFADE_TICK_MS * 3
            ticks++
        }

        assertTrue(elapsed in durationMs until durationMs + CROSSFADE_TICK_MS * 3)
        assertTrue(ticks < durationMs / CROSSFADE_TICK_MS)
    }

    @Test
    fun userPauseAndResumeReachTheFadingTrack() {
        assertTrue(shouldMirrorPlayWhenReadyToFadingPlayer(Player.PLAY_WHEN_READY_CHANGE_REASON_USER_REQUEST))
    }

    @Test
    fun focusLossAndNoisyAudioAlsoSilenceTheFadingTrack() {
        assertTrue(shouldMirrorPlayWhenReadyToFadingPlayer(Player.PLAY_WHEN_READY_CHANGE_REASON_AUDIO_FOCUS_LOSS))
        assertTrue(shouldMirrorPlayWhenReadyToFadingPlayer(Player.PLAY_WHEN_READY_CHANGE_REASON_AUDIO_BECOMING_NOISY))
        assertTrue(shouldMirrorPlayWhenReadyToFadingPlayer(Player.PLAY_WHEN_READY_CHANGE_REASON_REMOTE))
    }

    @Test
    fun newTrackEndingDoesNotTouchTheFadingTrack() {
        assertFalse(shouldMirrorPlayWhenReadyToFadingPlayer(Player.PLAY_WHEN_READY_CHANGE_REASON_END_OF_MEDIA_ITEM))
    }

    @Test
    fun firstProgressIsAlwaysPublished() {
        assertTrue(shouldPublishCrossfadeProgress(progress = 0f, lastPublished = -1f))
    }

    @Test
    fun tinyProgressChangesAreNotPublished() {
        assertFalse(shouldPublishCrossfadeProgress(progress = 0.105f, lastPublished = 0.1f))
    }

    @Test
    fun progressIsPublishedOnceItMovesByAStep() {
        assertTrue(shouldPublishCrossfadeProgress(progress = 0.1f + CROSSFADE_PROGRESS_PUBLISH_STEP, lastPublished = 0.1f))
    }

    @Test
    fun completionIsPublishedExactlyOnce() {
        assertTrue(shouldPublishCrossfadeProgress(progress = 1f, lastPublished = 0.995f))
        assertFalse(shouldPublishCrossfadeProgress(progress = 1f, lastPublished = 1f))
    }

    @Test
    fun publishingAcrossAWholeFadeStaysCoarse() {
        val durationMs = 6000L
        var lastPublished = -1f
        var published = 0
        var elapsed = 0L
        while (true) {
            val progress = crossfadeProgressAt(elapsed, durationMs)
            if (shouldPublishCrossfadeProgress(progress, lastPublished)) {
                lastPublished = progress
                published++
            }
            if (progress >= 1f) break
            elapsed += CROSSFADE_TICK_MS
        }

        assertEquals(1f, lastPublished, 0f)
        assertTrue("published=$published", published in 40..55)
    }
}
