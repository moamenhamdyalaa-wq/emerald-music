package com.emerald.music.playback

import android.app.PendingIntent
import android.content.Intent
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import com.emerald.music.MainActivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class PlaybackService : MediaSessionService() {

    private var mediaSession: MediaSession? = null
    private var player: ExoPlayer? = null
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var sleepJob: Job? = null
    private var crossfadeJob: Job? = null
    private var fadingDown = false

    override fun onCreate() {
        super.onCreate()
        val exo = ExoPlayer.Builder(this).build().apply {
            setAudioAttributes(
                AudioAttributes.Builder()
                    .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
                    .setUsage(C.USAGE_MEDIA)
                    .build(),
                true
            )
            setHandleAudioBecomingNoisy(true)
            setPauseAtEndOfMediaItems(false)
        }
        player = exo
        AudioFx.attach(this, exo.audioSessionId)

        exo.addListener(object : Player.Listener {
            override fun onAudioSessionIdChanged(audioSessionId: Int) {
                AudioFx.attach(this@PlaybackService, audioSessionId)
            }

            override fun onMediaItemTransition(mediaItem: androidx.media3.common.MediaItem?, reason: Int) {
                fadingDown = false
                exo.volume = 1f
                val crossfade = PlaybackExtras.crossfadeMs.value
                if (crossfade > 0) fadeIn(exo)
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_READY) {
                    val crossfade = PlaybackExtras.crossfadeMs.value
                    if (crossfade > 0 && !fadingDown) startCrossfadeWatch(exo, crossfade)
                }
            }
        })

        val sessionActivity = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        mediaSession = MediaSession.Builder(this, exo)
            .setSessionActivity(sessionActivity)
            .build()
    }

    private fun startCrossfadeWatch(exo: ExoPlayer, crossfadeMs: Int) {
        crossfadeJob?.cancel()
        crossfadeJob = scope.launch {
            while (true) {
                delay(150)
                if (!exo.isPlaying) continue
                val duration = exo.duration
                if (duration <= 0) continue
                val remaining = duration - exo.currentPosition
                if (remaining in 1..crossfadeMs.toLong() && !fadingDown) {
                    fadingDown = true
                    val steps = 12
                    val stepDelay = (crossfadeMs / steps).coerceAtLeast(20).toLong()
                    for (step in steps downTo 0) {
                        exo.volume = step.toFloat() / steps.toFloat()
                        delay(stepDelay)
                    }
                    exo.volume = 0f
                    break
                }
            }
        }
    }

    private fun fadeIn(exo: ExoPlayer) {
        scope.launch {
            val steps = 12
            for (step in 0..steps) {
                exo.volume = step.toFloat() / steps.toFloat()
                delay(40)
            }
            exo.volume = 1f
        }
    }

    fun startSleepTimer(minutes: Int) {
        sleepJob?.cancel()
        PlaybackExtras.sleepEndsAt.value = System.currentTimeMillis() + minutes * 60_000L
        sleepJob = scope.launch {
            delay(minutes * 60_000L)
            player?.pause()
            PlaybackExtras.sleepEndsAt.value = null
        }
    }

    fun cancelSleepTimer() {
        sleepJob?.cancel()
        PlaybackExtras.sleepEndsAt.value = null
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? = mediaSession

    override fun onTaskRemoved(rootIntent: Intent?) {
        val exo = player
        if (exo == null || !exo.playWhenReady || exo.mediaItemCount == 0) {
            stopSelf()
        }
    }

    override fun onDestroy() {
        sleepJob?.cancel()
        crossfadeJob?.cancel()
        AudioFx.release()
        mediaSession?.run {
            player.release()
            release()
        }
        mediaSession = null
        player = null
        super.onDestroy()
    }
}
