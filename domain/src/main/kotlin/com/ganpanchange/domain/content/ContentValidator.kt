package com.ganpanchange.domain.content

import com.ganpanchange.domain.model.Brand
import com.ganpanchange.domain.model.Category
import com.ganpanchange.domain.model.CategoryId
import com.ganpanchange.domain.model.Content
import com.ganpanchange.domain.model.Focus
import com.ganpanchange.domain.model.Language
import com.ganpanchange.domain.model.LanguagePack
import com.ganpanchange.domain.model.LanguageTag
import com.ganpanchange.domain.model.Loanword
import com.ganpanchange.domain.model.Sign
import com.ganpanchange.domain.model.SignId
import com.ganpanchange.domain.model.SignStyle
import com.ganpanchange.domain.model.StickerShape
import com.ganpanchange.domain.model.StyleType
import com.ganpanchange.domain.port.ContentLoad

/**
 * Turns [RawContent] into [Content] (docs/IMPLEMENTATION_DESIGN.md §7.7, PRD §6.3).
 * A bad entry is skipped and reported; the app only fails when nothing usable is left.
 */
class ContentValidator {

    fun validate(raw: RawContent): ContentLoad {
        val skipped = mutableListOf<String>()

        val languages = validLanguages(raw.languages, skipped)
        val packs = validPacks(raw.packs, languages.map { it.tag }.toSet(), skipped)
        val usableLanguages = languages.filter { lang ->
            (lang.tag in packs).also { if (!it) skipped += "language ${lang.tag.value}: no language pack" }
        }.map { lang ->
            val from = lang.meaningFrom
            if (from != null && usableLanguages(languages, packs).none { it.tag == from }) {
                skipped += "language ${lang.tag.value}: meaningFrom ${from.value} is not a language"
                lang.copy(meaningFrom = null)
            } else lang
        }
        val english = packs[LanguageTag.ENGLISH]
            ?: return ContentLoad.Failed("English language pack is missing")

        val categories = validCategories(raw.categories, english, skipped)
        val categoryIds = categories.map { it.id }.toSet()
        val signs = validSigns(raw.signs, categoryIds, english, skipped)
        if (signs.isEmpty()) return ContentLoad.Failed("No valid sign in the content")

        return ContentLoad.Loaded(
            Content(signs = signs, categories = categories, languages = usableLanguages, packs = packs, brands = validBrands(raw.brands, signs, skipped)),
            skipped,
        )
    }

    /** A brand needs a name, a card that exists and at least one alias. */
    private fun validBrands(raw: List<RawBrand>, signs: List<Sign>, skipped: MutableList<String>): List<Brand> {
        val ids = signs.map { it.id.value }.toSet()
        return raw.mapNotNull { b ->
            val name = b.name.clean()
            val sign = b.sign.clean()
            val aliases = b.aliases.mapNotNull { it.clean() }
            if (name == null || sign == null || sign !in ids || aliases.isEmpty()) {
                skipped += "brand ${b.name}: needs a name, an existing card and an alias"
                null
            } else Brand(name, SignId(sign), aliases)
        }
    }

    private fun usableLanguages(languages: List<Language>, packs: Map<LanguageTag, LanguagePack>) =
        languages.filter { it.tag in packs }

    private fun validLanguages(raw: List<RawLanguage>, skipped: MutableList<String>): List<Language> {
        val seen = mutableSetOf<String>()
        return raw.mapNotNull { r ->
            val tag = r.tag.clean()
            val nativeName = r.nativeName.clean()
            val englishName = r.englishName.clean()
            when {
                tag == null || nativeName == null || englishName == null -> {
                    skipped += "language ${r.tag}: missing tag or name"; null
                }
                !seen.add(tag) -> { skipped += "language $tag: duplicate"; null }
                else -> Language(LanguageTag(tag), nativeName, englishName, r.meaningFrom.clean()?.let(::LanguageTag))
            }
        }
    }

    private fun validPacks(raw: List<RawPack>, languages: Set<LanguageTag>, skipped: MutableList<String>): Map<LanguageTag, LanguagePack> {
        val packs = linkedMapOf<LanguageTag, LanguagePack>()
        raw.forEach { r ->
            val tag = r.tag.clean()?.let(::LanguageTag)
            when {
                tag == null -> skipped += "language pack without tag"
                tag !in languages -> skipped += "language pack ${tag.value}: not in languages.json"
                tag in packs -> skipped += "language pack ${tag.value}: duplicate"
                else -> {
                    val pattern = r.glossPattern.clean()
                    val validPattern = if (pattern != null && WORD in pattern) pattern else {
                        skipped += "language pack ${tag.value}: gloss pattern needs $WORD"
                        DEFAULT_GLOSS_PATTERN
                    }
                    packs[tag] = LanguagePack(
                        tag = tag,
                        categoryTitles = r.categories.cleanValues().mapKeys { CategoryId(it.key) },
                        meanings = r.meanings.cleanValues().mapKeys { SignId(it.key) },
                        notes = r.notes.cleanValues().mapKeys { SignId(it.key) },
                        glossWords = r.glossWords.cleanValues(),
                        glossPattern = validPattern,
                    )
                }
            }
        }
        return packs
    }

