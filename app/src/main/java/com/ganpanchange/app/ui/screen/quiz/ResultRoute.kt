package com.ganpanchange.app.ui.screen.quiz

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.ganpanchange.app.GanpanApplication
import com.ganpanchange.app.R
import com.ganpanchange.app.di.ViewModels
import com.ganpanchange.app.ui.component.GanpanBottomSheet
import com.ganpanchange.app.ui.component.HeartButton
import com.ganpanchange.app.ui.component.HeartStyle
import com.ganpanchange.app.ui.currentLanguageTag
import com.ganpanchange.app.ui.theme.GanpanColors
import com.ganpanchange.app.ui.theme.GanpanType
import com.ganpanchange.domain.model.SignId
import kotlinx.coroutines.launch

/** Connects [ResultScreen]: snackbars with Undo, "N signs saved", and the SHT-01 preview of a missed card. */
@Composable
fun ResultRoute(
    total: Int,
    correct: Int,
    missed: List<SignId>,
    newBest: Boolean,
    onDone: () -> Unit,
    onRetry: (List<SignId>) -> Unit,
    onNewQuiz: () -> Unit,
) {
    val app = LocalContext.current.applicationContext as GanpanApplication
    val vm: ResultViewModel = viewModel(factory = ViewModels.result(app.container, total, correct, missed, newBest))
    val language = currentLanguageTag()
    LaunchedEffect(language) { vm.setLanguage(language) }
    val state by vm.state.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val res = LocalContext.current.resources
    val undoLabel = stringResource(R.string.undo)
    val savedText = stringResource(R.string.snack_saved)
    val removedText = stringResource(R.string.snack_removed)
    var preview by remember { mutableStateOf<SignId?>(null) }

    LaunchedEffect(vm) {
        vm.effects.collect { effect ->
            scope.launch {
                snackbar.currentSnackbarData?.dismiss()
                when (effect) {
                    is ResultEffect.Toggled -> {
                        val r = snackbar.showSnackbar(if (effect.nowSaved) savedText else removedText, actionLabel = undoLabel, duration = SnackbarDuration.Short)
                        if (r == SnackbarResult.ActionPerformed) vm.undo(effect.undo)
                    }
                    is ResultEffect.SavedAll -> snackbar.showSnackbar(res.getQuantityString(R.plurals.snack_saved_n, effect.count, effect.count))
                }
            }
        }
    }

    ResultScreen(
        state, snackbar, onDone,
        onToggleSave = vm::toggleSave,
        onSaveAll = vm::saveAll,
        onOpenMissed = { preview = it.sign.id },
        onRetry = { onRetry(missed) },
        onNewQuiz = onNewQuiz,
    )

    // SHT-01: the card back in big letters, with ♡ (PRD §4.12).
    val card = state?.missed?.firstOrNull { it.sign.id == preview }
    if (card != null) {
        GanpanBottomSheet(onDismiss = { preview = null }) {
            Box(Modifier.fillMaxWidth()) {
                Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(start = 24.dp, end = 24.dp, top = 16.dp)) {
                    Text(card.sign.korean, style = GanpanType.koWordSheet, color = GanpanColors.textPrimary)
                    Text(card.meaning, style = GanpanType.meaningSheet, color = GanpanColors.primary, modifier = Modifier.padding(top = 6.dp))
                    if (card.note.isNotEmpty()) {
                        Text(card.note, style = GanpanType.body, color = GanpanColors.textNote, modifier = Modifier.padding(top = 10.dp))
                    }
                }
                HeartButton(card.saved, { vm.toggleSave(card.sign.id) }, Modifier.align(Alignment.TopEnd).padding(end = 12.dp), HeartStyle.InList)
            }
        }
    }
}
