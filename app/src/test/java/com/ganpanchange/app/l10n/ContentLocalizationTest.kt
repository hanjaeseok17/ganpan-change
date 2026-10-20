package com.ganpanchange.app.l10n

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Card text is complete in every language, and the language list agrees everywhere
 * (TC-L10N-05, TC-L10N-06; docs/IMPLEMENTATION_DESIGN.md §8.8 "adding a language").
 */
class ContentLocalizationTest {

    private val content = File("src/main/assets/content")
    private fun json(file: File) = Json.parseToJsonElement(file.readText())

    private val signs = json(File(content, "signs.json")).jsonObject
    private val signIds = signs.getValue("signs").jsonArray.map { it.jsonObject.getValue("id").jsonPrimitive.content }
    private val categoryIds = signs.getValue("categories").jsonArray.map { it.jsonObject.getValue("id").jsonPrimitive.content }
    private val languages = json(File(content, "languages.json")).jsonArray
    private val tags = languages.map { it.jsonObject.getValue("tag").jsonPrimitive.content }
    private val english = pack("en")
    private val glossWords = english.getValue("gloss").jsonObject.getValue("words").jsonObject.keys

    private fun pack(tag: String): JsonObject = json(File(content, "i18n/$tag.json")).jsonObject

    @Test fun `L10N-06 언어 목록이 콘텐츠·리소스·locales_config·Gradle에서 같다`() {
        val expected = tags.toSet()

        val packs = File(content, "i18n").listFiles().orEmpty().map { it.nameWithoutExtension }.toSet()
        assertEquals(expected, packs, "assets/content/i18n/*.json")

        val res = File("src/main/res").listFiles().orEmpty()
            .filter { it.isDirectory && File(it, "strings.xml").isFile }
            .map { if (it.name == "values") "en" else it.name.removePrefix("values-").replace("-r", "-") }.toSet()
        assertEquals(expected, res, "res/values-*/strings.xml")

        val doc = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(File("src/main/res/xml/locales_config.xml"))
        val nodes = doc.getElementsByTagName("locale")
        val config = (0 until nodes.length).map { nodes.item(it).attributes.getNamedItem("android:name").nodeValue }.toSet()
        assertEquals(expected, config, "res/xml/locales_config.xml")

        val gradleLine = File("build.gradle.kts").readLines().first { it.contains("val supportedLocales") }
        val gradle = Regex("\"([^\"]+)\"").findAll(gradleLine).map { it.groupValues[1].replace("-r", "-") }.toSet()
        assertEquals(expected, gradle, "app/build.gradle.kts supportedLocales")
    }

    @Test fun `L10N-06 언어 이름과 뜻 언어가 올바르다`() {
        languages.forEach { lang ->
            val o = lang.jsonObject
            val tag = o.getValue("tag").jsonPrimitive.content
            assertTrue(o.getValue("nativeName").jsonPrimitive.content.isNotBlank(), "$tag nativeName")
            assertTrue(o.getValue("englishName").jsonPrimitive.content.isNotBlank(), "$tag englishName")
            o["meaningFrom"]?.let { assertTrue(it.jsonPrimitive.content in tags, "$tag meaningFrom") }
        }
    }

    @Test fun `L10N-05 모든 언어 팩에 카테고리 이름이 다 있다`() {
        tags.forEach { tag ->
            val titles = pack(tag).getValue("categories").jsonObject
            assertEquals(categoryIds.toSet(), titles.keys, "$tag categories")
            titles.forEach { (id, v) -> assertTrue(v.jsonPrimitive.content.isNotBlank(), "$tag category $id") }
        }
    }

    @Test fun `L10N-05 모든 카드의 설명이 있고, 뜻은 뜻을 보여주는 언어에 있다`() {
        tags.forEach { tag ->
            val ownMeanings = languages.first { it.jsonObject.getValue("tag").jsonPrimitive.content == tag }
                .jsonObject["meaningFrom"] == null
            val texts = pack(tag).getValue("signs").jsonObject
            assertEquals(signIds.toSet(), texts.keys, "$tag signs")
            texts.forEach { (id, v) ->
                val o = v.jsonObject
                assertTrue(o["note"]?.jsonPrimitive?.content?.isNotBlank() == true, "$tag $id note")
                if (ownMeanings) assertTrue(o["meaning"]?.jsonPrimitive?.content?.isNotBlank() == true, "$tag $id meaning")
            }
        }
    }

    @Test fun `L10N-05 사진 번역 사전이 모든 언어에 다 있고 어순에 word가 있다`() {
        assertEquals(73, glossWords.size, "glossary size (PRD §4.18)")
        tags.forEach { tag ->
            val gloss = pack(tag).getValue("gloss").jsonObject
            val words = gloss.getValue("words").jsonObject
            assertEquals(glossWords, words.keys, "$tag gloss words")
            words.forEach { (k, v) -> assertTrue(v.jsonPrimitive.content.isNotBlank(), "$tag gloss $k") }
            assertTrue("{word}" in gloss.getValue("pattern").jsonPrimitive.content, "$tag gloss pattern")
        }
    }

    @Test fun `L10N-13 일본어·중국어 콘텐츠는 전각 문장부호를 쓴다`() {
        listOf("ja", "zh-CN").forEach { tag ->
            val bad = CjkPunctuation.halfWidthNextToCjk(File(content, "i18n/$tag.json").readText())
            assertTrue(bad.isEmpty(), "$tag uses half-width punctuation next to CJK text (use ，！？：（）): ${bad.take(5)}")
        }
    }

    @Test fun `L10N-07 콘텐츠 문구에도 ☆가 없다`() {
        File(content, "i18n").listFiles().orEmpty().forEach { f ->
            assertTrue('☆' !in f.readText(), "${f.name} still uses ☆ (use ♡)")
        }
    }

    @Test fun `외래어는 원어의 언어를 함께 적는다 (설계서 §12-3)`() {
        val loans = signs.getValue("signs").jsonArray.map { it.jsonObject }.filter { it["loanword"] is JsonObject }
        assertTrue(loans.isNotEmpty())
        loans.forEach { s ->
            val lw = s.getValue("loanword").jsonObject
            assertTrue(lw["language"]?.jsonPrimitive?.content?.isNotBlank() == true, "${s["id"]} loanword language")
        }
        val kape = loans.first { it.getValue("id").jsonPrimitive.content == "kape" }
        assertEquals("fr", kape.getValue("loanword").jsonObject.getValue("language").jsonPrimitive.content)
    }

}
