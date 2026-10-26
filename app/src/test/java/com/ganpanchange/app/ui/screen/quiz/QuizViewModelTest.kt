package com.ganpanchange.app.ui.screen.quiz

import app.cash.turbine.test
import com.ganpanchange.app.testing.MainDispatcherRule
import com.ganpanchange.domain.fake.FakeContentSource
import com.ganpanchange.domain.fake.FakePhotoCatalog
import com.ganpanchange.domain.fake.FakeSpeaker
import com.ganpanchange.domain.fake.FakeUserDataStore
import com.ganpanchange.domain.fake.testContent
import com.ganpanchange.domain.model.CategoryId
import com.ganpanchange.domain.model.DeckId
import com.ganpanchange.domain.model.LanguageTag
import com.ganpanchange.domain.model.SignId
import com.ganpanchange.domain.service.ContentService
import com.ganpanchange.domain.service.QuizService
import com.ganpanchange.domain.service.SettingsService
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

/** TC-VM-05~07: quiz screen state, answering, finishing, resume and quit. */
class QuizViewModelTest {

    @get:Rule val main = MainDispatcherRule()

    private val food = DeckId.Of(CategoryId("food"))
    private val content = testContent { category("food") { repeat(4) { sign("f$it", korean = "음식$it") } } }
    private val store = FakeUserDataStore()
    private val speaker = FakeSpeaker(status = com.ganpanchange.domain.port.TtsStatus.MISSING)   // no type C: easier to read

    private suspend fun vm(retry: List<SignId>? = null): QuizViewModel {
        val cs = ContentService(FakeContentSource.of(content), FakePhotoCatalog())
        cs.load()
        val quiz = QuizService(cs, store, speaker, Random(2), { 10L })
        return QuizViewModel(food, retry, quiz, cs, speaker, SettingsService(store)).also { it.setLanguage(LanguageTag.ENGLISH) }
    }

    private fun QuizViewModel.playing() = assertIs<QuizUiState.Playing>(state.value)

    @Test fun `VM-05 시작하면 1번 문제, 보기, 진행률 0`() = runTest {
        val s = vm().playing()
        assertEquals(1, s.number)
        assertEquals(4, s.total)
        assertEquals(4, s.choices.size)
        assertEquals(0f, s.progress)
    }

    @Test fun `VM-06 답하면 진동 신호와 저장, 다음은 결과까지`() = runTest {
        val v = vm()
        v.effects.test {
            repeat(4) { i ->
                val s = v.playing()
                v.onAction(QuizAction.Answer(s.correctIndex))
                assertEquals(QuizEffect.Answered(correct = true), awaitItem())
                if (i == 0) assertEquals(1, store.current.quizzes[food]?.answered)
                v.onAction(QuizAction.Next)
            }
            val done = assertIs<QuizEffect.Finished>(awaitItem())
            assertEquals(4, done.result.correct)
            assertTrue(store.current.quizzes.isEmpty())
        }
    }

    @Test fun `VM-07 그만두기 - 답이 있으면 kept, 저장된 퀴즈는 다음에 DLG-04`() = runTest {
        val v = vm()
        v.effects.test {
            v.onAction(QuizAction.Answer(0)); awaitItem()
            v.onAction(QuizAction.RequestQuit)
            assertEquals(QuizEffect.AskQuit(kept = true), awaitItem())
            v.onAction(QuizAction.Quit)
            assertEquals(QuizEffect.Close(kept = true), awaitItem())
        }
        val again = vm()
        assertEquals(QuizUiState.AskResume(answered = 1, total = 4, correct = again.let { store.current.quizzes.getValue(food).correct }), again.state.value)
        again.onAction(QuizAction.Continue)
        assertTrue(again.playing().answered)
    }

    @Test fun `소리를 못 내는 카드의 피드백 🔊 - 회색, 누르면 DLG-03`() = runTest {
        val v = vm()
        val s = v.playing()
        assertEquals(false, s.canSpeak)
        v.effects.test {
            v.onAction(QuizAction.Answer(s.correctIndex)); awaitItem()
            v.onAction(QuizAction.Speak)
            assertEquals(QuizEffect.VoiceMissing, awaitItem())
        }
        assertTrue(speaker.spoken.isEmpty())
    }

    @Test fun `QSES-26 듣기 문제는 300ms 뒤 한 번만 자동 재생, 다시 그려도 반복 안 함`() = runTest {
        val talking = FakeSpeaker(status = com.ganpanchange.domain.port.TtsStatus.READY)
        val cs = ContentService(FakeContentSource.of(content), FakePhotoCatalog())
        cs.load()
        val v = QuizViewModel(food, null, QuizService(cs, store, talking, Random(4), { 10L }), cs, talking, SettingsService(store)).also { it.setLanguage(LanguageTag.ENGLISH) }
        var listenQuestions = 0
        repeat(4) {
            val s = v.playing()
            main.dispatcher.scheduler.advanceTimeBy(100)
            if (s.type == com.ganpanchange.domain.model.QuestionType.LISTEN_TO_WORD) {
                assertEquals(listenQuestions, talking.spoken.size, "not before 300ms")
                listenQuestions++
            }
            main.dispatcher.scheduler.advanceTimeBy(300)
            v.setLanguage(LanguageTag.ENGLISH)   // redraw
            main.dispatcher.scheduler.advanceTimeBy(400)
            assertEquals(listenQuestions, talking.spoken.size)
            v.onAction(QuizAction.Answer(s.correctIndex))
            v.onAction(QuizAction.Next)
        }
        assertTrue(listenQuestions > 0)
    }

    @Test fun `Retry 회차는 그 카드만, 나가도 저장 없음`() = runTest {
        val v = vm(retry = listOf(SignId("f2")))
        assertEquals(1, v.playing().total)
        v.effects.test {
            v.onAction(QuizAction.Answer(0)); awaitItem()
            v.onAction(QuizAction.RequestQuit)
            assertEquals(QuizEffect.AskQuit(kept = false), awaitItem())
        }
    }

    @Test fun `QA-06 문제의 발음 줄도 로마자 설정을 따른다`() = runTest {
        val on = vm().playing()
        assertEquals(on.sign.romanization, on.pronunciation)
        SettingsService(store).setShowRomanization(false)
        assertEquals(null, vm().playing().pronunciation)
    }
}
