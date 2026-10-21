package com.ganpanchange.app.di

import com.ganpanchange.domain.port.UserDataStore
import com.ganpanchange.domain.service.ContentService
import com.ganpanchange.domain.service.DeckService

/**
 * Composition root (rule D2): the only place that builds adapters and services and hands them to ViewModels.
 * Tests swap the whole container (rule D5).
 */
interface AppContainer {
    val contentService: ContentService
    val userDataStore: UserDataStore
    val deckService: DeckService
}
