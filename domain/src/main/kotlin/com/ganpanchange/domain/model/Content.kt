package com.ganpanchange.domain.model

/** One sign card (PRD §5.2, §6.2). Language-neutral: meanings and notes live in [LanguagePack]. */
data class Sign(
    val id: SignId,
    val korean: String,
    /** Standard pronunciation when it differs from the spelling, e.g. 식땅. */
    val pronunciation: String?,
    val romanization: String,
    val category: CategoryId,
    val loanword: Loanword?,
    val style: SignStyle,
    /** Crop point for thumbnails and tiles; null = center. */
    val photoFocus: Focus?,
)

/** A chain brand whose name does not say what it sells (CU, BBQ). [aliases]: Latin ones in capitals, or Hangul. */
data class Brand(val name: String, val sign: SignId, val aliases: List<String>)

/** Word a loanword comes from, e.g. café (French). [language] = null when unknown (FR-13). */
data class Loanword(val word: String, val language: LanguageTag?)

/** Crop point in percent, like CSS object-position "50% 35%". */
data class Focus(val xPercent: Float, val yPercent: Float)

/** How to draw the sign when there is no photo (PRD §4.5). Colors are "#RRGGBB". */
data class SignStyle(
    val type: StyleType,
    val background: String,
    val foreground: String,
    val border: String?,
    /** Material Symbols name of the pictogram (public signs). */
    val icon: String?,
    /** Sticker outline (sticker signs). */
    val shape: StickerShape,
    /** Small extra text such as a phone number. */
    val subText: String?,
)

enum class StyleType(val key: String) {
    STOREFRONT("storefront"), VERTICAL("vertical"), PUBLIC("public"), STICKER("sticker");

    companion object { fun of(key: String): StyleType? = entries.firstOrNull { it.key == key } }
}

enum class StickerShape(val key: String) {
    RECT("rect"), CIRCLE("circle");

    companion object { fun of(key: String): StickerShape? = entries.firstOrNull { it.key == key } }
}

data class Category(val id: CategoryId, val order: Int)

/** A UI language (assets/content/languages.json). */
data class Language(
    val tag: LanguageTag,
    val nativeName: String,
    val englishName: String,
    /** Language to show card meanings in; Korean UI shows English meanings (§8.4). Null = this language. */
    val meaningFrom: LanguageTag?,
)

/** Card and category text in one language (assets/content/i18n/<tag>.json). */
data class LanguagePack(
    val tag: LanguageTag,
    val categoryTitles: Map<CategoryId, String>,
    val meanings: Map<SignId, String>,
    val notes: Map<SignId, String>,
    /** Photo-translate glossary: sign word → word in this language, e.g. 시장 → Market (FR-120). */
    val glossWords: Map<String, String>,
    /** Word order for "name + word", e.g. "{name} {word}" or "{word} {name}". */
    val glossPattern: String,
)

/** A sign photo in the app assets (PRD §6.4). */
data class Photo(val assetPath: String, val isAi: Boolean)

/** Everything the app shows, after validation. */
data class Content(
    val signs: List<Sign>,
    /** Sorted by [Category.order]. */
    val categories: List<Category>,
    /** In the order of the language picker (SCR-02). */
    val languages: List<Language>,
    val packs: Map<LanguageTag, LanguagePack>,
    val photos: Map<SignId, List<Photo>> = emptyMap(),
    /** Chain brands for photo translate: GS25 -> 편의점. */
    val brands: List<Brand> = emptyList(),
) {
    private val signsById: Map<SignId, Sign> = signs.associateBy { it.id }

    fun sign(id: SignId): Sign? = signsById[id]
    fun language(tag: LanguageTag): Language? = languages.firstOrNull { it.tag == tag }
    fun pack(tag: LanguageTag): LanguagePack? = packs[tag]
    fun photosOf(id: SignId): List<Photo> = photos[id].orEmpty()
}
