package com.emerald.music

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.emerald.music.playback.PlayerManager
import com.emerald.music.playback.PlayerUiState
import com.emerald.music.ui.AlbumDetailScreen
import com.emerald.music.ui.ArtistDetailScreen
import com.emerald.music.ui.Artwork
import com.emerald.music.ui.Emerald
import com.emerald.music.ui.EmeraldDeep
import com.emerald.music.ui.EmeraldTheme
import com.emerald.music.ui.EqualizerScreen
import com.emerald.music.ui.FolderDetailScreen
import com.emerald.music.ui.GlassCard
import com.emerald.music.ui.HomeScreen
import com.emerald.music.ui.LibraryScreen
import com.emerald.music.ui.NowPlayingScreen
import com.emerald.music.ui.PlaylistDetailScreen
import com.emerald.music.ui.SettingsScreen
import com.emerald.music.ui.s
import com.emerald.music.ui.UpdateBanner
import com.emerald.music.ui.UpdateProgress
import com.emerald.music.ui.formatTime
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val app = applicationContext as EmeraldApp
            val lang by app.prefs.language.collectAsState()
            com.emerald.music.ui.AppLocale(lang) { AppRoot() }
        }
    }
}

sealed interface Screen {
    data object Home : Screen
    data object Library : Screen
    data object Settings : Screen
    data object Equalizer : Screen
    data object Folders : Screen
    data object Playlists : Screen
    data object Favourites : Screen
    data class Album(val id: Long) : Screen
    data class Artist(val name: String) : Screen
    data class FolderScreen(val path: String) : Screen
    data class PlaylistScreen(val id: String) : Screen
}

