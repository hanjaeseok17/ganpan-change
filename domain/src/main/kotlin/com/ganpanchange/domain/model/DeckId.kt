package com.ganpanchange.domain.model

/**
 * A card group the user studies or quizzes on — shown as "카테고리 / Categories" in the app:
 * all cards, one category, or the saved cards (docs/IMPLEMENTATION_DESIGN.md §4.1).
 */
sealed interface DeckId {
    data object All : DeckId
    data object Saved : DeckId
    data class Of(val category: CategoryId) : DeckId

    /** Storage and navigation key: "all", "saved" or the category id. */
    val key: String
        get() = when (this) {
            All -> ALL
            Saved -> SAVED
            is Of -> category.value
        }

    companion object {
        private const val ALL = "all"
        private const val SAVED = "saved"
        private val CATEGORY_KEY = Regex("^[a-z0-9]+(-[a-z0-9]+)*$")

        /** The [DeckId] for a stored key, or null when the key is malformed. */
        fun parse(key: String): DeckId? = when {
            key == ALL -> All
            key == SAVED -> Saved
            CATEGORY_KEY.matches(key) -> Of(CategoryId(key))
            else -> null
        }
    }
}
