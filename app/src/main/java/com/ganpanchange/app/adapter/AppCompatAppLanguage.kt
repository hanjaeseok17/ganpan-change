package com.ganpanchange.app.adapter

import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import com.ganpanchange.domain.model.LanguageTag
import com.ganpanchange.domain.port.AppLanguage

/**
 * The per-app UI language (NFR-30) through AppCompat: Android 13+ keeps it in the system, older versions
 * in AppCompat's own store (AppLocalesMetadataHolderService). Setting it recreates the activity.
 */
class AppCompatAppLanguage : AppLanguage {

    override fun current(): LanguageTag? = AppCompatDelegate.getApplicationLocales().takeUnless { it.isEmpty }?.get(0)?.toLanguageTag()?.let(::LanguageTag)

    override fun set(tag: LanguageTag) = AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(tag.value))
}
