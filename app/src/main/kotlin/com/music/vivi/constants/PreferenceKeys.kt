/**
 * vivimusic Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.music.vivi.constants

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import java.time.LocalDateTime
import java.time.ZoneOffset
import kotlin.math.cos
import kotlin.math.sin

import com.music.innertube.models.IpVersion
import com.music.vivi.R

val SetupWizardCompletedKey = booleanPreferencesKey("setup_wizard_completed")
val EnableDynamicIconKey = booleanPreferencesKey("enableDynamicIcon")
val AppIconKey = stringPreferencesKey("app_icon")

enum class AppIcon(
    val aliasName: String,
    @DrawableRes val previewRes: Int,
    @StringRes val labelRes: Int
) {
    DEFAULT("com.music.vivi.MainActivityDefault", R.drawable.icon, R.string.app_icon_default),
    IOS("com.music.vivi.MainActivityIos", R.drawable.appicon_ios, R.string.app_icon_ios),
    XMAS("com.music.vivi.MainActivityXmas", R.drawable.appicon_xmas, R.string.app_icon_xmas),
    XMAS_COLOUR("com.music.vivi.MainActivityXmasColour", R.drawable.appicon_xmascolour, R.string.app_icon_xmas_colour);
}
val EnableHighRefreshRateKey = booleanPreferencesKey("enableHighRefreshRate")
val GitHubAccessTokenKey = stringPreferencesKey("gitHubAccessToken")
val DynamicThemeKey = booleanPreferencesKey("dynamicTheme")
val SelectedThemeColorKey = intPreferencesKey("selectedThemeColor")
val DarkModeKey = stringPreferencesKey("darkMode")
val PureBlackKey = booleanPreferencesKey("pureBlack")
val PureBlackMiniPlayerKey = booleanPreferencesKey("pureBlackMiniPlayer")
val MiniPlayerOutlineKey = booleanPreferencesKey("miniPlayerOutline")
val SelectedFontKey = stringPreferencesKey("selected_font")
val CustomFontPathKey = stringPreferencesKey("custom_font_path")
val CustomFontLightPathKey = stringPreferencesKey("custom_font_light_path")
val CustomFontMediumPathKey = stringPreferencesKey("custom_font_medium_path")
val CustomFontSemiBoldPathKey = stringPreferencesKey("custom_font_semibold_path")
val CustomFontBoldPathKey = stringPreferencesKey("custom_font_bold_path")
val CustomFontExtraBoldPathKey = stringPreferencesKey("custom_font_extrabold_path")

enum class AppFont(val value: String) {
    POPPINS("poppins"),
    SYSTEM("system"),
    OUTFIT("outfit"),
    PLUS_JAKARTA_SANS("plus_jakarta_sans"),
    CUSTOM("custom");

    companion object {
        fun fromValue(value: String): AppFont = entries.find { it.value == value } ?: POPPINS
    }
}

val DensityScaleKey = floatPreferencesKey("density_scale_factor")
val CustomDensityScaleKey = floatPreferencesKey("custom_density_scale_value")
val EnableLandscapeScalingKey = booleanPreferencesKey("enableLandscapeScaling")

enum class DensityScale(val value: Float) {
    EXTRA_LARGE(1.50f),
    LARGE(1.25f),
    SLIGHTLY_LARGE(1.15f),
    NATIVE(1.0f),
    SLIGHTLY_COMPACT(0.85f),
    COMPACT(0.75f),
    VERY_COMPACT(0.65f),
    ULTRA_COMPACT(0.55f);

    companion object {
        fun fromValue(value: Float): DensityScale = entries.find { it.value == value } ?: NATIVE
    }
}

val DefaultOpenTabKey = stringPreferencesKey("defaultOpenTab")
val SlimNavBarKey = booleanPreferencesKey("slimNavBar")
val FloatingNavBarKey = booleanPreferencesKey("floatingNavBar")
val FrostedBarsKey = booleanPreferencesKey("frostedBars")
val FrostedMiniPlayerKey = booleanPreferencesKey("frostedMiniPlayer")
val GridItemsSizeKey = stringPreferencesKey("gridItemSize")
val SliderStyleKey = stringPreferencesKey("sliderStyle")
val SquigglySliderKey = booleanPreferencesKey("squigglySlider")
val SwipeToSongKey = booleanPreferencesKey("SwipeToSong")
val SwipeToRemoveSongKey = booleanPreferencesKey("SwipeToRemoveSong")
val UseNewPlayerDesignKey= booleanPreferencesKey("useNewPlayerDesign")
val UseExpressiveAlbumDesignKey = booleanPreferencesKey("useExpressiveAlbumDesign")
val ExpressiveSongAlbumImageKey = booleanPreferencesKey("expressiveSongAlbumImage")
val UseNewMiniPlayerDesignKey = booleanPreferencesKey("useNewMiniPlayerDesign")
val UseAppleMiniPlayerKey = booleanPreferencesKey("useAppleMiniPlayer")
val HidePlayerThumbnailKey = booleanPreferencesKey("hidePlayerThumbnail")
val HidePlayerStatusBarKey = booleanPreferencesKey("hidePlayerStatusBar")
val ShowPlayerThumbnailShadowKey = booleanPreferencesKey("showPlayerThumbnailShadow")
val PlayerThumbnailShadowElevationKey = floatPreferencesKey("playerThumbnailShadowElevation")
val ThumbnailCornerRadiusKey = floatPreferencesKey("thumbnailCornerRadius")
val CropAlbumArtKey = booleanPreferencesKey("cropAlbumArt")
val SeekExtraSeconds = booleanPreferencesKey("seekExtraSeconds")
val PauseOnMute = booleanPreferencesKey("pauseOnMute")
val ResumeOnBluetoothConnectKey = booleanPreferencesKey("resumeOnBluetoothConnect")
val KeepScreenOn = booleanPreferencesKey("keepScreenOn")
val DeveloperModeKey = booleanPreferencesKey("developerMode")
val EnableSettingsPopupKey = booleanPreferencesKey("enableSettingsPopup")
val HasStarredRepoKey = booleanPreferencesKey("hasStarredRepo")
val LastSeenStarPromptVersionKey = stringPreferencesKey("lastSeenStarPromptVersion")
val SuggestionCountryKey = stringPreferencesKey("suggestionCountry")

enum class SliderStyle {
    DEFAULT,
    WAVY,
    SLIM,
    THIN
}

const val SYSTEM_DEFAULT = "SYSTEM_DEFAULT"
val AppLanguageKey = stringPreferencesKey("appLanguage")
val ContentLanguageKey = stringPreferencesKey("contentLanguage")
val ContentCountryKey = stringPreferencesKey("contentCountry")
val EnableKugouKey = booleanPreferencesKey("enableKugou")
val EnableYouTubeLyricsKey = booleanPreferencesKey("enableYouTubeLyrics")
val EnableLrcLibKey = booleanPreferencesKey("enableLrclib")
val EnableLrcRedKey = booleanPreferencesKey("enableLrcRed")
val EnableLrcCxKey = booleanPreferencesKey("enableLrcCx")
val EnableBetterLyricsKey = booleanPreferencesKey("enableBetterLyrics")
val EnableBetterLyricsPortatoKey = booleanPreferencesKey("enableBetterLyricsPortato")
val EnableGeniusLyricsKey = booleanPreferencesKey("enableGeniusLyrics")
val EnableSpotifyLyricsKey = booleanPreferencesKey("enableSpotifyLyrics")

val EnableYouLyPlusKey = booleanPreferencesKey("enableYouLyPlus")
val EnablePaxsenixKey = booleanPreferencesKey("enablePaxsenix")
val EnableUnisonKey = booleanPreferencesKey("enableUnison")
val EnableBiniLyricsKey = booleanPreferencesKey("enableBiniLyrics")
val EnableLyricsifyKey = booleanPreferencesKey("enableLyricsify")
val LyricsifySessionKey = stringPreferencesKey("lyricsifySession")
val HideExplicitKey = booleanPreferencesKey("hideExplicit")
val HideVideoSongsKey = booleanPreferencesKey("hideVideoSongs")
val HideYoutubeShortsKey = booleanPreferencesKey("hideYoutubeShorts")
val ShowArtistDescriptionKey = booleanPreferencesKey("showArtistDescription")
val ShowArtistSubscriberCountKey = booleanPreferencesKey("showArtistSubscriberCount")
val ShowMonthlyListenersKey = booleanPreferencesKey("showMonthlyListeners")
val ShowArtistBackgroundVideoKey = booleanPreferencesKey("showArtistBackgroundVideo")
val ProxyEnabledKey = booleanPreferencesKey("proxyEnabled")
val ProxyUrlKey = stringPreferencesKey("proxyUrl")
val ProxyTypeKey = stringPreferencesKey("proxyType")
val ProxyUsernameKey = stringPreferencesKey("proxyUsername")
val ProxyPasswordKey = stringPreferencesKey("proxyPassword")
val YtmSyncKey = booleanPreferencesKey("ytmSync")
val SelectedYtmPlaylistsKey = stringPreferencesKey("selectedYtmPlaylists")

val AudioQualityKey = stringPreferencesKey("audioQuality")
val IpVersionKey = stringPreferencesKey("ipVersion")

enum class AudioQuality {
    AUTO,
    HIGH,
    LOW,
}

val AudioOffload = booleanPreferencesKey("enableOffload")
val AudioTrackPlaybackParamsKey = booleanPreferencesKey("audioTrackPlaybackParams")
val PlaybackTempoKey = floatPreferencesKey("playback_tempo")
val PlaybackPitchKey = intPreferencesKey("playback_pitch")

// JioSaavn streaming
val EnableSaavnStreamingKey = booleanPreferencesKey("enableSaavnStreaming")
val SaavnAudioQualityKey    = stringPreferencesKey("saavnAudioQuality")

// SponsorBlock settings
val EnableSponsorBlockKey = booleanPreferencesKey("enableSponsorBlock")
val SponsorBlockServerUrlKey = stringPreferencesKey("sponsorBlockServerUrl")
val SponsorBlockSkipNonMusicKey = booleanPreferencesKey("sponsorBlockSkipNonMusic")
val SponsorBlockSkipSponsorKey = booleanPreferencesKey("sponsorBlockSkipSponsor")
val SponsorBlockSkipSelfPromoKey = booleanPreferencesKey("sponsorBlockSkipSelfPromo")
val SponsorBlockSkipInteractionKey = booleanPreferencesKey("sponsorBlockSkipInteraction")
val SponsorBlockSkipIntroOutroKey = booleanPreferencesKey("sponsorBlockSkipIntroOutro")
val SponsorBlockSkipPreviewFillerKey = booleanPreferencesKey("sponsorBlockSkipPreviewFiller")
val SponsorBlockShowToastKey = booleanPreferencesKey("sponsorBlockShowToast")

// Cipher Deobfuscation settings
val EnableAutoCipherFetchKey = booleanPreferencesKey("enableAutoCipherFetch")
val CipherLastUpdatedKey = longPreferencesKey("cipher_last_updated")
val CipherManualUpdate1Key = longPreferencesKey("cipher_manual_update_1")
val CipherManualUpdate2Key = longPreferencesKey("cipher_manual_update_2")
val CipherManualUpdate3Key = longPreferencesKey("cipher_manual_update_3")

val EnableNotificationsKey = booleanPreferencesKey("enableNotifications")


val AutoBackupEnabledKey = booleanPreferencesKey("autoBackupEnabled")
val AutoBackupWeeklyKey = booleanPreferencesKey("autoBackupWeekly")
val AutoBackupBeforeUpdateKey = booleanPreferencesKey("autoBackupBeforeUpdate")

enum class VideoQuality(val maxHeight: Int, val label: String) {
    AUTO(720, "Auto"),
    Q_1080P(1080, "1080p"),
    Q_720P(720, "720p"),
    Q_480P(480, "480p"),
    Q_360P(360, "360p"),
    Q_240P(240, "240p"),
    Q_144P(144, "144p"),
}

enum class SaavnAudioQuality {
    QUALITY_320,
    QUALITY_160,
    QUALITY_96;

    fun toApiValue() = when (this) {
        QUALITY_320 -> "320kbps"
        QUALITY_160 -> "160kbps"
        QUALITY_96  -> "96kbps"
    }

    fun toLabel() = when (this) {
        QUALITY_320 -> "High (320 kbps)"
        QUALITY_160 -> "Medium (160 kbps)"
        QUALITY_96  -> "Low (96 kbps)"
    }
}

val PersistentQueueKey = booleanPreferencesKey("persistentQueue")
val PersistentShuffleAcrossQueuesKey = booleanPreferencesKey("persistentShuffleAcrossQueues")
val RememberShuffleAndRepeatKey = booleanPreferencesKey("rememberShuffleAndRepeat")
val ShuffleModeKey = booleanPreferencesKey("shuffleMode")
val SkipSilenceKey = booleanPreferencesKey("skipSilence")
val SkipSilenceInstantKey = booleanPreferencesKey("skipSilenceInstant")
val AudioNormalizationKey = booleanPreferencesKey("audioNormalization")
val AdaptiveNetworkStreamingKey = booleanPreferencesKey("adaptiveNetworkStreaming")
val AutoLoadMoreKey = booleanPreferencesKey("autoLoadMore")
val DisableLoadMoreWhenRepeatAllKey = booleanPreferencesKey("disableLoadMoreWhenRepeatAll")
val AutoDownloadOnLikeKey = booleanPreferencesKey("autoDownloadOnLike")
val SimilarContent = booleanPreferencesKey("similarContent")
val AutoSkipNextOnErrorKey = booleanPreferencesKey("autoSkipNextOnError")
val StopMusicOnTaskClearKey = booleanPreferencesKey("stopMusicOnTaskClear")
val ShufflePlaylistFirstKey = booleanPreferencesKey("shufflePlaylistFirst")
val PreventDuplicateTracksInQueueKey = booleanPreferencesKey("preventDuplicateTracksInQueue")
val CrossfadeEnabledKey = booleanPreferencesKey("crossfadeEnabled")
val CrossfadeDurationKey = floatPreferencesKey("crossfadeDuration")
val CrossfadeGaplessKey = booleanPreferencesKey("crossfadeGapless")
val CrossfadeManualSkipKey = booleanPreferencesKey("crossfadeManualSkip")
val CrossfadeCurveKey = stringPreferencesKey("crossfadeCurve")

/**
 * Shape of the volume ramp used while crossfading between two tracks.
 * [fadeOut] drives the outgoing (currently playing) track and [fadeIn] drives the
 * incoming (next) track, both as a function of normalized progress `t` in `[0, 1]`.
 */
