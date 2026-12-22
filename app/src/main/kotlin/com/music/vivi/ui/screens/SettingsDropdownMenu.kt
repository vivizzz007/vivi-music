/**
 * vivimusic Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */
package com.music.vivi.ui.screens

import android.content.Intent
import androidx.compose.foundation.Image
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import coil3.compose.AsyncImage
import com.music.innertube.utils.parseCookieString
import com.music.vivi.BuildConfig
import com.music.vivi.R
import com.music.vivi.constants.AccountEmailKey
import com.music.vivi.constants.InnerTubeCookieKey
import com.music.vivi.constants.HasStarredRepoKey
import com.music.vivi.github.GitHubViewModel
import com.music.vivi.utils.rememberPreference
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import com.music.vivi.utils.listItemShape
import com.music.vivi.ui.component.ExpressiveConnectedButtonGroup
import com.music.vivi.ui.component.ExpressiveConnectedButtonItem
import com.music.vivi.ui.component.connectedButtonShape
import com.music.vivi.viewmodels.AccountSettingsViewModel
import com.music.vivi.utils.SyncStatus
import com.music.vivi.viewmodels.HomeViewModel
import com.music.vivi.vivimusic.updater.getUpdateAvailableState
import kotlinx.coroutines.flow.map

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun SettingsDropdownMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    onNavigate: (String) -> Unit,
    homeViewModel: HomeViewModel,
    gitHubViewModel: GitHubViewModel = hiltViewModel(),
    accountSettingsViewModel: AccountSettingsViewModel = hiltViewModel(),
) {
    val uriHandler = LocalUriHandler.current
    val context = LocalContext.current
    
    var isUpdateAvailable by remember { mutableStateOf(getUpdateAvailableState(context)) }
    val (innerTubeCookie, _) = rememberPreference(InnerTubeCookieKey, "")
    val isLoggedIn = remember(innerTubeCookie) {
        innerTubeCookie.isNotEmpty() && "SAPISID" in parseCookieString(innerTubeCookie)
    }

    val isStarred by gitHubViewModel.isStarred.collectAsState()
    LaunchedEffect(expanded) {
        if (expanded) {
            isUpdateAvailable = getUpdateAvailableState(context)
            gitHubViewModel.checkStarStatus(context)
        }
    }

    val (accountEmail, _) = rememberPreference(AccountEmailKey, "")
    val accountName by homeViewModel.accountName.collectAsState()
    val accountImageUrl by homeViewModel.accountImageUrl.collectAsState()

    val syncState by accountSettingsViewModel.syncState.collectAsState()
    val isSyncing = syncState.overallStatus is SyncStatus.Syncing
    
    val itemContainerColor = if (isSystemInDarkTheme()) {
        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
    } else {
        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
    }

    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismissRequest,
        offset = DpOffset(x = 0.dp, y = (-48).dp),
        shape = RoundedCornerShape(28.dp),
        modifier = Modifier
            .width(280.dp) // Ensures consistent wide size inspired by Chrome menus
            .background(MaterialTheme.colorScheme.surface),
    ) {
        // --- 0. Connected Top Actions Row ---
        ExpressiveConnectedButtonGroup(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            items = listOf(
                ExpressiveConnectedButtonItem(
                    onClick = {
                        gitHubViewModel.toggleStar(context) {
                            uriHandler.openUri("https://github.com/vivizzz007/vivi-music")
                        }
                    },
                ) {
                    Icon(
                        painter = painterResource(if (isStarred) R.drawable.star else R.drawable.star_border),
                        contentDescription = "Star Repo",
                        tint = if (isStarred) Color(0xFFFFD700) else LocalContentColor.current,
                    )
                },
                ExpressiveConnectedButtonItem(
                    onClick = {
                        onDismissRequest()
                        onNavigate("settings/update")
                    },
                    containerColor = if (isUpdateAvailable) {
                        MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.4f)
                    } else {
                        null
                    },
                    contentColor = if (isUpdateAvailable) {
                        MaterialTheme.colorScheme.error
                    } else {
                        null
                    },
                ) {
                    Icon(
                        painter = painterResource(if (isUpdateAvailable) R.drawable.update_alert else R.drawable.system_update_uptodate),
                        contentDescription = "Update",
                    )
                },
                ExpressiveConnectedButtonItem(
                    onClick = {
                        onDismissRequest()
                        onNavigate("settings/changelog")
                    },
                ) {
                    Icon(
                        painter = painterResource(R.drawable.changelog_paper),
                        contentDescription = "History",
                    )
                },
                ExpressiveConnectedButtonItem(
                    onClick = {
                        onDismissRequest()
                        val targetApkName = if (BuildConfig.FLAVOR.contains("foss", ignoreCase = true)) {
                            "izzydroid-universal-foss-release.apk"
                        } else {
                            "vivi.apk"
                        }
                        val shareUrl = "https://github.com/vivizzz007/vivi-music/releases/latest/download/$targetApkName"
                        val sendIntent = Intent(Intent.ACTION_SEND).apply {
                            putExtra(Intent.EXTRA_TEXT, shareUrl)
                            type = "text/plain"
                        }
                        context.startActivity(Intent.createChooser(sendIntent, null))
                    },
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.share_hotspot),
                        contentDescription = "Share App",
                    )
                },
            ),
        )
        
        Spacer(modifier = Modifier.height(4.dp))

        // --- Section 1: Account, Sync & Integrations ---
        val section1Count = if (isLoggedIn) 3 else 2
        Surface(
            shape = listItemShape(0, section1Count, 16.dp),
            color = itemContainerColor,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 1.dp)
        ) {
            DropdownMenuItem(
                text = {
                    Text(
                        text = if (isLoggedIn) {
                            accountName.ifEmpty { accountEmail.ifEmpty { "Account" } }
                        } else {
                            stringResource(R.string.account)
                        },
                        style = MaterialTheme.typography.bodyLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                leadingIcon = {
                    if (isLoggedIn && !accountImageUrl.isNullOrBlank()) {
                        AsyncImage(
                            model = accountImageUrl,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                        )
                    } else {
                        Icon(
                            painter = painterResource(id = R.drawable.account),
                            contentDescription = null,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                },
                onClick = {
                    onDismissRequest()
                    if (isLoggedIn) {
                        onNavigate("settings/account")
                    } else {
                        onNavigate("login")
                    }
                },
                modifier = Modifier.height(48.dp)
            )
        }
        
        if (isLoggedIn) {
            val triggerSync = {
                if (!isSyncing) accountSettingsViewModel.forceSyncLibrary()
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 1.dp),
                horizontalArrangement = Arrangement.spacedBy(3.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    onClick = triggerSync,
                    shape = connectedButtonShape(0, 2, outerRadius = 0.dp, innerRadius = 6.dp),
                    color = itemContainerColor,
                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(48.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        if (isSyncing) {
                            LoadingIndicator(modifier = Modifier.size(22.dp))
                        } else {
                            Icon(
                                painter = painterResource(R.drawable.sync),
                                contentDescription = stringResource(R.string.library_force_sync),
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    }
                }
                Surface(
                    onClick = triggerSync,
                    shape = connectedButtonShape(1, 2, outerRadius = 0.dp, innerRadius = 6.dp),
                    color = itemContainerColor,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                ) {
                    Box(
                        contentAlignment = Alignment.CenterStart,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 16.dp),
                    ) {
                        Text(
                            text = if (isSyncing) stringResource(R.string.library_syncing) else stringResource(R.string.library_force_sync),
                            style = MaterialTheme.typography.bodyLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
        
        DropdownMenuIconItem(
            title = stringResource(R.string.integrations),
            icon = R.drawable.extension,
            shape = listItemShape(section1Count - 1, section1Count, 16.dp),
            containerColor = itemContainerColor,
            onClick = {
                onDismissRequest()
                onNavigate("settings/integrations")
            }
        )


        Spacer(modifier = Modifier.height(6.dp))

        // --- Section 3: Settings & About ---
        DropdownMenuIconItem(
            title = stringResource(R.string.settings),
            icon = R.drawable.settings,
            shape = listItemShape(0, 2, 16.dp),
            containerColor = itemContainerColor,
            onClick = {
                onDismissRequest()
                onNavigate("settings")
            }
        )
        Surface(
            shape = listItemShape(1, 2, 16.dp),
            color = itemContainerColor,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 1.dp)
        ) {
            DropdownMenuItem(
                text = {
                    Text(
                        text = stringResource(R.string.about),
                        style = MaterialTheme.typography.bodyLarge
                    )
                },
                leadingIcon = {
                    Image(
                        painter = painterResource(id = R.drawable.icon),
                        contentDescription = null,
                        modifier = Modifier
                            .size(24.dp)
                            .clip(CircleShape),
                        contentScale = ContentScale.Crop
                    )
                },
                onClick = {
                    onDismissRequest()
                    onNavigate("settings/about")
                },
                modifier = Modifier.height(48.dp)
            )
        }
    }
}

@Composable
fun DropdownMenuIconItem(
    title: String,
    icon: Int,
    trailingText: String? = null,
    shape: Shape = RectangleShape,
    containerColor: Color = Color.Transparent,
    onClick: () -> Unit = {}
) {
    Surface(
        shape = shape,
        color = containerColor,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 1.dp)
    ) {
        DropdownMenuItem(
            text = {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyLarge
                )
            },
            leadingIcon = {
                Icon(
                    painter = painterResource(id = icon),
                    contentDescription = null,
                    modifier = Modifier.size(24.dp)
                )
            },
            trailingIcon = trailingText?.let {
                {
                    Text(
                        text = it,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            onClick = onClick,
            modifier = Modifier.height(48.dp)
        )
    }
}
