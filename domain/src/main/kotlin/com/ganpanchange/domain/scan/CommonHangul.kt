package com.ganpanchange.domain.scan

import java.nio.charset.Charset

/**
 * The 2,350 everyday Hangul syllables of KS X 1001 (the EUC-KR Hangul block, rows 0xB0–0xC8).
 * OCR noise is full of rare syllables (뷁), so words outside this set are not offered (prototype3 commonSyl()).
 * Built from the EUC-KR decoder like prototype3, so there is no hand-made table to get wrong.
 */
object CommonHangul {
    val syllables: Set<Char> by lazy {
        val euckr = Charset.forName("EUC-KR")
        buildSet {
            for (a in 0xB0..0xC8) for (b in 0xA1..0xFE) {
                val s = String(byteArrayOf(a.toByte(), b.toByte()), euckr)
                if (s.length == 1) add(s[0])
            }
        }
    }

    fun isCommon(text: String): Boolean = text.all { it in syllables }
}
