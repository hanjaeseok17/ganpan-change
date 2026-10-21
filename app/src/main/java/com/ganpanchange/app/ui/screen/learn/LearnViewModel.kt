package com.ganpanchange.app.ui.screen.learn

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ganpanchange.app.R
import com.ganpanchange.app.ui.UiText
import com.ganpanchange.domain.model.Content
import com.ganpanchange.domain.model.DeckId
import com.ganpanchange.domain.model.LanguageTag
import com.ganpanchange.domain.model.Photo
import com.ganpanchange.domain.model.Sign
import com.ganpanchange.domain.service.ContentService
import com.ganpanchange.domain.service.ContentState
import com.ganpanchange.domain.service.DeckService
import com.ganpanchange.domain.text.TextResolver
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.stateIn

/** SCR-10 Learn tab (PRD §4.7): Continue card and category tiles in the current language (TC-VM-10). */
class LearnViewModel(decks: DeckService, content: ContentService) : ViewModel() {

    private val language = MutableStateFlow(LanguageTag.ENGLISH)

    val state: StateFlow<LearnUiState> = combine(
        decks.learnHome(),
        content.state.filterIsInstance<ContentState.Ready>(),
        language,
    ) { home, ready, lang ->
        val c = ready.content
        val text = TextResolver(c)
        LearnUiState.Ready(
            continueCard = home.continueCard?.let {
                ContinueUi(it.deck, deckTitle(it.deck, text, lang), card(c, it.sign), it.position, it.total, it.progress)
            },
            tiles = home.tiles.map { TileUi(it.deck, deckTitle(it.deck, text, lang), it.count, it.position, it.progress, card(c, it.cover)) },
            totalSigns = home.totalSigns,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), LearnUiState.Loading)

    /** The screen tells the ViewModel which language it is drawn in. */
    fun setLanguage(tag: LanguageTag) { language.value = tag }

    private fun deckTitle(deck: DeckId, text: TextResolver, lang: LanguageTag): UiText = when (deck) {
        DeckId.All -> UiText.Res(R.string.deck_all)
        DeckId.Saved -> UiText.Res(R.string.deck_saved)
        is DeckId.Of -> UiText.Raw(text.categoryTitle(deck.category, lang))
    }

    private fun card(content: Content, sign: Sign) = CardImage(sign, content.photosOf(sign.id).firstOrNull())
}

sealed interface LearnUiState {
    data object Loading : LearnUiState
    data class Ready(val continueCard: ContinueUi?, val tiles: List<TileUi>, val totalSigns: Int) : LearnUiState
}

/** A sign and the photo to show for it (null = drawn sign). */
data class CardImage(val sign: Sign, val photo: Photo?)

data class ContinueUi(val deck: DeckId, val title: UiText, val card: CardImage, val position: Int, val total: Int, val progress: Float)

data class TileUi(val deck: DeckId, val title: UiText, val count: Int, val position: Int?, val progress: Float?, val cover: CardImage)
