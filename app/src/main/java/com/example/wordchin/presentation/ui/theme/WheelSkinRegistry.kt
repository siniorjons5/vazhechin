package com.example.wordchin.presentation.ui.theme

import androidx.annotation.DrawableRes
import com.example.R

/**
 * Metadata for selectable 8-slot letter-wheel skins (only the 6 user-provided gem-inlaid wheels).
 */
data class WheelSkinOption(
    val id: Int,
    val titlePersian: String,
    @DrawableRes val drawableRes: Int
)

/**
 * Registry of all 6 eight-slot letter-wheel skins and 20 real precious gemstone filler sprites.
 */
object WheelSkinRegistry {
    const val DEFAULT_SKIN_ID = 1

    val ALL_SKINS: List<WheelSkinOption> = listOf(
        WheelSkinOption(1, "فیروزه", R.drawable.wheel_skin_01),
        WheelSkinOption(2, "یاقوت", R.drawable.wheel_skin_02),
        WheelSkinOption(3, "زمرد", R.drawable.wheel_skin_03),
        WheelSkinOption(4, "یاقوت کبود", R.drawable.wheel_skin_04),
        WheelSkinOption(5, "آمیتیست", R.drawable.wheel_skin_05),
        WheelSkinOption(6, "کهربا", R.drawable.wheel_skin_06)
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
