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
import com.ganpanchange.app.ui.screen.error.ErrorScreen
import com.ganpanchange.app.ui.screen.start.ContentReadyScreen

/** Top-level screen for the start-up state (stateless: state in, actions out — design §6.1). */
@Composable
fun AppScreen(state: AppUiState, onAction: (AppAction) -> Unit) {
    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Box(Modifier.fillMaxSize().safeDrawingPadding(), contentAlignment = Alignment.Center) {
            when (state) {
                AppUiState.Loading -> CircularProgressIndicator()
                is AppUiState.Ready -> ContentReadyScreen(signCount = state.signCount)
                AppUiState.Error -> ErrorScreen(onRetry = { onAction(AppAction.Retry) })
            }
        }
    }
}
