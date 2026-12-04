/**
 * vivimusic Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.music.vivi.ui.screens.settings

import android.app.Activity
import android.content.Intent
import android.os.Build
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.music.vivi.LocalPlayerAwareWindowInsets
import com.music.vivi.R

import com.music.vivi.constants.CanvasThumbnailAnimationKey
import com.music.vivi.constants.ChipSortTypeKey
import com.music.vivi.constants.CropAlbumArtKey
import com.music.vivi.constants.DefaultOpenTabKey
import com.music.vivi.constants.DensityScale
import com.music.vivi.constants.DensityScaleKey
import com.music.vivi.constants.DynamicThemeKey
import com.music.vivi.constants.EnableDynamicIconKey
import com.music.vivi.constants.EnableHighRefreshRateKey
import com.music.vivi.constants.EnableLandscapeScalingKey
import com.music.vivi.constants.EnableLyricsThumbnailPlayPauseKey
import com.music.vivi.constants.GridItemSize
import com.music.vivi.constants.GridItemsSizeKey
import com.music.vivi.constants.HidePlayerStatusBarKey
import com.music.vivi.constants.HidePlayerThumbnailKey
import com.music.vivi.constants.ShowPlayerThumbnailShadowKey
import com.music.vivi.constants.PlayerThumbnailShadowElevationKey
import com.music.vivi.constants.LibraryFilter
import com.music.vivi.constants.ListenTogetherInTopBarKey
import com.music.vivi.constants.LyricsAnimationStyle
import com.music.vivi.constants.LyricsAnimationStyleKey
import com.music.vivi.constants.LyricsBoldKey
import com.music.vivi.constants.LyricsTextPositionKey
import com.music.vivi.constants.PlayerBackgroundStyle
import com.music.vivi.constants.PlayerBackgroundStyleKey
import com.music.vivi.constants.PlayerButtonsStyle
import com.music.vivi.constants.PlayerButtonsStyleKey
import com.music.vivi.constants.PureBlackMiniPlayerKey
import com.music.vivi.constants.RotatingThumbnailKey
import com.music.vivi.constants.SelectedThemeColorKey
import com.music.vivi.constants.SelectedFontKey
import com.music.vivi.constants.AppFont
import com.music.vivi.constants.ShowCachedPlaylistKey
import com.music.vivi.constants.ShowDownloadedPlaylistKey
import com.music.vivi.constants.ShowLikedPlaylistKey
import com.music.vivi.constants.ShowTopPlaylistKey
import com.music.vivi.constants.PlayerSliderThicknessKey
import com.music.vivi.constants.SliderStyle
import com.music.vivi.constants.SliderStyleKey
import com.music.vivi.constants.FloatingNavBarKey
import com.music.vivi.constants.FrostedBarsKey
import com.music.vivi.constants.FrostedMiniPlayerKey
import com.music.vivi.constants.SlimNavBarKey
import com.music.vivi.constants.SquigglySliderKey
import com.music.vivi.constants.SwipeSensitivityKey
import com.music.vivi.constants.SwipeThumbnailKey
import com.music.vivi.constants.SwipeLyricsKey
import com.music.vivi.constants.SwipeToRemoveSongKey
import com.music.vivi.constants.SwipeToSongKey
import com.music.vivi.constants.ThumbnailCornerRadiusKey
import com.music.vivi.constants.UseAppleMiniPlayerKey
import com.music.vivi.constants.UseNewMiniPlayerDesignKey
import com.music.vivi.constants.UseNewPlayerDesignKey
import com.music.vivi.constants.UseExpressiveAlbumDesignKey
import com.music.vivi.constants.ExpressiveSongAlbumImageKey
import com.music.vivi.ui.component.ThumbnailCornerRadiusModal
import com.music.vivi.ui.component.DefaultDialog
import com.music.vivi.ui.component.EnumDialog
import com.music.vivi.ui.component.IconButton
import com.music.vivi.ui.component.DEFAULT_PLAYER_SLIDER_THICKNESS
import com.music.vivi.ui.component.ExpressiveSettingGroup
import com.music.vivi.ui.component.MAX_PLAYER_SLIDER_THICKNESS
import com.music.vivi.ui.component.MIN_PLAYER_SLIDER_THICKNESS
import com.music.vivi.ui.component.Material3SettingsItem
import com.music.vivi.ui.component.PlayerSliderTrack
import com.music.vivi.ui.component.ScaledDefaultSliderTrack
import com.music.vivi.ui.component.SquigglySlider
import com.music.vivi.ui.component.ThinSlider
import com.music.vivi.ui.component.WavySlider
import com.music.vivi.ui.component.isDefaultPlayerSliderThickness
import com.music.vivi.ui.component.sanitizePlayerSliderThickness
import com.music.vivi.ui.component.scaledSlimSliderHeight
import com.music.vivi.ui.component.scaledThinSliderHeight
import com.music.vivi.ui.component.scaledWavySliderStrokeWidth
import com.music.vivi.ui.component.scaledWavySliderThumbRadius
import com.ermohdamaan.justforpixel.justforpixelexpressivelab.core.components.sliders.ExpressiveWavySlider
import com.music.vivi.ui.theme.DefaultThemeColor
import com.music.vivi.ui.theme.PlayerSliderColors
import com.music.vivi.ui.utils.backToMain
import com.music.vivi.utils.IconUtils
import com.music.vivi.utils.rememberEnumPreference
import com.music.vivi.utils.rememberPreference
import kotlinx.coroutines.launch
import kotlin.math.roundToInt
import com.music.vivi.constants.LyricsClickKey
import com.music.vivi.constants.LyricsScrollKey
import com.music.vivi.constants.MiniPlayerBackgroundStyleKey
import com.music.vivi.constants.ShowCommentButtonKey
import com.music.vivi.constants.EnableSettingsPopupKey

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppearanceSettings(
    navController: NavController,
    scrollBehavior: TopAppBarScrollBehavior,
    activity: Activity,
    snackbarHostState: SnackbarHostState,
) {

    val (selectedFontValue) = rememberPreference(
        SelectedFontKey,
        defaultValue = AppFont.POPPINS.value
    )
    val (enableDynamicIcon, onEnableDynamicIconChange) = rememberPreference(
        EnableDynamicIconKey,
        defaultValue = true
    )
    val (enableSettingsPopup, onEnableSettingsPopupChange) = rememberPreference(
        EnableSettingsPopupKey,
        defaultValue = true
    )
    val (enableHighRefreshRate, onEnableHighRefreshRateChange) = rememberPreference(
        EnableHighRefreshRateKey,
        defaultValue = true
    )
    val (selectedThemeColorInt) = rememberPreference(
        SelectedThemeColorKey,
        defaultValue = DefaultThemeColor.toArgb()
    )
    // Check if user has selected a custom color (not the default/dynamic color)
    val isUsingCustomColor = selectedThemeColorInt != DefaultThemeColor.toArgb()
    val coroutineScope = rememberCoroutineScope()

    fun handleIconChange(enabled: Boolean) {
        onEnableDynamicIconChange(enabled)
        IconUtils.setIcon(activity, enabled)
        coroutineScope.launch {
            val result = snackbarHostState.showSnackbar(
                message = "Icon updated, restart to apply",
                actionLabel = "Restart"
            )
            if (result == SnackbarResult.ActionPerformed) {
                val packageManager = activity.packageManager
                val intent = packageManager.getLaunchIntentForPackage(activity.packageName)
                val componentName = intent?.component
                val mainIntent = Intent.makeRestartActivityTask(componentName)
                activity.startActivity(mainIntent)
                Runtime.getRuntime().exit(0)
            }
        }
    }


    val (useNewPlayerDesign, onUseNewPlayerDesignChange) = rememberPreference(
        UseNewPlayerDesignKey,
        defaultValue = false
    )
    
    val currentPlayerDesign = remember(useNewPlayerDesign) {
        if (useNewPlayerDesign) PlayerDesignOption.NEW else PlayerDesignOption.CLASSIC
    }
    var showPlayerDesignDialog by rememberSaveable { mutableStateOf(false) }
    
    val (useExpressiveAlbumDesign, onUseExpressiveAlbumDesignChange) = rememberPreference(
        UseExpressiveAlbumDesignKey,
        defaultValue = true
    )
    val (expressiveSongAlbumImage, onExpressiveSongAlbumImageChange) = rememberPreference(
        ExpressiveSongAlbumImageKey,
        defaultValue = false
    )
    val (useNewMiniPlayerDesign, onUseNewMiniPlayerDesignChange) = rememberPreference(
        UseNewMiniPlayerDesignKey,
        defaultValue = true
    )
    val (useAppleMiniPlayer, onUseAppleMiniPlayerChange) = rememberPreference(
        UseAppleMiniPlayerKey,
        defaultValue = false
    )
    val currentMiniPlayerDesign = remember(useNewMiniPlayerDesign, useAppleMiniPlayer) {
        when {
            useAppleMiniPlayer -> MiniPlayerDesignOption.APPLE
            useNewMiniPlayerDesign -> MiniPlayerDesignOption.NEW
            else -> MiniPlayerDesignOption.CLASSIC
        }
    }
    var showMiniPlayerDesignDialog by rememberSaveable { mutableStateOf(false) }
    val (hidePlayerThumbnail, onHidePlayerThumbnailChange) = rememberPreference(
        HidePlayerThumbnailKey,
        defaultValue = false
    )
    val (hidePlayerStatusBar, onHidePlayerStatusBarChange) = rememberPreference(
        HidePlayerStatusBarKey,
        defaultValue = false
    )
    val (showPlayerThumbnailShadow, onShowPlayerThumbnailShadowChange) = rememberPreference(
        ShowPlayerThumbnailShadowKey,
        defaultValue = false
    )
    val (playerThumbnailShadowElevation, onPlayerThumbnailShadowElevationChange) = rememberPreference(
        PlayerThumbnailShadowElevationKey,
        defaultValue = 8f
    )
    val (cropAlbumArt, onCropAlbumArtChange) = rememberPreference(
        CropAlbumArtKey,
        defaultValue = false
    )
    val (playerBackground, onPlayerBackgroundChange) =
        rememberEnumPreference(
            PlayerBackgroundStyleKey,
            defaultValue = PlayerBackgroundStyle.LIVE_MESH,
        )
    val (miniPlayerBackground, onMiniPlayerBackgroundChange) =
        rememberEnumPreference(
            MiniPlayerBackgroundStyleKey,
            defaultValue = PlayerBackgroundStyle.DEFAULT,
        )

    val (defaultOpenTab, onDefaultOpenTabChange) = rememberEnumPreference(
        DefaultOpenTabKey,
        defaultValue = NavigationTab.HOME
    )
    val (playerButtonsStyle, onPlayerButtonsStyleChange) = rememberEnumPreference(
        PlayerButtonsStyleKey,
        defaultValue = PlayerButtonsStyle.DEFAULT
    )
    val (lyricsPosition, onLyricsPositionChange) = rememberEnumPreference(
        LyricsTextPositionKey,
        defaultValue = LyricsPosition.LEFT
    )
    val (lyricsClick, onLyricsClickChange) = rememberPreference(LyricsClickKey, defaultValue = true)
    val (lyricsScroll, onLyricsScrollChange) = rememberPreference(
        LyricsScrollKey,
        defaultValue = true
    )
    val (lyricsAnimationStyle, onLyricsAnimationStyleChange) = rememberEnumPreference(
        LyricsAnimationStyleKey,
        defaultValue = LyricsAnimationStyle.VIVIMUSIC_1
    )
    val (lyricsBold, onLyricsBoldChange) = rememberPreference(LyricsBoldKey, defaultValue = true)
    val (swipeLyrics, onSwipeLyricsChange) = rememberPreference(SwipeLyricsKey, defaultValue = false)
    val (enableLyricsThumbnailPlayPause, onEnableLyricsThumbnailPlayPauseChange) = rememberPreference(EnableLyricsThumbnailPlayPauseKey, defaultValue = false)

    val (sliderStyle, onSliderStyleChange) = rememberEnumPreference(
        SliderStyleKey,
        defaultValue = SliderStyle.SLIM
    )
    val (squigglySlider, onSquigglySliderChange) = rememberPreference(
        SquigglySliderKey,
        defaultValue = false
    )
    val (playerSliderThicknessRaw, onPlayerSliderThicknessChange) = rememberPreference(
        PlayerSliderThicknessKey,
        defaultValue = DEFAULT_PLAYER_SLIDER_THICKNESS
    )
    val playerSliderThickness = sanitizePlayerSliderThickness(playerSliderThicknessRaw)
    val (swipeThumbnail, onSwipeThumbnailChange) = rememberPreference(
        SwipeThumbnailKey,
        defaultValue = true
    )
    val (swipeSensitivity, onSwipeSensitivityChange) = rememberPreference(
        SwipeSensitivityKey,
        defaultValue = 0.73f
    )

    val (rotatingThumbnail, onRotatingThumbnailChange) = rememberPreference(
        RotatingThumbnailKey,
        defaultValue = false
    )
    val (gridItemSize, onGridItemSizeChange) = rememberEnumPreference(
        GridItemsSizeKey,
        defaultValue = GridItemSize.SMALL
    )

    val (slimNav, onSlimNavChange) = rememberPreference(
        SlimNavBarKey,
        defaultValue = false
    )
    val (floatingNavBar, onFloatingNavBarChange) = rememberPreference(
        FloatingNavBarKey,
        defaultValue = false
    )
    val (frostedNavBar, onFrostedNavBarChange) = rememberPreference(
        FrostedBarsKey,
        defaultValue = true
    )
    val (frostedMiniPlayer, onFrostedMiniPlayerChange) = rememberPreference(
        FrostedMiniPlayerKey,
        defaultValue = false
    )

    // Density scale preferences
    val (densityScale, onDensityScaleChange) = rememberPreference(DensityScaleKey, defaultValue = 1.0f)
    val (enableLandscapeScaling, onEnableLandscapeScalingChange) = rememberPreference(
        EnableLandscapeScalingKey,
        defaultValue = true
    )
    var showDensityScaleDialog by rememberSaveable { mutableStateOf(false) }

    val (listenTogetherInTopBar, onListenTogetherInTopBarChange) = rememberPreference(
        ListenTogetherInTopBarKey,
        defaultValue = true
    )

    val (swipeToSong, onSwipeToSongChange) = rememberPreference(
        SwipeToSongKey,
        defaultValue = false
    )

    val (swipeToRemoveSong, onSwipeToRemoveSongChange) = rememberPreference(
        SwipeToRemoveSongKey,
        defaultValue = false
    )

    val (showLikedPlaylist, onShowLikedPlaylistChange) = rememberPreference(
        ShowLikedPlaylistKey,
        defaultValue = true
    )
    val (showDownloadedPlaylist, onShowDownloadedPlaylistChange) = rememberPreference(
        ShowDownloadedPlaylistKey,
        defaultValue = true
    )
    val (showTopPlaylist, onShowTopPlaylistChange) = rememberPreference(
        ShowTopPlaylistKey,
        defaultValue = true
    )
    val (showCachedPlaylist, onShowCachedPlaylistChange) = rememberPreference(
        ShowCachedPlaylistKey,
        defaultValue = true
    )
    val (showCommentButton, onShowCommentButtonChange) = rememberPreference(
        ShowCommentButtonKey,
        defaultValue = true
    )

    val availableBackgroundStyles = PlayerBackgroundStyle.entries

    val availableMiniPlayerBackgroundStyles = availableBackgroundStyles.filter { 
        it != PlayerBackgroundStyle.APPLE_MUSIC 
    }





    var showSliderOptionDialog by rememberSaveable {
        mutableStateOf(false)
    }

    if (showPlayerDesignDialog) {
        EnumDialog(
            onDismiss = { showPlayerDesignDialog = false },
            onSelect = { option ->
                when (option) {
                    PlayerDesignOption.CLASSIC -> {
                        onUseNewPlayerDesignChange(false)
                    }
                    PlayerDesignOption.NEW -> {
                        onUseNewPlayerDesignChange(true)
                    }
                }
                showPlayerDesignDialog = false
            },
            title = stringResource(R.string.player),
            current = currentPlayerDesign,
            values = PlayerDesignOption.values().toList(),
            valueText = {
                when (it) {
                    PlayerDesignOption.CLASSIC -> stringResource(R.string.classic_player)
                    PlayerDesignOption.NEW -> stringResource(R.string.new_player_design)
                }
            }
        )
    }

    if (showMiniPlayerDesignDialog) {
        EnumDialog(
            onDismiss = { showMiniPlayerDesignDialog = false },
            onSelect = { option ->
                when (option) {
                    MiniPlayerDesignOption.CLASSIC -> {
                        onUseAppleMiniPlayerChange(false)
                        onUseNewMiniPlayerDesignChange(false)
                    }
                    MiniPlayerDesignOption.NEW -> {
                        onUseAppleMiniPlayerChange(false)
                        onUseNewMiniPlayerDesignChange(true)
                    }
                    MiniPlayerDesignOption.APPLE -> {
                        onUseAppleMiniPlayerChange(true)
                        onUseNewMiniPlayerDesignChange(false)
                    }
                }
                showMiniPlayerDesignDialog = false
            },
            title = stringResource(R.string.mini_player),
            current = currentMiniPlayerDesign,
            values = MiniPlayerDesignOption.values().toList(),
            valueText = {
                when (it) {
                    MiniPlayerDesignOption.CLASSIC -> stringResource(R.string.classic_mini_player)
                    MiniPlayerDesignOption.NEW -> stringResource(R.string.new_mini_player_design)
                    MiniPlayerDesignOption.APPLE -> stringResource(R.string.apple_mini_player_design)
                }
            }
        )
    }



    var showPlayerBackgroundDialog by rememberSaveable {
        mutableStateOf(false)
    }

    var showMiniPlayerBackgroundDialog by rememberSaveable {
        mutableStateOf(false)
    }

    var showPlayerButtonsStyleDialog by rememberSaveable {
        mutableStateOf(false)
    }

    var showLyricsPositionDialog by rememberSaveable {
        mutableStateOf(false)
    }

    var showLyricsAnimationStyleDialog by rememberSaveable {
        mutableStateOf(false)
    }

    if (showLyricsPositionDialog) {
        EnumDialog(
            onDismiss = { showLyricsPositionDialog = false },
            onSelect = {
                onLyricsPositionChange(it)
                showLyricsPositionDialog = false
            },
            title = stringResource(R.string.lyrics_text_position),
            current = lyricsPosition,
            values = LyricsPosition.values().toList(),
            valueText = {
                when (it) {
                    LyricsPosition.LEFT -> stringResource(R.string.left)
                    LyricsPosition.CENTER -> stringResource(R.string.center)
                    LyricsPosition.RIGHT -> stringResource(R.string.right)
                }
            }
        )
    }

    if (showLyricsAnimationStyleDialog) {
        EnumDialog(
            onDismiss = { showLyricsAnimationStyleDialog = false },
            onSelect = {
                onLyricsAnimationStyleChange(it)
                showLyricsAnimationStyleDialog = false
            },
            title = stringResource(R.string.lyrics_animation_style),
            current = lyricsAnimationStyle,
            values = LyricsAnimationStyle.values().toList(),
            valueText = {
                when (it) {
                    LyricsAnimationStyle.VIVIMUSIC_1 -> stringResource(R.string.vivimusic_1)
                    LyricsAnimationStyle.METRO_LYRICS -> stringResource(R.string.lyrics_animation_metro)
                }
            }
        )
    }

    if (showPlayerButtonsStyleDialog) {
        EnumDialog(
            onDismiss = { showPlayerButtonsStyleDialog = false },
            onSelect = {
                onPlayerButtonsStyleChange(it)
                showPlayerButtonsStyleDialog = false
            },
            title = stringResource(R.string.player_buttons_style),
            current = playerButtonsStyle,
            values = PlayerButtonsStyle.values().toList(),
            valueText = {
                when (it) {
                    PlayerButtonsStyle.DEFAULT -> stringResource(R.string.default_style)
                    PlayerButtonsStyle.PRIMARY -> stringResource(R.string.primary_color_style)
                    PlayerButtonsStyle.TERTIARY -> stringResource(R.string.tertiary_color_style)
                }
            }
        )
    }

    if (showPlayerBackgroundDialog) {
        EnumDialog(
            onDismiss = { showPlayerBackgroundDialog = false },
            onSelect = {
                onPlayerBackgroundChange(it)
                showPlayerBackgroundDialog = false
            },
            title = stringResource(R.string.player_background_style),
            current = playerBackground,
            values = availableBackgroundStyles,
            valueText = {
                when (it) {
                    PlayerBackgroundStyle.DEFAULT -> stringResource(R.string.follow_theme)
                    PlayerBackgroundStyle.GRADIENT -> stringResource(R.string.gradient)
                    PlayerBackgroundStyle.BLUR -> stringResource(R.string.player_background_blur)
                    PlayerBackgroundStyle.GLOW_ANIMATED -> stringResource(R.string.glow_animated)
                    PlayerBackgroundStyle.APPLE_MUSIC -> stringResource(R.string.apple_music)
                    PlayerBackgroundStyle.LIVE_MESH -> stringResource(R.string.live_mesh)
                }
            }
        )
    }

    if (showMiniPlayerBackgroundDialog) {
        EnumDialog(
            onDismiss = { showMiniPlayerBackgroundDialog = false },
            onSelect = {
                onMiniPlayerBackgroundChange(it)
                showMiniPlayerBackgroundDialog = false
            },
            title = stringResource(R.string.miniplayer_background_style),
            current = miniPlayerBackground,
            values = availableMiniPlayerBackgroundStyles,
            valueText = {
                when (it) {
                    PlayerBackgroundStyle.DEFAULT -> stringResource(R.string.follow_theme)
                    PlayerBackgroundStyle.GRADIENT -> stringResource(R.string.gradient)
                    PlayerBackgroundStyle.BLUR -> stringResource(R.string.player_background_blur)
                    PlayerBackgroundStyle.GLOW_ANIMATED -> stringResource(R.string.glow_animated)
                    PlayerBackgroundStyle.LIVE_MESH -> stringResource(R.string.live_mesh)
                    else -> ""
                }
            }
        )
    }


    var showDefaultOpenTabDialog by rememberSaveable {
        mutableStateOf(false)
    }

    if (showDefaultOpenTabDialog) {
        EnumDialog(
            onDismiss = { showDefaultOpenTabDialog = false },
            onSelect = {
                onDefaultOpenTabChange(it)
                showDefaultOpenTabDialog = false
            },
            title = stringResource(R.string.default_open_tab),
            current = defaultOpenTab,
            values = NavigationTab.values().toList(),
            valueText = {
                when (it) {
                    NavigationTab.HOME -> stringResource(R.string.home)
                    NavigationTab.SEARCH -> stringResource(R.string.search)
                    NavigationTab.LIBRARY -> stringResource(R.string.filter_library)
                }
            }
        )
    }



    var showGridSizeDialog by rememberSaveable {
        mutableStateOf(false)
    }

    if (showGridSizeDialog) {
        EnumDialog(
            onDismiss = { showGridSizeDialog = false },
            onSelect = {
                onGridItemSizeChange(it)
                showGridSizeDialog = false
            },
            title = stringResource(R.string.grid_cell_size),
            current = gridItemSize,
            values = GridItemSize.values().toList(),
            valueText = {
                when (it) {
                    GridItemSize.BIG -> stringResource(R.string.big)
                    GridItemSize.SMALL -> stringResource(R.string.small)
                }
            }
        )
    }

    if (showDensityScaleDialog) {
        DefaultDialog(
            onDismiss = { showDensityScaleDialog = false },
            buttons = {
                TextButton(
                    onClick = { showDensityScaleDialog = false }
                ) {
                    Text(text = stringResource(android.R.string.cancel))
                }
            }
        ) {
            Column {
                DensityScale.entries.forEach { scale ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                onDensityScaleChange(scale.value)
                                showDensityScaleDialog = false
                            }
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(densityScaleLabelRes(scale)),
                            style = MaterialTheme.typography.bodyLarge,
                            color = if (densityScale == scale.value) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            }
                        )
                    }
                }
            }
        }
    }

    if (showSliderOptionDialog) {
        DefaultDialog(
            buttons = {
                TextButton(
                    onClick = { showSliderOptionDialog = false }
                ) {
                    Text(text = stringResource(android.R.string.cancel))
                }
            },
            onDismiss = {
                showSliderOptionDialog = false
            }
        ) {
            val sliderPreviewColors = PlayerSliderColors.getSliderColors(
                MaterialTheme.colorScheme.primary,
                PlayerBackgroundStyle.DEFAULT,
                isSystemInDarkTheme()
            )

            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier
                            .aspectRatio(1f)
                            .weight(1f)
                            .clip(RoundedCornerShape(16.dp))
                            .border(
                                1.dp,
                                if (sliderStyle == SliderStyle.DEFAULT && !squigglySlider) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                RoundedCornerShape(16.dp)
                            )
                            .clickable {
                                onSliderStyleChange(SliderStyle.DEFAULT)
                                onSquigglySliderChange(false)
                                showSliderOptionDialog = false
                            }
                            .padding(12.dp)
                    ) {
                        val sliderValue = 0.35f
                        Slider(
                            value = sliderValue,
                            valueRange = 0f..1f,
                            onValueChange = { /* preview only */ },
                            colors = sliderPreviewColors,
                            track = { sliderState ->
                                ScaledDefaultSliderTrack(
                                    sliderState = sliderState,
                                    colors = sliderPreviewColors,
                                    enabled = false,
                                    thicknessScale = playerSliderThickness,
                                )
                            },
                            enabled = false,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = stringResource(R.string.default_),
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier
                            .aspectRatio(1f)
                            .weight(1f)
                            .clip(RoundedCornerShape(16.dp))
                            .border(
                                1.dp,
                                if (sliderStyle == SliderStyle.WAVY && !squigglySlider) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                RoundedCornerShape(16.dp)
                            )
                            .clickable {
                                onSliderStyleChange(SliderStyle.WAVY)
                                onSquigglySliderChange(false)
                                showSliderOptionDialog = false
                            }
                            .padding(12.dp)
                    ) {
                        val sliderValue = 0.5f
                        WavySlider(
                            value = sliderValue,
                            valueRange = 0f..1f,
                            onValueChange = { /* preview only */ },
                            colors = sliderPreviewColors,
                            modifier = Modifier.weight(1f),
                            isPlaying = true,
                            strokeWidth = scaledWavySliderStrokeWidth(4.dp, playerSliderThickness),
                            thumbRadius = scaledWavySliderThumbRadius(playerSliderThickness),
                            enabled = false
                        )
                        Text(
                            text = stringResource(R.string.wavy),
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier
                            .aspectRatio(1f)
                            .weight(1f)
                            .clip(RoundedCornerShape(16.dp))
                            .border(
                                1.dp,
                                if (sliderStyle == SliderStyle.SLIM) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                RoundedCornerShape(16.dp)
                            )
                            .clickable {
                                onSliderStyleChange(SliderStyle.SLIM)
                                onSquigglySliderChange(false)
                                showSliderOptionDialog = false
                            }
                            .padding(12.dp)
                    ) {
                        val sliderValue = 0.65f
                        Slider(
                            value = sliderValue,
                            valueRange = 0f..1f,
                            onValueChange = { /* preview only */ },
                            thumb = { Spacer(modifier = Modifier.size(0.dp)) },
                            track = { sliderState ->
                                PlayerSliderTrack(
                                    sliderState = sliderState,
                                    trackHeight = scaledSlimSliderHeight(isActive = false, scale = playerSliderThickness),
                                    colors = sliderPreviewColors
                                )
                            },
                            colors = sliderPreviewColors,
                            enabled = false,
                            modifier = Modifier.weight(1f)
                        )

                        Text(
                            text = stringResource(R.string.slim),
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier
                            .aspectRatio(1f)
                            .weight(1f)
                            .clip(RoundedCornerShape(16.dp))
                            .border(
                                1.dp,
                                if (sliderStyle == SliderStyle.WAVY && squigglySlider) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                RoundedCornerShape(16.dp)
                            )
                            .clickable {
                                onSliderStyleChange(SliderStyle.WAVY)
                                onSquigglySliderChange(true)
                                showSliderOptionDialog = false
                            }
                            .padding(12.dp)
                    ) {
                        val sliderValue = 0.5f
                        SquigglySlider(
                            value = sliderValue,
                            valueRange = 0f..1f,
                            onValueChange = { /* preview only */ },
                            modifier = Modifier.weight(1f),
                            enabled = false,
                            colors = sliderPreviewColors,
                            isPlaying = true,
                            strokeWidth = scaledWavySliderStrokeWidth(5.dp, playerSliderThickness),
                        )
                        Text(
                            text = stringResource(R.string.squiggly),
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier
                            .aspectRatio(1f)
                            .weight(1f)
                            .clip(RoundedCornerShape(16.dp))
                            .border(
                                1.dp,
                                if (sliderStyle == SliderStyle.EXPRESSIVE) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                RoundedCornerShape(16.dp)
                            )
                            .clickable {
                                onSliderStyleChange(SliderStyle.EXPRESSIVE)
                                onSquigglySliderChange(false)
                                showSliderOptionDialog = false
                            }
                            .padding(12.dp)
                    ) {
                        val sliderValue = 0.5f
                        ExpressiveWavySlider(
                            value = { sliderValue },
                            valueRange = 0f..1f,
                            onValueChange = { /* preview only */ },
                            modifier = Modifier.weight(1f),
                            enabled = false,
                            isPlaying = true,
                            activeTrackColor = sliderPreviewColors.activeTrackColor,
                            thumbColor = sliderPreviewColors.thumbColor,
                            strokeWidth = scaledWavySliderStrokeWidth(5.dp, playerSliderThickness),
                            thumbRadius = scaledWavySliderThumbRadius(playerSliderThickness),
                        )
                        Text(
                            text = stringResource(R.string.expressive_wavy),
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier
                            .aspectRatio(1f)
                            .weight(1f)
                            .clip(RoundedCornerShape(16.dp))
                            .border(
                                1.dp,
                                if (sliderStyle == SliderStyle.THIN) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                RoundedCornerShape(16.dp)
                            )
                            .clickable {
                                onSliderStyleChange(SliderStyle.THIN)
                                onSquigglySliderChange(false)
                                showSliderOptionDialog = false
                            }
                            .padding(12.dp)
                    ) {
                        val sliderValue = 0.5f
                        ThinSlider(
                            value = sliderValue,
                            valueRange = 0f..1f,
                            onValueChange = { /* preview only */ },
                            colors = sliderPreviewColors,
                            enabled = false,
                            idleHeight = scaledThinSliderHeight(isActive = false, scale = playerSliderThickness),
                            activeHeight = scaledThinSliderHeight(isActive = true, scale = playerSliderThickness),
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = stringResource(R.string.thin_slider),
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }

    Column(
        Modifier
            .windowInsetsPadding(LocalPlayerAwareWindowInsets.current)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp),
    ) {
        ExpressiveSettingGroup(
            title = stringResource(R.string.theme),
            items = buildList {
//                add(
//                    Material3SettingsItem(
//                        icon = painterResource(R.drawable.ic_dynamic_icon),
//                        title = { Text(stringResource(R.string.enable_dynamic_icon)) },
//                        trailingContent = {
//                            Switch(
//                                checked = enableDynamicIcon,
//                                onCheckedChange = { handleIconChange(it) },
//                                thumbContent = {
//                                    Icon(
//                                        painter = painterResource(
//                                            id = if (enableDynamicIcon) R.drawable.check else R.drawable.close
//                                        ),
//                                        contentDescription = null,
//                                        modifier = Modifier.size(SwitchDefaults.IconSize)
//                                    )
//                                }
//                            )
//                        },
//                        onClick = { handleIconChange(!enableDynamicIcon) }
//                    )
//                )
                add(
                    Material3SettingsItem(
                        icon = painterResource(R.drawable.palette),
                        title = { Text(stringResource(R.string.theme)) },
                        searchKey = R.string.theme,
                        onClick = { navController.navigate("settings/appearance/theme") }
                    )
                )
                add(
                    Material3SettingsItem(
                        icon = painterResource(R.drawable.alphabet_cyrillic),
                        title = { Text(stringResource(R.string.app_font)) },
                        searchKey = R.string.app_font,
                        description = {
                            val fontLabel = when (AppFont.fromValue(selectedFontValue)) {
                                AppFont.POPPINS -> stringResource(R.string.font_poppins)
                                AppFont.SYSTEM -> stringResource(R.string.font_system)
                                AppFont.OUTFIT -> stringResource(R.string.font_outfit)
                                AppFont.PLUS_JAKARTA_SANS -> stringResource(R.string.font_plus_jakarta_sans)
                                AppFont.CUSTOM -> stringResource(R.string.font_custom)
                            }
                            Text(fontLabel)
                        },
                        onClick = { navController.navigate("settings/appearance/font") }
                    )
                )
                add(
                    Material3SettingsItem(
                        icon = painterResource(R.drawable.speed),
                        title = { Text(stringResource(R.string.enable_high_refresh_rate)) },
                        searchKey = R.string.enable_high_refresh_rate,
                        description = { Text(stringResource(R.string.enable_high_refresh_rate_desc)) },
                        trailingContent = {
                            Switch(
                                checked = enableHighRefreshRate,
                                onCheckedChange = onEnableHighRefreshRateChange,
                                thumbContent = {
                                    Icon(
                                        painter = painterResource(
                                            id = if (enableHighRefreshRate) R.drawable.check else R.drawable.close
                                        ),
                                        contentDescription = null,
                                        modifier = Modifier.size(SwitchDefaults.IconSize)
                                    )
                                }
                            )
                        },
                        onClick = { onEnableHighRefreshRateChange(!enableHighRefreshRate) }
                    )
                )

                add(
                    Material3SettingsItem(
                        icon = painterResource(R.drawable.settings), // Or tuning/setting generic icon
                        title = { Text(stringResource(R.string.enable_settings_dropdown)) },
                        searchKey = R.string.enable_settings_dropdown,
                        description = { Text(stringResource(R.string.enable_settings_dropdown_desc)) },
                        trailingContent = {
                            Switch(
                                checked = enableSettingsPopup,
                                onCheckedChange = onEnableSettingsPopupChange,
                                thumbContent = {
                                    Icon(
                                        painter = painterResource(
                                            id = if (enableSettingsPopup) R.drawable.check else R.drawable.close
                                        ),
                                        contentDescription = null,
                                        modifier = Modifier.size(SwitchDefaults.IconSize)
                                    )
                                }
                            )
                        },
                        onClick = { onEnableSettingsPopupChange(!enableSettingsPopup) }
                    )
                )


            }
        )

        Spacer(modifier = Modifier.height(27.dp))

        val (pureBlackMiniPlayer, onPureBlackMiniPlayerChange) = rememberPreference(
            PureBlackMiniPlayerKey,
            defaultValue = false
        )

        ExpressiveSettingGroup(
            title = stringResource(id = R.string.mini_player),
            items = buildList {
                add(
                    Material3SettingsItem(
                        icon = painterResource(R.drawable.nav_bar),
                        title = { Text(stringResource(R.string.mini_player)) },
                        searchKey = R.string.mini_player,
                        description = {
                            Text(
                                text = when (currentMiniPlayerDesign) {
                                    MiniPlayerDesignOption.CLASSIC -> stringResource(R.string.classic_mini_player)
                                    MiniPlayerDesignOption.NEW -> stringResource(R.string.new_mini_player_design)
                                    MiniPlayerDesignOption.APPLE -> stringResource(R.string.apple_mini_player_design)
                                }
                            )
                        },
                        onClick = { showMiniPlayerDesignDialog = true }
                    )
                )
                add(
                    Material3SettingsItem(
                        icon = painterResource(R.drawable.contrast),
                        title = { Text(stringResource(R.string.pure_black_mini_player)) },
                        searchKey = R.string.pure_black_mini_player,
                        trailingContent = {
                            Switch(
                                checked = pureBlackMiniPlayer,
                                onCheckedChange = onPureBlackMiniPlayerChange,
                                thumbContent = {
                                    Icon(
                                        painter = painterResource(
                                            id = if (pureBlackMiniPlayer) R.drawable.check else R.drawable.close
                                        ),
                                        contentDescription = null,
                                        modifier = Modifier.size(SwitchDefaults.IconSize)
                                    )
                                }
                            )
                        },
                        onClick = { onPureBlackMiniPlayerChange(!pureBlackMiniPlayer) }
                    )
                )
                add(
                    Material3SettingsItem(
                        icon = painterResource(R.drawable.palette),
                        title = { Text(stringResource(R.string.miniplayer_background_style)) },
                        searchKey = R.string.miniplayer_background_style,
                        description = {
                            Text(
                                when (miniPlayerBackground) {
                                    PlayerBackgroundStyle.DEFAULT -> stringResource(R.string.follow_theme)
                                    PlayerBackgroundStyle.GRADIENT -> stringResource(R.string.gradient)
                                    PlayerBackgroundStyle.BLUR -> stringResource(R.string.player_background_blur)
                                    PlayerBackgroundStyle.GLOW_ANIMATED -> stringResource(R.string.glow_animated)
                                    PlayerBackgroundStyle.LIVE_MESH -> stringResource(R.string.live_mesh)
                                    else -> stringResource(R.string.follow_theme)
                                }
                            )
                        },
                        enabled = !frostedMiniPlayer,
                        onClick = if (!frostedMiniPlayer) ({ showMiniPlayerBackgroundDialog = true }) else null
                    )
                )
                add(
                    Material3SettingsItem(
                        icon = painterResource(R.drawable.blur_on),
                        title = { Text(stringResource(R.string.frosted_miniplayer)) },
                        searchKey = R.string.frosted_miniplayer,
                        description = { Text(stringResource(R.string.frosted_miniplayer_desc)) },
                        trailingContent = {
                            Switch(
                                checked = frostedMiniPlayer,
                                onCheckedChange = onFrostedMiniPlayerChange,
                                thumbContent = {
                                    Icon(
                                        painter = painterResource(
                                            id = if (frostedMiniPlayer) R.drawable.check else R.drawable.close
                                        ),
                                        contentDescription = null,
                                        modifier = Modifier.size(SwitchDefaults.IconSize)
                                    )
                                }
                            )
                        },
                        onClick = { onFrostedMiniPlayerChange(!frostedMiniPlayer) }
                    )
                )
            }
        )

        Spacer(modifier = Modifier.height(27.dp))

        val (thumbnailCornerRadius, onThumbnailCornerRadiusChange) = rememberPreference(
            ThumbnailCornerRadiusKey,
            defaultValue = 3f
        )
        
        var showSensitivityDialog by rememberSaveable { mutableStateOf(false) }
        var showThumbnailCornerRadiusDialog by rememberSaveable { mutableStateOf(false) }

        ExpressiveSettingGroup(
            title = stringResource(R.string.player),
            items = listOfNotNull(
                Material3SettingsItem(
                    icon = painterResource(R.drawable.palette),
                    title = { Text(stringResource(R.string.player_design)) },
                    searchKey = R.string.player_design,
                    description = {
                        Text(
                            when (currentPlayerDesign) {
                                PlayerDesignOption.CLASSIC -> stringResource(R.string.classic_player)
                                PlayerDesignOption.NEW -> stringResource(R.string.new_player_design)
                            }
                        )
                    },
                    onClick = { showPlayerDesignDialog = true }
                ),
                Material3SettingsItem(
                    icon = painterResource(R.drawable.gradient),
                    title = { Text(stringResource(R.string.player_background_style)) },
                    searchKey = R.string.player_background_style,
                    description = {
                        Text(
                            when (playerBackground) {
                                PlayerBackgroundStyle.DEFAULT -> stringResource(R.string.follow_theme)
                                PlayerBackgroundStyle.GRADIENT -> stringResource(R.string.gradient)
                                PlayerBackgroundStyle.BLUR -> stringResource(R.string.player_background_blur)
                                PlayerBackgroundStyle.GLOW_ANIMATED -> stringResource(R.string.glow_animated)
                                PlayerBackgroundStyle.APPLE_MUSIC -> stringResource(R.string.apple_music)
                                PlayerBackgroundStyle.LIVE_MESH -> stringResource(R.string.live_mesh)
                            }
                        )
                    },
                    onClick = { showPlayerBackgroundDialog = true }
                ),
                Material3SettingsItem(
                    icon = painterResource(R.drawable.hide_image),
                    title = { Text(stringResource(R.string.hide_player_thumbnail)) },
                    searchKey = R.string.hide_player_thumbnail,
                    description = { Text(stringResource(R.string.hide_player_thumbnail_desc)) },
                    trailingContent = {
                        Switch(
                            checked = hidePlayerThumbnail,
                            onCheckedChange = onHidePlayerThumbnailChange,
                            thumbContent = {
                                Icon(
                                    painter = painterResource(
                                        id = if (hidePlayerThumbnail) R.drawable.check else R.drawable.close
                                    ),
                                    contentDescription = null,
                                    modifier = Modifier.size(SwitchDefaults.IconSize)
                                )
                            }
                        )
                    },
                    onClick = { onHidePlayerThumbnailChange(!hidePlayerThumbnail) }
                ),
                Material3SettingsItem(
                    icon = painterResource(R.drawable.hide_image),
                    title = { Text(stringResource(R.string.hide_player_status_bar)) },
                    searchKey = R.string.hide_player_status_bar,
                    description = { Text(stringResource(R.string.hide_player_status_bar_desc)) },
                    trailingContent = {
                        Switch(
                            checked = hidePlayerStatusBar,
                            onCheckedChange = onHidePlayerStatusBarChange,
                            thumbContent = {
                                Icon(
                                    painter = painterResource(
                                        id = if (hidePlayerStatusBar) R.drawable.check else R.drawable.close
                                    ),
                                    contentDescription = null,
                                    modifier = Modifier.size(SwitchDefaults.IconSize)
                                )
                            }
                        )
                    },
                    onClick = { onHidePlayerStatusBarChange(!hidePlayerStatusBar) }
                ),
                Material3SettingsItem(
                    icon = painterResource(R.drawable.contrast),
                    title = { Text(stringResource(R.string.show_player_thumbnail_shadow)) },
                    searchKey = R.string.show_player_thumbnail_shadow,
                    description = { Text(stringResource(R.string.show_player_thumbnail_shadow_desc)) },
                    trailingContent = {
                        Switch(
                            checked = showPlayerThumbnailShadow,
                            onCheckedChange = onShowPlayerThumbnailShadowChange,
                            thumbContent = {
                                Icon(
                                    painter = painterResource(
                                        id = if (showPlayerThumbnailShadow) R.drawable.check else R.drawable.close
                                    ),
                                    contentDescription = null,
                                    modifier = Modifier.size(SwitchDefaults.IconSize)
                                )
                            }
                        )
                    },
                    onClick = { onShowPlayerThumbnailShadowChange(!showPlayerThumbnailShadow) }
                ),
                if (showPlayerThumbnailShadow) {
                    Material3SettingsItem(
                        icon = painterResource(R.drawable.sliders),
                        title = { Text(stringResource(R.string.player_thumbnail_shadow_depth)) },
                        searchKey = R.string.player_thumbnail_shadow_depth,
                        description = {
                            Column {
                                Text(stringResource(R.string.player_thumbnail_shadow_depth_desc))
                                Text("${playerThumbnailShadowElevation.roundToInt()}dp")
                                Slider(
                                    value = playerThumbnailShadowElevation,
                                    onValueChange = onPlayerThumbnailShadowElevationChange,
                                    valueRange = 2f..24f,
                                    steps = 10
                                )
                            }
                        }
                    )
                } else null,
                Material3SettingsItem(
                    icon = painterResource(R.drawable.image),
                    title = { Text(stringResource(R.string.thumbnail_corner_radius)) },
                    searchKey = R.string.thumbnail_corner_radius,
                    description = { Text(stringResource(R.string.thumbnail_corner_radius_desc)) },
                    trailingContent = {
                        Text(
                            text = "${thumbnailCornerRadius.roundToInt()}dp",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    },
                    onClick = { showThumbnailCornerRadiusDialog = true }
                ),
                Material3SettingsItem(
                    icon = painterResource(R.drawable.crop),
                    title = { Text(stringResource(R.string.crop_album_art)) },
                    searchKey = R.string.crop_album_art,
                    description = { Text(stringResource(R.string.crop_album_art_desc)) },
                    trailingContent = {
                        Switch(
                            checked = cropAlbumArt,
                            onCheckedChange = onCropAlbumArtChange,
                            thumbContent = {
                                Icon(
                                    painter = painterResource(
                                        id = if (cropAlbumArt) R.drawable.check else R.drawable.close
                                    ),
                                    contentDescription = null,
                                    modifier = Modifier.size(SwitchDefaults.IconSize)
                                )
                            }
                        )
                    },
                    onClick = { onCropAlbumArtChange(!cropAlbumArt) }
                ),
                Material3SettingsItem(
                    icon = painterResource(R.drawable.palette),
                    title = { Text(stringResource(R.string.player_buttons_style)) },
                    searchKey = R.string.player_buttons_style,
                    description = {
                        Text(
                            when (playerButtonsStyle) {
                                PlayerButtonsStyle.DEFAULT -> stringResource(R.string.default_style)
                                PlayerButtonsStyle.PRIMARY -> stringResource(R.string.primary_color_style)
                                PlayerButtonsStyle.TERTIARY -> stringResource(R.string.tertiary_color_style)
                            }
                        )
                    },
                    onClick = { showPlayerButtonsStyleDialog = true }
                ),
                Material3SettingsItem(
                    icon = painterResource(R.drawable.sliders),
                    title = { Text(stringResource(R.string.player_slider_style)) },
                    searchKey = R.string.player_slider_style,
                    description = {
                        Text(
                            if (useNewPlayerDesign) {
                                when (sliderStyle) {
                                    SliderStyle.DEFAULT -> stringResource(R.string.default_)
                                    SliderStyle.WAVY -> if (squigglySlider) stringResource(R.string.squiggly) else stringResource(
                                        R.string.wavy
                                    )
                                    SliderStyle.SLIM -> stringResource(R.string.slim)
                                    SliderStyle.EXPRESSIVE -> stringResource(R.string.expressive_wavy)
                                    SliderStyle.THIN -> stringResource(R.string.thin_slider)
                                }
                            } else {
                                stringResource(R.string.thin_slider)
                            }
                        )
                    },
                    enabled = useNewPlayerDesign,
                    onClick = if (useNewPlayerDesign) ({ showSliderOptionDialog = true }) else null
                ),
                Material3SettingsItem(
                    icon = painterResource(R.drawable.sliders),
                    title = { Text(stringResource(R.string.player_slider_thickness)) },
                    searchKey = R.string.player_slider_thickness,
                    description = {
                        Column {
                            Text(stringResource(R.string.player_slider_thickness_desc))
                            Spacer(modifier = Modifier.height(8.dp))
                            Slider(
                                value = playerSliderThickness,
                                onValueChange = {
                                    onPlayerSliderThicknessChange(sanitizePlayerSliderThickness(it))
                                },
                                valueRange = MIN_PLAYER_SLIDER_THICKNESS..MAX_PLAYER_SLIDER_THICKNESS,
                                steps = 15,
                            )
                        }
                    },
                    trailingContent = {
                        Text(
                            text = "${(playerSliderThickness * 100).roundToInt()}%",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable(
                                    enabled = !isDefaultPlayerSliderThickness(playerSliderThickness)
                                ) {
                                    onPlayerSliderThicknessChange(DEFAULT_PLAYER_SLIDER_THICKNESS)
                                }
                                .padding(horizontal = 4.dp, vertical = 2.dp)
                        )
                    },
                ),
                Material3SettingsItem(
                    icon = painterResource(R.drawable.swipe),
                    title = { Text(stringResource(R.string.enable_swipe_thumbnail)) },
                    searchKey = R.string.enable_swipe_thumbnail,
                    trailingContent = {
                        Switch(
                            checked = swipeThumbnail,
                            onCheckedChange = onSwipeThumbnailChange,
                            thumbContent = {
                                Icon(
                                    painter = painterResource(
                                        id = if (swipeThumbnail) R.drawable.check else R.drawable.close
                                    ),
                                    contentDescription = null,
                                    modifier = Modifier.size(SwitchDefaults.IconSize)
                                )
                            }
                        )
                    },
                    onClick = { onSwipeThumbnailChange(!swipeThumbnail) }
                ),

                if (useNewPlayerDesign) {
                    Material3SettingsItem(
                        icon = painterResource(R.drawable.image),
                        title = { Text(stringResource(R.string.rotating_thumbnail)) },
                        searchKey = R.string.rotating_thumbnail,
                        description = { Text(stringResource(R.string.rotating_thumbnail_desc)) },
                        trailingContent = {
                            Switch(
                                checked = rotatingThumbnail,
                                onCheckedChange = onRotatingThumbnailChange,
                                thumbContent = {
                                    Icon(
                                        painter = painterResource(
                                            id = if (rotatingThumbnail) R.drawable.check else R.drawable.close
                                        ),
                                        contentDescription = null,
                                        modifier = Modifier.size(SwitchDefaults.IconSize)
                                    )
                                }
                            )
                        },
                        onClick = { onRotatingThumbnailChange(!rotatingThumbnail) }
                    )
                } else null,
                Material3SettingsItem(
                    icon = painterResource(R.drawable.chat_msg),
                    title = { Text(stringResource(R.string.show_comment_button)) },
                    searchKey = R.string.show_comment_button,
                    description = { Text(stringResource(R.string.show_comment_button_description)) },
                    trailingContent = {
                        Switch(
                            checked = showCommentButton,
                            onCheckedChange = onShowCommentButtonChange,
                            thumbContent = {
                                Icon(
                                    painter = painterResource(
                                        id = if (showCommentButton) R.drawable.check else R.drawable.close
                                    ),
                                    contentDescription = null,
                                    modifier = Modifier.size(SwitchDefaults.IconSize)
                                )
                            }
                        )
                    },
                    onClick = { onShowCommentButtonChange(!showCommentButton) }
                )
            ) + if (swipeThumbnail) listOf(
                Material3SettingsItem(
                    icon = painterResource(R.drawable.tune),
                    title = { Text(stringResource(R.string.swipe_sensitivity)) },
                    searchKey = R.string.swipe_sensitivity,
                    description = {
                        Text(
                            stringResource(
                                R.string.sensitivity_percentage,
                                (swipeSensitivity * 100).roundToInt()
                            )
                        )
                    },
                    onClick = { showSensitivityDialog = true }
                )
            ) else emptyList()
        )

        if (showSensitivityDialog) {
            var tempSensitivity by remember { mutableFloatStateOf(swipeSensitivity) }

            DefaultDialog(
                onDismiss = {
                    tempSensitivity = swipeSensitivity
                    showSensitivityDialog = false
                },
                buttons = {
                    TextButton(
                        onClick = {
                            tempSensitivity = 0.73f
                        }
                    ) {
                        Text(stringResource(R.string.reset))
                    }

                    Spacer(modifier = Modifier.weight(1f))

                    TextButton(
                        onClick = {
                            tempSensitivity = swipeSensitivity
                            showSensitivityDialog = false
                        }
                    ) {
                        Text(stringResource(android.R.string.cancel))
                    }
                    TextButton(
                        onClick = {
                            onSwipeSensitivityChange(tempSensitivity)
                            showSensitivityDialog = false
                        }
                    ) {
                        Text(stringResource(android.R.string.ok))
                    }
                }
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(16.dp)
                ) {
                    Text(
                        text = stringResource(R.string.swipe_sensitivity),
                        style = MaterialTheme.typography.headlineSmall,
                        modifier = Modifier.padding(bottom = 16.dp)
                    )

                    Text(
                        text = stringResource(
                            R.string.sensitivity_percentage,
                            (tempSensitivity * 100).roundToInt()
                        ),
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier.padding(bottom = 16.dp)
                    )

                    Slider(
                        value = tempSensitivity,
                        onValueChange = { tempSensitivity = it },
                        valueRange = 0f..1f,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        if (showThumbnailCornerRadiusDialog) {
            ThumbnailCornerRadiusModal(
                initialRadius = thumbnailCornerRadius,
                onDismiss = { showThumbnailCornerRadiusDialog = false },
                onRadiusSelected = { radius ->
                    onThumbnailCornerRadiusChange(radius)
                    showThumbnailCornerRadiusDialog = false
                }
            )
        }

        Spacer(modifier = Modifier.height(27.dp))

        ExpressiveSettingGroup(
            title = stringResource(R.string.album_settings),
            items = buildList {
                add(
                    Material3SettingsItem(
                        icon = painterResource(R.drawable.album),
                        title = { Text(stringResource(R.string.use_expressive_album_design)) },
                        searchKey = R.string.use_expressive_album_design,
                        description = { Text(stringResource(R.string.use_expressive_album_design_desc)) },
                        trailingContent = {
                            Switch(
                                checked = useExpressiveAlbumDesign,
                                onCheckedChange = onUseExpressiveAlbumDesignChange,
                                thumbContent = {
                                    Icon(
                                        painter = painterResource(
                                            id = if (useExpressiveAlbumDesign) R.drawable.check else R.drawable.close
                                        ),
                                        contentDescription = null,
                                        modifier = Modifier.size(SwitchDefaults.IconSize)
                                    )
                                }
                            )
                        },
                        onClick = { onUseExpressiveAlbumDesignChange(!useExpressiveAlbumDesign) }
                    )
                )
                if (useExpressiveAlbumDesign) {
                    add(
                        Material3SettingsItem(
                            icon = painterResource(R.drawable.image),
                            title = { Text(stringResource(R.string.show_song_thumbnail_in_list)) },
                            searchKey = R.string.show_song_thumbnail_in_list,
                            description = { Text(stringResource(R.string.show_song_thumbnail_in_list_desc)) },
                            trailingContent = {
                                Checkbox(
                                    checked = expressiveSongAlbumImage,
                                    onCheckedChange = onExpressiveSongAlbumImageChange
                                )
                            },
                            onClick = { onExpressiveSongAlbumImageChange(!expressiveSongAlbumImage) }
                        )
                    )
                }
            }
        )

        Spacer(modifier = Modifier.height(27.dp))

        ExpressiveSettingGroup(
            title = stringResource(R.string.lyrics),
            items = listOfNotNull(
                Material3SettingsItem(
                    icon = painterResource(R.drawable.lyrics),
                    title = { Text(stringResource(R.string.lyrics_text_position)) },
                    searchKey = R.string.lyrics_text_position,
                    description = {
                        Text(
                            when (lyricsPosition) {
                                LyricsPosition.LEFT -> stringResource(R.string.left)
                                LyricsPosition.CENTER -> stringResource(R.string.center)
                                LyricsPosition.RIGHT -> stringResource(R.string.right)
                            }
                        )
                    },
                    onClick = { showLyricsPositionDialog = true }
                ),
                Material3SettingsItem(
                    icon = painterResource(R.drawable.lyrics),
                    title = { Text(stringResource(R.string.lyrics_animation_style)) },
                    searchKey = R.string.lyrics_animation_style,
                    description = {
                        Text(
                            when (lyricsAnimationStyle) {
                                LyricsAnimationStyle.VIVIMUSIC_1 -> stringResource(R.string.vivimusic_1)
                                LyricsAnimationStyle.METRO_LYRICS -> stringResource(R.string.lyrics_animation_metro)
                            }
                        )
                    },
                    onClick = { showLyricsAnimationStyleDialog = true }
                ),
                Material3SettingsItem(
                    icon = painterResource(R.drawable.lyrics),
                    title = { Text(stringResource(R.string.lyrics_bold)) },
                    searchKey = R.string.lyrics_bold,
                    description = { Text(stringResource(R.string.lyrics_bold_desc)) },
                    trailingContent = {
                        Switch(
                            checked = lyricsBold,
                            onCheckedChange = onLyricsBoldChange,
                            thumbContent = {
                                Icon(
                                    painter = painterResource(
                                        id = if (lyricsBold) R.drawable.check else R.drawable.close
                                    ),
                                    contentDescription = null,
                                    modifier = Modifier.size(SwitchDefaults.IconSize)
                                )
                            }
                        )
                    },
                    onClick = { onLyricsBoldChange(!lyricsBold) }
                ),
                Material3SettingsItem(
                    icon = painterResource(R.drawable.lyrics),
                    title = { Text(stringResource(R.string.lyrics_click_change)) },
                    searchKey = R.string.lyrics_click_change,
                    trailingContent = {
                        Switch(
                            checked = lyricsClick,
                            onCheckedChange = onLyricsClickChange,
                            thumbContent = {
                                Icon(
                                    painter = painterResource(
                                        id = if (lyricsClick) R.drawable.check else R.drawable.close
                                    ),
                                    contentDescription = null,
                                    modifier = Modifier.size(SwitchDefaults.IconSize)
                                )
                            }
                        )
                    },
                    onClick = { onLyricsClickChange(!lyricsClick) }
                ),
                Material3SettingsItem(
                    icon = painterResource(R.drawable.lyrics),
                    title = { Text(stringResource(R.string.lyrics_auto_scroll)) },
                    searchKey = R.string.lyrics_auto_scroll,
                    trailingContent = {
                        Switch(
                            checked = lyricsScroll,
                            onCheckedChange = onLyricsScrollChange,
                            thumbContent = {
                                Icon(
                                    painter = painterResource(
                                        id = if (lyricsScroll) R.drawable.check else R.drawable.close
                                    ),
                                    contentDescription = null,
                                    modifier = Modifier.size(SwitchDefaults.IconSize)
                                )
                            }
                        )
                    },
                    onClick = { onLyricsScrollChange(!lyricsScroll) }
                ),
                Material3SettingsItem(
                    icon = painterResource(R.drawable.swipe),
                    title = { Text(stringResource(R.string.lyrics_swipe_to_change_song)) },
                    searchKey = R.string.lyrics_swipe_to_change_song,
                    description = { Text(stringResource(R.string.lyrics_swipe_to_change_song_desc)) },
                    trailingContent = {
                        Switch(
                            checked = swipeLyrics,
                            onCheckedChange = onSwipeLyricsChange,
                            thumbContent = {
                                Icon(
                                    painter = painterResource(
                                        id = if (swipeLyrics) R.drawable.check else R.drawable.close
                                    ),
                                    contentDescription = null,
                                    modifier = Modifier.size(SwitchDefaults.IconSize)
                                )
                            }
                        )
                    },
                    onClick = { onSwipeLyricsChange(!swipeLyrics) }
                ),
                Material3SettingsItem(
                    icon = painterResource(R.drawable.play),
                    title = { Text(stringResource(R.string.lyrics_thumbnail_play_pause)) },
                    searchKey = R.string.lyrics_thumbnail_play_pause,
                    description = { Text(stringResource(R.string.lyrics_thumbnail_play_pause_desc)) },
                    trailingContent = {
                        Switch(
                            checked = enableLyricsThumbnailPlayPause,
                            onCheckedChange = onEnableLyricsThumbnailPlayPauseChange,
                            thumbContent = {
                                Icon(
                                    painter = painterResource(
                                        id = if (enableLyricsThumbnailPlayPause) R.drawable.check else R.drawable.close
                                    ),
                                    contentDescription = null,
                                    modifier = Modifier.size(SwitchDefaults.IconSize)
                                )
                            }
                        )
                    },
                    onClick = { onEnableLyricsThumbnailPlayPauseChange(!enableLyricsThumbnailPlayPause) }
                )
            )
        )

        Spacer(modifier = Modifier.height(27.dp))

        ExpressiveSettingGroup(
            title = stringResource(R.string.misc),
            items = listOf(
                Material3SettingsItem(
                    icon = painterResource(R.drawable.nav_bar),
                    title = { Text(stringResource(R.string.default_open_tab)) },
                    searchKey = R.string.default_open_tab,
                    description = {
                        Text(
                            when (defaultOpenTab) {
                                NavigationTab.HOME -> stringResource(R.string.home)
                                NavigationTab.SEARCH -> stringResource(R.string.search)
                                NavigationTab.LIBRARY -> stringResource(R.string.filter_library)
                            }
                        )
                    },
                    onClick = { showDefaultOpenTabDialog = true }
                ),

                Material3SettingsItem(
                    icon = painterResource(R.drawable.swipe),
                    title = { Text(stringResource(R.string.swipe_song_to_add)) },
                    searchKey = R.string.swipe_song_to_add,
                    trailingContent = {
                        Switch(
                            checked = swipeToSong,
                            onCheckedChange = onSwipeToSongChange,
                            thumbContent = {
                                Icon(
                                    painter = painterResource(
                                        id = if (swipeToSong) R.drawable.check else R.drawable.close
                                    ),
                                    contentDescription = null,
                                    modifier = Modifier.size(SwitchDefaults.IconSize)
                                )
                            }
                        )
                    },
                    onClick = { onSwipeToSongChange(!swipeToSong) }
                ),
                Material3SettingsItem(
                    icon = painterResource(R.drawable.swipe),
                    title = { Text(stringResource(R.string.swipe_song_to_remove)) },
                    searchKey = R.string.swipe_song_to_remove,
                    trailingContent = {
                        Switch(
                            checked = swipeToRemoveSong,
                            onCheckedChange = onSwipeToRemoveSongChange,
                            thumbContent = {
                                Icon(
                                    painter = painterResource(
                                        id = if (swipeToRemoveSong) R.drawable.check else R.drawable.close
                                    ),
                                    contentDescription = null,
                                    modifier = Modifier.size(SwitchDefaults.IconSize)
                                )
                            }
                        )
                    },
                    onClick = { onSwipeToRemoveSongChange(!swipeToRemoveSong) }
                ),
                Material3SettingsItem(
                    icon = painterResource(R.drawable.nav_bar),
                    title = { Text(stringResource(R.string.slim_navbar)) },
                    searchKey = R.string.slim_navbar,
                    trailingContent = {
                        Switch(
                            checked = slimNav,
                            onCheckedChange = onSlimNavChange,
                            thumbContent = {
                                Icon(
                                    painter = painterResource(
                                        id = if (slimNav) R.drawable.check else R.drawable.close
                                    ),
                                    contentDescription = null,
                                    modifier = Modifier.size(SwitchDefaults.IconSize)
                                )
                            }
                        )
                    },
                    onClick = { onSlimNavChange(!slimNav) }
                ),
                Material3SettingsItem(
                    icon = painterResource(R.drawable.nav_bar),
                    title = { Text(stringResource(R.string.floating_navbar)) },
                    searchKey = R.string.floating_navbar,
                    description = { Text(stringResource(R.string.floating_navbar_desc)) },
                    trailingContent = {
                        Switch(
                            checked = floatingNavBar,
                            onCheckedChange = onFloatingNavBarChange,
                            thumbContent = {
                                Icon(
                                    painter = painterResource(
                                        id = if (floatingNavBar) R.drawable.check else R.drawable.close
                                    ),
                                    contentDescription = null,
                                    modifier = Modifier.size(SwitchDefaults.IconSize)
                                )
                            }
                        )
                    },
                    onClick = { onFloatingNavBarChange(!floatingNavBar) }
                ),
                Material3SettingsItem(
                    icon = painterResource(R.drawable.blur_on),
                    title = { Text(stringResource(R.string.frosted_navbar)) },
                    searchKey = R.string.frosted_navbar,
                    description = { Text(stringResource(R.string.frosted_navbar_desc)) },
                    trailingContent = {
                        Switch(
                            checked = frostedNavBar,
                            onCheckedChange = onFrostedNavBarChange,
                            thumbContent = {
                                Icon(
                                    painter = painterResource(
                                        id = if (frostedNavBar) R.drawable.check else R.drawable.close
                                    ),
                                    contentDescription = null,
                                    modifier = Modifier.size(SwitchDefaults.IconSize)
                                )
                            }
                        )
                    },
                    onClick = { onFrostedNavBarChange(!frostedNavBar) }
                ),
                Material3SettingsItem(
                    icon = painterResource(R.drawable.group_outlined),
                    title = { Text(stringResource(R.string.listen_together_in_top_bar)) },
                    searchKey = R.string.listen_together_in_top_bar,
                    description = { Text(stringResource(R.string.listen_together_in_top_bar_desc)) },
                    trailingContent = {
                        Switch(
                            checked = listenTogetherInTopBar,
                            onCheckedChange = onListenTogetherInTopBarChange,
                            thumbContent = {
                                Icon(
                                    painter = painterResource(
                                        id = if (listenTogetherInTopBar) R.drawable.check else R.drawable.close
                                    ),
                                    contentDescription = null,
                                    modifier = Modifier.size(SwitchDefaults.IconSize)
                                )
                            }
                        )
                    },
                    onClick = { onListenTogetherInTopBarChange(!listenTogetherInTopBar) }
                ),
                Material3SettingsItem(
                    icon = painterResource(R.drawable.grid_view),
                    title = { Text(stringResource(R.string.grid_cell_size)) },
                    searchKey = R.string.grid_cell_size,
                    description = {
                        Text(
                            when (gridItemSize) {
                                GridItemSize.BIG -> stringResource(R.string.big)
                                GridItemSize.SMALL -> stringResource(R.string.small)
                            }
                        )
                    },
                    onClick = { showGridSizeDialog = true }
                ),
                Material3SettingsItem(
                    icon = painterResource(R.drawable.grid_view),
                    title = { Text(stringResource(R.string.display_density)) },
                    searchKey = R.string.display_density,
                    description = {
                        Text(stringResource(densityScaleLabelRes(DensityScale.fromValue(densityScale))))
                    },
                    onClick = { showDensityScaleDialog = true }
                ),
                Material3SettingsItem(
                    icon = painterResource(R.drawable.grid_view),
                    title = { Text(stringResource(R.string.enable_landscape_scaling)) },
                    searchKey = R.string.enable_landscape_scaling,
                    description = { Text(stringResource(R.string.enable_landscape_scaling_desc)) },
                    trailingContent = {
                        Switch(
                            checked = enableLandscapeScaling,
                            onCheckedChange = onEnableLandscapeScalingChange,
                            thumbContent = {
                                Icon(
                                    painter = painterResource(
                                        id = if (enableLandscapeScaling) R.drawable.check else R.drawable.close
                                    ),
                                    contentDescription = null,
                                    modifier = Modifier.size(SwitchDefaults.IconSize)
                                )
                            }
                        )
                    },
                    onClick = { onEnableLandscapeScalingChange(!enableLandscapeScaling) }
                )
            )
        )

        Spacer(modifier = Modifier.height(27.dp))

        ExpressiveSettingGroup(
            title = stringResource(R.string.auto_playlists),
            items = listOf(
                Material3SettingsItem(
                    icon = painterResource(R.drawable.favorite),
                    title = { Text(stringResource(R.string.show_liked_playlist)) },
                    searchKey = R.string.show_liked_playlist,
                    trailingContent = {
                        Switch(
                            checked = showLikedPlaylist,
                            onCheckedChange = onShowLikedPlaylistChange,
                            thumbContent = {
                                Icon(
                                    painter = painterResource(
                                        id = if (showLikedPlaylist) R.drawable.check else R.drawable.close
                                    ),
                                    contentDescription = null,
                                    modifier = Modifier.size(SwitchDefaults.IconSize)
                                )
                            }
                        )
                    },
                    onClick = { onShowLikedPlaylistChange(!showLikedPlaylist) }
                ),
                Material3SettingsItem(
                    icon = painterResource(R.drawable.offline),
                    title = { Text(stringResource(R.string.show_downloaded_playlist)) },
                    searchKey = R.string.show_downloaded_playlist,
                    trailingContent = {
                        Switch(
                            checked = showDownloadedPlaylist,
                            onCheckedChange = onShowDownloadedPlaylistChange,
                            thumbContent = {
                                Icon(
                                    painter = painterResource(
                                        id = if (showDownloadedPlaylist) R.drawable.check else R.drawable.close
                                    ),
                                    contentDescription = null,
                                    modifier = Modifier.size(SwitchDefaults.IconSize)
                                )
                            }
                        )
                    },
                    onClick = { onShowDownloadedPlaylistChange(!showDownloadedPlaylist) }
                ),
                Material3SettingsItem(
                    icon = painterResource(R.drawable.trending_up),
                    title = { Text(stringResource(R.string.show_top_playlist)) },
                    searchKey = R.string.show_top_playlist,
                    trailingContent = {
                        Switch(
                            checked = showTopPlaylist,
                            onCheckedChange = onShowTopPlaylistChange,
                            thumbContent = {
                                Icon(
                                    painter = painterResource(
                                        id = if (showTopPlaylist) R.drawable.check else R.drawable.close
                                    ),
                                    contentDescription = null,
                                    modifier = Modifier.size(SwitchDefaults.IconSize)
                                )
                            }
                        )
                    },
                    onClick = { onShowTopPlaylistChange(!showTopPlaylist) }
                ),
                Material3SettingsItem(
                    icon = painterResource(R.drawable.cached),
                    title = { Text(stringResource(R.string.show_cached_playlist)) },
                    searchKey = R.string.show_cached_playlist,
                    trailingContent = {
                        Switch(
                            checked = showCachedPlaylist,
                            onCheckedChange = onShowCachedPlaylistChange,
                            thumbContent = {
                                Icon(
                                    painter = painterResource(
                                        id = if (showCachedPlaylist) R.drawable.check else R.drawable.close
                                    ),
                                    contentDescription = null,
                                    modifier = Modifier.size(SwitchDefaults.IconSize)
                                )
                            }
                        )
                    },
                    onClick = { onShowCachedPlaylistChange(!showCachedPlaylist) }
                )
            )
        )
        Spacer(modifier = Modifier.height(16.dp))
    }

    TopAppBar(
        title = { Text(stringResource(R.string.appearance)) },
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

enum class DarkMode {
    ON,
    OFF,
    AUTO,
}

enum class NavigationTab {
    HOME,
    SEARCH,
    LIBRARY,
}

enum class LyricsPosition {
    LEFT,
    CENTER,
    RIGHT,
}

enum class PlayerTextAlignment {
    SIDED,
    CENTER,
}


enum class PlayerDesignOption {
    CLASSIC,
    NEW
}

enum class MiniPlayerDesignOption {
    CLASSIC,
    NEW,
    APPLE
}

private fun densityScaleLabelRes(scale: DensityScale): Int =
    when (scale) {
        DensityScale.EXTRA_LARGE -> R.string.density_extra_large
        DensityScale.LARGE -> R.string.density_large
        DensityScale.SLIGHTLY_LARGE -> R.string.density_slightly_large
        DensityScale.NATIVE -> R.string.density_native
        DensityScale.SLIGHTLY_COMPACT -> R.string.density_slightly_compact
        DensityScale.COMPACT -> R.string.density_compact
        DensityScale.VERY_COMPACT -> R.string.density_very_compact
        DensityScale.ULTRA_COMPACT -> R.string.density_ultra_compact
    }
