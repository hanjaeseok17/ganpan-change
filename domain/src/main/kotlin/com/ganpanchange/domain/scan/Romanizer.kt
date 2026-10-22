package com.ganpanchange.domain.scan

/**
 * Revised Romanization of Korean, syllable by syllable, with the commonest sound rules — the same as
 * prototype3 `romanize()` (FR-116, TC-ROM): a final consonant moves onto a following ㅇ; ㄹ+ㄹ / ㄹ+ㄴ is "ll";
 * ㅁ·ㅇ+ㄹ is "n". Other rules are known gaps kept on purpose (신라 → sinra).
 */
object Romanizer {
    private val INITIAL = listOf("g", "kk", "n", "d", "tt", "r", "m", "b", "pp", "s", "ss", "", "j", "jj", "ch", "k", "t", "p", "h")
    private val VOWEL = listOf("a", "ae", "ya", "yae", "eo", "e", "yeo", "ye", "o", "wa", "wae", "oe", "yo", "u", "wo", "we", "wi", "yu", "eu", "ui", "i")
    private val FINAL = listOf("", "k", "k", "k", "n", "n", "n", "t", "l", "k", "m", "l", "l", "l", "p", "l", "m", "p", "p", "t", "t", "ng", "t", "t", "k", "t", "p", "t")
    /** Final consonants that move onto a following ㅇ, and how they then sound. */
    private val MOVE = mapOf(1 to "g", 2 to "kk", 4 to "n", 7 to "d", 8 to "r", 16 to "m", 17 to "b", 19 to "s", 20 to "ss", 22 to "j", 23 to "ch", 24 to "k", 25 to "t", 26 to "p", 27 to "")

    private const val SILENT = 11     // initial ㅇ
    private const val RIEUL_I = 5     // initial ㄹ
    private const val NIEUN_I = 2     // initial ㄴ
    private const val RIEUL_F = 8     // final ㄹ
    private const val MIEUM_F = 16    // final ㅁ
    private const val IEUNG_F = 21    // final ㅇ

    private class Syllable(val i: Int, val v: Int, val f: Int)

    fun romanize(text: String): String {
        val parts: List<Any> = text.map { ch ->
            val c = ch.code - 0xAC00
            if (c in 0 until 11172) Syllable(c / 588, c % 588 / 28, c % 28) else ch
        }
        val out = StringBuilder()
        parts.forEachIndexed { n, part ->
            if (part !is Syllable) { out.append(part); return@forEachIndexed }
            val prev = parts.getOrNull(n - 1) as? Syllable
            val next = parts.getOrNull(n + 1) as? Syllable
            var initial = INITIAL[part.i]
            if (prev != null) {
                val moved = MOVE[prev.f]
                when {
                    part.i == SILENT && moved != null -> initial = moved
                    (part.i == RIEUL_I || part.i == NIEUN_I) && prev.f == RIEUL_F -> initial = "l"
                    part.i == RIEUL_I && (prev.f == MIEUM_F || prev.f == IEUNG_F) -> initial = "n"
                }
            }
            val final = if (next != null && next.i == SILENT && MOVE[part.f] != null) "" else FINAL[part.f]
            out.append(initial).append(VOWEL[part.v]).append(final)
        }
        return out.toString()
    }
}
