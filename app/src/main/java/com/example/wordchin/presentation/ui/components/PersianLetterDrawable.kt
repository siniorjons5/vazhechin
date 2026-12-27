package com.example.wordchin.presentation.ui.components

import androidx.annotation.DrawableRes
import com.example.R

/**
 * Maps Persian (and Arabic fallback) letters to the pre-extracted 3D embossed golden sprite assets.
 */
object PersianLetterDrawable {

    @DrawableRes
    fun drawableFor(char: Char): Int? = when (char) {
        'آ', 'أ', 'إ' -> R.drawable.ic_ltr_alef_madda
        'ا' -> R.drawable.ic_ltr_alef
        'ب' -> R.drawable.ic_ltr_beh
        'پ' -> R.drawable.ic_ltr_peh
        'ت' -> R.drawable.ic_ltr_teh
        'ث' -> R.drawable.ic_ltr_theh
        'ج' -> R.drawable.ic_ltr_jeem
        'چ' -> R.drawable.ic_ltr_cheh
        'ح' -> R.drawable.ic_ltr_hah
        'خ' -> R.drawable.ic_ltr_khah
        'د' -> R.drawable.ic_ltr_dal
        'ذ' -> R.drawable.ic_ltr_zal
        'ر' -> R.drawable.ic_ltr_reh
        'ز' -> R.drawable.ic_ltr_zeh
        'ژ' -> R.drawable.ic_ltr_jeh
        'س' -> R.drawable.ic_ltr_seen
        'ش' -> R.drawable.ic_ltr_sheen
        'ص' -> R.drawable.ic_ltr_sad
        'ض' -> R.drawable.ic_ltr_zad
        'ط' -> R.drawable.ic_ltr_tah
        'ظ' -> R.drawable.ic_ltr_zah
        'ع' -> R.drawable.ic_ltr_ain
        'غ' -> R.drawable.ic_ltr_ghain
        'ف' -> R.drawable.ic_ltr_feh
        'ق' -> R.drawable.ic_ltr_qaf
        'ک', 'ك' -> R.drawable.ic_ltr_kaf
        'گ' -> R.drawable.ic_ltr_gaf
        'ل' -> R.drawable.ic_ltr_lam
        'م' -> R.drawable.ic_ltr_meem
        'ن' -> R.drawable.ic_ltr_noon
        'و' -> R.drawable.ic_ltr_vav
        'ه', 'ة' -> R.drawable.ic_ltr_heh
        'ی', 'ي', 'ى' -> R.drawable.ic_ltr_yeh
        else -> null
    }
}
