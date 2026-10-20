package com.ganpanchange.domain.model

import kotlin.test.Test
import kotlin.test.assertEquals

class LanguageTagTest {
    @Test fun `영어가 대체 언어다`() {
        assertEquals("en", LanguageTag.ENGLISH.value)
    }
}
