/**
 * vivimusic Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.music.vivi.viewmodels

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.music.innertube.YouTube
import com.music.innertube.models.Artist
import com.music.innertube.models.PlaylistItem
import com.music.innertube.models.SongItem
import com.music.innertube.pages.ChartsPage
import com.music.vivi.constants.SYSTEM_DEFAULT
import com.music.vivi.constants.SuggestionCountryKey
import com.music.vivi.utils.dataStore
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.Locale
import javax.inject.Inject

@HiltViewModel
class ChartsViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
) : ViewModel() {
    private val _chartsPage = MutableStateFlow<ChartsPage?>(null)
    val chartsPage = _chartsPage.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading = _isLoading.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error = _error.asStateFlow()

    private var currentCountryCode: String? = null
    private var loadJob: Job? = null

    init {
        viewModelScope.launch {
            context.dataStore.data
                .map { it[SuggestionCountryKey] ?: SYSTEM_DEFAULT }
                .distinctUntilChanged()
                .collect { pref ->
                    val resolved = if (pref == SYSTEM_DEFAULT) {
                        Locale.getDefault().country
                    } else {
                        pref
                    }
                    currentCountryCode = resolved
                    loadCharts(resolved)
                }
        }
    }

    fun loadCharts(countryCode: String? = currentCountryCode) {
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            val cacheKey = (countryCode?.takeIf { it.isNotBlank() } ?: "DEFAULT").uppercase()
            val cached = withContext(Dispatchers.IO) { readChartsCache(cacheKey) }
            if (cached != null) {
                _chartsPage.value = cached
                _isLoading.value = false
            } else {
                _isLoading.value = true
            }
            _error.value = null

            YouTube.getChartsPage(countryCode = countryCode, resolveAudioArt = false)
                .onSuccess { page ->
                    _chartsPage.value = page
                    _isLoading.value = false
                    withContext(Dispatchers.IO) { writeChartsCache(cacheKey, page) }

                    // Upgrade thumbnails to square album art in the background without blocking UI.
                    val firstSection = page.sections.firstOrNull()
                    val rawSongs = firstSection?.items?.filterIsInstance<SongItem>().orEmpty()
                    if (rawSongs.isNotEmpty()) {
                        val resolvedSongs = runCatching { YouTube.resolveChartAudioArt(rawSongs) }.getOrNull()
                        if (resolvedSongs != null && resolvedSongs.isNotEmpty()) {
                            val updatedPage = page.copy(
                                sections = listOf(firstSection!!.copy(items = resolvedSongs)) + page.sections.drop(1)
                            )
                            _chartsPage.value = updatedPage
                            withContext(Dispatchers.IO) { writeChartsCache(cacheKey, updatedPage) }
                        }
                    }
                }
                .onFailure { e ->
                    if (_chartsPage.value == null) {
                        _error.value = "Failed to load charts: ${e.message}"
                    }
                    _isLoading.value = false
                }
        }
    }

    private fun cacheFile(countryKey: String) = File(context.cacheDir, "charts_cache_$countryKey.json")

    private fun readChartsCache(countryKey: String): ChartsPage? = runCatching {
        val file = cacheFile(countryKey)
        if (!file.exists()) return null
        val root = JSONObject(file.readText())
        val sectionsJson = root.getJSONArray("sections")
        val sections = buildList {
            for (i in 0 until sectionsJson.length()) {
                val sec = sectionsJson.getJSONObject(i)
                val title = sec.getString("title")
                val chartType = ChartsPage.ChartType.valueOf(sec.getString("chartType"))
                val itemsJson = sec.getJSONArray("items")
                val items = buildList {
                    for (j in 0 until itemsJson.length()) {
                        val obj = itemsJson.getJSONObject(j)
                        when (obj.getString("kind")) {
                            "song" -> {
                                val artistsJson = obj.getJSONArray("artists")
                                val artists = (0 until artistsJson.length()).map { k ->
                                    Artist(name = artistsJson.getString(k), id = null)
                                }
                                add(
                                    SongItem(
                                        id = obj.getString("id"),
                                        title = obj.getString("title"),
                                        artists = artists,
                                        thumbnail = obj.getString("thumbnail"),
                                        explicit = obj.optBoolean("explicit", false),
                                    )
                                )
                            }
                            "playlist" -> {
                                val authorName = obj.optString("author").takeIf { it.isNotEmpty() }
                                add(
                                    PlaylistItem(
                                        id = obj.getString("id"),
                                        title = obj.getString("title"),
                                        author = authorName?.let { Artist(name = it, id = null) },
                                        songCountText = obj.optString("songCountText").takeIf { it.isNotEmpty() },
                                        thumbnail = obj.optString("thumbnail").takeIf { it.isNotEmpty() },
                                        playEndpoint = null,
                                        shuffleEndpoint = null,
                                        radioEndpoint = null,
                                    )
                                )
                            }
                        }
                    }
                }
                if (items.isNotEmpty()) {
                    add(ChartsPage.ChartSection(title = title, items = items, chartType = chartType))
                }
            }
        }
        if (sections.isEmpty()) null else ChartsPage(sections = sections, continuation = null)
    }.getOrNull()

    private fun writeChartsCache(countryKey: String, page: ChartsPage) {
        runCatching {
            val sectionsJson = JSONArray()
            page.sections.forEach { section ->
                val itemsJson = JSONArray()
                section.items.forEach { item ->
                    when (item) {
                        is SongItem -> itemsJson.put(
                            JSONObject().apply {
                                put("kind", "song")
                                put("id", item.id)
                                put("title", item.title)
                                put("thumbnail", item.thumbnail)
                                put("explicit", item.explicit)
                                put("artists", JSONArray(item.artists.map { it.name }))
                            }
                        )
                        is PlaylistItem -> itemsJson.put(
                            JSONObject().apply {
                                put("kind", "playlist")
                                put("id", item.id)
                                put("title", item.title)
                                put("author", item.author?.name ?: "")
                                put("songCountText", item.songCountText ?: "")
                                put("thumbnail", item.thumbnail ?: "")
                            }
                        )
                        else -> {}
                    }
                }
                if (itemsJson.length() > 0) {
                    sectionsJson.put(
                        JSONObject().apply {
                            put("title", section.title)
                            put("chartType", section.chartType.name)
                            put("items", itemsJson)
                        }
                    )
                }
            }
            cacheFile(countryKey).writeText(JSONObject().put("sections", sectionsJson).toString())
        }
    }

    fun loadMore() {
        viewModelScope.launch {
            _chartsPage.value?.continuation?.let { continuation ->
                _isLoading.value = true
                YouTube.getChartsPage(continuation)
                    .onSuccess { newPage ->
                        _chartsPage.value = _chartsPage.value?.copy(
                            sections = _chartsPage.value?.sections.orEmpty() + newPage.sections,
                            continuation = newPage.continuation
                        )
                    }
                    .onFailure { e ->
                        _error.value = "Failed to load more: ${e.message}"
                    }
                _isLoading.value = false
            }
        }
    }
}
