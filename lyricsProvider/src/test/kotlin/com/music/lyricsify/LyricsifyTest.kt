/**
 * vivimusic Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */
package com.music.lyricsify

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LyricsifyTest {

    @Test
    fun `normalize preserves Devanagari characters`() {
        val normalized = Lyricsify.normalize("दिलरुबा दिलनशीन!")
        assertEquals("दिलरुबा दिलनशीन", normalized)
    }

    @Test
    fun `decodeHtmlEntities decodes generic unicode escapes`() {
        val decoded = Lyricsify.decodeHtmlEntities("""[00:10.00]\u0926\u093f\u0932 \u003C00:10.50\u003E\u0930\u0941\u092c\u093e""")
        assertEquals("[00:10.00]दिल <00:10.50>रुबा", decoded)
    }

    @Test
    fun `scoreCandidatePath prefers original over remix and slowed variants`() {
        val normTitle = Lyricsify.normalize("Dilruba Dilnasheen")
        val normArtist = Lyricsify.normalize("Arijit Singh")

        val originalScore = Lyricsify.scoreCandidatePath("/lyrics/arijit-singh/dilruba-dilnasheen", normTitle, normArtist)
        val remixScore = Lyricsify.scoreCandidatePath("/lyrics/arijit-singh/dilruba-dilnasheen-remix", normTitle, normArtist)
        val slowedScore = Lyricsify.scoreCandidatePath("/lyrics/arijit-singh/dilruba-dilnasheen-slowed-reverb", normTitle, normArtist)

        assertTrue("Expected original ($originalScore) > remix ($remixScore)", originalScore > remixScore)
        assertTrue("Expected original ($originalScore) > slowed ($slowedScore)", originalScore > slowedScore)
    }

    @Test
    fun `parseLrcLengthSeconds reads length header`() {
        val raw = "[ar: Carly Rae Jepsen]\n[ti: Run Away With Me]\n[length: 04:11]\n[00:16.71]Hello"
        assertEquals(251, Lyricsify.parseLrcLengthSeconds(raw))
    }

    @Test
    fun `applyOffsetMs shifts line and word timestamps and clamps at zero`() {
        val lrc = "[00:00.30]<00:00.30>Start <00:00.80>now\n[00:02.00]<00:02.00>Next <00:02.50>line"
        assertEquals(500L, Lyricsify.parseLrcOffsetMs("[offset: +500]\n$lrc"))

        val shifted = Lyricsify.applyOffsetMs(lrc, 500L)
        assertEquals(
            "[00:00.00]<00:00.00>Start <00:00.30>now\n[00:01.50]<00:01.50>Next <00:02.00>line",
            shifted,
        )
    }

    @Test
    fun `extractSyncedLrc normalizes enhanced lyrics and derives line synced lrc`() {
        val rawHtml = """
            <script>
            var data = "[ti: Dilruba Dilnasheen]\n[length: 03:45]\n[00:12.00]Dilruba \u003C00:12.60\u003Edilnasheen\n[00:15.20]Tera \u003C00:15.70\u003Echehra";
            </script>
        """.trimIndent()

        val extracted = Lyricsify.extractSyncedLrc(rawHtml)
        assertNotNull(extracted)

        val enhanced = Lyricsify.normalizeEnhancedLrc(extracted!!)
        assertEquals(
            "[00:12.00]<00:12.00>Dilruba <00:12.60>dilnasheen\n[00:15.20]<00:15.20>Tera <00:15.70>chehra",
            enhanced,
        )

        val lineSynced = Lyricsify.toLineSyncedLrc(enhanced)
        assertEquals(
            "[00:12.00]Dilruba dilnasheen\n[00:15.20]Tera chehra",
            lineSynced,
        )
    }
}

