package com.ganpanchange.domain.content

import com.ganpanchange.domain.model.Photo
import com.ganpanchange.domain.model.SignId
import kotlin.test.Test
import kotlin.test.assertEquals

/** Pairing photo files with cards by name (PRD §6.4.1, FR-20/25/27, TC-PHO). */
class PhotoResolverTest {

    private val sikdang = SignId("sikdang")
    private val hotel = SignId("hotel")

    private fun resolve(real: List<String> = emptyList(), ai: List<String> = emptyList(), ids: Set<SignId> = setOf(sikdang)) =
        PhotoResolver.resolve(ids, realFiles = real, aiFiles = ai)

    @Test fun `PHO-01 실제 사진 1장`() {
        assertEquals(listOf(Photo("photos/sikdang.jpg", isAi = false)), resolve(real = listOf("sikdang.jpg"))[sikdang])
    }

    @Test fun `PHO-02 실제 사진 여러 장은 번호 순서`() {
        val photos = resolve(real = listOf("sikdang-3.webp", "sikdang.jpg", "sikdang-2.jpg"))[sikdang]
        assertEquals(listOf("photos/sikdang.jpg", "photos/sikdang-2.jpg", "photos/sikdang-3.webp"), photos?.map { it.assetPath })
    }

    @Test fun `PHO-03 번호가 끊기면 그 뒤는 무시한다`() {
        assertEquals(listOf("photos/sikdang.jpg"), resolve(real = listOf("sikdang.jpg", "sikdang-3.jpg"))[sikdang]?.map { it.assetPath })
    }

    @Test fun `PHO-04 실제 사진이 있으면 AI 사진은 쓰지 않는다`() {
        val photos = resolve(real = listOf("sikdang.jpg"), ai = listOf("sikdang.jpg"))[sikdang]
        assertEquals(listOf(Photo("photos/sikdang.jpg", isAi = false)), photos)
    }

    @Test fun `PHO-05 AI 사진만 있으면 AI 1장`() {
        assertEquals(listOf(Photo("photos/ai/sikdang.png", isAi = true)), resolve(ai = listOf("sikdang.png"))[sikdang])
    }

    @Test fun `PHO-06 사진이 없으면 빈 목록 (그린 간판)`() {
        assertEquals(emptyList(), resolve()[sikdang])
    }

    @Test fun `PHO-07 확장자는 jpg jpeg png webp만`() {
        listOf("jpg", "jpeg", "png", "webp").forEach { ext ->
            assertEquals(1, resolve(real = listOf("sikdang.$ext"))[sikdang]?.size, ext)
        }
        listOf("gif", "JPG", "bmp").forEach { ext ->
            assertEquals(0, resolve(real = listOf("sikdang.$ext"))[sikdang]?.size, ext)
        }
    }

    @Test fun `같은 번호에 확장자가 여러 개면 jpg jpeg png webp 순서로 하나만`() {
        assertEquals(listOf("photos/sikdang.jpeg"), resolve(real = listOf("sikdang.png", "sikdang.jpeg"))[sikdang]?.map { it.assetPath })
    }

    @Test fun `PHO-08 첫 장 없이 -2만 있으면 실제 사진 0장, AI를 본다`() {
        assertEquals(listOf(Photo("photos/ai/sikdang.jpg", isAi = true)), resolve(real = listOf("sikdang-2.jpg"), ai = listOf("sikdang.jpg"))[sikdang])
    }

    @Test fun `PHO-10 이름이 정확히 같아야 한다`() {
        val photos = resolve(real = listOf("hotelx.jpg", "hotel-x.jpg", "hotel-.jpg", "hotel-02.jpg"), ids = setOf(hotel))[hotel]
        assertEquals(emptyList(), photos)
    }

    @Test fun `하이픈이 들어간 id도 짝지어진다`() {
        val id = SignId("beoseu-jeongnyujang")
        val photos = resolve(real = listOf("beoseu-jeongnyujang.jpg", "beoseu-jeongnyujang-2.jpg"), ids = setOf(id))[id]
        assertEquals(2, photos?.size)
    }

    @Test fun `모든 카드에 대해 결과가 있다`() {
        val result = resolve(ai = listOf("sikdang.jpg"), ids = setOf(sikdang, hotel))
        assertEquals(setOf(sikdang, hotel), result.keys)
    }
}
