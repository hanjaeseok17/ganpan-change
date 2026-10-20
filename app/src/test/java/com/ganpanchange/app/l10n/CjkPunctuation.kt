package com.ganpanchange.app.l10n

/**
 * Japanese and Chinese UI text uses full-width punctuation (，！？：（）), as apps in those languages do
 * (docs/IMPLEMENTATION_DESIGN.md §8.5, TC-L10N-13). Half-width , ! ? : ( ) right next to kana, kanji/hanzi
 * or Hangul looks like a typo to native readers.
 */
object CjkPunctuation {
    private const val CJK = """[぀-ヿ一-鿿가-힣]"""
    private val HALF_WIDTH_NEXT_TO_CJK = Regex("""$CJK[,!?:()]|[,!?:()]$CJK""")

    /** The offending snippets, e.g. ["张,共", "啦!"]. Empty = all good. */
    fun halfWidthNextToCjk(text: String): List<String> =
        HALF_WIDTH_NEXT_TO_CJK.findAll(text).map { it.value }.toList()
}
