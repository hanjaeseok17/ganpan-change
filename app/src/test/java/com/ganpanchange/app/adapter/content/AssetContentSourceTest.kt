package com.ganpanchange.app.adapter.content

import com.ganpanchange.app.testing.MapAssetLister
import com.ganpanchange.domain.model.LanguageTag
import com.ganpanchange.domain.model.SignId
import com.ganpanchange.domain.model.StyleType
import com.ganpanchange.domain.port.ContentLoad
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

/** JSON files → domain content (docs/IMPLEMENTATION_DESIGN.md §5, §7; TC-CNT-09, 11). */
class AssetContentSourceTest {

    private val signs = """
        {"version": 1,
         "categories": [{"id": "food", "order": 1}],
         "signs": [{"id": "sikdang", "korean": "식당", "pronunciation": "식땅", "romanization": "sikdang", "category": "food",
                    "loanword": null, "style": {"type": "storefront", "background": "#B71C1C", "foreground": "#FFFFFF"}},
                   {"id": "kape", "korean": "카페", "pronunciation": null, "romanization": "kape", "category": "food",
                    "loanword": {"word": "café", "language": "fr"},
                    "style": {"type": "sticker", "background": "#FFFFFF", "foreground": "#000000", "shape": "circle"},
                    "photoFocus": "50% 30%"}]}
    """.trimIndent()
    private val languages = """[{"tag": "ko", "nativeName": "한국어", "englishName": "Korean", "meaningFrom": "en"},
                                {"tag": "en", "nativeName": "English", "englishName": "English"}]"""
    private val en = """{"tag": "en", "categories": {"food": "Food & Drink"},
        "signs": {"sikdang": {"meaning": "Restaurant", "note": "A place to eat."}, "kape": {"meaning": "Café", "note": "Coffee."}},
        "gloss": {"pattern": "{name} {word}", "words": {"시장": "Market"}}}"""
    private val ko = """{"tag": "ko", "categories": {"food": "음식점"},
        "signs": {"sikdang": {"note": "밥 먹는 곳."}, "kape": {"note": "커피."}},
        "gloss": {"pattern": "{name} {word}", "words": {"시장": "Market"}}}"""

    private fun files(vararg overrides: Pair<String, String?>): Map<String, String> {
        val base = mutableMapOf<String, String?>(
            "content/signs.json" to signs, "content/languages.json" to languages,
            "content/i18n/en.json" to en, "content/i18n/ko.json" to ko,
        )
        overrides.forEach { (k, v) -> base[k] = v }
        return base.filterValues { it != null }.mapValues { it.value.orEmpty() }
    }

    private fun kotlinx.coroutines.test.TestScope.source(files: Map<String, String>) =
        AssetContentSource(MapAssetLister(files), StandardTestDispatcher(testScheduler))

    @Test fun `JSON을 도메인 모델로 옮긴다`() = runTest {
        val loaded = assertIs<ContentLoad.Loaded>(source(files()).load())
        val content = loaded.content
        assertEquals(listOf("sikdang", "kape"), content.signs.map { it.id.value })
        val kape = content.sign(SignId("kape"))
        assertEquals("café", kape?.loanword?.word)
        assertEquals(LanguageTag("fr"), kape?.loanword?.language)
        assertEquals(StyleType.STICKER, kape?.style?.type)
        assertEquals(50f, kape?.photoFocus?.xPercent)
        assertEquals("밥 먹는 곳.", content.pack(LanguageTag("ko"))?.notes?.get(SignId("sikdang")))
        assertEquals("Market", content.pack(LanguageTag("en"))?.glossWords?.get("시장"))
        assertEquals(listOf("ko", "en"), content.languages.map { it.tag.value })
        assertTrue(loaded.skipped.isEmpty())
    }

    @Test fun `CNT-09 JSON 문법 오류면 실패`() = runTest {
        val result = source(files("content/signs.json" to "{\"signs\": [")).load()
        assertIs<ContentLoad.Failed>(result)
    }

    @Test fun `파일이 없으면 실패`() = runTest {
        val noSigns = source(files("content/signs.json" to null)).load()
        assertIs<ContentLoad.Failed>(noSigns)
        val noLanguages = source(files("content/languages.json" to null)).load()
        assertIs<ContentLoad.Failed>(noLanguages)
    }

    @Test fun `CNT-11 모르는 필드는 무시한다`() = runTest {
        val withExtra = signs.replace("\"version\": 1,", "\"version\": 1, \"author\": \"x\",")
            .replace("\"korean\": \"식당\",", "\"korean\": \"식당\", \"color\": \"red\",")
        val result = source(files("content/signs.json" to withExtra)).load()
        assertEquals(2, assertIs<ContentLoad.Loaded>(result).content.signs.size)
    }

    @Test fun `값의 형식이 틀리면 실패하고 앱은 죽지 않는다`() = runTest {
        val wrongType = signs.replace("\"order\": 1", "\"order\": \"first\"")
        val result = source(files("content/signs.json" to wrongType)).load()
        assertIs<ContentLoad.Failed>(result)
    }

    @Test fun `언어 팩 파일이 없는 언어는 빠진다`() = runTest {
        val result = source(files("content/i18n/ko.json" to null)).load()
        val loaded = assertIs<ContentLoad.Loaded>(result)
        assertEquals(listOf("en"), loaded.content.languages.map { it.tag.value })
    }

    @Test fun `언어 태그 형식이 틀리면 그 파일을 읽지 않는다 (경로 조작 방지)`() = runTest {
        val badTags = """[{"tag": "en", "nativeName": "English", "englishName": "English"},
                          {"tag": "../signs", "nativeName": "X", "englishName": "X"},
                          {"tag": "ko/../en", "nativeName": "X", "englishName": "X"}]"""
        val lister = MapAssetLister(files("content/languages.json" to badTags))
        val loaded = assertIs<ContentLoad.Loaded>(AssetContentSource(lister, StandardTestDispatcher(testScheduler)).load())
        assertEquals(listOf("en"), loaded.content.languages.map { it.tag.value })
        // signs.json + languages.json + en.json only
        assertEquals(3, lister.reads)
    }

    @Test fun `언어 팩의 tag가 파일 이름과 다르면 그 팩을 쓰지 않는다`() = runTest {
        val result = source(files("content/i18n/ko.json" to ko.replace("\"tag\": \"ko\"", "\"tag\": \"ja\""))).load()
        val loaded = assertIs<ContentLoad.Loaded>(result)
        assertEquals(listOf("en"), loaded.content.languages.map { it.tag.value })
    }
}
