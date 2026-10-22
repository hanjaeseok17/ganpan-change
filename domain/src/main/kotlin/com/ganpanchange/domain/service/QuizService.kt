package com.ganpanchange.domain.service

import com.ganpanchange.domain.model.BestScore
import com.ganpanchange.domain.model.Content
import com.ganpanchange.domain.model.DeckId
import com.ganpanchange.domain.model.LanguageTag
import com.ganpanchange.domain.model.QuizResult
import com.ganpanchange.domain.model.QuizSession
import com.ganpanchange.domain.model.SignId
import com.ganpanchange.domain.model.UserData
import com.ganpanchange.domain.policy.DeckOrderPolicy
import com.ganpanchange.domain.policy.QuizGenerator
import com.ganpanchange.domain.port.Clock
import com.ganpanchange.domain.port.Speaker
import com.ganpanchange.domain.port.UserDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.first
import kotlin.random.Random

/** What happens when a quiz is started (FR-84, FR-85). */
sealed interface QuizStart {
    data class Ready(val session: QuizSession) : QuizStart
    /** A paused quiz exists: ask Continue / Start over (DLG-04). */
    data class AskResume(val answered: Int, val total: Int, val correct: Int) : QuizStart
    /** No cards (e.g. nothing saved). */
    data object Unavailable : QuizStart
}

sealed interface QuizStep {
    data class Next(val session: QuizSession) : QuizStep
    data class Finished(val result: QuizResult) : QuizStep
}

/** One row of the Quiz tab (PRD §4.10). [paused] = (answered, total) of a quiz left in the middle. */
data class QuizDeckItem(val deck: DeckId, val count: Int, val best: BestScore?, val paused: Pair<Int, Int>?)

/**
 * Quizzes from start to result (FR-70~85, design §4.4). A normal round is saved after every answer and
 * deleted when finished; a Retry round is never saved and never touches the best score (§12-1).
 */
class QuizService(
    private val contentService: ContentService,
    private val store: UserDataStore,
    private val speaker: Speaker,
    random: Random,
    private val clock: Clock,
) {
    private val generator = QuizGenerator(random)

    private suspend fun content(): Content = contentService.state.filterIsInstance<ContentState.Ready>().first().content

    /** Quiz tab rows: All, every category with cards, then Saved (shown even when empty). */
    fun home(): Flow<List<QuizDeckItem>> =
        combine(contentService.state.filterIsInstance<ContentState.Ready>(), store.data) { ready, data ->
            val c = ready.content
            val decks = listOf(DeckId.All) + c.categories.map { DeckId.Of(it.id) }
            decks.mapNotNull { deck -> item(c, data, deck).takeIf { it.count > 0 } } + item(c, data, DeckId.Saved)
        }.distinctUntilChanged()

    private fun item(c: Content, data: UserData, deck: DeckId): QuizDeckItem {
        val paused = data.quizzes[deck]?.takeIf { valid(c, it) }?.let { it.answered to it.total }
        return QuizDeckItem(deck, DeckOrderPolicy.baseIds(c, deck, data).size, data.best[deck], paused)
    }

    suspend fun start(deck: DeckId, lang: LanguageTag): QuizStart {
        val c = content()
        val data = store.data.first()
        val saved = data.quizzes[deck]
        if (saved != null) {
            if (valid(c, saved)) return QuizStart.AskResume(saved.answered, saved.total, saved.correct)
            store.update { it.copy(quizzes = it.quizzes - deck) }   // a card was removed: forget it (QSES-21)
        }
        return fresh(c, data, deck, lang)
    }

    /** "Retry mistakes": only these cards, never saved (QGEN-13). */
    suspend fun startRetry(deck: DeckId, ids: List<SignId>, lang: LanguageTag): QuizStart {
        val c = content()
        val pool = ids.filter { c.sign(it) != null }
        if (pool.isEmpty()) return QuizStart.Unavailable
        return QuizStart.Ready(generator.generate(c, deck, pool, lang, speaker::canSpeak, retry = true))
    }

    suspend fun resume(deck: DeckId): QuizSession? = store.data.first().quizzes[deck]?.takeIf { valid(content(), it) }

    suspend fun startOver(deck: DeckId, lang: LanguageTag): QuizStart {
        store.update { it.copy(quizzes = it.quizzes - deck) }
        return fresh(content(), store.data.first(), deck, lang)
    }

    private fun fresh(c: Content, data: UserData, deck: DeckId, lang: LanguageTag): QuizStart {
        val pool = DeckOrderPolicy.baseIds(c, deck, data)
        if (pool.isEmpty()) return QuizStart.Unavailable
        return QuizStart.Ready(generator.generate(c, deck, pool, lang, speaker::canSpeak))
    }

    suspend fun answer(session: QuizSession, choice: Int): QuizSession = session.answer(choice).also { save(it) }

    suspend fun next(session: QuizSession): QuizStep {
        if (session.answer == null) return QuizStep.Next(session)
        if (!session.isLast) return QuizStep.Next(session.next().also { save(it) })
        return QuizStep.Finished(finish(session))
    }

    /** ✕ / back during a quiz: true = progress was kept (DLG-01 wording, "Quiz progress saved"). */
    suspend fun quit(session: QuizSession): Boolean {
        save(session)
        return !session.retry && session.answered > 0
    }

    private suspend fun finish(s: QuizSession): QuizResult {
        val percent = QuizResult(s.deck, s.total, s.correct, s.missed, newBest = false, retry = s.retry).percent
        var newBest = false
        if (!s.retry) {
            store.update { data ->
                val before = data.best[s.deck]
                newBest = before != null && percent > before.percent
                val best = if (before == null || percent > before.percent) data.best + (s.deck to BestScore(percent, clock.nowMillis())) else data.best
                data.copy(best = best, quizzes = data.quizzes - s.deck)
            }
        }
        return QuizResult(s.deck, s.total, s.correct, s.missed, newBest, s.retry)
    }

    /** Normal rounds are kept once something is answered; before the first answer the save is removed. */
    private suspend fun save(s: QuizSession) {
        if (s.retry) return
        store.update { data -> data.copy(quizzes = if (s.answered > 0) data.quizzes + (s.deck to s) else data.quizzes - s.deck) }
    }

    /** Every question and choice card is still in the data (QSES-21). */
    private fun valid(c: Content, s: QuizSession): Boolean =
        s.questions.isNotEmpty() && s.index in s.questions.indices &&
            s.questions.all { q -> c.sign(q.sign) != null && q.choices.all { c.sign(it) != null } && q.sign in q.choices }
}
