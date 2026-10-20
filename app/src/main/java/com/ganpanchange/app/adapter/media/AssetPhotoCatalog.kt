package com.ganpanchange.app.adapter.media

import com.ganpanchange.app.adapter.content.AssetLister
import com.ganpanchange.domain.content.PhotoResolver
import com.ganpanchange.domain.model.Photo
import com.ganpanchange.domain.model.SignId
import com.ganpanchange.domain.port.PhotoCatalog
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext

/** Lists assets/photos and assets/photos/ai; the naming rules live in [PhotoResolver] (PRD §6.4.1). */
class AssetPhotoCatalog(
    private val assets: AssetLister,
    private val io: CoroutineDispatcher,
) : PhotoCatalog {
    override suspend fun photos(ids: Set<SignId>): Map<SignId, List<Photo>> = withContext(io) {
        PhotoResolver.resolve(ids, assets.list(PhotoResolver.REAL_DIR), assets.list(PhotoResolver.AI_DIR))
    }
}
