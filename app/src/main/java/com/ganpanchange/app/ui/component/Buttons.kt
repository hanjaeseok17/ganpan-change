package com.ganpanchange.app.ui.component

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.ganpanchange.app.ui.theme.GanpanColors
import com.ganpanchange.app.ui.theme.GanpanShapes
import com.ganpanchange.app.ui.theme.GanpanType
import com.ganpanchange.app.ui.theme.edge

const val FilledEdgeButtonTag = "FilledEdgeButton"
const val TonalEdgeButtonTag = "TonalEdgeButton"
const val OutlineEdgeButtonTag = "OutlineEdgeButton"

/** Look of one chunky button: face colors, the solid edge under it, and how far a press sinks it (PRD §4.2.3). */
private data class EdgeStyle(
    val container: Color,
    val content: Color,
    val edgeColor: Color,
    val edge: Dp,
    val pressedEdge: Dp,
    val border: BorderStroke?,
    val minHeight: Dp,
    val text: TextStyle,
)

/**
 * Pill button with a solid edge underneath. The edge height is reserved in layout, so pressing moves
 * only the face (80ms) and nothing around it jumps. Disabled: grey, no edge.
 */
@Composable
private fun EdgeButton(
    text: String,
    onClick: () -> Unit,
    style: EdgeStyle,
    enabled: Boolean,
    @DrawableRes leadingIcon: Int?,
    tag: String,
    modifier: Modifier,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val edge = if (enabled) style.edge else 0.dp
    val visibleEdge by animateDpAsState(if (pressed && enabled) style.pressedEdge else edge, tween(80), label = "edge")
    val container = if (enabled) style.container else GanpanColors.surfaceVariant
    val content = if (enabled) style.content else GanpanColors.textDisabled

    // propagateMinConstraints: a caller's fillMaxWidth reaches the face; wrap-content buttons stay snug.
    Box(modifier.padding(bottom = style.edge), propagateMinConstraints = true) {
        Box(
            modifier = Modifier
                .testTag(tag)
                .offset { IntOffset(0, (edge - visibleEdge).roundToPx()) }
                .then(if (enabled) Modifier.edge(style.edgeColor, visibleEdge) else Modifier)
                .clip(GanpanShapes.pill)
                .background(container)
                .then(if (enabled && style.border != null) Modifier.border(style.border, GanpanShapes.pill) else Modifier)
                .clickable(interactionSource = interaction, indication = null, enabled = enabled, role = Role.Button, onClick = onClick)
                .heightIn(min = style.minHeight)
                .padding(horizontal = 20.dp),
            contentAlignment = Alignment.Center,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (leadingIcon != null) Icon(painterResource(leadingIcon), contentDescription = null, tint = content, modifier = Modifier.size(20.dp))
                Text(text, style = style.text, color = content, textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

/**
 * CMP-06 main button: pink with a 5dp dark-pink edge. 56dp for screen-bottom actions,
 * [medium] = 50dp (Saved tab action row).
 */
@Composable
fun FilledEdgeButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    medium: Boolean = false,
    @DrawableRes leadingIcon: Int? = null,
    tone: FilledTone = FilledTone.Pink,
) = EdgeButton(
    text, onClick,
    EdgeStyle(
        container = tone.container, content = GanpanColors.onPrimary, edgeColor = tone.edge,
        edge = 5.dp, pressedEdge = 2.dp, border = null,
        minHeight = if (medium) 50.dp else 56.dp, text = if (medium) GanpanType.buttonSmall else GanpanType.button,
    ),
    enabled, leadingIcon, FilledEdgeButtonTag, modifier,
)

/** Colour of a filled button: pink, or green / red for the quiz feedback panel (PRD §4.11.4). */
enum class FilledTone(val container: Color, val edge: Color) {
    Pink(GanpanColors.primary, GanpanColors.primaryEdge),
    Success(GanpanColors.success, GanpanColors.successButtonEdge),
    Error(GanpanColors.error, GanpanColors.errorButtonEdge),
}

/** CMP-07 tonal button: pink container, 3dp edge. [small] = 40dp / 14sp (e.g. Start in the Quiz tab). */
@Composable
fun TonalEdgeButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    small: Boolean = false,
    @DrawableRes leadingIcon: Int? = null,
) = EdgeButton(
    text, onClick,
    EdgeStyle(
        container = GanpanColors.primaryContainer, content = GanpanColors.onPrimaryContainer, edgeColor = GanpanColors.outline,
        edge = 3.dp, pressedEdge = 1.dp, border = null,
        minHeight = if (small) 40.dp else 48.dp, text = if (small) GanpanType.label.copy(fontWeight = GanpanType.button.fontWeight) else GanpanType.buttonSmall,
    ),
    enabled, leadingIcon, TonalEdgeButtonTag, modifier,
)

/** CMP-08 outline button: white, 2dp pink border, 4dp edge, 50dp. */
@Composable
fun OutlineEdgeButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    @DrawableRes leadingIcon: Int? = null,
) = EdgeButton(
    text, onClick,
    EdgeStyle(
        container = GanpanColors.surface, content = GanpanColors.onPrimaryContainer, edgeColor = GanpanColors.outline,
        edge = 4.dp, pressedEdge = 1.dp, border = BorderStroke(2.dp, GanpanColors.outline),
        minHeight = 50.dp, text = GanpanType.buttonSmall,
    ),
    enabled, leadingIcon, OutlineEdgeButtonTag, modifier,
)

enum class TextButtonColor(val color: Color) {
    Default(GanpanColors.onPrimaryContainer), Danger(GanpanColors.error), Secondary(GanpanColors.textSecondary),
}

/** CMP-09 text button: 48dp, no background. */
@Composable
fun GanpanTextButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    color: TextButtonColor = TextButtonColor.Default,
    enabled: Boolean = true,
) {
    Box(
        modifier = modifier
            .clip(GanpanShapes.pill)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .heightIn(min = 48.dp)
            .padding(horizontal = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, style = GanpanType.buttonSmall, color = if (enabled) color.color else GanpanColors.textDisabled)
    }
}