enum class CrossfadeCurve {
    EQUAL_POWER,
    EASE_OUT_QUAD,
    EASE_OUT_CUBIC,
    SMOOTHSTEP;

    private fun phaseFor(t: Float): Double {
        val u = t.coerceIn(0f, 1f)
        val warped = when (this) {
            EQUAL_POWER -> u
            EASE_OUT_QUAD -> 1f - (1f - u) * (1f - u)
            EASE_OUT_CUBIC -> {
                val inv = 1f - u
                1f - inv * inv * inv
            }
            SMOOTHSTEP -> u * u * (3f - 2f * u)
        }
        return warped.toDouble() * (Math.PI / 2.0)
    }

    fun fadeOut(t: Float): Float =
        cos(phaseFor(t)).toFloat().coerceIn(0f, 1f)

    fun fadeIn(t: Float): Float =
        sin(phaseFor(t)).toFloat().coerceIn(0f, 1f)
}

val MaxImageCacheSizeKey = intPreferencesKey("maxImageCacheSize")
val MaxSongCacheSizeKey = intPreferencesKey("maxSongCacheSize")
val MaxSpotifyCanvasCacheSizeKey = intPreferencesKey("maxSpotifyCanvasCacheSize")
val MaxMotionArtworkCacheSizeKey = intPreferencesKey("maxMotionArtworkCacheSize")
val MaxMusicVideoCacheSizeKey = intPreferencesKey("maxMusicVideoCacheSize")