@Composable
fun AppRoot() {
    val context = LocalContext.current
    val app = context.applicationContext as EmeraldApp
    val dark by app.prefs.darkTheme.collectAsState()
    val playerState by PlayerManager.state.collectAsState()
    val stack = remember { mutableStateListOf<Screen>(Screen.Home) }
    var showPlayer by remember { mutableStateOf(false) }
    var hasPermission by remember { mutableStateOf(checkAudioPermission(context)) }
    val updateState by com.emerald.music.update.UpdateManager.state.collectAsState()
    var dismissedUpdate by remember { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        hasPermission = result.values.any { it } || checkAudioPermission(context)
    }

    LaunchedEffect(Unit) {
        if (!hasPermission) {
            val permissions = mutableListOf(audioPermission())
            if (Build.VERSION.SDK_INT >= 33) permissions.add(Manifest.permission.POST_NOTIFICATIONS)
            permissionLauncher.launch(permissions.toTypedArray())
        }
        PlayerManager.setCrossfade(app.prefs.crossfadeMs.value)
    }

    LaunchedEffect(Unit) {
        com.emerald.music.update.UpdateManager.check(BuildConfig.VERSION_NAME)
    }

    LaunchedEffect(hasPermission) {
        if (hasPermission) app.repository.scan()
    }

    val scope = androidx.compose.runtime.rememberCoroutineScope()

    EmeraldTheme(darkTheme = dark) {
        BackHandler(enabled = showPlayer || stack.size > 1) {
            if (showPlayer) showPlayer = false else stack.removeAt(stack.lastIndex)
        }

        Box(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
            val current = stack.last()
            val bottomPadding = PaddingValues(bottom = 148.dp)

            if (!dismissedUpdate) {
                Column(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .padding(top = 6.dp)
                ) {
                    UpdateBanner(
                        state = updateState,
                        onUpdate = {
                            scope.launch {
                                val rel = (com.emerald.music.update.UpdateManager.state.value
                                    as? com.emerald.music.update.UpdateManager.State.Available)?.release
                                if (rel != null) {
                                    val file = com.emerald.music.update.UpdateManager.download(context, rel)
                                    if (file != null) com.emerald.music.update.UpdateManager.install(context, file)
                                }
                            }
                        },
                        onDismiss = { dismissedUpdate = true }
                    )
                    UpdateProgress(updateState)
                }
            }

            when (current) {
                Screen.Home -> HomeScreen(
                    repo = app.repository,
                    prefs = app.prefs,
                    playlists = app.playlists,
                    onPlaySongs = { songs, index -> PlayerManager.playQueue(songs, index) },
                    onOpenAlbum = { stack.add(Screen.Album(it)) },
                    onOpenPlaylist = { stack.add(Screen.PlaylistScreen(it)) },
                    onOpenFavourites = { stack.add(Screen.Favourites) },
                    onOpenPlaylists = { stack.add(Screen.Playlists) },
                    onOpenFolders = { stack.add(Screen.Folders) },
                    onOpenEqualizer = { stack.add(Screen.Equalizer) },
                    onOpenSearch = { stack.add(Screen.Library) },
                    onOpenSettings = { stack.add(Screen.Settings) },
                    bottomPadding = bottomPadding
                )

                Screen.Library -> LibraryScreen(
                    repo = app.repository,
                    prefs = app.prefs,
                    playlists = app.playlists,
                    currentMediaId = playerState.mediaId,
                    onPlaySongs = { songs, index -> PlayerManager.playQueue(songs, index) },
                    onOpenAlbum = { stack.add(Screen.Album(it)) },
                    onOpenArtist = { stack.add(Screen.Artist(it)) },
                    onOpenFolder = { stack.add(Screen.FolderScreen(it)) },
                    onOpenPlaylist = { stack.add(Screen.PlaylistScreen(it)) },
                    onCreatePlaylist = { name -> app.playlists.create(name) },
                    bottomPadding = bottomPadding
                )

                Screen.Playlists -> LibraryScreen(
                    repo = app.repository,
                    prefs = app.prefs,
                    playlists = app.playlists,
                    currentMediaId = playerState.mediaId,
                    initialTab = 4,
                    onPlaySongs = { songs, index -> PlayerManager.playQueue(songs, index) },
                    onOpenAlbum = { stack.add(Screen.Album(it)) },
                    onOpenArtist = { stack.add(Screen.Artist(it)) },
                    onOpenFolder = { stack.add(Screen.FolderScreen(it)) },
                    onOpenPlaylist = { stack.add(Screen.PlaylistScreen(it)) },
                    onCreatePlaylist = { name -> app.playlists.create(name) },
                    bottomPadding = bottomPadding
                )

                Screen.Favourites -> LibraryScreen(
                    repo = app.repository,
                    prefs = app.prefs,
                    playlists = app.playlists,
                    currentMediaId = playerState.mediaId,
                    initialTab = 5,
                    onPlaySongs = { songs, index -> PlayerManager.playQueue(songs, index) },
                    onOpenAlbum = { stack.add(Screen.Album(it)) },
                    onOpenArtist = { stack.add(Screen.Artist(it)) },
                    onOpenFolder = { stack.add(Screen.FolderScreen(it)) },
                    onOpenPlaylist = { stack.add(Screen.PlaylistScreen(it)) },
                    onCreatePlaylist = { name -> app.playlists.create(name) },
                    bottomPadding = bottomPadding
                )

                Screen.Folders -> LibraryScreen(
                    repo = app.repository,
                    prefs = app.prefs,
                    playlists = app.playlists,
                    currentMediaId = playerState.mediaId,
                    initialTab = 3,
                    onPlaySongs = { songs, index -> PlayerManager.playQueue(songs, index) },
                    onOpenAlbum = { stack.add(Screen.Album(it)) },
                    onOpenArtist = { stack.add(Screen.Artist(it)) },
                    onOpenFolder = { stack.add(Screen.FolderScreen(it)) },
                    onOpenPlaylist = { stack.add(Screen.PlaylistScreen(it)) },
                    onCreatePlaylist = { name -> app.playlists.create(name) },
                    bottomPadding = bottomPadding
                )

                Screen.Settings -> SettingsScreen(
                    repo = app.repository,
                    prefs = app.prefs,
                    onOpenEqualizer = { stack.add(Screen.Equalizer) },
                    bottomPadding = bottomPadding
                )

                Screen.Equalizer -> EqualizerScreen(
                    onBack = { stack.removeAt(stack.lastIndex) },
                    bottomPadding = bottomPadding
                )

                is Screen.Album -> AlbumDetailScreen(
                    repo = app.repository,
                    albumId = current.id,
                    prefs = app.prefs,
                    currentMediaId = playerState.mediaId,
                    onBack = { stack.removeAt(stack.lastIndex) },
                    onPlaySongs = { songs, index -> PlayerManager.playQueue(songs, index) },
                    bottomPadding = bottomPadding
                )

                is Screen.Artist -> ArtistDetailScreen(
                    repo = app.repository,
                    artistName = current.name,
                    prefs = app.prefs,
                    currentMediaId = playerState.mediaId,
                    onBack = { stack.removeAt(stack.lastIndex) },
                    onPlaySongs = { songs, index -> PlayerManager.playQueue(songs, index) },
                    bottomPadding = bottomPadding
                )

                is Screen.FolderScreen -> FolderDetailScreen(
                    repo = app.repository,
                    path = current.path,
                    currentMediaId = playerState.mediaId,
                    onBack = { stack.removeAt(stack.lastIndex) },
                    onPlaySongs = { songs, index -> PlayerManager.playQueue(songs, index) },
                    bottomPadding = bottomPadding
                )

                is Screen.PlaylistScreen -> PlaylistDetailScreen(
                    repo = app.repository,
                    playlists = app.playlists,
                    playlistId = current.id,
                    currentMediaId = playerState.mediaId,
                    onBack = { stack.removeAt(stack.lastIndex) },
                    onPlaySongs = { songs, index -> PlayerManager.playQueue(songs, index) },
                    bottomPadding = bottomPadding
                )
            }

            Column(
                modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth()
            ) {
                if (playerState.hasTrack) {
                    MiniPlayer(
                        state = playerState,
                        onOpen = { showPlayer = true }
                    )
                }
                BottomBar(
                    current = stack.firstOrNull() ?: Screen.Home,
                    onSelect = { target ->
                        stack.clear()
                        stack.add(target)
                    }
                )
            }

            if (showPlayer) {
                NowPlayingScreen(
                    state = playerState,
                    repo = app.repository,
                    prefs = app.prefs,
                    onClose = { showPlayer = false }
                )
            }
        }
    }
}

