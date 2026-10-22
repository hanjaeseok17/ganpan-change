package com.ganpanchange.app.ui.screen.settings

import app.cash.turbine.test
import com.ganpanchange.app.testing.MainDispatcherRule
import com.ganpanchange.domain.fake.FakeSpeaker
import com.ganpanchange.domain.fake.FakeUserDataStore
import com.ganpanchange.domain.model.SignId
import com.ganpanchange.domain.model.UserData
import com.ganpanchange.domain.port.TtsStatus
import com.ganpanchange.domain.service.SettingsService
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** TC-VM-11: settings state follows storage and the voice; reset clears progress and says so. */
class SettingsViewModelTest {

    @get:Rule val main = MainDispatcherRule()

    private val store = FakeUserDataStore(UserData(saved = mapOf(SignId("a") to 1L)))
    private val speaker = FakeSpeaker(status = TtsStatus.CHECKING)
    private val vm = SettingsViewModel(SettingsService(store), speaker)

    @Test fun `로마자 스위치와 음성 상태`() = runTest {
        vm.state.test {
            assertEquals(SettingsUiState(true, TtsStatus.CHECKING), awaitItem())
            vm.onAction(SettingsAction.SetRomanization(false))
            assertFalse(awaitItem().showRomanization)
            speaker.statusFlow.value = TtsStatus.MISSING
            assertEquals(TtsStatus.MISSING, awaitItem().voice)
        }
    }

    @Test fun `SET-02 초기화 확인 - 저장이 지워지고 스낵바`() = runTest {
        vm.effects.test {
            vm.onAction(SettingsAction.ConfirmReset)
            assertEquals(SettingsEffect.ProgressReset, awaitItem())
        }
        assertTrue(store.current.saved.isEmpty())
        assertTrue(vm.state.first().showRomanization)
    }
}
