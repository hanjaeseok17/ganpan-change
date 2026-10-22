package com.ganpanchange.app.ui.screen.language

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ganpanchange.app.GanpanApplication
import com.ganpanchange.app.ui.currentLanguageTag
import com.ganpanchange.domain.service.ContentState

/**
 * Connects [LanguageScreen] (FR-63). The highlighted row is the language the screen is drawn in, so on first
 * launch it is the device language when the app has it. Get started also stores that choice.
 */
@Composable
fun LanguageRoute(first: Boolean, onBack: () -> Unit, onDone: () -> Unit) {
    val app = LocalContext.current.applicationContext as GanpanApplication
    val content by app.container.contentService.state.collectAsStateWithLifecycle()
    val languages = (content as? ContentState.Ready)?.content?.languages.orEmpty()
    val current = currentLanguageTag()
    val appLanguage = app.container.appLanguage
    LanguageScreen(
        languages = languages,
        selected = current,
        first = first,
        onSelect = { tag -> if (tag != current) appLanguage.set(tag) },   // recreates the activity in the new language
        onBack = onBack,
        onDone = {
            if (appLanguage.current() == null) appLanguage.set(current)
            onDone()
        },
    )
}
