package com.ganpanchange.domain.text

import com.ganpanchange.domain.model.LanguageTag

/**
 * Picks the app language for a device (NFR-30, TC-SET-07): the first device language the app has wins,
 * compared by language only (ja-JP → ja, es-MX → es); any Chinese becomes Simplified (zh-TW → zh-CN,
 * the only Chinese the app has); nothing matching → [default].
 */
object LanguageMatcher {
    fun match(deviceTags: List<String>, supported: List<LanguageTag>, default: LanguageTag): LanguageTag {
        for (tag in deviceTags) {
            val lang = tag.substringBefore('-').substringBefore('_').lowercase()
            supported.firstOrNull { it.value.substringBefore('-').lowercase() == lang }?.let { return it }
        }
        return default
    }
}
