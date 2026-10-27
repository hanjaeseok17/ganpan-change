package com.ganpanchange.domain.policy

import com.ganpanchange.domain.fake.testContent
import com.ganpanchange.domain.model.CategoryId
import com.ganpanchange.domain.model.Content
import com.ganpanchange.domain.model.DeckId
import com.ganpanchange.domain.model.LanguageTag
import com.ganpanchange.domain.model.QuestionType
import com.ganpanchange.domain.model.SignId
import com.ganpanchange.domain.text.TextResolver
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** TC-QGEN: question count, choices, types, seeds (FR-71~76). */
class QuizGeneratorTest {

    private val en = LanguageTag.ENGLISH
    private val food = DeckId.Of(CategoryId("food"))
    private val content = testContent {
        category("food") { repeat(12) { sign("f$it", korean = "음식$it") } }
        category("shop") { repeat(10) { sign("s$it", korean = "가게$it") } }
    }
    private fun ids(prefix: String, n: Int) = (0 until n).map { SignId("$prefix$it") }
    private fun gen(seed: Int = 1, pool: List<SignId> = ids("f", 12), canSpeak: (SignId) -> Boolean = { true }, c: Content = content) =
        QuizGenerator(Random(seed)).generate(c, food, pool, en, canSpeak)

    @Test fun `QGEN-01 12장이면 10문제, 카드 중복 없음`() {
        val q = gen().questions
        assertEquals(10, q.size)
        assertEquals(10, q.map { it.sign }.toSet().size)
    }

    @Test fun `QGEN-02 3장이면 3문제`() = assertEquals(3, gen(pool = ids("f", 3)).total)

    @Test fun `QGEN-03 1장이어도 보기 4개 (전체에서 채움)`() {
        val q = gen(pool = listOf(SignId("f0"))).questions.single()
        assertEquals(4, q.choices.size)
    }

    @Test fun `QGEN-04 보기는 서로 다르고 정답은 정확히 하나`() {
        repeat(20) { seed ->
            gen(seed).questions.forEach { q ->
                assertEquals(q.choices.size, q.choices.toSet().size)
                assertEquals(1, q.choices.count { it == q.sign })
            }
        }
    }

    @Test fun `QGEN-05 같은 카테고리 카드가 충분하면 오답은 모두 그 카테고리`() {
        gen().questions.forEach { q -> assertTrue(q.choices.all { it.value.startsWith("f") }, "${q.choices}") }
    }

    @Test fun `QGEN-06 같은 카테고리가 1장뿐이면 나머지 오답은 다른 카테고리`() {
        val c = testContent {
            category("food") { sign("f0", korean = "식당") }
            category("shop") { repeat(5) { sign("s$it", korean = "가게$it") } }
        }
        val q = gen(pool = listOf(SignId("f0")), c = c).questions.single()
        assertEquals(4, q.choices.size)
        assertEquals(3, q.choices.count { it.value.startsWith("s") })
    }

    @Test fun `QGEN-07 유형 A에서 뜻이 같은 카드는 보기에 함께 나오지 않는다`() {
        val c = testContent { category("food") { repeat(6) { sign("f$it", korean = "음식$it") } } }
        // f1 has the same meaning as f0
        val same = c.copy(packs = c.packs.mapValues { (_, p) -> p.copy(meanings = p.meanings + (SignId("f1") to "meaning of f0")) })
        repeat(30) { seed ->
            QuizGenerator(Random(seed)).generate(same, food, listOf(SignId("f0")), en, { false }).questions.single().let { q ->
                if (q.type == QuestionType.SIGN_TO_MEANING) assertFalse(SignId("f1") in q.choices)
            }
        }
    }

    @Test fun `QGEN-08 소리 가능하면 A·B·C가 3~4문제씩`() {
        val counts = gen().questions.groupingBy { it.type }.eachCount()
        assertEquals(setOf(QuestionType.SIGN_TO_MEANING, QuestionType.MEANING_TO_WORD, QuestionType.LISTEN_TO_WORD), counts.keys)
        assertTrue(counts.values.all { it in 3..4 }, "$counts")
    }

    @Test fun `QGEN-09 소리를 낼 수 없으면 C 없음`() {
        assertTrue(gen(canSpeak = { false }).questions.none { it.type == QuestionType.LISTEN_TO_WORD })
    }

    @Test fun `QGEN-10 소리 없는 카드의 C는 B가 된다`() {
        repeat(10) { seed ->
            gen(seed, canSpeak = { it.value.endsWith("0") || it.value.endsWith("1") }).questions
                .filter { it.type == QuestionType.LISTEN_TO_WORD }
                .forEach { assertTrue(it.sign.value.endsWith("0") || it.sign.value.endsWith("1")) }
        }
    }

    @Test fun `QGEN-11 같은 시드면 완전히 같은 퀴즈`() = assertEquals(gen(7), gen(7))

    @Test fun `QGEN-12 시드 20개면 정답 위치 1~4가 모두 나온다`() {
        val positions = (0 until 20).flatMap { seed -> gen(seed).questions.map { it.correctIndex } }.toSet()
        assertEquals(setOf(0, 1, 2, 3), positions)
    }

    @Test fun `QGEN-13 Retry는 그 카드들만`() {
        val s = QuizGenerator(Random(1)).generate(content, food, listOf(SignId("f3"), SignId("f8")), en, { true }, retry = true)
        assertEquals(setOf(SignId("f3"), SignId("f8")), s.questions.map { it.sign }.toSet())
        assertTrue(s.retry)
    }

    @Test fun `QGEN-14 전체 카드가 2장이면 보기 2개`() {
        val c = testContent { category("food") { sign("f0", korean = "가"); sign("f1", korean = "나") } }
        assertTrue(gen(pool = listOf(SignId("f0"), SignId("f1")), c = c).questions.all { it.choices.size == 2 })
    }

    @Test fun `QGEN-15 유형 A 보기 글자는 UI 언어의 뜻 - 한국어 UI는 영어`() {
        // Korean UI shows English meanings (meaningFrom = en); the generator compares those texts.
        assertEquals("meaning of f0", TextResolver(content).meaning(SignId("f0"), LanguageTag("ko")))
    }

    // In Chinese 할인 and 세일 were both 打折: "打折 → which word?" must not offer both.
    @Test fun `QGEN-16 정답과 뜻이 같은 카드는 오답 보기로 쓰지 않음`() {
        val c = testContent {
            category("shop") {
                sign("harin", korean = "할인", meaning = "Discount")
                sign("seil", korean = "세일", meaning = "Discount")
                repeat(3) { sign("s$it", korean = "가게$it") }
            }
        }
        repeat(30) { seed ->
            val q = QuizGenerator(Random(seed)).generate(c, DeckId.Of(CategoryId("shop")), listOf(SignId("harin")), en, { true }).questions.single()
            assertFalse(SignId("seil") in q.choices, "seed $seed: ${q.choices}")
            assertEquals(4, q.choices.size)
        }
    }
}
