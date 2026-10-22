package com.ganpanchange.domain.service

import com.ganpanchange.domain.model.SignId
import com.ganpanchange.domain.port.Clock
import com.ganpanchange.domain.port.UserDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

/** What Undo puts back: the card's saved time before the change, or null = it was not saved. */
data class UndoToken(val id: SignId, val previousSavedAt: Long?)

/** Result of ♡: the new state and how to undo it (snackbar). */
data class SaveToggle(val nowSaved: Boolean, val undo: UndoToken)

/** Saving cards (FR-50~53): ♡ toggles, Undo restores exactly, Save all keeps the given order. */
class SavedService(private val store: UserDataStore, private val clock: Clock) {

    /** Saved card ids, newest first. */
    val savedIds: Flow<List<SignId>> = store.data
        .map { data -> data.saved.entries.sortedByDescending { it.value }.map { it.key } }
        .distinctUntilChanged()

    suspend fun toggle(id: SignId): SaveToggle {
        var result: SaveToggle? = null
        store.update { data ->
            val before = data.saved[id]
            result = SaveToggle(nowSaved = before == null, undo = UndoToken(id, before))
            data.copy(saved = if (before == null) data.saved + (id to clock.nowMillis()) else data.saved - id)
        }
        return checkNotNull(result)
    }

    /** Puts the card back as it was, with its original saved time so the list order does not change (SAVE-04). */
    suspend fun undo(token: UndoToken) {
        store.update { data ->
            val saved = token.previousSavedAt
            data.copy(saved = if (saved == null) data.saved - token.id else data.saved + (token.id to saved))
        }
    }

    /**
     * Saves every card in [ids] that is not saved yet and returns how many were added (FR-80, quiz result).
     * Times are now, now+1, … in reverse, so the first card of [ids] ends up on top of the newest-first list.
     */
    suspend fun saveAll(ids: List<SignId>): Int {
        var added = 0
        store.update { data ->
            val fresh = ids.distinct().filterNot { it in data.saved }
            added = fresh.size
            val now = clock.nowMillis()
            data.copy(saved = data.saved + fresh.mapIndexed { i, id -> id to now + (fresh.size - 1 - i) })
        }
        return added
    }
}
