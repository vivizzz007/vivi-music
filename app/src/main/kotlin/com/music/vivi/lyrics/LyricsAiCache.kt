/**
 * vivimusic Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.music.vivi.lyrics

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.security.MessageDigest
import java.util.zip.GZIPInputStream
import java.util.zip.GZIPOutputStream

/**
 * Pure policy helpers determining when a song-scoped or persistent AI mode
 * (translation or transcription) is active or should reset on track transitions.
 */
internal object LyricsAiPersistencePolicy {
    fun isModeActiveForSong(
        masterEnabled: Boolean,
        modeEnabled: Boolean,
        isPersistent: Boolean,
        activeSongId: String,
        currentSongId: String?,
    ): Boolean {
        if (!masterEnabled || !modeEnabled) return false
        if (isPersistent) return true
        return !currentSongId.isNullOrBlank() && activeSongId == currentSongId
    }

    fun shouldResetModeOnTransition(
        isPersistent: Boolean,
        modeEnabled: Boolean,
        activeSongId: String,
        newSongId: String?,
    ): Boolean {
        if (isPersistent || !modeEnabled || newSongId.isNullOrBlank()) return false
        return activeSongId != newSongId
    }
}

/**
 * Bounded in-memory LRU and atomic gzipped on-disk cache for AI lyrics translations
 * and AI transcriptions. Stored under [CACHE_DIRECTORY] inside the app's cache directory
 * and cleared alongside lyrics cache in Storage Settings and Repair flows.
 */
internal class LyricsAiDiskCache(
    private val maxCacheBytes: Long = DEFAULT_MAX_CACHE_BYTES,
    private val maxMemoryEntries: Int = DEFAULT_MAX_MEMORY_ENTRIES,
) {
    private val diskMutex = Mutex()

    private val memoryCache = object {
        private val entries = LinkedHashMap<String, List<String>>(maxMemoryEntries, 0.75f, true)

        @Synchronized
        fun get(key: String): List<String>? = entries[key]

        @Synchronized
        fun put(key: String, value: List<String>) {
            entries[key] = value
            while (entries.size > maxMemoryEntries) {
                val oldest = entries.keys.firstOrNull() ?: break
                entries.remove(oldest)
            }
        }

        @Synchronized
        fun clear() = entries.clear()
    }

    fun buildKey(lyricsText: String, mode: String, language: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
            .digest("$lyricsText\u0000$mode\u0000$language".toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    fun getMemory(key: String): List<String>? = memoryCache.get(key)

    fun putMemory(key: String, lines: List<String>) = memoryCache.put(key, lines)

    suspend fun get(cacheDir: File?, key: String): List<String>? {
        memoryCache.get(key)?.let { return it }
        val root = cacheDir ?: return null
        val loaded = readDiskCache(root, key) ?: return null
        memoryCache.put(key, loaded)
        return loaded
    }

    suspend fun put(cacheDir: File?, key: String, lines: List<String>) {
        if (lines.isEmpty()) return
        memoryCache.put(key, lines)
        val root = cacheDir ?: return
        writeDiskCache(root, key, lines)
    }

    suspend fun getCacheSizeBytes(cacheDir: File?): Long = withContext(Dispatchers.IO) {
        diskMutex.withLock {
            val root = cacheDir ?: return@withLock 0L
            val directory = File(root, CACHE_DIRECTORY)
            if (!directory.isDirectory) return@withLock 0L
            directory.listFiles()?.sumOf { if (it.isFile) it.length() else 0L } ?: 0L
        }
    }

    suspend fun clear(cacheDir: File?) = withContext(Dispatchers.IO) {
        memoryCache.clear()
        diskMutex.withLock {
            val root = cacheDir ?: return@withLock
            val directory = File(root, CACHE_DIRECTORY)
            if (directory.isDirectory) {
                directory.listFiles()?.forEach { file ->
                    runCatching { file.delete() }
                }
            }
        }
    }

    private suspend fun readDiskCache(cacheRoot: File, key: String): List<String>? =
        withContext(Dispatchers.IO) {
            diskMutex.withLock {
                val directory = File(cacheRoot, CACHE_DIRECTORY)
                val file = File(directory, "$key.gz")
                if (!file.isFile) return@withLock null
                runCatching {
                    DataInputStream(
                        BufferedInputStream(GZIPInputStream(FileInputStream(file))),
                    ).use { input ->
                        val version = input.readInt()
                        if (version != FORMAT_VERSION) return@runCatching null
                        val count = input.readInt()
                        if (count !in 1..MAX_CACHED_LINES) return@runCatching null
                        List(count) {
                            val byteLength = input.readInt()
                            if (byteLength !in 0..MAX_LINE_BYTES) {
                                error("Invalid cached AI lyric line length: $byteLength")
                            }
                            val bytes = ByteArray(byteLength)
                            input.readFully(bytes)
                            String(bytes, Charsets.UTF_8)
                        }
                    }.also {
                        // Touch file timestamp so active cache entries survive LRU eviction
                        file.setLastModified(System.currentTimeMillis())
                    }
                }.getOrElse {
                    runCatching { file.delete() }
                    null
                }
            }
        }

    private suspend fun writeDiskCache(cacheRoot: File, key: String, lines: List<String>) =
        withContext(Dispatchers.IO) {
            diskMutex.withLock {
                val directory = File(cacheRoot, CACHE_DIRECTORY)
                if (!directory.exists() && !directory.mkdirs()) return@withLock
                val destination = File(directory, "$key.gz")
                val temporary = File(directory, "$key.tmp")
                runCatching {
                    DataOutputStream(
                        BufferedOutputStream(GZIPOutputStream(FileOutputStream(temporary))),
                    ).use { output ->
                        output.writeInt(FORMAT_VERSION)
                        output.writeInt(lines.size)
                        lines.forEach { line ->
                            val bytes = line.toByteArray(Charsets.UTF_8)
                            output.writeInt(bytes.size)
                            output.write(bytes)
                        }
                    }
                    if (!temporary.renameTo(destination)) {
                        temporary.copyTo(destination, overwrite = true)
                        temporary.delete()
                    }
                    trimCache(directory)
                }.onFailure {
                    temporary.delete()
                }
            }
        }

    private fun trimCache(directory: File) {
        val files = directory.listFiles { file -> file.extension == "gz" }
            ?.sortedByDescending(File::lastModified)
            .orEmpty()
        var kept = 0L
        files.forEach { file ->
            kept += file.length()
            if (kept > maxCacheBytes) {
                runCatching { file.delete() }
            }
        }
    }

    companion object {
        const val CACHE_DIRECTORY = "lyrics_ai_cache_v1"
        private const val FORMAT_VERSION = 1
        private const val MAX_CACHED_LINES = 10_000
        private const val MAX_LINE_BYTES = 1_048_576
        private const val DEFAULT_MAX_CACHE_BYTES = 4L * 1024L * 1024L
        private const val DEFAULT_MAX_MEMORY_ENTRIES = 32
    }
}
