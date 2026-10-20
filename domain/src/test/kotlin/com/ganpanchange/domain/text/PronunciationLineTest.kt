package com.ganpanchange.domain.text

import com.ganpanchange.domain.fake.TestContent
import com.ganpanchange.domain.model.SignId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** Pronunciation chip on the card back (FR-60, PRD §4.8.2, TC-PRON). */
class PronunciationLineTest {

    private val content = TestContent.valid()
    private val sikdang = content.sign(SignId("sikdang"))!!   // 식땅 / sikdang
    private val kape = content.sign(SignId("kape"))!!         // no pronunciation / kape

    @Test fun `PRON-01 발음 있음, 로마자 켬`() {
        assertEquals("[식땅] · sikdang", PronunciationLine.of(sikdang, showRomanization = true))
    }

    @Test fun `PRON-02 발음 없음, 로마자 켬`() {
        assertEquals("kape", PronunciationLine.of(kape, showRomanization = true))
    }

    @Test fun `PRON-03 발음 있음, 로마자 끔`() {
        assertEquals("[식땅]", PronunciationLine.of(sikdang, showRomanization = false))
    }

    @Test fun `PRON-04 발음 없음, 로마자 끔이면 칩을 숨긴다`() {
        assertNull(PronunciationLine.of(kape, showRomanization = false))
    }
}
