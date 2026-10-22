package com.ganpanchange.app.ui.screen.viewer

import app.cash.turbine.test
import com.ganpanchange.app.R
import com.ganpanchange.app.testing.MainDispatcherRule
import com.ganpanchange.app.ui.UiText
import com.ganpanchange.domain.fake.FakeContentSource
import com.ganpanchange.domain.fake.FakePhotoCatalog
import com.ganpanchange.domain.fake.FakeSpeaker
import com.ganpanchange.domain.fake.FakeUserDataStore
import com.ganpanchange.domain.fake.testContent
import com.ganpanchange.domain.model.CategoryId
import com.ganpanchange.domain.model.DeckId
import com.ganpanchange.domain.model.SignId
import com.ganpanchange.domain.model.UserData
import com.ganpanchange.domain.service.ContentService
import com.ganpanchange.domain.service.DeckService
import com.ganpanchange.domain.service.SavedService
import com.ganpanchange.domain.service.SettingsService
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue

/** TC-VM-01: card viewer state, moves, shuffle snackbars, hint (PRD §4.8, DECK-18/19). */
class ViewerViewModelTest {

    @get:Rule val main = MainDispatcherRule()

    private val food = DeckId.Of(CategoryId("food"))
    private val content = testContent { category("food") { repeat(5) { sign("f$it", photo = it % 2 == 0) } } }
    private val store = FakeUserDataStore()
    private var speaker = FakeSpeaker()

    private suspend fun vm(deck: DeckId = food, start: SignId? = null, data: UserData = UserData()): ViewerViewModel {
        store.update { data }
        val contentService = ContentService(FakeContentSource.of(content), FakePhotoCatalog(content.photos))
        contentService.load()
        return ViewerViewModel(deck, start, DeckService(contentService, store, Random(3)), contentService, SavedService(store) { 1_000L }, speaker, SettingsService(store))
    }

    private fun ViewerViewModel.ready() = assertIs<ViewerUiState.Ready>(state.value)

    @Test fun `열면 제목, 카드 5장, 0번, 사진 유무`() = runTest {
        val s = vm().ready()
        assertEquals(UiText.Raw("Food"), s.title)
        assertEquals(5, s.total)
        assertEquals(0, s.index)
        assertEquals("photos/ai/f0.jpg", s.cards[0].photo?.assetPath)
        assertEquals(null, s.cards[1].photo)
    }

    @Test fun `startId로 열면 그 카드부터`() = runTest {
        assertEquals(3, vm(start = SignId("f3")).ready().index)
    }

    @Test fun `DECK-19 0번에서는 이전 비활성, 다음 활성`() = runTest {
        val s = vm().ready()
        assertFalse(s.canGoBack)
        assertTrue(s.canGoNext)
    }

    @Test fun `DECK-18 완료 페이지 - 진행 100%, 다음 비활성, 위치 저장은 마지막 카드`() = runTest {
        val v = vm(start = SignId("f4"))
        v.onAction(ViewerAction.Next)
        val s = v.ready()
        assertTrue(s.onDonePage)
        assertEquals(1f, s.progress)
        assertFalse(s.canGoNext)
        assertEquals(SignId("f4"), store.current.decks.getValue(food).lastPosition)
    }

    @Test fun `이전·다음 버튼과 스와이프 이동이 저장된다`() = runTest {
        val v = vm()
        v.onAction(ViewerAction.Next)
        v.onAction(ViewerAction.Next)
        v.onAction(ViewerAction.Previous)
        assertEquals(1, v.ready().index)
        assertFalse(store.current.hintSwiped)
        v.onAction(ViewerAction.Move(3, swiped = true))
        assertEquals(3, v.ready().index)
        assertEquals(SignId("f3"), store.current.decks.getValue(food).lastPosition)
        assertTrue(store.current.hintSwiped)
    }

    @Test fun `섞기 켜고 끄면 스낵바 Shuffled, Original order`() = runTest {
        val v = vm()
        v.effects.test {
            v.onAction(ViewerAction.ToggleShuffle)
            assertEquals(ViewerEffect.Snackbar(UiText.Res(R.string.snack_shuffled)), awaitItem())
            assertTrue(v.ready().shuffled)
            v.onAction(ViewerAction.ToggleShuffle)
            assertEquals(ViewerEffect.Snackbar(UiText.Res(R.string.snack_original_order)), awaitItem())
            assertFalse(v.ready().shuffled)
            assertEquals((0 until 5).map { "f$it" }, v.ready().cards.map { it.sign.id.value })
        }
    }

    @Test fun `힌트 - 처음엔 보이고, 뒤집기와 스와이프를 해 봤으면 숨김`() = runTest {
        assertTrue(vm().ready().hintVisible)
        assertFalse(vm(data = UserData(hintFlipped = true, hintSwiped = true)).ready().hintVisible)
    }

    @Test fun `SAVE ♡ 저장 - 스낵바와 되돌리기, 상태에 저장 표시`() = runTest {
        val v = vm()
        v.effects.test {
            v.onAction(ViewerAction.ToggleSave(SignId("f1")))
            val e = awaitItem() as ViewerEffect.Snackbar
            assertEquals(UiText.Res(R.string.snack_saved), e.message)
            assertTrue(SignId("f1") in v.ready().savedIds)
            v.onAction(ViewerAction.Undo(checkNotNull(e.undo)))
            assertFalse(SignId("f1") in v.ready().savedIds)
            assertTrue(store.current.saved.isEmpty())
        }
    }

    @Test fun `VM-03 🔊 - 읽어 주고 재생 중 표시, 넘기면 멈춤`() = runTest {
        val v = vm()
        val first = v.ready().cards[0].sign
        v.onAction(ViewerAction.Speak(first))
        assertEquals(listOf(first.korean to first.id), speaker.spoken)
        assertEquals(first.id, v.ready().playingId)
        v.onAction(ViewerAction.Next)
        assertEquals(null, v.ready().playingId)
    }

    @Test fun `VM-04 녹음도 한국어 음성도 없으면 DLG-03, 녹음이 있는 카드는 재생`() = runTest {
        speaker = FakeSpeaker(recordings = setOf(SignId("f2")), status = com.ganpanchange.domain.port.TtsStatus.MISSING)
        val v = vm()
        assertEquals(setOf(SignId("f2")), v.ready().speakable)
        v.effects.test {
            v.onAction(ViewerAction.Speak(v.ready().cards[0].sign))
            assertEquals(ViewerEffect.VoiceMissing, awaitItem())
        }
        assertTrue(speaker.spoken.isEmpty())
    }

    @Test fun `SET-01 로마자를 끄면 열린 카드의 발음 칩이 바로 바뀐다`() = runTest {
        val v = vm()
        assertEquals("f0", v.ready().cards[0].pronunciation)
        SettingsService(store).setShowRomanization(false)
        assertEquals(null, v.ready().cards[0].pronunciation)
    }

    @Test fun `빈 Saved 덱이면 닫기`() = runTest {
        val v = vm(deck = DeckId.Saved)
        v.effects.test { assertEquals(ViewerEffect.Close, awaitItem()) }
    }
}
