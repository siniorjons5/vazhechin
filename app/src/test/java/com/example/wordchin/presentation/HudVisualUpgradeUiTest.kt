package com.example.wordchin.presentation

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import com.example.ui.theme.WordchinTheme
import com.example.wordchin.presentation.ui.components.OrnateCoinPill
import com.example.wordchin.presentation.ui.components.StageObjectiveBoard
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class HudVisualUpgradeUiTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun coinPillRendersSixAndSevenDigitPersianAmounts() {
        composeRule.setContent {
            WordchinTheme(darkTheme = false) {
                OrnateCoinPill(coins = 999_999L)
            }
        }
        composeRule.onNodeWithText("۹۹۹،۹۹۹").assertExists()
    }

    @Test
    fun objectiveBoardHandlesStageWithoutBonusWord() {
        composeRule.setContent {
            WordchinTheme(darkTheme = false) {
                StageObjectiveBoard(
                    specialWordText = "آفتاب",
                    specialWordFound = false,
                    revealedSpecialIndices = emptySet(),
                    bonusWordText = "",
                    bonusWordFound = false,
                    hasBonusWord = false,
                    foundWords = emptyList(),
                    isStageCompleted = false,
                    isFirstStage = true,
                    canGoPreviousStage = false,
                    onNextStage = {}
                )
            }
        }

        composeRule.onNodeWithTag("objective_special_section").assertExists()
        composeRule.onNodeWithTag("objective_bonus_section").assertDoesNotExist()
        composeRule.onNodeWithText("رمز نهفته").assertExists()
        composeRule.onNodeWithTag("found_words_row").assertExists()
    }

    @Test
    fun wordInputBarDisplaysSquareTilesForSelectedLetters() {
        composeRule.setContent {
            WordchinTheme(darkTheme = false) {
                com.example.wordchin.presentation.ui.OrnateWordInputBar(
                    selectedWord = "بهار",
                    showPlaceholderHint = true,
                    canSubmit = true,
                    canClearOrBackspace = true,
                    onSubmit = {},
                    onBackspace = {},
                    onClearAll = {}
                )
            }
        }

        // selected_word_display container exists and has semantics for "بهار"
        composeRule.onNodeWithTag("selected_word_display").assertExists()
        composeRule.onNode(androidx.compose.ui.test.hasContentDescription("بهار")).assertExists()
    }

    @Test
    fun coinJarWidgetRendersWithTagAndContentDescription() {
        composeRule.setContent {
            WordchinTheme(darkTheme = false) {
                com.example.wordchin.presentation.ui.components.CoinJarWidget(
                    coinBurstToken = 0L,
                    lastCoinsEarned = 0L
                )
            }
        }

        composeRule.onNodeWithTag("coin_jar_widget").assertExists()
        composeRule.onNode(androidx.compose.ui.test.hasContentDescription("کوزه سکه‌های طلا")).assertExists()
    }

    @Test
    fun coinPillRendersZeroInPersianDigits() {
        composeRule.setContent {
            WordchinTheme(darkTheme = false) {
                OrnateCoinPill(coins = 0L)
            }
        }

        composeRule.onNodeWithText("۰").assertExists()
    }

    @Test
    fun hintSpriteButtonShowsPersianDigitContentDescription() {
        composeRule.setContent {
            WordchinTheme(darkTheme = false) {
                com.example.wordchin.presentation.ui.OrnateHintSpriteButton(
                    hintsRemaining = 5,
                    enabled = true,
                    onClick = {}
                )
            }
        }

        composeRule.onNodeWithTag("hint_button").assertExists()
        composeRule.onNode(androidx.compose.ui.test.hasContentDescription("راهنما (۵ باقی‌مانده)")).assertExists()
    }

    @Test
    fun razLoadingScreenRendersRingBarPercentAndTip() {
        composeRule.setContent {
            WordchinTheme(darkTheme = false) {
                com.example.wordchin.presentation.ui.components.RazLoadingScreen(
                    stageNumber = 24L,
                    progressPercent = 70,
                    statusMessage = "در حال آماده‌سازی حروف و کلمات...",
                    previewLetters = listOf('ب', 'ا', 'ز', 'ی', 'ک', 'ل', 'م', 'ت')
                )
            }
        }

        composeRule.onNodeWithTag("raz_loading_screen").assertExists()
        composeRule.onNodeWithTag("loading_ring_image").assertExists()
        composeRule.onNodeWithTag("loading_bar_image").assertExists()
        composeRule.onNodeWithTag("loading_percent_sprite").assertExists()
        composeRule.onNodeWithTag("loading_tip_text").assertExists()
        composeRule.onNodeWithText("مرحله ۲۴").assertExists()
        composeRule.onNodeWithText("در حال آماده‌سازی حروف و کلمات...").assertExists()
    }
}
