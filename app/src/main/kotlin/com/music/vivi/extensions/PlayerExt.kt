/**
 * vivimusic Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.music.vivi.extensions

import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.Player.REPEAT_MODE_ALL
import androidx.media3.common.Player.REPEAT_MODE_OFF
import androidx.media3.common.Player.REPEAT_MODE_ONE
import androidx.media3.common.Timeline
import androidx.media3.common.TrackSelectionParameters
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.ShuffleOrder.DefaultShuffleOrder
import com.music.vivi.models.MediaMetadata
import timber.log.Timber
import java.util.ArrayDeque

fun Player.togglePlayPause() {
    if (!playWhenReady && playbackState == Player.STATE_IDLE) {
        prepare()
    }
    playWhenReady = !playWhenReady
}

fun Player.toggleRepeatMode() {
    repeatMode =
        when (repeatMode) {
            REPEAT_MODE_OFF -> REPEAT_MODE_ALL
            REPEAT_MODE_ALL -> REPEAT_MODE_ONE
            REPEAT_MODE_ONE -> REPEAT_MODE_OFF
            else -> throw IllegalStateException()
        }
}

fun Player.getQueueWindows(): List<Timeline.Window> {
    val timeline = currentTimeline
    if (timeline.isEmpty) {
        return emptyList()
    }
    val queue = ArrayDeque<Timeline.Window>()
    val queueSize = timeline.windowCount

    val currentMediaItemIndex: Int = currentMediaItemIndex
    queue.add(timeline.getWindow(currentMediaItemIndex, Timeline.Window()))

    var firstMediaItemIndex = currentMediaItemIndex
    var lastMediaItemIndex = currentMediaItemIndex
    val shuffleModeEnabled = shuffleModeEnabled
    while ((firstMediaItemIndex != C.INDEX_UNSET || lastMediaItemIndex != C.INDEX_UNSET) && queue.size < queueSize) {
        if (lastMediaItemIndex != C.INDEX_UNSET) {
            lastMediaItemIndex =
                timeline.getNextWindowIndex(lastMediaItemIndex, REPEAT_MODE_OFF, shuffleModeEnabled)
            if (lastMediaItemIndex != C.INDEX_UNSET) {
                queue.add(timeline.getWindow(lastMediaItemIndex, Timeline.Window()))
            }
        }
        if (firstMediaItemIndex != C.INDEX_UNSET && queue.size < queueSize) {
            firstMediaItemIndex = timeline.getPreviousWindowIndex(
                firstMediaItemIndex,
                REPEAT_MODE_OFF,
                shuffleModeEnabled
            )
            if (firstMediaItemIndex != C.INDEX_UNSET) {
                queue.addFirst(timeline.getWindow(firstMediaItemIndex, Timeline.Window()))
            }
        }
    }
    return queue.toList()
}

fun Player.getCurrentQueueIndex(): Int {
    if (currentTimeline.isEmpty) {
        return -1
    }
    var index = 0
    var currentMediaItemIndex = currentMediaItemIndex
    while (currentMediaItemIndex != C.INDEX_UNSET) {
        currentMediaItemIndex = currentTimeline.getPreviousWindowIndex(
            currentMediaItemIndex,
            REPEAT_MODE_OFF,
            shuffleModeEnabled
        )
        if (currentMediaItemIndex != C.INDEX_UNSET) {
            index++
        }
    }
    return index
}

val Player.currentMetadata: MediaMetadata?
    get() = currentMediaItem?.metadata

val Player.mediaItems: List<MediaItem>
    get() =
        object : AbstractList<MediaItem>() {
            override val size: Int
                get() = mediaItemCount

            override fun get(index: Int): MediaItem = getMediaItemAt(index)
        }

fun Player.findNextMediaItemById(mediaId: String): MediaItem? {
    for (i in currentMediaItemIndex until mediaItemCount) {
        if (getMediaItemAt(i).mediaId == mediaId) {
            return getMediaItemAt(i)
        }
    }
    return null
}

fun Player.findWindowIndexByUid(uid: Any): Int {
    val window = Timeline.Window()
    return (0 until currentTimeline.windowCount).firstOrNull {
        currentTimeline.getWindow(it, window).uid == uid
    } ?: -1
}

fun Player.removeWindow(window: Timeline.Window) {
    if (!availableCommands.contains(Player.COMMAND_CHANGE_MEDIA_ITEMS)) return
    val index = findWindowIndexByUid(window.uid)
    if (index in 0 until mediaItemCount) {
        removeMediaItem(index)
    }
}

fun Player.removeWindows(windows: Collection<Timeline.Window>) {
    if (!availableCommands.contains(Player.COMMAND_CHANGE_MEDIA_ITEMS) || windows.isEmpty()) return
    val targetUids = windows.map { it.uid }.toSet()
    val window = Timeline.Window()
    (0 until currentTimeline.windowCount)
        .filter { currentTimeline.getWindow(it, window).uid in targetUids }
        .sortedDescending()
        .forEach { removeMediaItem(it) }
}

/** Restores a removed [mediaItem] at its previous queue position, preserving shuffle order when active. */
fun Player.restoreMediaItem(mediaItem: MediaItem, displayIndex: Int, timelineIndex: Int) {
    if (!availableCommands.contains(Player.COMMAND_CHANGE_MEDIA_ITEMS)) return
    if (shuffleModeEnabled && this is ExoPlayer) {
        val currentOrder = getQueueWindows().map { it.firstPeriodIndex }.toMutableList()
        addMediaItem(mediaItem)
        val newTimelineIndex = (mediaItemCount - 1).coerceAtLeast(0)
        currentOrder.add(displayIndex.coerceIn(0, currentOrder.size), newTimelineIndex)
        setShuffleOrder(DefaultShuffleOrder(currentOrder.toIntArray(), System.currentTimeMillis()))
    } else {
        addMediaItem(mediaItem)
        val fromIndex = (mediaItemCount - 1).coerceAtLeast(0)
        moveMediaItem(fromIndex, timelineIndex.coerceIn(0, fromIndex))
    }
}

fun Player.setOffloadEnabled(enabled: Boolean) {
    trackSelectionParameters = trackSelectionParameters.buildUpon()
        .setAudioOffloadPreferences(
            TrackSelectionParameters.AudioOffloadPreferences
                .Builder()
                .setAudioOffloadMode(
                    if (enabled) {
                        TrackSelectionParameters.AudioOffloadPreferences.AUDIO_OFFLOAD_MODE_ENABLED
                    } else {
                        TrackSelectionParameters.AudioOffloadPreferences.AUDIO_OFFLOAD_MODE_DISABLED
                    }
                )
                .build()
        ).build()
}
