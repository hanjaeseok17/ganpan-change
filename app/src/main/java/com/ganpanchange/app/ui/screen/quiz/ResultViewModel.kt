package com.ganpanchange.app.ui.screen.quiz

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ganpanchange.domain.model.LanguageTag
import com.ganpanchange.domain.model.Photo
import com.ganpanchange.domain.model.ScoreGrade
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

/** SCR-22 result (PRD §4.12): score, grade, missed cards with ♡, Save all. The result comes from the route. */
class ResultViewModel(
    private val total: Int,
    private val correct: Int,
    private val missed: List<SignId>,
    private val newBest: Boolean,
    private val saved: SavedService,
    content: ContentService,
) : ViewModel() {

    private val language = MutableStateFlow(LanguageTag.ENGLISH)

    val state: StateFlow<ResultUiState?> = combine(
        content.state.filterIsInstance<ContentState.Ready>(),
        saved.savedIds,
        language,
    ) { ready, savedIds, lang ->
        val c = ready.content
        val text = TextResolver(c)
        val percent = ScoreGrade.percent(correct, total)
        ResultUiState(
            correct = correct, total = total, percent = percent, grade = ScoreGrade.of(percent), newBest = newBest,
            missed = missed.mapNotNull { id ->
                c.sign(id)?.let { MissedCard(it, c.photosOf(id).firstOrNull(), text.meaning(id, lang), text.note(id, lang), id in savedIds) }
            },
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    private val _effects = Channel<ResultEffect>(Channel.BUFFERED)
    val effects: Flow<ResultEffect> = _effects.receiveAsFlow()

    fun setLanguage(tag: LanguageTag) { language.value = tag }

    fun toggleSave(id: SignId) {
        viewModelScope.launch {
            val r = saved.toggle(id)
            _effects.send(ResultEffect.Toggled(r.nowSaved, r.undo))
        }
    }

    fun undo(token: UndoToken) { viewModelScope.launch { saved.undo(token) } }

    /** Saves the missed cards that are not saved yet (FR-80); the snackbar says how many. */
    fun saveAll() {
        viewModelScope.launch { _effects.send(ResultEffect.SavedAll(saved.saveAll(missed))) }
    }
}

data class MissedCard(val sign: Sign, val photo: Photo?, val meaning: String, val note: String, val saved: Boolean)

data class ResultUiState(
    val correct: Int,
    val total: Int,
    val percent: Int,
    val grade: ScoreGrade,
    val newBest: Boolean,
    val missed: List<MissedCard>,
) {
    /** Save all is off when every missed card is saved already. */
    val canSaveAll: Boolean get() = missed.any { !it.saved }
}

sealed interface ResultEffect {
    data class Toggled(val nowSaved: Boolean, val undo: UndoToken) : ResultEffect
    data class SavedAll(val count: Int) : ResultEffect
}
