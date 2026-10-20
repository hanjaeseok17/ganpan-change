package com.ganpanchange.app.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ganpanchange.domain.service.ContentService
import com.ganpanchange.domain.service.ContentState
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** App start-up: loads the card data; on failure shows SCR-90 with Try again (design §3.3). */
class AppViewModel(private val contentService: ContentService) : ViewModel() {

    val state: StateFlow<AppUiState> = contentService.state
        .map { it.toUiState() }
        .stateIn(viewModelScope, SharingStarted.Eagerly, contentService.state.value.toUiState())

    init {
        load()
    }

    fun onAction(action: AppAction) {
        when (action) {
            AppAction.Retry -> load()
        }
    }

    private fun load() {
        viewModelScope.launch { contentService.load() }
    }

    private fun ContentState.toUiState(): AppUiState = when (this) {
        ContentState.Loading -> AppUiState.Loading
        is ContentState.Failed -> AppUiState.Error
        is ContentState.Ready -> AppUiState.Ready(signCount = content.signs.size)
    }
}

sealed interface AppUiState {
    data object Loading : AppUiState
    /** Phase 1 placeholder until the Learn tab arrives in Phase 3. */
    data class Ready(val signCount: Int) : AppUiState
    data object Error : AppUiState
}

sealed interface AppAction {
    data object Retry : AppAction
}
