package com.ganpanchange.domain.service

import com.ganpanchange.domain.model.LanguageTag
import com.ganpanchange.domain.model.Sign
import com.ganpanchange.domain.port.RecognitionResult
import com.ganpanchange.domain.port.ScanImage
import com.ganpanchange.domain.port.TextRecognizer
import com.ganpanchange.domain.port.Translator
import com.ganpanchange.domain.scan.Romanizer
import com.ganpanchange.domain.scan.SignMatcher
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.first

/** One line of "Other text found": the Korean, its romanization, and a translation when there is one. */
data class OtherText(val text: String, val romanization: String, val translation: String?, val fromGlossary: Boolean)

sealed interface ScanReport {
    /** Nothing readable, or nothing Korean (FR-121). */
    data object NothingFound : ScanReport
    data class Found(val hits: List<Sign>, val maybe: List<Sign>, val others: List<OtherText>, val translated: Boolean) : ScanReport
}

/** Photo translate (FR-113~121): read → match cards → glossary → romanize → translate the rest. */
class ScanService(
    private val recognizer: TextRecognizer,
    private val translator: Translator,
    private val contentService: ContentService,
) {
    suspend fun translate(image: ScanImage, lang: LanguageTag): ScanReport {
        val lines = (recognizer.read(image) as? RecognitionResult.Lines)?.lines ?: return ScanReport.NothingFound
        val content = contentService.state.filterIsInstance<ContentState.Ready>().first().content
        val m = SignMatcher(content).match(lines, lang)
        if (m.isEmpty) return ScanReport.NothingFound
        val words = m.words
        // Glossary words already have a translation; the rest go to the on-device translator if it is there.
        val translations = if (words.isEmpty()) emptyMap() else translator.translate(words, lang)
        val others = m.glossed.map { OtherText(it.text, it.romanization, it.translation, fromGlossary = true) } +
            words.map { OtherText(it, Romanizer.romanize(it), translations[it], fromGlossary = false) }
        return ScanReport.Found(m.hits, m.maybe, others, translated = translations.isNotEmpty())
    }
}
