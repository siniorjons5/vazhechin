package com.example.wordchin.presentation.ui.theme

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.annotation.DrawableRes
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.delay
import java.util.Calendar

/**
 * User preference for Wordchin's eye-care dark theme.
 */
enum class DarkModePreference {
    /** Automatically switches using dark hours (19:00-06:00), low ambient light sensor, or system dark theme. */
    AUTO,
    /** Always use warm night theme and night backgrounds. */
    ON,
    /** Always use bright daytime parchment theme. */
    OFF
}

/**
 * Central registry for day/night background images.
 *
 * When night background drawables are added later to `res/drawable/`, simply list their
 * resource IDs in [NIGHT_GAMEPLAY_BACKGROUNDS] or set [NIGHT_HOME_BACKGROUND]. The engine
 * automatically selects them during dark hours, low ambient light, or manual Night mode.
 */
object NightBackdropRegistry {
    /**
     * Drawable resource IDs for night-time gameplay backgrounds (e.g., R.drawable.bg_night_1).
     * Empty by default — falls back to the procedural warm-dark Persian star-tile backdrop.
     */
    @DrawableRes
    val NIGHT_GAMEPLAY_BACKGROUNDS: List<Int> = emptyList()

    /**
     * Optional night-time home screen background drawable (e.g., R.drawable.home_background_night).
     * Null by default — applies a calm dimmed warm-night veil over the standard home artwork.
     */
    @DrawableRes
    val NIGHT_HOME_BACKGROUND: Int? = null

    /**
     * Selects the night gameplay background for a given [stageNumber], rotating smoothly
     * across registered night images when multiple are provided.
     */
    @DrawableRes
    fun pickNightGameplayBackground(stageNumber: Long = 1L): Int? {
        if (NIGHT_GAMEPLAY_BACKGROUNDS.isEmpty()) return null
        val index = ((stageNumber - 1L).coerceAtLeast(0L) % NIGHT_GAMEPLAY_BACKGROUNDS.size).toInt()
        return NIGHT_GAMEPLAY_BACKGROUNDS[index]
    }
}

/**
 * Returns whether night/dark hours are active (19:00 through 05:59 local time).
 */
fun isDarkHourNow(): Boolean {
    val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
    return hour >= 19 || hour < 6
}

/**
 * Resolves whether Wordchin should currently render in Night mode based on user preference,
 * system dark mode, time of day, and optional ambient light sensor (gracefully ignored if absent).
 */
@Composable
fun rememberEffectiveNightMode(preference: DarkModePreference): Boolean {
    val systemDark = isSystemInDarkTheme()
    val context = LocalContext.current

    var isDarkHour by remember { mutableStateOf(isDarkHourNow()) }
    var isLowAmbientLight by remember { mutableStateOf(false) }

    LaunchedEffect(preference) {
        if (preference == DarkModePreference.AUTO) {
            while (true) {
                isDarkHour = isDarkHourNow()
                delay(60_000L)
            }
        }
    }

    DisposableEffect(context, preference) {
        if (preference != DarkModePreference.AUTO) {
            isLowAmbientLight = false
            return@DisposableEffect onDispose {}
        }

        val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        val lightSensor = sensorManager?.getDefaultSensor(Sensor.TYPE_LIGHT)
        if (sensorManager == null || lightSensor == null) {
            return@DisposableEffect onDispose {}
        }

        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent?) {
                val lux = event?.values?.firstOrNull() ?: return
                // Hysteresis avoids flickering near the threshold
                isLowAmbientLight = if (isLowAmbientLight) {
                    lux < 40f
                } else {
                    lux < 18f
                }
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }

        sensorManager.registerListener(listener, lightSensor, SensorManager.SENSOR_DELAY_NORMAL)
        onDispose {
            sensorManager.unregisterListener(listener)
        }
    }

    return when (preference) {
        DarkModePreference.ON -> true
        DarkModePreference.OFF -> false
        DarkModePreference.AUTO -> systemDark || isDarkHour || isLowAmbientLight
    }
}
