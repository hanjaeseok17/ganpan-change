package com.ganpanchange.app.scan

import com.ganpanchange.app.adapter.content.AssetContentSource
import com.ganpanchange.app.testing.FileAssetLister
import com.ganpanchange.domain.model.Content
import com.ganpanchange.domain.model.LanguageTag
import com.ganpanchange.domain.port.ContentLoad
import com.ganpanchange.domain.scan.ScanMatch
import com.ganpanchange.domain.scan.SignMatcher
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.BeforeClass
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

/** TC-SCAN-01~24 on the real 60 cards: the same results as prototype3 (design §9.3). */
class SignMatcherTest {

    companion object {
        private lateinit var content: Content

        @BeforeClass @JvmStatic fun load() = runTest {
            content = assertIs<ContentLoad.Loaded>(AssetContentSource(FileAssetLister(), StandardTestDispatcher(testScheduler)).load()).content
        }
    }

    private fun scan(vararg lines: String, lang: String = "en"): ScanMatch = SignMatcher(content).match(lines.toList(), LanguageTag(lang))
    private val ScanMatch.hitIds get() = hits.map { it.id.value }
    private val ScanMatch.maybeIds get() = maybe.map { it.id.value }
    private val ScanMatch.glossedPairs get() = glossed.map { it.text to it.translation }

    @Test fun `SCAN-01 약국`() = assertEquals(listOf("yakguk"), scan("약국").hitIds)
    @Test fun `SCAN-02 붙여 쓴 버스정류장`() = assertEquals(listOf("beoseu-jeongnyujang"), scan("버스정류장").hitIds)
    @Test fun `SCAN-03 기호 섞인 편의점`() = assertEquals(listOf("pyeonuijeom"), scan("★편의점★ 24시").hitIds)
    @Test fun `SCAN-04 긴 쪽만`() = assertEquals(listOf("selpeu-sajingwan"), scan("셀프 사진관").hitIds)

    @Test fun `SCAN-05 한 글자 틀리면 제안`() {
        val m = scan("갈아타는 곧")
        assertEquals(emptyList(), m.hitIds)
        assertEquals(listOf("garataneun-got"), m.maybeIds)
    }

    // Since 타는 곳 became a card, a misread 갈아타는 곳 hits 타는 곳 and still suggests 갈아타는 곳.
    @Test fun `SCAN-05b 칼아타는 곳 - 타는 곳 + 갈아타는 곳 제안`() {
        val m = scan("칼아타는 곳")
        assertEquals(listOf("taneun-got"), m.hitIds)
        assertEquals(listOf("garataneun-got"), m.maybeIds)
    }

    @Test fun `SCAN-06 화장실 - 화장품 제안 없음`() {
        val m = scan("화장실")
        assertEquals(listOf("hwajangsil"), m.hitIds)
        assertEquals(emptyList(), m.maybeIds)
    }

    @Test fun `SCAN-07 광양시장은 광장시장이 아니라 사전 풀이`() {
        val m = scan("광양시장")
        assertEquals(emptyList(), m.hitIds + m.maybeIds)
        assertEquals(listOf("광양시장" to "Gwangyang Market"), m.glossedPairs)
    }

    @Test fun `SCAN-08 광장시장`() = assertEquals(listOf("gwangjangsijang"), scan("광장시장").hitIds)
    @Test fun `SCAN-09 띄어 읽힌 이름을 붙인다`() = assertEquals(listOf("광양 시장" to "Gwangyang Market"), scan("광양 시장").glossedPairs)
    @Test fun `SCAN-10 서울역`() = assertEquals(listOf("서울역" to "Seoul Station"), scan("서울역").glossedPairs)
    @Test fun `SCAN-11 이름 없는 한 글자는 풀지 않음`() = assertTrue(scan("역").glossed.isEmpty())

    @Test fun `SCAN-12 이름 5음절이면 풀지 않고 그 밖 낱말`() {
        val m = scan("가나다라마시장")
        assertTrue(m.glossed.isEmpty())
        assertEquals(listOf("가나다라마시장"), m.words)
    }

    @Test fun `SCAN-13 드문 글자 낱말은 빼고`() = assertEquals(listOf("안녕하세요"), scan("뷁쀍", "안녕하세요").words)
    @Test fun `SCAN-14 그 밖 낱말은 최대 3`() = assertEquals(listOf("가나", "나라", "다리"), scan("가나 나라 다리 라면 마을버스").words)

    @Test fun `SCAN-15 카드가 있으면 그 밖 낱말 숨김`() {
        val m = scan("약국 안녕하세요")
        assertEquals(listOf("yakguk"), m.hitIds)
        assertTrue(m.words.isEmpty())
    }

    @Test fun `SCAN-16 스페인어 어순`() = assertEquals(listOf("광양 시장" to "Mercado Gwangyang"), scan("광양 시장", lang = "es").glossedPairs)
    @Test fun `SCAN-17 일본어`() = assertEquals(listOf("광양시장" to "Gwangyang 市場"), scan("광양시장", lang = "ja").glossedPairs)

