package com.ganpanchange.app.adapter.store

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.ganpanchange.domain.model.SignId
import com.ganpanchange.domain.model.UserData
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Rule
import org.junit.rules.TemporaryFolder
import java.io.IOException
import kotlin.test.Test
import kotlin.test.assertEquals

/** TC-STORE-01, 04, 05 against a real DataStore file in a temp folder. */
class DataStoreUserDataStoreTest {

    @get:Rule val folder = TemporaryFolder()
    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private val prefs: DataStore<Preferences> by lazy {
        PreferenceDataStoreFactory.create(scope = scope) { folder.root.resolve("user.preferences_pb") }
    }
    private val logged = mutableListOf<String>()
    private val store by lazy { DataStoreUserDataStore(prefs, Dispatchers.IO) { msg, _ -> logged += msg } }

    @After fun tearDown() = scope.cancel()

    @Test fun `처음에는 빈 UserData`() = runBlocking { assertEquals(UserData(), store.data.first()) }

    @Test fun `STORE-01 저장하면 파일에 남고 다시 읽힌다`() = runBlocking {
        store.update { it.copy(saved = mapOf(SignId("yakguk") to 7L), onboardingDone = true) }
        val read = store.data.first()
        assertEquals(mapOf(SignId("yakguk") to 7L), read.saved)
        assertEquals(true, read.onboardingDone)
    }

    @Test fun `STORE-04 동시에 update 50번 - 모두 반영`() = runBlocking {
        (1..50).map { n -> async(Dispatchers.IO) { store.update { it.copy(saved = it.saved + (SignId("s$n") to n.toLong())) } } }.awaitAll()
        assertEquals(50, store.data.first().saved.size)
    }

    @Test fun `저장에서 지운 항목은 파일에서도 지워진다`() = runBlocking {
        store.update { it.copy(saved = mapOf(SignId("a") to 1L, SignId("b") to 2L)) }
        store.update { it.copy(saved = emptyMap()) }
        assertEquals(emptyMap(), store.data.first().saved)
        assertEquals(null, prefs.data.first()[stringPreferencesKey("savedIds")])
    }

    @Test fun `코덱이 모르는 키 (퀴즈 진행) 는 update 후에도 남는다`() = runBlocking {
        val quiz = stringPreferencesKey("quizProgress.food")
        prefs.edit { it[quiz] = "{}" }
        store.update { it.copy(hintFlipped = true) }
        assertEquals("{}", prefs.data.first()[quiz])
    }

    @Test fun `STORE-05 읽기 IOException - 빈 UserData, 앱은 계속`() = runBlocking {
        val broken = object : DataStore<Preferences> {
            override val data: Flow<Preferences> = flow { throw IOException("disk") }
            override suspend fun updateData(transform: suspend (Preferences) -> Preferences): Preferences = throw IOException("disk")
        }
        val s = DataStoreUserDataStore(broken, Dispatchers.IO) { msg, _ -> logged += msg }
        assertEquals(UserData(), s.data.first())
        assertEquals(1, logged.size)
    }
}
