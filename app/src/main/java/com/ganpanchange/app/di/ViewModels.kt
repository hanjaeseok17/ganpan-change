package com.ganpanchange.app.di

import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.ganpanchange.app.ui.AppViewModel

/** ViewModel factories: services come from the container through constructors (rule D1, D2). */
object ViewModels {
    fun app(container: AppContainer): ViewModelProvider.Factory = viewModelFactory {
        initializer { AppViewModel(container.contentService) }
    }
}
