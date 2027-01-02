/**
 * vivimusic Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.music.vivi.playback

import android.app.ForegroundServiceStartNotAllowedException
import android.os.Build

internal fun isForegroundServiceStartNotAllowed(throwable: Throwable): Boolean =
    Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
        throwable is ForegroundServiceStartNotAllowedException

internal inline fun <T> safeStartForegroundService(
    startAction: () -> T?,
    isNotAllowedException: (Throwable) -> Boolean = ::isForegroundServiceStartNotAllowed,
    onNotAllowed: (Throwable) -> Unit = {},
): T? =
    try {
        startAction()
    } catch (e: Exception) {
        if (isNotAllowedException(e)) {
            onNotAllowed(e)
            null
        } else {
            throw e
        }
    }
