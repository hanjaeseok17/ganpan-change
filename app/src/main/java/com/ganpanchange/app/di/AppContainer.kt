package com.ganpanchange.app.di

import com.ganpanchange.domain.port.UserDataStore
import com.ganpanchange.domain.service.ContentService
import com.ganpanchange.domain.port.AppLanguage
import com.ganpanchange.domain.port.Speaker
import com.ganpanchange.domain.service.DeckService
import com.ganpanchange.domain.service.SavedService
import com.ganpanchange.domain.service.QuizService
import com.ganpanchange.domain.service.ScanService
import com.ganpanchange.domain.service.SettingsService

/**
 * Composition root (rule D2): the only place that builds adapters and services and hands them to ViewModels.
 * Tests swap the whole container (rule D5).
 */
interface AppContainer {
    val contentService: ContentService
    val userDataStore: UserDataStore
    val deckService: DeckService
    val savedService: SavedService
    val speaker: Speaker
    val settingsService: SettingsService
    val quizService: QuizService
    val appLanguage: AppLanguage
    val scanService: ScanService
}
