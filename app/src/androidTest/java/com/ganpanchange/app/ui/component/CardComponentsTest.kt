package com.ganpanchange.app.ui.component

import androidx.compose.foundation.layout.size
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.ganpanchange.app.R
import com.ganpanchange.app.ui.component.sign.PhotoFit
import com.ganpanchange.app.ui.component.sign.SignImage
import com.ganpanchange.app.ui.theme.GanpanTheme
import com.ganpanchange.domain.model.CategoryId
import com.ganpanchange.domain.model.Photo
import com.ganpanchange.domain.model.Sign
import com.ganpanchange.domain.model.SignId
import com.ganpanchange.domain.model.SignStyle
import com.ganpanchange.domain.model.StickerShape
import com.ganpanchange.domain.model.StyleType
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** D5 components (PRD CMP-02, 03, 05, 11, 12, 15, 16): labels TalkBack reads, toggles, selection, clicks. */
@RunWith(AndroidJUnit4::class)
class CardComponentsTest {

    @get:Rule val rule = createComposeRule()
    private val res = InstrumentationRegistry.getInstrumentation().targetContext.resources

    private val sikdang = Sign(
        id = SignId("sikdang"), korean = "식당", pronunciation = "식땅", romanization = "sikdang",
        category = CategoryId("food"), loanword = null,
        style = SignStyle(StyleType.STOREFRONT, "#B71C1C", "#FFFFFF", "#FFD54F", null, StickerShape.RECT, null),
        photoFocus = null,
    )

    @Test fun heartLabelFollowsSavedState() {
        rule.setContent {
            var saved by remember { mutableStateOf(false) }
            GanpanTheme { HeartButton(saved, onToggle = { saved = !saved }) }
        }
        rule.onNodeWithContentDescription(res.getString(R.string.save_sign))
            .assertWidthIsAtLeast(48.dp).assertHeightIsAtLeast(48.dp).performClick()
        rule.onNodeWithContentDescription(res.getString(R.string.unsave_sign)).assertIsDisplayed().performClick()
        rule.onNodeWithContentDescription(res.getString(R.string.save_sign)).assertIsDisplayed()
    }

    @Test fun speakButtonSaysPlayingWhilePlaying() {
        var clicks = 0
        rule.setContent {
            var state by remember { mutableStateOf(SpeakState.Ready) }
            GanpanTheme { SpeakButton(state, onClick = { clicks++; state = SpeakState.Playing }) }
        }
        rule.onNodeWithContentDescription(res.getString(R.string.play_pronunciation)).assertWidthIsAtLeast(48.dp).performClick()
        rule.onNodeWithContentDescription(res.getString(R.string.playing)).assertIsDisplayed()
        assertEquals(1, clicks)
    }

    @Test fun unavailableSpeakButtonIsStillTappable() {
        var clicks = 0
        rule.setContent { GanpanTheme { SpeakButton(SpeakState.Unavailable, onClick = { clicks++ }) } }
        rule.onNodeWithContentDescription(res.getString(R.string.play_pronunciation)).assertHasClickAction().performClick()
        assertEquals(1, clicks)
    }

    @Test fun bottomBarMarksTheSelectedTab() {
        val picked = mutableListOf<MainTab>()
        rule.setContent {
            var tab by remember { mutableStateOf(MainTab.Learn) }
            GanpanTheme { GanpanBottomBar(tab, onSelect = { tab = it; picked += it }) }
        }
        val learn = res.getString(R.string.tab_learn)
        val saved = res.getString(R.string.tab_saved)
        rule.onNodeWithText(learn).assertIsSelected()
        rule.onNodeWithText(saved).assertIsNotSelected().performClick()
        rule.onNodeWithText(saved).assertIsSelected()
        rule.onNodeWithText(learn).assertIsNotSelected()
        assertEquals(listOf(MainTab.Saved), picked)
    }

    @Test fun categoryTileIsOneButtonWithNameAndCount() {
        var clicks = 0
        rule.setContent {
            GanpanTheme { CategoryTile("Food & Drink", "10 signs", progress = 0.3f, onClick = { clicks++ }) {} }
        }
        rule.onNodeWithContentDescription("Food & Drink, 10 signs").assertHasClickAction().performClick()
        assertEquals(1, clicks)
    }

    @Test fun continueCardIsOneButton() {
        var clicks = 0
        rule.setContent {
            GanpanTheme { ContinueCard("Continue", "Food & Drink", "Sign 4 of 10", 0.4f, onClick = { clicks++ }) {} }
        }
        rule.onNodeWithContentDescription("Continue, Food & Drink, Sign 4 of 10").assertHasClickAction().performClick()
        assertEquals(1, clicks)
    }

    @Test fun emptyStateShowsActionOnlyWhenGiven() {
        var clicks = 0
        rule.setContent {
            GanpanTheme { EmptyState(R.drawable.ms_favorite, "No saved signs yet", "Tap ♡ on a card", actionText = "Browse signs", onAction = { clicks++ }) }
        }
        rule.onNodeWithText("No saved signs yet").assertIsDisplayed()
        rule.onNodeWithText("Browse signs").performClick()
        assertEquals(1, clicks)
    }

    @Test fun drawnSignIsDescribedAsASign() {
        rule.setContent { GanpanTheme { SignImage(sikdang, photo = null, fit = PhotoFit.Whole, modifier = Modifier.size(300.dp, 200.dp)) } }
        rule.onNodeWithContentDescription(res.getString(R.string.sign_drawn, "식당")).assertIsDisplayed()
    }

    @Test fun aiPhotoIsDescribedAsAiGenerated() {
        rule.setContent {
            GanpanTheme { SignImage(sikdang, Photo("photos/ai/sikdang.jpg", isAi = true), PhotoFit.Crop, Modifier.size(160.dp)) }
        }
        rule.onNodeWithContentDescription(res.getString(R.string.sign_photo_ai, "식당")).assertIsDisplayed()
    }
}