val AlwaysShowSkipNextKey = booleanPreferencesKey("alwaysShowSkipNext")
val DisableScreenTimeoutKey = booleanPreferencesKey("disableScreenTimeout")

val PauseListenHistoryKey = booleanPreferencesKey("pauseListenHistory")
val PauseSearchHistoryKey = booleanPreferencesKey("pauseSearchHistory")
val DisableScreenshotKey = booleanPreferencesKey("disableScreenshot")

val DiscordTokenKey = stringPreferencesKey("discordToken")
val DiscordInfoDismissedKey = booleanPreferencesKey("discordInfoDismissed")
val DiscordUsernameKey = stringPreferencesKey("discordUsername")
val DiscordNameKey = stringPreferencesKey("discordName")
val EnableDiscordRPCKey = booleanPreferencesKey("discordRPCEnable")
val DiscordUseDetailsKey = booleanPreferencesKey("discordUseDetails")
val DiscordAvatarKey = stringPreferencesKey("discordAvatar")
val DiscordStatusKey = stringPreferencesKey("discordStatus")
val DiscordButton1TextKey = stringPreferencesKey("discordButton1Text")
val DiscordButton1VisibleKey = booleanPreferencesKey("discordButton1Visible")
val DiscordButton2TextKey = stringPreferencesKey("discordButton2Text")
val DiscordButton2VisibleKey = booleanPreferencesKey("discordButton2Visible")
val DiscordActivityTypeKey = stringPreferencesKey("discordActivityType")
val DiscordActivityNameKey = stringPreferencesKey("discordActivityName")
val DiscordAdvancedModeKey = booleanPreferencesKey("discordAdvancedMode")

