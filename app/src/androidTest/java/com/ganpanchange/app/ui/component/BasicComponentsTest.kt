package com.ganpanchange.app.ui.component

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.ganpanchange.app.R
import com.ganpanchange.app.ui.theme.GanpanTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Basic components (PRD §4.4 CMP-06..10, 14, 17..19): click, disabled, toggle, touch size, semantics. */
@RunWith(AndroidJUnit4::class)
class BasicComponentsTest {

    @get:Rule val rule = createComposeRule()

    @Test fun filledButtonClicks() {
        var clicks = 0
        rule.setContent { GanpanTheme { FilledEdgeButton("Take quiz", onClick = { clicks++ }) } }
        rule.onNodeWithText("Take quiz").assertHasClickAction().assertIsEnabled().performClick()
        assertEquals(1, clicks)
    }

    @Test fun disabledButtonsDoNotClick() {
        var clicks = 0
        rule.setContent {
            GanpanTheme {
                androidx.compose.foundation.layout.Column {
                    FilledEdgeButton("Filled", onClick = { clicks++ }, enabled = false)
                    TonalEdgeButton("Tonal", onClick = { clicks++ }, enabled = false)
                    OutlineEdgeButton("Outline", onClick = { clicks++ }, enabled = false)
                }
            }
        }
        listOf("Filled", "Tonal", "Outline").forEach { rule.onNodeWithText(it).assertIsNotEnabled().performClick() }
        assertEquals(0, clicks)
    }

    @Test fun buttonsAreButtonsAndTallEnough() {
        rule.setContent {
            GanpanTheme {
                androidx.compose.foundation.layout.Column {
                    FilledEdgeButton("Filled", onClick = {})
                    OutlineEdgeButton("Outline", onClick = {})
                    TonalEdgeButton("Small", onClick = {}, small = true)
                    GanpanTextButton("Text", onClick = {})
                }
            }
        }
        rule.onNodeWithText("Filled").assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button))
        rule.onNodeWithTag(FilledEdgeButtonTag, useUnmergedTree = true).assertHeightIsAtLeast(56.dp)
        rule.onNodeWithTag(OutlineEdgeButtonTag, useUnmergedTree = true).assertHeightIsAtLeast(50.dp)
        rule.onNodeWithTag(TonalEdgeButtonTag, useUnmergedTree = true).assertHeightIsAtLeast(40.dp)
        rule.onNodeWithText("Text").assertHeightIsAtLeast(48.dp)
    }

    @Test fun roundIconButtonHasLabelAndTouchTarget() {
        var clicks = 0
        rule.setContent {
            GanpanTheme { RoundIconButton(R.drawable.ms_settings, contentDescription = "Settings", onClick = { clicks++ }) }
        }
        rule.onNodeWithContentDescription("Settings").assertWidthIsAtLeast(48.dp).assertHeightIsAtLeast(48.dp).performClick()
        assertEquals(1, clicks)
    }

    @Test fun switchToggles() {
        rule.setContent {
            var on by remember { mutableStateOf(true) }
            GanpanTheme { GanpanSwitch(checked = on, onCheckedChange = { on = it }, contentDescription = "Show romanization") }
        }
        val node = rule.onNodeWithContentDescription("Show romanization")
        node.assertIsOn().performClick()
        node.assertIsOff()
    }

    @Test fun progressBarReportsItsValue() {
        rule.setContent { GanpanTheme { GanpanProgressBar(progress = 0.4f) } }
        rule.onNodeWithTag(ProgressBarTag)
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.ProgressBarRangeInfo, ProgressBarRangeInfo(0.4f, 0f..1f)))
    }

    @Test fun chipAndHintShowText() {
        rule.setContent {
            GanpanTheme {
                androidx.compose.foundation.layout.Column {
                    GanpanChip("[식땅] · sikdang", kind = ChipKind.Pronunciation)
                    HintPill("Tap to flip · Swipe for next")
                }
            }
        }
        rule.onNodeWithText("[식땅] · sikdang").assertIsDisplayed()
        rule.onNodeWithText("Tap to flip · Swipe for next").assertIsDisplayed()
    }
}
