package com.ganpanchange.domain.port

import com.ganpanchange.domain.model.Content

/** Outbound port: reads the bundled card data (signs, languages, language packs). */
fun interface ContentSource {
    suspend fun load(): ContentLoad
}

sealed interface ContentLoad {
    /** Usable content. [skipped] lists entries that were left out and why (§6.3). */
    data class Loaded(val content: Content, val skipped: List<String>) : ContentLoad

    /** Nothing usable: broken file or no valid card. The app shows SCR-90. */
    data class Failed(val reason: String) : ContentLoad
}
