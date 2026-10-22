package com.ganpanchange.app.ui.screen.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ganpanchange.domain.port.Speaker
import com.ganpanchange.domain.port.TtsStatus
import com.ganpanchange.domain.service.SettingsService
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** SCR-40 settings (PRD §4.14, TC-VM-11): romanization switch, voice state, progress reset. */
class SettingsViewModel(private val settings: SettingsService, speaker: Speaker) : ViewModel() {

    val state: StateFlow<SettingsUiState> = combine(settings.showRomanization, speaker.status) { roman, voice ->
        SettingsUiState(showRomanization = roman, voice = voice)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SettingsUiState())

    private val _effects = Channel<SettingsEffect>(Channel.BUFFERED)
    val effects: Flow<SettingsEffect> = _effects.receiveAsFlow()

    fun onAction(action: SettingsAction) {
        viewModelScope.launch {
            when (action) {
                is SettingsAction.SetRomanization -> settings.setShowRomanization(action.show)
                SettingsAction.ConfirmReset -> {
                    settings.resetProgress()
                    _effects.send(SettingsEffect.ProgressReset)
                }
            }
        }
    }
}

data class SettingsUiState(val showRomanization: Boolean = true, val voice: TtsStatus = TtsStatus.CHECKING)

sealed interface SettingsAction {
    data class SetRomanization(val show: Boolean) : SettingsAction
    /** The user confirmed DLG-02. */
    data object ConfirmReset : SettingsAction
}

sealed interface SettingsEffect {
    /** Snackbar "Progress reset". */
    data object ProgressReset : SettingsEffect
}
