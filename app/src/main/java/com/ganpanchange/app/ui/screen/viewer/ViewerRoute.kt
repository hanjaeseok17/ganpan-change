package com.ganpanchange.app.ui.screen.viewer

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.ganpanchange.app.GanpanApplication
import com.ganpanchange.app.di.ViewModels
import com.ganpanchange.app.ui.currentLanguageTag
import com.ganpanchange.app.ui.resolve
import com.ganpanchange.domain.model.DeckId
import com.ganpanchange.domain.model.SignId
import kotlinx.coroutines.launch

/** Connects [ViewerScreen] to its ViewModel and turns one-off effects into snackbars or closing. */
@Composable
fun ViewerRoute(deck: DeckId, startId: SignId?, onClose: () -> Unit, onTakeQuiz: (DeckId) -> Unit) {
    val app = LocalContext.current.applicationContext as GanpanApplication
    val vm: ViewerViewModel = viewModel(factory = ViewModels.viewer(app.container, deck, startId))
    val language = currentLanguageTag()
    LaunchedEffect(language) { vm.setLanguage(language) }
    val state by vm.state.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    LaunchedEffect(vm) {
        vm.effects.collect { effect ->
            when (effect) {
                ViewerEffect.Close -> onClose()
                is ViewerEffect.Snackbar -> scope.launch {
                    // A new message replaces the one on screen instead of queueing behind it.
                    snackbar.currentSnackbarData?.dismiss()
                    snackbar.showSnackbar(effect.message.resolve(context))
                }
            }
        }
    }
    ViewerScreen(state, snackbar, vm::onAction, onClose, onTakeQuiz = { onTakeQuiz(deck) })
}
