package com.ganpanchange.app.ui.nav

import androidx.navigation.NavHostController

/**
 * Every screen change of the app in one place, so the stack rules of PRD §4.3.3 / §4.3.4 are written once:
 * screens call these instead of touching the NavController.
 */
class Navigator(private val nav: NavHostController) {

    fun back() { nav.popBackStack() }

    fun openViewer(deck: String, startId: String? = null, keepPlace: Boolean = true) =
        nav.navigate(Viewer(deck, startId, keepPlace)) { launchSingleTop = true }

    fun openQuiz(deck: String, retryIds: List<String>? = null) = nav.navigate(QuizRun(deck, retryIds)) { launchSingleTop = true }

    /** The result replaces the quiz: back from the result goes to the tab the quiz was started from. */
    fun showResult(result: QuizResult) = nav.navigate(result) { popUpTo<QuizRun> { inclusive = true } }

    /** Retry mistakes / New quiz replace the result screen (results and quizzes are never stacked). */
    fun replaceResultWithQuiz(deck: String, retryIds: List<String>? = null) =
        nav.navigate(QuizRun(deck, retryIds)) { popUpTo<QuizResult> { inclusive = true } }

    fun openSettings() = nav.navigate(Settings) { launchSingleTop = true }

    fun openLicenses() = nav.navigate(Licenses) { launchSingleTop = true }

    fun openLanguage() = nav.navigate(Language(first = false)) { launchSingleTop = true }

    fun replayOnboarding() = nav.navigate(Onboarding(first = false)) { launchSingleTop = true }

    fun openScan(mode: ScanMode) = nav.navigate(Scan(mode)) { launchSingleTop = true }

    /** First launch: onboarding → language → tabs, and none of them stay behind (back then leaves the app). */
    fun firstLaunchToLanguage() = nav.navigate(Language(first = true)) { popUpTo<Onboarding> { inclusive = true } }

    /** Replay intro finished: the language picker (with back) takes the intro's place, back leads to Settings. */
    fun replayDoneToLanguage() = nav.navigate(Language(first = false)) { popUpTo<Onboarding> { inclusive = true } }

    fun firstLaunchDone() = nav.navigate(Tabs()) { popUpTo<Language> { inclusive = true } }
}
