package com.ganpanchange.app.di

import android.app.Application
import com.ganpanchange.app.adapter.content.AndroidAssetLister
import com.ganpanchange.app.adapter.content.AssetContentSource
import com.ganpanchange.app.adapter.content.AssetLister
import com.ganpanchange.app.adapter.media.AssetPhotoCatalog
import com.ganpanchange.domain.service.ContentService
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers

/** Real wiring for the app. Heavy objects are created lazily (rule D6). */
class DefaultAppContainer(app: Application) : AppContainer {
    private val io: CoroutineDispatcher = Dispatchers.IO
    private val assets: AssetLister = AndroidAssetLister(app.assets)

    override val contentService: ContentService by lazy {
        ContentService(AssetContentSource(assets, io), AssetPhotoCatalog(assets, io))
    }
}
