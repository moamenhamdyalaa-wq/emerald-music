package com.emerald.music.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.emerald.music.data.MusicRepository
import com.emerald.music.data.PlaylistStore
import com.emerald.music.data.Prefs
import com.emerald.music.data.Song

@Composable
fun DetailHeader(
    title: String,
    subtitle: String,
    artworkUri: String?,
    onBack: () -> Unit,
    onPlayAll: () -> Unit,
    onShuffle: (() -> Unit)? = null
) {
    Column(modifier = Modifier.fillMaxWidth().padding(20.dp)) {
        IconButton(onClick = onBack, modifier = Modifier.size(36.dp)) {
            Icon(Icons.Rounded.ArrowBack, contentDescription = s("Back"), tint = MaterialTheme.colorScheme.onBackground)
        }
        Spacer(Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Artwork(uri = artworkUri, modifier = Modifier.size(120.dp), corner = 28.dp, iconSize = 40.dp)
            Spacer(Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    title,
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2
                )
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(Brush.linearGradient(listOf(Emerald, EmeraldDeep)))
                            .clickable { onPlayAll() }
                            .padding(horizontal = 18.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = Color.Black, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(s("Play"), style = MaterialTheme.typography.titleSmall, color = Color.Black)
                    }
                    if (onShuffle != null) {
                        Row(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.08f))
                                .clickable { onShuffle() }
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.Shuffle, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(s("Shuffle"), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onBackground)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AlbumDetailScreen(
    repo: MusicRepository,
    albumId: Long,
    prefs: Prefs,
    currentMediaId: String,
    onBack: () -> Unit,
    onPlaySongs: (List<Song>, Int) -> Unit,
    bottomPadding: PaddingValues
) {
    val songs = repo.songsOfAlbum(albumId)
    val favs by prefs.favourites.collectAsState()
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = bottomPadding.calculateBottomPadding() + 24.dp)
    ) {
        item {
            DetailHeader(
                title = songs.firstOrNull()?.album ?: s("Album"),
                subtitle = (songs.firstOrNull()?.artist ?: "") + " · " + songsText(songs.size),
                artworkUri = songs.firstOrNull()?.artworkUri?.toString(),
                onBack = onBack,
                onPlayAll = { onPlaySongs(songs, 0) },
                onShuffle = {
                    val shuffled = songs.shuffled()
                    onPlaySongs(shuffled, 0)
                }
            )
        }
        items(songs) { song ->
            SongRow(
                song = song,
                isPlaying = song.id.toString() == currentMediaId,
                onPlay = { onPlaySongs(songs, songs.indexOf(song)) },
                trailing = {
                    IconButton(onClick = { prefs.toggleFavourite(song.id) }) {
                        Text(
                            text = if (favs.contains(song.id)) "♥" else "♡",
                            color = if (favs.contains(song.id)) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            )
        }
    }
}

@Composable
fun ArtistDetailScreen(
    repo: MusicRepository,
    artistName: String,
    prefs: Prefs,
    currentMediaId: String,
    onBack: () -> Unit,
    onPlaySongs: (List<Song>, Int) -> Unit,
    bottomPadding: PaddingValues
) {
    val songs = repo.songsOfArtist(artistName)
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = bottomPadding.calculateBottomPadding() + 24.dp)
    ) {
        item {
            DetailHeader(
                title = artistName,
                subtitle = songsText(songs.size),
                artworkUri = songs.firstOrNull()?.artworkUri?.toString(),
                onBack = onBack,
                onPlayAll = { onPlaySongs(songs, 0) },
                onShuffle = { onPlaySongs(songs.shuffled(), 0) }
            )
        }
        items(songs) { song ->
            SongRow(
                song = song,
                isPlaying = song.id.toString() == currentMediaId,
                onPlay = { onPlaySongs(songs, songs.indexOf(song)) }
            )
        }
    }
}

@Composable
fun FolderDetailScreen(
    repo: MusicRepository,
    path: String,
    currentMediaId: String,
    onBack: () -> Unit,
    onPlaySongs: (List<Song>, Int) -> Unit,
    bottomPadding: PaddingValues
) {
    val songs = repo.songsOfFolder(path)
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = bottomPadding.calculateBottomPadding() + 24.dp)
    ) {
        item {
            DetailHeader(
                title = songs.firstOrNull()?.folderName ?: s("Folder"),
                subtitle = songsText(songs.size) + " · $path",
                artworkUri = songs.firstOrNull()?.artworkUri?.toString(),
                onBack = onBack,
                onPlayAll = { onPlaySongs(songs, 0) },
                onShuffle = { onPlaySongs(songs.shuffled(), 0) }
            )
        }
        items(songs) { song ->
            SongRow(
                song = song,
                isPlaying = song.id.toString() == currentMediaId,
                onPlay = { onPlaySongs(songs, songs.indexOf(song)) }
            )
        }
    }
}

