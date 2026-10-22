package com.ganpanchange.app.ui.screen.quiz

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ganpanchange.app.R
import com.ganpanchange.app.ui.UiText
import com.ganpanchange.app.ui.screen.learn.CardImage
import com.ganpanchange.domain.model.BestScore
import com.ganpanchange.domain.model.DeckId
import com.ganpanchange.domain.model.LanguageTag
import com.ganpanchange.domain.policy.DeckOrderPolicy
import com.ganpanchange.domain.port.Speaker
import com.ganpanchange.domain.service.ContentService
import com.ganpanchange.domain.service.ContentState
import com.ganpanchange.domain.service.QuizService
import com.ganpanchange.domain.model.UserData
import com.ganpanchange.domain.text.TextResolver
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.stateIn

/** SCR-20 Quiz tab (PRD §4.10): one row per deck with best score and paused quiz; type C needs a voice. */
class QuizHomeViewModel(quiz: QuizService, content: ContentService, speaker: Speaker) : ViewModel() {

    private val language = MutableStateFlow(LanguageTag.ENGLISH)

    val state: StateFlow<QuizHomeUiState> = combine(
        quiz.home(),
        content.state.filterIsInstance<ContentState.Ready>(),
        language,
        speaker.status,
    ) { rows, ready, lang, _ ->
        val c = ready.content
        val text = TextResolver(c)
        QuizHomeUiState.Ready(
            canListen = c.signs.any { speaker.canSpeak(it.id) },
            rows = rows.map { r ->
                val ids = DeckOrderPolicy.baseIds(c, r.deck, UserData())
                val coverId = ids.firstOrNull { c.photosOf(it).isNotEmpty() } ?: ids.firstOrNull()
                QuizRowUi(
                    deck = r.deck,
                    title = when (val deck = r.deck) {
                        DeckId.All -> UiText.Res(R.string.deck_all)
                        DeckId.Saved -> UiText.Res(R.string.deck_saved)
                        is DeckId.Of -> UiText.Raw(text.categoryTitle(deck.category, lang))
                    },
                    // Saved rows show a ♥ instead of a photo (PRD §4.10).
                    thumbnail = if (r.deck == DeckId.Saved) null else coverId?.let { id -> c.sign(id)?.let { CardImage(it, c.photosOf(id).firstOrNull()) } },
                    count = r.count, best = r.best, paused = r.paused,
                )
            },
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), QuizHomeUiState.Loading)

    fun setLanguage(tag: LanguageTag) { language.value = tag }
}

sealed interface QuizHomeUiState {
    data object Loading : QuizHomeUiState
    data class Ready(val canListen: Boolean, val rows: List<QuizRowUi>) : QuizHomeUiState
}

data class QuizRowUi(
    val deck: DeckId,
    val title: UiText,
    val thumbnail: CardImage?,
    val count: Int,
    val best: BestScore?,
    val paused: Pair<Int, Int>?,
) {
    /** Saved with no cards cannot start (QSES-24). */
    val enabled: Boolean get() = count > 0
}
