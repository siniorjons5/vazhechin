package com.example.wordchin.presentation

import com.example.wordchin.data.repository.EyeCarePreferencesStore
import com.example.wordchin.data.repository.EyeCareSettings
import com.example.wordchin.presentation.ui.components.PersianLetterDrawable
import com.example.wordchin.presentation.ui.theme.WheelSkinRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Unit tests for global hint limiter defaults/clamping, found-words panel opacity bounds,
 * wheel skin registry geometry, and dual letter medallion mappings.
 */
class HudRedesignStateTest {

    @Test
    fun initialStateStartsWithFiveHintsAndDefaultOpacity() {
        val state = GameUiState()
        assertEquals(5, state.availableHints)
        assertEquals(5, state.hintsRemaining)
        assertEquals(0.85f, state.foundWordsBoxOpacity, 0.0001f)
        assertEquals(0L, state.submitErrorPulseToken)
        assertEquals(0L, state.coinBurstToken)
    }

    @Test
    fun hintsRemainingClampsStrictlyBetweenZeroAndFive() {
        assertEquals(0, GameUiState(availableHints = -2).hintsRemaining)
        assertEquals(3, GameUiState(availableHints = 3).hintsRemaining)
        assertEquals(5, GameUiState(availableHints = 9).hintsRemaining)
    }

    @Test
    fun eyeCareDefaultsMatchGlobalHintAndOpacityConstants() {
        val defaults = EyeCareSettings()
        assertEquals(EyeCarePreferencesStore.MAX_AVAILABLE_HINTS, defaults.availableHints)
        assertEquals(1L, defaults.highestRewardedHintStageNumber)
        assertEquals(EyeCarePreferencesStore.DEFAULT_FOUND_WORDS_OPACITY, defaults.foundWordsBoxOpacity, 0.0001f)
    }

    @Test
    fun feedbackAutoDismissIsTwoSeconds() {
        assertEquals(2_000L, GameViewModel.FEEDBACK_AUTO_DISMISS_MS)
    }

    @Test
    fun wheelSkinRegistryContainsAllElevenDistinctSkins() {
        val skins = WheelSkinRegistry.ALL_SKINS
        assertEquals(11, skins.size)
        assertEquals((1..11).toList(), skins.map { it.id })
        assertEquals(11, skins.map { it.drawableRes }.toSet().size)
        assertEquals(0f, WheelSkinRegistry.optionFor(1).slotAngleOffsetRad, 0.0001f)
        for (id in 2..11) {
            assertTrue(WheelSkinRegistry.optionFor(id).slotAngleOffsetRad > 0.3f)
        }
    }

    @Test
    fun allThirtyThreePersianLettersHaveDistinctClassicAndJewelMedallions() {
        val persianAlphabet = "آابپتثجچحخدذرزژسشصضطظعغفقکگلمنوهی"
        assertEquals(33, persianAlphabet.length)
        val classicDrawables = mutableSetOf<Int>()
        val jewelDrawables = mutableSetOf<Int>()
        for (ch in persianAlphabet) {
            val classic = PersianLetterDrawable.drawableFor(ch)
            val jewel = PersianLetterDrawable.selectedDrawableFor(ch)
            assertNotNull("Missing classic medallion for $ch", classic)
            assertNotNull("Missing jewel medallion for $ch", jewel)
            assertNotEquals("Classic and jewel drawables must differ for $ch", classic, jewel)
            classicDrawables.add(classic!!)
            jewelDrawables.add(jewel!!)
        }
        assertEquals(33, classicDrawables.size)
        assertEquals(33, jewelDrawables.size)
    }

    @Test
    fun allThirtyThreePersianLettersHaveDistinctSquareJeweledTiles() {
        val persianAlphabet = "آابپتثجچحخدذرزژسشصضطظعغفقکگلمنوهی"
        assertEquals(33, persianAlphabet.length)
        val squareDrawables = mutableSetOf<Int>()
        for (ch in persianAlphabet) {
            val square = PersianLetterDrawable.squareDrawableFor(ch)
            assertNotNull("Missing square tile for $ch", square)
            squareDrawables.add(square!!)
        }
        assertEquals(33, squareDrawables.size)
    }
}
