/**
 * vivimusic Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */
package com.music.lyricsify

import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpHeaders
import timber.log.Timber
import java.net.URLEncoder
import java.util.Locale

class CloudflareVerificationRequiredException(
    message: String = "Lyricsify requires Cloudflare verification",
) : Exception(message)

object Lyricsify {
    const val BASE_URL = "https://www.lyricsify.com"
    const val VERIFY_URL = "$BASE_URL/search?q=lyrics"

    private const val DEFAULT_USER_AGENT =
        "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/129.0.0.0 Mobile Safari/537.36"

    private val client by lazy {
        HttpClient(OkHttp) {
            followRedirects = true
            expectSuccess = false
        }
    }

    private val titleCleanupPatterns = listOf(
        Regex("""\s*\(.*?(official|video|audio|lyrics|lyric|visualizer|hd|hq|4k|remaster|remix|live|acoustic|version|edit|extended|radio|clean|explicit).*?\)""", RegexOption.IGNORE_CASE),
        Regex("""\s*\[.*?(official|video|audio|lyrics|lyric|visualizer|hd|hq|4k|remaster|remix|live|acoustic|version|edit|extended|radio|clean|explicit).*?\]""", RegexOption.IGNORE_CASE),
        Regex("""\s*\(feat\..*?\)""", RegexOption.IGNORE_CASE),
        Regex("""\s*\(ft\..*?\)""", RegexOption.IGNORE_CASE),
        Regex("""\s*feat\..*$""", RegexOption.IGNORE_CASE),
        Regex("""\s*ft\..*$""", RegexOption.IGNORE_CASE),
    )