// Google Cast
val EnableGoogleCastKey = booleanPreferencesKey("enableGoogleCast")

// Listen Together
val ListenTogetherServerUrlKey = stringPreferencesKey("listenTogetherServerUrl")
val ListenTogetherUsernameKey = stringPreferencesKey("listenTogetherUsername")
val ListenTogetherAvatarIndexKey = intPreferencesKey("listenTogetherAvatarIndex")
val EnableListenTogetherKey = booleanPreferencesKey("enableListenTogether")
val ListenTogetherAutoApprovalKey = booleanPreferencesKey("listenTogetherAutoApproval")
val ListenTogetherSyncVolumeKey = booleanPreferencesKey("listenTogetherSyncVolume")
val ListenTogetherSmartResyncKey = booleanPreferencesKey("listenTogetherSmartResync")
val ListenTogetherBlockedUsersKey = stringPreferencesKey("listenTogetherBlockedUsers")
val ListenTogetherInTopBarKey = booleanPreferencesKey("listenTogetherInTopBar")
// Session persistence for reconnection
val ListenTogetherSessionTokenKey = stringPreferencesKey("listenTogetherSessionToken")
val ListenTogetherRoomCodeKey = stringPreferencesKey("listenTogetherRoomCode")
val ListenTogetherUserIdKey = stringPreferencesKey("listenTogetherUserId")
val ListenTogetherIsHostKey = booleanPreferencesKey("listenTogetherIsHost")
val ListenTogetherSessionTimestampKey = longPreferencesKey("listenTogetherSessionTimestamp")

val LastFMSessionKey = stringPreferencesKey("lastfmSession")
val LastFMUsernameKey = stringPreferencesKey("lastfmUsername")
val LastFMAvatarUrlKey = stringPreferencesKey("lastfmAvatarUrl")
val LastFMScrobbleCountKey = stringPreferencesKey("lastfmScrobbleCount")
val SpotifySessionKey = stringPreferencesKey("spotifySession")
val EnableLastFMScrobblingKey = booleanPreferencesKey("lastfmScrobblingEnable")
val LastFMUseNowPlaying = booleanPreferencesKey("lastfmUseNowPlaying")

val LastFMUseSendLikes = booleanPreferencesKey("lastfmUseSendLikes")

val ScrobbleDelayPercentKey = floatPreferencesKey("scrobbleDelayPercent")
val ScrobbleMinSongDurationKey = intPreferencesKey("scrobbleMinSongDuration")
val ScrobbleDelaySecondsKey = intPreferencesKey("scrobbleDelaySeconds")

val EnableListenBrainzScrobblingKey = booleanPreferencesKey("listenbrainzScrobblingEnable")
val ListenBrainzTokenKey = stringPreferencesKey("listenbrainzToken")
val ListenBrainzUsernameKey = stringPreferencesKey("listenbrainzUsername")
val ListenBrainzApiUrlKey = stringPreferencesKey("listenbrainzApiUrl")
val ListenBrainzUseNowPlayingKey = booleanPreferencesKey("listenbrainzUseNowPlaying")
val ListenBrainzUseSendLikesKey = booleanPreferencesKey("listenbrainzUseSendLikes")

