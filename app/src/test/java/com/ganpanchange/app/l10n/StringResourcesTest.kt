package com.ganpanchange.app.l10n

import org.w3c.dom.Element
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

/**
 * UI strings in every language match the English source (TC-L10N-01..04, 07).
 * Adding a language = adding a values-xx folder; these tests list everything it is missing.
 */
class StringResourcesTest {

    private val res = File("src/main/res")
    private val source = ResFile.read(File(res, "values/strings.xml"))
    private val localized: Map<String, ResFile> = res.listFiles().orEmpty()
        .filter { it.isDirectory && it.name.startsWith("values-") && File(it, "strings.xml").isFile }
        .associate { it.name.removePrefix("values-") to ResFile.read(File(it, "strings.xml")) }

    /** CLDR plural categories each language needs (es also has "many" for 1 000 000). */
    private val pluralCategories = mapOf(
        "en" to setOf("one", "other"), "ko" to setOf("other"), "es" to setOf("one", "many", "other"),
        "ja" to setOf("other"), "zh-rCN" to setOf("other"),
    )

    @Test fun `지원 언어 폴더가 모두 있다`() {
        assertEquals(setOf("ko", "es", "ja", "zh-rCN"), localized.keys)
    }

    @Test fun `L10N-01 영어의 모든 키가 모든 언어에 있다`() {
        val keys = source.translatableKeys()
        localized.forEach { (lang, file) ->
            val missing = keys - file.allKeys()
            assertTrue(missing.isEmpty(), "values-$lang is missing $missing")
            val extra = file.allKeys() - keys
            assertTrue(extra.isEmpty(), "values-$lang has keys that English does not: $extra")
        }
    }

    @Test fun `L10N-01 번역하지 않는 키는 다른 언어에 넣지 않는다`() {
        localized.forEach { (lang, file) ->
            val wrong = file.allKeys() intersect source.untranslatableKeys()
            assertTrue(wrong.isEmpty(), "values-$lang overrides translatable=false keys $wrong")
        }
    }

    @Test fun `L10N-02 같은 키의 인자가 모든 언어에서 같다`() {
        localized.forEach { (lang, file) ->
            file.texts().forEach { (key, texts) ->
                val expected = source.texts().getValue(key).flatMap(::placeholders).toSet()
                texts.forEach { text ->
                    assertEquals(expected, placeholders(text).toSet(), "values-$lang $key: \"$text\"")
                }
            }
        }
    }

    @Test fun `L10N-03 복수형은 그 언어에 필요한 수량을 모두 가진다`() {
        val all = localized + ("en" to source)
        all.forEach { (lang, file) ->
            file.plurals.forEach { (key, items) ->
                assertEquals(pluralCategories.getValue(lang), items.keys, "$lang plurals $key")
            }
        }
    }

    @Test fun `L10N-04 빈 문구, 앞뒤 공백, 이스케이프 안 된 따옴표가 없다`() {
        (localized + ("en" to source)).forEach { (lang, file) ->
            file.rawTexts().forEach { (key, raw) -> assertValidText("$lang $key", raw) }
        }
    }

    @Test fun `L10N-04 검사 자체 - 큰따옴표로 감싼 문구의 ' 는 허용하고, 그 밖의 ' 는 잡는다`() {
        assertValidText("quoted", "\"Couldn't load signs\"")
        assertValidText("escaped", "Couldn\\'t load signs")
        assertFailsWith<AssertionError> { assertValidText("bare", "Couldn't load signs") }
        assertFailsWith<AssertionError> { assertValidText("empty", "\"\"") }
    }

    /** Android string rules: an apostrophe must be escaped (\') unless the whole text is in double quotes. */
    private fun assertValidText(name: String, raw: String) {
        val quoted = raw.length >= 2 && raw.startsWith('"') && raw.endsWith('"')
        val text = if (quoted) raw.substring(1, raw.length - 1) else raw
        assertTrue(text.isNotBlank(), "$name is empty")
        assertEquals(text.trim(), text, "$name has leading/trailing spaces")
        if (!quoted) assertTrue(!Regex("""(?<!\\)'""").containsMatchIn(raw), "$name: escape ' as \\' (or quote the whole text)")
    }

    @Test fun `L10N-13 일본어·중국어 UI 문구는 전각 문장부호를 쓴다`() {
        listOf("ja", "zh-rCN").forEach { lang ->
            localized.getValue(lang).rawTexts().forEach { (key, raw) ->
                val bad = CjkPunctuation.halfWidthNextToCjk(raw)
                assertTrue(bad.isEmpty(), "values-$lang $key: half-width punctuation $bad (use ，！？：（）)")
            }
        }
    }

    @Test fun `L10N-13 검사 자체 - 반각은 잡고 전각과 숫자 사이는 통과`() {
        assertEquals(listOf("张,"), CjkPunctuation.halfWidthNextToCjk("第4张,共10张"))
        assertEquals(listOf("た!"), CjkPunctuation.halfWidthNextToCjk("見ました!"))
        assertEquals(emptyList(), CjkPunctuation.halfWidthNextToCjk("第4张，共10张！（答对1题）9:00"))
    }

    @Test fun `L10N-07 저장 아이콘은 ♡이고 ☆는 쓰지 않는다`() {
        (localized + ("en" to source)).forEach { (lang, file) ->
            file.rawTexts().forEach { (key, raw) -> assertTrue('☆' !in raw, "$lang $key still uses ☆ (use ♡)") }
        }
    }

    private fun placeholders(text: String): List<String> =
        Regex("""%(\d+\$)?[sd]""").findAll(text).map { it.value }.toList()

    /** One strings.xml: plain strings and plurals. */
    private class ResFile(
        val strings: Map<String, String>,
        val untranslatable: Set<String>,
        val plurals: Map<String, Map<String, String>>,
    ) {
        fun allKeys() = strings.keys + plurals.keys
        fun translatableKeys() = allKeys() - untranslatable
        fun untranslatableKeys() = untranslatable
        fun texts(): Map<String, List<String>> =
            strings.mapValues { listOf(it.value) } + plurals.mapValues { it.value.values.toList() }
        fun rawTexts(): List<Pair<String, String>> =
            strings.map { it.key to it.value } + plurals.flatMap { (k, v) -> v.values.map { k to it } }

        companion object {
            fun read(file: File): ResFile {
                val doc = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(file)
                val strings = mutableMapOf<String, String>()
                val untranslatable = mutableSetOf<String>()
                val nodes = doc.getElementsByTagName("string")
                for (i in 0 until nodes.length) {
                    val e = nodes.item(i) as Element
                    strings[e.getAttribute("name")] = e.textContent
                    if (e.getAttribute("translatable") == "false") untranslatable += e.getAttribute("name")
                }
                val plurals = mutableMapOf<String, Map<String, String>>()
                val pluralNodes = doc.getElementsByTagName("plurals")
                for (i in 0 until pluralNodes.length) {
                    val p = pluralNodes.item(i) as Element
                    val items = p.getElementsByTagName("item")
                    plurals[p.getAttribute("name")] = (0 until items.length).associate {
                        val item = items.item(it) as Element
                        item.getAttribute("quantity") to item.textContent
                    }
                }
                return ResFile(strings, untranslatable, plurals)
            }
        }
    }
}
