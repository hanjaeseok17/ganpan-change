package com.ganpanchange.domain.content

/**
 * Content as read from the data files, before validation. Every field may be missing or wrong;
 * [ContentValidator] decides what is usable (docs/IMPLEMENTATION_DESIGN.md §7.7).
 * Adapters fill these from their own JSON DTOs (rule H6).
 */
data class RawContent(
    val categories: List<RawCategory>,
    val signs: List<RawSign>,
    val languages: List<RawLanguage>,
    val packs: List<RawPack>,
    val brands: List<RawBrand> = emptyList(),
)

/** A chain brand (GS25) and the card that says what kind of shop it is. */
data class RawBrand(val name: String?, val sign: String?, val aliases: List<String>)

data class RawCategory(val id: String?, val order: Int?)

data class RawSign(
    val id: String?,
    val korean: String?,
    val pronunciation: String?,
    val romanization: String?,
    val category: String?,
    val loanword: RawLoanword?,
    val style: RawStyle?,
    val photoFocus: String?,
)

data class RawLoanword(val word: String?, val language: String?)

data class RawStyle(
    val type: String?,
    val background: String?,
    val foreground: String?,
    val border: String?,
    val icon: String?,
    val shape: String?,
    val subText: String?,
)

data class RawLanguage(val tag: String?, val nativeName: String?, val englishName: String?, val meaningFrom: String?)

data class RawPack(
    val tag: String?,
    val categories: Map<String, String>,
    val meanings: Map<String, String>,
    val notes: Map<String, String>,
    val glossWords: Map<String, String>,
    val glossPattern: String?,
)
