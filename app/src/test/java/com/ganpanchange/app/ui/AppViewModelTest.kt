package com.ganpanchange.app.ui

import com.ganpanchange.app.testing.MainDispatcherRule
import com.ganpanchange.domain.fake.FakeContentSource
import com.ganpanchange.domain.fake.FakePhotoCatalog
import com.ganpanchange.domain.fake.FakeUserDataStore
import com.ganpanchange.domain.fake.TestContent
import com.ganpanchange.domain.port.ContentLoad
import com.ganpanchange.domain.service.ContentService
import org.junit.Rule
import kotlin.test.Test
import kotlin.test.assertEquals

/** Start-up state: loading → ready, or the data error screen with Try again (SCR-90, design §3.3). */
class AppViewModelTest {

    @get:Rule val main = MainDispatcherRule()

    @Test fun `콘텐츠를 읽으면 준비 상태와 카드 수`() {
        val vm = AppViewModel(ContentService(FakeContentSource(), FakePhotoCatalog()), FakeUserDataStore())
        assertEquals(AppUiState.Ready(firstLaunch = true), vm.state.value)
    }

    @Test fun `온보딩을 마쳤으면 첫 실행 아님`() {
        val vm = AppViewModel(ContentService(FakeContentSource(), FakePhotoCatalog()), FakeUserDataStore(com.ganpanchange.domain.model.UserData(onboardingDone = true)))
        assertEquals(AppUiState.Ready(firstLaunch = false), vm.state.value)
    }

    @Test fun `읽기 실패면 오류 화면 상태`() {
        val vm = AppViewModel(ContentService(FakeContentSource.failing(), FakePhotoCatalog()), FakeUserDataStore())
        assertEquals(AppUiState.Error, vm.state.value)
    }

    @Test fun `다시 시도로 다시 읽는다`() {
        val source = FakeContentSource.failing()
        val vm = AppViewModel(ContentService(source, FakePhotoCatalog()), FakeUserDataStore())

        source.result = ContentLoad.Loaded(TestContent.valid(), emptyList())
        vm.onAction(AppAction.Retry)

        assertEquals(AppUiState.Ready(firstLaunch = true), vm.state.value)
        assertEquals(2, source.loads)
    }
}
