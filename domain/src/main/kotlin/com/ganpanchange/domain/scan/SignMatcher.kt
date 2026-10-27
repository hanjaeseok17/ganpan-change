package com.ganpanchange.domain.scan

import com.ganpanchange.domain.model.CategoryId
import com.ganpanchange.domain.model.Content
import com.ganpanchange.domain.model.LanguageTag
import com.ganpanchange.domain.model.Sign
import com.ganpanchange.domain.model.StyleType
import com.ganpanchange.domain.text.TextResolver

/** A word explained by the sign glossary: 광양시장 → "Gwangyang Market" (FR-120). */
data class Glossed(val text: String, val part: String, val translation: String, val romanization: String)

/** What a photo's text matched (FR-114~121): cards, likely cards, glossary words, other everyday words. */
data class ScanMatch(val hits: List<Sign>, val maybe: List<Sign>, val glossed: List<Glossed>, val words: List<String>) {
    val isEmpty: Boolean get() = hits.isEmpty() && maybe.isEmpty() && glossed.isEmpty() && words.isEmpty()
}

/**
 * Finds cards and sign words in recognised text — the same steps and limits as prototype3 `scanMatch()`
 * (design §4.4, TC-SCAN): exact matches with the longer card winning, one-letter-off suggestions for words of
 * four syllables or more (never for landmarks, which are names), up to four glossary words, and up to three
 * other everyday words only when no card was found.
 */
class SignMatcher(private val content: Content) {

    fun match(lines: List<String>, lang: LanguageTag): ScanMatch {
        val clean = lines.map { it.replace(NOT_WORD, " ").replace(SPACES, " ").trim() }.filter { HANGUL.containsMatchIn(it) }
        val all = clean.joinToString(" ")
        val flat = all.replace(" ", "")

        val hits = longest(content.signs.filter { flat.contains(key(it)) })
        val maybe = longest(
            content.signs.filter { it !in hits && it.category != LANDMARKS && key(it).length >= 4 && near(key(it), flat) },
        ).filter { s -> hits.none { h -> key(h).contains(key(s)) || (key(h).length == key(s).length && near(key(s), key(h))) } }

        val glossary = SignGlossary(content, lang)
        val known = { w: String -> hits.any { key(it) == w } }
        val glossed = mutableListOf<Glossed>()
        // One sign is often read in pieces (명륜 / 진사갈비), so a word may join the one before it, even across lines.
        val tokens = clean.flatMap { line -> line.split(" ").filter { HANGUL_WORD.matches(it) } }
        run {
            tokens.forEachIndexed { i, w ->
                val g = glossary.of(w) ?: return@forEachIndexed
                // A name read apart from its sign word is joined back: 광양 시장 → 광양시장, 명륜 진사갈비 → 명륜진사갈비.
                // The joined name is still at most four syllables (SignGlossary.of), so unrelated words stay apart.
                if (i > 0 && glossary.of(tokens[i - 1]) == null && tokens[i - 1].length <= 4) {
                    val joined = glossary.of(tokens[i - 1] + w)
                    if (joined != null) {
                        glossed += Glossed("${tokens[i - 1]} $w", joined.part, joined.translation, joined.romanization)
                        return@forEachIndexed
                    }
                }
                if (known(w)) return@forEachIndexed
                glossed += Glossed(w, g.part, g.translation, g.romanization)
            }
        }

        // Other words are mostly OCR noise once a card was found; otherwise everyday-syllable words only.
        val words = if (hits.isNotEmpty() || maybe.isNotEmpty()) emptyList() else
            all.split(" ").filter { WORD_2_8.matches(it) && CommonHangul.isCommon(it) }.distinct()
                .filter { w -> glossed.none { it.text.replace(" ", "").contains(w) } }
                .take(MAX_WORDS)

        return ScanMatch(hits, maybe, glossed.distinctBy { it.text }.take(MAX_GLOSSED), words)
    }

    private fun key(s: Sign) = s.korean.replace(" ", "")

    /** A longer card word wins over a shorter one inside it (셀프 사진관 over 사진관). */
    private fun longest(list: List<Sign>) = list.filter { h -> list.none { o -> o !== h && key(o).contains(key(h)) } }

    /** [k] appears in [t] with at most one different letter. */
    private fun near(k: String, t: String): Boolean {
        for (i in 0..t.length - k.length) {
            var d = 0
            for (j in k.indices) {
                if (k[j] != t[i + j]) d++
                if (d >= 2) break
            }
            if (d < 2) return true
        }
        return false
    }

    private companion object {
        val NOT_WORD = Regex("[^가-힣0-9A-Za-z ]+")
        val SPACES = Regex("\\s+")
        val HANGUL = Regex("[가-힣]")
        val HANGUL_WORD = Regex("^[가-힣]+$")
        val WORD_2_8 = Regex("^[가-힣]{2,8}$")
        val LANDMARKS = CategoryId("landmarks")
        const val MAX_WORDS = 3
        const val MAX_GLOSSED = 4
    }
}

/**
 * The sign-word glossary of one UI language (content pack `gloss`, English when missing), plus the shop-sign cards:
 * a name in front of a storefront card word is a shop name (명륜진사갈비). Only the card word is translated; the
 * name is romanized. Stickers and public signs (주의, 출구) are left out, so 미세먼지 주의 is not read as a name.
 */
class SignGlossary(content: Content, lang: LanguageTag) {
    private val pack = content.pack(lang)?.takeIf { it.glossWords.isNotEmpty() } ?: content.pack(LanguageTag.ENGLISH)
    private val words: Map<String, String> = run {
        val text = TextResolver(content)
        val shopCards = content.signs.filter { it.style.type == StyleType.STOREFRONT || it.style.type == StyleType.VERTICAL }
            .associate { it.korean.replace(" ", "") to text.meaning(it.id, lang) }
        shopCards + pack?.glossWords.orEmpty()   // the glossary wording wins where both have the word
    }
    private val pattern: String = pack?.glossPattern ?: "{name} {word}"

    data class Entry(val name: String, val part: String, val translation: String, val romanization: String)

    /**
     * [w] ends in a glossary word: the longest one wins. The name before it may be at most four syllables of
     * everyday Hangul, and a one-letter word (역, 궁) needs a name of two or more (서울역, not noise).
     */
    fun of(w: String): Entry? {
        val part = words.keys.filter { w.endsWith(it) }.maxByOrNull { it.length } ?: return null
        val name = w.dropLast(part.length)
        if (name.length > 4 || (part.length == 1 && name.length < 2)) return null
        if (name.isNotEmpty() && !CommonHangul.isCommon(name)) return null
        val word = words.getValue(part)
        val roman = Romanizer.romanize(name).replaceFirstChar { it.uppercase() }
        val translation = if (name.isEmpty()) word else pattern.replace("{name}", roman).replace("{word}", word)
        return Entry(name, part, translation, Romanizer.romanize(w))
    }
}
