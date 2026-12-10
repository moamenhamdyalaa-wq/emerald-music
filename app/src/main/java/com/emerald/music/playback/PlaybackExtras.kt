package com.emerald.music.playback

import kotlinx.coroutines.flow.MutableStateFlow

object PlaybackExtras {
    val sleepEndsAt = MutableStateFlow<Long?>(null)
    val crossfadeMs = MutableStateFlow(0)
}
