package com.ganpanchange.app.ui.screen.viewer

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ganpanchange.app.R
import com.ganpanchange.app.ui.UiText
import com.ganpanchange.domain.model.Content
import com.ganpanchange.domain.model.DeckId
import com.ganpanchange.domain.model.LanguageTag
import com.ganpanchange.domain.model.Loanword
import com.ganpanchange.domain.model.Photo
import com.ganpanchange.domain.model.Sign
import com.ganpanchange.domain.model.SignId
import com.ganpanchange.domain.service.ContentService
import com.ganpanchange.domain.service.ContentState
import com.ganpanchange.domain.service.DeckService
import com.ganpanchange.domain.port.Speaker
import com.ganpanchange.domain.service.DeckSession
import com.ganpanchange.domain.service.SavedService
import com.ganpanchange.domain.service.SettingsService
import com.ganpanchange.domain.service.UndoToken
import com.ganpanchange.domain.text.PronunciationLine
import com.ganpanchange.domain.text.TextResolver
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * SCR-11 card viewer (PRD §4.8): one deck, its position, shuffle. Every move is saved through [DeckService]
 * so leaving and coming back resumes at the same card (FR-42). Moves run one at a time, in order.
 */
class ViewerViewModel(
    private val deck: DeckId,
    private val startId: SignId?,
    private val decks: DeckService,
    private val content: ContentService,
    private val saved: SavedService,
    private val speaker: Speaker,
    private val settings: SettingsService,
    /** False when a single card was opened from Saved or Photo translate: "Continue" stays where it was. */
    private val keepPlace: Boolean = true,
) : ViewModel() {

    private val _state = MutableStateFlow<ViewerUiState>(ViewerUiState.Loading)
    val state: StateFlow<ViewerUiState> = _state.asStateFlow()

    private val _effects = Channel<ViewerEffect>(Channel.BUFFERED)
    val effects: Flow<ViewerEffect> = _effects.receiveAsFlow()

    private val language = MutableStateFlow(LanguageTag.ENGLISH)
    private val lock = Mutex()
    private var session: DeckSession? = null
    private var loaded: Content? = null
    private var hintHidden = true
    private var savedIds: Set<SignId> = emptySet()
    private var showRomanization = true

    init {
        viewModelScope.launch {
            val c = content.state.filterIsInstance<ContentState.Ready>().first().content
            loaded = c
            val opened = lock.withLock { decks.open(deck, startId, keepPlace) }
            if (opened == null) {
                _effects.send(ViewerEffect.Close)      // empty deck (e.g. every saved card was removed)
                return@launch
            }
            session = opened
            publish(opened)
        }
        viewModelScope.launch {
            // The voice check finishing or a recording ending changes what the 🔊 buttons show.
            combine(speaker.status, speaker.playing) { _, playing -> playing }.collect { playing ->
                _state.update { if (it is ViewerUiState.Ready) it.copy(playingId = playing, speakable = speakable(it.cards)) else it }
            }
        }
        viewModelScope.launch {
            // FR-60: the pronunciation chip follows the setting at once, even on an open card.
            settings.showRomanization.collect { show ->
                showRomanization = show
                session?.let(::publish)
            }
        }
        viewModelScope.launch {
            saved.savedIds.collect { ids ->
                savedIds = ids.toSet()
                _state.update { if (it is ViewerUiState.Ready) it.copy(savedIds = savedIds) else it }
            }
        }
        viewModelScope.launch {
            decks.hintHidden.collect { hidden ->
                hintHidden = hidden
                _state.update { if (it is ViewerUiState.Ready) it.copy(hintVisible = !hidden) else it }
            }
        }
    }

    fun setLanguage(tag: LanguageTag) {
        language.value = tag
        session?.let(::publish)
    }

    fun onAction(action: ViewerAction) {
        when (action) {
            is ViewerAction.Move -> { speaker.stop(); move { decks.moveTo(it, action.index, action.swiped) } }
            ViewerAction.Previous -> { speaker.stop(); move { decks.moveTo(it, it.index - 1, swiped = false) } }
            ViewerAction.Next -> { speaker.stop(); move { decks.moveTo(it, it.index + 1, swiped = false) } }
            is ViewerAction.Speak -> {
                // No recording and no Korean voice: explain how to add one (DLG-03) instead of staying silent.
                if (speaker.canSpeak(action.sign.id)) speaker.speak(action.sign.korean, action.sign.id)
                else viewModelScope.launch { _effects.send(ViewerEffect.VoiceMissing) }
            }
            ViewerAction.StopSpeaking -> speaker.stop()
            ViewerAction.StartOver -> move { s ->
                decks.restartShuffled(s).also { _effects.send(ViewerEffect.Snackbar(UiText.Res(R.string.snack_shuffled))) }
            }
            is ViewerAction.ToggleSave -> viewModelScope.launch {
                val r = saved.toggle(action.id)
                _effects.send(ViewerEffect.Snackbar(UiText.Res(if (r.nowSaved) R.string.snack_saved else R.string.snack_removed), r.undo))
            }
            is ViewerAction.Undo -> viewModelScope.launch { saved.undo(action.token) }
            ViewerAction.Flipped -> viewModelScope.launch { decks.markFlipped() }
            ViewerAction.ToggleShuffle -> move { s ->
                decks.toggleShuffle(s).also { next ->
                    _effects.send(ViewerEffect.Snackbar(UiText.Res(if (next.shuffled) R.string.snack_shuffled else R.string.snack_original_order)))
                }
            }
        }
    }

    private fun move(block: suspend (DeckSession) -> DeckSession) {
        viewModelScope.launch {
            lock.withLock {
                val current = session ?: return@withLock
                val next = block(current)
                session = next
                publish(next)
            }
        }
    }

    private fun publish(s: DeckSession) {
        val c = loaded ?: return
        val cards = s.ids.mapNotNull { id -> c.sign(id)?.let { card(c, it) } }
        _state.value = ViewerUiState.Ready(
            title = title(c),
            cards = cards,
            index = s.index,
            shuffled = s.shuffled,
            hintVisible = !hintHidden,
            savedIds = savedIds,
            playingId = speaker.playing.value,
            speakable = speakable(cards),
        )
    }

    private fun speakable(cards: List<ViewerCard>): Set<SignId> = cards.map { it.sign.id }.filter(speaker::canSpeak).toSet()

    override fun onCleared() = speaker.stop()

    private fun card(c: Content, sign: Sign): ViewerCard {
        val text = TextResolver(c)
        val lang = language.value
        return ViewerCard(
            sign = sign,
            photo = c.photosOf(sign.id).firstOrNull(),
            pronunciation = PronunciationLine.of(sign, showRomanization),
            meaning = text.meaning(sign.id, lang),
            note = text.note(sign.id, lang),
            loanword = sign.loanword,
            category = text.categoryTitle(sign.category, lang),
        )
    }

    private fun title(c: Content): UiText = when (deck) {
        DeckId.All -> UiText.Res(R.string.deck_all)
        DeckId.Saved -> UiText.Res(R.string.deck_saved)
        is DeckId.Of -> UiText.Raw(TextResolver(c).categoryTitle(deck.category, language.value))
    }
}

