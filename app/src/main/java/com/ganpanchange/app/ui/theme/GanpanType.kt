package com.ganpanchange.app.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.ganpanchange.app.R

/**
 * Fonts and text styles (PRD §4.2.2). Nunito for Latin UI text, Jua for the Korean words being learned.
 * Korean, Japanese and Chinese UI text falls back to the system font automatically.
 */
private fun nunito(weight: Int) = Font(
    R.font.nunito_variable,
    weight = FontWeight(weight),
    variationSettings = FontVariation.Settings(FontVariation.weight(weight)),
)

val Nunito = FontFamily(nunito(500), nunito(600), nunito(700), nunito(800))
val Jua = FontFamily(Font(R.font.jua_regular, FontWeight.Normal))

object GanpanType {
    private fun n(size: Int, line: Int, weight: Int) =
        TextStyle(fontFamily = Nunito, fontSize = size.sp, lineHeight = line.sp, fontWeight = FontWeight(weight))

    val appTitle = n(24, 32, 800)
    val screenTitle = n(18, 24, 800)
    val onbTitle = n(28, 35, 800)
    val resultMsg = n(24, 30, 800)
    val emptyTitle = n(20, 26, 800)
    val cardName = n(16, 22, 700)
    val body = n(16, 24, 600)
    val label = n(14, 20, 700)
    val button = n(17, 22, 800)
    val buttonSmall = n(15, 20, 800)
    val caption = n(12, 16, 800)
    val captionMedium = n(12, 16, 600)
    val snackbar = n(14, 20, 700)
    val dialogTitle = n(22, 28, 800)
    val dialogBody = n(15, 22, 600)
    val navLabel = n(13, 18, 700)
    val sectionCount = n(13, 18, 700)
    val scanButton = n(14, 18, 800)
    val position = n(16, 22, 800)
    val chipStrong = n(13, 18, 800)
    val note = n(13, 19, 600)
    val tileMeaning = n(13, 18, 700)
    val sectionLabel = n(13, 18, 800).copy(letterSpacing = 0.04.em)
    val rowTitle = n(16, 24, 700)
    val rowTitleStrong = n(16, 24, 800)
    val rowSubtitle = n(13, 18, 600)
    val rowName = n(17, 22, 800)
    val quizCount = n(15, 20, 800)
    val question = n(17, 24, 800)
    val quizMeaning = n(28, 36, 800)
    val feedbackTitle = n(19, 24, 800)
    val feedbackInfo = n(15, 22, 700)
    val doneTitle = n(26, 34, 800)
    val navLabelSelected = n(13, 18, 800)
    val countLabel = n(14, 20, 800)
    val labelMedium = n(14, 20, 600)
    val eyebrow = n(12, 16, 800).copy(letterSpacing = 0.06.em)
    val choice = n(17, 22, 800)
    val score = n(40, 46, 800)
    val meaningCard = n(21, 27, 800)
    val meaningSheet = n(30, 38, 800)

    private fun jua(size: Int, line: Int) = TextStyle(fontFamily = Jua, fontSize = size.sp, lineHeight = line.sp)
    val koWordCard = jua(30, 38)
    val koWordSheet = jua(44, 52)
    val koChoice = jua(22, 28)
    val koWordTile = jua(19, 24)
}

/** Material components (and plain Text) default to Nunito. */
internal val GanpanMaterialTypography: Typography = Typography().let { t ->
    fun TextStyle.n() = copy(fontFamily = Nunito)
    Typography(
        displayLarge = t.displayLarge.n(), displayMedium = t.displayMedium.n(), displaySmall = t.displaySmall.n(),
        headlineLarge = t.headlineLarge.n(), headlineMedium = t.headlineMedium.n(), headlineSmall = t.headlineSmall.n(),
        titleLarge = t.titleLarge.n(), titleMedium = t.titleMedium.n(), titleSmall = t.titleSmall.n(),
        bodyLarge = t.bodyLarge.n(), bodyMedium = t.bodyMedium.n(), bodySmall = t.bodySmall.n(),
        labelLarge = t.labelLarge.n(), labelMedium = t.labelMedium.n(), labelSmall = t.labelSmall.n(),
    )
}
