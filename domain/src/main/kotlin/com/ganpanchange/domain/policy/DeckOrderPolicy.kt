package com.ganpanchange.domain.policy

import com.ganpanchange.domain.model.Content
import com.ganpanchange.domain.model.DeckId
import com.ganpanchange.domain.model.DeckProgress
import com.ganpanchange.domain.model.SignId
import com.ganpanchange.domain.model.UserData
import kotlin.random.Random

/**
 * Pure card-order rules, the same as prototype3 (design §4.4, FR-42, 43, 46). No storage, no clock:
 * the service reads [UserData], asks these functions, and saves the answer.
 */
object DeckOrderPolicy {

    /**
     * The deck's cards in their original order: All = every card by category order, a category = its cards,
     * Saved = saved cards newest first. Ids no longer in the data are left out.
     */
    fun baseIds(content: Content, deck: DeckId, data: UserData): List<SignId> = when (deck) {
        DeckId.All -> {
            val rank = content.categories.withIndex().associate { (i, c) -> c.id to i }
            content.signs.filter { it.category in rank }.sortedBy { rank.getValue(it.category) }.map { it.id }
        }
        DeckId.Saved -> data.saved.entries.sortedByDescending { it.value }.map { it.key }.filter { content.sign(it) != null }
        is DeckId.Of -> content.signs.filter { it.category == deck.category }.map { it.id }
    }

    /** Saved order minus cards that are gone, plus new cards at the end in original order. */
    fun orderOf(base: List<SignId>, progress: DeckProgress): List<SignId> {
        val saved = progress.order ?: return base
        val present = base.toSet()
        val kept = saved.filter { it in present }
        val keptSet = kept.toSet()
        return kept + base.filterNot { it in keptSet }
    }

    /** A shuffled order that differs from [current] whenever two or more cards allow it (DECK-08). */
    fun reshuffle(ids: List<SignId>, current: List<SignId>, random: Random): List<SignId> {
        val shuffled = ids.shuffled(random)
        if (shuffled != current || ids.size < 2) return shuffled
        return shuffled.drop(1) + shuffled.first()
    }

    /** Index of the card to start at: [start] if it is in [ids], else the first card. */
    fun startIndex(ids: List<SignId>, start: SignId?): Int = ids.indexOf(start).coerceAtLeast(0)
}