@Composable
private fun MiniPlayer(state: PlayerUiState, onOpen: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 4.dp)
    ) {
        GlassCard(modifier = Modifier.fillMaxWidth(), corner = 22.dp, onClick = onOpen) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Artwork(uri = state.artworkUri, modifier = Modifier.size(44.dp), corner = 14.dp, iconSize = 18.dp)
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        state.title.ifBlank { s("Now playing") },
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        "${state.artist} · ${formatTime(state.position)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(50))
                        .background(Brush.linearGradient(listOf(Emerald, EmeraldDeep)))
                        .clickable { PlayerManager.togglePlayPause() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (state.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = s("Play pause"),
                        tint = Color.Black,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(Modifier.width(6.dp))
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(50))
                        .clickable { PlayerManager.next() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.SkipNext, contentDescription = s("Next"), tint = MaterialTheme.colorScheme.onSurface)
                }
            }
        }
    }
}

@Composable
private fun BottomBar(current: Screen, onSelect: (Screen) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        BottomItem(s("Home"), Icons.Rounded.Home, current is Screen.Home) { onSelect(Screen.Home) }
        BottomItem(s("Library"), Icons.Rounded.LibraryMusic, current is Screen.Library || current is Screen.Folders || current is Screen.Playlists || current is Screen.Favourites) { onSelect(Screen.Library) }
        BottomItem(s("Settings"), Icons.Rounded.Settings, current is Screen.Settings || current is Screen.Equalizer) { onSelect(Screen.Settings) }
    }
}

@Composable
private fun RowScopeBottomItemPlaceholder() {}

@Composable
private fun androidx.compose.foundation.layout.RowScope.BottomItem(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .weight(1f)
            .clip(RoundedCornerShape(18.dp))
            .clickable { onClick() }
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(24.dp)
        )
        Spacer(Modifier.height(3.dp))
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

private fun audioPermission(): String =
    if (Build.VERSION.SDK_INT >= 33) Manifest.permission.READ_MEDIA_AUDIO
    else Manifest.permission.READ_EXTERNAL_STORAGE

private fun checkAudioPermission(context: android.content.Context): Boolean =
    ContextCompat.checkSelfPermission(context, audioPermission()) == PackageManager.PERMISSION_GRANTED
