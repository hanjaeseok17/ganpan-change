package com.ganpanchange.domain.fake

import com.ganpanchange.domain.model.Photo
import com.ganpanchange.domain.model.SignId
import com.ganpanchange.domain.port.PhotoCatalog

/** Gives the photos it was built with; cards not in the map get no photo. */
class FakePhotoCatalog(private val photos: Map<SignId, List<Photo>> = emptyMap()) : PhotoCatalog {
    override suspend fun photos(ids: Set<SignId>): Map<SignId, List<Photo>> =
        ids.associateWith { photos[it].orEmpty() }
}
