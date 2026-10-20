package com.ganpanchange.app.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Corner radii (PRD §4.2.3). Buttons, chips and pills are fully rounded. */
object GanpanShapes {
    val pill = RoundedCornerShape(percent = 50)
    val studyCard = RoundedCornerShape(32.dp)
    val cardPhoto = RoundedCornerShape(22.dp)
    val quizCard = RoundedCornerShape(28.dp)
    val quizPhoto = RoundedCornerShape(18.dp)
    val listItem = RoundedCornerShape(24.dp)
    val missedItem = RoundedCornerShape(22.dp)
    val categoryTile = RoundedCornerShape(20.dp)
    val choice = RoundedCornerShape(20.dp)
    val sheet = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    val dialog = RoundedCornerShape(28.dp)
    val snackbar = RoundedCornerShape(16.dp)
    val tileThumb = RoundedCornerShape(18.dp)
    val thumb = RoundedCornerShape(16.dp)
}

/** Pink shadows (PRD §4.2.3): sh1 list items, sh2 study cards and dialogs, button = round icon buttons. */
enum class GanpanShadow(val elevation: Dp, val alpha: Float) {
    Sh1(6.dp, 0.10f), Sh2(14.dp, 0.18f), Button(5.dp, 0.16f),
}

fun Modifier.ganpanShadow(level: GanpanShadow, shape: Shape): Modifier = shadow(
    elevation = level.elevation,
    shape = shape,
    clip = false,
    ambientColor = GanpanColors.shadow.copy(alpha = level.alpha),
    spotColor = GanpanColors.shadow.copy(alpha = level.alpha),
)
