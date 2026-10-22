package com.ganpanchange.app.ui.screen.onboarding

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ganpanchange.app.ui.screen.learn.CardImage
import com.ganpanchange.domain.model.SignId
import com.ganpanchange.domain.service.ContentService
import com.ganpanchange.domain.service.ContentState
import com.ganpanchange.domain.service.SettingsService
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** SCR-01 onboarding (PRD §4.6): four background photos; Skip / Get started marks onboarding done (FR-101). */
class OnboardingViewModel(private val settings: SettingsService, content: ContentService) : ViewModel() {

    /** The first four of these cards that have a photo, in this order (PRD §4.6). */
    val backgrounds: StateFlow<List<CardImage>> = content.state.filterIsInstance<ContentState.Ready>().map { ready ->
        val c = ready.content
        BACKGROUND_CARDS.map(::SignId).mapNotNull { id -> c.photosOf(id).firstOrNull()?.let { p -> c.sign(id)?.let { CardImage(it, p) } } }.take(4)
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    fun finish(onDone: () -> Unit) {
        viewModelScope.launch {
            settings.completeOnboarding()
            onDone()
        }
    }

    private companion object {
        val BACKGROUND_CARDS = listOf("sikdang", "yakguk", "pyeonuijeom", "noraebang")
    }
}
