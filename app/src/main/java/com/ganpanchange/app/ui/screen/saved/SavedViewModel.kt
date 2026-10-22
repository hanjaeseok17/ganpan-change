package com.ganpanchange.app.ui.screen.saved

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ganpanchange.app.R
import com.ganpanchange.app.ui.UiText
import com.ganpanchange.domain.model.LanguageTag
import com.ganpanchange.domain.model.Photo
import com.ganpanchange.domain.model.Sign
import com.ganpanchange.domain.model.SignId
import com.ganpanchange.domain.service.ContentService
import com.ganpanchange.domain.service.ContentState
import com.ganpanchange.domain.service.SavedService
import com.ganpanchange.domain.service.UndoToken
import com.ganpanchange.domain.text.TextResolver
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** SCR-30 Saved tab (PRD §4.13): saved cards newest first; ♥ removes with Undo (TC-VM-08). */
class SavedViewModel(private val saved: SavedService, content: ContentService) : ViewModel() {

    private val language = MutableStateFlow(LanguageTag.ENGLISH)

    val state: StateFlow<SavedUiState> = combine(
        saved.savedIds,
        content.state.filterIsInstance<ContentState.Ready>(),
        language,
    ) { ids, ready, lang ->
        val c = ready.content
        val text = TextResolver(c)
        // Ids no longer in the card data are skipped (DECK-21).
        val tiles = ids.mapNotNull { id -> c.sign(id)?.let { SavedTile(it, c.photosOf(id).firstOrNull(), text.meaning(id, lang)) } }
        if (tiles.isEmpty()) SavedUiState.Empty else SavedUiState.List(tiles)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SavedUiState.Loading)

    private val _effects = Channel<SavedEffect>(Channel.BUFFERED)
    val effects: Flow<SavedEffect> = _effects.receiveAsFlow()

    fun setLanguage(tag: LanguageTag) { language.value = tag }

    fun onAction(action: SavedAction) {
        viewModelScope.launch {
            when (action) {
                is SavedAction.Unsave -> {
                    val r = saved.toggle(action.id)
                    _effects.send(SavedEffect.Snackbar(UiText.Res(if (r.nowSaved) R.string.snack_saved else R.string.snack_removed), r.undo))
                }
                is SavedAction.Undo -> saved.undo(action.token)
            }
        }
    }
}

sealed interface SavedUiState {
    data object Loading : SavedUiState
    data object Empty : SavedUiState
    data class List(val tiles: kotlin.collections.List<SavedTile>) : SavedUiState
}

data class SavedTile(val sign: Sign, val photo: Photo?, val meaning: String)

sealed interface SavedAction {
    data class Unsave(val id: SignId) : SavedAction
    data class Undo(val token: UndoToken) : SavedAction
}

sealed interface SavedEffect {
    data class Snackbar(val message: UiText, val undo: UndoToken?) : SavedEffect
}
