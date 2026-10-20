package com.ganpanchange.app

import android.app.Application
import com.ganpanchange.app.di.AppContainer
import com.ganpanchange.app.di.DefaultAppContainer

/** Holds the composition root. UI tests override [createContainer] to plug in fakes (rule D5). */
open class GanpanApplication : Application() {
    val container: AppContainer by lazy { createContainer() }

    protected open fun createContainer(): AppContainer = DefaultAppContainer(this)
}
