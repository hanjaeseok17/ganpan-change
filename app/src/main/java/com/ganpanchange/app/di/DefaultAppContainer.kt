package com.ganpanchange.app.di

import android.app.Application

/** Real wiring for the app. Heavy objects are created lazily (rule D6). */
class DefaultAppContainer(@Suppress("unused") private val app: Application) : AppContainer
