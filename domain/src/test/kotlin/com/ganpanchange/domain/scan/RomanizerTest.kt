package com.ganpanchange.domain.scan

import kotlin.test.Test
import kotlin.test.assertEquals

/** TC-ROM: prototype3 values, including the known gaps kept on purpose (design §9.3). */
class RomanizerTest {

    private fun r(s: String) = Romanizer.romanize(s)

    @Test fun `prototype3 실행값과 같다`() {
        mapOf(
            "약국" to "yakguk", "음악" to "eumak", "설날" to "seollal", "종로" to "jongno", "식당" to "sikdang",
            "편의점" to "pyeonuijeom", "광장시장" to "gwangjangsijang", "갈아타는 곳" to "garataneun got", "학교" to "hakgyo",
            "한국" to "hanguk", "서울역" to "seouryeok", "버스 정류장" to "beoseu jeongnyujang", "영업중" to "yeongeopjung",
            "흡연구역" to "heubyeonguyeok", "경복궁" to "gyeongbokgung", "홍대입구" to "hongdaeipgu", "종로3가" to "jongno3ga", "좋아" to "joa",
        ).forEach { (k, v) -> assertEquals(v, r(k), k) }
    }

    @Test fun `알려진 한계는 그대로 고정`() {
        assertEquals("sinra", r("신라"))
        assertEquals("gukmul", r("국물"))
        assertEquals("baekma", r("백마"))
        assertEquals("gati", r("같이"))
        assertEquals("dokripmun", r("독립문"))
    }

    @Test fun `상용 한글은 2350자`() {
        assertEquals(2350, CommonHangul.syllables.size)
        assertEquals(true, CommonHangul.isCommon("안녕하세요"))
        assertEquals(false, CommonHangul.isCommon("뷁"))
    }
}
