package com.ganpanchange.domain.scan

import com.ganpanchange.domain.model.CategoryId
import com.ganpanchange.domain.model.Content
import com.ganpanchange.domain.model.LanguageTag
import com.ganpanchange.domain.model.Sign
import com.ganpanchange.domain.model.StyleType
import com.ganpanchange.domain.text.TextResolver
import java.text.Normalizer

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

        // Brands (GS25, 스타벅스) and Latin-only cards (ATM, KTX) are looked for in every line, Hangul or not.
        // A card word inside a brand name is part of the name (마트 in 이마트24), not a sign of its own.
        val brands = brandHits(lines)
        val hits = (
            longest(content.signs.filter { flat.contains(key(it)) })
                .filterNot { h -> brands.any { b -> b.name != null && b.sign != h && b.alias.contains(key(h)) } } +
                brands.map { it.sign }
            ).distinct()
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

        // A shop name is shown by its card only: 명륜진사갈비 -> 갈비, GS25 / 교촌치킨 -> 편의점 / 치킨 (names are not read).
        val shown = glossed.filterNot { g ->
            hits.any { key(it) == g.part } ||
                brands.any { b -> b.name != null && g.text.replace(" ", "").uppercase().contains(b.alias) }
        }
        return ScanMatch(hits, maybe, shown.distinctBy { it.text }.take(MAX_GLOSSED), words)
    }

    private data class BrandHit(val name: String?, val sign: Sign, val alias: String)

    /**
     * Brands from the content (Latin aliases as whole words, so CU is not CUP; Hangul aliases anywhere) and the cards
     * written without Hangul (ATM, KTX, 1+1). The longer alias wins (이마트24 over 이마트). Same as prototype3 brandHits().
     */
    private fun brandHits(lines: List<String>): List<BrandHit> {
        // Accents are dropped (OCR reads GOOBNE as Goobňe); Hangul is precomposed again after NFD.
        val raw = Normalizer.normalize(Normalizer.normalize(lines.joinToString(" "), Normalizer.Form.NFD).replace(ACCENT, ""), Normalizer.Form.NFC)
        val compact = raw.replace(NOT_LETTER, "").uppercase()
        val tokens = raw.uppercase().split(TOKEN_SPLIT).filter { it.isNotEmpty() }
        val words = buildSet { for (i in tokens.indices) for (n in 1..3) if (i + n <= tokens.size) add(tokens.subList(i, i + n).joinToString("")) }
        // A long Latin alias may sit inside a word with a stray letter from the logo (eGONG CHA); short ones (CU) must be whole.
        val latin = { a: String -> a in words || (a.length >= 5 && words.any { it.contains(a) }) }
        val found = content.brands.mapNotNull { b ->
            val sign = content.sign(b.sign) ?: return@mapNotNull null
            val alias = b.aliases.firstOrNull { a -> if (HANGUL.containsMatchIn(a)) compact.contains(a.uppercase()) else latin(a.uppercase()) }
            alias?.let { BrandHit(b.name, sign, it.uppercase()) }
        } + content.signs.filter { !HANGUL.containsMatchIn(it.korean) }.mapNotNull { s ->
            val k = s.korean.uppercase()
            val seen = if (LATIN_WORD.matches(k)) k in words else raw.replace(" ", "").contains(s.korean)
            if (seen) BrandHit(null, s, k) else null
        }
        return found.filter { f -> found.none { o -> o !== f && o.alias.length > f.alias.length && o.alias.contains(f.alias) } }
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
        val NOT_LETTER = Regex("[^가-힣0-9A-Za-z]")
        val TOKEN_SPLIT = Regex("[^A-Z0-9가-힣]+")
        val LATIN_WORD = Regex("^[A-Z0-9]+$")
        val ACCENT = Regex("\\p{Mn}")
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
