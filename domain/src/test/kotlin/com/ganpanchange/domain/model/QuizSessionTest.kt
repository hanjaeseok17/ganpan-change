package com.ganpanchange.domain.model

import kotlin.test.Test
import kotlin.test.assertEquals

/** TC-QSES-01~07: answering, next, percent rounding, grades. */
class QuizSessionTest {

    private val a = SignId("a")
    private val b = SignId("b")
    private val c = SignId("c")
    private val s = QuizSession(
        DeckId.All,
        listOf(Question(a, QuestionType.SIGN_TO_MEANING, listOf(b, a, c)), Question(b, QuestionType.MEANING_TO_WORD, listOf(b, c))),
    )

    @Test fun `QSES-01 정답이면 correct+1`() {
        val r = s.answer(1)
        assertEquals(1, r.correct)
        assertEquals(emptyList(), r.missed)
    }

    @Test fun `QSES-02 오답이면 missed에 추가`() {
        val r = s.answer(0)
        assertEquals(0, r.correct)
        assertEquals(listOf(a), r.missed)
        assertEquals(1, r.current.correctIndex)
    }

    @Test fun `QSES-03 답한 뒤 다른 보기는 무시`() = assertEquals(s.answer(1), s.answer(1).answer(0))

    @Test fun `QSES-04 답하기 전 next는 무시, 답하면 다음 문제`() {
        assertEquals(s, s.next())
        val n = s.answer(1).next()
        assertEquals(1, n.index)
        assertEquals(null, n.answer)
        assertEquals(1, n.answered)
    }

    @Test fun `QSES-06 퍼센트는 0점5 올림`() {
        assertEquals(67, ScoreGrade.percent(2, 3))
        assertEquals(33, ScoreGrade.percent(1, 3))
        assertEquals(63, ScoreGrade.percent(5, 8))
        assertEquals(100, ScoreGrade.percent(10, 10))
    }

    @Test fun `QSES-07 등급 경계`() {
        assertEquals(
            listOf(ScoreGrade.PERFECT, ScoreGrade.GREAT, ScoreGrade.GREAT, ScoreGrade.GOOD, ScoreGrade.GOOD, ScoreGrade.KEEP_PRACTICING, ScoreGrade.KEEP_PRACTICING),
            listOf(100, 99, 80, 79, 50, 49, 0).map(ScoreGrade::of),
        )
    }
}