    private fun validCategories(raw: List<RawCategory>, english: LanguagePack, skipped: MutableList<String>): List<Category> {
        val ids = mutableSetOf<String>()
        val orders = mutableSetOf<Int>()
        return raw.mapNotNull { r ->
            val id = r.id.clean()
            val order = r.order
            val problem = when {
                id == null || !ID_PATTERN.matches(id) -> "bad id"
                id in RESERVED_DECK_KEYS -> "id is reserved"
                order == null -> "missing order"
                id in ids -> "duplicate id"
                order in orders -> "duplicate order $order"
                english.categoryTitles[CategoryId(id)] == null -> "no English title"
                else -> null
            }
            if (problem != null || id == null || order == null) {
                skipped += "category ${r.id}: $problem"; null
            } else {
                ids += id; orders += order
                Category(CategoryId(id), order)
            }
        }.sortedBy { it.order }
    }

    private fun validSigns(
        raw: List<RawSign>, categories: Set<CategoryId>, english: LanguagePack, skipped: MutableList<String>,
    ): List<Sign> {
        val ids = mutableSetOf<String>()
        return raw.mapNotNull { r ->
            val result = toSign(r, categories, english)
            when {
                result.isFailure -> { skipped += "sign ${r.id}: ${result.exceptionOrNull()?.message}"; null }
                else -> {
                    val sign = result.getOrNull()
                    if (sign != null && !ids.add(sign.id.value)) {
                        skipped += "sign ${sign.id.value}: duplicate id"; null
                    } else {
                        sign?.also { s -> s.photoFocus ?: r.photoFocus.clean()?.let { skipped += "sign ${s.id.value}: bad photoFocus '$it' ignored" } }
                    }
                }
            }
        }
    }

    private fun toSign(r: RawSign, categories: Set<CategoryId>, english: LanguagePack): Result<Sign> = runCatching {
        val id = r.id.clean() ?: invalid("missing id")
        if (!ID_PATTERN.matches(id)) invalid("bad id")
        val korean = r.korean.clean() ?: invalid("missing korean")
        val romanization = r.romanization.clean() ?: invalid("missing romanization")
        val category = r.category.clean()?.let(::CategoryId) ?: invalid("missing category")
        if (category !in categories) invalid("unknown category ${category.value}")
        val style = toStyle(r.style ?: invalid("missing style"))
        val signId = SignId(id)
        if (english.meanings[signId] == null) invalid("no English meaning")
        if (english.notes[signId] == null) invalid("no English note")
        Sign(
            id = signId,
            korean = korean,
            pronunciation = r.pronunciation.clean(),
            romanization = romanization,
            category = category,
            loanword = r.loanword?.let { lw -> lw.word.clean()?.let { Loanword(it, lw.language.clean()?.let(::LanguageTag)) } },
            style = style,
            photoFocus = parseFocus(r.photoFocus.clean()),
        )
    }

    private fun toStyle(r: RawStyle): SignStyle {
        val typeKey = r.type.clean() ?: invalid("missing style.type")
        val type = StyleType.of(typeKey) ?: invalid("unknown style.type $typeKey")
        val background = r.background.clean() ?: invalid("missing style.background")
        val foreground = r.foreground.clean() ?: invalid("missing style.foreground")
        val border = r.border.clean()
        listOfNotNull(background, foreground, border).forEach { if (!COLOR_PATTERN.matches(it)) invalid("bad color $it") }
        val shapeKey = r.shape.clean()
        val shape = if (shapeKey == null) StickerShape.RECT else StickerShape.of(shapeKey) ?: invalid("unknown style.shape $shapeKey")
        return SignStyle(type, background, foreground, border, r.icon.clean(), shape, r.subText.clean())
    }

    private fun parseFocus(text: String?): Focus? {
        val match = text?.let { FOCUS_PATTERN.matchEntire(it) } ?: return null
        val (x, y) = match.destructured
        return Focus(x.toFloat(), y.toFloat()).takeIf { it.xPercent in 0f..100f && it.yPercent in 0f..100f }
    }

    private fun invalid(reason: String): Nothing = throw InvalidEntry(reason)
    private class InvalidEntry(reason: String) : RuntimeException(reason)

    private fun String?.clean(): String? = this?.trim()?.takeIf { it.isNotEmpty() }
    private fun Map<String, String>.cleanValues(): Map<String, String> =
        mapNotNull { (k, v) -> v.clean()?.let { k to it } }.toMap()

    companion object {
        /** Lowercase letters and digits, words joined by single hyphens: "beoseu-jeongnyujang". */
        val ID_PATTERN = Regex("^[a-z0-9]+(-[a-z0-9]+)*$")
        private val COLOR_PATTERN = Regex("^#[0-9A-Fa-f]{6}$")
        private val FOCUS_PATTERN = Regex("""^(\d{1,3}(?:\.\d+)?)%\s+(\d{1,3}(?:\.\d+)?)%$""")
        /** Deck keys that are not categories (DeckId.All / DeckId.Saved). */
        val RESERVED_DECK_KEYS = setOf("all", "saved")
        const val WORD = "{word}"
        const val DEFAULT_GLOSS_PATTERN = "{name} {word}"
    }
}
