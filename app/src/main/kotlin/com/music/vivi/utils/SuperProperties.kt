/**
 * vivimusic Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */
package com.music.vivi.utils

import android.content.Context
import android.os.Build
import android.util.Base64
import android.webkit.WebSettings
import org.json.JSONObject
import java.util.Locale

private val WEBVIEW_VERSION_TOKEN = Regex("""Version/\d+(\.\d+)*\s*""")
private const val FALLBACK_USER_AGENT =
    "Mozilla/5.0 (Linux; Android 14; SM-S921U; Build/UP1A.231005.007) " +
        "AppleWebKit/537.36 (KHTML, like Gecko) Chrome/129.0.0.0 Mobile Safari/537.36"

fun discordBrowserUserAgent(platformUserAgent: String?): String {
    val stripped = platformUserAgent
        ?.replace("; wv", "")
        ?.replace(WEBVIEW_VERSION_TOKEN, "")
        ?.replace("  ", " ")
        ?.trim()
    return stripped?.takeIf { it.contains("Chrome/") } ?: FALLBACK_USER_AGENT
}

object SuperProperties {
    private const val CLIENT_BUILD_NUMBER = 352675

    const val OS = "Android"
    const val BROWSER = "Android Chrome"

    private var appContext: Context? = null

    fun init(context: Context) {
        if (appContext == null) {
            appContext = context.applicationContext
        }
    }

    val userAgent: String by lazy {
        val raw = appContext?.let { ctx ->
            runCatching { WebSettings.getDefaultUserAgent(ctx) }.getOrNull()
        }
        discordBrowserUserAgent(raw)
    }

    val superProperties: JSONObject by lazy {
        JSONObject().apply {
            put("os", OS)
            put("browser", BROWSER)
            put("device", "")
            put("system_locale", Locale.getDefault().toLanguageTag())
            put("browser_user_agent", userAgent)
            put("browser_version", Regex("""Chrome/([\d.]+)""").find(userAgent)?.groupValues?.get(1).orEmpty())
            put("os_version", Build.VERSION.RELEASE)
            put("referrer", "")
            put("referring_domain", "")
            put("release_channel", "stable")
            put("client_build_number", CLIENT_BUILD_NUMBER)
            put("client_event_source", JSONObject.NULL)
        }
    }

    val superPropertiesBase64: String by lazy {
        Base64.encodeToString(superProperties.toString().toByteArray(), Base64.NO_WRAP)
    }
}
