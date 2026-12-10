package com.emerald.music.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

class Prefs(context: Context) {

    private val sp = context.getSharedPreferences("emerald_prefs", Context.MODE_PRIVATE)

    private val _darkTheme = MutableStateFlow(sp.getBoolean(KEY_DARK, true))
    val darkTheme: StateFlow<Boolean> = _darkTheme

    private val _favourites = MutableStateFlow(
        sp.getStringSet(KEY_FAVS, emptySet())!!.mapNotNull { it.toLongOrNull() }.toSet()
    )
    val favourites: StateFlow<Set<Long>> = _favourites

    private val _sortMode = MutableStateFlow(sp.getString(KEY_SORT, "name") ?: "name")
    val sortMode: StateFlow<String> = _sortMode

    private val _language = MutableStateFlow(sp.getString(KEY_LANG, "system") ?: "system")
    val language: StateFlow<String> = _language

    private val _crossfadeMs = MutableStateFlow(sp.getInt(KEY_CROSSFADE, 0))
    val crossfadeMs: StateFlow<Int> = _crossfadeMs

    private val _playCounts = MutableStateFlow(loadCounts())
    val playCounts: StateFlow<Map<Long, Int>> = _playCounts

    private val _recent = MutableStateFlow(
        (sp.getString(KEY_RECENT, "") ?: "").split(",").mapNotNull { it.toLongOrNull() }
    )
    val recent: StateFlow<List<Long>> = _recent

    fun setDarkTheme(dark: Boolean) {
        sp.edit().putBoolean(KEY_DARK, dark).apply()
        _darkTheme.value = dark
    }

    fun setLanguage(lang: String) {
        sp.edit().putString(KEY_LANG, lang).apply()
        _language.value = lang
    }

    fun setSortMode(mode: String) {
        sp.edit().putString(KEY_SORT, mode).apply()
        _sortMode.value = mode
    }

    fun setCrossfade(ms: Int) {
        sp.edit().putInt(KEY_CROSSFADE, ms).apply()
        _crossfadeMs.value = ms
    }

    fun toggleFavourite(id: Long): Boolean {
        val current = _favourites.value.toMutableSet()
        val added = if (current.contains(id)) {
            current.remove(id)
            false
        } else {
            current.add(id)
            true
        }
        sp.edit().putStringSet(KEY_FAVS, current.map { it.toString() }.toSet()).apply()
        _favourites.value = current
        return added
    }

    fun isFavourite(id: Long): Boolean = _favourites.value.contains(id)

    fun recordPlay(id: Long) {
        val counts = _playCounts.value.toMutableMap()
        counts[id] = (counts[id] ?: 0) + 1
        val encoded = counts.entries.joinToString(",") { "${it.key}:${it.value}" }
        sp.edit().putString(KEY_COUNTS, encoded).apply()
        _playCounts.value = counts

        val recents = _recent.value.toMutableList()
        recents.remove(id)
        recents.add(0, id)
        while (recents.size > 60) recents.removeAt(recents.size - 1)
        sp.edit().putString(KEY_RECENT, recents.joinToString(",")).apply()
        _recent.value = recents
    }

    private fun loadCounts(): Map<Long, Int> {
        val raw = sp.getString(KEY_COUNTS, "") ?: ""
        if (raw.isBlank()) return emptyMap()
        return raw.split(",").mapNotNull { entry ->
            val parts = entry.split(":")
            val id = parts.getOrNull(0)?.toLongOrNull() ?: return@mapNotNull null
            val count = parts.getOrNull(1)?.toIntOrNull() ?: return@mapNotNull null
            id to count
        }.toMap()
    }

    companion object {
        private const val KEY_LANG = "language"
        private const val KEY_DARK = "dark_theme"
        private const val KEY_FAVS = "favourites"
        private const val KEY_SORT = "sort_mode"
        private const val KEY_CROSSFADE = "crossfade_ms"
        private const val KEY_COUNTS = "play_counts"
        private const val KEY_RECENT = "recent"
    }
}
