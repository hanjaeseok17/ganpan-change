package com.ganpanchange.app.ui.screen.onboarding

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.ganpanchange.app.GanpanApplication
import com.ganpanchange.app.di.ViewModels

/** Connects [OnboardingScreen]; [onDone] runs after onboarding is marked done (first launch → language picker). */
@Composable
fun OnboardingRoute(onDone: () -> Unit) {
    val app = LocalContext.current.applicationContext as GanpanApplication
    val vm: OnboardingViewModel = viewModel(factory = ViewModels.onboarding(app.container))
    val backgrounds by vm.backgrounds.collectAsStateWithLifecycle()
    OnboardingScreen(backgrounds, onFinish = { vm.finish(onDone) })
}
