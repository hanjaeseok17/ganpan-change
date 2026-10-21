package com.ganpanchange.app.ui.theme

import androidx.compose.ui.graphics.Color

/**
 * Color tokens of the light pink design (PRD §4.2.1, prototype3). Screens and components use only
 * these names (rule C6, TC-ARCH-06). Sign photos and drawn signs keep their own colors.
 */
object GanpanColors {
    val primary = Color(0xFFD6336C)
    val primaryEdge = Color(0xFFA8244F)
    val onPrimary = Color(0xFFFFFFFF)
    val primaryContainer = Color(0xFFFFE3EC)
    val onPrimaryContainer = Color(0xFFA8244F)
    val primaryTint = Color(0xFFFFF0F4)

    val background = Color(0xFFFFF6F3)
    val surface = Color(0xFFFFFFFF)
    val surfaceVariant = Color(0xFFF4EEF1)
    val outline = Color(0xFFF5C2D3)
    val outlineSoft = Color(0xFFF4E4EA)

    val textPrimary = Color(0xFF3B2B33)
    val textSecondary = Color(0xFF7A6570)
    val textNote = Color(0xFF5E4D56)
    val textDisabled = Color(0xFFB9A9B1)

    val success = Color(0xFF2F8F5B)
    val successContainer = Color(0xFFE2F7EA)
    val successEdge = Color(0xFF9ED8B6)
    val onSuccessContainer = Color(0xFF1F5E3C)
    val successTitle = Color(0xFF1F7A4A)
    val successButtonEdge = Color(0xFF1F6B42)

    val error = Color(0xFFD93A3A)
    val errorContainer = Color(0xFFFFE8E8)
    val errorEdge = Color(0xFFF2AFAF)
    val onErrorContainer = Color(0xFF8E2222)
    val errorTitle = Color(0xFFB32626)
    val errorButtonEdge = Color(0xFFA82424)
    /** "Reset progress" text in Settings. */
    val danger = Color(0xFFC62828)

    val heart = Color(0xFFE84B7F)
    val gold = Color(0xFFFFD66B)
    val goldEdge = Color(0xFFE8B53A)
    val onGold = Color(0xFF5A3A00)
    val sparkle = Color(0xFFFFC93C)

    val chipPronunciation = Color(0xFFFFF2C8)
    val onChipPronunciation = Color(0xFF5A3A00)
    val chipCategory = Color(0xFFFFE9DC)
    val onChipCategory = Color(0xFF9A4A1E)
    val chipLoanword = Color(0xFFEEE8FF)
    val onChipLoanword = Color(0xFF4F4260)

    /** Quiz tab info card. */
    val quizInfo = Color(0xFFEEE8FF)
    val onQuizInfo = Color(0xFF4F4260)
    val quizInfoIcon = Color(0xFF6A4FC2)

    /** Small decorative dots on the deck-complete page and the result ring. */
    val dotYellow = Color(0xFFFFD66B)
    val dotLavender = Color(0xFFD9CCFF)
    val dotMint = Color(0xFFBFEBDD)

    val scrim = Color(0x733B2B33)
    val snackbar = Color(0xFF3B2B33)
    val onSnackbar = Color(0xFFFFF6F3)
    val snackbarAction = Color(0xFFFFB3CC)
    val scanStage = Color(0xFF2B1F25)
    /** Behind a sign photo while it loads (PRD §4.5.1). */
    val photoLoading = Color(0xFF2A2F3A)
    /** Progress bar on a category photo tile (PRD CMP-10). */
    val photoBarTrack = Color(0x38FFFFFF)
    val photoBarFill = Color(0xFFF5F6F8)
    /** Darker band at the bottom of the quiz progress fill. */
    val quizBarBand = Color(0x1F000000)
    /** Drawn-sign backdrops (PRD §4.5): building wall, concrete, shop glass. Fixed, not themed. */
    val wallTop = Color(0xFFE4DED5)
    val wallBottom = Color(0xFFD6CFC4)
    val wallLine = Color(0x0D3C2814)
    val concreteTop = Color(0xFFD4DAE0)
    val concreteBottom = Color(0xFFC9CFD6)
    val glassStart = Color(0xFFCFE3EE)
    val glassEnd = Color(0xFFA9C6D6)
    val glassShine = Color(0x52FFFFFF)
    val signShadow = Color(0x47000000)
    /** Dark fade under the text of a category photo tile. */
    val tileFadeEnd = Color(0xE608090C)
    /** Text on photo tiles. */
    val onPhoto = Color(0xFFFFFFFF)
    val onPhotoSecondary = Color(0xCCFFFFFF)
    /** Shadow tint of cards and buttons: pink, not grey (PRD §4.2.3). */
    val shadow = Color(0xFFD6336C)
}
