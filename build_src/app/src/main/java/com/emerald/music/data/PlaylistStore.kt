package com.emerald.music.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

class PlaylistStore(context: Context) {

    private val sp = context.getSharedPreferences("emerald_playlists", Context.MODE_PRIVATE)

    private val _playlists = MutableStateFlow(load())
    val playlists: StateFlow<List<Playlist>> = _playlists

    private fun load(): List<Playlist> {
        val raw = sp.getString(KEY, null) ?: return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            (0 until array.length()).mapNotNull { index ->
                val obj = array.optJSONObject(index) ?: return@mapNotNull null
                val ids = mutableListOf<Long>()
                val idsArray = obj.optJSONArray("ids") ?: JSONArray()
                for (i in 0 until idsArray.length()) ids.add(idsArray.optLong(i))
                Playlist(
                    id = obj.optString("id", UUID.randomUUID().toString()),
                    name = obj.optString("name", "Playlist"),
                    songIds = ids,
                    coverUri = obj.optString("cover", "").ifBlank { null }
                )
            }
        }.getOrDefault(emptyList())
    }

    private fun persist(list: List<Playlist>) {
        val array = JSONArray()
        list.forEach { playlist ->
            val obj = JSONObject()
            obj.put("id", playlist.id)
            obj.put("name", playlist.name)
            obj.put("cover", playlist.coverUri ?: "")
            val ids = JSONArray()
            playlist.songIds.forEach { ids.put(it) }
            obj.put("ids", ids)
            array.put(obj)
        }
        sp.edit().putString(KEY, array.toString()).apply()
        _playlists.value = list
    }

    fun create(name: String): Playlist {
        val playlist = Playlist(UUID.randomUUID().toString(), name, emptyList())
        persist(_playlists.value + playlist)
        return playlist
    }

    fun rename(id: String, name: String) {
        persist(_playlists.value.map { if (it.id == id) it.copy(name = name) else it })
    }

    fun delete(id: String) {
        persist(_playlists.value.filterNot { it.id == id })
    }

    fun addSongs(id: String, songIds: List<Long>) {
        persist(_playlists.value.map { playlist ->
            if (playlist.id != id) playlist
            else playlist.copy(songIds = (playlist.songIds + songIds).distinct())
        })
    }

    fun removeSong(id: String, songId: Long) {
        persist(_playlists.value.map { playlist ->
            if (playlist.id != id) playlist else playlist.copy(songIds = playlist.songIds - songId)
        })
    }

    fun moveSong(id: String, from: Int, to: Int) {
        persist(_playlists.value.map { playlist ->
            if (playlist.id != id) playlist else {
                val ids = playlist.songIds.toMutableList()
                if (from !in ids.indices) return@map playlist
                val item = ids.removeAt(from)
                ids.add(to.coerceIn(0, ids.size), item)
                playlist.copy(songIds = ids)
            }
        })
    }

    fun setCover(id: String, uri: String?) {
        persist(_playlists.value.map { if (it.id == id) it.copy(coverUri = uri) else it })
    }

    fun get(id: String): Playlist? = _playlists.value.firstOrNull { it.id == id }

    companion object {
        private const val KEY = "playlists_json"
    }
}
