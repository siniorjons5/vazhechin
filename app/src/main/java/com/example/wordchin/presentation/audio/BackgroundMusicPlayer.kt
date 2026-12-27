package com.example.wordchin.presentation.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.ToneGenerator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.R
import kotlin.math.roundToInt

/**
 * Manages non-repeating random background music playback from bundled raw MP3 tracks.
 * Supports independent master & music volume sliders and instant mute/unmute transitions.
 */
class BackgroundMusicPlayer(context: Context) {

    private val appContext = context.applicationContext

    private val tracks = listOf(
        R.raw.bgm_wordchin,
        R.raw.bgm_rainy_wordscapes,
        R.raw.bgm_gentle_resonances_1,
        R.raw.bgm_gentle_resonances_2
    )

    private val audioAttributes = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_GAME)
        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
        .build()

    private var mediaPlayer: MediaPlayer? = null
    private var lastTrackResId: Int? = null
    private var isPrepared = false
    private var isPreparing = false
    private var isSoundEnabled = true
    private var masterVolume = 1.0f
    private var isMusicEnabled = true
    private var musicVolume = 0.7f
    private var isResumed = false
    private var isReleased = false

    private val shouldPlayMusic: Boolean
        get() = isSoundEnabled && isMusicEnabled && masterVolume > 0.001f && musicVolume > 0.001f

    private val effectiveVolume: Float
        get() = if (shouldPlayMusic) {
            (masterVolume * musicVolume * BGM_VOLUME_CEILING).coerceIn(0f, 1f)
        } else {
            0f
        }

    fun setSoundEnabled(enabled: Boolean) {
        setAudioSettings(
            soundEnabled = enabled,
            masterVolume = masterVolume,
            musicEnabled = isMusicEnabled,
            musicVolume = musicVolume
        )
    }

    fun setAudioSettings(
        soundEnabled: Boolean,
        masterVolume: Float,
        musicEnabled: Boolean,
        musicVolume: Float
    ) {
        if (isReleased) return
        val wasPlayingAllowed = shouldPlayMusic
        this.isSoundEnabled = soundEnabled
        this.masterVolume = masterVolume.coerceIn(0f, 1f)
        this.isMusicEnabled = musicEnabled
        this.musicVolume = musicVolume.coerceIn(0f, 1f)

        val vol = effectiveVolume
        applyVolumeSafely(vol)

        if (shouldPlayMusic) {
            if (isResumed) {
                resumeOrStart()
            }
        } else if (wasPlayingAllowed || mediaPlayer != null) {
            pauseSafely()
        }
    }

    fun onResume() {
        if (isReleased) return
        isResumed = true
        if (shouldPlayMusic) {
            resumeOrStart()
        }
    }

    fun onPause() {
        isResumed = false
        pauseSafely()
    }

    fun release() {
        isReleased = true
        isResumed = false
        releasePlayer()
    }

    private fun applyVolumeSafely(volume: Float) {
        val player = mediaPlayer ?: return
        if (!isPrepared) return
        try {
            player.setVolume(volume, volume)
        } catch (_: IllegalStateException) {
            // Ignore if player transitioned to an invalid state.
        }
    }

    private fun resumeOrStart() {
        val player = mediaPlayer
        if (player != null && isPrepared) {
            try {
                val vol = effectiveVolume
                player.setVolume(vol, vol)
                if (!player.isPlaying) {
                    player.start()
                }
            } catch (_: IllegalStateException) {
                playNextRandomTrack()
            }
        } else if (!isPreparing) {
            playNextRandomTrack()
        }
    }

    private fun pauseSafely() {
        val player = mediaPlayer ?: return
        if (!isPrepared) return
        try {
            if (player.isPlaying) {
                player.pause()
            }
        } catch (_: IllegalStateException) {
            // Player was already released or not ready to pause.
        }
    }

    private fun pickNextTrack(): Int {
        val candidates = if (tracks.size > 1 && lastTrackResId != null) {
            tracks.filter { it != lastTrackResId }
        } else {
            tracks
        }
        val selected = candidates.random()
        lastTrackResId = selected
        return selected
    }

    private fun playNextRandomTrack() {
        if (isReleased || !shouldPlayMusic || !isResumed) return
        releasePlayer()

        val trackResId = pickNextTrack()
        try {
            val afd = appContext.resources.openRawResourceFd(trackResId) ?: return
            val player = MediaPlayer()
            isPreparing = true
            isPrepared = false
            mediaPlayer = player

            afd.use { descriptor ->
                player.setAudioAttributes(audioAttributes)
                player.setDataSource(
                    descriptor.fileDescriptor,
                    descriptor.startOffset,
                    descriptor.length
                )
            }
            val initialVolume = effectiveVolume
            player.setVolume(initialVolume, initialVolume)
            player.setOnPreparedListener { readyPlayer ->
                if (mediaPlayer !== readyPlayer || isReleased) {
                    readyPlayer.release()
                    return@setOnPreparedListener
                }
                isPreparing = false
                isPrepared = true
                val liveVol = effectiveVolume
                try {
                    readyPlayer.setVolume(liveVol, liveVol)
                    if (shouldPlayMusic && isResumed) {
                        readyPlayer.start()
                    }
                } catch (_: IllegalStateException) {
                    releasePlayer()
                }
            }
            player.setOnCompletionListener { finishedPlayer ->
                if (mediaPlayer !== finishedPlayer || isReleased) return@setOnCompletionListener
                if (shouldPlayMusic && isResumed) {
                    playNextRandomTrack()
                } else {
                    releasePlayer()
                }
            }
            player.setOnErrorListener { failedPlayer, _, _ ->
                if (mediaPlayer === failedPlayer) {
                    releasePlayer()
                }
                true
            }
            player.prepareAsync()
        } catch (_: Exception) {
            releasePlayer()
        }
    }

    private fun releasePlayer() {
        val player = mediaPlayer
        mediaPlayer = null
        isPrepared = false
        isPreparing = false
        if (player != null) {
            try {
                player.reset()
            } catch (_: IllegalStateException) {
                // Ignore if player is already in end/error state.
            }
            try {
                player.release()
            } catch (_: Exception) {
                // Ignore release errors on shutdown.
            }
        }
    }

    private companion object {
        const val BGM_VOLUME_CEILING = 0.65f
    }
}

