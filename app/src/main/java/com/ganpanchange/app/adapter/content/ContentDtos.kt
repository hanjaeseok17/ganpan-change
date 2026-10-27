package com.ganpanchange.app.adapter.content

import kotlinx.serialization.Serializable

// JSON shapes of assets/content (docs/IMPLEMENTATION_DESIGN.md §7.2–7.4). Used only inside this adapter (rule H6).
// Every field is optional here; ContentValidator in :domain decides what is usable.

@Serializable
internal data class SignsFileDto(
    val version: Int? = null,
    val categories: List<CategoryDto> = emptyList(),
    val signs: List<SignDto> = emptyList(),
    val brands: List<BrandDto> = emptyList(),
)

@Serializable
internal data class BrandDto(val name: String? = null, val sign: String? = null, val aliases: List<String> = emptyList())

@Serializable
internal data class CategoryDto(val id: String? = null, val order: Int? = null)

@Serializable
internal data class SignDto(
    val id: String? = null,
    val korean: String? = null,
    val pronunciation: String? = null,
    val romanization: String? = null,
    val category: String? = null,
    val loanword: LoanwordDto? = null,
    val style: StyleDto? = null,
    val photoFocus: String? = null,
)

@Serializable
internal data class LoanwordDto(val word: String? = null, val language: String? = null)

@Serializable
internal data class StyleDto(
    val type: String? = null,
    val background: String? = null,
    val foreground: String? = null,
    val border: String? = null,
    val icon: String? = null,
    val shape: String? = null,
    val subText: String? = null,
)

@Serializable
internal data class LanguageDto(
    val tag: String? = null,
    val nativeName: String? = null,
    val englishName: String? = null,
    val meaningFrom: String? = null,
)

@Serializable
internal data class PackDto(
    val tag: String? = null,
    val categories: Map<String, String> = emptyMap(),
    val signs: Map<String, SignTextDto> = emptyMap(),
    val gloss: GlossDto? = null,
)

@Serializable
internal data class SignTextDto(val meaning: String? = null, val note: String? = null)

@Serializable
internal data class GlossDto(val pattern: String? = null, val words: Map<String, String> = emptyMap())
