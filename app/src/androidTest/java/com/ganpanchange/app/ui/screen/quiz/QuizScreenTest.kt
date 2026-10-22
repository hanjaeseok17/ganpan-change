package com.ganpanchange.app.ui.screen.quiz

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.ganpanchange.app.R
import com.ganpanchange.app.ui.UiText
import com.ganpanchange.app.ui.theme.GanpanTheme
import com.ganpanchange.domain.model.CategoryId
import com.ganpanchange.domain.model.QuestionType
import com.ganpanchange.domain.model.Sign
import com.ganpanchange.domain.model.SignId
import com.ganpanchange.domain.model.SignStyle
import com.ganpanchange.domain.model.StickerShape
import com.ganpanchange.domain.model.StyleType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** TC-UI-07~10: question, answering, feedback panel, last question. */
@RunWith(AndroidJUnit4::class)
class QuizScreenTest {

    @get:Rule val rule = createComposeRule()
    private val res = InstrumentationRegistry.getInstrumentation().targetContext.resources
    private val actions = mutableListOf<QuizAction>()
    private val sign = Sign(
        SignId("sikdang"), "식당", "식땅", "sikdang", CategoryId("food"), null,
        SignStyle(StyleType.STOREFRONT, "#B71C1C", "#FFFFFF", null, null, StickerShape.RECT, null), null,
    )

    private fun show(last: Boolean = false) = rule.setContent {
        var state by remember {
            mutableStateOf(
                QuizUiState.Playing(
                    title = UiText.Raw("Food"), number = if (last) 10 else 3, total = 10, type = QuestionType.MEANING_TO_WORD, sign = sign,
                    photo = null, meaning = "Restaurant", pronunciation = "[식땅] · sikdang",
                    choices = listOf("카페", "식당", "약국", "출구"), koreanChoices = true, answer = null, correctIndex = 1, isLast = last,
                ),
            )
        }
        GanpanTheme {
            QuizScreen(state) { a ->
                actions += a
                if (a is QuizAction.Answer && state.answer == null) state = state.copy(answer = a.choice)
            }
        }
    }

    @Test fun ui07QuestionShowsMeaningCountAndChoices() {
        show()
        rule.onNodeWithText("Restaurant").assertIsDisplayed()
        rule.onNodeWithText("3/10").assertIsDisplayed()
        rule.onNodeWithText(res.getString(R.string.question_b)).assertIsDisplayed()
        listOf("카페", "식당", "약국", "출구").forEach { rule.onNodeWithText(it).assertIsDisplayed() }
    }

    @Test fun ui08RightAnswerShowsCorrectAndLocksChoices() {
        show()
        rule.onNodeWithText("식당").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag(FeedbackTag).assertIsDisplayed()
        rule.onNodeWithText(res.getString(R.string.answer_correct)).assertIsDisplayed()
        rule.onNodeWithTag("${ChoiceTag}0").assertIsNotEnabled()
        assertEquals(listOf<QuizAction>(QuizAction.Answer(1)), actions)
    }

    @Test fun ui09WrongAnswerShowsNotQuiteWithTheAnswer() {
        show()
        rule.onNodeWithText("카페").performClick()
        rule.waitForIdle()
        rule.onNodeWithText(res.getString(R.string.answer_wrong)).assertIsDisplayed()
        rule.onNodeWithText("식당 · [식땅] · sikdang · Restaurant").assertIsDisplayed()
    }

    @Test fun ui10LastQuestionOffersSeeResults() {
        show(last = true)
        rule.onNodeWithText("식당").performClick()
        rule.waitForIdle()
        rule.onNodeWithText(res.getString(R.string.see_results)).performClick()
        assertTrue(actions.contains(QuizAction.Next))
    }
}
