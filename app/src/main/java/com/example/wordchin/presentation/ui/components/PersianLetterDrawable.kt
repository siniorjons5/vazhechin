package com.example.wordchin.presentation.ui.components

import androidx.annotation.DrawableRes
import com.example.R

/**
 * Maps Persian (and Arabic fallback) letters to the classic ivory/gold (unselected) and
 * glowing jewel (selected) circular letter medallion drawables.
 */
object PersianLetterDrawable {

    @DrawableRes
    fun drawableFor(char: Char): Int? = when (char) {
        'آ', 'أ', 'إ' -> R.drawable.ic_tile_classic_alef_madda
        'ا' -> R.drawable.ic_tile_classic_alef
        'ب' -> R.drawable.ic_tile_classic_beh
        'پ' -> R.drawable.ic_tile_classic_peh
        'ت' -> R.drawable.ic_tile_classic_teh
        'ث' -> R.drawable.ic_tile_classic_theh
        'ج' -> R.drawable.ic_tile_classic_jeem
        'چ' -> R.drawable.ic_tile_classic_cheh
        'ح' -> R.drawable.ic_tile_classic_hah
        'خ' -> R.drawable.ic_tile_classic_khah
        'د' -> R.drawable.ic_tile_classic_dal
        'ذ' -> R.drawable.ic_tile_classic_zal
        'ر' -> R.drawable.ic_tile_classic_reh
        'ز' -> R.drawable.ic_tile_classic_zeh
        'ژ' -> R.drawable.ic_tile_classic_jeh
        'س' -> R.drawable.ic_tile_classic_seen
        'ش' -> R.drawable.ic_tile_classic_sheen
        'ص' -> R.drawable.ic_tile_classic_sad
        'ض' -> R.drawable.ic_tile_classic_zad
        'ط' -> R.drawable.ic_tile_classic_tah
        'ظ' -> R.drawable.ic_tile_classic_zah
        'ع' -> R.drawable.ic_tile_classic_ain
        'غ' -> R.drawable.ic_tile_classic_ghain
        'ف' -> R.drawable.ic_tile_classic_feh
        'ق' -> R.drawable.ic_tile_classic_qaf
        'ک', 'ك' -> R.drawable.ic_tile_classic_kaf
        'گ' -> R.drawable.ic_tile_classic_gaf
        'ل' -> R.drawable.ic_tile_classic_lam
        'م' -> R.drawable.ic_tile_classic_meem
        'ن' -> R.drawable.ic_tile_classic_noon
        'و' -> R.drawable.ic_tile_classic_vav
        'ه', 'ة' -> R.drawable.ic_tile_classic_heh
        'ی', 'ي', 'ى' -> R.drawable.ic_tile_classic_yeh
        else -> null
    }

    @DrawableRes
    fun selectedDrawableFor(char: Char): Int? = when (char) {
        'آ', 'أ', 'إ' -> R.drawable.ic_tile_jewel_alef_madda
        'ا' -> R.drawable.ic_tile_jewel_alef
        'ب' -> R.drawable.ic_tile_jewel_beh
        'پ' -> R.drawable.ic_tile_jewel_peh
        'ت' -> R.drawable.ic_tile_jewel_teh
        'ث' -> R.drawable.ic_tile_jewel_theh
        'ج' -> R.drawable.ic_tile_jewel_jeem
        'چ' -> R.drawable.ic_tile_jewel_cheh
        'ح' -> R.drawable.ic_tile_jewel_hah
        'خ' -> R.drawable.ic_tile_jewel_khah
        'د' -> R.drawable.ic_tile_jewel_dal
        'ذ' -> R.drawable.ic_tile_jewel_zal
        'ر' -> R.drawable.ic_tile_jewel_reh
        'ز' -> R.drawable.ic_tile_jewel_zeh
        'ژ' -> R.drawable.ic_tile_jewel_jeh
        'س' -> R.drawable.ic_tile_jewel_seen
        'ش' -> R.drawable.ic_tile_jewel_sheen
        'ص' -> R.drawable.ic_tile_jewel_sad
        'ض' -> R.drawable.ic_tile_jewel_zad
        'ط' -> R.drawable.ic_tile_jewel_tah
        'ظ' -> R.drawable.ic_tile_jewel_zah
        'ع' -> R.drawable.ic_tile_jewel_ain
        'غ' -> R.drawable.ic_tile_jewel_ghain
        'ف' -> R.drawable.ic_tile_jewel_feh
        'ق' -> R.drawable.ic_tile_jewel_qaf
        'ک', 'ك' -> R.drawable.ic_tile_jewel_kaf
        'گ' -> R.drawable.ic_tile_jewel_gaf
        'ل' -> R.drawable.ic_tile_jewel_lam
        'م' -> R.drawable.ic_tile_jewel_meem
        'ن' -> R.drawable.ic_tile_jewel_noon
        'و' -> R.drawable.ic_tile_jewel_vav
        'ه', 'ة' -> R.drawable.ic_tile_jewel_heh
        'ی', 'ي', 'ى' -> R.drawable.ic_tile_jewel_yeh
        else -> null
    }

    @DrawableRes
    fun squareDrawableFor(char: Char): Int? = when (char) {
        'آ', 'أ', 'إ' -> R.drawable.ic_tile_square_alef_madda
        'ا' -> R.drawable.ic_tile_square_alef
        'ب' -> R.drawable.ic_tile_square_beh
        'پ' -> R.drawable.ic_tile_square_peh
        'ت' -> R.drawable.ic_tile_square_teh
        'ث' -> R.drawable.ic_tile_square_theh
        'ج' -> R.drawable.ic_tile_square_jeem
        'چ' -> R.drawable.ic_tile_square_cheh
        'ح' -> R.drawable.ic_tile_square_hah
        'خ' -> R.drawable.ic_tile_square_khah
        'د' -> R.drawable.ic_tile_square_dal
        'ذ' -> R.drawable.ic_tile_square_zal
        'ر' -> R.drawable.ic_tile_square_reh
        'ز' -> R.drawable.ic_tile_square_zeh
        'ژ' -> R.drawable.ic_tile_square_jeh
        'س' -> R.drawable.ic_tile_square_seen
        'ش' -> R.drawable.ic_tile_square_sheen
        'ص' -> R.drawable.ic_tile_square_sad
        'ض' -> R.drawable.ic_tile_square_zad
        'ط' -> R.drawable.ic_tile_square_tah
        'ظ' -> R.drawable.ic_tile_square_zah
        'ع' -> R.drawable.ic_tile_square_ain
        'غ' -> R.drawable.ic_tile_square_ghain
        'ف' -> R.drawable.ic_tile_square_feh
        'ق' -> R.drawable.ic_tile_square_qaf
        'ک', 'ك' -> R.drawable.ic_tile_square_kaf
        'گ' -> R.drawable.ic_tile_square_gaf
        'ل' -> R.drawable.ic_tile_square_lam
        'م' -> R.drawable.ic_tile_square_meem
        'ن' -> R.drawable.ic_tile_square_noon
        'و' -> R.drawable.ic_tile_square_vav
        'ه', 'ة' -> R.drawable.ic_tile_square_heh
        'ی', 'ي', 'ى' -> R.drawable.ic_tile_square_yeh
        else -> null
    }
}
