package com.ganpanchange.domain.text

import com.ganpanchange.domain.model.Sign

/** Text of the pronunciation chip on the card back (FR-60, PRD §4.8.2). */
object PronunciationLine {
    /** "[식땅] · sikdang", "bunsik", "[식땅]" (romanization off), or null when there is nothing to show. */
    fun of(sign: Sign, showRomanization: Boolean): String? {
        val pronunciation = sign.pronunciation?.let { "[$it]" }
        val romanization = sign.romanization.takeIf { showRomanization }
        return listOfNotNull(pronunciation, romanization).joinToString(" · ").ifEmpty { null }
    }
}
