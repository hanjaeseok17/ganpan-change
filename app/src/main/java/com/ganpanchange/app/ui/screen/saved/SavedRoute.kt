package com.ganpanchange.app.ui.screen.saved

import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.ganpanchange.app.GanpanApplication
import com.ganpanchange.app.R
import com.ganpanchange.app.di.ViewModels
import com.ganpanchange.app.ui.currentLanguageTag
import com.ganpanchange.app.ui.resolve
import com.ganpanchange.domain.model.SignId
import kotlinx.coroutines.launch

/**
 * Connects [SavedScreen] to its ViewModel. [snackbar] belongs to the tabs frame (the bar sits above the
 * bottom tabs); [onCount] feeds "6 signs" in the tab top bar (null = hide it).
 */
@Composable
fun SavedRoute(
    snackbar: SnackbarHostState,
    onCount: (Int?) -> Unit,
    onStudy: () -> Unit,
    onQuiz: () -> Unit,
    onOpenCard: (SignId) -> Unit,
    onBrowse: () -> Unit,
) {
    val app = LocalContext.current.applicationContext as GanpanApplication
    val vm: SavedViewModel = viewModel(factory = ViewModels.saved(app.container))
    val language = currentLanguageTag()
    LaunchedEffect(language) { vm.setLanguage(language) }
    val state by vm.state.collectAsStateWithLifecycle()
    LaunchedEffect(state) { onCount((state as? SavedUiState.List)?.tiles?.size) }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val undoLabel = stringResource(R.string.undo)
    LaunchedEffect(vm) {
        vm.effects.collect { effect ->
            when (effect) {
                is SavedEffect.Snackbar -> scope.launch {
                    snackbar.currentSnackbarData?.dismiss()
                    val undo = effect.undo
                    val result = snackbar.showSnackbar(
                        effect.message.resolve(context),
                        actionLabel = if (undo != null) undoLabel else null,
                        duration = SnackbarDuration.Short,   // with an action Material would keep it up for good
                    )
                    if (undo != null && result == SnackbarResult.ActionPerformed) vm.onAction(SavedAction.Undo(undo))
                }
            }
        }
    }
    SavedScreen(state, vm::onAction, onStudy, onQuiz, onOpenCard, onBrowse)
}
