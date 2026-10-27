package com.ganpanchange.domain.fake

import com.ganpanchange.domain.model.Category
import com.ganpanchange.domain.model.CategoryId
import com.ganpanchange.domain.model.Content
import com.ganpanchange.domain.model.Language
import com.ganpanchange.domain.model.LanguagePack
import com.ganpanchange.domain.model.LanguageTag
import com.ganpanchange.domain.model.Photo
import com.ganpanchange.domain.model.Sign
import com.ganpanchange.domain.model.SignId
import com.ganpanchange.domain.model.SignStyle
import com.ganpanchange.domain.model.StickerShape
import com.ganpanchange.domain.model.StyleType

/**
 * Small content for service tests (design §9.2):
 * `testContent { category("food") { repeat(10) { sign("f$it") } } }`.
 * Categories get `order` in the order they are written; every card gets an English meaning.
 */
fun testContent(build: ContentBuilder.() -> Unit): Content = ContentBuilder().apply(build).build()

class ContentBuilder {
    private val categories = mutableListOf<Category>()
    private val signs = mutableListOf<Sign>()
    private val photos = mutableMapOf<SignId, List<Photo>>()
    private val meanings = mutableMapOf<SignId, String>()

    fun category(id: String, order: Int = categories.size + 1, cards: CategoryScope.() -> Unit = {}) {
        val cat = CategoryId(id)
        categories += Category(cat, order)
        CategoryScope(cat).cards()
    }

    inner class CategoryScope(private val category: CategoryId) {
        /** A card; [photo] = true gives it one AI photo; [meaning] defaults to "meaning of <id>". */
        fun sign(id: String, korean: String = id, photo: Boolean = false, meaning: String = "meaning of $id") {
            signs += Sign(
                id = SignId(id), korean = korean, pronunciation = null, romanization = id, category = category,
                loanword = null, style = STYLE, photoFocus = null,
            )
            meanings[SignId(id)] = meaning
            if (photo) photos[SignId(id)] = listOf(Photo("photos/ai/$id.jpg", isAi = true))
        }
    }

    fun build(): Content {
        val en = LanguageTag.ENGLISH
        return Content(
            signs = signs.toList(),
            categories = categories.sortedBy { it.order },
            languages = listOf(Language(en, "English", "English", null)),
            packs = mapOf(
                en to LanguagePack(
                    tag = en,
                    categoryTitles = categories.associate { it.id to it.id.value.replaceFirstChar(Char::uppercase) },
                    meanings = meanings.toMap(),
                    notes = emptyMap(), glossWords = emptyMap(), glossPattern = "{name} {word}",
                ),
            ),
            photos = photos.toMap(),
        )
    }

    private companion object {
        val STYLE = SignStyle(StyleType.STOREFRONT, "#B71C1C", "#FFFFFF", null, null, StickerShape.RECT, null)
    }
}
