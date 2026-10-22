package com.ganpanchange.domain.port

import com.ganpanchange.domain.model.SignId
import kotlinx.coroutines.flow.StateFlow

/** State of the device's Korean text-to-speech voice (Settings "Korean voice", FR-30~32). */
enum class TtsStatus { CHECKING, READY, MISSING }

/**
 * Says a Korean word (design §4.2). A bundled recording of the card wins; otherwise the device's Korean
 * TTS reads the text. Main-safe.
 */
interface Speaker {
    val status: StateFlow<TtsStatus>

    /** The card being played right now, or null. */
    val playing: StateFlow<SignId?>

    /** True when the card has a recording or the Korean TTS voice is ready. */
    fun canSpeak(sign: SignId): Boolean

    /** Plays the card from the start, stopping anything else first. */
    fun speak(text: String, sign: SignId)

    fun stop()
}
