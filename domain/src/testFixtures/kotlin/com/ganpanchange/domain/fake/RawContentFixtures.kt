package com.ganpanchange.domain.fake

import com.ganpanchange.domain.content.RawCategory
import com.ganpanchange.domain.content.RawContent
import com.ganpanchange.domain.content.RawLanguage
import com.ganpanchange.domain.content.RawLoanword
import com.ganpanchange.domain.content.RawPack
import com.ganpanchange.domain.content.RawSign
import com.ganpanchange.domain.content.RawStyle

/**
 * Small, valid unvalidated content for tests: 2 categories (food, essentials), 3 cards, languages en + ko.
 * Tests change one thing with copy() and check what the validator does with it.
 */
object RawContentFixtures {

    fun style(type: String = "storefront") = RawStyle(
        type = type, background = "#B71C1C", foreground = "#FFFFFF", border = "#FFD54F",
        icon = null, shape = null, subText = null,
    )

    fun sign(
        id: String, korean: String, category: String = "food",
        pronunciation: String? = null, romanization: String = id,
        loanword: RawLoanword? = null, style: RawStyle? = style(), photoFocus: String? = null,
    ) = RawSign(id, korean, pronunciation, romanization, category, loanword, style, photoFocus)

    val signs = listOf(
        sign("sikdang", "식당", pronunciation = "식땅"),
        sign("kape", "카페", romanization = "kape", loanword = RawLoanword("café", "fr")),
        sign("yakguk", "약국", category = "essentials", pronunciation = "약꾹", style = style("vertical")),
    )

    val categories = listOf(RawCategory("food", 1), RawCategory("essentials", 2))

    val languages = listOf(
        RawLanguage("ko", "한국어", "Korean", meaningFrom = "en"),
        RawLanguage("en", "English", "English", meaningFrom = null),
    )

    val en = RawPack(
        tag = "en",
        categories = mapOf("food" to "Food & Drink", "essentials" to "Travel Essentials"),
        meanings = mapOf("sikdang" to "Restaurant", "kape" to "Café", "yakguk" to "Pharmacy"),
        notes = mapOf("sikdang" to "A place to eat.", "kape" to "Coffee shop.", "yakguk" to "Look for 약."),
        glossWords = mapOf("시장" to "Market", "역" to "Station"),
        glossPattern = "{name} {word}",
    )

    val ko = RawPack(
        tag = "ko",
        categories = mapOf("food" to "음식점", "essentials" to "여행 필수"),
        meanings = emptyMap(),
        notes = mapOf("sikdang" to "밥 먹는 곳.", "kape" to "커피 가게.", "yakguk" to "약을 파는 곳."),
        glossWords = mapOf("시장" to "Market", "역" to "Station"),
        glossPattern = "{name} {word}",
    )

    fun valid() = RawContent(categories = categories, signs = signs, languages = languages, packs = listOf(en, ko))
}
