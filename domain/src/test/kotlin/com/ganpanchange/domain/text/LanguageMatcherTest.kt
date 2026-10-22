package com.ganpanchange.domain.text

import com.ganpanchange.domain.model.LanguageTag
import kotlin.test.Test
import kotlin.test.assertEquals

/** TC-SET-07: device language → app language. */
class LanguageMatcherTest {

    private val supported = listOf("ko", "en", "es", "ja", "zh-CN").map(::LanguageTag)
    private val ko = LanguageTag("ko")
    private fun match(vararg tags: String) = LanguageMatcher.match(tags.toList(), supported, ko).value

    @Test fun `지역이 달라도 언어로 맞춘다`() {
        assertEquals("ja", match("ja-JP"))
        assertEquals("es", match("es-MX"))
        assertEquals("en", match("en-GB"))
    }

    @Test fun `중국어는 모두 간체 zh-CN`() {
        assertEquals("zh-CN", match("zh-TW"))
        assertEquals("zh-CN", match("zh-Hant-HK"))
    }

    @Test fun `앞쪽 언어부터 보고, 없으면 기본값`() {
        assertEquals("es", match("fr-FR", "es-ES", "en-US"))
        assertEquals("ko", match("fr-FR", "de-DE"))
        assertEquals("ko", match())
    }
}
