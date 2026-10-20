package com.ganpanchange.domain.text

import com.ganpanchange.domain.model.CategoryId
import com.ganpanchange.domain.model.Content
import com.ganpanchange.domain.model.LanguageTag
import com.ganpanchange.domain.model.SignId

/**
 * Picks card and category text for a UI language (NFR-31, docs/IMPLEMENTATION_DESIGN.md §8.4):
 * meanings come from the language's `meaningFrom` (Korean UI → English), everything falls back to English.
 */
class TextResolver(private val content: Content) {

    fun meaning(sign: SignId, lang: LanguageTag): String {
        val meaningLanguage = content.language(lang)?.meaningFrom ?: lang
        return lookup(meaningLanguage) { it.meanings[sign] }
    }

    fun note(sign: SignId, lang: LanguageTag): String = lookup(lang) { it.notes[sign] }

    fun categoryTitle(category: CategoryId, lang: LanguageTag): String = lookup(lang) { it.categoryTitles[category] }

    private fun lookup(lang: LanguageTag, pick: (com.ganpanchange.domain.model.LanguagePack) -> String?): String =
        content.pack(lang)?.let(pick)
            ?: content.pack(LanguageTag.ENGLISH)?.let(pick)
            ?: ""
}
