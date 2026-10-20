package com.ganpanchange.domain.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** Deck keys used in storage and navigation (docs/IMPLEMENTATION_DESIGN.md §4.1, §7.6). */
class DeckIdTest {

    @Test fun `전체·저장·카테고리의 키`() {
        assertEquals("all", DeckId.All.key)
        assertEquals("saved", DeckId.Saved.key)
        assertEquals("food", DeckId.Of(CategoryId("food")).key)
    }

    @Test fun `키를 다시 DeckId로 바꾼다`() {
        assertEquals(DeckId.All, DeckId.parse("all"))
        assertEquals(DeckId.Saved, DeckId.parse("saved"))
        assertEquals(DeckId.Of(CategoryId("beoseu-jeongnyujang")), DeckId.parse("beoseu-jeongnyujang"))
    }

    @Test fun `키가 아닌 문자열은 null`() {
        listOf("", " ", "Food", "food dish", "-food").forEach { assertNull(DeckId.parse(it), "'$it'") }
    }

    @Test fun `왕복해도 같다`() {
        listOf(DeckId.All, DeckId.Saved, DeckId.Of(CategoryId("hot"))).forEach {
            assertEquals(it, DeckId.parse(it.key))
        }
    }
}
