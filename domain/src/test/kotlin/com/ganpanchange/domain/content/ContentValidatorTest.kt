package com.ganpanchange.domain.content

import com.ganpanchange.domain.fake.RawContentFixtures
import com.ganpanchange.domain.fake.RawContentFixtures.sign
import com.ganpanchange.domain.fake.RawContentFixtures.style
import com.ganpanchange.domain.model.CategoryId
import com.ganpanchange.domain.model.Focus
import com.ganpanchange.domain.model.LanguageTag
import com.ganpanchange.domain.model.Loanword
import com.ganpanchange.domain.model.SignId
import com.ganpanchange.domain.model.StickerShape
import com.ganpanchange.domain.model.StyleType
import com.ganpanchange.domain.port.ContentLoad
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Content validation rules (docs/IMPLEMENTATION_DESIGN.md §7.7, TC-CNT, FR-91~94). */
class ContentValidatorTest {

    private val validator = ContentValidator()
    private val base = RawContentFixtures.valid()

    private fun load(raw: RawContent): ContentLoad.Loaded = assertIs<ContentLoad.Loaded>(validator.validate(raw))
    private fun ids(raw: RawContent) = load(raw).content.signs.map { it.id.value }
    private fun skippedOf(raw: RawContent) = load(raw).skipped

    /** Adds cards with English meaning and note, so the only defect is the one under test. */
    private fun RawContent.plus(vararg added: RawSign): RawContent {
        val en = packs.first { it.tag == "en" }
        val ids = added.mapNotNull { it.id }
        val withText = en.copy(meanings = en.meanings + ids.associateWith { "meaning" }, notes = en.notes + ids.associateWith { "note" })
        return copy(signs = signs + added, packs = packs.map { if (it.tag == "en") withText else it })
    }

    @Test fun `올바른 콘텐츠는 모두 읽힌다`() {
        val loaded = load(base)
        assertEquals(listOf("sikdang", "kape", "yakguk"), loaded.content.signs.map { it.id.value })
        assertEquals(listOf("food", "essentials"), loaded.content.categories.map { it.id.value })
        assertEquals(listOf("ko", "en"), loaded.content.languages.map { it.tag.value })
        assertTrue(loaded.skipped.isEmpty())
    }

    @Test fun `카드 필드가 도메인 모델로 옮겨진다`() {
        val content = load(base).content
        val kape = content.sign(SignId("kape"))
        assertEquals(Loanword("café", LanguageTag("fr")), kape?.loanword)
        val yakguk = content.sign(SignId("yakguk"))
        assertEquals("약꾹", yakguk?.pronunciation)
        assertEquals(StyleType.VERTICAL, yakguk?.style?.type)
        assertEquals(CategoryId("essentials"), yakguk?.category)
        assertEquals(LanguageTag("en"), content.language(LanguageTag("ko"))?.meaningFrom)
    }

    @Test fun `CNT-02 필수 필드가 없는 카드만 건너뛴다`() {
        val raw = base.plus(sign("bunsik", "").copy(korean = null))
        assertEquals(listOf("sikdang", "kape", "yakguk"), ids(raw))
        assertTrue(skippedOf(raw).single().contains("bunsik"))
    }

    @Test fun `CNT-02 빈 문자열도 없는 것으로 본다`() {
        val raw = base.plus(sign("bunsik", "  "))
        assertEquals(3, ids(raw).size)
    }

    @Test fun `CNT-02 스타일 필수 값이 없으면 건너뛴다`() {
        val raw = base.plus(sign("bunsik", "분식", style = style().copy(foreground = null)))
        assertEquals(3, ids(raw).size)
    }

    @Test fun `CNT-03 같은 id는 두 번째부터 건너뛴다`() {
        val raw = base.plus(sign("sikdang", "식당2"))
        val loaded = load(raw)
        assertEquals("식당", loaded.content.sign(SignId("sikdang"))?.korean)
        assertEquals(3, loaded.content.signs.size)
        assertTrue(loaded.skipped.single().contains("duplicate"))
    }

    @Test fun `CNT-04 정의되지 않은 카테고리의 카드는 건너뛴다`() {
        val raw = base.plus(sign("jihacheol", "지하철", category = "transport"))
        assertEquals(3, ids(raw).size)
    }

    @Test fun `CNT-05 색상은 #RRGGBB만 인정한다`() {
        listOf("#B71C1", "B71C1C", "#B71C1CFF", "#GGGGGG").forEach { bad ->
            val raw = base.plus(sign("bunsik", "분식", style = style().copy(background = bad)))
            assertEquals(3, ids(raw).size, "background $bad")
        }
        val badBorder = base.plus(sign("bunsik", "분식", style = style().copy(border = "red")))
        assertEquals(3, ids(badBorder).size)
        val lower = base.plus(sign("bunsik", "분식", style = style().copy(background = "#b71c1c")))
        assertEquals(4, ids(lower).size)
    }

    @Test fun `CNT-06 알 수 없는 스타일·모양은 건너뛴다`() {
        val neon = base.plus(sign("bunsik", "분식", style = style("neon")))
        assertEquals(3, ids(neon).size)
        val star = base.plus(sign("harin", "할인", style = style("sticker").copy(shape = "star")))
        assertEquals(3, ids(star).size)
    }

    @Test fun `스티커 모양은 기본 rect, circle도 인정한다`() {
        val raw = base.plus(sign("harin", "할인", style = style("sticker")),
            sign("geumyeon", "금연", style = style("sticker").copy(shape = "circle")))
        val content = load(raw).content
        assertEquals(StickerShape.RECT, content.sign(SignId("harin"))?.style?.shape)
        assertEquals(StickerShape.CIRCLE, content.sign(SignId("geumyeon"))?.style?.shape)
    }

