package com.ganpanchange.app.ui.screen.quiz

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ganpanchange.app.R
import com.ganpanchange.app.ui.UiText
import com.ganpanchange.domain.model.Content
import com.ganpanchange.domain.model.DeckId
import com.ganpanchange.domain.model.LanguageTag
import com.ganpanchange.domain.model.Photo
import com.ganpanchange.domain.model.QuestionType
import com.ganpanchange.domain.model.QuizResult
import com.ganpanchange.domain.model.QuizSession
import com.ganpanchange.domain.model.Sign
import com.ganpanchange.domain.model.SignId
import com.ganpanchange.domain.port.Speaker
import com.ganpanchange.domain.service.ContentService
import com.ganpanchange.domain.service.ContentState
import com.ganpanchange.domain.service.QuizService
import com.ganpanchange.domain.service.QuizStart
import com.ganpanchange.domain.service.QuizStep
import com.ganpanchange.domain.service.SettingsService
import com.ganpanchange.domain.text.PronunciationLine
import com.ganpanchange.domain.text.TextResolver
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * SCR-21 quiz (PRD §4.11, TC-VM-05~07). [retryIds] = a "Retry mistakes" round. A paused quiz is offered
 * first (DLG-04); every answer is saved by [QuizService]; the last Next ends in [QuizEffect.Finished].
 */
class QuizViewModel(
    private val deck: DeckId,
    private val retryIds: List<SignId>?,
    private val quiz: QuizService,
    private val content: ContentService,
    private val speaker: Speaker,
    private val settings: SettingsService,
) : ViewModel() {

    private val _state = MutableStateFlow<QuizUiState>(QuizUiState.Loading)
    val state: StateFlow<QuizUiState> = _state.asStateFlow()

    private val _effects = Channel<QuizEffect>(Channel.BUFFERED)
    val effects: Flow<QuizEffect> = _effects.receiveAsFlow()

    private val lock = Mutex()
    private var session: QuizSession? = null
    private var loaded: Content? = null
    private var language = LanguageTag.ENGLISH
    private var autoPlayed = -1
    private var autoPlay: Job? = null
    private var showRomanization = true

    init {
        viewModelScope.launch {
            speaker.playing.collect { playing -> _state.update { if (it is QuizUiState.Playing) it.copy(playingId = playing) else it } }
        }
        viewModelScope.launch {
            // FR-60: the feedback line follows the romanization setting like the card back (QA-06).
            settings.showRomanization.collect { show ->
                showRomanization = show
                session?.let(::publish)
            }
        }
    }

    /** The screen's language; the first call also starts the quiz (choices are compared in this language). */
    fun setLanguage(tag: LanguageTag) {
        val first = _state.value == QuizUiState.Loading && session == null
        language = tag
        if (first) viewModelScope.launch { begin() } else session?.let(::publish)
    }

    private suspend fun begin() {
        loaded = loaded ?: content.state.filterIsInstance<ContentState.Ready>().first().content
        val start = if (retryIds != null) quiz.startRetry(deck, retryIds, language) else quiz.start(deck, language)
        when (start) {
            is QuizStart.Ready -> show(start.session)
            is QuizStart.AskResume -> _state.value = QuizUiState.AskResume(start.answered, start.total, start.correct)
            QuizStart.Unavailable -> _effects.send(QuizEffect.Close(kept = false))
        }
    }

    fun onAction(action: QuizAction) {
        viewModelScope.launch {
            lock.withLock {
                when (action) {
                    QuizAction.Continue -> quiz.resume(deck)?.let(::show) ?: begin()
                    QuizAction.StartOver -> (quiz.startOver(deck, language) as? QuizStart.Ready)?.let { show(it.session) }
                    is QuizAction.Answer -> session?.let { s ->
                        val next = quiz.answer(s, action.choice)
                        if (next != s) _effects.send(QuizEffect.Answered(correct = next.correct > s.correct))
                        show(next)
                    }
                    QuizAction.Next -> session?.let { s ->
                        speaker.stop()
                        when (val step = quiz.next(s)) {
                            is QuizStep.Next -> show(step.session)
                            is QuizStep.Finished -> _effects.send(QuizEffect.Finished(step.result))
                        }
                    }
                    QuizAction.Speak -> session?.let { s ->
                        // No recording and no Korean voice: explain (DLG-03) instead of staying silent.
                        if (speaker.canSpeak(s.current.sign)) speak(s.current.sign) else _effects.send(QuizEffect.VoiceMissing)
                    }
                    QuizAction.RequestQuit -> {
                        val s = session
                        if (s == null) _effects.send(QuizEffect.Close(kept = false))
                        else _effects.send(QuizEffect.AskQuit(kept = !s.retry && s.answered > 0))
                    }
                    QuizAction.Quit -> {
                        speaker.stop()
                        val kept = session?.let { quiz.quit(it) } ?: false
                        _effects.send(QuizEffect.Close(kept))
                    }
                }
            }
        }
    }

    private fun speak(id: SignId) {
        val sign = loaded?.sign(id) ?: return
        if (speaker.canSpeak(id)) speaker.speak(sign.korean, id)
    }

    private fun show(s: QuizSession) {
        session = s
        publish(s)
        // Type C plays once by itself 300ms after it appears, not again when the screen redraws (QSES-26).
        if (s.current.type == QuestionType.LISTEN_TO_WORD && s.answer == null && autoPlayed != s.index) {
            autoPlayed = s.index
            autoPlay?.cancel()
            autoPlay = viewModelScope.launch { delay(AUTO_PLAY_MS); speak(s.current.sign) }
        }
    }

    private fun publish(s: QuizSession) {
        val c = loaded ?: return
        val text = TextResolver(c)
        val q = s.current
        val sign = c.sign(q.sign) ?: return
        val choices = q.choices.map { id ->
            if (q.type == QuestionType.SIGN_TO_MEANING) text.meaning(id, language) else c.sign(id)?.korean.orEmpty()
        }
        _state.value = QuizUiState.Playing(
            title = when (deck) {
                DeckId.All -> UiText.Res(R.string.deck_all)
                DeckId.Saved -> UiText.Res(R.string.deck_saved)
                is DeckId.Of -> UiText.Raw(text.categoryTitle(deck.category, language))
            },
            number = s.index + 1,
            total = s.total,
            type = q.type,
            sign = sign,
            // Type A shows one fixed photo of the card for the whole question (PRD §4.11.2).
            photo = c.photosOf(q.sign).firstOrNull(),
            meaning = text.meaning(q.sign, language),
            pronunciation = PronunciationLine.of(sign, showRomanization),
            choices = choices,
            koreanChoices = q.type != QuestionType.SIGN_TO_MEANING,
            answer = s.answer,
            correctIndex = q.correctIndex,
            isLast = s.isLast,
            playingId = speaker.playing.value,
            canSpeak = speaker.canSpeak(q.sign),
        )
    }

    override fun onCleared() = speaker.stop()

    private companion object { const val AUTO_PLAY_MS = 300L }
}

