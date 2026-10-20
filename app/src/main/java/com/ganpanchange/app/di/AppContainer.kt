package com.ganpanchange.app.di

/**
 * Composition root (rule D2): the only place that builds adapters and services and hands them to ViewModels.
 * Tests swap the whole container (rule D5).
 */
interface AppContainer