    @Test fun `SCAN-18 여러 줄 - 카드와 사전 풀이 최대 4`() {
        val m = scan("서울역 남산공원 명동시장 인사동 미술관 종로약국")
        assertEquals(setOf("myeongdong", "insadong", "namsangongwon", "yakguk", "misulgwan"), m.hitIds.toSet())
        assertEquals(listOf("서울역", "명동시장", "인사동 미술관", "종로약국"), m.glossed.map { it.text })
    }

    @Test fun `SCAN-19 한글이 없으면 아무것도 없음`() = assertTrue(scan("abc 123").isEmpty)
    @Test fun `SCAN-20 데이터 순서`() = assertEquals(listOf("hwajangsil", "yakguk"), scan("약국 화장실").hitIds)
    @Test fun `SCAN-21 이름에 드문 글자면 풀지 않음`() = assertTrue(scan("뷁시장").glossed.isEmpty())
    @Test fun `SCAN-22 물품보간함 제안`() = assertEquals(listOf("mulpumbogwanham"), scan("물품보간함").maybeIds)

    @Test fun `SCAN-23 3음절은 제안하지 않음`() {
        val m = scan("편의잠")
        assertTrue(m.maybe.isEmpty())
        assertEquals(listOf("편의잠"), m.words)
    }

    // A shop name ending in a storefront card word: the name is read (romanized), only the card word is translated.
    @Test fun `SCAN-25 명륜진사갈비 - 갈비 카드와 이름 풀이`() {
        val m = scan("명륜진사갈비")
        assertEquals(listOf("galbi"), m.hitIds)
        assertEquals(listOf("명륜진사갈비" to "Myeongnyunjinsa Marinated ribs"), m.glossedPairs)
    }

    @Test fun `SCAN-26 띄어 읽힌 명륜진사 갈비도 붙여서 풀이`() =
        assertEquals(listOf("명륜진사 갈비" to "Myeongnyunjinsa Marinated ribs"), scan("명륜진사 갈비").glossedPairs)

    // OCR splits one sign: "명륜 진사갈비" on one line or "명륜" / "진사갈비" on two lines.
    @Test fun `SCAN-26b 이름 일부가 떨어져 읽혀도 합쳐서 풀이`() {
        assertEquals(listOf("명륜 진사갈비" to "Myeongnyunjinsa Marinated ribs"), scan("명륜 진사갈비").glossedPairs)
        assertEquals(listOf("명륜 진사갈비" to "Myeongnyunjinsa Marinated ribs"), scan("명륜", "진사갈비").glossedPairs)
    }

    @Test fun `SCAN-27 스페인어는 뜻이 앞`() =
        assertEquals(listOf("명륜진사갈비" to "Costillas marinadas Myeongnyunjinsa"), scan("명륜진사갈비", lang = "es").glossedPairs)

    @Test fun `SCAN-28 안내 스티커 단어는 이름 풀이하지 않음`() {
        val m = scan("미세먼지 주의")
        assertEquals(listOf("juui"), m.hitIds)
        assertTrue(m.glossed.isEmpty())
    }

    // Brands whose name does not say what they are: the card tells (FR-120). Real assets, so this checks the data too.
    @Test fun `SCAN-29 GS25는 편의점`() {
        val m = scan("GS25")
        assertEquals(listOf("pyeonuijeom"), m.hitIds)
        assertEquals(listOf("GS25" to "Convenience store"), m.glossedPairs)
        assertEquals("편의점 · pyeonuijeom", m.glossed.single().romanization)
    }

    @Test fun `SCAN-30 CU는 낱말로만 - CUP은 아님`() {
        assertEquals(listOf("pyeonuijeom"), scan("CU").hitIds)
        assertTrue(scan("CUP CAKE").isEmpty)
    }

    @Test fun `SCAN-31 BBQ는 치킨, 일본어로 풀이`() =
        assertEquals(listOf("BBQ" to "フライドチキン"), scan("BBQ", lang = "ja").glossedPairs)

    @Test fun `SCAN-32 이마트24는 편의점, 마트 카드는 안 나옴`() = assertEquals(listOf("pyeonuijeom"), scan("이마트24").hitIds)

    @Test fun `SCAN-33 교촌치킨은 브랜드 풀이 한 줄만`() =
        assertEquals(listOf("KYOCHON" to "Fried chicken"), scan("교촌치킨").glossedPairs)

    @Test fun `SCAN-34 영어로 쓴 카드 ATM KTX`() {
        assertEquals(listOf("eitiem"), scan("ATM").hitIds)
        assertEquals(setOf("keitiekseu", "seunggangjang"), scan("KTX 승강장").hitIds.toSet())
    }

    @Test fun `SCAN-24 한복 대여점`() = assertEquals(listOf("hanbok-daeyeojeom"), scan("한복 대여점").hitIds)
}
