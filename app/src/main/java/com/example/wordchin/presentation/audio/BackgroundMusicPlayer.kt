package com.example.wordchin.presentation.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.ToneGenerator
import androidx.annotation.RawRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.R
import java.io.File
import kotlin.math.roundToInt

/**
 * Represents a selectable background music track or playback mode in Wordchin.
 */
data class MusicTrackOption(
    val id: String,
    val titlePersian: String,
    @RawRes val rawResId: Int? = null
)

/**
 * Registry of built-in background music tracks plus random & custom-file modes.
 */
object MusicTrackRegistry {
    const val TRACK_ID_RANDOM = "random"
    const val TRACK_ID_WORDCHIN = "bgm_wordchin"
    const val TRACK_ID_RAINY = "bgm_rainy_wordscapes"
    const val TRACK_ID_RESONANCE_1 = "bgm_gentle_resonances_1"
    const val TRACK_ID_RESONANCE_2 = "bgm_gentle_resonances_2"
    const val TRACK_ID_CUSTOM = "custom_audio"

    val BUNDLED_TRACKS = listOf(
        MusicTrackOption(TRACK_ID_WORDCHIN, "نغمه واژه‌چین", R.raw.bgm_wordchin),
        MusicTrackOption(TRACK_ID_RAINY, "باران آرامش", R.raw.bgm_rainy_wordscapes),
        MusicTrackOption(TRACK_ID_RESONANCE_1, "طنین ملایم ۱", R.raw.bgm_gentle_resonances_1),
        MusicTrackOption(TRACK_ID_RESONANCE_2, "طنین ملایم ۲", R.raw.bgm_gentle_resonances_2)
    )

    val ALL_PRESETS = listOf(
        MusicTrackOption(TRACK_ID_RANDOM, "پخش تصادفی (همه آهنگ‌ها)", null)
    ) + BUNDLED_TRACKS

    fun titleFor(trackId: String, customTrackName: String = ""): String {
        if (trackId == TRACK_ID_CUSTOM) {
            return customTrackName.ifBlank { "آهنگ دلخواه شما" }
        }
        return ALL_PRESETS.firstOrNull { it.id == trackId }?.titlePersian
            ?: ALL_PRESETS.first().titlePersian
    }

    fun bundledOptionFor(trackId: String): MusicTrackOption? {
        return BUNDLED_TRACKS.firstOrNull { it.id == trackId }
    }
}

/**
 * Manages background music playback from bundled raw MP3 tracks or a user-picked audio file.
 * Supports:
 * - Selecting a specific bundled track, custom audio file, or random shuffle across built-in tracks.
 * - Loop mode (`loopEnabled`): repeats the active track continuously; when off, advances to the next track.
 * - Independent master & music volume sliders with instant mute/unmute transitions.
 */
class BackgroundMusicPlayer(context: Context) {

    private val appContext = context.applicationContext

