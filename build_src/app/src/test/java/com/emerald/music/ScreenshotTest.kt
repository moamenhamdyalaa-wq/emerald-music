package com.emerald.music

import android.content.Context
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.emerald.music.data.MusicRepository
import com.emerald.music.data.PlaylistStore
import com.emerald.music.data.Prefs
import com.emerald.music.data.Song
import com.emerald.music.playback.PlayerUiState
import com.emerald.music.playback.QueueEntry
import com.emerald.music.ui.EmeraldTheme
import com.emerald.music.ui.GradientBackdrop
import com.emerald.music.ui.HomeScreen
import com.emerald.music.ui.LibraryScreen
import com.emerald.music.ui.NowPlayingScreen
import com.emerald.music.ui.SettingsScreen
import org.junit.Rule
import androidx.compose.ui.test.onRoot
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33], qualifiers = "w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ScreenshotTest {

    @get:Rule
    val rule = createComposeRule()

    private fun save(name: String) {
        rule.mainClock.autoAdvance = false
        rule.mainClock.advanceTimeBy(600)
        val dir = File("../screenshots")
        dir.mkdirs()
        rule.onRoot().captureRoboImage(File(dir, "$name.png").absolutePath)
    }

    private fun context(): Context = ApplicationProvider.getApplicationContext()

    private fun sampleSongs(): List<Song> = listOf(
        Triple("Midnight Cairo", "Layla Fahmy", "Neon Nights"),
        Triple("Emerald Sky", "Omar Khaled", "Emerald Sky"),
        Triple("Nile Drift", "Ziad Nour", "Rivers"),
        Triple("Golden Hour", "Salma Adel", "Golden Hour"),
        Triple("Desert Bloom", "Tarek Amin", "Bloom"),
        Triple("Silver Rain", "Nour Hassan", "Silver Rain"),
        Triple("Night Drive", "Layla Fahmy", "Neon Nights"),
        Triple("Quiet Storm", "Omar Khaled", "Emerald Sky")
    ).mapIndexed { index, (title, artist, album) ->
        Song(
            id = (index + 1).toLong(),
            title = title,
            artist = artist,
            album = album,
            albumId = (index % 4 + 1).toLong(),
            duration = (185_000 + index * 7_000).toLong(),
            uri = "content://media/external/audio/media/${index + 1}",
            path = "/storage/emulated/0/Music/$album/$title.flac",
            dateAdded = 1_760_000_000L - index * 3600,
            trackNumber = index + 1,
            mimeType = "audio/flac",
            bitrate = 1_058_400,
            size = 30_000_000L
        )
    }

    @Test
    fun homeScreen() {
        val repo = MusicRepository(context()).apply { seedForTest(sampleSongs()) }
        val prefs = Prefs(context())
        val playlists = PlaylistStore(context())
        prefs.toggleFavourite(2L)
        rule.setContent {
            EmeraldTheme(darkTheme = true) {
                GradientBackdrop {
                    HomeScreen(
                        repo = repo,
                        prefs = prefs,
                        playlists = playlists,
                        onPlaySongs = { _, _ -> },
                        onOpenAlbum = { },
                        onOpenPlaylist = { },
                        onOpenFavourites = { },
                        onOpenPlaylists = { },
                        onOpenFolders = { },
                        onOpenEqualizer = { },
                        onOpenSearch = { },
                        onOpenSettings = { },
                        bottomPadding = PaddingValues(0.dp)
                    )
                }
            }
        }
        save("home")
    }

    @Test
    fun libraryScreen() {
        val repo = MusicRepository(context()).apply { seedForTest(sampleSongs()) }
        val prefs = Prefs(context())
        val playlists = PlaylistStore(context())
        rule.setContent {
            EmeraldTheme(darkTheme = true) {
                GradientBackdrop {
                    LibraryScreen(
                        repo = repo,
                        prefs = prefs,
                        playlists = playlists,
                        currentMediaId = "2",
                        onPlaySongs = { _, _ -> },
                        onOpenAlbum = { },
                        onOpenArtist = { },
                        onOpenFolder = { },
                        onOpenPlaylist = { },
                        onCreatePlaylist = { },
                        bottomPadding = PaddingValues(0.dp)
                    )
                }
            }
        }
        save("library")
    }

    @Test
    fun nowPlayingScreen() {
        val repo = MusicRepository(context()).apply { seedForTest(sampleSongs()) }
        val prefs = Prefs(context())
        val state = PlayerUiState(
            connected = true,
            isPlaying = true,
            title = "Midnight Cairo",
            artist = "Layla Fahmy",
            album = "Neon Nights",
            mediaId = "1",
            position = 74_000L,
            duration = 185_000L,
            queue = listOf(QueueEntry("1", "Midnight Cairo", "Layla Fahmy", null)),
            currentIndex = 0
        )
        rule.setContent {
            EmeraldTheme(darkTheme = true) {
                NowPlayingScreen(state = state, repo = repo, prefs = prefs, onClose = { })
            }
        }
        save("now-playing")
    }

    @Test
    fun settingsScreen() {
        val repo = MusicRepository(context()).apply { seedForTest(sampleSongs()) }
        val prefs = Prefs(context())
        rule.setContent {
            EmeraldTheme(darkTheme = true) {
                GradientBackdrop {
                    SettingsScreen(
                        repo = repo,
                        prefs = prefs,
                        onOpenEqualizer = { },
                        bottomPadding = PaddingValues(0.dp)
                    )
                }
            }
        }
        save("settings")
    }

    @Test
    fun arabicHome() {
        val repo = MusicRepository(context()).apply { seedForTest(sampleSongs()) }
        val prefs = Prefs(context())
        val playlists = PlaylistStore(context())
        rule.setContent {
            com.emerald.music.ui.AppLocale("ar") {
                EmeraldTheme(darkTheme = true) {
                    GradientBackdrop {
                        HomeScreen(
                            repo = repo,
                            prefs = prefs,
                            playlists = playlists,
                            onPlaySongs = { _, _ -> },
                            onOpenAlbum = { },
                            onOpenPlaylist = { },
                            onOpenFavourites = { },
                            onOpenPlaylists = { },
                            onOpenFolders = { },
                            onOpenEqualizer = { },
                            onOpenSearch = { },
                            onOpenSettings = { },
                            bottomPadding = PaddingValues(0.dp)
                        )
                    }
                }
            }
        }
        save("home-arabic")
    }
}
