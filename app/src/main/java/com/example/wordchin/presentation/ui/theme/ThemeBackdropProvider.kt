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
import com.example.R
import kotlinx.coroutines.delay
import java.util.Calendar
import kotlin.random.Random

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

data class GameplayBackdrop(
    @DrawableRes val resId: Int,
    val isNight: Boolean,
    val isCleanParchment: Boolean = false
)

/**
 * Central registry for all daytime and night/twilight gameplay background images.
 *
 * Picks backgrounds randomly without immediately repeating the last shown scene.
 * Night backgrounds are automatically chosen whenever dark mode is active
 * (dark hours, low ambient light, system dark theme, or manual toggle).
 */
object NightBackdropRegistry {
    @DrawableRes
    val DAY_PARCHMENT_BACKGROUNDS: List<Int> = listOf(
        R.drawable.bg_day_parchment_gold,
        R.drawable.bg_day_parchment_turquoise,
        R.drawable.bg_day_parchment_blue,
        R.drawable.bg_day_parchment_botanical,
        R.drawable.bg_day_parchment_tile,
        R.drawable.bg_day_parchment_crimson
    )

    @DrawableRes
    val DAY_SCENE_BACKGROUNDS: List<Int> = listOf(
        R.drawable.bg_day_hafez,
        R.drawable.bg_day_saadi,
        R.drawable.bg_day_avicenna,
        R.drawable.bg_day_persepolis,
        R.drawable.bg_day_darius,
        R.drawable.bg_day_cyrus,
        R.drawable.bg_day_spring_banquet,
        R.drawable.bg_day_khosrow_shirin,
        R.drawable.bg_day_rostam_sohrab,
        R.drawable.bg_day_polo_court,
        R.drawable.bg_day_rostam_wrestle,
        R.drawable.bg_day_simorgh_zal,
        R.drawable.bg_day_farhad_shirin,
        R.drawable.bg_day_carpet_eslimi,
        R.drawable.bg_day_river_picnic,
        R.drawable.bg_day_courtyard_pond,
        R.drawable.bg_day_garden_dance,
        R.drawable.bg_day_spring_polo,
        R.drawable.bg_day_ferdowsi_picnic
    )

    @DrawableRes
    val DAY_GAMEPLAY_BACKGROUNDS: List<Int> = DAY_PARCHMENT_BACKGROUNDS + DAY_SCENE_BACKGROUNDS

    @DrawableRes
    val NIGHT_GAMEPLAY_BACKGROUNDS: List<Int> = listOf(
        R.drawable.bg_night_ferdowsi,
        R.drawable.bg_night_quran_gate_a,
        R.drawable.bg_night_siosepol,
        R.drawable.bg_night_stained_glass_dusk,
        R.drawable.bg_night_arch_mosque,
        R.drawable.bg_night_stained_glass_stars,
        R.drawable.bg_night_quran_gate_b,
        R.drawable.bg_night_ivan_twilight,
        R.drawable.bg_night_courtyard_twilight,
        R.drawable.bg_night_tile_arch_stars,
        R.drawable.bg_night_tea_couple
    )

    private val parchmentSet: Set<Int> = DAY_PARCHMENT_BACKGROUNDS.toSet()

    /**
     * Optional night-time home screen background drawable.
     * Kept null so HomeScreen preserves exact frame alignment with its mode cards + soft night veil.
     */
    @DrawableRes
    val NIGHT_HOME_BACKGROUND: Int? = null

    /**
     * Picks a random night background drawable for the given stage.
     */
    @DrawableRes
    fun pickNightGameplayBackground(stageNumber: Long = 1L): Int? {
        if (NIGHT_GAMEPLAY_BACKGROUNDS.isEmpty()) return null
        val index = ((stageNumber - 1L).coerceAtLeast(0L) % NIGHT_GAMEPLAY_BACKGROUNDS.size).toInt()
        return NIGHT_GAMEPLAY_BACKGROUNDS[index]
    }

    /**
     * Picks a random gameplay backdrop matching [isNightMode], avoiding immediate repeats.
     */
    fun pickRandomBackdrop(isNightMode: Boolean, excludeResId: Int? = null): GameplayBackdrop {
        val pool = if (isNightMode) NIGHT_GAMEPLAY_BACKGROUNDS else DAY_GAMEPLAY_BACKGROUNDS
        val candidates = if (excludeResId != null && pool.size > 1) {
            pool.filter { it != excludeResId }
        } else {
            pool
        }
        val chosen = candidates[Random.nextInt(candidates.size)]
        return GameplayBackdrop(
            resId = chosen,
            isNight = isNightMode,
            isCleanParchment = !isNightMode && chosen in parchmentSet
        )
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
