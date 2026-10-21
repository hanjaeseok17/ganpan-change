package com.ganpanchange.app.ui.screen.learn

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.ganpanchange.app.GanpanApplication
import com.ganpanchange.app.di.ViewModels
import com.ganpanchange.app.ui.currentLanguageTag
import com.ganpanchange.app.ui.nav.ScanMode
import com.ganpanchange.domain.model.DeckId
import com.ganpanchange.domain.model.SignId

/** Connects [LearnScreen] to its ViewModel (rule D3: only *Route files touch the container). */
@Composable
fun LearnRoute(onOpenDeck: (DeckId, SignId?) -> Unit, onScan: (ScanMode) -> Unit, modifier: Modifier = Modifier) {
    val app = LocalContext.current.applicationContext as GanpanApplication
    val vm: LearnViewModel = viewModel(factory = ViewModels.learn(app.container))
    val language = currentLanguageTag()
    LaunchedEffect(language) { vm.setLanguage(language) }
    val state by vm.state.collectAsStateWithLifecycle()
    LearnScreen(state, onOpenDeck, onScan, modifier)
}
