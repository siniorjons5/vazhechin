package com.example.wordchin.data.repository

import android.content.Context
import android.content.SharedPreferences
import com.example.wordchin.presentation.ui.theme.DarkModePreference
import com.example.wordchin.presentation.ui.theme.WheelSkinRegistry

data class EyeCareSettings(
    val darkModePreference: DarkModePreference = DarkModePreference.AUTO,
    val eyeRestReminderEnabled: Boolean = true,
    val warmFilterEnabled: Boolean = true,
    val selectedWheelSkinId: Int = WheelSkinRegistry.DEFAULT_SKIN_ID,
    val spentCoins: Long = 0L,
    val needsContinuePrompt: Boolean = false,
    val soundEnabled: Boolean = true,
    val masterVolume: Float = 1.0f,
    val musicEnabled: Boolean = true,
    val musicVolume: Float = 0.7f,
    val sfxEnabled: Boolean = true,
    val sfxVolume: Float = 0.85f,
    val selectedMusicTrackId: String = EyeCarePreferencesStore.DEFAULT_MUSIC_TRACK_ID,
    val musicLoopEnabled: Boolean = false,
    val customMusicTrackName: String = "",
    val customMusicTrackPath: String = "",
    val redHintSwapStageNumber: Long = 0L,
    val availableHints: Int = EyeCarePreferencesStore.MAX_AVAILABLE_HINTS,
    val highestRewardedHintStageNumber: Long = 1L,
    val foundWordsBoxOpacity: Float = EyeCarePreferencesStore.DEFAULT_FOUND_WORDS_OPACITY
)

/**
 * Lightweight SharedPreferences persistence for Wordchin eye-care, night-theme, wheel skin,
 * coin-spend ledger, continue/restart prompt state, hint limiter, found-words panel opacity,
 * and advanced audio mixer settings.
 */
class EyeCarePreferencesStore(context: Context?) {
    private val prefs: SharedPreferences? =
        context?.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun load(): EyeCareSettings {
        val p = prefs ?: return EyeCareSettings()
        val modeName = p.getString(KEY_DARK_MODE, DarkModePreference.AUTO.name)
        val mode = DarkModePreference.entries.firstOrNull { it.name == modeName }
            ?: DarkModePreference.AUTO
        return EyeCareSettings(
            darkModePreference = mode,
            eyeRestReminderEnabled = p.getBoolean(KEY_EYE_REST, true),
            warmFilterEnabled = p.getBoolean(KEY_WARM_FILTER, true),
            selectedWheelSkinId = p.getInt(KEY_WHEEL_SKIN_ID, WheelSkinRegistry.DEFAULT_SKIN_ID)
                .let { WheelSkinRegistry.optionFor(it).id },
            spentCoins = p.getLong(KEY_SPENT_COINS, 0L).coerceAtLeast(0L),
            needsContinuePrompt = p.getBoolean(KEY_NEEDS_CONTINUE_PROMPT, false),
            soundEnabled = p.getBoolean(KEY_SOUND_ENABLED, true),
            masterVolume = p.getFloat(KEY_MASTER_VOLUME, 1.0f).coerceIn(0f, 1f),
            musicEnabled = p.getBoolean(KEY_MUSIC_ENABLED, true),
            musicVolume = p.getFloat(KEY_MUSIC_VOLUME, 0.7f).coerceIn(0f, 1f),
            sfxEnabled = p.getBoolean(KEY_SFX_ENABLED, true),
            sfxVolume = p.getFloat(KEY_SFX_VOLUME, 0.85f).coerceIn(0f, 1f),
            selectedMusicTrackId = p.getString(KEY_SELECTED_MUSIC_TRACK, DEFAULT_MUSIC_TRACK_ID)
                ?: DEFAULT_MUSIC_TRACK_ID,
            musicLoopEnabled = p.getBoolean(KEY_MUSIC_LOOP_ENABLED, false),
            customMusicTrackName = p.getString(KEY_CUSTOM_MUSIC_NAME, "") ?: "",
            customMusicTrackPath = p.getString(KEY_CUSTOM_MUSIC_PATH, "") ?: "",
            redHintSwapStageNumber = p.getLong(KEY_RED_HINT_SWAP_STAGE, 0L),
            availableHints = p.getInt(KEY_AVAILABLE_HINTS, MAX_AVAILABLE_HINTS)
                .coerceIn(0, MAX_AVAILABLE_HINTS),
            highestRewardedHintStageNumber = p.getLong(KEY_HIGHEST_REWARDED_HINT_STAGE, 1L)
                .coerceAtLeast(1L),
            foundWordsBoxOpacity = p.getFloat(KEY_FOUND_WORDS_OPACITY, DEFAULT_FOUND_WORDS_OPACITY)
                .coerceIn(MIN_FOUND_WORDS_OPACITY, 1f)
        )
    }

    fun saveDarkModePreference(mode: DarkModePreference) {
        prefs?.edit()?.putString(KEY_DARK_MODE, mode.name)?.apply()
    }

    fun saveEyeRestReminderEnabled(enabled: Boolean) {
        prefs?.edit()?.putBoolean(KEY_EYE_REST, enabled)?.apply()
    }

    fun saveWarmFilterEnabled(enabled: Boolean) {
        prefs?.edit()?.putBoolean(KEY_WARM_FILTER, enabled)?.apply()
    }

