package com.ganpanchange.app.ui.screen.settings

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.ganpanchange.app.BuildConfig
import com.ganpanchange.app.GanpanApplication
import com.ganpanchange.app.R
import com.ganpanchange.app.di.ViewModels
import com.ganpanchange.app.ui.SystemScreens
import com.ganpanchange.app.ui.component.GanpanDialog
import com.ganpanchange.app.ui.component.TextButtonColor
import com.ganpanchange.domain.port.TtsStatus
import kotlinx.coroutines.launch

/** Connects [SettingsScreen]: DLG-02 (reset), DLG-03 (no voice), the system TTS screen and navigation. */
@Composable
fun SettingsRoute(onBack: () -> Unit, onLanguage: () -> Unit, onReplayIntro: () -> Unit, onLicenses: () -> Unit) {
    val app = LocalContext.current.applicationContext as GanpanApplication
    val vm: SettingsViewModel = viewModel(factory = ViewModels.settings(app.container))
    val state by vm.state.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val resetDone = stringResource(R.string.snack_reset)
    var resetDialog by remember { mutableStateOf(false) }
    var voiceDialog by remember { mutableStateOf(false) }

    LaunchedEffect(vm) {
        vm.effects.collect { effect ->
            when (effect) {
                SettingsEffect.ProgressReset -> scope.launch { snackbar.showSnackbar(resetDone) }
            }
        }
    }

    SettingsScreen(state, BuildConfig.VERSION_NAME, snackbar, vm::onAction, onLink = { link ->
        when (link) {
            // A working voice: open the system TTS screen to tune it; none: explain first (DLG-03).
            SettingsLink.Voice -> if (state.voice == TtsStatus.READY) SystemScreens.openTtsSettings(context) else voiceDialog = true
            SettingsLink.Language -> onLanguage()
            SettingsLink.ReplayIntro -> onReplayIntro()
            SettingsLink.Reset -> resetDialog = true
            SettingsLink.Licenses -> onLicenses()
        }
    }, onBack = onBack)

    if (resetDialog) {
        GanpanDialog(
            title = stringResource(R.string.reset_title),
            body = stringResource(R.string.reset_body),
            dismissText = stringResource(R.string.cancel),
            confirmText = stringResource(R.string.reset_confirm),
            onDismiss = { resetDialog = false },
            onConfirm = {
                resetDialog = false
                vm.onAction(SettingsAction.ConfirmReset)
            },
            confirmColor = TextButtonColor.Danger,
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
}