val ChipSortTypeKey = stringPreferencesKey("chipSortType")
val SongSortTypeKey = stringPreferencesKey("songSortType")
val SongSortDescendingKey = booleanPreferencesKey("songSortDescending")
val PlaylistSongSortTypeKey = stringPreferencesKey("playlistSongSortType")
val PlaylistSongSortDescendingKey = booleanPreferencesKey("playlistSongSortDescending")
val AutoPlaylistSongSortTypeKey = stringPreferencesKey("autoPlaylistSongSortType")
val AutoPlaylistSongSortDescendingKey = booleanPreferencesKey("autoPlaylistSongSortDescending")
val ArtistSortTypeKey = stringPreferencesKey("artistSortType")
val ArtistSortDescendingKey = booleanPreferencesKey("artistSortDescending")
val AlbumSortTypeKey = stringPreferencesKey("albumSortType")
val AlbumSortDescendingKey = booleanPreferencesKey("albumSortDescending")
val PlaylistSortTypeKey = stringPreferencesKey("playlistSortType")
val PlaylistSortDescendingKey = booleanPreferencesKey("playlistSortDescending")
val AddToPlaylistSortTypeKey = stringPreferencesKey("addToPlaylistSortType")
val AddToPlaylistSortDescendingKey = booleanPreferencesKey("addToPlaylistSortDescending")
val ArtistSongSortTypeKey = stringPreferencesKey("artistSongSortType")
val ArtistSongSortDescendingKey = booleanPreferencesKey("artistSongSortDescending")
val MixSortTypeKey = stringPreferencesKey("mixSortType")
val MixSortDescendingKey = booleanPreferencesKey("mixSortDescending")

val SongFilterKey = stringPreferencesKey("songFilter")
val ArtistFilterKey = stringPreferencesKey("artistFilter")
val AlbumFilterKey = stringPreferencesKey("albumFilter")

val LastLikeSongSyncKey = longPreferencesKey("last_like_song_sync")
val LastLibSongSyncKey = longPreferencesKey("last_library_song_sync")
val LastAlbumSyncKey = longPreferencesKey("last_album_sync")
val LastArtistSyncKey = longPreferencesKey("last_artist_sync")
val LastPlaylistSyncKey = longPreferencesKey("last_playlist_sync")
val LastFullSyncKey = longPreferencesKey("last_full_sync")

// Sync cooldown in seconds (30 minutes)
const val SYNC_COOLDOWN = 30 * 60L

val SearchListenHistoryKey = stringPreferencesKey("searchListenHistory")
val AlbumGridViewKey = booleanPreferencesKey("albumGridView")
val ArtistGridViewKey = booleanPreferencesKey("artistGridView")
val PlaylistGridViewKey = booleanPreferencesKey("playlistGridView")
val PinnedLibraryItemsKey = stringSetPreferencesKey("pinnedLibraryItems")

val PlaylistEditLockKey = booleanPreferencesKey("playlistEditLock")
val QuickPicksKey = stringPreferencesKey("discover")
val PreferredLyricsProviderKey = stringPreferencesKey("lyricsProvider")
val LyricsProviderOrderKey = stringPreferencesKey("lyricsProviderOrder")
val QueueEditLockKey = booleanPreferencesKey("queueEditLock")
val ShowWrappedCardKey = booleanPreferencesKey("show_wrapped_card")
val WrappedSeenKey = intPreferencesKey("wrapped_seen_year")
val RandomizeHomeOrderKey = booleanPreferencesKey("randomizeHomeOrder")
val AlbumCanvasEnabledKey = booleanPreferencesKey("albumCanvasEnabled")

val ShowLikedPlaylistKey = booleanPreferencesKey("show_liked_playlist")
val ShowDownloadedPlaylistKey = booleanPreferencesKey("show_downloaded_playlist")
val ShowTopPlaylistKey = booleanPreferencesKey("show_top_playlist")
val ShowCachedPlaylistKey = booleanPreferencesKey("show_cached_playlist")
val ShowAudioQualityBadgeKey = booleanPreferencesKey("show_audio_quality_badge")
val ShowCommentButtonKey = booleanPreferencesKey("show_comment_button")
val LibraryMixIsGridViewKey = booleanPreferencesKey("library_mix_is_grid_view")
enum class SongFilter {
    LIBRARY,
    LIKED,
    DOWNLOADED,
}

enum class ArtistFilter {
    LIBRARY,
    LIKED
}

val ArtistSourceFilterKey = stringPreferencesKey("artistSourceFilter")

enum class ArtistSourceFilter {
    ALL,
    LOCAL,
    YOUTUBE
}

enum class AlbumFilter {
    ALL,
    LIBRARY,
    LIKED
}

enum class SongSortType {
    CREATE_DATE,
    NAME,
    ARTIST,
    PLAY_TIME,
}

enum class PlaylistSongSortType {
    CUSTOM,
    CREATE_DATE,
    NAME,
    ARTIST,
    PLAY_TIME,
}

enum class AutoPlaylistSongSortType {
    CREATE_DATE,
    NAME,
    ARTIST,
    PLAY_TIME,
}

enum class ArtistSortType {
    CREATE_DATE,
    NAME,
    SONG_COUNT,
    PLAY_TIME,
}

