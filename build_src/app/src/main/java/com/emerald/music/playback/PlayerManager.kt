package com.emerald.music.playback

import android.content.ComponentName
import android.content.Context
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.emerald.music.data.Song
import com.google.common.util.concurrent.ListenableFuture
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

data class QueueEntry(
    val mediaId: String,
    val title: String,
    val artist: String,
    val artworkUri: String?
)

data class PlayerUiState(
    val connected: Boolean = false,
    val isPlaying: Boolean = false,
    val title: String = "",
    val artist: String = "",
    val album: String = "",
    val artworkUri: String? = null,
    val mediaId: String = "",
    val position: Long = 0L,
    val duration: Long = 0L,
    val shuffle: Boolean = false,
    val repeatMode: Int = Player.REPEAT_MODE_OFF,
    val speed: Float = 1f,
    val queue: List<QueueEntry> = emptyList(),
    val currentIndex: Int = 0
) {
    val hasTrack: Boolean get() = mediaId.isNotEmpty()
    val progress: Float
        get() = if (duration > 0L) (position.toFloat() / duration.toFloat()).coerceIn(0f, 1f) else 0f
}

object PlayerManager {

    private var future: ListenableFuture<MediaController>? = null
    private var controller: MediaController? = null
    private var appContext: Context? = null
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var ticker: Job? = null
    private var sleepJob: Job? = null

    private val _state = MutableStateFlow(PlayerUiState())
    val state: StateFlow<PlayerUiState> = _state

    private val listener = object : Player.Listener {
        override fun onEvents(player: Player, events: Player.Events) {
            sync()
        }
    }

    fun init(context: Context) {
        appContext = context.applicationContext
        if (controller != null || future != null) return
        val token = SessionToken(context, ComponentName(context, PlaybackService::class.java))
        val pending = MediaController.Builder(context, token).buildAsync()
        future = pending
        pending.addListener({
            runCatching {
                val mediaController = pending.get()
                controller = mediaController
                mediaController.addListener(listener)
                sync()
                startTicker()
            }
        }, ContextCompat.getMainExecutor(context))
    }

    fun isReady(): Boolean = controller != null

    private fun startTicker() {
        if (ticker != null) return
        ticker = scope.launch {
            while (true) {
                delay(500)
                val c = controller ?: continue
                if (c.isPlaying) {
                    _state.value = _state.value.copy(
                        position = c.currentPosition.coerceAtLeast(0L),
                        duration = c.duration.coerceAtLeast(0L)
                    )
                }
            }
        }
    }

    private fun sync() {
        val c = controller ?: return
        val metadata = c.currentMediaItem?.mediaMetadata
        val queue = buildList {
            for (index in 0 until c.mediaItemCount) {
                val item = c.getMediaItemAt(index)
                add(
                    QueueEntry(
                        mediaId = item.mediaId,
                        title = item.mediaMetadata.title?.toString().orEmpty(),
                        artist = item.mediaMetadata.artist?.toString().orEmpty(),
                        artworkUri = item.mediaMetadata.artworkUri?.toString()
                    )
                )
            }
        }
        _state.value = PlayerUiState(
            connected = true,
            isPlaying = c.isPlaying,
            title = metadata?.title?.toString().orEmpty(),
            artist = metadata?.artist?.toString().orEmpty(),
            album = metadata?.albumTitle?.toString().orEmpty(),
            artworkUri = metadata?.artworkUri?.toString(),
            mediaId = c.currentMediaItem?.mediaId.orEmpty(),
            position = c.currentPosition.coerceAtLeast(0L),
            duration = c.duration.coerceAtLeast(0L),
            shuffle = c.shuffleModeEnabled,
            repeatMode = c.repeatMode,
            speed = c.playbackParameters.speed,
            queue = queue,
            currentIndex = c.currentMediaItemIndex
        )
    }