    fun saveSelectedWheelSkinId(skinId: Int) {
        val validId = WheelSkinRegistry.optionFor(skinId).id
        prefs?.edit()?.putInt(KEY_WHEEL_SKIN_ID, validId)?.apply()
    }

    fun saveSpentCoins(amount: Long) {
        prefs?.edit()?.putLong(KEY_SPENT_COINS, amount.coerceAtLeast(0L))?.apply()
    }

    fun saveNeedsContinuePrompt(needed: Boolean) {
        prefs?.edit()?.putBoolean(KEY_NEEDS_CONTINUE_PROMPT, needed)?.apply()
    }

    fun saveSoundEnabled(enabled: Boolean) {
        prefs?.edit()?.putBoolean(KEY_SOUND_ENABLED, enabled)?.apply()
    }

    fun saveMasterVolume(volume: Float) {
        prefs?.edit()?.putFloat(KEY_MASTER_VOLUME, volume.coerceIn(0f, 1f))?.apply()
    }

    fun saveMusicEnabled(enabled: Boolean) {
        prefs?.edit()?.putBoolean(KEY_MUSIC_ENABLED, enabled)?.apply()
    }

    fun saveMusicVolume(volume: Float) {
        prefs?.edit()?.putFloat(KEY_MUSIC_VOLUME, volume.coerceIn(0f, 1f))?.apply()
    }

    fun saveSfxEnabled(enabled: Boolean) {
        prefs?.edit()?.putBoolean(KEY_SFX_ENABLED, enabled)?.apply()
    }

    fun saveSfxVolume(volume: Float) {
        prefs?.edit()?.putFloat(KEY_SFX_VOLUME, volume.coerceIn(0f, 1f))?.apply()
    }

    fun saveSelectedMusicTrackId(trackId: String) {
        prefs?.edit()?.putString(KEY_SELECTED_MUSIC_TRACK, trackId)?.apply()
    }

    fun saveMusicLoopEnabled(enabled: Boolean) {
        prefs?.edit()?.putBoolean(KEY_MUSIC_LOOP_ENABLED, enabled)?.apply()
    }

    fun saveCustomMusicTrack(name: String, path: String) {
        prefs?.edit()
            ?.putString(KEY_CUSTOM_MUSIC_NAME, name)
            ?.putString(KEY_CUSTOM_MUSIC_PATH, path)
            ?.apply()
    }

    fun saveRedHintSwapStageNumber(stageNumber: Long) {
        prefs?.edit()?.putLong(KEY_RED_HINT_SWAP_STAGE, stageNumber.coerceAtLeast(0L))?.apply()
    }

    fun saveAvailableHints(count: Int) {
        prefs?.edit()?.putInt(KEY_AVAILABLE_HINTS, count.coerceIn(0, MAX_AVAILABLE_HINTS))?.apply()
    }

    fun saveHighestRewardedHintStageNumber(stageNumber: Long) {
        prefs?.edit()?.putLong(KEY_HIGHEST_REWARDED_HINT_STAGE, stageNumber.coerceAtLeast(1L))?.apply()
    }

    fun saveFoundWordsBoxOpacity(opacity: Float) {
        prefs?.edit()?.putFloat(KEY_FOUND_WORDS_OPACITY, opacity.coerceIn(MIN_FOUND_WORDS_OPACITY, 1f))?.apply()
    }

    companion object {
        const val DEFAULT_MUSIC_TRACK_ID = "random"
        const val MAX_AVAILABLE_HINTS = 5
        const val DEFAULT_FOUND_WORDS_OPACITY = 0.85f
        const val MIN_FOUND_WORDS_OPACITY = 0.15f
        private const val PREFS_NAME = "wordchin_eye_care_prefs"
        private const val KEY_DARK_MODE = "dark_mode_preference"
        private const val KEY_EYE_REST = "eye_rest_reminder_enabled"
        private const val KEY_WARM_FILTER = "warm_filter_enabled"
        private const val KEY_WHEEL_SKIN_ID = "selected_wheel_skin_id"
        private const val KEY_SPENT_COINS = "spent_coins_total"
        private const val KEY_NEEDS_CONTINUE_PROMPT = "needs_continue_prompt"
        private const val KEY_SOUND_ENABLED = "audio_sound_enabled"
        private const val KEY_MASTER_VOLUME = "audio_master_volume"
        private const val KEY_MUSIC_ENABLED = "audio_music_enabled"
        private const val KEY_MUSIC_VOLUME = "audio_music_volume"
        private const val KEY_SFX_ENABLED = "audio_sfx_enabled"
        private const val KEY_SFX_VOLUME = "audio_sfx_volume"
        private const val KEY_SELECTED_MUSIC_TRACK = "audio_selected_music_track"
        private const val KEY_MUSIC_LOOP_ENABLED = "audio_music_loop_enabled"
        private const val KEY_CUSTOM_MUSIC_NAME = "audio_custom_music_name"
        private const val KEY_CUSTOM_MUSIC_PATH = "audio_custom_music_path"
        private const val KEY_RED_HINT_SWAP_STAGE = "red_hint_swap_stage_number"
        private const val KEY_AVAILABLE_HINTS = "global_available_hints"
        private const val KEY_HIGHEST_REWARDED_HINT_STAGE = "highest_rewarded_hint_stage"
        private const val KEY_FOUND_WORDS_OPACITY = "found_words_box_opacity"
    }
}
