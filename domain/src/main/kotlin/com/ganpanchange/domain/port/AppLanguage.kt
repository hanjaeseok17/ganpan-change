package com.ganpanchange.domain.port

import com.ganpanchange.domain.model.LanguageTag

/** The app's own UI language, kept by the system (NFR-30, design §4.2). */
interface AppLanguage {
    /** The language the app is set to, or null when it still follows the device. */
    fun current(): LanguageTag?

    /** Switches the app language; the screens are redrawn in it. */
    fun set(tag: LanguageTag)
}