enum class ArtistSongSortType {
    CREATE_DATE,
    NAME,
    PLAY_TIME,
}

enum class AlbumSortType {
    CREATE_DATE,
    NAME,
    ARTIST,
    YEAR,
    SONG_COUNT,
    LENGTH,
    PLAY_TIME,
}

enum class PlaylistSortType {
    CREATE_DATE,
    NAME,
    SONG_COUNT,
    LAST_UPDATED,
}

enum class MixSortType {
    CREATE_DATE,
    NAME,
    LAST_UPDATED,
}

enum class GridItemSize {
    BIG,
    SMALL,
}

enum class MyTopFilter {
    ALL_TIME,
    DAY,
    WEEK,
    MONTH,
    YEAR,
    ;

    fun toTimeMillis(): Long =
        when (this) {
            DAY ->
                LocalDateTime
                    .now()
                    .minusDays(1)
                    .toInstant(ZoneOffset.UTC)
                    .toEpochMilli()

            WEEK ->
                LocalDateTime
                    .now()
                    .minusWeeks(1)
                    .toInstant(ZoneOffset.UTC)
                    .toEpochMilli()

            MONTH ->
                LocalDateTime
                    .now()
                    .minusMonths(1)
                    .toInstant(ZoneOffset.UTC)
                    .toEpochMilli()

            YEAR ->
                LocalDateTime
                    .now()
                    .minusMonths(12)
                    .toInstant(ZoneOffset.UTC)
                    .toEpochMilli()

            ALL_TIME -> 0
        }
}

enum class QuickPicks {
    QUICK_PICKS,
    LAST_LISTEN,
}

enum class PreferredLyricsProvider {
    LRCLIB,
    KUGOU,
    BETTER_LYRICS,
    YOULYPLUS,
    PAXSENIX,
    UNISON,
    SPOTIFY,
    BINI_LYRICS,
    LYRICSIFY,
    LRC_RED,
    YOUTUBE_SUBTITLE,
    YOUTUBE_MUSIC
}

enum class PlayerButtonsStyle {
    DEFAULT,
    PRIMARY,
    TERTIARY
}

enum class PlayerBackgroundStyle {
    DEFAULT,
    GRADIENT,
    BLUR,
    GLOW_ANIMATED,
    APPLE_MUSIC,
    LIVE_MESH,
}

val TopSize = stringPreferencesKey("topSize")
val HistoryDuration = floatPreferencesKey("historyDuration")

val PlayerButtonsStyleKey = stringPreferencesKey("player_buttons_style")
val PlayerBackgroundStyleKey = stringPreferencesKey("playerBackgroundStyle")
val AppleMusicFitImageKey = booleanPreferencesKey("appleMusicFitImage")
val HideOldPlayerVolumeSliderKey = booleanPreferencesKey("hideOldPlayerVolumeSlider")
val VideoModeKey = booleanPreferencesKey("videoMode")
val EnableVideoStreamingKey = booleanPreferencesKey("enableVideoStreaming")
val VideoQualityKey = stringPreferencesKey("videoQuality")
val MiniPlayerBackgroundStyleKey = stringPreferencesKey("miniPlayerBackgroundStyle")
val ShowLyricsKey = booleanPreferencesKey("showLyrics")
val SwipeLyricsKey = booleanPreferencesKey("swipeLyrics")
val EnableLyricsThumbnailPlayPauseKey = booleanPreferencesKey("enableLyricsThumbnailPlayPause")
val LyricsTextPositionKey = stringPreferencesKey("lyricsTextPosition")
val LyricsClickKey = booleanPreferencesKey("lyricsClick")
val LyricsScrollKey = booleanPreferencesKey("lyricsScrollKey")
val LyricsScrollHideControlsKey = booleanPreferencesKey("lyricsScrollHideControls")
val LyricsRomanizeJapaneseKey = booleanPreferencesKey("lyricsRomanizeJapanese")
val LyricsRomanizeKoreanKey = booleanPreferencesKey("lyricsRomanizeKorean")
val LyricsRomanizeChineseKey = booleanPreferencesKey("lyricsRomanizeChinese")
val LyricsRomanizeRussianKey = booleanPreferencesKey("lyricsRomanizeRussian")
val LyricsRomanizeUkrainianKey = booleanPreferencesKey("lyricsRomanizeUkrainian")
val LyricsRomanizeSerbianKey = booleanPreferencesKey("lyricsRomanizeSerbian")
val LyricsRomanizeBulgarianKey = booleanPreferencesKey("lyricsRomanizeBulgarian")
val LyricsRomanizeBelarusianKey = booleanPreferencesKey("lyricsRomanizeBelarusian")
val LyricsRomanizeKyrgyzKey = booleanPreferencesKey("lyricsRomanizeKyrgyz")
val LyricsRomanizeMacedonianKey = booleanPreferencesKey("lyricsRomanizeMacedonian")
val LyricsRomanizeHindiKey = booleanPreferencesKey("lyricsRomanizeHindi")
val LyricsRomanizePunjabiKey = booleanPreferencesKey("lyricsRomanizePunjabi")
val LyricsRomanizeMalayalamKey = booleanPreferencesKey("lyricsRomanizeMalayalam")
val LyricsRomanizeArabicKey = booleanPreferencesKey("lyricsRomanizeArabic")
val LyricsRomanizeUrduKey = booleanPreferencesKey("lyricsRomanizeUrdu")
val LyricsRomanizeAllKey = booleanPreferencesKey("lyricsRomanizeAll")
val LyricsRomanizeAsMainKey = booleanPreferencesKey("lyricsRomanizeAsMain")
val LyricsRomanizeCyrillicByLineKey = booleanPreferencesKey("lyricsRomanizeCyrillicByLine")
val LyricsRomanizeKey = booleanPreferencesKey("lyricsRomanize")
val TranslateLyricsKey = booleanPreferencesKey("translateLyrics")
val AutoTranslateLyricsKey = booleanPreferencesKey("autoTranslateLyrics")
val LyricsPrioritizeSyncAccuracyKey = booleanPreferencesKey("lyricsPrioritizeSyncAccuracy")
val OpenRouterApiKey = stringPreferencesKey("openRouterApiKey")
val AiProviderKey = stringPreferencesKey("aiProvider")
val OpenRouterBaseUrlKey = stringPreferencesKey("openRouterBaseUrl")
val OpenRouterModelKey = stringPreferencesKey("openRouterModel")
val TranslateModeKey = stringPreferencesKey("translateMode")
val TranslateLanguageKey = stringPreferencesKey("translateLanguage")
val DeeplApiKey = stringPreferencesKey("deeplApiKey")
val DeeplFormalityKey = stringPreferencesKey("deeplFormality")

