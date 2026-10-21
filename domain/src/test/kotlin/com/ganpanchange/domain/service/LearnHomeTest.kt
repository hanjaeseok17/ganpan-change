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
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

/** TC-HOME: what the Learn tab shows (FR-40, 41, 44; design §4.4 LearnHome). */
class LearnHomeTest {

    private val food = DeckId.Of(CategoryId("food"))
    private var content: Content = testContent {
        category("food") { repeat(10) { sign("f$it", photo = it >= 2) } }
        category("shop") { repeat(3) { sign("s$it") } }
        category("empty")
    }

    private suspend fun home(data: UserData = UserData()): LearnHome {
        val contentService = ContentService(FakeContentSource.of(content), FakePhotoCatalog(content.photos))
        contentService.load()
        return DeckService(contentService, FakeUserDataStore(data), Random(1)).learnHome().first()
    }

    private fun at(i: Int, finished: Boolean = false) =
        UserData(lastDeck = food, decks = mapOf(food to DeckProgress(lastPosition = SignId("f$i"), finished = finished)))

    @Test fun `HOME-01 lastDeck 없으면 이어서 보기 없음`() = runTest { assertNull(home().continueCard) }

    @Test fun `HOME-02 첫 카드에 있으면 이어서 보기 없음`() = runTest { assertNull(home(at(0)).continueCard) }

    @Test fun `HOME-03 food 4번째 - 이어서 보기 4 of 10, 썸네일은 그 카드`() = runTest {
        val c = assertNotNull(home(at(3)).continueCard)
        assertEquals(food, c.deck)
        assertEquals(4, c.position)
        assertEquals(10, c.total)
        assertEquals(SignId("f3"), c.sign.id)
        assertEquals(0.4f, c.progress)
    }

    @Test fun `HOME-04 끝까지 본 카테고리는 이어서 보기 없음`() = runTest { assertNull(home(at(5, finished = true)).continueCard) }

    @Test fun `HOME-05 카드 0장 카테고리 타일은 숨김, All이 맨 앞`() = runTest {
        assertEquals(listOf(DeckId.All, food, DeckId.Of(CategoryId("shop"))), home().tiles.map { it.deck })
    }

    @Test fun `HOME-06 방문 전은 개수만, 방문 후는 위치와 진행률`() = runTest {
        val before = home().tiles.first { it.deck == food }
        assertEquals(10, before.count)
        assertNull(before.position)
        val after = home(at(6)).tiles.first { it.deck == food }
        assertEquals(7, after.position)
        assertEquals(0.7f, after.progress)
    }

    @Test fun `끝까지 본 카테고리 타일은 진행률 100%`() = runTest {
        assertEquals(1f, home(at(9, finished = true)).tiles.first { it.deck == food }.progress)
    }

    @Test fun `HOME-07 커버는 사진 있는 첫 카드, 사진이 없으면 첫 카드`() = runTest {
        val h = home()
        assertEquals(SignId("f2"), h.tiles.first { it.deck == food }.cover.id)
        assertEquals(SignId("s0"), h.tiles.first { it.deck == DeckId.Of(CategoryId("shop")) }.cover.id)
    }

    @Test fun `HOME-08 개수는 데이터에서 센다`() = runTest {
        content = testContent { category("food") { repeat(61) { sign("f$it") } } }
        val h = home()
        assertEquals(61, h.totalSigns)
        assertEquals(61, h.tiles.first { it.deck == DeckId.All }.count)
    }

    @Test fun `HOME-09 카테고리 order를 바꾸면 타일 순서도 바뀐다`() = runTest {
        content = testContent {
            category("food", order = 2) { sign("f0") }
            category("shop", order = 1) { sign("s0") }
        }
        assertEquals(listOf(DeckId.All, DeckId.Of(CategoryId("shop")), food), home().tiles.map { it.deck })
    }
}
