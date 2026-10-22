package com.ganpanchange.app.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ganpanchange.domain.port.UserDataStore
import com.ganpanchange.domain.service.ContentService
import com.ganpanchange.domain.service.ContentState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * App start-up (design §3.3): loads the card data and reads whether onboarding was done, in parallel.
 * The splash stays while this is Loading; on failure SCR-90 offers Try again.
 */
class AppViewModel(private val contentService: ContentService, private val store: UserDataStore) : ViewModel() {

    /** Read once at start: finishing onboarding later must not change the start screen under the user. */
    private val firstLaunch = MutableStateFlow<Boolean?>(null)

    val state: StateFlow<AppUiState> = combine(contentService.state, firstLaunch) { content, first ->
        when {
            content is ContentState.Failed -> AppUiState.Error
            content is ContentState.Ready && first != null -> AppUiState.Ready(firstLaunch = first)
            else -> AppUiState.Loading
        }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, AppUiState.Loading)

    init {
        viewModelScope.launch { firstLaunch.value = !store.data.first().onboardingDone }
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
}

sealed interface AppUiState {
    data object Loading : AppUiState
    /** [firstLaunch] = start with onboarding (FR-100). */
    data class Ready(val firstLaunch: Boolean) : AppUiState
    data object Error : AppUiState
}

sealed interface AppAction {
    data object Retry : AppAction
}
