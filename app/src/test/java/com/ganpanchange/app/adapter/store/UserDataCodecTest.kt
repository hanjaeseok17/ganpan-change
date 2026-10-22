package com.ganpanchange.app.adapter.store

import com.ganpanchange.domain.model.BestScore
import com.ganpanchange.domain.model.CategoryId
import com.ganpanchange.domain.model.DeckId
import com.ganpanchange.domain.model.DeckProgress
import com.ganpanchange.domain.model.Question
import com.ganpanchange.domain.model.QuestionType
import com.ganpanchange.domain.model.QuizSession
import com.ganpanchange.domain.model.SignId
import com.ganpanchange.domain.model.UserData
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** TC-STORE-01..03: UserData ↔ Preferences values (docs/IMPLEMENTATION_DESIGN.md §7.6). */
class UserDataCodecTest {

    private val food = DeckId.Of(CategoryId("food"))
    private val full = UserData(
        saved = mapOf(SignId("yakguk") to 1_792_497_684_374L, SignId("chulgu") to 1_792_497_690_000L),
        decks = mapOf(
            food to DeckProgress(order = listOf(SignId("sikdang"), SignId("kape")), lastPosition = SignId("kape"), finished = true, shuffled = true),
            DeckId.All to DeckProgress(lastPosition = SignId("chulgu")),
            DeckId.Saved to DeckProgress(shuffled = true),
        ),
        lastDeck = food,
        best = mapOf(food to BestScore(80, 1_792_000_000_000L), DeckId.Saved to BestScore(100, 5L)),
        showRomanization = false,
        onboardingDone = true,
        hintFlipped = true,
        hintSwiped = true,
    )

    @Test fun `STORE-01 전부 저장하고 다시 읽으면 같은 값`() = assertEquals(full, UserDataCodec.decode(UserDataCodec.encode(full)))

    @Test fun `빈 저장소 = 기본값 (로마자 켜짐, 온보딩 안 함)`() = assertEquals(UserData(), UserDataCodec.decode(emptyMap()))

    @Test fun `키 이름은 PRD 6_1과 같다`() {
        val keys = UserDataCodec.encode(full).keys
        assertEquals(
            setOf(
                "schemaVersion", "savedIds", "lastDeck", "showRomanization", "onboardingDone", "hintFlipped", "hintSwiped",
                "lastPosition.food", "deckOrder.food", "deckFinished.food", "shuffle.food", "lastPosition.all", "shuffle.saved",
                "quizBest.food", "quizBest.saved",
            ),
            keys,
        )
        assertEquals("yakguk=1792497684374,chulgu=1792497690000", UserDataCodec.encode(full)["savedIds"])
        assertEquals("80@1792000000000", UserDataCodec.encode(full)["quizBest.food"])
        assertEquals(1, UserDataCodec.encode(full)["schemaVersion"])
    }

    @Test fun `STORE-02 알 수 없는 키는 무시`() {
        val values = UserDataCodec.encode(full) + mapOf("futureThing" to "x", "lastPosition" to "sikdang", "quizProgress.food" to "{}")
        assertEquals(full, UserDataCodec.decode(values))
    }

    @Test fun `STORE-03 깨진 값은 그 항목만 버린다`() {
        val values = UserDataCodec.encode(full) + mapOf(
            "quizBest.food" to "abc",
            "quizBest.all" to "101@5",
            "lastPosition.food" to "NOT AN ID",
            "deckOrder.food" to "sikdang,,kape",
            "shuffle.food" to "yes",
            "lastDeck" to "Food!",
            "onboardingDone" to 1,
            "lastPosition.Bad Key" to "sikdang",
        )
        val data = UserDataCodec.decode(values)
        assertEquals(setOf(DeckId.Saved), data.best.keys)
        val foodDeck = data.decks.getValue(food)
        assertNull(foodDeck.lastPosition)
        assertNull(foodDeck.order)
        assertFalse(foodDeck.shuffled)
        assertTrue(foodDeck.finished)
        assertNull(data.lastDeck)
        assertFalse(data.onboardingDone)
        assertEquals(full.saved, data.saved)
    }

    @Test fun `저장 목록의 깨진 쌍은 하나씩만 버린다`() {
        val data = UserDataCodec.decode(mapOf("savedIds" to "yakguk=10,broken,chulgu=abc,=5,sikdang=-1,kape=20"))
        assertEquals(mapOf(SignId("yakguk") to 10L, SignId("kape") to 20L), data.saved)
    }

    @Test fun `중복 id가 있는 순서는 버린다 (카드가 빠지거나 두 번 나오지 않게)`() {
        val data = UserDataCodec.decode(mapOf("deckOrder.food" to "sikdang,kape,sikdang"))
        assertNull(data.decks[food]?.order)
    }

    @Test fun `기본값만 있으면 덱 키를 쓰지 않는다`() {
        val keys = UserDataCodec.encode(UserData(decks = mapOf(food to DeckProgress()))).keys
        assertTrue(keys.none { it.endsWith(".food") }, "$keys")
    }

    @Test fun `STORE-06 퀴즈 진행 JSON 왕복 - 문제·보기 순서·답이 같다, Retry는 저장 안 함`() {
        val q = QuizSession(
            food,
            listOf(
                Question(SignId("a"), QuestionType.SIGN_TO_MEANING, listOf(SignId("c"), SignId("a"), SignId("b"))),
                Question(SignId("b"), QuestionType.LISTEN_TO_WORD, listOf(SignId("b"), SignId("d"))),
            ),
            index = 1, answer = 0, correct = 1, missed = listOf(SignId("x")),
        )
        val data = UserData(quizzes = mapOf(food to q, DeckId.All to q.copy(deck = DeckId.All, retry = true)))
        assertEquals(UserData(quizzes = mapOf(food to q)), UserDataCodec.decode(UserDataCodec.encode(data)))
    }

    @Test fun `QSES-22 깨진 퀴즈 저장은 그 항목만 버린다`() {
        val values = UserDataCodec.encode(full) + mapOf("quizProgress.food" to "{not json", "quizProgress.all" to """{"q":[],"i":0,"ok":0}""")
        assertEquals(full, UserDataCodec.decode(values))
    }

    @Test fun `관리하는 키 - 퀴즈 진행 포함, 모르는 키는 제외`() {
        assertTrue(UserDataCodec.isManaged("quizProgress.food"))
        assertTrue(UserDataCodec.isManaged("quizBest.food"))
        assertTrue(UserDataCodec.isManaged("savedIds"))
        assertFalse(UserDataCodec.isManaged("somethingElse"))
    }
}
