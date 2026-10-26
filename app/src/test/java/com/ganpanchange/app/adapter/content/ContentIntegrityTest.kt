package com.ganpanchange.app.adapter.content

import com.ganpanchange.app.adapter.media.AssetPhotoCatalog
import com.ganpanchange.app.testing.FileAssetLister
import com.ganpanchange.domain.port.ContentLoad
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

/** The real bundled data loads cleanly (TC-CNT-01). Run after tools/export/export-content.js. */
class ContentIntegrityTest {

    @Test fun `CNT-01 실제 assets - 카드 180장, 카테고리 6개, 언어 5개, 건너뛴 항목 없음`() = runTest {
        val loaded = assertIs<ContentLoad.Loaded>(AssetContentSource(FileAssetLister(), StandardTestDispatcher(testScheduler)).load())
        assertEquals(emptyList(), loaded.skipped)
        assertEquals(180, loaded.content.signs.size)
        assertEquals(listOf("food", "shopping", "hot", "landmarks", "transport", "essentials"), loaded.content.categories.map { it.id.value })
        assertEquals(listOf("ko", "en", "es", "ja", "zh-CN"), loaded.content.languages.map { it.tag.value })
        loaded.content.categories.forEach { c ->
            assertEquals(30, loaded.content.signs.count { it.category == c.id }, "cards in ${c.id.value}")
        }
    }

    @Test fun `모든 카드에 사진이 있다 (AI 사진 180장)`() = runTest {
        val content = assertIs<ContentLoad.Loaded>(AssetContentSource(FileAssetLister(), StandardTestDispatcher(testScheduler)).load()).content
        val photos = AssetPhotoCatalog(FileAssetLister(), StandardTestDispatcher(testScheduler)).photos(content.signs.map { it.id }.toSet())
        val missing = photos.filterValues { it.isEmpty() }.keys.map { it.value }
        assertTrue(missing.isEmpty(), "cards without a photo: $missing")
    }

    @Test fun `CNT-12 모든 픽토그램 이름에 drawable이 있다 (ms_이름_fill)`() = runTest {
        val content = assertIs<ContentLoad.Loaded>(AssetContentSource(FileAssetLister(), StandardTestDispatcher(testScheduler)).load()).content
        val icons = content.signs.mapNotNull { it.style.icon }.toSet()
        assertTrue(icons.isNotEmpty())
        val missing = icons.filterNot { java.io.File("src/main/res/drawable/ms_${it}_fill.xml").isFile }
        assertTrue(missing.isEmpty(), "run tools/icon/fetch-symbols.js for: $missing")
    }
}
