package com.ganpanchange.app.adapter.store

import com.ganpanchange.domain.model.BestScore
import com.ganpanchange.domain.model.DeckId
import com.ganpanchange.domain.model.DeckProgress
import com.ganpanchange.domain.model.QuizSession
import com.ganpanchange.domain.model.SignId
import com.ganpanchange.domain.model.UserData

/**
 * [UserData] ↔ DataStore Preferences values, as plain `name → String/Boolean/Int` maps so it can be tested
 * without Android (docs/IMPLEMENTATION_DESIGN.md §7.6, PRD §6.1). Unknown keys are ignored; a broken value
 * drops only its own entry, never the whole store.
 */
object UserDataCodec {
    const val SCHEMA_VERSION = 1

    const val SCHEMA = "schemaVersion"
    const val SAVED = "savedIds"
    const val LAST_DECK = "lastDeck"
    const val SHOW_ROMANIZATION = "showRomanization"
    const val ONBOARDING_DONE = "onboardingDone"
    const val HINT_FLIPPED = "hintFlipped"
    const val HINT_SWIPED = "hintSwiped"
    const val LAST_POSITION = "lastPosition."
    const val DECK_ORDER = "deckOrder."
    const val DECK_FINISHED = "deckFinished."
    const val SHUFFLE = "shuffle."
    const val QUIZ_BEST = "quizBest."
    const val QUIZ_PROGRESS = "quizProgress."

    private val FLAT = setOf(SCHEMA, SAVED, LAST_DECK, SHOW_ROMANIZATION, ONBOARDING_DONE, HINT_FLIPPED, HINT_SWIPED)
    private val PER_DECK = listOf(LAST_POSITION, DECK_ORDER, DECK_FINISHED, SHUFFLE, QUIZ_BEST, QUIZ_PROGRESS)
    private val SIGN_ID = Regex("^[a-z0-9]+(-[a-z0-9]+)*$")

    /** Keys this codec writes. Other keys in the file are left alone. */
    fun isManaged(name: String): Boolean = name in FLAT || PER_DECK.any { name.startsWith(it) }

    fun encode(data: UserData): Map<String, Any> = buildMap {
        put(SCHEMA, SCHEMA_VERSION)
        if (data.saved.isNotEmpty()) put(SAVED, data.saved.entries.joinToString(",") { "${it.key.value}=${it.value}" })
        data.lastDeck?.let { put(LAST_DECK, it.key) }
        put(SHOW_ROMANIZATION, data.showRomanization)
        put(ONBOARDING_DONE, data.onboardingDone)
        put(HINT_FLIPPED, data.hintFlipped)
        put(HINT_SWIPED, data.hintSwiped)
        data.decks.forEach { (deck, p) ->
            p.lastPosition?.let { put(LAST_POSITION + deck.key, it.value) }
            p.order?.let { put(DECK_ORDER + deck.key, it.joinToString(",") { id -> id.value }) }
            if (p.finished) put(DECK_FINISHED + deck.key, true)
            if (p.shuffled) put(SHUFFLE + deck.key, true)
        }
        data.best.forEach { (deck, b) -> put(QUIZ_BEST + deck.key, "${b.percent}@${b.atMillis}") }
        data.quizzes.filterValues { !it.retry }.forEach { (deck, s) -> put(QUIZ_PROGRESS + deck.key, QuizProgressJson.encode(s)) }
    }

    fun decode(values: Map<String, Any?>): UserData {
        val decks = mutableMapOf<DeckId, DeckProgress>()
        fun deck(id: DeckId, change: (DeckProgress) -> DeckProgress) { decks[id] = change(decks[id] ?: DeckProgress()) }
        val best = mutableMapOf<DeckId, BestScore>()
        val quizzes = mutableMapOf<DeckId, QuizSession>()

        values.forEach { (name, value) ->
            val prefix = PER_DECK.firstOrNull { name.startsWith(it) } ?: return@forEach
            val id = DeckId.parse(name.removePrefix(prefix)) ?: return@forEach
            when (prefix) {
                LAST_POSITION -> (value as? String)?.let(::signId)?.let { s -> deck(id) { it.copy(lastPosition = s) } }
                DECK_ORDER -> (value as? String)?.let(::signIds)?.let { o -> deck(id) { it.copy(order = o) } }
                DECK_FINISHED -> (value as? Boolean)?.let { f -> deck(id) { it.copy(finished = f) } }
                SHUFFLE -> (value as? Boolean)?.let { s -> deck(id) { it.copy(shuffled = s) } }
                QUIZ_BEST -> (value as? String)?.let(::bestScore)?.let { best[id] = it }
                QUIZ_PROGRESS -> (value as? String)?.let { QuizProgressJson.decode(id, it) }?.let { quizzes[id] = it }
            }
        }
        return UserData(
            saved = (values[SAVED] as? String)?.let(::savedIds).orEmpty(),
            decks = decks,
            lastDeck = (values[LAST_DECK] as? String)?.let(DeckId::parse),
            best = best,
            quizzes = quizzes,
            showRomanization = values[SHOW_ROMANIZATION] as? Boolean ?: true,
            onboardingDone = values[ONBOARDING_DONE] as? Boolean ?: false,
            hintFlipped = values[HINT_FLIPPED] as? Boolean ?: false,
            hintSwiped = values[HINT_SWIPED] as? Boolean ?: false,
        )
    }

    private fun signId(text: String): SignId? = text.takeIf { SIGN_ID.matches(it) }?.let(::SignId)

    /** A list with one bad id is dropped whole: a partial shuffle order would skip cards. */
    private fun signIds(text: String): List<SignId>? {
        if (text.isEmpty()) return null
        val ids = text.split(",").map { signId(it) ?: return null }
        return ids.takeIf { it.toSet().size == it.size }
    }

    /** Bad pairs are dropped one by one: losing one saved card beats losing all of them. */
    private fun savedIds(text: String): Map<SignId, Long> = text.split(",").mapNotNull { pair ->
        val (id, at) = pair.split("=").takeIf { it.size == 2 } ?: return@mapNotNull null
        val sign = signId(id) ?: return@mapNotNull null
        val millis = at.toLongOrNull()?.takeIf { it >= 0 } ?: return@mapNotNull null
        sign to millis
    }.toMap()

    private fun bestScore(text: String): BestScore? {
        val (p, at) = text.split("@").takeIf { it.size == 2 } ?: return null
        val percent = p.toIntOrNull()?.takeIf { it in 0..100 } ?: return null
        val millis = at.toLongOrNull()?.takeIf { it >= 0 } ?: return null
        return BestScore(percent, millis)
    }
}
