package com.ganpanchange.app.ui.screen.quiz

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.ganpanchange.app.GanpanApplication
import com.ganpanchange.app.R
import com.ganpanchange.app.di.ViewModels
import com.ganpanchange.app.ui.SystemScreens
import com.ganpanchange.app.ui.component.GanpanDialog
import com.ganpanchange.app.ui.currentLanguageTag
import com.ganpanchange.domain.model.DeckId
import com.ganpanchange.domain.model.QuizResult
import com.ganpanchange.domain.model.SignId
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Connects [QuizScreen]: DLG-04 (continue a paused quiz), DLG-01 (quit), vibration, back.
 * [onClose] gets `kept` = show "Quiz progress saved" where the user lands.
 */
@Composable
fun QuizRoute(deck: DeckId, retryIds: List<SignId>?, onClose: (kept: Boolean) -> Unit, onFinished: (QuizResult) -> Unit) {
    val app = LocalContext.current.applicationContext as GanpanApplication
    val vm: QuizViewModel = viewModel(factory = ViewModels.quiz(app.container, deck, retryIds))
    val language = currentLanguageTag()
    LaunchedEffect(language) { vm.setLanguage(language) }
    val state by vm.state.collectAsStateWithLifecycle()
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    var quitDialog by remember { mutableStateOf<Boolean?>(null) }   // null = hidden, else `kept`
    var voiceDialog by remember { mutableStateOf(false) }
    val context = LocalContext.current

    LaunchedEffect(vm) {
        vm.effects.collect { effect ->
            when (effect) {
                is QuizEffect.Answered -> scope.launch {
                    // Right: one short buzz. Wrong: two (PRD §4.11.3). The system vibration setting applies.
                    haptics.performHapticFeedback(HapticFeedbackType.Confirm)
                    if (!effect.correct) {
                        delay(80)
                        haptics.performHapticFeedback(HapticFeedbackType.Reject)
                    }
                }
                is QuizEffect.AskQuit -> quitDialog = effect.kept
                QuizEffect.VoiceMissing -> voiceDialog = true
                is QuizEffect.Close -> onClose(effect.kept)
                is QuizEffect.Finished -> onFinished(effect.result)
            }
        }
    }
    BackHandler { vm.onAction(QuizAction.RequestQuit) }

    QuizScreen(state, vm::onAction)

    (state as? QuizUiState.AskResume)?.let { ask ->
        GanpanDialog(
            title = stringResource(R.string.resume_title),
            body = stringResource(R.string.resume_body, ask.answered, ask.total, ask.correct),
            dismissText = stringResource(R.string.resume_restart),
            confirmText = stringResource(R.string.resume_continue),
            onDismiss = { vm.onAction(QuizAction.StartOver) },
            onConfirm = { vm.onAction(QuizAction.Continue) },
            // Back or a tap outside leaves the quiz and keeps the paused one; only "Start over" discards it (QA T-03).
            onDismissRequest = { onClose(false) },
        )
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
    quitDialog?.let { kept ->
        GanpanDialog(
            title = stringResource(R.string.quit_title),
            body = stringResource(if (kept) R.string.quit_body_saved else R.string.quit_body_lost),
            dismissText = stringResource(R.string.keep_going),
            confirmText = stringResource(R.string.quit),
            onDismiss = { quitDialog = null },
            onConfirm = {
                quitDialog = null
                vm.onAction(QuizAction.Quit)
            },
        )
    }
}
