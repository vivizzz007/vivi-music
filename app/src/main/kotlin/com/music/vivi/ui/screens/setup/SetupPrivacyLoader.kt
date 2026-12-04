/**
 * vivimusic Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.music.vivi.ui.screens.setup

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.net.HttpURLConnection
import java.net.URL

internal const val PRIVACY_POLICY_URL =
    "https://raw.githubusercontent.com/vivizzz007/vivi-music/main/docs/privacy/PRIVACY.md"
internal const val PRIVACY_POLICY_ASSET = "privacy_policy.md"

/** Fetches the remote privacy policy with bounded connect/read timeouts. */
internal fun fetchRemotePrivacyPolicy(
    urlString: String = PRIVACY_POLICY_URL,
    timeoutMs: Int = 3_000,
): String? {
    var connection: HttpURLConnection? = null
    return try {
        connection = (URL(urlString).openConnection() as? HttpURLConnection)?.apply {
            connectTimeout = timeoutMs
            readTimeout = timeoutMs
            instanceFollowRedirects = true
            requestMethod = "GET"
            setRequestProperty("Accept", "text/markdown, text/plain, */*")
        } ?: return null

        if (connection.responseCode !in 200..299) {
            null
        } else {
            connection.inputStream.bufferedReader().use { it.readText() }.takeIf { it.isNotBlank() }
        }
    } finally {
        connection?.disconnect()
    }
}

/**
 * Loads privacy terms from [remoteFetch] with a strict wall-clock timeout and falls back to
 * [bundledFallback] if the remote host is unreachable, slow, or blocked.
 */
internal suspend fun resolvePrivacyPolicyText(
    timeoutMs: Long = 3_500L,
    ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    remoteFetch: () -> String?,
    bundledFallback: () -> String?,
): String? {
    // Detach the blocking HTTP call under a SupervisorJob so DNS stalls never block withTimeoutOrNull.
    val remote = withTimeoutOrNull(timeoutMs) {
        val job = SupervisorJob()
        try {
            val deferred = CoroutineScope(job + ioDispatcher).async {
                runCatching { remoteFetch()?.takeIf { it.isNotBlank() } }.getOrNull()
            }
            deferred.await()
        } finally {
            job.cancel()
        }
    }
    if (!remote.isNullOrBlank()) return remote

    return withContext(ioDispatcher) {
        runCatching { bundledFallback()?.takeIf { it.isNotBlank() } }.getOrNull()
    }
}
