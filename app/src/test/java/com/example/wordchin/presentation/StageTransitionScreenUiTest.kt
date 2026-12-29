package com.example.wordchin.presentation

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import com.example.ui.theme.WordchinTheme
import com.example.wordchin.presentation.ui.components.StageTransitionScreen
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class StageTransitionScreenUiTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun rendersStageTitlePercentageStatusTipAndBadges() {
        composeRule.setContent {
            WordchinTheme(darkTheme = false) {
                StageTransitionScreen(
                    fromStageNumber = 23L,
                    targetStageNumber = 24L,
                    progressPercent = 92,
                    previewLetters = listOf('ب', 'ا', 'ز', 'ی', 'ک', 'ل', 'م', 'م')
                )
            }
        }

        composeRule.onNodeWithTag("stage_transition_screen").assertExists()
        composeRule.onNodeWithTag("transition_stage_title").assertExists()
        composeRule.onNodeWithText("مرحله ۲۴").assertExists()
        composeRule.onNodeWithTag("transition_progress_ring").assertExists()
        composeRule.onNodeWithTag("transition_progress_percent").assertExists()
        composeRule.onNodeWithText("در حال چیدن حروف...").assertExists()
        composeRule.onNodeWithText("لطفاً کمی صبر کنید").assertExists()
        composeRule.onNodeWithText("۲۳").assertExists()
        composeRule.onNodeWithText("۲۴").assertExists()
    }
}
