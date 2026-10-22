package com.ganpanchange.app.ui.nav

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.navigation.NavHostController
import androidx.navigation.compose.rememberNavController
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.ganpanchange.app.R
import com.ganpanchange.app.ui.component.BottomBarTag
import com.ganpanchange.app.ui.component.MainTab
import com.ganpanchange.app.ui.theme.GanpanTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Back-button rules of PRD §4.3.3 and stack rules of §4.3.4 on the real NavHost. */
@RunWith(AndroidJUnit4::class)
class NavigationTest {

    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()
    private val res get() = rule.activity.resources
    private lateinit var nav: NavHostController
    private val go by lazy { Navigator(nav) }

    private fun start(route: Route) {
        // MainActivity loads the card data before showing the NavHost; this bare activity must do it itself.
        val app = rule.activity.application as com.ganpanchange.app.GanpanApplication
        kotlinx.coroutines.runBlocking { app.container.contentService.load() }
        rule.setContent {
            nav = rememberNavController()
            GanpanTheme { GanpanNavHost(start = route, nav = nav) }
        }
    }

    private fun systemBack() {
        rule.waitForIdle()   // let the last tap recompose first, so BackHandler sees the new tab
        rule.runOnUiThread { rule.activity.onBackPressedDispatcher.onBackPressed() }
    }
    private fun tab(t: MainTab) = rule.onNode(hasText(res.getString(t.label)) and hasAnyAncestor(hasTestTag(BottomBarTag)))
    private fun currentIs(route: kotlin.reflect.KClass<*>) =
        nav.currentBackStackEntry?.destination?.route?.startsWith(route.qualifiedName.orEmpty()) == true

    @Test fun backOnQuizOrSavedGoesToLearnAndBackOnLearnLeaves() {
        start(Tabs())
        tab(MainTab.Learn).assertIsSelected()
        tab(MainTab.Quiz).performClick()
        tab(MainTab.Quiz).assertIsSelected()
        systemBack()
        tab(MainTab.Learn).assertIsSelected()
        assertFalse(rule.activity.isFinishing)
        tab(MainTab.Saved).performClick()
        systemBack()
        tab(MainTab.Learn).assertIsSelected()
        // On Learn nothing intercepts back, so the system leaves the app (Android 12+ moves the task to the
        // background instead of finishing it, so "nobody handles it" is what we check).
        rule.runOnIdle { assertFalse(rule.activity.onBackPressedDispatcher.hasEnabledCallbacks()) }
    }

    @Test fun settingsBackReturnsToTheSameTab() {
        start(Tabs())
        tab(MainTab.Saved).performClick()
        rule.onNodeWithContentDescription(res.getString(R.string.settings)).performClick()
        rule.waitForIdle()
        assertTrue(currentIs(Settings::class))
        rule.onNodeWithContentDescription(res.getString(R.string.back)).performClick()
        rule.waitForIdle()
        tab(MainTab.Saved).assertIsSelected()
    }

    @Test fun viewerCloseReturnsToTheTabItWasOpenedFrom() {
        start(Tabs())
        tab(MainTab.Saved).performClick()
        rule.runOnIdle { go.openViewer("food") }
        // The viewer reads its deck on a background thread, then slides in: wait until ✕ is fully on screen.
        val close = res.getString(R.string.close)
        rule.waitUntil(5_000) {
            rule.onAllNodesWithContentDescription(close).fetchSemanticsNodes().any { node ->
                node.boundsInRoot.left >= 0f && node.boundsInRoot.right <= rule.onRoot().fetchSemanticsNode().size.width
            }
        }
        rule.mainClock.advanceTimeBy(400)
        rule.onNodeWithContentDescription(close).performClick()
        rule.waitForIdle()
        tab(MainTab.Saved).assertIsSelected()
    }

    @Test fun resultReplacesTheQuizAndRetryReplacesTheResult() {
        start(Tabs(MainTab.Quiz))
        rule.runOnIdle { go.openQuiz("food") }
        rule.runOnIdle { go.showResult(QuizResult("food", total = 10, correct = 7, missed = listOf("sikdang"), newBest = true)) }
        rule.runOnIdle { go.replaceResultWithQuiz("food", retryIds = listOf("sikdang")) }
        rule.runOnIdle {
            val stack = nav.currentBackStack.value.filter { it.destination !is androidx.navigation.NavGraph }.mapNotNull { it.destination.route }
            assertEquals(1, stack.count { it.contains("QuizRun") })
            assertEquals(0, stack.count { it.contains("QuizResult") })
        }
        rule.runOnIdle { go.showResult(QuizResult("food", total = 1, correct = 1, missed = emptyList(), newBest = false)) }
        systemBack()
        rule.waitForIdle()
        assertTrue(currentIs(Tabs::class))
        tab(MainTab.Quiz).assertIsSelected()
    }

    @Test fun firstLaunchLanguageHasNoBackButtonAndLeavesNothingBehind() {
        // Onboarding photos change forever, so Compose never idles: drive the clock by hand.
        rule.mainClock.autoAdvance = false
        start(Onboarding(first = true))
        rule.mainClock.advanceTimeBy(500)
        rule.onNodeWithContentDescription(res.getString(R.string.close)).assertDoesNotExist()
        rule.runOnUiThread { go.firstLaunchToLanguage() }
        rule.mainClock.advanceTimeBy(1_000)
        rule.onNodeWithContentDescription(res.getString(R.string.back)).assertDoesNotExist()
        rule.runOnUiThread { go.firstLaunchDone() }
        rule.mainClock.advanceTimeBy(1_000)
        rule.runOnUiThread {
            val stack = nav.currentBackStack.value.filter { it.destination !is androidx.navigation.NavGraph }.mapNotNull { it.destination.route }
            assertEquals(listOf(true), stack.map { it.contains("Tabs") })
        }
    }

    @Test fun languageFromSettingsHasABackButton() {
        start(Tabs())
        rule.runOnIdle { go.openSettings(); go.openLanguage() }
        rule.onNodeWithContentDescription(res.getString(R.string.back)).performClick()
        rule.waitForIdle()
        assertTrue(currentIs(Settings::class))
    }

}
