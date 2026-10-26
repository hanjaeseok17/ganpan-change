package com.ganpanchange.app.ui.screen.scan

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ganpanchange.app.ui.nav.ScanMode
import com.ganpanchange.domain.model.Content
import com.ganpanchange.domain.model.LanguageTag
import com.ganpanchange.domain.model.Photo
import com.ganpanchange.domain.model.Sign
import com.ganpanchange.domain.model.SignId
import com.ganpanchange.domain.port.ScanImage
import com.ganpanchange.domain.port.Speaker
import com.ganpanchange.domain.service.ContentService
import com.ganpanchange.domain.service.ContentState
import com.ganpanchange.domain.service.OtherText
import com.ganpanchange.domain.service.SavedService
import com.ganpanchange.domain.service.ScanReport
import com.ganpanchange.domain.service.ScanService
import com.ganpanchange.domain.service.SettingsService
import com.ganpanchange.domain.text.PronunciationLine
import com.ganpanchange.domain.text.TextResolver
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * SCR-50 photo translate (PRD §4.16, TC-VM-09): camera or picker → reading → result / nothing found.
 * The photo stays in memory only and is dropped with this ViewModel (FR-119).
 */
class ScanViewModel(
    mode: ScanMode,
    private val scan: ScanService,
    private val content: ContentService,
    private val saved: SavedService,
    private val speaker: Speaker,
    private val settings: SettingsService,
) : ViewModel() {

    private val _state = MutableStateFlow<ScanUiState>(if (mode == ScanMode.Pick) ScanUiState.Pick(noCamera = false) else ScanUiState.Camera)
    val state: StateFlow<ScanUiState> = _state.asStateFlow()
    private var language = LanguageTag.ENGLISH
    private var showRomanization = true

    init {
        // FR-60: result cards follow the romanization setting like the card back (QA-06).
        viewModelScope.launch { settings.showRomanization.collect { showRomanization = it } }
        viewModelScope.launch { saved.savedIds.collect { ids -> _state.update { if (it is ScanUiState.Result) it.copy(savedIds = ids.toSet()) else it } } }
        viewModelScope.launch { speaker.playing.collect { p -> _state.update { if (it is ScanUiState.Result) it.copy(playingId = p) else it } } }
    }

    fun setLanguage(tag: LanguageTag) { language = tag }

    fun onAction(action: ScanAction) {
        when (action) {
            is ScanAction.Photo -> read(action.image)
            ScanAction.Retake -> _state.value = ScanUiState.Camera
            ScanAction.Another -> _state.value = ScanUiState.Pick(noCamera = false)
            ScanAction.CameraUnavailable -> _state.value = ScanUiState.Pick(noCamera = true)
            is ScanAction.ToggleSave -> viewModelScope.launch { saved.toggle(action.id) }
            is ScanAction.Speak ->
                if (speaker.canSpeak(action.sign.id)) speaker.speak(action.sign.korean, action.sign.id)
                else _state.update { if (it is ScanUiState.Result) it.copy(voiceDialog = true) else it }   // DLG-03
            ScanAction.DismissVoice -> _state.update { if (it is ScanUiState.Result) it.copy(voiceDialog = false) else it }
        }
    }

    private fun read(image: ScanImage) {
        _state.value = ScanUiState.Reading(image)
        viewModelScope.launch {
            val c = content.state.filterIsInstance<ContentState.Ready>().first().content
            _state.value = when (val r = scan.translate(image, language)) {
                ScanReport.NothingFound -> ScanUiState.NothingFound(image)
                is ScanReport.Found -> ScanUiState.Result(
                    image = image,
                    hits = r.hits.map { card(c, it) },
                    maybe = r.maybe.map { card(c, it) },
                    others = r.others,
                    savedIds = saved.savedIds.first().toSet(),
                    speakable = (r.hits + r.maybe).map { it.id }.filter(speaker::canSpeak).toSet(),
                )
            }
        }
    }

    private fun card(c: Content, s: Sign): ScanCard {
        val text = TextResolver(c)
        return ScanCard(s, c.photosOf(s.id).firstOrNull(), PronunciationLine.of(s, showRomanization), text.meaning(s.id, language), text.note(s.id, language))
    }

    override fun onCleared() = speaker.stop()
}

data class ScanCard(val sign: Sign, val photo: Photo?, val pronunciation: String?, val meaning: String, val note: String)

sealed interface ScanUiState {
    data object Camera : ScanUiState
    /** [noCamera] = the camera was refused or is missing: say so above the picker (TC-SCAN-29). */
    data class Pick(val noCamera: Boolean) : ScanUiState
    data class Reading(val image: ScanImage) : ScanUiState
    data class NothingFound(val image: ScanImage) : ScanUiState
    data class Result(
        val image: ScanImage,
        val hits: List<ScanCard>,
        val maybe: List<ScanCard>,
        val others: List<OtherText>,
        val savedIds: Set<SignId> = emptySet(),
        val playingId: SignId? = null,
        /** Cards with a recording or a Korean voice; the rest show a grey 🔊. */
        val speakable: Set<SignId> = emptySet(),
        /** DLG-03 is open. */
        val voiceDialog: Boolean = false,
    ) : ScanUiState {
        /** FR-116: say that untranslated lines show only their pronunciation. */
        val showNoTranslationNote: Boolean get() = others.any { it.translation == null }
    }
}

sealed interface ScanAction {
    data class Photo(val image: ScanImage) : ScanAction
    data object Retake : ScanAction
    data object Another : ScanAction
    data object CameraUnavailable : ScanAction
    data class ToggleSave(val id: SignId) : ScanAction
    data class Speak(val sign: Sign) : ScanAction
    data object DismissVoice : ScanAction
}