val LyricsAnimationStyleKey = stringPreferencesKey("lyricsAnimationStyle")
enum class LyricsAnimationStyle {
    NONE,
    VIVIMUSIC_1,
    METRO_LYRICS,
}

val PlayerVolumeKey = floatPreferencesKey("playerVolume")
val RepeatModeKey = intPreferencesKey("repeatMode")

val SearchSourceKey = stringPreferencesKey("searchSource")
val SwipeThumbnailKey = booleanPreferencesKey("swipeThumbnail")
val RotatingThumbnailKey = booleanPreferencesKey("rotatingThumbnail")
val CanvasThumbnailAnimationKey = booleanPreferencesKey("canvasThumbnailAnimation")
val MotionartworkSourceKey = stringPreferencesKey("canvasSource")
val CanvasLoadOnlyWifiKey = booleanPreferencesKey("canvasLoadOnlyWifi")
val SpotifyCanvasEnabledKey = booleanPreferencesKey("spotifyCanvasEnabled")

// Data Saver
val DataSaverKey = booleanPreferencesKey("dataSaver")
// Backup keys — store user's original values before Data Saver overrides them
val DataSaverBackupCanvasKey        = booleanPreferencesKey("dataSaverBackupCanvas")
val DataSaverBackupArtistBgVideoKey = booleanPreferencesKey("dataSaverBackupArtistBgVideo")
val DataSaverBackupAlbumCanvasKey   = booleanPreferencesKey("dataSaverBackupAlbumCanvas")


enum class MotionartworkSource {
    AUTO,
    APPLE_MUSIC,
    VIVIMUSIC,
    TIDAL,
}
val SwipeSensitivityKey = floatPreferencesKey("swipeSensitivity")

enum class SearchSource {
    LOCAL,
    ONLINE,
    ;

    fun toggle() =
        when (this) {
            LOCAL -> ONLINE
            ONLINE -> LOCAL
        }
}

val VisitorDataKey = stringPreferencesKey("visitorData")
val VisitorCookieKey = stringPreferencesKey("visitorCookie")
val DataSyncIdKey = stringPreferencesKey("dataSyncId")
val InnerTubeCookieKey = stringPreferencesKey("innerTubeCookie")
val AccountNameKey = stringPreferencesKey("accountName")
val AccountEmailKey = stringPreferencesKey("accountEmail")
val AccountChannelHandleKey = stringPreferencesKey("accountChannelHandle")
val UseLoginForBrowse = booleanPreferencesKey("useLoginForBrowse")

