package com.ganpanchange.domain.service

import com.ganpanchange.domain.model.Content
import com.ganpanchange.domain.port.ContentLoad
import com.ganpanchange.domain.port.ContentSource
import com.ganpanchange.domain.port.PhotoCatalog
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Loads the card data and its photos once at start-up; [load] again to retry (SCR-90). */
class ContentService(
    private val source: ContentSource,
    private val photos: PhotoCatalog,
) {
    private val _state = MutableStateFlow<ContentState>(ContentState.Loading)
    val state: StateFlow<ContentState> = _state.asStateFlow()

    suspend fun load(): ContentState {
        _state.value = ContentState.Loading
        val result = when (val loaded = source.load()) {
            is ContentLoad.Failed -> ContentState.Failed(loaded.reason)
            is ContentLoad.Loaded -> {
                val content = loaded.content
                val withPhotos = content.copy(photos = photos.photos(content.signs.map { it.id }.toSet()))
                ContentState.Ready(withPhotos, loaded.skipped)
            }
        }
        _state.value = result
        return result
    }
}

sealed interface ContentState {
    data object Loading : ContentState
    data class Ready(val content: Content, val skipped: List<String>) : ContentState
    data class Failed(val reason: String) : ContentState
}
