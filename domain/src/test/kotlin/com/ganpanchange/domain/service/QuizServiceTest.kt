package com.ganpanchange.domain.service

import com.ganpanchange.domain.fake.FakeContentSource
import com.ganpanchange.domain.fake.FakePhotoCatalog
import com.ganpanchange.domain.fake.FakeSpeaker
import com.ganpanchange.domain.fake.FakeUserDataStore
import com.ganpanchange.domain.fake.testContent
import com.ganpanchange.domain.model.BestScore
import com.ganpanchange.domain.model.CategoryId
import com.ganpanchange.domain.model.Content
import com.ganpanchange.domain.model.DeckId
import com.ganpanchange.domain.model.LanguageTag
import com.ganpanchange.domain.model.QuizSession
import com.ganpanchange.domain.model.SignId
import com.ganpanchange.domain.model.UserData
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** TC-QSES-08~24: best score, saving, resume, Quiz tab rows. */
class QuizServiceTest {

    private val en = LanguageTag.ENGLISH
    private val food = DeckId.Of(CategoryId("food"))
    private var content: Content = testContent {
        category("food") { repeat(10) { sign("f$it", korean = "음식$it") } }
        category("shop") { repeat(5) { sign("s$it", korean = "가게$it") } }
    }
    private val store = FakeUserDataStore()
    private var now = 1_000L

    private suspend fun service(): QuizService {
        val cs = ContentService(FakeContentSource.of(content), FakePhotoCatalog())
        cs.load()
        return QuizService(cs, store, FakeSpeaker(), Random(5), { now })
    }

    private suspend fun QuizService.ready(deck: DeckId = food) = assertIs<QuizStart.Ready>(start(deck, en)).session

    /** Answers every question, right for the first [right] ones, then returns the result. */
    private suspend fun QuizService.play(s0: QuizSession, right: Int): com.ganpanchange.domain.model.QuizResult {
        var s = s0
        while (true) {
            val q = s.current
            val pick = if (s.index < right) q.correctIndex else (q.correctIndex + 1) % q.choices.size
            s = answer(s, pick)
            when (val step = next(s)) {
                is QuizStep.Next -> s = step.session
                is QuizStep.Finished -> return step.result
            }
        }
    }

    @Test fun `QSES-08 기록 없이 80%면 best 저장, newBest 아님`() = runTest {
        val svc = service()
        val r = svc.play(svc.ready(), right = 8)
        assertEquals(80, r.percent)
        assertFalse(r.newBest)
        assertEquals(BestScore(80, 1_000L), store.current.best[food])
    }

    @Test fun `QSES-09 이전 70에서 80이면 newBest, 날짜 갱신`() = runTest {
        store.update { UserData(best = mapOf(food to BestScore(70, 1L))) }
        val svc = service()
        val r = svc.play(svc.ready(), right = 8)
        assertTrue(r.newBest)
        assertEquals(BestScore(80, 1_000L), store.current.best[food])
    }

    @Test fun `QSES-10·11 같거나 낮으면 기록 그대로`() = runTest {
        store.update { UserData(best = mapOf(food to BestScore(80, 1L))) }
        val svc = service()
        assertFalse(svc.play(svc.ready(), right = 8).newBest)
        assertEquals(BestScore(80, 1L), store.current.best[food])
        svc.play(svc.ready(), right = 6)
        assertEquals(BestScore(80, 1L), store.current.best[food])
    }

    @Test fun `QSES-12 Retry 회차는 100%여도 기록과 저장에 영향 없음`() = runTest {
        store.update { UserData(best = mapOf(food to BestScore(50, 1L))) }
        val svc = service()
        val retry = assertIs<QuizStart.Ready>(svc.startRetry(food, listOf(SignId("f1"), SignId("f2")), en)).session
        val r = svc.play(retry, right = 2)
        assertEquals(100, r.percent)
        assertFalse(r.newBest)
        assertEquals(BestScore(50, 1L), store.current.best[food])
        assertTrue(store.current.quizzes.isEmpty())
    }

