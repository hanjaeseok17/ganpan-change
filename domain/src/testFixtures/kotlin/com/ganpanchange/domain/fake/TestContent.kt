package com.ganpanchange.domain.fake

import com.ganpanchange.domain.content.ContentValidator
import com.ganpanchange.domain.model.Content
import com.ganpanchange.domain.port.ContentLoad

/** Validated content built from [RawContentFixtures]: food (식당, 카페) + essentials (약국), languages ko + en (+ more if given). */
object TestContent {
    fun valid(): Content = (ContentValidator().validate(RawContentFixtures.valid()) as ContentLoad.Loaded).content
}
