package com.ganpanchange.domain.fake

import com.ganpanchange.domain.model.UserData
import com.ganpanchange.domain.port.UserDataStore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update

/** In-memory store: updates show at once; [writes] counts them. */
class FakeUserDataStore(initial: UserData = UserData()) : UserDataStore {
    private val state = MutableStateFlow(initial)
    override val data: StateFlow<UserData> = state

    var writes = 0
        private set

    /** The latest value, for assertions. */
    val current: UserData get() = state.value

    override suspend fun update(transform: (UserData) -> UserData) {
        state.update(transform)
        writes++
    }
}
