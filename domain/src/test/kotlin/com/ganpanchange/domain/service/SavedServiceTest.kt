package com.ganpanchange.domain.service

import com.ganpanchange.domain.fake.FakeUserDataStore
import com.ganpanchange.domain.model.SignId
import com.ganpanchange.domain.model.UserData
import com.ganpanchange.domain.port.Clock
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** TC-SAVE: ♡, Undo, Save all (FR-50~53, FR-80). */
class SavedServiceTest {

    private var now = 1_000L
    private val store = FakeUserDataStore()
    private val service = SavedService(store, Clock { now })
    private val a = SignId("a")
    private val b = SignId("b")
    private val c = SignId("c")

    @Test fun `SAVE-01 저장하면 지금 시각으로 저장, nowSaved`() = runTest {
        val r = service.toggle(a)
        assertTrue(r.nowSaved)
        assertEquals(mapOf(a to 1_000L), store.current.saved)
    }

    @Test fun `SAVE-02 다시 누르면 해제`() = runTest {
        service.toggle(a)
        assertFalse(service.toggle(a).nowSaved)
        assertEquals(emptyMap(), store.current.saved)
    }

    @Test fun `SAVE-03 저장 후 Undo면 해제 상태`() = runTest {
        service.undo(service.toggle(a).undo)
        assertEquals(emptyMap(), store.current.saved)
    }

    @Test fun `SAVE-04 해제 후 Undo면 원래 시각으로 복원해 순서 유지`() = runTest {
        store.update { UserData(saved = mapOf(a to 5L, b to 9L)) }
        now = 50L
        service.undo(service.toggle(a).undo)
        assertEquals(mapOf(a to 5L, b to 9L), store.current.saved)
        assertEquals(listOf(b, a), service.savedIds.first())
    }

    @Test fun `SAVE-05 모두 저장 - 이미 저장된 것은 빼고 개수 반환`() = runTest {
        store.update { UserData(saved = mapOf(b to 1L)) }
        assertEquals(2, service.saveAll(listOf(a, b, c)))
        assertEquals(setOf(a, b, c), store.current.saved.keys)
        assertEquals(1L, store.current.saved[b])
    }

    @Test fun `SAVE-06 같은 시각에 모두 저장해도 순서가 안정 - 넘긴 순서대로 위에서부터`() = runTest {
        service.saveAll(listOf(a, b, c))
        assertEquals(listOf(a, b, c), service.savedIds.first())
    }

    @Test fun `SAVE-07 모두 저장된 상태면 0`() = runTest {
        service.saveAll(listOf(a, b))
        val writes = store.writes
        assertEquals(0, service.saveAll(listOf(a, b)))
        assertEquals(writes + 1, store.writes)
    }

    @Test fun `저장 목록은 최신순`() = runTest {
        service.toggle(a); now = 2_000L; service.toggle(b)
        assertEquals(listOf(b, a), service.savedIds.first())
    }
}
