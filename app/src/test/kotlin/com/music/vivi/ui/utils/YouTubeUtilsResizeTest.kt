package com.music.vivi.ui.utils

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class YouTubeUtilsResizeTest {

    @Before
    fun resetDataSaver() {
        isDataSaverEnabled = false
    }

    @After
    fun restoreDataSaver() {
        isDataSaverEnabled = false
    }

    @Test
    fun googleCdnPreservesQueryParametersAndUpgradesPathDimensions() {
        val url = "https://lh3.googleusercontent.com/abc=w60-h60-l90-rj?sqp=123"
        assertEquals(
            "https://lh3.googleusercontent.com/abc=w544-h544-l90-rj?sqp=123",
            url.resize(544, 544)
        )

        val avatar = "https://yt3.googleusercontent.com/ytc/AIdro_123=s48-c-k-c0x00ffffff-no-rj"
        assertEquals(
            "https://yt3.googleusercontent.com/ytc/AIdro_123=w544-h544-p-l90-rj",
            avatar.resize(544, 544)
        )
    }

    @Test
    fun queryOnlyUrlsAreNotCorruptedByGoogleCdnResize() {
        val withAuthQuery = "https://lh3.googleusercontent.com/abc?authuser=0&dest=hello"
        assertEquals(withAuthQuery, withAuthQuery.resize(544, 544))

        val nonGoogleUrlWithWidthParam = "https://example.com/photo?size=w120&h=120"
        assertEquals(nonGoogleUrlWithWidthParam, nonGoogleUrlWithWidthParam.resize(544, 544))
    }

    @Test
    fun thumbnailCandidatesProvideDistinctDowngradeAndRawFallback() {
        val raw = "https://i.ytimg.com/vi/dQw4w9WgXcQ/mqdefault.jpg?sqp=123"
        val candidates = buildThumbnailUrlCandidates(raw, width = 967, height = 544)

        assertEquals(
            listOf(
                "https://i.ytimg.com/vi/dQw4w9WgXcQ/maxresdefault.jpg",
                "https://i.ytimg.com/vi/dQw4w9WgXcQ/hqdefault.jpg",
                raw
            ),
            candidates
        )
        assertTrue(isLetterboxedYtThumbnail("https://i.ytimg.com/vi/dQw4w9WgXcQ/hqdefault.jpg"))
        assertFalse(isLetterboxedYtThumbnail("https://i.ytimg.com/vi/dQw4w9WgXcQ/maxresdefault.jpg"))
    }
}
