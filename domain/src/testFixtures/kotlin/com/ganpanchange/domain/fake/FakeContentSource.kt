package com.ganpanchange.domain.fake

import com.ganpanchange.domain.model.Content
import com.ganpanchange.domain.port.ContentLoad
import com.ganpanchange.domain.port.ContentSource

/** Returns a fixed result; [result] can be changed between loads. Counts calls. */
class FakeContentSource(var result: ContentLoad = ContentLoad.Loaded(TestContent.valid(), emptyList())) : ContentSource {
    var loads = 0
        private set

    override suspend fun load(): ContentLoad {
        loads++
        return result
    }

    companion object {
        fun of(content: Content) = FakeContentSource(ContentLoad.Loaded(content, emptyList()))
        fun failing(reason: String = "broken") = FakeContentSource(ContentLoad.Failed(reason))
    }
}
