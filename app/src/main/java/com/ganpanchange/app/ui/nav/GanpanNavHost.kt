package com.ganpanchange.app.ui.nav

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContentTransitionScope.SlideDirection
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.background
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.ganpanchange.app.R
import com.ganpanchange.app.ui.component.GanpanBottomBar
import com.ganpanchange.app.ui.component.MainTab
import com.ganpanchange.app.ui.component.SubTopBar
import com.ganpanchange.app.ui.component.TabTopBar
import com.ganpanchange.app.ui.screen.learn.LearnRoute
import com.ganpanchange.app.ui.screen.saved.SavedRoute
import com.ganpanchange.app.ui.screen.settings.LicensesScreen
import com.ganpanchange.app.ui.screen.settings.SettingsRoute
import com.ganpanchange.app.ui.component.GanpanSnackbarHost
import com.ganpanchange.app.ui.component.SnackbarPlace
import androidx.compose.material3.SnackbarHostState
import androidx.compose.ui.res.pluralStringResource
import com.ganpanchange.app.ui.screen.viewer.ViewerRoute
import com.ganpanchange.domain.model.DeckId
import com.ganpanchange.domain.model.SignId
import com.ganpanchange.app.ui.theme.GanpanColors
import com.ganpanchange.app.ui.theme.GanpanType

private const val SLIDE_MS = 300
private const val TAB_FADE_MS = 150

const val TabContentTag = "tabContent"

/**
 * All destinations (PRD §4.3.4). Sub-screens slide in from the right (300ms); the three tabs share one
 * destination and crossfade (150ms). Screens are placeholders until their phase replaces them.
 */
@Composable
fun GanpanNavHost(
    start: Route,
    modifier: Modifier = Modifier,
    nav: NavHostController = rememberNavController(),
) {
    val go = remember(nav) { Navigator(nav) }
    NavHost(
        navController = nav,
        startDestination = start,
        modifier = modifier.fillMaxSize().background(GanpanColors.background),
        enterTransition = { slideIntoContainer(SlideDirection.Start, tween(SLIDE_MS)) },
        exitTransition = { slideOutOfContainer(SlideDirection.Start, tween(SLIDE_MS), targetOffset = { it / 4 }) },
        popEnterTransition = { slideIntoContainer(SlideDirection.End, tween(SLIDE_MS), initialOffset = { it / 4 }) },
        popExitTransition = { slideOutOfContainer(SlideDirection.End, tween(SLIDE_MS)) },
    ) {
        composable<Tabs> { entry ->
            TabsScreen(initial = entry.toRoute<Tabs>().tab, go = go)
        }
        composable<Viewer> { entry ->
            val r = entry.toRoute<Viewer>()
            val deck = DeckId.parse(r.deck)
            if (deck == null) LaunchedEffect(Unit) { go.back() }   // malformed route: nothing to show
            else ViewerRoute(deck, r.startId?.let(::SignId), onClose = go::back, onTakeQuiz = { go.openQuiz(it.key) })
        }
        composable<QuizRun> { entry ->
            Placeholder(entry.toRoute<QuizRun>().deck, R.drawable.ms_close, R.string.close, go::back)
        }
        composable<QuizResult> { entry ->
            Placeholder(entry.toRoute<QuizResult>().deck, R.drawable.ms_close, R.string.close, go::back)
        }
        composable<Settings> {
            SettingsRoute(onBack = go::back, onLanguage = go::openLanguage, onReplayIntro = go::replayOnboarding, onLicenses = go::openLicenses)
        }
        composable<Licenses> { LicensesScreen(onBack = go::back) }
        composable<Language> { entry ->
            val first = entry.toRoute<Language>().first
            Placeholder("", R.drawable.ms_arrow_back, R.string.back, if (first) null else go::back)
        }
        composable<Onboarding> { entry ->
            val first = entry.toRoute<Onboarding>().first
            Placeholder("", R.drawable.ms_close, R.string.close, if (first) null else go::back)
        }
        composable<Scan> { Placeholder("", R.drawable.ms_close, R.string.close, go::back) }
    }
}

/**
 * SCR-10/20/30 frame: tab top bar, crossfading content, bottom bar.
 * Back on Quiz or Saved goes to Learn; back on Learn leaves the app (PRD §4.3.3).
 */
@Composable
private fun TabsScreen(initial: MainTab, go: Navigator) {
    var tab by rememberSaveable { mutableStateOf(initial) }
    BackHandler(enabled = tab != MainTab.Learn) { tab = MainTab.Learn }
    val snackbar = remember { SnackbarHostState() }
    var savedCount by remember { mutableStateOf<Int?>(null) }
    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize().statusBarsPadding()) {
            TabTopBar(
                title = stringResource(if (tab == MainTab.Learn) R.string.app_title else tab.label),
                onSettings = go::openSettings,
                count = savedCount?.takeIf { tab == MainTab.Saved }?.let { pluralStringResource(R.plurals.signs_count, it, it) },
                sparkle = tab == MainTab.Learn,
            )
            Crossfade(tab, Modifier.weight(1f).testTag(TabContentTag), animationSpec = tween(TAB_FADE_MS), label = "tabs") { shown ->
                when (shown) {
                    MainTab.Learn -> LearnRoute(onOpenDeck = { deck, start -> go.openViewer(deck.key, start?.value) }, onScan = go::openScan)
                    MainTab.Saved -> SavedRoute(
                        snackbar = snackbar,
                        onCount = { savedCount = it },
                        onStudy = { go.openViewer(DeckId.Saved.key) },
                        onQuiz = { go.openQuiz(DeckId.Saved.key) },
                        onOpenCard = { id -> go.openViewer(DeckId.Saved.key, id.value) },
                        onBrowse = { tab = MainTab.Learn },
                    )
                    MainTab.Quiz -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(stringResource(shown.label), style = GanpanType.body, color = GanpanColors.textSecondary)
                    }
                }
            }
            GanpanBottomBar(selected = tab, onSelect = { tab = it })
        }
        GanpanSnackbarHost(snackbar, SnackbarPlace.Tabs, Modifier.align(Alignment.BottomCenter).navigationBarsPadding())
    }
}

/** Stand-in for a screen that a later phase builds: its top bar works, so navigation can be tested now. */
@Composable
private fun Placeholder(title: String, navIcon: Int, navLabel: Int, onNav: (() -> Unit)?) {
    Column(Modifier.fillMaxSize().background(GanpanColors.background).statusBarsPadding().navigationBarsPadding()) {
        SubTopBar(title, navIcon, stringResource(navLabel), onNav)
        Box(Modifier.fillMaxSize().padding(24.dp))
    }
}
