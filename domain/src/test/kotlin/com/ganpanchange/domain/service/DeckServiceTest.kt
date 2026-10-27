package com.ganpanchange.domain.service

import com.ganpanchange.domain.fake.FakeContentSource
import com.ganpanchange.domain.fake.FakePhotoCatalog
import com.ganpanchange.domain.fake.FakeUserDataStore
import com.ganpanchange.domain.fake.testContent
import com.ganpanchange.domain.model.CategoryId
import com.ganpanchange.domain.model.Content
import com.ganpanchange.domain.model.DeckId
import com.ganpanchange.domain.model.DeckProgress
import com.ganpanchange.domain.model.SignId
import com.ganpanchange.domain.model.UserData
import kotlinx.coroutines.test.runTest
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** TC-DECK: card order and position (FR-1~8, 42, 43, 46, 102; design §4.4 DeckOrderPolicy). */
class DeckServiceTest {

    private val food = DeckId.Of(CategoryId("food"))
    private val foodIds = (0 until 10).map { SignId("f$it") }
    private var content: Content = testContent {
        category("food") { repeat(10) { sign("f$it") } }
        category("shop") { repeat(3) { sign("s$it") } }
        category("empty")
    }
    private val store = FakeUserDataStore()

    private suspend fun service(initial: UserData? = null): DeckService {
        if (initial != null) store.update { initial }
        val contentService = ContentService(FakeContentSource.of(content), FakePhotoCatalog(content.photos))
        contentService.load()
        return DeckService(contentService, store, Random(42))
    }

    private fun progress(deck: DeckId = food) = store.current.decks[deck] ?: DeckProgress()

    @Test fun `DECK-01 처음 연 food - 원래 순서, 0번, lastDeck과 lastPosition 저장`() = runTest {
        val s = assertNotNull(service().open(food))
        assertEquals(foodIds, s.ids)
        assertEquals(0, s.index)
        assertEquals(food, store.current.lastDeck)
        assertEquals(SignId("f0"), progress().lastPosition)
    }

    @Test fun `DECK-02 7번째에서 나가고 다시 열면 7번째부터`() = runTest {
        val svc = service()
        svc.moveTo(assertNotNull(svc.open(food)), 6, swiped = true)
        val again = assertNotNull(svc.open(food))
        assertEquals(6, again.index)
        assertEquals(foodIds, again.ids)
    }

    @Test fun `DECK-03 섞기 켬 - 순서 바뀜, 0번, 저장`() = runTest {
        val svc = service()
        val s = svc.toggleShuffle(svc.moveTo(assertNotNull(svc.open(food)), 4, swiped = false))
        assertNotEquals(foodIds, s.ids)
        assertEquals(foodIds.toSet(), s.ids.toSet())
        assertEquals(0, s.index)
        assertTrue(progress().shuffled)
        assertEquals(s.ids, progress().order)
        assertFalse(progress().finished)
        assertEquals(s.ids.first(), progress().lastPosition)
    }

    @Test fun `DECK-04 섞기 끔 - 원래 순서, order 삭제, 0번`() = runTest {
        val svc = service()
        val off = svc.toggleShuffle(svc.toggleShuffle(assertNotNull(svc.open(food))))
        assertEquals(foodIds, off.ids)
        assertNull(progress().order)
        assertFalse(progress().shuffled)
        assertEquals(0, off.index)
    }

    @Test fun `DECK-05 마지막 카드로 가면 finished`() = runTest {
        val svc = service()
        svc.moveTo(assertNotNull(svc.open(food)), 9, swiped = true)
        assertTrue(progress().finished)
    }

    @Test fun `DECK-06 끝까지 본 카테고리를 다시 열면 새로 섞인 순서로 첫 카드부터`() = runTest {
        val svc = service()
        svc.moveTo(assertNotNull(svc.open(food)), 9, swiped = true)
        val again = assertNotNull(svc.open(food))
        assertEquals(0, again.index)
        assertNotEquals(foodIds, again.ids)
        assertTrue(progress().shuffled)
        assertFalse(progress().finished)
    }

    @Test fun `DECK-07 finished인데 startId로 열면 섞지 않고 그 카드부터`() = runTest {
        val svc = service()
        svc.moveTo(assertNotNull(svc.open(food)), 9, swiped = true)
        val s = assertNotNull(svc.open(food, startId = SignId("f3")))
        assertEquals(foodIds, s.ids)
        assertEquals(3, s.index)
        assertTrue(progress().finished)
    }

    @Test fun `DECK-08 Shuffle & start over - 이전과 다른 순서, 0번`() = runTest {
        val svc = service()
        val first = svc.toggleShuffle(assertNotNull(svc.open(food)))
        val done = svc.moveTo(first, 10, swiped = false)
        val again = svc.restartShuffled(done)
        assertNotEquals(first.ids, again.ids)
        assertEquals(0, again.index)
        assertTrue(progress().shuffled)
        assertFalse(progress().finished)
    }

    @Test fun `DECK-09 저장된 순서에 없는 새 카드는 끝에 붙는다`() = runTest {
        val saved = listOf("f3", "f1").map(::SignId)
        content = testContent { category("food") { listOf("f1", "f2", "f3").forEach { sign(it) } } }
        val s = assertNotNull(service(UserData(decks = mapOf(food to DeckProgress(order = saved)))).open(food))
        assertEquals(listOf("f3", "f1", "f2").map(::SignId), s.ids)
    }