val LanguageCodeToName =
    mapOf(
        "af" to "Afrikaans",
        "az" to "Azərbaycan",
        "id" to "Bahasa Indonesia",
        "ms" to "Bahasa Malaysia",
        "ca" to "Català",
        "cs" to "Čeština",
        "da" to "Dansk",
        "de" to "Deutsch",
        "et" to "Eesti",
        "en-GB" to "English (UK)",
        "en" to "English (US)",
        "es" to "Español (España)",
        "es-419" to "Español (Latinoamérica)",
        "eu" to "Euskara",
        "fil" to "Filipino",
        "fr" to "Français",
        "fr-CA" to "Français (Canada)",
        "gl" to "Galego",
        "hr" to "Hrvatski",
        "zu" to "IsiZulu",
        "is" to "Íslenska",
        "it" to "Italiano",
        "sw" to "Kiswahili",
        "lt" to "Lietuvių",
        "hu" to "Magyar",
        "nl" to "Nederlands",
        "no" to "Norsk",
        "or" to "Odia",
        "uz" to "O‘zbe",
        "pl" to "Polski",
        "pt-PT" to "Português",
        "pt" to "Português (Brasil)",
        "ro" to "Română",
        "sq" to "Shqip",
        "sk" to "Slovenčina",
        "sl" to "Slovenščina",
        "fi" to "Suomi",
        "sv" to "Svenska",
        "bo" to "Tibetan བོད་སྐད།",
        "vi" to "Tiếng Việt",
        "tr" to "Türkçe",
        "bg" to "Български",
        "ky" to "Кыргызча",
        "kk" to "Қазақ Тілі",
        "mk" to "Македонски",
        "mn" to "Монгол",
        "ru" to "Русский",
        "sr" to "Српски",
        "uk" to "Українська",
        "el" to "Ελληνικά",
        "hy" to "Հայերեն",
        "iw" to "עברית",
        "ur" to "اردو",
        "ar" to "العربية",
        "fa" to "فارسی",
        "ne" to "नेपाली",
        "mr" to "मराठी",
        "hi" to "हिन्दी",
        "bn" to "বাংলা",
        "pa" to "ਪੰਜਾਬੀ",
        "gu" to "ગુજરાતી",
        "ta" to "தமிழ்",
        "te" to "తెలుగు",
        "kn" to "ಕನ್ನಡ",
        "ml" to "മലയാളം",
        "si" to "සිංහල",
        "th" to "ภาษาไทย",
        "lo" to "ລາວ",
        "my" to "ဗမာ",
        "ka" to "ქართული",
        "am" to "አማርኛ",
        "km" to "ខ្មែរ",
        "zh-CN" to "中文 (简体)",
        "zh-TW" to "中文 (繁體)",
        "zh-HK" to "中文 (香港)",
        "ja" to "日本語",
        "ko" to "한국어",
    )

val CountryCodeToName =
    mapOf(
        "DZ" to "Algeria",
        "AR" to "Argentina",
        "AU" to "Australia",
        "AT" to "Austria",
        "AZ" to "Azerbaijan",
        "BH" to "Bahrain",
        "BD" to "Bangladesh",
        "BY" to "Belarus",
        "BE" to "Belgium",
        "BO" to "Bolivia",
        "BA" to "Bosnia and Herzegovina",
        "BR" to "Brazil",
        "BG" to "Bulgaria",
        "KH" to "Cambodia",
        "CA" to "Canada",
        "CL" to "Chile",
        "HK" to "Hong Kong",
        "CO" to "Colombia",
        "CR" to "Costa Rica",
        "HR" to "Croatia",
        "CY" to "Cyprus",
        "CZ" to "Czech Republic",
        "DK" to "Denmark",
        "DO" to "Dominican Republic",
        "EC" to "Ecuador",
        "EG" to "Egypt",
        "SV" to "El Salvador",
        "EE" to "Estonia",
        "FI" to "Finland",
        "FR" to "France",
        "GE" to "Georgia",
        "DE" to "Germany",
        "GH" to "Ghana",
        "GR" to "Greece",
        "GT" to "Guatemala",
        "HN" to "Honduras",
        "HU" to "Hungary",
        "IS" to "Iceland",
        "IN" to "India",
        "ID" to "Indonesia",
        "IQ" to "Iraq",
        "IE" to "Ireland",
        "IL" to "Israel",
        "IT" to "Italy",
        "JM" to "Jamaica",
        "JP" to "Japan",
        "JO" to "Jordan",
        "KZ" to "Kazakhstan",
        "KE" to "Kenya",
        "KR" to "South Korea",
        "KW" to "Kuwait",
        "LA" to "Lao",
        "LV" to "Latvia",
        "LB" to "Lebanon",
        "LY" to "Libya",
        "LI" to "Liechtenstein",
        "LT" to "Lithuania",
        "LU" to "Luxembourg",
        "MK" to "Macedonia",
        "MY" to "Malaysia",
        "MT" to "Malta",
        "MX" to "Mexico",
        "ME" to "Montenegro",
        "MA" to "Morocco",
        "NP" to "Nepal",
        "NL" to "Netherlands",
        "NZ" to "New Zealand",
        "NI" to "Nicaragua",
        "NG" to "Nigeria",
        "NO" to "Norway",
        "OM" to "Oman",
        "PK" to "Pakistan",
        "PA" to "Panama",
        "PG" to "Papua New Guinea",
        "PY" to "Paraguay",
        "PE" to "Peru",
        "PH" to "Philippines",
        "PL" to "Poland",
        "PT" to "Portugal",
        "PR" to "Puerto Rico",
        "QA" to "Qatar",
        "RO" to "Romania",
        "RU" to "Russian Federation",
        "SA" to "Saudi Arabia",
        "SN" to "Senegal",
        "RS" to "Serbia",
        "SG" to "Singapore",
        "SK" to "Slovakia",
        "SI" to "Slovenia",
        "ZA" to "South Africa",
        "ES" to "Spain",
        "LK" to "Sri Lanka",
        "SE" to "Sweden",
        "CH" to "Switzerland",
        "TW" to "Taiwan",
        "TZ" to "Tanzania",
        "TH" to "Thailand",
        "TN" to "Tunisia",
        "TR" to "Turkey",
        "UG" to "Uganda",
        "UA" to "Ukraine",
        "AE" to "United Arab Emirates",
        "GB" to "United Kingdom",
        "US" to "United States",
        "UY" to "Uruguay",
        "VE" to "Venezuela (Bolivarian Republic)",
        "VN" to "Vietnam",
        "YE" to "Yemen",
        "ZW" to "Zimbabwe",
    )
