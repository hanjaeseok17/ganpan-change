package com.ganpanchange.app.ui.screen.viewer

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.ganpanchange.app.R
import com.ganpanchange.app.ui.UiText
import com.ganpanchange.app.ui.theme.GanpanTheme
import com.ganpanchange.domain.model.CategoryId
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

/** TC-UI-01~04·13: swipe, buttons, flip, back side, all-seen page on the real screen (drawn signs, no photos). */
@RunWith(AndroidJUnit4::class)
class ViewerScreenTest {

    @get:Rule val rule = createComposeRule()
    private val res = InstrumentationRegistry.getInstrumentation().targetContext.resources
    private val actions = mutableListOf<ViewerAction>()

    private fun card(id: String, korean: String) = ViewerCard(
        sign = Sign(
            SignId(id), korean, null, id, CategoryId("food"), null,
            SignStyle(StyleType.STOREFRONT, "#B71C1C", "#FFFFFF", null, null, StickerShape.RECT, null), null,
        ),
        photo = null, pronunciation = "[$korean] · $id", meaning = "meaning $id", note = "note $id", loanword = null, category = "Food",
    )

    private val cards = listOf(card("a", "식당"), card("b", "카페"), card("c", "약국"))

    /** The screen with a tiny reducer standing in for the ViewModel. */
    private fun show(startIndex: Int = 0) = rule.setContent {
        var state by remember {
            mutableStateOf(ViewerUiState.Ready(UiText.Raw("Food"), cards, startIndex, shuffled = false, hintVisible = true))
        }
        GanpanTheme {
            ViewerScreen(state, remember { SnackbarHostState() }, onAction = { a ->
                actions += a
                state = when (a) {
                    is ViewerAction.Move -> state.copy(index = a.index)
                    ViewerAction.Next -> state.copy(index = (state.index + 1).coerceAtMost(state.total))
                    ViewerAction.Previous -> state.copy(index = (state.index - 1).coerceAtLeast(0))
                    else -> state
                }
            }, onClose = {}, onTakeQuiz = {})
        }
    }

    private fun position(text: String) = rule.onNodeWithTag(PositionTag).assertIsDisplayed().also {
        rule.onNodeWithText(text).assertIsDisplayed()
    }

    @Test fun ui01SwipeLeftGoesToTheNextCardAsASwipe() {
        show()
        rule.onNodeWithTag(ViewerPagerTag).performTouchInput { swipeLeft() }
        rule.waitForIdle()
        assertTrue("swipe reported: $actions", actions.contains(ViewerAction.Move(1, swiped = true)))
        // A test fling may carry past one page; what matters is that every move is reported as a swipe
        // and the position pill follows the last one.
        val moves = actions.filterIsInstance<ViewerAction.Move>()
        assertTrue("$actions", moves.isNotEmpty() && moves.all { it.swiped })
        rule.onNodeWithText("${moves.last().index + 1} / 3").assertExists()
    }

    @Test fun ui02ButtonsMoveAndPreviousIsOffOnTheFirstCard() {
        show()
        rule.onNodeWithContentDescription(res.getString(R.string.prev_sign)).assertIsNotEnabled()
        rule.onNodeWithContentDescription(res.getString(R.string.next_sign)).performClick()
        rule.waitForIdle()
        position("2 / 3")
        assertEquals(ViewerAction.Next, actions.first())
    }

    @Test fun ui03TapFlipsToTheBackAndTellsTheHint() {
        show()
        rule.onNodeWithText(res.getString(R.string.tap_reveal)).performClick()
        rule.waitForIdle()
        assertTrue("flip reported: $actions", actions.contains(ViewerAction.Flipped))
        // The back sits inside the clickable card, so look in the unmerged tree.
        rule.onNodeWithTag(CardBackTag, useUnmergedTree = true).assertExists()
        rule.onNodeWithText("meaning a", useUnmergedTree = true).assertExists()
        rule.onNodeWithText("[식당] · a", useUnmergedTree = true).assertExists()
    }

    @Test fun ui04MovingOnShowsTheNextCardFrontFirst() {
        show()
        rule.onNodeWithText(res.getString(R.string.tap_reveal)).performClick()
        rule.mainClock.advanceTimeBy(400)
        rule.onNodeWithContentDescription(res.getString(R.string.next_sign)).performClick()
        rule.waitForIdle()
        rule.onNodeWithTag(CardBackTag, useUnmergedTree = true).assertDoesNotExist()
    }

    @Test fun ui13LastCardThenAllSeenPage() {
        show(startIndex = 2)
        rule.onNodeWithContentDescription(res.getString(R.string.next_sign)).performClick()
        rule.waitForIdle()
        position(res.getString(R.string.position_done))
        rule.onNodeWithText(res.getQuantityString(R.plurals.seen_all, 3, 3)).assertIsDisplayed()
        rule.onNodeWithText(res.getString(R.string.take_quiz)).assertIsDisplayed()
        rule.onNodeWithContentDescription(res.getString(R.string.next_sign)).assertIsNotEnabled()
        rule.onNodeWithText(res.getString(R.string.start_over)).performClick()
        assertTrue(actions.contains(ViewerAction.StartOver))
    }
}
