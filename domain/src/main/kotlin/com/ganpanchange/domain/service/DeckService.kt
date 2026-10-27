package com.ganpanchange.domain.service

import com.ganpanchange.domain.model.Content
import com.ganpanchange.domain.model.DeckId
import com.ganpanchange.domain.model.DeckProgress
import com.ganpanchange.domain.model.Sign
import com.ganpanchange.domain.model.SignId
import com.ganpanchange.domain.model.UserData
import com.ganpanchange.domain.policy.DeckOrderPolicy
import com.ganpanchange.domain.port.UserDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlin.random.Random

/** An open deck in the card viewer. [index] runs 0..ids.size; ids.size is the "all seen" page (SCR-12). */
/** [keepPlace] = false: a card opened from Saved or Photo translate; moving through it saves no position. */
data class DeckSession(
    val deck: DeckId,
    val ids: List<SignId>,
    val index: Int,
    val shuffled: Boolean = false,
    val keepPlace: Boolean = true,
) {
    val size: Int get() = ids.size
    val onDonePage: Boolean get() = index >= ids.size
}

/** Learn tab data (PRD §4.7). Titles are not here: the screen picks them in the current language. */
data class LearnHome(val continueCard: ContinueCard?, val tiles: List<DeckTile>, val totalSigns: Int)

/** "Continue" card: [position] is 1-based ("Sign 4 of 10"). */
data class ContinueCard(val deck: DeckId, val sign: Sign, val position: Int, val total: Int) {
    val progress: Float get() = position.toFloat() / total
}

/** A category photo tile. [position] is null before the deck was opened. */
data class DeckTile(val deck: DeckId, val count: Int, val cover: Sign, val position: Int?) {
    val progress: Float? get() = position?.let { it.toFloat() / count }
}

/**
 * Opening decks and moving through them (FR-1~8, 41~46, 102). Rules live in [DeckOrderPolicy];
 * this class reads and saves [UserData]. All shuffles use the injected [random].
 */