    private val audioAttributes = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_GAME)
        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
        .build()

    private var mediaPlayer: MediaPlayer? = null
    private var lastPlayedTrackId: String? = null
    private var isPrepared = false
    private var isPreparing = false
    private var isSoundEnabled = true
    private var masterVolume = 1.0f
    private var isMusicEnabled = true
    private var musicVolume = 0.7f
    private var selectedTrackId = MusicTrackRegistry.TRACK_ID_RANDOM
    private var customTrackPath = ""
    private var loopEnabled = false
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

    fun setAudioSettings(
        soundEnabled: Boolean,
        masterVolume: Float,
        musicEnabled: Boolean,
        musicVolume: Float,
        selectedTrackId: String = this.selectedTrackId,
        customTrackPath: String = this.customTrackPath,
        loopEnabled: Boolean = this.loopEnabled
    ) {
        if (isReleased) return
        val wasPlayingAllowed = shouldPlayMusic
        val trackChanged = selectedTrackId != this.selectedTrackId ||
            (selectedTrackId == MusicTrackRegistry.TRACK_ID_CUSTOM && customTrackPath != this.customTrackPath)
        val loopChanged = loopEnabled != this.loopEnabled

        this.isSoundEnabled = soundEnabled
        this.masterVolume = masterVolume.coerceIn(0f, 1f)
        this.isMusicEnabled = musicEnabled
        this.musicVolume = musicVolume.coerceIn(0f, 1f)
        this.selectedTrackId = selectedTrackId
        this.customTrackPath = customTrackPath
        this.loopEnabled = loopEnabled

        val vol = effectiveVolume
        applyVolumeSafely(vol)

        if (loopChanged) {
            applyLoopingSafely(loopEnabled)
        }

        if (trackChanged) {
            releasePlayer()
            if (shouldPlayMusic && isResumed) {
                playSelectedOrNextTrack()
            }
            return
        }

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

    private fun applyLoopingSafely(loop: Boolean) {
        val player = mediaPlayer ?: return
        if (!isPrepared) return
        try {
            player.isLooping = loop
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
                player.isLooping = loopEnabled
                if (!player.isPlaying) {
                    player.start()
                }
            } catch (_: IllegalStateException) {
                playSelectedOrNextTrack()
            }
        } else if (!isPreparing) {
            playSelectedOrNextTrack()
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

    private fun resolveTrackToPlay(advancingAfterCompletion: Boolean): TrackSource {
        // Custom user audio file
        if (selectedTrackId == MusicTrackRegistry.TRACK_ID_CUSTOM && customTrackPath.isNotBlank()) {
            val file = File(customTrackPath)
            if (file.exists() && file.canRead() && file.length() > 0L) {
                return TrackSource.CustomFile(file)
            }
        }

        // Fixed bundled track chosen
        val explicitTrack = MusicTrackRegistry.bundledOptionFor(selectedTrackId)
        if (explicitTrack != null && explicitTrack.rawResId != null) {
            if (!advancingAfterCompletion || loopEnabled) {
                lastPlayedTrackId = explicitTrack.id
                return TrackSource.Bundled(explicitTrack.id, explicitTrack.rawResId)
            }
            // Loop is OFF and the fixed track finished: advance to the next bundled track smoothly
            val bundled = MusicTrackRegistry.BUNDLED_TRACKS
            val currentIdx = bundled.indexOfFirst { it.id == (lastPlayedTrackId ?: explicitTrack.id) }
            val next = bundled[(currentIdx + 1).coerceAtLeast(0) % bundled.size]
            lastPlayedTrackId = next.id
            return TrackSource.Bundled(next.id, next.rawResId!!)
        }

        // Random shuffle mode
        val bundled = MusicTrackRegistry.BUNDLED_TRACKS
        val candidates = if (bundled.size > 1 && lastPlayedTrackId != null) {
            bundled.filter { it.id != lastPlayedTrackId }
        } else {
            bundled
        }
        val selected = candidates.random()
        lastPlayedTrackId = selected.id
        return TrackSource.Bundled(selected.id, selected.rawResId!!)
    }

    private fun playSelectedOrNextTrack(advancingAfterCompletion: Boolean = false) {
        if (isReleased || !shouldPlayMusic || !isResumed) return
        releasePlayer()

        val source = resolveTrackToPlay(advancingAfterCompletion)
        try {
            val player = MediaPlayer()
            isPreparing = true
            isPrepared = false
            mediaPlayer = player

            player.setAudioAttributes(audioAttributes)
            when (source) {
                is TrackSource.Bundled -> {
                    val afd = appContext.resources.openRawResourceFd(source.rawResId) ?: run {
                        releasePlayer()
                        return
                    }
                    afd.use { descriptor ->
                        player.setDataSource(
                            descriptor.fileDescriptor,
                            descriptor.startOffset,
                            descriptor.length
                        )
                    }
                }
                is TrackSource.CustomFile -> {
                    player.setDataSource(source.file.absolutePath)
                }
            }

            val initialVolume = effectiveVolume
            player.setVolume(initialVolume, initialVolume)
            player.isLooping = loopEnabled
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
                    readyPlayer.isLooping = loopEnabled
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
                    playSelectedOrNextTrack(advancingAfterCompletion = !loopEnabled)
                } else {
                    releasePlayer()
                }
            }
            player.setOnErrorListener { failedPlayer, _, _ ->
                if (mediaPlayer === failedPlayer) {
                    releasePlayer()
                    // If a custom file failed to decode, fall back cleanly to bundled track
                    if (source is TrackSource.CustomFile && shouldPlayMusic && isResumed) {
                        selectedTrackId = MusicTrackRegistry.TRACK_ID_RANDOM
                        playSelectedOrNextTrack(advancingAfterCompletion = false)
                    }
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

    private sealed interface TrackSource {
        data class Bundled(val id: String, @RawRes val rawResId: Int) : TrackSource
        data class CustomFile(val file: File) : TrackSource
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
 * Attaches background music playback to the active Compose lifecycle, mixer settings,
 * selected track, custom audio file, and loop mode.
 */
@Composable
fun BindBackgroundMusic(
    soundEnabled: Boolean,
    masterVolume: Float = 1.0f,
    musicEnabled: Boolean = true,
    musicVolume: Float = 0.7f,
    selectedTrackId: String = MusicTrackRegistry.TRACK_ID_RANDOM,
    customTrackPath: String = "",
    loopEnabled: Boolean = false
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val musicPlayer = remember(context) { BackgroundMusicPlayer(context) }

    LaunchedEffect(
        musicPlayer,
        soundEnabled,
        masterVolume,
        musicEnabled,
        musicVolume,
        selectedTrackId,
        customTrackPath,
        loopEnabled
    ) {
        musicPlayer.setAudioSettings(
            soundEnabled = soundEnabled,
            masterVolume = masterVolume,
            musicEnabled = musicEnabled,
            musicVolume = musicVolume,
            selectedTrackId = selectedTrackId,
            customTrackPath = customTrackPath,
            loopEnabled = loopEnabled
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