sealed interface ViewerUiState {
    data object Loading : ViewerUiState

    /** [index] runs 0..cards.size; cards.size is the all-seen page. */
    data class Ready(
        val title: UiText,
        val cards: List<ViewerCard>,
        val index: Int,
        val shuffled: Boolean,
        val hintVisible: Boolean,
        val savedIds: Set<SignId> = emptySet(),
        /** Card whose 🔊 is playing. */
        val playingId: SignId? = null,
        /** Cards that have a recording or can use the Korean voice. */
        val speakable: Set<SignId> = emptySet(),
    ) : ViewerUiState {
        val total: Int get() = cards.size
        val onDonePage: Boolean get() = index >= cards.size
        val canGoBack: Boolean get() = index > 0
        val canGoNext: Boolean get() = index < cards.size
        /** CMP-10: current number ÷ cards, 100% on the all-seen page. */
        val progress: Float get() = if (cards.isEmpty()) 0f else (index + 1).coerceAtMost(cards.size).toFloat() / cards.size
    }
}

sealed interface ViewerAction {
    /** The pager settled on [index]; [swiped] = the user dragged it there. */
    data class Move(val index: Int, val swiped: Boolean) : ViewerAction
    data object Previous : ViewerAction
    data object Next : ViewerAction
    data object ToggleShuffle : ViewerAction
    /** The user flipped a card (FR-102 hint). */
    data object Flipped : ViewerAction
    /** "Shuffle & start over" on the all-seen page (FR-46, DECK-08). */
    data object StartOver : ViewerAction
    /** ♡ on a card (FR-50). */
    data class ToggleSave(val id: SignId) : ViewerAction
    data class Undo(val token: UndoToken) : ViewerAction
    /** 🔊 on the card back (FR-30). */
    data class Speak(val sign: Sign) : ViewerAction
    /** The card turned to its front: stop the sound. */
    data object StopSpeaking : ViewerAction
}

sealed interface ViewerEffect {
    /** [undo] = show an Undo action that sends [ViewerAction.Undo]. */
    data class Snackbar(val message: UiText, val undo: UndoToken? = null) : ViewerEffect
    data object Close : ViewerEffect
    /** DLG-03: no recording and no Korean voice. */
    data object VoiceMissing : ViewerEffect
}

/** One card in the viewer: the front image and everything on the back (PRD §4.8.2). */
data class ViewerCard(
    val sign: Sign,
    val photo: Photo?,
    /** "[식땅] · sikdang"; null hides the chip. */
    val pronunciation: String?,
    val meaning: String,
    val note: String,
    val loanword: Loanword?,
    val category: String,
)
