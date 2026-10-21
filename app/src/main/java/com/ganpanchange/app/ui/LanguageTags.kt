package com.ganpanchange.app.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalConfiguration
import com.ganpanchange.domain.model.LanguageTag
import java.util.Locale

private val SUPPORTED = setOf("ko", "en", "es", "ja")

/**
 * The content language for a UI locale: ko, en, es, ja, or zh-CN for any Chinese locale.
 * Anything else falls back to English (NFR-31).
 */
fun languageTagOf(locale: Locale): LanguageTag = when (val lang = locale.language) {
    "zh" -> LanguageTag("zh-CN")
    in SUPPORTED -> LanguageTag(lang)
    else -> LanguageTag.ENGLISH
}

/** The language the screen is drawn in right now (per-app language, NFR-30). */
@Composable
fun currentLanguageTag(): LanguageTag = languageTagOf(LocalConfiguration.current.locales[0])
