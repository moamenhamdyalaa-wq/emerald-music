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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.PlaylistPlay
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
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
fun HomeScreen(
    repo: MusicRepository,
    prefs: Prefs,
    playlists: PlaylistStore,
    onPlaySongs: (List<Song>, Int) -> Unit,
    onOpenAlbum: (Long) -> Unit,
    onOpenPlaylist: (String) -> Unit,
    onOpenFavourites: () -> Unit,
    onOpenPlaylists: () -> Unit,
    onOpenFolders: () -> Unit,
    onOpenEqualizer: () -> Unit,
    onOpenSearch: () -> Unit,
    onOpenSettings: () -> Unit,
    bottomPadding: PaddingValues
) {
    val songs by repo.songs.collectAsState()
    val recentIds by prefs.recent.collectAsState()
    val counts by prefs.playCounts.collectAsState()
    val userPlaylists by playlists.playlists.collectAsState()

    val recentSongs = recentIds.mapNotNull { id -> songs.firstOrNull { it.id == id } }.take(12)
    val mostPlayed = counts.entries
        .sortedByDescending { it.value }
        .mapNotNull { entry -> songs.firstOrNull { it.id == entry.key } }
        .take(12)
    val recentlyAdded = songs.sortedByDescending { it.dateAdded }.take(6)
    val albums = songs.groupBy { it.albumId }.entries.take(12).map { (albumId, tracks) ->
        Triple(albumId, tracks.first().album, tracks.first())
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = bottomPadding.calculateBottomPadding() + 24.dp)
    ) {
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp, end = 8.dp, top = 18.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = s("Emerald Music"),
                        style = MaterialTheme.typography.displaySmall,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = if (arabic()) "أهلاً بيك · ${songs.size} أغنية في مكتبتك" else "Welcome · " + songsText(songs.size) + " in your library",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onOpenSearch) {
                    Icon(Icons.Rounded.Search, contentDescription = s("Search"), tint = MaterialTheme.colorScheme.onBackground)
                }
                IconButton(onClick = onOpenSettings) {
                    Icon(Icons.Rounded.Settings, contentDescription = s("Settings"), tint = MaterialTheme.colorScheme.onBackground)
                }
            }
        }

        item {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item { IconPill(Icons.Rounded.Favorite, s("Favourites"), onOpenFavourites) }
                item { IconPill(Icons.Rounded.PlaylistPlay, s("Playlists"), onOpenPlaylists) }
                item { IconPill(Icons.Rounded.Folder, s("Folders"), onOpenFolders) }
                item { IconPill(Icons.Rounded.Equalizer, s("Equalizer"), onOpenEqualizer) }
            }
        }

        if (songs.isEmpty()) {
            item {
                EmptyState(
                    title = s("No music yet"),
                    subtitle = s("Copy songs to your phone and pull to rescan from Settings."),
                    padding = PaddingValues(32.dp)
                )
            }
        }

        if (recentSongs.isNotEmpty()) {
            item { SectionTitle(s("Recently played"), s("Play all")) { onPlaySongs(recentSongs, 0) } }
            item {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    items(recentSongs) { song ->
                        AlbumCard(
                            title = song.title,
                            subtitle = song.artist,
                            artworkUri = song.artworkUri.toString(),
                            onClick = { onPlaySongs(recentSongs, recentSongs.indexOf(song)) }
                        )
                    }
                }
            }
        }

        if (mostPlayed.isNotEmpty()) {
            item { SectionTitle(s("Most played")) }
            item {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    items(mostPlayed) { song ->
                        AlbumCard(
                            title = song.title,
                            subtitle = "${counts[song.id] ?: 0} plays",
                            artworkUri = song.artworkUri.toString(),
                            onClick = { onPlaySongs(mostPlayed, mostPlayed.indexOf(song)) }
                        )
                    }
                }
            }
        }

        if (recentlyAdded.isNotEmpty()) {
            item { SectionTitle(s("Recently added")) }
            items(recentlyAdded) { song ->
                SongRow(
                    song = song,
                    isPlaying = false,
                    onPlay = { onPlaySongs(recentlyAdded, recentlyAdded.indexOf(song)) }
                )
            }
        }

        if (userPlaylists.isNotEmpty()) {
            item { SectionTitle(s("Your playlists"), s("See all"), onOpenPlaylists) }
            item {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    items(userPlaylists) { playlist ->
                        AlbumCard(
                            title = playlist.name,
                            subtitle = songsText(playlist.songIds.size),
                            artworkUri = playlist.coverUri,
                            onClick = { onOpenPlaylist(playlist.id) }
                        )
                    }
                }
            }
        }

        if (albums.isNotEmpty()) {
            item { SectionTitle(s("Albums")) }
            item {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    items(albums) { album ->
                        AlbumCard(
                            title = album.second,
                            subtitle = album.third.artist,
                            artworkUri = album.third.artworkUri.toString(),
                            onClick = { onOpenAlbum(album.first) }
                        )
                    }
                }
            }
        }

        item {
            Spacer(Modifier.height(20.dp))
            GlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                onClick = onOpenEqualizer
            ) {
                Row(
                    modifier = Modifier.padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(CircleShape)
                            .background(Brush.linearGradient(listOf(Emerald, EmeraldDeep))),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.Equalizer, contentDescription = null, tint = Color.Black)
                    }
                    Spacer(Modifier.width(14.dp))
                    Column {
                        Text(s("Sound studio"), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                        Text(
                            s("Equalizer, bass boost and virtualizer"),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}
