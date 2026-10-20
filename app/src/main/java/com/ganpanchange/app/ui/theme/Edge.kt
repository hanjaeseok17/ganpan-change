package com.ganpanchange.app.ui.theme

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp

/**
 * The chunky "edge" under buttons (PRD §4.2.3): a solid copy of the button's pill shape drawn [visible]
 * below it, no blur. The caller reserves the edge height in layout and moves the face down when pressed.
 */
fun Modifier.edge(color: Color, visible: Dp): Modifier = drawBehind {
    val radius = size.height / 2
    drawRoundRect(
        color = color,
        topLeft = Offset(0f, visible.toPx()),
        size = size,
        cornerRadius = CornerRadius(radius, radius),
    )
}
