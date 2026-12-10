package com.emerald.music

import android.app.Application
import com.emerald.music.data.MusicRepository
import com.emerald.music.data.PlaylistStore
import com.emerald.music.data.Prefs
import com.emerald.music.playback.PlayerManager

class EmeraldApp : Application() {

    lateinit var repository: MusicRepository
    lateinit var prefs: Prefs
    lateinit var playlists: PlaylistStore

    override fun onCreate() {
        super.onCreate()
        repository = MusicRepository(this)
        prefs = Prefs(this)
        playlists = PlaylistStore(this)
        PlayerManager.init(this)
        PlayerManager.setCrossfade(prefs.crossfadeMs.value)
    }
}
