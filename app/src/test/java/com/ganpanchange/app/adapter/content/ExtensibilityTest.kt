package com.ganpanchange.app.adapter.content

import com.ganpanchange.app.testing.MapAssetLister
import com.ganpanchange.domain.fake.FakePhotoCatalog
import com.ganpanchange.domain.fake.FakeUserDataStore
import com.ganpanchange.domain.model.CategoryId
import com.ganpanchange.domain.model.DeckId
import com.ganpanchange.domain.model.LanguageTag
import com.ganpanchange.domain.model.SignId
import com.ganpanchange.domain.port.ContentLoad
import com.ganpanchange.domain.scan.SignMatcher
import com.ganpanchange.domain.service.ContentService
import com.ganpanchange.domain.service.DeckService
import com.ganpanchange.domain.text.TextResolver
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.put
import java.io.File
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

/**
 * TC-EXT-01~03 (rule C1): a new card, a new category and a new language come from data files alone —
 * the real assets plus a few JSON edits, loaded by the unchanged app code.
 */
class ExtensibilityTest {

    private val root = File("src/main/assets/content")
    private fun read(name: String) = File(root, name).readText()
    private fun obj(text: String) = Json.parseToJsonElement(text).jsonObject
    private fun JsonObject.with(key: String, value: kotlinx.serialization.json.JsonElement) = JsonObject(this + (key to value))

    /** Real assets + card "teuksan" in a new category "market" + a French language pack. */
    private fun extended(): MapAssetLister {
        val signs = obj(read("signs.json"))
        val newSign = buildJsonObject {
            put("id", "teuksan"); put("korean", "특산물"); put("pronunciation", JsonPrimitive(null as String?)); put("romanization", "teuksanmul")
            put("category", "market"); put("loanword", JsonPrimitive(null as String?)); put("photoFocus", JsonPrimitive(null as String?))
            put("style", buildJsonObject { put("type", "storefront"); put("background", "#33691E"); put("foreground", "#FFFFFF") })
        }
        val newCategory = buildJsonObject { put("id", "market"); put("order", 7) }
        val signsOut = signs
            .with("categories", JsonArray(signs.getValue("categories").jsonArray + newCategory))
            .with("signs", JsonArray(signs.getValue("signs").jsonArray + newSign))

        fun withNewCard(pack: JsonObject, meaning: String, category: String): JsonObject {
            val cats = pack.getValue("categories").jsonObject
            val cards = pack.getValue("signs").jsonObject
            return pack
                .with("categories", JsonObject(cats + ("market" to JsonPrimitive(category))))
                .with("signs", JsonObject(cards + ("teuksan" to buildJsonObject { put("meaning", meaning); put("note", "Local products sold as souvenirs.") })))
        }
        val en = withNewCard(obj(read("i18n/en.json")), "Local specialties", "Markets")
        val fr = withNewCard(obj(read("i18n/en.json")).with("tag", JsonPrimitive("fr")), "Spécialités locales", "Marchés")
        val languages = JsonArray(
            Json.parseToJsonElement(read("languages.json")).jsonArray +
                buildJsonObject { put("tag", "fr"); put("nativeName", "Français"); put("englishName", "French") },
        )

        val files = mutableMapOf(
            "content/signs.json" to signsOut.toString(),
            "content/languages.json" to languages.toString(),
            "content/i18n/en.json" to en.toString(),
            "content/i18n/fr.json" to fr.toString(),
        )
        File(root, "i18n").listFiles().orEmpty().filter { it.name != "en.json" }.forEach { files["content/i18n/${it.name}"] = withNewCard(obj(it.readText()), "Local specialties", "Markets").toString() }
        return MapAssetLister(files)
    }

    @Test fun `EXT-01·02·03 데이터만 추가해도 카드·카테고리·언어가 앱 전체에 나타난다`() = runTest {
        val load = assertIs<ContentLoad.Loaded>(AssetContentSource(extended(), StandardTestDispatcher(testScheduler)).load())
        assertEquals(emptyList(), load.skipped)
        val content = load.content
        assertEquals(181, content.signs.size)
        assertEquals("market", content.categories.last().id.value)
        assertTrue(content.languages.any { it.tag.value == "fr" })
        assertEquals("Spécialités locales", TextResolver(content).meaning(SignId("teuksan"), LanguageTag("fr")))

        val cs = ContentService(FakeContentSource(load), FakePhotoCatalog())
        cs.load()
        val home = DeckService(cs, FakeUserDataStore(), Random(1)).learnHome().first()
        assertEquals(181, home.totalSigns)
        assertTrue(home.tiles.any { it.deck == DeckId.Of(CategoryId("market")) && it.count == 1 })
        assertEquals(listOf("teuksan"), SignMatcher(content).match(listOf("특산물"), LanguageTag("fr")).hits.map { it.id.value })
    }

    private class FakeContentSource(private val result: ContentLoad) : com.ganpanchange.domain.port.ContentSource {
        override suspend fun load() = result
    }
}