    @Test fun `QSES-13·15 답할 때마다 저장, 3문제 답하고 나가면 kept`() = runTest {
        val svc = service()
        var s = svc.ready()
        repeat(3) { i ->
            s = svc.answer(s, 0)
            assertEquals(i + 1, store.current.quizzes[food]?.answered)
            if (i < 2) s = (svc.next(s) as QuizStep.Next).session
        }
        assertTrue(svc.quit(s))
        assertEquals(3, store.current.quizzes[food]?.answered)
    }

    @Test fun `QSES-14 첫 답 전에 나가면 저장 없음`() = runTest {
        val svc = service()
        assertFalse(svc.quit(svc.ready()))
        assertTrue(store.current.quizzes.isEmpty())
    }

    @Test fun `QSES-16 Retry 중 나가면 저장 없음`() = runTest {
        val svc = service()
        val retry = assertIs<QuizStart.Ready>(svc.startRetry(food, listOf(SignId("f1")), en)).session
        assertFalse(svc.quit(svc.answer(retry, 0)))
        assertTrue(store.current.quizzes.isEmpty())
    }

    @Test fun `QSES-17 완주하면 저장 삭제`() = runTest {
        val svc = service()
        svc.play(svc.ready(), right = 5)
        assertNull(store.current.quizzes[food])
    }

    @Test fun `QSES-18·19 저장이 있으면 AskResume, 이어서 풀면 같은 문제와 답 상태`() = runTest {
        val svc = service()
        var s = svc.ready()
        s = svc.answer(s, s.current.correctIndex)
        s = (svc.next(s) as QuizStep.Next).session
        s = svc.answer(s, (s.current.correctIndex + 1) % s.current.choices.size)
        svc.quit(s)
        assertEquals(QuizStart.AskResume(answered = 2, total = 10, correct = 1), svc.start(food, en))
        assertEquals(s, svc.resume(food))
    }

    @Test fun `QSES-20 처음부터면 저장 삭제, 새 문제`() = runTest {
        val svc = service()
        svc.quit(svc.answer(svc.ready(), 0))
        val again = assertIs<QuizStart.Ready>(svc.startOver(food, en)).session
        assertEquals(0, again.answered)
        assertTrue(store.current.quizzes.isEmpty())
    }

    @Test fun `QSES-21 저장된 문제의 카드가 데이터에서 사라지면 무시하고 새로 시작`() = runTest {
        val svc = service()
        val s = svc.answer(svc.ready(), 0)
        svc.quit(s)
        val gone = s.questions.first().sign
        content = content.copy(signs = content.signs.filter { it.id != gone })
        val svc2 = service()
        assertIs<QuizStart.Ready>(svc2.start(food, en))
        assertTrue(store.current.quizzes.isEmpty())
    }

    @Test fun `QSES-23 Quiz 탭 줄 - 멈춘 위치와 최고 기록`() = runTest {
        store.update { UserData(best = mapOf(food to BestScore(80, 7L))) }
        val svc = service()
        var s = svc.ready()
        repeat(4) { i -> s = svc.answer(s, 0); if (i < 3) s = (svc.next(s) as QuizStep.Next).session }
        svc.quit(s)
        val row = svc.home().first().first { it.deck == food }
        assertEquals(4 to 10, row.paused)
        assertEquals(BestScore(80, 7L), row.best)
    }

    @Test fun `QSES-24 저장 0장이면 Saved 퀴즈 불가, 탭 줄은 0장으로 보인다`() = runTest {
        val svc = service()
        assertEquals(QuizStart.Unavailable, svc.start(DeckId.Saved, en))
        val rows = svc.home().first()
        assertEquals(listOf(DeckId.All, food, DeckId.Of(CategoryId("shop")), DeckId.Saved), rows.map { it.deck })
        assertEquals(0, rows.last().count)
    }
}
