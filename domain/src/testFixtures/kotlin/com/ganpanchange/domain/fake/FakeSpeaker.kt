package com.ganpanchange.domain.fake

import com.ganpanchange.domain.model.SignId
import com.ganpanchange.domain.port.Speaker
import com.ganpanchange.domain.port.TtsStatus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** Speaker for tests: [recordings] = cards with a voice file; TTS works when [status] is READY. Records [spoken]. */
class FakeSpeaker(
    private val recordings: Set<SignId> = emptySet(),
    status: TtsStatus = TtsStatus.READY,
) : Speaker {
    val statusFlow = MutableStateFlow(status)
    override val status: StateFlow<TtsStatus> = statusFlow

    private val _playing = MutableStateFlow<SignId?>(null)
    override val playing: StateFlow<SignId?> = _playing

    val spoken = mutableListOf<Pair<String, SignId>>()
    var stops = 0
        private set

    override fun canSpeak(sign: SignId): Boolean = sign in recordings || statusFlow.value == TtsStatus.READY

    override fun speak(text: String, sign: SignId) {
        spoken += text to sign
        _playing.value = sign
    }

    override fun stop() {
        stops++
        _playing.value = null
    }

    /** Playback reached the end. */
    fun finish() { _playing.value = null }
}
