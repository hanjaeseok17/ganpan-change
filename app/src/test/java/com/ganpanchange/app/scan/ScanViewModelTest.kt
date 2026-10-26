package com.ganpanchange.app.scan

import com.ganpanchange.app.adapter.content.AssetContentSource
import com.ganpanchange.app.testing.FileAssetLister
import com.ganpanchange.app.testing.MainDispatcherRule
import com.ganpanchange.app.ui.nav.ScanMode
import com.ganpanchange.app.ui.screen.scan.ScanAction
import com.ganpanchange.app.ui.screen.scan.ScanUiState
import com.ganpanchange.app.ui.screen.scan.ScanViewModel
import com.ganpanchange.domain.fake.FakePhotoCatalog
import com.ganpanchange.domain.fake.FakeSpeaker
import com.ganpanchange.domain.fake.FakeUserDataStore
import com.ganpanchange.domain.model.LanguageTag
import com.ganpanchange.domain.model.SignId
import com.ganpanchange.domain.port.RecognitionResult
import com.ganpanchange.domain.port.ScanImage
import com.ganpanchange.domain.port.TextRecognizer
import com.ganpanchange.domain.port.Translator
import com.ganpanchange.domain.port.TtsStatus
import com.ganpanchange.domain.service.ContentService
import com.ganpanchange.domain.service.SavedService
import com.ganpanchange.domain.service.ScanService
import com.ganpanchange.domain.service.SettingsService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Rule
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

/** TC-VM-09: photo translate states, saving from the result, grey 🔊 with DLG-03. */
class ScanViewModelTest {

    @get:Rule val main = MainDispatcherRule()

    private object Photo : ScanImage
    private class Reads(private val lines: List<String>?) : TextRecognizer {
        override suspend fun read(image: ScanImage) = lines?.let { RecognitionResult.Lines(it) } ?: RecognitionResult.Failed
    }
    private object NoTranslator : Translator {
        override suspend fun translate(texts: List<String>, to: LanguageTag) = emptyMap<String, String>()
    }

    private val store = FakeUserDataStore()
    private val speaker = FakeSpeaker(status = TtsStatus.MISSING)

    private fun vm(lines: List<String>?, mode: ScanMode = ScanMode.Camera): ScanViewModel = runBlocking {
        val cs = ContentService(AssetContentSource(FileAssetLister(), Dispatchers.IO), FakePhotoCatalog())
        cs.load()
        ScanViewModel(mode, ScanService(Reads(lines), NoTranslator, cs), cs, SavedService(store) { 5L }, speaker, SettingsService(store))
    }

    private fun ScanViewModel.awaitDone() = runBlocking {
        withTimeout(5_000) { state.filter { it is ScanUiState.Result || it is ScanUiState.NothingFound }.first() }
    }

    @Test fun `처음 상태 - 촬영 또는 사진 고르기`() {
        assertEquals(ScanUiState.Camera, vm(null).state.value)
        assertEquals(ScanUiState.Pick(noCamera = false), vm(null, ScanMode.Pick).state.value)
    }

    @Test fun `카메라를 못 쓰면 사진 고르기와 안내`() {
        val v = vm(null)
        v.onAction(ScanAction.CameraUnavailable)
        assertEquals(ScanUiState.Pick(noCamera = true), v.state.value)
    }

    @Test fun `인식 실패면 못 찾음, 다시 찍기로 촬영`() {
        val v = vm(null)
        v.onAction(ScanAction.Photo(Photo))
        assertIs<ScanUiState.NothingFound>(v.awaitDone())
        v.onAction(ScanAction.Retake)
        assertEquals(ScanUiState.Camera, v.state.value)
    }

    @Test fun `결과 카드 저장, 소리를 못 내면 회색 버튼과 DLG-03`() {
        val v = vm(listOf("약국"))
        v.onAction(ScanAction.Photo(Photo))
        val r = assertIs<ScanUiState.Result>(v.awaitDone())
        val yakguk = r.hits.single().sign
        assertTrue(r.speakable.isEmpty())
        v.onAction(ScanAction.ToggleSave(yakguk.id))
        runBlocking { withTimeout(5_000) { store.data.filter { SignId("yakguk") in it.saved }.first() } }
        v.onAction(ScanAction.Speak(yakguk))
        assertTrue((v.state.value as ScanUiState.Result).voiceDialog)
        assertTrue(speaker.spoken.isEmpty())
        v.onAction(ScanAction.DismissVoice)
        assertEquals(false, (v.state.value as ScanUiState.Result).voiceDialog)
    }

    @Test fun `QA-06 결과 카드 발음도 로마자 설정을 따른다`() {
        val on = vm(listOf("약국")).also { it.onAction(ScanAction.Photo(Photo)) }
        assertEquals("[약꾹] · yakguk", assertIs<ScanUiState.Result>(on.awaitDone()).hits.single().pronunciation)

        runBlocking { SettingsService(store).setShowRomanization(false) }
        val off = vm(listOf("약국")).also { it.onAction(ScanAction.Photo(Photo)) }
        assertEquals("[약꾹]", assertIs<ScanUiState.Result>(off.awaitDone()).hits.single().pronunciation)
    }
}
