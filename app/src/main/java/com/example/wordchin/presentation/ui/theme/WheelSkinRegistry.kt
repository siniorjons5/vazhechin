package com.example.wordchin.presentation.ui.theme

import androidx.annotation.DrawableRes
import com.example.R
import kotlin.math.PI

/**
 * Metadata and measured slot geometry for selectable 8-slot letter-wheel skins.
 */
data class WheelSkinOption(
    val id: Int,
    val titlePersian: String,
    @DrawableRes val drawableRes: Int,
    val slotAngleOffsetRad: Float = (PI / 8.0).toFloat(),
    val slotOrbitRatio: Float = 0.643f,
    val padDiameterRatio: Float = 0.240f,
    val gemDiameterRatio: Float = 0.935f
)

/**
 * Registry of all 11 eight-slot letter-wheel skins and 20 real precious gemstone filler sprites.
 */
object WheelSkinRegistry {
    const val DEFAULT_SKIN_ID = 1

    private const val HERO_ORBIT_RATIO = 0.650f
    private const val HERO_PAD_RATIO = 0.224f
    private const val HERO_GEM_RATIO = 0.86f
    private val ARTISAN_OFFSET_RAD = (PI / 8.0).toFloat()
    private const val ARTISAN_ORBIT_RATIO = 0.643f
    private const val ARTISAN_PAD_RATIO = 0.240f
    private const val ARTISAN_GEM_RATIO = 0.935f

    val ALL_SKINS: List<WheelSkinOption> = listOf(
        WheelSkinOption(
            id = 1,
            titlePersian = "چوب و فیروزه",
            drawableRes = R.drawable.wheel_skin_01,
            slotAngleOffsetRad = 0f,
            slotOrbitRatio = HERO_ORBIT_RATIO,
            padDiameterRatio = HERO_PAD_RATIO,
            gemDiameterRatio = HERO_GEM_RATIO
        ),
        WheelSkinOption(
            id = 2,
            titlePersian = "چوب منبت‌کاری",
            drawableRes = R.drawable.wheel_skin_02,
            slotAngleOffsetRad = ARTISAN_OFFSET_RAD,
            slotOrbitRatio = ARTISAN_ORBIT_RATIO,
            padDiameterRatio = ARTISAN_PAD_RATIO,
            gemDiameterRatio = ARTISAN_GEM_RATIO
        ),
        WheelSkinOption(
            id = 3,
            titlePersian = "مس حکاکی شده",
            drawableRes = R.drawable.wheel_skin_03,
            slotAngleOffsetRad = ARTISAN_OFFSET_RAD,
            slotOrbitRatio = ARTISAN_ORBIT_RATIO,
            padDiameterRatio = ARTISAN_PAD_RATIO,
            gemDiameterRatio = ARTISAN_GEM_RATIO
        ),
        WheelSkinOption(
            id = 4,
            titlePersian = "روی حکاکی شده",
            drawableRes = R.drawable.wheel_skin_04,
            slotAngleOffsetRad = ARTISAN_OFFSET_RAD,
            slotOrbitRatio = ARTISAN_ORBIT_RATIO,
            padDiameterRatio = ARTISAN_PAD_RATIO,
            gemDiameterRatio = ARTISAN_GEM_RATIO
        ),
        WheelSkinOption(
            id = 5,
            titlePersian = "طرح مینیاتوری",
            drawableRes = R.drawable.wheel_skin_05,
            slotAngleOffsetRad = ARTISAN_OFFSET_RAD,
            slotOrbitRatio = ARTISAN_ORBIT_RATIO,
            padDiameterRatio = ARTISAN_PAD_RATIO,
            gemDiameterRatio = ARTISAN_GEM_RATIO
        ),
        WheelSkinOption(
            id = 6,
            titlePersian = "فیروزه‌کوبی",
            drawableRes = R.drawable.wheel_skin_06,
            slotAngleOffsetRad = ARTISAN_OFFSET_RAD,
            slotOrbitRatio = ARTISAN_ORBIT_RATIO,
            padDiameterRatio = ARTISAN_PAD_RATIO,
            gemDiameterRatio = ARTISAN_GEM_RATIO
        ),
        WheelSkinOption(
            id = 7,
            titlePersian = "خاتم‌کاری",
            drawableRes = R.drawable.wheel_skin_07,
            slotAngleOffsetRad = ARTISAN_OFFSET_RAD,
            slotOrbitRatio = ARTISAN_ORBIT_RATIO,
            padDiameterRatio = ARTISAN_PAD_RATIO,
            gemDiameterRatio = ARTISAN_GEM_RATIO
        ),
        WheelSkinOption(
            id = 8,
            titlePersian = "میناکاری",
            drawableRes = R.drawable.wheel_skin_08,
            slotAngleOffsetRad = ARTISAN_OFFSET_RAD,
            slotOrbitRatio = ARTISAN_ORBIT_RATIO,
            padDiameterRatio = ARTISAN_PAD_RATIO,
            gemDiameterRatio = ARTISAN_GEM_RATIO
        ),
        WheelSkinOption(
            id = 9,
            titlePersian = "عاج تراشیده شده",
            drawableRes = R.drawable.wheel_skin_09,
            slotAngleOffsetRad = ARTISAN_OFFSET_RAD,
            slotOrbitRatio = ARTISAN_ORBIT_RATIO,
            padDiameterRatio = ARTISAN_PAD_RATIO,
            gemDiameterRatio = ARTISAN_GEM_RATIO
        ),
        WheelSkinOption(
            id = 10,
            titlePersian = "برنج حکاکی شده",
            drawableRes = R.drawable.wheel_skin_10,
            slotAngleOffsetRad = ARTISAN_OFFSET_RAD,
            slotOrbitRatio = ARTISAN_ORBIT_RATIO,
            padDiameterRatio = ARTISAN_PAD_RATIO,
            gemDiameterRatio = ARTISAN_GEM_RATIO
        ),
        WheelSkinOption(
            id = 11,
            titlePersian = "سنگ لاجورد",
            drawableRes = R.drawable.wheel_skin_11,
            slotAngleOffsetRad = ARTISAN_OFFSET_RAD,
            slotOrbitRatio = ARTISAN_ORBIT_RATIO,
            padDiameterRatio = ARTISAN_PAD_RATIO,
            gemDiameterRatio = ARTISAN_GEM_RATIO
        )
    )

    val GEMSTONE_DRAWABLES: List<Int> = listOf(
        R.drawable.gem_01,
        R.drawable.gem_02,
        R.drawable.gem_03,
        R.drawable.gem_04,
        R.drawable.gem_05,
        R.drawable.gem_06,
        R.drawable.gem_07,
        R.drawable.gem_08,
        R.drawable.gem_09,
        R.drawable.gem_10,
        R.drawable.gem_11,
        R.drawable.gem_12,
        R.drawable.gem_13,
        R.drawable.gem_14,
        R.drawable.gem_15,
        R.drawable.gem_16,
        R.drawable.gem_17,
        R.drawable.gem_18,
        R.drawable.gem_19,
        R.drawable.gem_20
    )

    fun optionFor(skinId: Int): WheelSkinOption {
        return ALL_SKINS.firstOrNull { it.id == skinId } ?: ALL_SKINS.first()
    }
}
