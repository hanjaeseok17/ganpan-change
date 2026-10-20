package com.ganpanchange.app.ui.component

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ganpanchange.app.ui.theme.GanpanPalette
import com.ganpanchange.app.ui.theme.edge

private val EDGE = 3.dp
private val PRESSED_EDGE = 1.dp

/**
 * CMP-07 tonal button (PRD §4.4): 48dp pill, pink container, 3dp edge in `outline`.
 * Pressing moves the face down onto the edge (80ms).
 */
@Composable
fun TonalEdgeButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val visibleEdge by animateDpAsState(if (pressed) PRESSED_EDGE else EDGE, tween(80), label = "edge")
    val shape = RoundedCornerShape(percent = 50)

    Box(modifier.padding(bottom = EDGE)) {
        Box(
            modifier = Modifier
                .offset { IntOffset(0, (EDGE - visibleEdge).roundToPx()) }
                .edge(GanpanPalette.outline, visibleEdge)
                .clip(shape)
                .background(GanpanPalette.primaryContainer)
                .clickable(interactionSource = interaction, indication = null, role = Role.Button, onClick = onClick)
                .heightIn(min = 48.dp)
                .padding(horizontal = 20.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(text, color = GanpanPalette.onPrimaryContainer, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
        }
    }
}
