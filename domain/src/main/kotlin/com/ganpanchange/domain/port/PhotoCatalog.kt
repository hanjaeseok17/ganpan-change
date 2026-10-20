package com.ganpanchange.domain.port

import com.ganpanchange.domain.model.Photo
import com.ganpanchange.domain.model.SignId

/** Outbound port: the sign photos bundled with the app (PRD §6.4). Must not throw; no photo = empty list. */
fun interface PhotoCatalog {
    suspend fun photos(ids: Set<SignId>): Map<SignId, List<Photo>>
}