@Composable
fun PlaylistDetailScreen(
    repo: MusicRepository,
    playlists: PlaylistStore,
    playlistId: String,
    currentMediaId: String,
    onBack: () -> Unit,
    onPlaySongs: (List<Song>, Int) -> Unit,
    bottomPadding: PaddingValues
) {
    val all by playlists.playlists.collectAsState()
    val playlist = all.firstOrNull { it.id == playlistId }
    val songs = playlist?.let { repo.songsByIds(it.songIds) } ?: emptyList()
    var showRename by remember { mutableStateOf(false) }
    var nameDraft by remember { mutableStateOf("") }

    if (playlist == null) {
        EmptyState(s("Playlist not found"), s("It may have been deleted."))
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = bottomPadding.calculateBottomPadding() + 24.dp)
    ) {
        item {
            DetailHeader(
                title = playlist.name,
                subtitle = songsText(songs.size),
                artworkUri = playlist.coverUri ?: songs.firstOrNull()?.artworkUri?.toString(),
                onBack = onBack,
                onPlayAll = { onPlaySongs(songs, 0) },
                onShuffle = { onPlaySongs(songs.shuffled(), 0) }
            )
        }
        item {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TextButton(onClick = {
                    nameDraft = playlist.name
                    showRename = true
                }) { Text(s("Rename")) }
                TextButton(onClick = { playlists.delete(playlist.id); onBack() }) { Text(s("Delete")) }
            }
        }
        if (songs.isEmpty()) {
            item { EmptyState(s("Empty playlist"), s("Long-press a song in your library to add it here.")) }
        }
        items(songs) { song ->
            val index = songs.indexOf(song)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(modifier = Modifier.weight(1f)) {
                    SongRow(
                        song = song,
                        isPlaying = song.id.toString() == currentMediaId,
                        onPlay = { onPlaySongs(songs, index) }
                    )
                }
                IconButton(onClick = {
                    if (index > 0) playlists.moveSong(playlist.id, index, index - 1)
                }) {
                    Icon(Icons.Rounded.ArrowUpward, contentDescription = s("Move up"), tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                }
                IconButton(onClick = {
                    if (index < songs.size - 1) playlists.moveSong(playlist.id, index, index + 1)
                }) {
                    Icon(Icons.Rounded.ArrowDownward, contentDescription = s("Move down"), tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                }
                IconButton(onClick = { playlists.removeSong(playlist.id, song.id) }) {
                    Icon(Icons.Rounded.Delete, contentDescription = s("Remove"), tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                }
            }
        }
    }

    if (showRename) {
        AlertDialog(
            onDismissRequest = { showRename = false },
            title = { Text(s("Rename playlist")) },
            text = {
                OutlinedTextField(
                    value = nameDraft,
                    onValueChange = { nameDraft = it },
                    singleLine = true
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    if (nameDraft.isNotBlank()) playlists.rename(playlist.id, nameDraft.trim())
                    showRename = false
                }) { Text(s("Save")) }
            },
            dismissButton = { TextButton(onClick = { showRename = false }) { Text(s("Cancel")) } }
        )
    }
}
