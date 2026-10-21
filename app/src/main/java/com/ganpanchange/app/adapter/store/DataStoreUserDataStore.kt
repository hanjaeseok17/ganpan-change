package com.ganpanchange.app.adapter.store

import android.util.Log
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.ganpanchange.domain.model.UserData
import com.ganpanchange.domain.port.UserDataStore
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.io.IOException

/**
 * [UserDataStore] on Jetpack DataStore Preferences (PRD §6.1). Key ↔ value mapping lives in [UserDataCodec];
 * this class only moves maps in and out. [update] is one `edit {}`, so it is atomic (TC-STORE-04).
 */
class DataStoreUserDataStore(
    private val store: DataStore<Preferences>,
    private val io: CoroutineDispatcher,
    private val log: (String, Throwable) -> Unit = { msg, e -> Log.w(TAG, msg, e) },
) : UserDataStore {

    override val data: Flow<UserData> = store.data
        .catch { e ->
            // A file that cannot be read must not stop the app: start empty (TC-STORE-05).
            if (e is IOException) { log("user data could not be read", e); emit(emptyPreferences()) } else throw e
        }
        .map { UserDataCodec.decode(it.byName()) }
        .distinctUntilChanged()
        .flowOn(io)

    override suspend fun update(transform: (UserData) -> UserData) {
        withContext(io) {
            store.edit { prefs ->
                val next = transform(UserDataCodec.decode(prefs.byName()))
                prefs.asMap().keys.filter { UserDataCodec.isManaged(it.name) }.forEach { prefs.remove(it) }
                UserDataCodec.encode(next).forEach { (name, value) -> prefs.put(name, value) }
            }
        }
    }

    private fun Preferences.byName(): Map<String, Any?> = asMap().mapKeys { it.key.name }

    private fun MutablePreferences.put(name: String, value: Any) {
        when (value) {
            is String -> this[stringPreferencesKey(name)] = value
            is Boolean -> this[booleanPreferencesKey(name)] = value
            is Int -> this[intPreferencesKey(name)] = value
            else -> error("UserDataCodec wrote an unsupported type for $name")
        }
    }

    private companion object { const val TAG = "UserDataStore" }
}
