/**
 * vivimusic Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.music.vivi.ui.screens.settings.integrations

import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.music.lastfm.LastFM
import com.music.listenbrainz.ListenBrainz
import com.music.vivi.LocalPlayerAwareWindowInsets
import com.music.vivi.R
import com.music.vivi.constants.EnableListenBrainzScrobblingKey
import com.music.vivi.constants.ListenBrainzApiUrlKey
import com.music.vivi.constants.ListenBrainzTokenKey
import com.music.vivi.constants.ListenBrainzUseNowPlayingKey
import com.music.vivi.constants.ListenBrainzUseSendLikesKey
import com.music.vivi.constants.ListenBrainzUsernameKey
import com.music.vivi.constants.ScrobbleDelayPercentKey
import com.music.vivi.constants.ScrobbleDelaySecondsKey
import com.music.vivi.constants.ScrobbleMinSongDurationKey
import com.music.vivi.ui.component.ExpressiveSettingGroup
import com.music.vivi.ui.component.IconButton
import com.music.vivi.ui.component.Material3SettingsItem
import com.music.vivi.ui.component.TitlePill
import com.music.vivi.ui.utils.backToMain
import com.music.vivi.ui.utils.safeOpenUri
import com.music.vivi.utils.makeTimeString
import com.music.vivi.utils.rememberPreference
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ListenBrainzSettings(
    navController: NavController,
    scrollBehavior: TopAppBarScrollBehavior,
) {
    val coroutineScope = rememberCoroutineScope()
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current

    var listenBrainzUsername by rememberPreference(ListenBrainzUsernameKey, "")
    var listenBrainzToken by rememberPreference(ListenBrainzTokenKey, "")
    var listenBrainzApiUrl by rememberPreference(ListenBrainzApiUrlKey, "")

    val isLoggedIn = remember(listenBrainzToken) { listenBrainzToken.isNotEmpty() }

    val (scrobblingEnabled, onScrobblingEnabledChange) = rememberPreference(
        key = EnableListenBrainzScrobblingKey,
        defaultValue = false,
    )
    val (useNowPlaying, onUseNowPlayingChange) = rememberPreference(
        key = ListenBrainzUseNowPlayingKey,
        defaultValue = false,
    )
    val (useSendLikes, onUseSendLikesChange) = rememberPreference(
        key = ListenBrainzUseSendLikesKey,
        defaultValue = false,
    )
    val (scrobbleDelayPercent, onScrobbleDelayPercentChange) = rememberPreference(
        ScrobbleDelayPercentKey,
        defaultValue = LastFM.DEFAULT_SCROBBLE_DELAY_PERCENT,
    )
    val (minTrackDuration, onMinTrackDurationChange) = rememberPreference(
        ScrobbleMinSongDurationKey,
        defaultValue = LastFM.DEFAULT_SCROBBLE_MIN_SONG_DURATION,
    )
    val (scrobbleDelaySeconds, onScrobbleDelaySecondsChange) = rememberPreference(
        ScrobbleDelaySecondsKey,
        defaultValue = LastFM.DEFAULT_SCROBBLE_DELAY_SECONDS,
    )

    var showLoginSheet by rememberSaveable { mutableStateOf(false) }
    var isLoggingIn by rememberSaveable { mutableStateOf(false) }
    var loginError by rememberSaveable { mutableStateOf<String?>(null) }

    val invalidServerUrlMsg = stringResource(R.string.listenbrainz_invalid_server_url)
    val connectFailedMsg = stringResource(R.string.listenbrainz_connect_failed)

    if (showLoginSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        var tokenInput by rememberSaveable { mutableStateOf("") }
        var serverUrlInput by rememberSaveable { mutableStateOf(listenBrainzApiUrl) }

        ModalBottomSheet(
            onDismissRequest = {
                if (!isLoggingIn) {
                    showLoginSheet = false
                    loginError = null
                }
            },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface,
            tonalElevation = 0.dp,
        ) {
            Column(
                modifier = Modifier
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 24.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = stringResource(R.string.login),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                )
                OutlinedTextField(
                    value = tokenInput,
                    onValueChange = {
                        tokenInput = it
                        loginError = null
                    },
                    label = { Text(stringResource(R.string.listenbrainz_user_token)) },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    enabled = !isLoggingIn,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = serverUrlInput,
                    onValueChange = {
                        serverUrlInput = it
                        loginError = null
                    },
                    label = { Text(stringResource(R.string.listenbrainz_server_url)) },
                    placeholder = { Text(ListenBrainz.DEFAULT_API_ROOT) },
                    supportingText = { Text(stringResource(R.string.listenbrainz_server_url_desc)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                    enabled = !isLoggingIn,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(
                        onClick = { uriHandler.safeOpenUri(context, "https://listenbrainz.org/settings/") },
                        enabled = !isLoggingIn,
                    ) {
                        Text(stringResource(R.string.listenbrainz_get_token))
                    }
                    TextButton(
                        onClick = {
                            uriHandler.safeOpenUri(
                                context,
                                "https://listenbrainz.org/login/musicbrainz/?login_hint=register",
                            )
                        },
                        enabled = !isLoggingIn,
                    ) {
                        Text(stringResource(R.string.listenbrainz_create_account))
                    }
                }

                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.info),
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = stringResource(R.string.listenbrainz_login_info),
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }

                loginError?.let {
                    Text(
                        text = it,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
                if (isLoggingIn) {
                    Text(
                        text = stringResource(R.string.logging_in),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                    Surface(
                        onClick = {
                            if (!isLoggingIn) {
                                showLoginSheet = false
                                loginError = null
                            }
                        },
                        enabled = !isLoggingIn,
                        shape = RoundedCornerShape(
                            topStart = 22.dp, bottomStart = 22.dp,
                            topEnd = 5.dp, bottomEnd = 5.dp,
                        ),
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp),
                    ) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text(
                                text = stringResource(R.string.cancel),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 12.dp),
                            )
                        }
                    }

                    Surface(
                        onClick = {
                            val trimmedToken = tokenInput.trim()
                            if (trimmedToken.isEmpty()) {
                                loginError = connectFailedMsg
                                return@Surface
                            }
                            val apiRoot = ListenBrainz.normalizeApiRoot(serverUrlInput)
                            if (apiRoot == null) {
                                loginError = invalidServerUrlMsg
                                return@Surface
                            }

                            isLoggingIn = true
                            loginError = null
                            coroutineScope.launch {
                                val result = withContext(Dispatchers.IO) {
                                    ListenBrainz.validateToken(trimmedToken, apiRoot)
                                }
                                result.onSuccess { user ->
                                    val customApiUrl = apiRoot.takeUnless { it == ListenBrainz.DEFAULT_API_ROOT }.orEmpty()
                                    listenBrainzUsername = user.username
                                    listenBrainzToken = trimmedToken
                                    listenBrainzApiUrl = customApiUrl
                                    ListenBrainz.token = trimmedToken
                                    ListenBrainz.apiUrl = customApiUrl
                                    onScrobblingEnabledChange(true)
                                    isLoggingIn = false
                                    showLoginSheet = false
                                }.onFailure {
                                    isLoggingIn = false
                                    loginError = connectFailedMsg
                                }
                            }
                        },
                        enabled = !isLoggingIn && tokenInput.isNotBlank(),
                        shape = RoundedCornerShape(
                            topStart = 5.dp, bottomStart = 5.dp,
                            topEnd = 22.dp, bottomEnd = 22.dp,
                        ),
                        color = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp),
                    ) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text(
                                text = stringResource(R.string.login),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 12.dp),
                            )
                        }
                    }
                }
            }
        }
    }

    val cardColor = if (isSystemInDarkTheme()) {
        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
    } else {
        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
    }

    Column(
        Modifier
            .verticalScroll(rememberScrollState())
            .windowInsetsPadding(LocalPlayerAwareWindowInsets.current.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom))
            .padding(horizontal = 16.dp),
    ) {
        Spacer(
            Modifier.windowInsetsPadding(
                LocalPlayerAwareWindowInsets.current.only(WindowInsetsSides.Top),
            ),
        )

        Text(
            text = stringResource(R.string.account),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(start = 6.dp, top = 6.dp, bottom = 6.dp),
        )

        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Surface(
                color = cardColor,
                shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp, bottomEnd = 5.dp, bottomStart = 5.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(52.dp)
                            .clip(MaterialShapes.Cookie12Sided.toShape())
                            .background(
                                if (isLoggedIn) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.surfaceVariant,
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (isLoggedIn) {
                            Text(
                                text = listenBrainzUsername.firstOrNull()?.uppercase() ?: "L",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimary,
                            )
                        } else {
                            Icon(
                                painter = painterResource(R.drawable.listenbrainz),
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(26.dp),
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isLoggedIn) listenBrainzUsername else stringResource(R.string.not_logged_in),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (isLoggedIn && listenBrainzApiUrl.isNotEmpty()) {
                            Text(
                                text = listenBrainzApiUrl,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        } else if (!isLoggedIn) {
                            Text(
                                text = stringResource(R.string.listenbrainz_subtitle),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            Surface(
                onClick = {
                    if (isLoggedIn && listenBrainzUsername.isNotEmpty()) {
                        uriHandler.safeOpenUri(context, "https://listenbrainz.org/user/$listenBrainzUsername/")
                    }
                },
                enabled = isLoggedIn && listenBrainzApiUrl.isEmpty(),
                color = cardColor,
                shape = RoundedCornerShape(5.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .alpha(if (isLoggedIn && listenBrainzApiUrl.isEmpty()) 1f else 0.4f),
            ) {
                Row(
                    modifier = Modifier
                        .padding(horizontal = 16.dp, vertical = 14.dp)
                        .height(32.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.view_listening_history),
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier.weight(1f),
                    )
                    Icon(
                        painter = painterResource(R.drawable.hyper_link),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }

            Surface(
                onClick = if (isLoggedIn) {
                    {
                        listenBrainzToken = ""
                        listenBrainzUsername = ""
                        ListenBrainz.token = null
                    }
                } else {
                    { showLoginSheet = true }
                },
                shape = RoundedCornerShape(topStart = 5.dp, topEnd = 5.dp, bottomEnd = 28.dp, bottomStart = 28.dp),
                color = MaterialTheme.colorScheme.secondaryContainer,
                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
            ) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        text = stringResource(if (isLoggedIn) R.string.action_logout else R.string.action_login),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 12.dp),
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        ExpressiveSettingGroup(
            title = stringResource(R.string.options),
            items = listOf(
                Material3SettingsItem(
                    icon = painterResource(R.drawable.check),
                    title = { Text(stringResource(R.string.enable_scrobbling)) },
                    searchKey = R.string.enable_scrobbling,
                    description = { Text(stringResource(R.string.listenbrainz_enable_scrobbling_desc)) },
                    enabled = isLoggedIn,
                    trailingContent = {
                        Switch(
                            checked = scrobblingEnabled,
                            onCheckedChange = onScrobblingEnabledChange,
                            enabled = isLoggedIn,
                            thumbContent = {
                                Icon(
                                    painter = painterResource(
                                        id = if (scrobblingEnabled) R.drawable.check else R.drawable.close,
                                    ),
                                    contentDescription = null,
                                    modifier = Modifier.size(SwitchDefaults.IconSize),
                                )
                            },
                        )
                    },
                    onClick = { onScrobblingEnabledChange(!scrobblingEnabled) },
                ),
                Material3SettingsItem(
                    icon = painterResource(R.drawable.play),
                    title = { Text(stringResource(R.string.lastfm_now_playing)) },
                    searchKey = R.string.lastfm_now_playing,
                    description = { Text(stringResource(R.string.listenbrainz_now_playing_desc)) },
                    enabled = isLoggedIn && scrobblingEnabled,
                    trailingContent = {
                        Switch(
                            checked = useNowPlaying,
                            onCheckedChange = onUseNowPlayingChange,
                            enabled = isLoggedIn && scrobblingEnabled,
                            thumbContent = {
                                Icon(
                                    painter = painterResource(
                                        id = if (useNowPlaying) R.drawable.check else R.drawable.close,
                                    ),
                                    contentDescription = null,
                                    modifier = Modifier.size(SwitchDefaults.IconSize),
                                )
                            },
                        )
                    },
                    onClick = { onUseNowPlayingChange(!useNowPlaying) },
                ),
                Material3SettingsItem(
                    icon = painterResource(R.drawable.thumb_up_like),
                    title = { Text(stringResource(R.string.last_fm_send_likes)) },
                    searchKey = R.string.last_fm_send_likes,
                    description = { Text(stringResource(R.string.listenbrainz_send_likes_desc)) },
                    enabled = isLoggedIn,
                    trailingContent = {
                        Switch(
                            checked = useSendLikes,
                            onCheckedChange = onUseSendLikesChange,
                            enabled = isLoggedIn,
                            thumbContent = {
                                Icon(
                                    painter = painterResource(
                                        id = if (useSendLikes) R.drawable.check else R.drawable.close,
                                    ),
                                    contentDescription = null,
                                    modifier = Modifier.size(SwitchDefaults.IconSize),
                                )
                            },
                        )
                    },
                    onClick = { onUseSendLikesChange(!useSendLikes) },
                ),
            ),
        )

        Spacer(modifier = Modifier.height(10.dp))

        ExpressiveSettingGroup(
            title = stringResource(R.string.scrobbling_configuration),
            items = listOf(
                Material3SettingsItem(
                    title = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = stringResource(R.string.scrobble_min_track_duration),
                                modifier = Modifier.weight(1f),
                            )
                            IconButton(
                                onClick = { onMinTrackDurationChange(LastFM.DEFAULT_SCROBBLE_MIN_SONG_DURATION) },
                                onLongClick = {},
                                enabled = minTrackDuration != LastFM.DEFAULT_SCROBBLE_MIN_SONG_DURATION,
                            ) {
                                Icon(painterResource(R.drawable.replay), contentDescription = stringResource(R.string.reset))
                            }
                        }
                    },
                    searchKey = R.string.scrobble_min_track_duration,
                    description = {
                        Column {
                            val valueColor = MaterialTheme.colorScheme.primary
                            Text(
                                buildAnnotatedString {
                                    append("${stringResource(R.string.lastfm_min_duration_desc)} ")
                                    withStyle(SpanStyle(color = valueColor, fontWeight = FontWeight.SemiBold)) {
                                        append(makeTimeString((minTrackDuration * 1000).toLong()))
                                    }
                                },
                            )
                            Slider(
                                value = minTrackDuration.toFloat(),
                                onValueChange = { onMinTrackDurationChange(it.roundToInt()) },
                                valueRange = 0f..60f,
                            )
                        }
                    },
                ),
                Material3SettingsItem(
                    title = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = stringResource(R.string.scrobble_delay_percent),
                                modifier = Modifier.weight(1f),
                            )
                            IconButton(
                                onClick = { onScrobbleDelayPercentChange(LastFM.DEFAULT_SCROBBLE_DELAY_PERCENT) },
                                onLongClick = {},
                                enabled = scrobbleDelayPercent != LastFM.DEFAULT_SCROBBLE_DELAY_PERCENT,
                            ) {
                                Icon(painterResource(R.drawable.replay), contentDescription = stringResource(R.string.reset))
                            }
                        }
                    },
                    searchKey = R.string.scrobble_delay_percent,
                    description = {
                        Column {
                            val valueColor = MaterialTheme.colorScheme.primary
                            Text(
                                buildAnnotatedString {
                                    append("${stringResource(R.string.lastfm_delay_percent_desc)} ")
                                    withStyle(SpanStyle(color = valueColor, fontWeight = FontWeight.SemiBold)) {
                                        append(stringResource(R.string.sensitivity_percentage, (scrobbleDelayPercent * 100).roundToInt()))
                                    }
                                },
                            )
                            Slider(
                                value = scrobbleDelayPercent,
                                onValueChange = { onScrobbleDelayPercentChange((it * 20f).roundToInt() / 20f) },
                                valueRange = 0f..0.95f,
                            )
                        }
                    },
                ),
                Material3SettingsItem(
                    title = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = stringResource(R.string.scrobble_delay_minutes),
                                modifier = Modifier.weight(1f),
                            )
                            IconButton(
                                onClick = { onScrobbleDelaySecondsChange(LastFM.DEFAULT_SCROBBLE_DELAY_SECONDS) },
                                onLongClick = {},
                                enabled = scrobbleDelaySeconds != LastFM.DEFAULT_SCROBBLE_DELAY_SECONDS,
                            ) {
                                Icon(painterResource(R.drawable.replay), contentDescription = stringResource(R.string.reset))
                            }
                        }
                    },
                    searchKey = R.string.scrobble_delay_minutes,
                    description = {
                        Column {
                            val valueColor = MaterialTheme.colorScheme.primary
                            Text(
                                buildAnnotatedString {
                                    append("${stringResource(R.string.lastfm_delay_time_desc)} ")
                                    withStyle(SpanStyle(color = valueColor, fontWeight = FontWeight.SemiBold)) {
                                        append(makeTimeString((scrobbleDelaySeconds * 1000).toLong()))
                                    }
                                },
                            )
                            Slider(
                                value = scrobbleDelaySeconds.toFloat(),
                                onValueChange = { onScrobbleDelaySecondsChange((it / 10f).roundToInt() * 10) },
                                valueRange = 0f..360f,
                            )
                        }
                    },
                ),
            ),
        )

        Spacer(modifier = Modifier.height(50.dp))
    }

    CenterAlignedTopAppBar(
        title = { TitlePill(stringResource(R.string.listenbrainz_integration)) },
        navigationIcon = {
            IconButton(
                onClick = navController::navigateUp,
                onLongClick = navController::backToMain,
            ) {
                Icon(
                    painterResource(R.drawable.arrow_back),
                    contentDescription = null,
                )
            }
        },
    )
}

