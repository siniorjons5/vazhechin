package com.example.wordchin.data.repository

import android.content.Context
import android.content.SharedPreferences
import com.example.wordchin.presentation.ui.theme.DarkModePreference

data class EyeCareSettings(
    val darkModePreference: DarkModePreference = DarkModePreference.AUTO,
    val eyeRestReminderEnabled: Boolean = true,
    val warmFilterEnabled: Boolean = true
)

/**
 * Lightweight SharedPreferences persistence for Wordchin eye-care and night-theme toggles.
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
            warmFilterEnabled = p.getBoolean(KEY_WARM_FILTER, true)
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

    companion object {
        private const val PREFS_NAME = "wordchin_eye_care_prefs"
        private const val KEY_DARK_MODE = "dark_mode_preference"
        private const val KEY_EYE_REST = "eye_rest_reminder_enabled"
        private const val KEY_WARM_FILTER = "warm_filter_enabled"
    }
}