    @Test fun `CNT-07 카테고리 id가 all이나 saved면 그 카테고리와 카드를 건너뛴다`() {
        listOf("all", "saved").forEach { reserved ->
            val raw = base.copy(
                categories = base.categories + RawCategory(reserved, 3),
                packs = listOf(RawContentFixtures.en.copy(categories = RawContentFixtures.en.categories + (reserved to "X")), RawContentFixtures.ko),
            ).plus(sign("x", "엑스", category = reserved))
            val loaded = load(raw)
            assertEquals(listOf("food", "essentials"), loaded.content.categories.map { it.id.value })
            assertEquals(3, loaded.content.signs.size)
        }
    }

    @Test fun `CNT-08 카테고리 order가 겹치면 뒤의 카테고리를 건너뛴다`() {
        val raw = base.copy(
            categories = base.categories + RawCategory("hot", 2),
            packs = listOf(RawContentFixtures.en.copy(categories = RawContentFixtures.en.categories + ("hot" to "Hot Places")), RawContentFixtures.ko),
        )
        assertEquals(listOf("food", "essentials"), load(raw).content.categories.map { it.id.value })
    }

    @Test fun `카테고리는 order 순서로 정렬된다`() {
        val raw = base.copy(categories = listOf(RawCategory("food", 5), RawCategory("essentials", 1)))
        assertEquals(listOf("essentials", "food"), load(raw).content.categories.map { it.id.value })
    }

    @Test fun `CNT-10 유효한 카드가 0장이면 실패`() {
        val raw = base.copy(signs = emptyList()).plus(sign("x", ""))
        assertIs<ContentLoad.Failed>(validator.validate(raw))
    }

    @Test fun `영어 팩이 없으면 실패`() {
        val raw = base.copy(packs = listOf(RawContentFixtures.ko))
        assertIs<ContentLoad.Failed>(validator.validate(raw))
    }

    @Test fun `CNT-12 영어 뜻이나 설명이 없는 카드는 건너뛴다`() {
        val noMeaning = base.copy(packs = listOf(RawContentFixtures.en.copy(meanings = RawContentFixtures.en.meanings - "kape"), RawContentFixtures.ko))
        assertEquals(listOf("sikdang", "yakguk"), ids(noMeaning))
        val noNote = base.copy(packs = listOf(RawContentFixtures.en.copy(notes = RawContentFixtures.en.notes - "kape"), RawContentFixtures.ko))
        assertEquals(listOf("sikdang", "yakguk"), ids(noNote))
    }

    @Test fun `영어 이름이 없는 카테고리는 카드와 함께 건너뛴다`() {
        val raw = base.copy(packs = listOf(RawContentFixtures.en.copy(categories = mapOf("food" to "Food & Drink")), RawContentFixtures.ko))
        val loaded = load(raw)
        assertEquals(listOf("food"), loaded.content.categories.map { it.id.value })
        assertEquals(listOf("sikdang", "kape"), loaded.content.signs.map { it.id.value })
    }

    @Test fun `CNT-13 id 형식이 틀리면 건너뛴다`() {
        listOf("Sik_dang", "sik dang", "-sikdang", "sikdang-", "sik--dang").forEach { bad ->
            assertEquals(3, ids(base.plus(sign(bad, "식당"))).size, bad)
        }
        assertEquals(4, ids(base.plus(sign("beoseu-jeongnyujang", "버스 정류장"))).size)
    }

    @Test fun `언어 팩이 없는 언어는 목록에서 뺀다`() {
        val raw = base.copy(languages = base.languages + RawLanguage("ja", "日本語", "Japanese", null))
        val loaded = load(raw)
        assertEquals(listOf("ko", "en"), loaded.content.languages.map { it.tag.value })
        assertTrue(loaded.skipped.any { "ja" in it })
    }

    @Test fun `목록에 없는 언어의 팩은 쓰지 않는다`() {
        val raw = base.copy(packs = base.packs + RawContentFixtures.ko.copy(tag = "fr"))
        assertEquals(setOf("en", "ko"), load(raw).content.packs.keys.map { it.value }.toSet())
    }

    @Test fun `사전 어순에 word가 없으면 기본 어순을 쓴다`() {
        val raw = base.copy(packs = listOf(RawContentFixtures.en, RawContentFixtures.ko.copy(glossPattern = "{name}")))
        assertEquals("{name} {word}", load(raw).content.pack(LanguageTag("ko"))?.glossPattern)
    }

    @Test fun `사진 기준점은 퍼센트 두 개, 틀리면 버리고 카드는 남긴다`() {
        val raw = base.copy(signs = base.signs.mapIndexed { i, s ->
            when (i) { 0 -> s.copy(photoFocus = "50% 35%"); 1 -> s.copy(photoFocus = "center"); else -> s }
        })
        val content = load(raw).content
        assertEquals(Focus(50f, 35f), content.sign(SignId("sikdang"))?.photoFocus)
        assertNull(content.sign(SignId("kape"))?.photoFocus)
        assertEquals(3, content.signs.size)
    }

    @Test fun `외래어 낱말이 비면 외래어 정보만 버린다`() {
        val raw = base.copy(signs = base.signs.map { if (it.id == "kape") it.copy(loanword = RawLoanword(" ", "fr")) else it })
        assertNull(load(raw).content.sign(SignId("kape"))?.loanword)
    }
}
