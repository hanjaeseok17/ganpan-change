package com.ganpanchange.domain.service

import com.ganpanchange.domain.model.UserData
import com.ganpanchange.domain.port.UserDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

/** Settings that live in [UserData] (FR-60~62, FR-101). The UI language is kept by the system (NFR-30). */
class SettingsService(private val store: UserDataStore) {

    val showRomanization: Flow<Boolean> = store.data.map { it.showRomanization }.distinctUntilChanged()

    suspend fun setShowRomanization(show: Boolean) = store.update { it.copy(showRomanization = show) }

    /**
     * FR-61: forget saved cards, positions, orders and quiz scores. Romanization, onboarding and the hint
     * flags stay, so the app does not start over as if newly installed.
     */
    suspend fun resetProgress() = store.update { it.progressCleared() }

    suspend fun completeOnboarding() = store.update { it.copy(onboardingDone = true) }
}

/** [UserData] with every progress field emptied and the preferences kept (FR-61). */
fun UserData.progressCleared(): UserData =
    UserData(showRomanization = showRomanization, onboardingDone = onboardingDone, hintFlipped = hintFlipped, hintSwiped = hintSwiped)
