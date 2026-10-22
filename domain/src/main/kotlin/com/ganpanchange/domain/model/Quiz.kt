package com.ganpanchange.domain.model

/** The three question types (PRD §4.11): A sign → meaning, B meaning → word, C listen → word. */
enum class QuestionType(val key: String) {
    SIGN_TO_MEANING("a"), MEANING_TO_WORD("b"), LISTEN_TO_WORD("c");

    companion object { fun of(key: String): QuestionType? = entries.firstOrNull { it.key == key } }
}

/**
 * One question. Choices are card ids only; their text is picked in the current language when drawn,
 * so changing the UI language mid-quiz still shows the right words (design §12-2).
 */
data class Question(val sign: SignId, val type: QuestionType, val choices: List<SignId>) {
    val correctIndex: Int get() = choices.indexOf(sign)
}

/**
 * A quiz in progress (FR-77~85). [answer] = the choice picked for the current question, null until then.
 * [retry] = a "Retry mistakes" round: never saved and never a best score (design §12-1).
 */
data class QuizSession(
    val deck: DeckId,
    val questions: List<Question>,
    val index: Int = 0,
    val answer: Int? = null,
    val correct: Int = 0,
    val missed: List<SignId> = emptyList(),
    val retry: Boolean = false,
) {
    val current: Question get() = questions[index]
    val total: Int get() = questions.size
    val isLast: Boolean get() = index == questions.lastIndex
    /** Questions answered so far, counting the current one once it is answered. */
    val answered: Int get() = index + if (answer != null) 1 else 0

    /** Picks choice [i]; a second pick on the same question changes nothing (QSES-03). */
    fun answer(i: Int): QuizSession {
        if (answer != null || i !in current.choices.indices) return this
        val right = current.choices[i] == current.sign
        return copy(answer = i, correct = correct + if (right) 1 else 0, missed = if (right) missed else missed + current.sign)
    }

    /** Next question; before an answer, or on the last question, nothing changes (QSES-04). */
    fun next(): QuizSession = if (answer == null || isLast) this else copy(index = index + 1, answer = null)
}

/** Grade of a score (PRD §4.12): 100 / 80~99 / 50~79 / 0~49. */
enum class ScoreGrade {
    PERFECT, GREAT, GOOD, KEEP_PRACTICING;

    companion object {
        fun of(percent: Int): ScoreGrade = when {
            percent >= 100 -> PERFECT
            percent >= 80 -> GREAT
            percent >= 50 -> GOOD
            else -> KEEP_PRACTICING
        }

        /** Rounded percent, .5 up: 2/3 → 67, 5/8 → 63 (QSES-06). */
        fun percent(correct: Int, total: Int): Int = if (total == 0) 0 else (correct * 200 + total) / (2 * total)
    }
}

/** The end of a quiz. [newBest] = beat an earlier best of a normal round. */
data class QuizResult(
    val deck: DeckId,
    val total: Int,
    val correct: Int,
    val missed: List<SignId>,
    val newBest: Boolean,
    val retry: Boolean,
) {
    val percent: Int get() = ScoreGrade.percent(correct, total)
    val grade: ScoreGrade get() = ScoreGrade.of(percent)
}
