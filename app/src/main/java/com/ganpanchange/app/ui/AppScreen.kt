package com.ganpanchange.app.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.ganpanchange.app.ui.nav.GanpanNavHost
import com.ganpanchange.app.ui.nav.Onboarding
import com.ganpanchange.app.ui.nav.Tabs
import com.ganpanchange.app.ui.screen.error.ErrorScreen

/**
 * Top-level screen for the start-up state (stateless: state in, actions out — design §6.1).
 * Once content is ready the app's screens take over; they handle the system bars themselves.
 */
@Composable
fun AppScreen(state: AppUiState, onAction: (AppAction) -> Unit) {
    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        when (state) {
            // First launch: onboarding → language → Learn (FR-100); afterwards straight to Learn.
            is AppUiState.Ready -> GanpanNavHost(start = if (state.firstLaunch) Onboarding(first = true) else Tabs())
            // The splash screen covers this; it only shows if the splash is skipped (e.g. tests).
            AppUiState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            AppUiState.Error -> Box(Modifier.fillMaxSize().safeDrawingPadding()) {
                ErrorScreen(onRetry = { onAction(AppAction.Retry) })
            }
        }
    }
}
