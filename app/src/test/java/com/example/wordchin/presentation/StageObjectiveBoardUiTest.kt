package com.example.wordchin.presentation

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import com.example.ui.theme.WordchinTheme
import com.example.wordchin.domain.model.FoundWord
import com.example.wordchin.domain.model.WordRole
import com.example.wordchin.presentation.ui.components.StageObjectiveBoard
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class StageObjectiveBoardUiTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun hidesSpecialAndBonusLengthsShowsPreviousButtonAndShowsHintsInsideFoundWords() {
        composeRule.setContent {
            WordchinTheme(darkTheme = false) {
                StageObjectiveBoard(
                    specialWordText = "پرواز",
                    specialWordFound = false,
                    revealedSpecialIndices = emptySet(),
                    bonusWordText = "بران",
                    bonusWordFound = false,
                    hasBonusWord = true,
                    foundWords = listOf(
                        FoundWord(word = "بهار", score = 1L, role = WordRole.REGULAR)
                    ),
                    isStageCompleted = false,
                    isFirstStage = false,
                    canGoPreviousStage = true,
                    revealedClues = listOf("آسمان"),
                    onPreviousStage = {},
                    onNextStage = {}
                )
            }
        }

        // 1. Undiscovered special & bonus never reveal letter text or counts
        composeRule.onNodeWithText("پرواز").assertDoesNotExist()
        composeRule.onNodeWithText("بران").assertDoesNotExist()
        composeRule.onNodeWithText("رمز نهفته").assertExists()
        composeRule.onNodeWithText("بونوس نهفته").assertExists()

        // 2. Until special word is found, Previous button shows and Next button is hidden
        composeRule.onNodeWithTag("previous_stage_button").assertExists()
        composeRule.onNodeWithTag("next_stage_button").assertDoesNotExist()

        // 3. Regular word & revealed hint clue live inside "کلمات پیدا شده"
        composeRule.onNodeWithTag("found_words_row").assertExists()
        composeRule.onNodeWithText("بهار").assertExists()
        composeRule.onNodeWithTag("hint_clue_pill_0").assertExists()
        composeRule.onNodeWithText("راهنما ۱: آسمان").assertExists()
    }

    @Test
    fun excludesBonusAndSpecialFromFoundWordsAndSwapsToNextStageButtonWhenCompleted() {
        composeRule.setContent {
            WordchinTheme(darkTheme = false) {
                StageObjectiveBoard(
                    specialWordText = "پرواز",
                    specialWordFound = true,
                    revealedSpecialIndices = emptySet(),
                    bonusWordText = "بران",
                    bonusWordFound = true,
                    hasBonusWord = true,
                    foundWords = listOf(
                        FoundWord(word = "پرواز", score = 5L, role = WordRole.SPECIAL),
                        FoundWord(word = "بران", score = 3L, role = WordRole.BONUS),
                        FoundWord(word = "بهار", score = 1L, role = WordRole.REGULAR)
                    ),
                    isStageCompleted = true,
                    isFirstStage = false,
                    canGoPreviousStage = true,
                    onPreviousStage = {},
                    onNextStage = {}
                )
            }
        }

        // Discovered special & bonus appear once in top Objective board, NOT duplicated in found_words_row
        composeRule.onAllNodesWithTag("objective_special_bar").assertCountEquals(1)
        composeRule.onAllNodesWithTag("objective_bonus_bar").assertCountEquals(1)
        composeRule.onNodeWithText("پرواز").assertExists()
        composeRule.onNodeWithText("بران").assertExists()
        composeRule.onNodeWithText("بهار").assertExists()

        // Verify found_words_row does NOT contain the special or bonus word text
        composeRule.onAllNodes(
            hasAnyDescendant(hasText("پرواز")) and androidx.compose.ui.test.hasTestTag("found_words_row")
        ).assertCountEquals(0)
        composeRule.onAllNodes(
            hasAnyDescendant(hasText("بران")) and androidx.compose.ui.test.hasTestTag("found_words_row")
        ).assertCountEquals(0)

        // Completed stage swaps Previous button out and shows Next button
        composeRule.onNodeWithTag("previous_stage_button").assertDoesNotExist()
        composeRule.onNodeWithTag("next_stage_button").assertExists()
    }
}
