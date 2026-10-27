package com.ganpanchange.app.ui.nav

import com.ganpanchange.app.ui.component.MainTab
import androidx.annotation.Keep
import kotlinx.serialization.Serializable

/**
 * Every destination of the app (PRD §4.3.4, docs/IMPLEMENTATION_DESIGN.md §6.2). Type-safe routes:
 * arguments are fields, so a wrong argument is a compile error. Deck ids travel as `DeckId.key` strings.
 */
sealed interface Route

/** SCR-01. [first] = first launch (back leaves the app) rather than "watch again" from Settings. */
@Serializable data class Onboarding(val first: Boolean) : Route

/** SCR-02. On first launch there is no back button. */
@Serializable data class Language(val first: Boolean) : Route

/** SCR-10 / 20 / 30: the three tabs live in one destination and switch with a crossfade. */
@Serializable data class Tabs(val tab: MainTab = MainTab.Learn) : Route

/** SCR-11 / 12 card viewer. [startId] = open at this card instead of the remembered one. */
/** [keepPlace] = false: one card opened from Saved or Photo translate, so the deck position is not saved. */
@Serializable data class Viewer(val deck: String, val startId: String? = null, val keepPlace: Boolean = true) : Route

/** SCR-21. [retryIds] = only these cards (Retry mistakes). */
@Serializable data class QuizRun(val deck: String, val retryIds: List<String>? = null) : Route

/** SCR-22. The result is in the route so it survives process death and replaces the quiz in the stack. */
@Serializable data class QuizResult(
    val deck: String,
    val total: Int,
    val correct: Int,
    val missed: List<String>,
    val newBest: Boolean,
    /** The finished round was a Retry: "Retry mistakes" again still retries. */
    val retry: Boolean = false,
) : Route

/** SCR-40. */
@Serializable data object Settings : Route

/** Open-source licences, from Settings. */
@Serializable data object Licenses : Route

/** SCR-50 photo translation. */
@Serializable data class Scan(val mode: ScanMode) : Route

// @Keep: enums in routes are looked up by name, so R8 must not rename them.
@Keep @Serializable enum class ScanMode { Camera, Pick }

