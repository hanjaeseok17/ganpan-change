package com.ganpanchange.app.ui.component

import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.espresso.Espresso
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.ganpanchange.app.R
import com.ganpanchange.app.ui.UiText
import com.ganpanchange.app.ui.resolve
import com.ganpanchange.app.ui.theme.GanpanTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** CMP-13 snackbar, DLG frame, SHT frame and UiText. */
@RunWith(AndroidJUnit4::class)
class OverlaysTest {

    @get:Rule val rule = createComposeRule()
    private val res = InstrumentationRegistry.getInstrumentation().targetContext.resources

    @Test fun snackbarShowsTextAndReportsTheAction() {
        val host = SnackbarHostState()
        rule.setContent { GanpanTheme { GanpanSnackbarHost(host, SnackbarPlace.Tabs) } }
        val result = CoroutineScope(Dispatchers.Main).async { host.showSnackbar("Saved", actionLabel = "Undo") }
        rule.onNodeWithText("Saved").assertIsDisplayed()
        rule.onNodeWithText("Undo").performClick()
        assertEquals(SnackbarResult.ActionPerformed, runBlocking { result.await() })
    }

    @Test fun dialogConfirmAndDismiss() {
        var confirmed = 0
        var dismissed = 0
        rule.setContent {
            var open by remember { mutableStateOf(true) }
            GanpanTheme {
                if (open) GanpanDialog(
                    "Reset all progress?", "This can't be undone.", "Cancel", "Reset",
                    onDismiss = { dismissed++; open = false }, onConfirm = { confirmed++; open = false },
                    confirmColor = TextButtonColor.Danger,
                )
            }
        }
        rule.onNodeWithText("Reset all progress?").assertIsDisplayed()
        rule.onNodeWithText("Reset").performClick()
        rule.onNodeWithText("Reset all progress?").assertDoesNotExist()
        assertEquals(1 to 0, confirmed to dismissed)
    }

    // QA T-03: back on "Continue your quiz?" must not act as "Start over".
    @Test fun backClosesTheDialogWithoutTheDismissButton() {
        var dismissButton = 0
        var dismissRequest = 0
        rule.setContent {
            var open by remember { mutableStateOf(true) }
            GanpanTheme {
                if (open) GanpanDialog(
                    "Continue your quiz?", "Last time you answered 1 of 10.", "Start over", "Continue",
                    onDismiss = { dismissButton++; open = false }, onConfirm = { open = false },
                    onDismissRequest = { dismissRequest++; open = false },
                )
            }
        }
        Espresso.pressBack()
        rule.onNodeWithText("Continue your quiz?").assertDoesNotExist()
        assertEquals(0 to 1, dismissButton to dismissRequest)
    }

    @Test fun sheetShowsItsContent() {
        rule.setContent { GanpanTheme { GanpanBottomSheet(onDismiss = {}) { Text("식당") } } }
        rule.onNodeWithText("식당").assertIsDisplayed()
    }

    @Test fun uiTextResolvesResourcesAndPlurals() {
        var plain = ""
        var plural = ""
        rule.setContent {
            plain = UiText.Res(R.string.close).resolve()
            plural = UiText.Plural(R.plurals.signs_count, 10).resolve()
        }
        rule.waitForIdle()
        assertEquals(res.getString(R.string.close), plain)
        assertEquals(res.getQuantityString(R.plurals.signs_count, 10, 10), plural)
    }
}
