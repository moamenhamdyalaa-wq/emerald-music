package com.emerald.music.ui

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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Sort
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.emerald.music.data.MusicRepository
import com.emerald.music.data.PlaylistStore
import com.emerald.music.data.Prefs
import com.emerald.music.data.Song

private val TAB_KEYS = listOf("Songs", "Albums", "Artists", "Folders", "Playlists", "Favourites")

@Composable
fun LibraryScreen(
    repo: MusicRepository,
    prefs: Prefs,
    playlists: PlaylistStore,
    currentMediaId: String,
    initialTab: Int = 0,
    onPlaySongs: (List<Song>, Int) -> Unit,
    onOpenAlbum: (Long) -> Unit,
    onOpenArtist: (String) -> Unit,
    onOpenFolder: (String) -> Unit,
    onOpenPlaylist: (String) -> Unit,
    onCreatePlaylist: (String) -> Unit,
    bottomPadding: PaddingValues
) {
    val songs by repo.songs.collectAsState()
    val favs by prefs.favourites.collectAsState()
    val tabs = TAB_KEYS.map { s(it) }
    val sortMode by prefs.sortMode.collectAsState()
    val userPlaylists by playlists.playlists.collectAsState()

    var tab by remember { mutableStateOf(initialTab) }
    var query by remember { mutableStateOf("") }
    var showSort by remember { mutableStateOf(false) }
    var actionSong by remember { mutableStateOf<Song?>(null) }
    var newPlaylistDialog by remember { mutableStateOf(false) }
    var newPlaylistName by remember { mutableStateOf("") }

    val filtered = remember(songs, query, sortMode) {
        val base = if (query.isBlank()) repo.sorted(sortMode) else repo.search(query)
        base
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Text(
            text = s("Library"),
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.padding(start = 20.dp, top = 18.dp, end = 20.dp, bottom = 8.dp)
        )

        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            placeholder = { Text(s("Search songs, artists, albums")) },
            singleLine = true,
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
        )

        LazyRow(
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(tabs.size) { index ->
                val selected = tab == index
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .clickable { tab = index }
                        .padding(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = tabs[index],
                        style = MaterialTheme.typography.titleSmall,
                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        if (tab == 0) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = songsText(filtered.size),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )
                Box {
                    IconButton(onClick = { showSort = true }) {
                        Icon(Icons.Rounded.Sort, contentDescription = s("Sort"), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    DropdownMenu(expanded = showSort, onDismissRequest = { showSort = false }) {
                        listOf("name" to s("Name"), "artist" to s("Artist"), "album" to s("Album"), "date" to s("Date added"), "duration" to s("Duration"))
                            .forEach { (key, label) ->
                                DropdownMenuItem(
                                    text = { Text(if (sortMode == key) "✓ $label" else label) },
                                    onClick = {
                                        prefs.setSortMode(key)
                                        showSort = false
                                    }
                                )
                            }
                    }
                }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = bottomPadding.calculateBottomPadding() + 20.dp)
        ) {
            when (tab) {
                0 -> items(filtered) { song ->
                    SongRow(
                        song = song,
                        isPlaying = song.id.toString() == currentMediaId,
                        onPlay = { onPlaySongs(filtered, filtered.indexOf(song)) },
                        onMore = { actionSong = song },
                        trailing = {
                            IconButton(onClick = { prefs.toggleFavourite(song.id) }) {
                                Icon(
                                    imageVector = if (favs.contains(song.id)) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                    contentDescription = s("Favourite"),
                                    tint = if (favs.contains(song.id)) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    )
                }

                1 -> items(repo.albums()) { album ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenAlbum(album.id) }
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Artwork(uri = album.artworkUri.toString(), modifier = Modifier.size(56.dp), corner = 16.dp)
                        Spacer(Modifier.width(14.dp))
                        Column {
                            Text(album.name, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onBackground, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(album.artist + " · " + songsText(album.songCount), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }

                2 -> items(repo.artists()) { artist ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenArtist(artist.name) }
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Artwork(
                            uri = songs.firstOrNull { it.artist == artist.name }?.artworkUri?.toString(),
                            modifier = Modifier.size(52.dp),
                            corner = 26.dp
                        )
                        Spacer(Modifier.width(14.dp))
                        Column {
                            Text(artist.name, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onBackground)
                            Text(albumsText(artist.albumCount) + " · " + songsText(artist.songCount), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }

                3 -> items(repo.folders()) { folder ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenFolder(folder.path) }
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .padding(0.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Artwork(uri = null, modifier = Modifier.size(48.dp), corner = 16.dp, iconSize = 20.dp)
                        }
                        Spacer(Modifier.width(14.dp))
                        Column {
                            Text(folder.name, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onBackground)
                            Text(songsText(folder.songCount), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }

                4 -> {
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { newPlaylistDialog = true }
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("+  New playlist", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                    items(userPlaylists) { playlist ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpenPlaylist(playlist.id) }
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Artwork(uri = playlist.coverUri, modifier = Modifier.size(52.dp), corner = 16.dp)
                            Spacer(Modifier.width(14.dp))
                            Column {
                                Text(playlist.name, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onBackground)
                                Text(songsText(playlist.songIds.size), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }

                else -> {
                    val favourites = songs.filter { favs.contains(it.id) }
                    if (favourites.isEmpty()) {
                        item { EmptyState(s("No favourites yet"), s("Tap the heart on any song to keep it here.")) }
                    }
                    items(favourites) { song ->
                        SongRow(
                            song = song,
                            isPlaying = song.id.toString() == currentMediaId,
                            onPlay = { onPlaySongs(favourites, favourites.indexOf(song)) },
                            onMore = { actionSong = song },
                            trailing = {
                                IconButton(onClick = { prefs.toggleFavourite(song.id) }) {
                                    Icon(Icons.Rounded.Favorite, contentDescription = s("Favourite"), tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                                }
                            }
                        )
                    }
                }
            }
        }
    }

    actionSong?.let { song ->
        AlertDialog(
            onDismissRequest = { actionSong = null },
            title = { Text(song.title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
            text = {
                Column {
                    Text(s("Play next"), modifier = Modifier.fillMaxWidth().clickable {
                        onPlaySongs(listOf(song), 0)
                        actionSong = null
                    }.padding(vertical = 12.dp))
                    Text(s("Add to queue"), modifier = Modifier.fillMaxWidth().clickable {
                        addToQueue(song)
                        actionSong = null
                    }.padding(vertical = 12.dp))
                    Text(
                        if (favs.contains(song.id)) s("Remove from favourites") else s("Add to favourites"),
                        modifier = Modifier.fillMaxWidth().clickable {
                            prefs.toggleFavourite(song.id)
                            actionSong = null
                        }.padding(vertical = 12.dp)
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { actionSong = null }) { Text(s("Close")) }
            }
        )
    }

    if (newPlaylistDialog) {
        AlertDialog(
            onDismissRequest = { newPlaylistDialog = false },
            title = { Text(s("New playlist")) },
            text = {
                OutlinedTextField(
                    value = newPlaylistName,
                    onValueChange = { newPlaylistName = it },
                    singleLine = true,
                    placeholder = { Text(s("Playlist name")) }
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    if (newPlaylistName.isNotBlank()) onCreatePlaylist(newPlaylistName.trim())
                    newPlaylistName = ""
                    newPlaylistDialog = false
                }) { Text(s("Create")) }
            },
            dismissButton = {
                TextButton(onClick = { newPlaylistDialog = false }) { Text(s("Cancel")) }
            }
        )
    }
}

private fun addToQueue(song: Song) {
    com.emerald.music.playback.PlayerManager.addToQueue(listOf(song))
}
