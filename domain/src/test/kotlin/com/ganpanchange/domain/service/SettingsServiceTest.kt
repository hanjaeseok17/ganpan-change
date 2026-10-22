package com.ganpanchange.domain.service

import com.ganpanchange.domain.fake.FakeUserDataStore
import com.ganpanchange.domain.model.BestScore
import com.ganpanchange.domain.model.CategoryId
import com.ganpanchange.domain.model.DeckId
import com.ganpanchange.domain.model.DeckProgress
import com.ganpanchange.domain.model.SignId
import com.ganpanchange.domain.model.UserData
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** TC-SET-01~04: romanization, reset scope, onboarding flag. */
class SettingsServiceTest {

    private val food = DeckId.Of(CategoryId("food"))
    private val full = UserData(
        saved = mapOf(SignId("a") to 1L),
        decks = mapOf(food to DeckProgress(lastPosition = SignId("a"), finished = true, shuffled = true)),
        lastDeck = food,
        best = mapOf(food to BestScore(90, 5L)),
        showRomanization = false,
        onboardingDone = true,
        hintFlipped = true,
        hintSwiped = true,
    )
    private val store = FakeUserDataStore(full)
    private val service = SettingsService(store)

    @Test fun `SET-01 로마자 끄고 켜기가 저장된다`() = runTest {
        assertFalse(service.showRomanization.first())
        service.setShowRomanization(true)
        assertTrue(store.current.showRomanization)
        assertTrue(service.showRomanization.first())
    }

    @Test fun `SET-02 기록 초기화 - 저장·위치·점수는 지우고 설정은 둔다`() = runTest {
        service.resetProgress()
        val d = store.current
        assertEquals(emptyMap(), d.saved)
        assertEquals(emptyMap(), d.decks)
        assertEquals(null, d.lastDeck)
        assertEquals(emptyMap(), d.best)
        assertFalse(d.showRomanization)
        assertTrue(d.onboardingDone)
        assertTrue(d.hintFlipped && d.hintSwiped)
    }

    @Test fun `SET-04 온보딩 완료 표시`() = runTest {
        val s = FakeUserDataStore()
        SettingsService(s).completeOnboarding()
        assertTrue(s.current.onboardingDone)
    }
}
