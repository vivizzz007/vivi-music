/**
 * vivimusic Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.music.vivi.ui.screens.settings.integrations

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.music.vivi.LocalPlayerAwareWindowInsets
import com.music.vivi.R
import com.music.vivi.ui.component.IconButton
import com.music.vivi.ui.component.ExpressiveSettingGroup
import com.music.vivi.ui.component.Material3SettingsItem
import com.music.vivi.ui.utils.backToMain

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IntegrationScreen(
    navController: NavController,
    scrollBehavior: TopAppBarScrollBehavior,
) {
    Column(
        Modifier
            .verticalScroll(rememberScrollState())
            .windowInsetsPadding(LocalPlayerAwareWindowInsets.current)
            .padding(horizontal = 16.dp),
    ) {
        ExpressiveSettingGroup(
            title = stringResource(R.string.general),
            items = listOf(
                Material3SettingsItem(
                    icon = painterResource(R.drawable.discord),
                    title = { Text(stringResource(R.string.discord_integration)) },
                    searchKey = R.string.discord_integration,
                    onClick = {
                        navController.navigate("settings/integrations/discord")
                    }
                ),
                Material3SettingsItem(
                    icon = painterResource(R.drawable.lastfm),
                    title = { Text(stringResource(R.string.lastfm_integration)) },
                    searchKey = R.string.lastfm_integration,
                    onClick = {
                        navController.navigate("settings/integrations/lastfm")
                    }
                ),
                Material3SettingsItem(
                    icon = painterResource(R.drawable.listenbrainz),
                    title = { Text(stringResource(R.string.listenbrainz_integration)) },
                    searchKey = R.string.listenbrainz_integration,
                    onClick = {
                        navController.navigate("settings/integrations/listenbrainz")
                    }
                ),
                Material3SettingsItem(
                    icon = painterResource(R.drawable.spotify),
                    title = { Text(stringResource(R.string.spotify)) },
                    searchKey = R.string.spotify,
                    onClick = {
                        navController.navigate("settings/integrations/spotify")
                    }
                )
            )
        )
    }

    TopAppBar(
        title = { Text(stringResource(R.string.integrations)) },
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
        }
    )
}
