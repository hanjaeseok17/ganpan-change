package com.ganpanchange.domain.policy

import com.ganpanchange.domain.model.Content
import com.ganpanchange.domain.model.DeckId
import com.ganpanchange.domain.model.LanguageTag
import com.ganpanchange.domain.model.Question
import com.ganpanchange.domain.model.QuestionType
import com.ganpanchange.domain.model.QuizSession
import com.ganpanchange.domain.model.SignId
import com.ganpanchange.domain.text.TextResolver
import kotlin.random.Random

/** Builds a quiz the same way prototype3 does (design §4.4 QuizGenerator, FR-71~76). All shuffles use [random]. */
class QuizGenerator(private val random: Random) {

    /**
     * Up to [MAX_QUESTIONS] questions from [pool] (no card twice). Types A·B·C come round in shuffled
     * turns so they appear evenly; C needs a voice, so a card [canSpeak] rejects becomes B.
     */
    fun generate(
        content: Content,
        deck: DeckId,
        pool: List<SignId>,
        lang: LanguageTag,
        canSpeak: (SignId) -> Boolean,
        retry: Boolean = false,
    ): QuizSession {
        val cards = pool.distinct().filter { content.sign(it) != null }.shuffled(random).take(MAX_QUESTIONS)
        val anySound = cards.any(canSpeak)
        val kinds = if (anySound) QuestionType.entries.toList() else listOf(QuestionType.SIGN_TO_MEANING, QuestionType.MEANING_TO_WORD)
        val types = generateSequence { kinds.shuffled(random) }.flatten().take(cards.size).toList()
        val text = TextResolver(content)
        val questions = cards.mapIndexed { i, id ->
            val type = if (types[i] == QuestionType.LISTEN_TO_WORD && !canSpeak(id)) QuestionType.MEANING_TO_WORD else types[i]
            Question(id, type, choices(content, text, id, type, lang))
        }
        return QuizSession(deck, questions, retry = retry)
    }

    /**
     * The answer plus up to three wrong cards: same category first. No two choices read the same, and no wrong
     * card means the same as the answer: in Chinese 할인 and 세일 are both 打折, so "打折 → which word?" would
     * have had two right choices.
     */
    private fun choices(content: Content, text: TextResolver, answer: SignId, type: QuestionType, lang: LanguageTag): List<SignId> {
        fun meaning(id: SignId): String = text.meaning(id, lang).trim().lowercase()
        fun word(id: SignId): String = content.sign(id)?.korean.orEmpty()
        val category = content.sign(answer)?.category
        val others = content.signs.filter { it.id != answer }
        val candidates = others.filter { it.category == category }.shuffled(random) + others.filter { it.category != category }.shuffled(random)
        val meanings = mutableSetOf(meaning(answer))
        val words = mutableSetOf(word(answer))
        val wrong = mutableListOf<SignId>()
        for (s in candidates) {
            if (wrong.size == WRONG_CHOICES) break
            if (meaning(s.id) in meanings || word(s.id) in words) continue
            meanings += meaning(s.id)
            words += word(s.id)
            wrong += s.id
        }
        return (wrong + answer).shuffled(random)
    }

    companion object {
        const val MAX_QUESTIONS = 10
        private const val WRONG_CHOICES = 3
    }
}
