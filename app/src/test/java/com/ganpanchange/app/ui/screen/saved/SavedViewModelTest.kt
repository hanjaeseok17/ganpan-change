package com.ganpanchange.app.ui.screen.saved

import app.cash.turbine.test
import com.ganpanchange.app.R
import com.ganpanchange.app.testing.MainDispatcherRule
import com.ganpanchange.app.ui.UiText
import com.ganpanchange.domain.fake.FakeContentSource
import com.ganpanchange.domain.fake.FakePhotoCatalog
import com.ganpanchange.domain.fake.FakeUserDataStore
import com.ganpanchange.domain.fake.testContent
import com.ganpanchange.domain.model.SignId
import com.ganpanchange.domain.model.UserData
import com.ganpanchange.domain.service.ContentService
import com.ganpanchange.domain.service.SavedService
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import kotlin.test.Test
import kotlin.test.assertEquals

/** TC-VM-08: Saved tab list, empty state, ♥ removes with Undo. */
class SavedViewModelTest {

    @get:Rule val main = MainDispatcherRule()

    private val content = testContent { category("food") { repeat(3) { sign("f$it", photo = it == 0) } } }
    private val store = FakeUserDataStore()

    private suspend fun vm(data: UserData): SavedViewModel {
        store.update { data }
        val contentService = ContentService(FakeContentSource.of(content), FakePhotoCatalog(content.photos))
        contentService.load()
        return SavedViewModel(SavedService(store) { 99L }, contentService)
    }

    @Test fun `저장한 카드가 없으면 빈 상태`() = runTest {
        assertEquals(SavedUiState.Empty, vm(UserData()).state.first { it != SavedUiState.Loading })
    }

    @Test fun `최신순, 데이터에 없는 id는 빼고, 뜻과 사진`() = runTest {
        val v = vm(UserData(saved = mapOf(SignId("f0") to 1L, SignId("f2") to 3L, SignId("gone") to 5L)))
        val list = v.state.filterIsInstance<SavedUiState.List>().first()
        assertEquals(listOf("f2", "f0"), list.tiles.map { it.sign.id.value })
        assertEquals("meaning of f2", list.tiles[0].meaning)
        assertEquals("photos/ai/f0.jpg", list.tiles[1].photo?.assetPath)
    }

    @Test fun `♥로 빼면 스낵바, 되돌리면 같은 자리로`() = runTest {
        val v = vm(UserData(saved = mapOf(SignId("f0") to 1L, SignId("f1") to 2L)))
        v.state.filterIsInstance<SavedUiState.List>().first()
        v.effects.test {
            v.onAction(SavedAction.Unsave(SignId("f0")))
            val e = awaitItem() as SavedEffect.Snackbar
            assertEquals(UiText.Res(R.string.snack_removed), e.message)
            assertEquals(listOf("f1"), (v.state.value as SavedUiState.List).tiles.map { it.sign.id.value })
            v.onAction(SavedAction.Undo(checkNotNull(e.undo)))
            assertEquals(mapOf(SignId("f0") to 1L, SignId("f1") to 2L), store.current.saved)
        }
    }
}
