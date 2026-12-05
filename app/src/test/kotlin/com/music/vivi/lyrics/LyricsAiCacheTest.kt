package com.music.vivi.lyrics

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class LyricsAiCacheTest {
    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun diskCachePersistsTranslationsAndTranscriptionsAcrossRestarts() = runBlocking {
        val cacheDir = tempFolder.newFolder("cache")
        val lyricsText = "Line 1\nخط عربي\nThird line"
        val translationLines = listOf("Translation 1", "Arabic line", "Translation 3")
        val transcriptionLines = listOf("Line 1", "Khatt arabi", "Third line")

        val writer = LyricsAiDiskCache()
        val transKey = writer.buildKey(lyricsText, LyricsTranslationHelper.MODE_TRANSLATION, "en")
        val trscrKey = writer.buildKey(lyricsText, LyricsTranslationHelper.MODE_TRANSCRIPTION, "en")

        writer.put(cacheDir, transKey, translationLines)
        writer.put(cacheDir, trscrKey, transcriptionLines)

        assertTrue(writer.getCacheSizeBytes(cacheDir) > 0L)

        // Fresh instance simulates an app restart with empty in-memory LRU cache
        val coldReader = LyricsAiDiskCache()
        assertNull(coldReader.getMemory(transKey))
        assertEquals(translationLines, coldReader.get(cacheDir, transKey))
        assertEquals(transcriptionLines, coldReader.get(cacheDir, trscrKey))
    }

    @Test
    fun clearRemovesBothMemoryAndDiskEntries() = runBlocking {
        val cacheDir = tempFolder.newFolder("cache_clear")
        val cache = LyricsAiDiskCache()
        val key = cache.buildKey("hello\nworld", LyricsTranslationHelper.MODE_TRANSLATION, "es")
        cache.put(cacheDir, key, listOf("hola", "mundo"))

        assertTrue(cache.getCacheSizeBytes(cacheDir) > 0L)
        cache.clear(cacheDir)

        assertEquals(0L, cache.getCacheSizeBytes(cacheDir))
        assertNull(cache.getMemory(key))
        assertNull(cache.get(cacheDir, key))
    }

    @Test
    fun corruptDiskEntryReturnsNullAndCleansUpFile() = runBlocking {
        val cacheDir = tempFolder.newFolder("cache_corrupt")
        val cache = LyricsAiDiskCache()
        val key = cache.buildKey("sample", LyricsTranslationHelper.MODE_TRANSLATION, "en")
        val dir = File(cacheDir, LyricsAiDiskCache.CACHE_DIRECTORY).apply { mkdirs() }
        val corruptFile = File(dir, "$key.gz").apply { writeBytes(byteArrayOf(1, 2, 3, 4)) }

        assertNull(cache.get(cacheDir, key))
        assertFalse(corruptFile.exists())
    }

    @Test
    fun lruEvictionTrimsOldEntriesToMaxCacheBytes() = runBlocking {
        val cacheDir = tempFolder.newFolder("cache_lru")
        val cache = LyricsAiDiskCache(maxCacheBytes = 120L, maxMemoryEntries = 1)
        val payload = List(20) { idx -> "Line number $idx with enough text to occupy bytes" }

        val firstKey = cache.buildKey("song-1", LyricsTranslationHelper.MODE_TRANSLATION, "en")
        cache.put(cacheDir, firstKey, payload)
        val firstFile = File(File(cacheDir, LyricsAiDiskCache.CACHE_DIRECTORY), "$firstKey.gz")
        firstFile.setLastModified(System.currentTimeMillis() - 60_000L)

        val secondKey = cache.buildKey("song-2", LyricsTranslationHelper.MODE_TRANSLATION, "en")
        cache.put(cacheDir, secondKey, payload)

        assertTrue(cache.getCacheSizeBytes(cacheDir) <= 120L)
        assertNull(cache.get(cacheDir, firstKey))
    }

    @Test
    fun persistencePolicyScopesNonPersistentModesToSingleSong() {
        // Master switch off disables modes regardless of persistence
        assertFalse(
            LyricsAiPersistencePolicy.isModeActiveForSong(
                masterEnabled = false,
                modeEnabled = true,
                isPersistent = true,
                activeSongId = "songA",
                currentSongId = "songA",
            )
        )

        // Persistent ON keeps mode active across all songs
        assertTrue(
            LyricsAiPersistencePolicy.isModeActiveForSong(
                masterEnabled = true,
                modeEnabled = true,
                isPersistent = true,
                activeSongId = "songA",
                currentSongId = "songB",
            )
        )
        assertFalse(
            LyricsAiPersistencePolicy.shouldResetModeOnTransition(
                isPersistent = true,
                modeEnabled = true,
                activeSongId = "songA",
                newSongId = "songB",
            )
        )

        // Persistent OFF activates only on originating song and resets on track transition
        assertTrue(
            LyricsAiPersistencePolicy.isModeActiveForSong(
                masterEnabled = true,
                modeEnabled = true,
                isPersistent = false,
                activeSongId = "songA",
                currentSongId = "songA",
            )
        )
        assertFalse(
            LyricsAiPersistencePolicy.isModeActiveForSong(
                masterEnabled = true,
                modeEnabled = true,
                isPersistent = false,
                activeSongId = "songA",
                currentSongId = "songB",
            )
        )
        assertFalse(
            LyricsAiPersistencePolicy.shouldResetModeOnTransition(
                isPersistent = false,
                modeEnabled = true,
                activeSongId = "songA",
                newSongId = "songA",
            )
        )
        assertTrue(
            LyricsAiPersistencePolicy.shouldResetModeOnTransition(
                isPersistent = false,
                modeEnabled = true,
                activeSongId = "songA",
                newSongId = "songB",
            )
        )
    }
}
