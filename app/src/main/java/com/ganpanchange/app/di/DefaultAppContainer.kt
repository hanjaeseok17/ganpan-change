package com.ganpanchange.app.di

import android.app.Application
import android.content.Context
import androidx.datastore.preferences.preferencesDataStore
import com.ganpanchange.app.adapter.content.AndroidAssetLister
import com.ganpanchange.app.adapter.content.AssetContentSource
import com.ganpanchange.app.adapter.content.AssetLister
import com.ganpanchange.app.adapter.media.AndroidSpeaker
import com.ganpanchange.app.adapter.media.AssetPhotoCatalog
import com.ganpanchange.app.adapter.store.DataStoreUserDataStore
import com.ganpanchange.domain.port.UserDataStore
import com.ganpanchange.domain.service.ContentService
import com.ganpanchange.domain.port.Clock
import com.ganpanchange.app.adapter.AppCompatAppLanguage
import com.ganpanchange.domain.port.AppLanguage
import com.ganpanchange.domain.port.Speaker
import com.ganpanchange.domain.service.DeckService
import com.ganpanchange.domain.service.SavedService
import com.ganpanchange.app.adapter.scan.MlKitTextRecognizer
import com.ganpanchange.app.adapter.scan.MlKitTranslator
import com.ganpanchange.domain.service.QuizService
import com.ganpanchange.domain.service.ScanService
import com.ganpanchange.domain.service.SettingsService
import kotlin.random.Random
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers

/** DataStore allows one instance per file in a process, hence a top-level delegate. */
private val Context.userPrefs by preferencesDataStore(name = "user")

/** Real wiring for the app. Heavy objects are created lazily (rule D6). */
class DefaultAppContainer(private val app: Application) : AppContainer {
    private val io: CoroutineDispatcher = Dispatchers.IO
    private val assets: AssetLister = AndroidAssetLister(app.assets)

    override val contentService: ContentService by lazy {
        ContentService(AssetContentSource(assets, io), AssetPhotoCatalog(assets, io))
    }

    override val userDataStore: UserDataStore by lazy {
        DataStoreUserDataStore(app.userPrefs, io)
    }

    override val deckService: DeckService by lazy { DeckService(contentService, userDataStore, Random.Default) }

    private val clock = Clock { System.currentTimeMillis() }

    override val savedService: SavedService by lazy { SavedService(userDataStore, clock) }

    override val speaker: Speaker by lazy { AndroidSpeaker(app, assets, io) }

    override val settingsService: SettingsService by lazy { SettingsService(userDataStore) }

    override val quizService: QuizService by lazy { QuizService(contentService, userDataStore, speaker, Random.Default, clock) }

    override val appLanguage: AppLanguage = AppCompatAppLanguage()

    override val scanService: ScanService by lazy { ScanService(MlKitTextRecognizer(io), MlKitTranslator(io), contentService) }
}
