package com.ganpanchange.app.adapter.media

import com.ganpanchange.app.testing.MapAssetLister
import com.ganpanchange.domain.model.Photo
import com.ganpanchange.domain.model.SignId
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** Lists photos/ and photos/ai/ and pairs them by name (PRD §6.4.1). The rules are tested in PhotoResolverTest. */
class AssetPhotoCatalogTest {

    private val lister = MapAssetLister(
        mapOf(
            "photos/sikdang.jpg" to "", "photos/sikdang-2.jpg" to "",
            "photos/ai/sikdang.jpg" to "", "photos/ai/yakguk.jpg" to "",
        ),
    )

    @Test fun `두 폴더를 읽어 카드마다 사진을 붙인다`() = runTest {
        val catalog = AssetPhotoCatalog(lister, StandardTestDispatcher(testScheduler))
        val photos = catalog.photos(setOf(SignId("sikdang"), SignId("yakguk"), SignId("kape")))

        assertEquals(listOf(Photo("photos/sikdang.jpg", false), Photo("photos/sikdang-2.jpg", false)), photos[SignId("sikdang")])
        assertEquals(listOf(Photo("photos/ai/yakguk.jpg", true)), photos[SignId("yakguk")])
        assertEquals(emptyList(), photos[SignId("kape")])
    }

    @Test fun `사진 폴더가 없으면 모두 빈 목록`() = runTest {
        val photos = AssetPhotoCatalog(MapAssetLister(emptyMap()), StandardTestDispatcher(testScheduler)).photos(setOf(SignId("sikdang")))
        assertEquals(mapOf(SignId("sikdang") to emptyList()), photos)
    }
}
