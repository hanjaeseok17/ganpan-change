package com.ganpanchange.app.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import kotlin.test.Test
import kotlin.test.assertEquals

/** Color tokens match the PRD §4.2.1 table exactly (a typo here would show on every screen). */
class GanpanColorsTest {

    private fun hex(c: Color) = "#%06X".format(c.toArgb() and 0xFFFFFF)

    @Test fun `PRD 4-2-1 색상 토큰`() {
        val expected = mapOf(
            "primary" to (GanpanColors.primary to "#D6336C"),
            "primaryEdge" to (GanpanColors.primaryEdge to "#A8244F"),
            "onPrimary" to (GanpanColors.onPrimary to "#FFFFFF"),
            "primaryContainer" to (GanpanColors.primaryContainer to "#FFE3EC"),
            "onPrimaryContainer" to (GanpanColors.onPrimaryContainer to "#A8244F"),
            "primaryTint" to (GanpanColors.primaryTint to "#FFF0F4"),
            "background" to (GanpanColors.background to "#FFF6F3"),
            "surface" to (GanpanColors.surface to "#FFFFFF"),
            "surfaceVariant" to (GanpanColors.surfaceVariant to "#F4EEF1"),
            "outline" to (GanpanColors.outline to "#F5C2D3"),
            "outlineSoft" to (GanpanColors.outlineSoft to "#F4E4EA"),
            "textPrimary" to (GanpanColors.textPrimary to "#3B2B33"),
            "textSecondary" to (GanpanColors.textSecondary to "#7A6570"),
            "textNote" to (GanpanColors.textNote to "#5E4D56"),
            "textDisabled" to (GanpanColors.textDisabled to "#B9A9B1"),
            "success" to (GanpanColors.success to "#2F8F5B"),
            "successContainer" to (GanpanColors.successContainer to "#E2F7EA"),
            "successEdge" to (GanpanColors.successEdge to "#9ED8B6"),
            "onSuccessContainer" to (GanpanColors.onSuccessContainer to "#1F5E3C"),
            "error" to (GanpanColors.error to "#D93A3A"),
            "errorContainer" to (GanpanColors.errorContainer to "#FFE8E8"),
            "errorEdge" to (GanpanColors.errorEdge to "#F2AFAF"),
            "onErrorContainer" to (GanpanColors.onErrorContainer to "#8E2222"),
            "danger" to (GanpanColors.danger to "#C62828"),
            "heart" to (GanpanColors.heart to "#E84B7F"),
            "gold" to (GanpanColors.gold to "#FFD66B"),
            "goldEdge" to (GanpanColors.goldEdge to "#E8B53A"),
            "onGold" to (GanpanColors.onGold to "#5A3A00"),
            "sparkle" to (GanpanColors.sparkle to "#FFC93C"),
            "snackbar" to (GanpanColors.snackbar to "#3B2B33"),
            "onSnackbar" to (GanpanColors.onSnackbar to "#FFF6F3"),
            "snackbarAction" to (GanpanColors.snackbarAction to "#FFB3CC"),
            "scanStage" to (GanpanColors.scanStage to "#2B1F25"),
        )
        expected.forEach { (name, pair) -> assertEquals(pair.second, hex(pair.first), name) }
    }

    @Test fun `칩 색 (발음·카테고리·외래어)`() {
        assertEquals("#FFF2C8", hex(GanpanColors.chipPronunciation))
        assertEquals("#5A3A00", hex(GanpanColors.onChipPronunciation))
        assertEquals("#FFE9DC", hex(GanpanColors.chipCategory))
        assertEquals("#9A4A1E", hex(GanpanColors.onChipCategory))
        assertEquals("#EEE8FF", hex(GanpanColors.chipLoanword))
        assertEquals("#4F4260", hex(GanpanColors.onChipLoanword))
    }

    @Test fun `scrim은 textPrimary에 투명도 45 퍼센트`() {
        assertEquals("#3B2B33", hex(GanpanColors.scrim))
        assertEquals(0.45f, GanpanColors.scrim.alpha, 0.01f)
    }
}