sealed interface QuizUiState {
    data object Loading : QuizUiState
    /** DLG-04: continue the paused quiz or start a new one. */
    data class AskResume(val answered: Int, val total: Int, val correct: Int) : QuizUiState
    data class Playing(
        val title: UiText,
        val number: Int,
        val total: Int,
        val type: QuestionType,
        val sign: Sign,
        val photo: Photo?,
        val meaning: String,
        val pronunciation: String?,
        val choices: List<String>,
        val koreanChoices: Boolean,
        val answer: Int?,
        val correctIndex: Int,
        val isLast: Boolean,
        val playingId: SignId? = null,
        /** The card has a recording or the device has a Korean voice. */
        val canSpeak: Boolean = true,
    ) : QuizUiState {
        val answered: Boolean get() = answer != null
        val wasCorrect: Boolean get() = answer == correctIndex
        /** 12dp bar: answered questions over all. */
        val progress: Float get() = (number - if (answered) 0 else 1).toFloat() / total
    }
}

sealed interface QuizAction {
    data object Continue : QuizAction
    data object StartOver : QuizAction
    data class Answer(val choice: Int) : QuizAction
    data object Next : QuizAction
    data object Speak : QuizAction
    /** ✕ or back: ask first (DLG-01). */
    data object RequestQuit : QuizAction
    data object Quit : QuizAction
}

sealed interface QuizEffect {
    /** Vibrate once for right, twice for wrong (QSES-27). */
    data class Answered(val correct: Boolean) : QuizEffect
    /** DLG-03: no recording and no Korean voice. */
    data object VoiceMissing : QuizEffect
    /** DLG-01; [kept] picks the wording. */
    data class AskQuit(val kept: Boolean) : QuizEffect
    /** Leave the quiz; [kept] = show "Quiz progress saved". */
    data class Close(val kept: Boolean) : QuizEffect
    data class Finished(val result: QuizResult) : QuizEffect
}
