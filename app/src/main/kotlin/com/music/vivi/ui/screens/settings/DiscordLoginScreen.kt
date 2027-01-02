/**
 * vivimusic Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.music.vivi.ui.screens.settings

import android.annotation.SuppressLint
import android.view.View
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.WebStorage
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.viewinterop.AndroidView
import androidx.datastore.preferences.core.edit
import androidx.navigation.NavController
import com.music.vivi.LocalPlayerAwareWindowInsets
import com.music.vivi.R
import com.music.vivi.constants.DiscordTokenKey
import com.music.vivi.ui.component.IconButton
import com.music.vivi.ui.utils.backToMain
import com.music.vivi.utils.SuperProperties
import com.music.vivi.utils.dataStore
import com.music.vivi.utils.discordBrowserUserAgent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import timber.log.Timber

private const val EXTRACT_TOKEN_JS =
    "(function(){try{var t=localStorage.getItem('token');if(!t){var i=document.createElement('iframe');document.body.appendChild(i);t=i.contentWindow.localStorage.getItem('token');i.remove();}if(!t)return '';try{t=JSON.parse(t);}catch(_){}return typeof t==='string'?t:'';}catch(e){return '';}})()"

private const val MAX_TOKEN_ATTEMPTS = 12
private const val TOKEN_RETRY_MS = 500L
private val DISCORD_SESSION_ORIGINS = listOf("https://discord.com", "https://discordapp.com")

fun clearDiscordWebSession() {
    val cookies = runCatching { CookieManager.getInstance() }.getOrNull()
    if (cookies != null) {
        DISCORD_SESSION_ORIGINS.forEach { origin ->
            val names = cookies.getCookie(origin)?.split(";")
                ?.map { it.substringBefore("=").trim() }
                ?.filter { it.isNotEmpty() }
                .orEmpty()
            for (name in names) {
                val expired = "$name=; Max-Age=0; Expires=Thu, 01 Jan 1970 00:00:00 GMT; Path=/"
                cookies.setCookie(origin, expired)
                cookies.setCookie(origin, "$expired; Domain=.discord.com")
                cookies.setCookie(origin, "$expired; Domain=.discordapp.com")
            }
        }
        runCatching { cookies.flush() }
    }
    runCatching {
        val storage = WebStorage.getInstance()
        DISCORD_SESSION_ORIGINS.forEach { storage.deleteOrigin(it) }
    }
}

private fun isDiscordTokenShape(token: String): Boolean =
    token.length >= 50 && token.none { it.isWhitespace() } && token.count { it == '.' } == 2

private fun isSignedInDiscordUrl(url: String?): Boolean =
    url != null && url.startsWith("https://discord.com/") && !url.contains("/login") && !url.contains("/register")

@SuppressLint("SetJavaScriptEnabled")
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DiscordLoginScreen(navController: NavController) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var webView by remember { mutableStateOf<WebView?>(null) }
    var canGoBack by remember { mutableStateOf(false) }

    AndroidView(
        modifier = Modifier
            .windowInsetsPadding(LocalPlayerAwareWindowInsets.current)
            .fillMaxSize(),
        factory = { ctx ->
            SuperProperties.init(ctx)
            WebView(ctx).apply {
                layoutParams = ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
                )

                settings.javaScriptEnabled = true
                settings.domStorageEnabled = true
                settings.userAgentString = discordBrowserUserAgent(settings.userAgentString)

                var tokenExtracted = false
                var attempts = 0
                fun tryExtractToken(view: WebView) {
                    if (tokenExtracted || attempts >= MAX_TOKEN_ATTEMPTS) return
                    attempts++
                    view.evaluateJavascript(EXTRACT_TOKEN_JS) { raw ->
                        if (tokenExtracted) return@evaluateJavascript
                        val token = raw?.trim()?.removeSurrounding("\"")?.trim().orEmpty()
                        if (isDiscordTokenShape(token)) {
                            tokenExtracted = true
                            Timber.d("Discord Token received (len=%d, parts=%d)", token.length, token.split('.').size)
                            view.visibility = View.GONE
                            view.stopLoading()
                            view.loadUrl("about:blank")
                            scope.launch(Dispatchers.Main) {
                                context.dataStore.edit { it[DiscordTokenKey] = token }
                                navController.navigateUp()
                            }
                        } else {
                            view.postDelayed({ tryExtractToken(view) }, TOKEN_RETRY_MS)
                        }
                    }
                }

                webViewClient = object : WebViewClient() {
                    @Deprecated("Deprecated in Java")
                    override fun shouldOverrideUrlLoading(
                        view: WebView,
                        url: String,
                    ): Boolean {
                        if (isSignedInDiscordUrl(url)) {
                            tryExtractToken(view)
                        }
                        return false
                    }

                    override fun doUpdateVisitedHistory(
                        view: WebView,
                        url: String,
                        isReload: Boolean,
                    ) {
                        super.doUpdateVisitedHistory(view, url, isReload)
                        if (isSignedInDiscordUrl(url)) {
                            tryExtractToken(view)
                        }
                    }

                    override fun onPageFinished(view: WebView, url: String) {
                        super.onPageFinished(view, url)
                        canGoBack = view.canGoBack()
                        if (isSignedInDiscordUrl(url)) {
                            tryExtractToken(view)
                        }
                    }
                }

                webView = this
                loadUrl("https://discord.com/login")
            }
        },
        onRelease = { it.destroy() }
    )

    TopAppBar(
        title = { Text(stringResource(R.string.action_login)) },
        navigationIcon = {
            IconButton(
                onClick = navController::navigateUp,
                onLongClick = navController::backToMain
            ) {
                Icon(
                    painterResource(R.drawable.arrow_back),
                    contentDescription = null
                )
            }
        }
    )

    BackHandler(enabled = canGoBack) {
        webView?.goBack()
    }
}
