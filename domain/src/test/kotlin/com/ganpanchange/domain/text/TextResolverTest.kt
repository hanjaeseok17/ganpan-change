package com.ganpanchange.domain.text

import com.ganpanchange.domain.content.ContentValidator
import com.ganpanchange.domain.content.RawLanguage
import com.ganpanchange.domain.fake.RawContentFixtures
import com.ganpanchange.domain.model.CategoryId
import com.ganpanchange.domain.model.LanguageTag
import com.ganpanchange.domain.model.SignId
import com.ganpanchange.domain.port.ContentLoad
import kotlin.test.Test
import kotlin.test.assertEquals

/** Which language card text is shown in (NFR-31, docs/IMPLEMENTATION_DESIGN.md §8.4, TC-TXT). */
class TextResolverTest {

    private val es = RawContentFixtures.en.copy(
        tag = "es",
        categories = mapOf("food" to "Comer y beber", "essentials" to "Básicos del viaje"),
        meanings = mapOf("sikdang" to "Restaurante", "kape" to "Cafetería", "yakguk" to "Farmacia"),
        notes = mapOf("sikdang" to "Sitio donde comer.", "kape" to "Cafetería.", "yakguk" to "Busca el 약."),
    )
    private val ja = RawContentFixtures.en.copy(
        tag = "ja",
        categories = mapOf("food" to "グルメ", "essentials" to "旅のお役立ち"),
        meanings = mapOf("sikdang" to "食堂", "kape" to "カフェ", "yakguk" to "薬局"),
        notes = mapOf("sikdang" to "食事ができるお店。", "yakguk" to "薬局です。"),   // kape note missing
    )
    private val raw = RawContentFixtures.valid().let {
        it.copy(
            languages = it.languages + RawLanguage("es", "Español", "Spanish", null) + RawLanguage("ja", "日本語", "Japanese", null),
            packs = it.packs + es + ja,
        )
    }
    private val resolver = TextResolver((ContentValidator().validate(raw) as ContentLoad.Loaded).content)

    private val sikdang = SignId("sikdang")
    private val kape = SignId("kape")
    private val ko = LanguageTag("ko")

    @Test fun `TXT-01 스페인어 UI는 뜻과 설명 모두 스페인어`() {
        assertEquals("Restaurante", resolver.meaning(sikdang, LanguageTag("es")))
        assertEquals("Sitio donde comer.", resolver.note(sikdang, LanguageTag("es")))
    }

    @Test fun `TXT-02 한국어 UI는 뜻은 영어, 설명은 한국어`() {
        assertEquals("Restaurant", resolver.meaning(sikdang, ko))
        assertEquals("밥 먹는 곳.", resolver.note(sikdang, ko))
    }

    @Test fun `TXT-03 그 언어에 설명이 없으면 영어로`() {
        assertEquals("Coffee shop.", resolver.note(kape, LanguageTag("ja")))
        assertEquals("カフェ", resolver.meaning(kape, LanguageTag("ja")))
    }

    @Test fun `TXT-04 카테고리 이름 한국어`() {
        assertEquals("음식점", resolver.categoryTitle(CategoryId("food"), ko))
    }

    @Test fun `TXT-05 카테고리 이름 일본어`() {
        assertEquals("グルメ", resolver.categoryTitle(CategoryId("food"), LanguageTag("ja")))
    }

    @Test fun `지원하지 않는 언어는 영어로`() {
        val fr = LanguageTag("fr")
        assertEquals("Restaurant", resolver.meaning(sikdang, fr))
        assertEquals("A place to eat.", resolver.note(sikdang, fr))
        assertEquals("Food & Drink", resolver.categoryTitle(CategoryId("food"), fr))
    }

    @Test fun `없는 카드·카테고리는 빈 문자열`() {
        assertEquals("", resolver.meaning(SignId("nope"), ko))
        assertEquals("", resolver.categoryTitle(CategoryId("nope"), ko))
    }
}
