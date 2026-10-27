package com.ganpanchange.app.di

import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.ganpanchange.app.ui.AppViewModel
import com.ganpanchange.app.ui.screen.learn.LearnViewModel
import com.ganpanchange.app.ui.screen.onboarding.OnboardingViewModel
import com.ganpanchange.app.ui.screen.quiz.QuizHomeViewModel
import com.ganpanchange.app.ui.screen.quiz.QuizViewModel
import com.ganpanchange.app.ui.screen.quiz.ResultViewModel
import com.ganpanchange.app.ui.screen.saved.SavedViewModel
import com.ganpanchange.app.ui.screen.scan.ScanViewModel
import com.ganpanchange.app.ui.nav.ScanMode
import com.ganpanchange.app.ui.screen.settings.SettingsViewModel
import com.ganpanchange.app.ui.screen.viewer.ViewerViewModel
import com.ganpanchange.domain.model.DeckId
import com.ganpanchange.domain.model.SignId

/** ViewModel factories: services come from the container through constructors (rule D1, D2). */
object ViewModels {
    fun app(container: AppContainer): ViewModelProvider.Factory = viewModelFactory {
        initializer { AppViewModel(container.contentService, container.userDataStore) }
    }

    fun learn(container: AppContainer): ViewModelProvider.Factory = viewModelFactory {
        initializer { LearnViewModel(container.deckService, container.contentService) }
    }

    fun saved(container: AppContainer): ViewModelProvider.Factory = viewModelFactory {
        initializer { SavedViewModel(container.savedService, container.contentService) }
    }

    fun settings(container: AppContainer): ViewModelProvider.Factory = viewModelFactory {
        initializer { SettingsViewModel(container.settingsService, container.speaker) }
    }

    fun quizHome(container: AppContainer): ViewModelProvider.Factory = viewModelFactory {
        initializer { QuizHomeViewModel(container.quizService, container.contentService, container.speaker) }
    }

    fun quiz(container: AppContainer, deck: DeckId, retryIds: List<SignId>?): ViewModelProvider.Factory = viewModelFactory {
        initializer { QuizViewModel(deck, retryIds, container.quizService, container.contentService, container.speaker, container.settingsService) }
    }

    fun result(container: AppContainer, total: Int, correct: Int, missed: List<SignId>, newBest: Boolean): ViewModelProvider.Factory =
        viewModelFactory { initializer { ResultViewModel(total, correct, missed, newBest, container.savedService, container.contentService) } }

    fun onboarding(container: AppContainer): ViewModelProvider.Factory = viewModelFactory {
        initializer { OnboardingViewModel(container.settingsService, container.contentService) }
    }

    fun scan(container: AppContainer, mode: ScanMode): ViewModelProvider.Factory = viewModelFactory {
        initializer { ScanViewModel(mode, container.scanService, container.contentService, container.savedService, container.speaker, container.settingsService) }
    }

    fun viewer(container: AppContainer, deck: DeckId, startId: SignId?, keepPlace: Boolean = true): ViewModelProvider.Factory = viewModelFactory {
        initializer {
            ViewerViewModel(deck, startId, container.deckService, container.contentService, container.savedService, container.speaker, container.settingsService, keepPlace)
        }
    }
}
