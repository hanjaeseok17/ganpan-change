package com.ganpanchange.app.ui.screen.viewer

import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.ganpanchange.app.GanpanApplication
import com.ganpanchange.app.R
import com.ganpanchange.app.di.ViewModels
import com.ganpanchange.app.ui.SystemScreens
import com.ganpanchange.app.ui.component.GanpanDialog
import com.ganpanchange.app.ui.currentLanguageTag
import com.ganpanchange.app.ui.resolve
import com.ganpanchange.domain.model.DeckId
import com.ganpanchange.domain.model.SignId
import kotlinx.coroutines.launch

/** Connects [ViewerScreen] to its ViewModel and turns one-off effects into snackbars or closing. */
@Composable
fun ViewerRoute(deck: DeckId, startId: SignId?, onClose: () -> Unit, onTakeQuiz: (DeckId) -> Unit, keepPlace: Boolean = true) {
    val app = LocalContext.current.applicationContext as GanpanApplication
    val vm: ViewerViewModel = viewModel(factory = ViewModels.viewer(app.container, deck, startId, keepPlace))
    val language = currentLanguageTag()
    LaunchedEffect(language) { vm.setLanguage(language) }
    val state by vm.state.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val undoLabel = stringResource(R.string.undo)
    var voiceDialog by remember { mutableStateOf(false) }
    LaunchedEffect(vm) {
        vm.effects.collect { effect ->
            when (effect) {
                ViewerEffect.Close -> onClose()
                ViewerEffect.VoiceMissing -> voiceDialog = true
                is ViewerEffect.Snackbar -> scope.launch {
                    // A new message replaces the one on screen instead of queueing behind it.
                    snackbar.currentSnackbarData?.dismiss()
                    val undo = effect.undo
                    val result = snackbar.showSnackbar(
                        effect.message.resolve(context),
                        actionLabel = if (undo != null) undoLabel else null,
                        duration = SnackbarDuration.Short,   // with an action Material would keep it up for good
                    )
                    if (undo != null && result == SnackbarResult.ActionPerformed) vm.onAction(ViewerAction.Undo(undo))
                }
            }
        }
    }
    if (voiceDialog) {
        GanpanDialog(
            title = stringResource(R.string.voice_missing_title),
            body = stringResource(R.string.voice_missing_body),
            dismissText = stringResource(R.string.not_now),
            confirmText = stringResource(R.string.open_settings),
            onDismiss = { voiceDialog = false },
            onConfirm = {
                voiceDialog = false
                SystemScreens.openTtsSettings(context)
            },
        )
    }
    ViewerScreen(state, snackbar, vm::onAction, onClose, onTakeQuiz = { onTakeQuiz(deck) })
}