    private val lyricLinkRegex = Regex("""href=["'](/(?:lyrics|lrc)/[^"'#?]+)["']""", RegexOption.IGNORE_CASE)
    private val entryDivRegex = Regex("""<div[^>]*id=["'](?:entry|lyrics|details)["'][^>]*>(.*?)</div>""", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
    private val preBlockRegex = Regex("""<pre[^>]*>(.*?)</pre>""", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
    private val lrcDownloadRegex = Regex("""href=["']([^"']*(?:\.lrc|/download/)[^"']*)["']""", RegexOption.IGNORE_CASE)
    private val brOrBlockEndRegex = Regex("""<(?:br\s*/?|/p|/div|/li|/tr)>""", RegexOption.IGNORE_CASE)
    // Preserve Enhanced LRC word timestamps like <00:12.34> when stripping HTML tags.
    private val htmlTagRegex = Regex("""<(?!\d{1,2}:\d{2}(?:[.:]\d{1,3})?>)[^>]+>""")
    private val numericEntityRegex = Regex("""&#(\d+);""")
    private val hexEntityRegex = Regex("""&#x([0-9a-fA-F]+);""")
    private val lrcLineRegex = Regex("""\[\d{1,2}:\d{2}\.\d{2,3}][^\r\n\[]*""")
    private val lineTimestampRegex = Regex("""^\[(\d{1,2}:\d{2}\.\d{2,3})]""")
    private val enhancedWordTagRegex = Regex("""<\d{1,2}:\d{2}\.\d{2,3}>""")
    private val leadingWordLineRegex = Regex("""^(\[(\d{1,2}:\d{2}\.\d{2,3})])([^<].*)""")
    private val nonAlnumRegex = Regex("""[^\p{L}\p{M}\p{N}\s]+""")
    private val unicodeEscapeRegex = Regex("""\\u([0-9a-fA-F]{4})""")
    private val lrcLengthRegex = Regex("""\[length:\s*(\d{1,2}):(\d{2})(?:\.\d{1,3})?\s*]""", RegexOption.IGNORE_CASE)
    private val lrcOffsetRegex = Regex("""\[offset:\s*([+-]?\d+)\s*]""", RegexOption.IGNORE_CASE)
    private val anyTimestampRegex = Regex("""([\[<])(\d{1,2}):(\d{2})\.(\d{2,3})([\]>])""")
    private val variantKeywords = listOf(
        "remix", "slowed", "reverb", "lofi", "lo fi", "cover", "live",
        "instrumental", "acoustic", "karaoke", "mashup", "8d", "unplugged",
    )

    private data class ParsedLrc(
        val lrc: String,
        val lengthSeconds: Int?,
        val offsetMs: Long,
        val path: String,
    )

    private fun cleanTitle(title: String): String {
        var cleaned = title.trim()
        for (pattern in titleCleanupPatterns) {
            cleaned = cleaned.replace(pattern, "")
        }
        return cleaned.trim().ifBlank { title.trim() }
    }

    internal fun normalize(text: String): String =
        text.lowercase(Locale.ROOT).replace(nonAlnumRegex, " ").trim()

    private fun detectVerificationChallenge(statusCode: Int, body: String): String? {
        val lower = body.lowercase(Locale.ROOT)
        if (
            lower.contains("lyricsify - request for access") ||
            lower.contains("hcaptcha.com/1/api.js") ||
            lower.contains("class=\"h-captcha\"")
        ) {
            return "Lyricsify requires hCaptcha verification"
        }
        if (
            statusCode == 403 ||
            statusCode == 503 ||
            lower.contains("just a moment...") ||
            lower.contains("cf-browser-verification") ||
            lower.contains("cf_chl_opt") ||
            lower.contains("checking your browser before accessing")
        ) {
            return "Lyricsify requires Cloudflare verification"
        }
        return null
    }

    internal fun decodeHtmlEntities(input: String): String {
        var text = unicodeEscapeRegex.replace(input) { match ->
            match.groupValues[1].toIntOrNull(16)?.toChar()?.toString() ?: match.value
        }
        text = text
            .replace("&amp;", "&")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&quot;", "\"")
            .replace("&#39;", "'")
            .replace("&#x27;", "'")
            .replace("&nbsp;", " ")
        text = numericEntityRegex.replace(text) { match ->
            match.groupValues[1].toIntOrNull()?.toChar()?.toString() ?: match.value
        }
        text = hexEntityRegex.replace(text) { match ->
            match.groupValues[1].toIntOrNull(16)?.toChar()?.toString() ?: match.value
        }
        return text
    }

    internal fun parseLrcLengthSeconds(rawText: String): Int? {
        val match = lrcLengthRegex.find(rawText) ?: return null
        val mins = match.groupValues[1].toIntOrNull() ?: return null
        val secs = match.groupValues[2].toIntOrNull() ?: return null
        return mins * 60 + secs
    }

    internal fun parseLrcOffsetMs(rawText: String): Long =
        lrcOffsetRegex.find(rawText)?.groupValues?.getOrNull(1)?.toLongOrNull() ?: 0L

    // Per LRC spec, positive [offset:+ms] shifts lyrics earlier (subtract from timestamps).
    internal fun applyOffsetMs(lrc: String, offsetMs: Long): String {
        if (offsetMs == 0L) return lrc
        return anyTimestampRegex.replace(lrc) { match ->
            val open = match.groupValues[1]
            val mins = match.groupValues[2].toLongOrNull() ?: return@replace match.value
            val secs = match.groupValues[3].toLongOrNull() ?: return@replace match.value
            val fracStr = match.groupValues[4]
            val frac = fracStr.toLongOrNull() ?: return@replace match.value
            val close = match.groupValues[5]
            val millisPart = if (fracStr.length == 3) frac else frac * 10L
            val totalMs = mins * 60_000L + secs * 1_000L + millisPart
            val shifted = (totalMs - offsetMs).coerceAtLeast(0L)
            val newMins = shifted / 60_000L
            val newSecs = (shifted % 60_000L) / 1_000L
            val newMs = shifted % 1_000L
            if (fracStr.length == 3) {
                String.format(Locale.ROOT, "%s%02d:%02d.%03d%s", open, newMins, newSecs, newMs, close)
            } else {
                String.format(Locale.ROOT, "%s%02d:%02d.%02d%s", open, newMins, newSecs, newMs / 10L, close)
            }
        }
    }

    private fun cleanLrcLine(raw: String): String =
        raw.trim()
            .substringBefore("\",\"")
            .substringBefore("\"}")
            .substringBefore("\"]")
            .substringBefore("\";")
            .trimEnd('\\', '"', ' ')

    // Deduplicate when a page embeds both Enhanced LRC and standard LRC; prefer the enhanced line per timestamp.
    private fun mergePreferEnhanced(lines: List<String>): List<String> {
        val byTimestamp = LinkedHashMap<String, String>()
        for (line in lines) {
            val ts = lineTimestampRegex.find(line)?.groupValues?.getOrNull(1) ?: continue
            val existing = byTimestamp[ts]
            if (existing == null || (!isEnhancedLrc(existing) && isEnhancedLrc(line))) {
                byTimestamp[ts] = line
            }
        }
        return byTimestamp.values.toList()
    }

    internal fun extractSyncedLrc(rawHtml: String): String? {
        val blocks = buildList {
            entryDivRegex.findAll(rawHtml).forEach { add(it.groupValues[1]) }
            preBlockRegex.findAll(rawHtml).forEach { add(it.groupValues[1]) }
            add(rawHtml)
        }

        var bestStandard: String? = null

        for (block in blocks) {
            val plain = decodeHtmlEntities(
                block
                    .replace(brOrBlockEndRegex, "\n")
                    .replace("\\r\\n", "\n")
                    .replace("\\n", "\n")
                    .replace(htmlTagRegex, "")
            )

            // First try strict line-by-line extraction.
            val strictLines = plain.lineSequence()
                .map(::cleanLrcLine)
                .filter { it.startsWith("[") && lrcLineRegex.matches(it) }
                .toList()
                .let(::mergePreferEnhanced)

            if (strictLines.size >= 2) {
                val joined = strictLines.joinToString("\n")
                if (isEnhancedLrc(joined)) return joined
                if (bestStandard == null) bestStandard = joined
            }

            // Fallback: extract each [mm:ss.xx]... segment even if lines share one HTML line.
            val extractedLines = lrcLineRegex.findAll(plain)
                .map { cleanLrcLine(it.value) }
                .filter { it.isNotBlank() }
                .toList()
                .let(::mergePreferEnhanced)

            if (extractedLines.size >= 2) {
                val joined = extractedLines.joinToString("\n")
                if (isEnhancedLrc(joined)) return joined
                if (bestStandard == null) bestStandard = joined
            }
        }
        return bestStandard
    }

    private fun isEnhancedLrc(lrc: String): Boolean = enhancedWordTagRegex.containsMatchIn(lrc)

    // Converts Enhanced LRC to standard line-synced LRC (equivalent to Lyricsify's lrc_mode=line).
    internal fun toLineSyncedLrc(lrc: String): String =
        lrc.lineSequence()
            .map { line -> line.replace(enhancedWordTagRegex, "").replace(Regex("""\s{2,}"""), " ").trim() }
            .filter { it.isNotBlank() }
            .joinToString("\n")

    // LyricsUtils expects <MM:SS.mm> before the first word; Lyricsify omits it after [MM:SS.mm].
    internal fun normalizeEnhancedLrc(lrc: String): String =
        lrc.lineSequence().joinToString("\n") { line ->
            val match = leadingWordLineRegex.matchEntire(line)
            if (match != null && enhancedWordTagRegex.containsMatchIn(match.groupValues[3])) {
                "${match.groupValues[1]}<${match.groupValues[2]}>${match.groupValues[3]}"
            } else {
                line
            }
        }

    internal fun scoreCandidatePath(path: String, normTitle: String, normArtist: String): Int {
        val stripped = path.removePrefix("/lyrics/").removePrefix("/lrc/")
        val slug = normalize(stripped.substringAfterLast('/').replace('-', ' ').replace('_', ' '))
        val artistSlug = normalize(stripped.substringBefore('/').replace('-', ' '))
        var score = 0
        if (path.startsWith("/lrc/")) score += 4
        if (normTitle.isNotBlank() && slug.contains(normTitle)) score += 10
        if (normArtist.isNotBlank() && (artistSlug.contains(normArtist) || slug.contains(normArtist))) score += 6
        normTitle.split(' ').filter { it.length > 2 }.forEach { if (slug.contains(it)) score += 2 }
        normArtist.split(' ').filter { it.length > 2 }.forEach { if (artistSlug.contains(it) || slug.contains(it)) score += 1 }
        variantKeywords.forEach { kw ->
            if (slug.contains(kw) && !normTitle.contains(kw)) {
                score -= 8
            }
        }
        return score
    }

    private suspend fun fetchCandidateLrc(
        path: String,
        cookie: String?,
        userAgent: String?,
    ): ParsedLrc? {
        val pageUrl = if (path.startsWith("http")) path else "$BASE_URL$path"
        val pageHtml = try {
            fetchText(pageUrl, cookie, userAgent)
        } catch (e: CloudflareVerificationRequiredException) {
            throw e
        } catch (_: Exception) {
            return null
        }

        val dlMatch = lrcDownloadRegex.find(pageHtml)?.groupValues?.getOrNull(1)
        val rawFromDownload = dlMatch?.let { lrcPath ->
            val lrcUrl = if (lrcPath.startsWith("http")) lrcPath else "$BASE_URL${if (lrcPath.startsWith("/")) "" else "/"}$lrcPath"
            try {
                fetchText(lrcUrl, cookie, userAgent)
            } catch (e: CloudflareVerificationRequiredException) {
                throw e
            } catch (_: Exception) {
                null
            }
        }

        val lrcFromDownload = rawFromDownload?.let { raw ->
            val lines = raw.lineSequence().map { it.trim() }.filter { lrcLineRegex.matches(it) }.toList()
            if (lines.size >= 2) lines.joinToString("\n") else null
        }

        val lrc = lrcFromDownload ?: extractSyncedLrc(pageHtml) ?: return null
        val metadataSource = rawFromDownload.takeIf { lrcFromDownload != null } ?: pageHtml
        val lengthSeconds = parseLrcLengthSeconds(metadataSource)
        val offsetMs = parseLrcOffsetMs(metadataSource)
        val adjusted = applyOffsetMs(lrc, offsetMs)
        return ParsedLrc(
            lrc = adjusted,
            lengthSeconds = lengthSeconds,
            offsetMs = offsetMs,
            path = path,
        )
    }

    private fun durationDiff(parsed: ParsedLrc, targetDuration: Int): Int =
        if (targetDuration > 0 && parsed.lengthSeconds != null) {
            kotlin.math.abs(parsed.lengthSeconds - targetDuration)
        } else {
            Int.MAX_VALUE
        }

    private suspend fun fetchText(url: String, cookie: String?, userAgent: String?): String {
        val effectiveUa = userAgent?.takeIf { it.isNotBlank() } ?: DEFAULT_USER_AGENT
        val response = client.get(url) {
            header(HttpHeaders.UserAgent, effectiveUa)
            header(HttpHeaders.Accept, "text/html,application/xhtml+xml,text/plain;q=0.9,*/*;q=0.8")
            header(HttpHeaders.AcceptLanguage, Locale.getDefault().toLanguageTag() + ",en;q=0.9")
            header(HttpHeaders.Referrer, "$BASE_URL/")
            if (!cookie.isNullOrBlank()) {
                header(HttpHeaders.Cookie, cookie)
            }
        }
        val body = response.bodyAsText()
        val cookieKeys = cookie.orEmpty()
            .split(";")
            .mapNotNull { it.trim().substringBefore("=", missingDelimiterValue = "").takeIf(String::isNotBlank) }
            .joinToString(",")
        Timber.tag("Lyricsify").d(
            "GET %s -> %d (%d chars) cookies=[%s] customUa=%s",
            url,
            response.status.value,
            body.length,
            cookieKeys,
            !userAgent.isNullOrBlank(),
        )
        detectVerificationChallenge(response.status.value, body)?.let { reason ->
            throw CloudflareVerificationRequiredException(reason)
        }
        return body
    }

    suspend fun getLyrics(
        title: String,
        artist: String,
        duration: Int,
        cookie: String? = null,
        userAgent: String? = null,
    ): Result<String> = runCatching {
        val cleanedTitle = cleanTitle(title)
        val primaryArtist = artist.split(",", "&", "feat.", "ft.", ignoreCase = true, limit = 2).first().trim()
        val query = URLEncoder.encode("$primaryArtist $cleanedTitle".trim(), "UTF-8")
        val searchHtml = fetchText("$BASE_URL/search?q=$query", cookie, userAgent)

        val normTitle = normalize(cleanedTitle)
        val normArtist = normalize(primaryArtist)

        val candidates = lyricLinkRegex.findAll(searchHtml)
            .map { it.groupValues[1] }
            .filter { it.count { ch -> ch == '/' } >= 3 }
            .distinct()
            .sortedByDescending { scoreCandidatePath(it, normTitle, normArtist) }
            .take(5)
            .toList()

        if (candidates.isEmpty()) {
            throw Exception("Lyricsify: no search results")
        }

        val parsedResults = mutableListOf<ParsedLrc>()

        for (path in candidates) {
            val parsed = fetchCandidateLrc(path, cookie, userAgent)
            if (parsed == null) {
                Timber.tag("Lyricsify").d("No LRC extracted from %s", path)
                continue
            }

            val enhanced = isEnhancedLrc(parsed.lrc)
            val diff = durationDiff(parsed, duration)
            Timber.tag("Lyricsify").d(
                "Parsed %s -> enhanced=%s, lines=%d, len=%s (target=%d, diff=%s), offset=%dms",
                path,
                enhanced,
                parsed.lrc.lines().size,
                parsed.lengthSeconds?.toString() ?: "?",
                duration,
                if (diff == Int.MAX_VALUE) "?" else "${diff}s",
                parsed.offsetMs,
            )

            // Return immediately only when an enhanced match aligns closely with the track duration.
            if (enhanced && duration > 0 && diff <= 5) {
                return@runCatching normalizeEnhancedLrc(parsed.lrc)
            }
            parsedResults.add(parsed)
        }

        val best = parsedResults.sortedWith(
            compareBy<ParsedLrc>(
                { if (duration > 0 && durationDiff(it, duration) <= 15) 0 else 1 },
                { if (isEnhancedLrc(it.lrc)) 0 else 1 },
                { durationDiff(it, duration) },
            )
        ).firstOrNull()

        best?.let {
            if (isEnhancedLrc(it.lrc)) normalizeEnhancedLrc(it.lrc) else it.lrc
        } ?: throw Exception("Lyricsify: no synced (enhanced or LRC) lyrics found")
    }

    suspend fun getAllLyrics(
        title: String,
        artist: String,
        duration: Int,
        cookie: String? = null,
        userAgent: String? = null,
        callback: (String) -> Unit,
    ): Result<Unit> = runCatching {
        val cleanedTitle = cleanTitle(title)
        val primaryArtist = artist.split(",", "&", "feat.", "ft.", ignoreCase = true, limit = 2).first().trim()
        val query = URLEncoder.encode("$primaryArtist $cleanedTitle".trim(), "UTF-8")
        val searchHtml = fetchText("$BASE_URL/search?q=$query", cookie, userAgent)

        val normTitle = normalize(cleanedTitle)
        val normArtist = normalize(primaryArtist)

        val candidates = lyricLinkRegex.findAll(searchHtml)
            .map { it.groupValues[1] }
            .filter { it.count { ch -> ch == '/' } >= 3 }
            .distinct()
            .sortedByDescending { scoreCandidatePath(it, normTitle, normArtist) }
            .take(5)
            .toList()

        val parsedResults = candidates.mapNotNull { path ->
            fetchCandidateLrc(path, cookie, userAgent)
        }.sortedWith(
            compareBy<ParsedLrc>(
                { if (duration > 0 && durationDiff(it, duration) <= 15) 0 else 1 },
                { durationDiff(it, duration) },
                { if (isEnhancedLrc(it.lrc)) 0 else 1 },
            )
        )

        val emitted = HashSet<String>()

        for (parsed in parsedResults) {
            val lrc = parsed.lrc
            if (isEnhancedLrc(lrc)) {
                val enhanced = normalizeEnhancedLrc(lrc)
                if (emitted.add(enhanced)) callback(enhanced)
                val lineSynced = toLineSyncedLrc(enhanced)
                if (emitted.add(lineSynced)) callback(lineSynced)
            } else {
                if (emitted.add(lrc)) callback(lrc)
            }
        }
    }
}

