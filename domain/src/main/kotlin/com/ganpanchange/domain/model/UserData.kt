package com.ganpanchange.domain.model

/**
 * Everything the app remembers about the user, as one immutable value (docs/IMPLEMENTATION_DESIGN.md §4.1, PRD §6.1).
 * Services change it with copy(); the DataStore adapter (Phase 2) saves it.
 */
data class UserData(
    /** Saved cards and when they were saved (Saved tab: newest first). */
    val saved: Map<SignId, Long> = emptyMap(),
    val decks: Map<DeckId, DeckProgress> = emptyMap(),
    /** Deck the "Continue" card points to. */
    val lastDeck: DeckId? = null,
    val best: Map<DeckId, BestScore> = emptyMap(),
    /** Quizzes left in the middle, to continue later (FR-84). Retry rounds are never kept. */
    val quizzes: Map<DeckId, QuizSession> = emptyMap(),
    val showRomanization: Boolean = true,
    val onboardingDone: Boolean = false,
    val hintFlipped: Boolean = false,
    val hintSwiped: Boolean = false,
)

/** Where the user is in one deck (FR-42, FR-43, FR-46). */
data class DeckProgress(
    /** Card order after shuffling; null = original order. */
    val order: List<SignId>? = null,
    val lastPosition: SignId? = null,
    /** Reached the last card; the next visit starts a new shuffled round. */
    val finished: Boolean = false,
    val shuffled: Boolean = false,
)

/** Best quiz score of a deck and when it was reached (FR-82). */
data class BestScore(val percent: Int, val atMillis: Long)
