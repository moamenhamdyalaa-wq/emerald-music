package com.emerald.music.data

import android.net.Uri

data class Song(
    val id: Long,
    val title: String,
    val artist: String,
    val album: String,
    val albumId: Long,
    val duration: Long,
    val uri: String,
    val path: String,
    val dateAdded: Long,
    val trackNumber: Int,
    val mimeType: String,
    val bitrate: Int,
    val size: Long
) {
    val folder: String get() = path.substringBeforeLast('/', "")
    val folderName: String get() = folder.substringAfterLast('/').ifBlank { "Storage" }
    val extension: String get() = path.substringAfterLast('.', "").uppercase().ifBlank { "AUDIO" }
    val qualityLabel: String
        get() {
            val kbps = if (bitrate > 0) bitrate / 1000 else 0
            return if (kbps > 0) "${extension.uppercase()} · ${kbps} kbps" else extension.uppercase()
        }
    val artworkUri: Uri get() = Uri.parse("content://media/external/audio/albumart/$albumId")
}

data class Album(
    val id: Long,
    val name: String,
    val artist: String,
    val songCount: Int,
    val year: String = ""
) {
    val artworkUri: Uri get() = Uri.parse("content://media/external/audio/albumart/$id")
}

data class Artist(val name: String, val songCount: Int, val albumCount: Int)

data class FolderItem(val path: String, val name: String, val songCount: Int)

data class Playlist(
    val id: String,
    val name: String,
    val songIds: List<Long>,
    val coverUri: String? = null,
    val isSmart: Boolean = false
)
