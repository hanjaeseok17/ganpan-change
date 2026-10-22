package com.ganpanchange.app.ui.screen.quiz

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.ganpanchange.app.GanpanApplication
import com.ganpanchange.app.di.ViewModels
import com.ganpanchange.app.ui.currentLanguageTag
import com.ganpanchange.domain.model.DeckId

/** Connects [QuizHomeScreen]; Start opens the quiz, which asks about a paused one itself (DLG-04). */
@Composable
fun QuizHomeRoute(onStart: (DeckId) -> Unit) {
    val app = LocalContext.current.applicationContext as GanpanApplication
    val vm: QuizHomeViewModel = viewModel(factory = ViewModels.quizHome(app.container))
    val language = currentLanguageTag()
    LaunchedEffect(language) { vm.setLanguage(language) }
    val state by vm.state.collectAsStateWithLifecycle()
    QuizHomeScreen(state, onStart)
}