    private fun mediaItemFor(song: Song): MediaItem =
        MediaItem.Builder()
            .setMediaId(song.id.toString())
            .setUri(song.uri)
            .setMediaMetadata(
                MediaMetadata.Builder()
                    .setTitle(song.title)
                    .setArtist(song.artist)
                    .setAlbumTitle(song.album)
                    .setArtworkUri(song.artworkUri)
                    .build()
            )
            .build()

    fun playQueue(songs: List<Song>, startIndex: Int = 0) {
        val c = controller ?: return
        if (songs.isEmpty()) return
        val items = songs.map { mediaItemFor(it) }
        c.setMediaItems(items, startIndex.coerceIn(0, items.size - 1), 0L)
        c.prepare()
        c.play()
    }

    fun playSong(song: Song, queue: List<Song> = listOf(song)) {
        val index = queue.indexOfFirst { it.id == song.id }.let { if (it < 0) 0 else it }
        playQueue(if (queue.isEmpty()) listOf(song) else queue, index)
    }

    fun togglePlayPause() {
        val c = controller ?: return
        if (c.isPlaying) c.pause() else {
            if (c.playbackState == Player.STATE_IDLE) c.prepare()
            c.play()
        }
    }

    fun play() {
        controller?.play()
    }

    fun pause() {
        controller?.pause()
    }

    fun next() {
        controller?.seekToNextMediaItem()
    }

    fun previous() {
        val c = controller ?: return
        if (c.currentPosition > 3000) c.seekTo(0) else c.seekToPreviousMediaItem()
    }

    fun seekTo(positionMs: Long) {
        controller?.seekTo(positionMs.coerceAtLeast(0L))
    }

    fun seekBy(deltaMs: Long) {
        val c = controller ?: return
        val target = (c.currentPosition + deltaMs).coerceIn(0L, c.duration.coerceAtLeast(0L))
        c.seekTo(target)
    }

    fun toggleShuffle() {
        val c = controller ?: return
        c.shuffleModeEnabled = !c.shuffleModeEnabled
    }

    fun cycleRepeat() {
        val c = controller ?: return
        c.repeatMode = when (c.repeatMode) {
            Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
            Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
            else -> Player.REPEAT_MODE_OFF
        }
    }

    fun setSpeed(speed: Float) {
        controller?.playbackParameters = PlaybackParameters(speed)
    }

    fun addToQueue(songs: List<Song>) {
        val c = controller ?: return
        songs.forEach { c.addMediaItem(mediaItemFor(it)) }
        if (c.playbackState == Player.STATE_IDLE) c.prepare()
    }

    fun playNext(songs: List<Song>) {
        val c = controller ?: return
        songs.reversed().forEach { song ->
            c.addMediaItem(c.currentMediaItemIndex.coerceAtLeast(0) + 1, mediaItemFor(song))
        }
    }

    fun removeFromQueue(index: Int) {
        val c = controller ?: return
        if (index in 0 until c.mediaItemCount) c.removeMediaItem(index)
    }

    fun moveInQueue(from: Int, to: Int) {
        val c = controller ?: return
        if (from in 0 until c.mediaItemCount && to in 0 until c.mediaItemCount) {
            c.moveMediaItem(from, to)
        }
    }

    fun jumpToQueueItem(index: Int) {
        val c = controller ?: return
        if (index in 0 until c.mediaItemCount) {
            c.seekToDefaultPosition(index)
            c.play()
        }
    }

    fun stop() {
        controller?.stop()
    }

    fun setCrossfade(ms: Int) {
        PlaybackExtras.crossfadeMs.value = ms
    }

    fun startSleepTimer(minutes: Int) {
        sleepJob?.cancel()
        PlaybackExtras.sleepEndsAt.value = System.currentTimeMillis() + minutes * 60_000L
        sleepJob = scope.launch {
            delay(minutes * 60_000L)
            controller?.pause()
            PlaybackExtras.sleepEndsAt.value = null
        }
    }

    fun cancelSleepTimer() {
        sleepJob?.cancel()
        PlaybackExtras.sleepEndsAt.value = null
    }

    fun release() {
        runCatching { controller?.removeListener(listener) }
        controller?.release()
        controller = null
        future = null
    }
}
