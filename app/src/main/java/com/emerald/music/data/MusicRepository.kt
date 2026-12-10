package com.emerald.music.data

import android.content.ContentUris
import android.content.Context
import android.provider.MediaStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.withContext

class MusicRepository(private val context: Context) {

    private val _songs = MutableStateFlow<List<Song>>(emptyList())
    val songs: StateFlow<List<Song>> = _songs

    private val _scanning = MutableStateFlow(false)
    val scanning: StateFlow<Boolean> = _scanning

    private val _lastScanCount = MutableStateFlow(-1)
    val lastScanCount: StateFlow<Int> = _lastScanCount

    @androidx.annotation.VisibleForTesting
    fun seedForTest(list: List<Song>) {
        _songs.value = list
    }

    suspend fun scan(): Int = withContext(Dispatchers.IO) {
        _scanning.value = true
        val result = runCatching { queryLibrary() }.getOrDefault(emptyList())
        _songs.value = result
        _lastScanCount.value = result.size
        _scanning.value = false
        result.size
    }

    private fun queryLibrary(): List<Song> {
        val collected = mutableListOf<Song>()
        collected.addAll(query(isMusicOnly = true))
        if (collected.isEmpty()) collected.addAll(query(isMusicOnly = false))
        return collected
            .filter { it.duration > 15_000 || it.size > 400_000 }
            .distinctBy { it.id }
            .sortedBy { it.title.lowercase() }
    }

    private fun query(isMusicOnly: Boolean): List<Song> {
        val projection = arrayOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.ARTIST,
            MediaStore.Audio.Media.ALBUM,
            MediaStore.Audio.Media.ALBUM_ID,
            MediaStore.Audio.Media.DURATION,
            MediaStore.Audio.Media.DATA,
            MediaStore.Audio.Media.DATE_ADDED,
            MediaStore.Audio.Media.TRACK,
            MediaStore.Audio.Media.MIME_TYPE,
            MediaStore.Audio.Media.BITRATE,
            MediaStore.Audio.Media.SIZE
        )
        val selection = if (isMusicOnly) "${MediaStore.Audio.Media.IS_MUSIC} != 0" else null
        val list = mutableListOf<Song>()
        runCatching {
            context.contentResolver.query(
                MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                projection,
                selection,
                null,
                "${MediaStore.Audio.Media.TITLE} COLLATE NOCASE ASC"
            )?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
                val titleCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
                val artistCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
                val albumCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
                val albumIdCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM_ID)
                val durationCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
                val dataCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DATA)
                val dateCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DATE_ADDED)
                val trackCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TRACK)
                val mimeCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.MIME_TYPE)
                val bitrateCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.BITRATE)
                val sizeCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.SIZE)

                while (cursor.moveToNext()) {
                    val id = cursor.getLong(idCol)
                    val artist = cursor.getString(artistCol) ?: "Unknown artist"
                    list.add(
                        Song(
                            id = id,
                            title = cursor.getString(titleCol) ?: "Unknown title",
                            artist = if (artist == "<unknown>") "Unknown artist" else artist,
                            album = cursor.getString(albumCol) ?: "Unknown album",
                            albumId = cursor.getLong(albumIdCol),
                            duration = cursor.getLong(durationCol),
                            uri = ContentUris.withAppendedId(
                                MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, id
                            ).toString(),
                            path = cursor.getString(dataCol) ?: "",
                            dateAdded = cursor.getLong(dateCol),
                            trackNumber = cursor.getInt(trackCol),
                            mimeType = cursor.getString(mimeCol) ?: "",
                            bitrate = cursor.getInt(bitrateCol),
                            size = cursor.getLong(sizeCol)
                        )
                    )
                }
            }
        }
        return list
    }

    fun albums(): List<Album> = _songs.value
        .groupBy { it.albumId }
        .map { (albumId, tracks) ->
            Album(
                id = albumId,
                name = tracks.first().album,
                artist = tracks.first().artist,
                songCount = tracks.size
            )
        }
        .sortedBy { it.name.lowercase() }

    fun artists(): List<Artist> = _songs.value
        .groupBy { it.artist }
        .map { (name, tracks) ->
            Artist(
                name = name,
                songCount = tracks.size,
                albumCount = tracks.map { it.albumId }.distinct().size
            )
        }
        .sortedBy { it.name.lowercase() }

    fun folders(): List<FolderItem> = _songs.value
        .groupBy { it.folder }
        .map { (path, tracks) ->
            FolderItem(
                path = path,
                name = tracks.first().folderName,
                songCount = tracks.size
            )
        }
        .sortedBy { it.name.lowercase() }

    fun songsOfAlbum(albumId: Long): List<Song> = _songs.value
        .filter { it.albumId == albumId }
        .sortedWith(compareBy({ it.trackNumber }, { it.title.lowercase() }))

    fun songsOfArtist(artist: String): List<Song> = _songs.value
        .filter { it.artist == artist }
        .sortedBy { it.title.lowercase() }

    fun songsOfFolder(path: String): List<Song> = _songs.value
        .filter { it.folder == path }
        .sortedBy { it.title.lowercase() }

    fun songsByIds(ids: List<Long>): List<Song> {
        val map = _songs.value.associateBy { it.id }
        return ids.mapNotNull { map[it] }
    }

    fun songById(id: Long): Song? = _songs.value.firstOrNull { it.id == id }

    fun search(query: String): List<Song> {
        val q = query.trim().lowercase()
        if (q.isEmpty()) return emptyList()
        return _songs.value.filter {
            it.title.lowercase().contains(q) ||
                it.artist.lowercase().contains(q) ||
                it.album.lowercase().contains(q) ||
                it.folderName.lowercase().contains(q)
        }
    }

    fun sorted(mode: String): List<Song> = when (mode) {
        "artist" -> _songs.value.sortedWith(compareBy({ it.artist.lowercase() }, { it.title.lowercase() }))
        "album" -> _songs.value.sortedWith(compareBy({ it.album.lowercase() }, { it.trackNumber }))
        "date" -> _songs.value.sortedByDescending { it.dateAdded }
        "duration" -> _songs.value.sortedByDescending { it.duration }
        else -> _songs.value.sortedBy { it.title.lowercase() }
    }

    fun recentlyAdded(limit: Int = 20): List<Song> =
        _songs.value.sortedByDescending { it.dateAdded }.take(limit)

    fun totalDurationMs(): Long = _songs.value.sumOf { it.duration }
}