    @Test fun `DECK-10 저장된 순서의 카드가 데이터에서 사라지면 빼고 나머지 순서 유지`() = runTest {
        val saved = listOf("f3", "gone", "f1", "f2").map(::SignId)
        content = testContent { category("food") { listOf("f1", "f2", "f3").forEach { sign(it) } } }
        val s = assertNotNull(service(UserData(decks = mapOf(food to DeckProgress(order = saved)))).open(food))
        assertEquals(listOf("f3", "f1", "f2").map(::SignId), s.ids)
    }

    @Test fun `DECK-11 lastPosition 카드가 사라졌으면 0번부터`() = runTest {
        val s = assertNotNull(service(UserData(decks = mapOf(food to DeckProgress(lastPosition = SignId("gone"))))).open(food))
        assertEquals(0, s.index)
    }

    @Test fun `DECK-12 카드 0장 카테고리는 열 수 없다`() = runTest {
        assertNull(service().open(DeckId.Of(CategoryId("empty"))))
        assertNull(service().open(DeckId.Of(CategoryId("nope"))))
    }

    @Test fun `DECK-13 1장 카테고리에서 완료 페이지로 가면 finished`() = runTest {
        content = testContent { category("one") { sign("o1") } }
        val one = DeckId.Of(CategoryId("one"))
        val svc = service()
        svc.moveTo(assertNotNull(svc.open(one)), 1, swiped = true)
        assertTrue(progress(one).finished)
    }

    @Test fun `DECK-14 범위 밖 이동은 0과 n으로 자른다`() = runTest {
        val svc = service()
        val s = assertNotNull(svc.open(food))
        assertEquals(10, svc.moveTo(s, 13, swiped = false).index)
        assertEquals(0, svc.moveTo(svc.moveTo(s, 3, false), -1, swiped = false).index)
    }

    @Test fun `DECK-15 같은 위치로 이동하면 저장하지 않는다`() = runTest {
        val svc = service()
        val s = svc.moveTo(assertNotNull(svc.open(food)), 2, swiped = false)
        val writes = store.writes
        svc.moveTo(s, 2, swiped = true)
        assertEquals(writes, store.writes)
    }

    @Test fun `DECK-16 스와이프면 hintSwiped, 버튼이면 그대로`() = runTest {
        val svc = service()
        val s = svc.moveTo(assertNotNull(svc.open(food)), 1, swiped = false)
        assertFalse(store.current.hintSwiped)
        svc.moveTo(s, 2, swiped = true)
        assertTrue(store.current.hintSwiped)
    }

    @Test fun `DECK-17 뒤집기 1번 + 스와이프 1번이면 힌트 영구 숨김`() = runTest {
        val svc = service()
        svc.markFlipped()
        assertFalse(svc.hintHidden(store.current))
        svc.moveTo(assertNotNull(svc.open(food)), 1, swiped = true)
        assertTrue(svc.hintHidden(store.current))
    }

    @Test fun `완료 페이지에서는 lastPosition을 바꾸지 않는다`() = runTest {
        val svc = service()
        val s = svc.moveTo(assertNotNull(svc.open(food)), 9, swiped = true)
        svc.moveTo(s, 10, swiped = true)
        assertEquals(SignId("f9"), progress().lastPosition)
    }

    @Test fun `DECK-20 Saved 덱은 저장 시각 최신순`() = runTest {
        val saved = mapOf(SignId("f3") to 3L, SignId("f1") to 1L, SignId("f2") to 2L)
        val s = assertNotNull(service(UserData(saved = saved)).open(DeckId.Saved))
        assertEquals(listOf("f3", "f2", "f1").map(::SignId), s.ids)
    }

    @Test fun `DECK-21 Saved에 데이터에 없는 id는 무시, 하나도 없으면 열 수 없다`() = runTest {
        val s = assertNotNull(service(UserData(saved = mapOf(SignId("gone") to 9L, SignId("f1") to 1L))).open(DeckId.Saved))
        assertEquals(listOf(SignId("f1")), s.ids)
        assertNull(service(UserData(saved = mapOf(SignId("gone") to 9L))).open(DeckId.Saved))
    }

    @Test fun `All 덱은 모든 카드를 카테고리 순서대로`() = runTest {
        val s = assertNotNull(service().open(DeckId.All))
        assertEquals(13, s.ids.size)
        assertEquals(SignId("f0"), s.ids.first())
        assertEquals(SignId("s2"), s.ids.last())
    }

    // A card opened from Saved or Photo translate must not move "Continue" (user request 2026-10-28).
    @Test fun `DECK-30 keepPlace=false로 연 카드는 위치를 저장하지 않음`() = runTest {
        val svc = service()
        svc.moveTo(assertNotNull(svc.open(food)), 6, swiped = false)          // the user was at f6
        val peek = assertNotNull(svc.open(DeckId.All, SignId("s1"), keepPlace = false))
        assertEquals(SignId("s1"), peek.ids[peek.index])
        val moved = svc.moveTo(peek, peek.index + 1, swiped = true)
        svc.toggleShuffle(moved)
        assertEquals(food, store.current.lastDeck)
        assertEquals(SignId("f6"), progress().lastPosition)
        assertNull(store.current.decks[DeckId.All])
        assertTrue(store.current.hintSwiped)                                   // the swipe hint still counts
    }
}
