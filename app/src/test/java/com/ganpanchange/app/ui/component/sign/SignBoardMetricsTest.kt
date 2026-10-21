package com.ganpanchange.app.ui.component.sign

import com.ganpanchange.domain.model.StickerShape
import com.ganpanchange.domain.model.StyleType
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** Drawn sign sizes follow prototype3's CSS container rules (PRD §4.5). Sizes are in dp. */
class SignBoardMetricsTest {

    private fun m(type: StyleType, w: Float, h: Float, text: String, shape: StickerShape = StickerShape.RECT) =
        SignBoardMetrics.of(type, shape, w, h, text)

    private fun near(expected: Float, actual: Float, what: String) =
        assertEquals(expected, actual, 0.05f, what)

    @Test fun `가로 간판은 2·6대1, 폭 88퍼센트 (높이 여유가 있을 때)`() {
        val s = m(StyleType.STOREFRONT, 300f, 400f, "식당")
        near(264f, s.width, "width = 88% of 300")
        near(264f / 2.6f, s.height, "height = width / 2.6")
    }

    @Test fun `가로 간판은 낮은 칸에서 높이 기준 (206퍼센트)`() {
        val s = m(StyleType.STOREFRONT, 300f, 100f, "식당")
        near(206f, s.width, "width = 206% of height 100")
    }

    @Test fun `가로 간판 글자 = min(높이 55퍼센트, 폭 78퍼센트 나누기 글자수 나누기 1·12)`() {
        val short = m(StyleType.STOREFRONT, 300f, 400f, "식당")
        near(minOf(0.55f * short.height, 0.78f * short.width / 2 / 1.12f), short.fontSize, "2 letters")
        val long = m(StyleType.STOREFRONT, 300f, 400f, "관광안내소입니다")
        near(0.78f * long.width / 8 / 1.12f, long.fontSize, "8 letters shrink by width")
    }

    @Test fun `가로 간판 보조 문구는 간판 폭 140 이하면 숨긴다`() {
        assertTrue(m(StyleType.STOREFRONT, 300f, 400f, "식당").showSubText)
        assertFalse(m(StyleType.STOREFRONT, 150f, 400f, "식당").showSubText)   // 132 wide
    }

    @Test fun `세로 간판은 1대3·2, 높이 85퍼센트`() {
        val s = m(StyleType.VERTICAL, 300f, 400f, "약국")
        near(340f, s.height, "height = 85% of 400")
        near(340f / 3.2f, s.width, "width = height / 3.2")
        near(minOf(0.60f * s.width, 0.78f * s.height / 2 / 1.25f), s.fontSize, "per-letter size")
    }

    @Test fun `세로 간판은 좁은 칸에서 폭 기준 (280퍼센트)`() {
        val s = m(StyleType.VERTICAL, 100f, 400f, "약국")
        near(280f, s.height, "height = 280% of width 100")
    }

    @Test fun `안내 표지판은 2대1, 띄어쓰기에서 두 줄`() {
        val s = m(StyleType.PUBLIC, 300f, 400f, "버스 정류장")
        near(264f, s.width, "width = 88%")
        near(132f, s.height, "2:1")
        assertEquals(listOf("버스", "정류장"), s.lines)
        near(minOf(0.68f * s.height / (2 + 0.7f), 0.56f * s.width / 3 / 1.08f), s.fontSize, "2 lines, 3 letters")
        near(0.5f * s.height, s.pictogramSize, "pictogram = 50% of sign height")
    }

    @Test fun `스티커 사각형 2대1, 원형은 짧은 변의 70퍼센트`() {
        val rect = m(StyleType.STICKER, 300f, 400f, "할인")
        near(240f, rect.width, "80% of 300")
        near(120f, rect.height, "2:1")
        val circle = m(StyleType.STICKER, 300f, 400f, "영업중", StickerShape.CIRCLE)
        near(210f, circle.width, "70% of the short side 300")
        near(210f, circle.height, "circle")
    }

    @Test fun `가로 간판은 한 줄, 스티커는 띄어쓰기에서 나눈다`() {
        assertEquals(listOf("무료 와이파이"), m(StyleType.STOREFRONT, 300f, 400f, "무료 와이파이").lines)
        assertEquals(listOf("무료", "와이파이"), m(StyleType.STICKER, 300f, 400f, "무료 와이파이").lines)
    }

    @Test fun `0 크기 칸에서도 죽지 않는다`() {
        val s = m(StyleType.STOREFRONT, 0f, 0f, "식당")
        assertEquals(0f, s.width)
        assertEquals(0f, s.fontSize)
    }
}
