package com.ganpanchange.app.adapter.content

import com.ganpanchange.domain.content.ContentValidator
import com.ganpanchange.domain.content.RawBrand
import com.ganpanchange.domain.content.RawCategory
import com.ganpanchange.domain.content.RawContent
import com.ganpanchange.domain.content.RawLanguage
import com.ganpanchange.domain.content.RawLoanword
import com.ganpanchange.domain.content.RawPack
import com.ganpanchange.domain.content.RawSign
import com.ganpanchange.domain.content.RawStyle
import com.ganpanchange.domain.port.ContentLoad
import com.ganpanchange.domain.port.ContentSource
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import java.io.IOException

/**
 * Reads assets/content (signs.json, languages.json, i18n/<tag>.json), maps the JSON to [RawContent]
 * and lets [ContentValidator] decide what is usable (docs/IMPLEMENTATION_DESIGN.md §5, §7).
 * Main-safe: file work runs on [io] (rule D6). Never throws (rule C4).
 */
class AssetContentSource(
    private val assets: AssetLister,
    private val io: CoroutineDispatcher,
    private val validator: ContentValidator = ContentValidator(),
) : ContentSource {

    private val json = Json { ignoreUnknownKeys = true }

    override suspend fun load(): ContentLoad = withContext(io) {
        try {
            val signs = json.decodeFromString<SignsFileDto>(require("$DIR/signs.json"))
            val languages = json.decodeFromString<List<LanguageDto>>(require("$DIR/languages.json"))
            // The tag becomes part of a file path: only well-formed BCP-47 tags ("ko", "zh-CN") are read.
            val packs = languages.mapNotNull { it.tag }.filter { LANGUAGE_TAG.matches(it) }.distinct().mapNotNull { tag ->
                assets.read("$DIR/i18n/$tag.json")?.let { json.decodeFromString<PackDto>(it) }
                    // the file name decides the language; a pack whose tag disagrees is left out
                    ?.takeIf { it.tag == tag }
            }
            validator.validate(RawContent(signs.categories.map { it.raw() }, signs.signs.map { it.raw() }, languages.map { it.raw() }, packs.map { it.raw() }, signs.brands.map { RawBrand(it.name, it.sign, it.aliases) }))
        } catch (e: SerializationException) {
            ContentLoad.Failed("Broken content JSON: ${e.message}")
        } catch (e: IllegalArgumentException) {
            ContentLoad.Failed("Broken content JSON: ${e.message}")
        } catch (e: IOException) {
            ContentLoad.Failed("Cannot read content: ${e.message}")
        }
    }

    private fun require(path: String): String = assets.read(path) ?: throw IOException("missing $path")

    private fun CategoryDto.raw() = RawCategory(id, order)
    private fun SignDto.raw() = RawSign(
        id, korean, pronunciation, romanization, category,
        loanword?.let { RawLoanword(it.word, it.language) },
        style?.let { RawStyle(it.type, it.background, it.foreground, it.border, it.icon, it.shape, it.subText) },
        photoFocus,
    )
    private fun LanguageDto.raw() = RawLanguage(tag, nativeName, englishName, meaningFrom)
    private fun PackDto.raw() = RawPack(
        tag = tag,
        categories = categories,
        meanings = signs.mapNotNull { (id, t) -> t.meaning?.let { id to it } }.toMap(),
        notes = signs.mapNotNull { (id, t) -> t.note?.let { id to it } }.toMap(),
        glossWords = gloss?.words.orEmpty(),
        glossPattern = gloss?.pattern,
    )

    private companion object {
        const val DIR = "content"
        val LANGUAGE_TAG = Regex("^[A-Za-z]{2,3}(-[A-Za-z0-9]{2,8})*$")
    }
}
