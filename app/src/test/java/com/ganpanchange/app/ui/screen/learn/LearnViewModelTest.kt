package com.ganpanchange.app.ui.screen.learn

import com.ganpanchange.app.R
import com.ganpanchange.app.testing.MainDispatcherRule
import com.ganpanchange.app.ui.UiText
import com.ganpanchange.app.ui.languageTagOf
import com.ganpanchange.domain.fake.FakeContentSource
import com.ganpanchange.domain.fake.FakePhotoCatalog
import com.ganpanchange.domain.fake.FakeUserDataStore
import com.ganpanchange.domain.fake.testContent
import com.ganpanchange.domain.model.CategoryId
import com.ganpanchange.domain.model.DeckId
import com.ganpanchange.domain.model.DeckProgress
import com.ganpanchange.domain.model.LanguageTag
import com.ganpanchange.domain.model.SignId
import com.ganpanchange.domain.model.UserData
import com.ganpanchange.domain.service.ContentService
import com.ganpanchange.domain.service.DeckService
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import java.util.Locale
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull

/** TC-VM-10: Learn tab state (titles in the UI language, photos, Continue card). */
class LearnViewModelTest {

    @get:Rule val main = MainDispatcherRule()

    private val content = testContent {
        category("food") { repeat(4) { sign("f$it", photo = it > 0) } }
        category("shop") { sign("s0") }
    }

    private suspend fun vm(data: UserData = UserData()): LearnViewModel {
        val contentService = ContentService(FakeContentSource.of(content), FakePhotoCatalog(content.photos))
        contentService.load()
        return LearnViewModel(DeckService(contentService, FakeUserDataStore(data), Random(1)), contentService)
    }

    private suspend fun LearnViewModel.ready() = state.filterIsInstance<LearnUiState.Ready>().first()

    @Test fun `타일 제목 - All은 문구 리소스, 카테고리는 콘텐츠 언어 팩`() = runTest {
        val s = vm().ready()
        assertEquals(UiText.Res(R.string.deck_all), s.tiles[0].title)
        assertEquals(UiText.Raw("Food"), s.tiles[1].title)
        assertEquals(5, s.totalSigns)
    }

    @Test fun `커버 사진 - 사진 있는 카드는 사진, 없으면 null (그린 간판)`() = runTest {
        val s = vm().ready()
        val food = s.tiles.first { it.deck == DeckId.Of(CategoryId("food")) }
        assertEquals(SignId("f1"), food.cover.sign.id)
        assertEquals("photos/ai/f1.jpg", food.cover.photo?.assetPath)
        assertNull(s.tiles.first { it.deck == DeckId.Of(CategoryId("shop")) }.cover.photo)
    }

    @Test fun `이어서 보기 - 그 카드와 사진, 위치`() = runTest {
        val food = DeckId.Of(CategoryId("food"))
        val s = vm(UserData(lastDeck = food, decks = mapOf(food to DeckProgress(lastPosition = SignId("f2"))))).ready()
        val c = assertNotNull(s.continueCard)
        assertEquals(3, c.position)
        assertEquals(4, c.total)
        assertEquals(SignId("f2"), c.card.sign.id)
        assertIs<UiText.Raw>(c.title)
    }

    @Test fun `언어 태그 - 중국어는 zh-CN, 모르는 언어는 영어`() {
        assertEquals(LanguageTag("zh-CN"), languageTagOf(Locale.SIMPLIFIED_CHINESE))
        assertEquals(LanguageTag("ko"), languageTagOf(Locale.KOREAN))
        assertEquals(LanguageTag("es"), languageTagOf(Locale.forLanguageTag("es-MX")))
        assertEquals(LanguageTag.ENGLISH, languageTagOf(Locale.FRENCH))
    }
}