class DeckService(
    private val contentService: ContentService,
    private val store: UserDataStore,
    private val random: Random,
) {
    private suspend fun content(): Content = contentService.state.filterIsInstance<ContentState.Ready>().first().content

    /**
     * Opens [deck] at [startId], or where the user left it. Null when the deck has no cards (DECK-12).
     * [keepPlace] = false (a card opened from Saved or Photo translate) leaves "Continue" where it was.
     */
    suspend fun open(deck: DeckId, startId: SignId? = null, keepPlace: Boolean = true): DeckSession? {
        val content = content()
        if (!keepPlace) {
            val data = store.data.first()
            val base = DeckOrderPolicy.baseIds(content, deck, data)
            if (base.isEmpty()) return null
            val ids = DeckOrderPolicy.orderOf(base, data.decks[deck] ?: DeckProgress())
            return DeckSession(deck, ids, DeckOrderPolicy.startIndex(ids, startId), data.decks[deck]?.shuffled == true, keepPlace = false)
        }
        var session: DeckSession? = null
        store.update { data ->
            val base = DeckOrderPolicy.baseIds(content, deck, data)
            if (base.isEmpty()) return@update data
            var progress = data.decks[deck] ?: DeckProgress()
            val ids: List<SignId>
            if (startId == null && progress.finished) {
                // FR-46: a deck seen to the end starts again, freshly shuffled.
                ids = DeckOrderPolicy.reshuffle(base, DeckOrderPolicy.orderOf(base, progress), random)
                progress = progress.copy(order = ids, shuffled = true, finished = false, lastPosition = ids.first())
            } else {
                ids = DeckOrderPolicy.orderOf(base, progress)
            }
            val index = DeckOrderPolicy.startIndex(ids, startId ?: progress.lastPosition)
            session = DeckSession(deck, ids, index, progress.shuffled)
            data.copy(lastDeck = deck, decks = data.decks + (deck to progress.copy(lastPosition = ids[index])))
        }
        return session
    }

    /** Moves to [index] (clamped to 0..n). Nothing is saved when the position does not change (DECK-15). */
    suspend fun moveTo(session: DeckSession, index: Int, swiped: Boolean): DeckSession {
        val target = index.coerceIn(0, session.size)
        if (target == session.index) return session
        if (!session.keepPlace) {
            if (swiped) store.update { it.copy(hintSwiped = true) }
            return session.copy(index = target)
        }
        store.update { data ->
            var progress = data.decks[session.deck] ?: DeckProgress()
            if (target < session.size) progress = progress.copy(lastPosition = session.ids[target])
            if (target >= session.size - 1) progress = progress.copy(finished = true)
            data.copy(
                hintSwiped = data.hintSwiped || swiped,
                lastDeck = if (target < session.size) session.deck else data.lastDeck,
                decks = data.decks + (session.deck to progress),
            )
        }
        return session.copy(index = target)
    }

    /** 🔀: on = a new shuffled order, off = original order; both restart at the first card. */
    suspend fun toggleShuffle(session: DeckSession): DeckSession {
        val content = content()
        if (!session.keepPlace) {
            val base = DeckOrderPolicy.baseIds(content, session.deck, store.data.first()).ifEmpty { session.ids }
            val ids = if (session.shuffled) base else DeckOrderPolicy.reshuffle(base, session.ids, random)
            return session.copy(ids = ids, index = 0, shuffled = !session.shuffled)
        }
        var next = session
        store.update { data ->
            val base = DeckOrderPolicy.baseIds(content, session.deck, data).ifEmpty { session.ids }
            val progress = data.decks[session.deck] ?: DeckProgress()
            val ids = if (progress.shuffled) base else DeckOrderPolicy.reshuffle(base, session.ids, random)
            next = DeckSession(session.deck, ids, 0, shuffled = !progress.shuffled)
            val updated = progress.copy(
                order = if (progress.shuffled) null else ids,
                shuffled = !progress.shuffled, finished = false, lastPosition = ids.first(),
            )
            data.copy(lastDeck = session.deck, decks = data.decks + (session.deck to updated))
        }
        return next
    }

    /** "Shuffle & start over" on the all-seen page (DECK-08). */
    suspend fun restartShuffled(session: DeckSession): DeckSession {
        val ids = DeckOrderPolicy.reshuffle(session.ids, session.ids, random)
        if (!session.keepPlace) return session.copy(ids = ids, index = 0, shuffled = true)
        store.update { data ->
            val progress = (data.decks[session.deck] ?: DeckProgress())
                .copy(order = ids, shuffled = true, finished = false, lastPosition = ids.first())
            data.copy(lastDeck = session.deck, decks = data.decks + (session.deck to progress))
        }
        return DeckSession(session.deck, ids, 0, shuffled = true)
    }

    /** The user flipped a card once (FR-102). */
    suspend fun markFlipped() {
        if (store.data.first().hintFlipped) return
        store.update { it.copy(hintFlipped = true) }
    }

    /** "Tap to flip · Swipe for next" hides for good after one flip and one swipe (FR-102, DECK-17). */
    fun hintHidden(data: UserData): Boolean = data.hintFlipped && data.hintSwiped

    /** [hintHidden] as it changes. */
    val hintHidden: Flow<Boolean> get() = store.data.map(::hintHidden).distinctUntilChanged()

    /** The Learn tab: Continue card + All + every category that has cards (FR-40, 41, 44). */
    fun learnHome(): Flow<LearnHome> =
        combine(contentService.state.filterIsInstance<ContentState.Ready>(), store.data) { ready, data ->
            buildHome(ready.content, data)
        }.distinctUntilChanged()

    private fun buildHome(content: Content, data: UserData): LearnHome {
        val decks = listOf(DeckId.All) + content.categories.map { DeckId.Of(it.id) }
        val tiles = decks.mapNotNull { deck ->
            val base = DeckOrderPolicy.baseIds(content, deck, data)
            if (base.isEmpty()) return@mapNotNull null
            val progress = data.decks[deck]
            val ids = DeckOrderPolicy.orderOf(base, progress ?: DeckProgress())
            val position = when {
                progress == null -> null
                progress.finished -> ids.size
                else -> ids.indexOf(progress.lastPosition).takeIf { it >= 0 }?.plus(1)
            }
            val cover = base.firstOrNull { content.photosOf(it).isNotEmpty() } ?: base.first()
            DeckTile(deck, base.size, content.sign(cover) ?: return@mapNotNull null, position)
        }
        return LearnHome(continueCard(content, data), tiles, content.signs.size)
    }

    private fun continueCard(content: Content, data: UserData): ContinueCard? {
        val deck = data.lastDeck ?: return null
        val progress = data.decks[deck] ?: return null
        if (progress.finished) return null
        val ids = DeckOrderPolicy.orderOf(DeckOrderPolicy.baseIds(content, deck, data), progress)
        val i = ids.indexOf(progress.lastPosition)
        if (i <= 0) return null
        return ContinueCard(deck, content.sign(ids[i]) ?: return null, i + 1, ids.size)
    }
}
