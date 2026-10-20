package com.ganpanchange.domain.model

/** Card id, e.g. "sikdang". Also the name of its photo and voice files (PRD §6.4.1). */
@JvmInline value class SignId(val value: String)

/** Category id, e.g. "food". */
@JvmInline value class CategoryId(val value: String)

/** BCP-47 language tag of a UI language: "ko", "en", "es", "ja", "zh-CN". */
@JvmInline value class LanguageTag(val value: String) {
    companion object {
        /** Fallback language: every card and category must have English text (§7.7). */
        val ENGLISH = LanguageTag("en")
    }
}