/**
 * Lightweight zero-permission sound effect feedback helper scaled by master & SFX volumes.
 */
object GameSfxPlayer {
    private var lastToneAtMs = 0L

    fun playPreview(soundEnabled: Boolean, masterVolume: Float, sfxEnabled: Boolean, sfxVolume: Float) {
        if (!soundEnabled || !sfxEnabled) return
        val level = (masterVolume.coerceIn(0f, 1f) * sfxVolume.coerceIn(0f, 1f) * 85f).roundToInt()
        if (level <= 0) return

        val now = System.currentTimeMillis()
        if (now - lastToneAtMs < 110L) return
        lastToneAtMs = now

        try {
            val tone = ToneGenerator(AudioManager.STREAM_MUSIC, level.coerceIn(1, 100))
            tone.startTone(ToneGenerator.TONE_PROP_BEEP, 55)
            // Release shortly after tone finishes on a lightweight daemon thread
            Thread {
                try {
                    Thread.sleep(90L)
                    tone.release()
                } catch (_: Exception) {
                    // Ignore cleanup errors.
                }
            }.start()
        } catch (_: Exception) {
            // Safe fallback on devices without ToneGenerator support.
        }
    }
}

/**
 * Attaches random background music playback to the active Compose lifecycle and mixer settings.
 */
@Composable
fun BindBackgroundMusic(
    soundEnabled: Boolean,
    masterVolume: Float = 1.0f,
    musicEnabled: Boolean = true,
    musicVolume: Float = 0.7f
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val musicPlayer = remember(context) { BackgroundMusicPlayer(context) }

    LaunchedEffect(musicPlayer, soundEnabled, masterVolume, musicEnabled, musicVolume) {
        musicPlayer.setAudioSettings(
            soundEnabled = soundEnabled,
            masterVolume = masterVolume,
            musicEnabled = musicEnabled,
            musicVolume = musicVolume
        )
    }

    DisposableEffect(lifecycleOwner, musicPlayer) {
        if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
            musicPlayer.onResume()
        }
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> musicPlayer.onResume()
                Lifecycle.Event.ON_PAUSE -> musicPlayer.onPause()
                Lifecycle.Event.ON_DESTROY -> musicPlayer.release()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            musicPlayer.release()
        }
    }
}
