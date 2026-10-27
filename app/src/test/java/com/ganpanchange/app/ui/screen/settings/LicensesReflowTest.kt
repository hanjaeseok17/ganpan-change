package com.ganpanchange.app.ui.screen.settings

import kotlin.test.Test
import kotlin.test.assertEquals

/** QA-09: hard-wrapped licence text reads as paragraphs on a phone. */
class LicensesReflowTest {

    @Test fun `문단 안의 줄바꿈은 이어 붙이고 빈 줄은 문단으로 남긴다`() =
        assertEquals("The goals of the OFL are to stimulate worldwide development.\n\nPERMISSION", reflow("The goals of the OFL are to stimulate\nworldwide\ndevelopment.\n\nPERMISSION"))

    @Test fun `구분선과 목록은 줄을 유지한다`() =
        assertEquals("-----\nSIL OPEN FONT LICENSE\n-----", reflow("-----\nSIL OPEN FONT LICENSE\n-----"))

    @Test fun `번호 목록은 항목마다 줄을 바꾼다`() =
        assertEquals("1) Neither the Font Software nor any of its components may be sold.\n2) Original versions", reflow("1) Neither the Font Software nor any of\nits components may be sold.\n2) Original versions"))

    @Test fun `CRLF 파일도 같다`() = assertEquals("a b", reflow("a\r\nb"))
}
