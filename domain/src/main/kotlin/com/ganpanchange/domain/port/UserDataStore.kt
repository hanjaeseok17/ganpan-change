package com.ganpanchange.domain.port

import com.ganpanchange.domain.model.UserData
import kotlinx.coroutines.flow.Flow

/**
 * Where [UserData] is kept (docs/IMPLEMENTATION_DESIGN.md §5). The app's adapter is DataStore.
 * Both members are main-safe.
 */
interface UserDataStore {
    /** The current value, then every change. A store that cannot be read gives an empty [UserData]. */
    val data: Flow<UserData>

    /** Atomic read-modify-write: two updates at the same time are both kept. */
    suspend fun update(transform: (UserData) -> UserData)
}
