package com.ganpanchange.app.ui.component

import androidx.annotation.DrawableRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ganpanchange.app.ui.theme.GanpanColors
import com.ganpanchange.app.ui.theme.GanpanShadow
import com.ganpanchange.app.ui.theme.GanpanShapes
import com.ganpanchange.app.ui.theme.GanpanType
import com.ganpanchange.app.ui.theme.ganpanShadow

const val ProgressBarTag = "GanpanProgressBar"

/**
 * CMP-18 white round icon button: 44dp circle with a pink shadow; the touch target grows to 48dp (NFR-21).
 * [selected] (e.g. shuffle on) = pink container and pink icon.
 */
@Composable
fun RoundIconButton(
    @DrawableRes icon: Int,
    contentDescription: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    iconTint: Color = GanpanColors.textPrimary,
) {
    // Outer box = 48dp touch target (clickable); inner box = the 44dp visible circle.
    Box(
        modifier = modifier
            .size(48.dp)
            .clip(CircleShape)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { if (contentDescription != null) this.contentDescription = contentDescription },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .ganpanShadow(GanpanShadow.Button, CircleShape)
                .clip(CircleShape)
                .background(if (selected) GanpanColors.primaryContainer else GanpanColors.surface),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painterResource(icon),
                contentDescription = null,
                tint = if (selected) GanpanColors.primary else iconTint,
                modifier = Modifier.size(24.dp),
            )
        }
    }
}

enum class ChipKind(val container: Color, val content: Color) {
    Default(GanpanColors.surfaceVariant, GanpanColors.textSecondary),
    Pronunciation(GanpanColors.chipPronunciation, GanpanColors.onChipPronunciation),
    Category(GanpanColors.chipCategory, GanpanColors.onChipCategory),
    Loanword(GanpanColors.chipLoanword, GanpanColors.onChipLoanword),
}

/** CMP-14 chip: 28dp pill, 12sp 800 (the pronunciation chip passes 13sp/15sp). */
@Composable
fun GanpanChip(
    text: String,
    modifier: Modifier = Modifier,
    kind: ChipKind = ChipKind.Default,
    fontSize: TextUnit = 12.sp,
) {
    Box(
        modifier = modifier
            .heightIn(min = 28.dp)
            .clip(GanpanShapes.pill)
            .background(kind.container)
            .padding(horizontal = 12.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, style = GanpanType.caption.copy(fontSize = fontSize, lineHeight = (fontSize.value + 6).sp), color = kind.content)
    }
}

/** CMP-17 hint pill: 28dp, pink container, one line. */
@Composable
fun HintPill(text: String, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .height(28.dp)
            .clip(GanpanShapes.pill)
            .background(GanpanColors.primaryContainer)
            .padding(horizontal = 14.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, style = GanpanType.caption, color = GanpanColors.onPrimaryContainer, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/** CMP-10 bar styles: standard 8dp, quiz 12dp with a darker band, tile 3dp on photos, white track on pink cards. */
enum class ProgressStyle(val height: Dp, val track: Color, val fill: Color, val band: Boolean) {
    Standard(8.dp, GanpanColors.primaryContainer, GanpanColors.primary, false),
    Quiz(12.dp, GanpanColors.primaryContainer, GanpanColors.primary, true),
    OnContainer(8.dp, GanpanColors.surface, GanpanColors.primary, false),
    OnPhoto(3.dp, GanpanColors.photoBarTrack, GanpanColors.photoBarFill, false),
}

/** CMP-10 progress bar; value changes animate over 250ms. Reports its value to TalkBack. */
@Composable
fun GanpanProgressBar(progress: Float, modifier: Modifier = Modifier, style: ProgressStyle = ProgressStyle.Standard) {
    val value = progress.coerceIn(0f, 1f)
    val animated by animateFloatAsState(value, tween(250), label = "progress")
    Box(
        modifier = modifier
            .testTag(ProgressBarTag)
            .semantics { progressBarRangeInfo = ProgressBarRangeInfo(value, 0f..1f) }
            .fillMaxWidth()
            .height(style.height)
            .clip(GanpanShapes.pill)
            .background(style.track),
    ) {
        Box(
            Modifier
                .fillMaxHeight()
                .fillMaxWidth(animated)
                .clip(GanpanShapes.pill)
                .background(style.fill)
                .then(
                    if (style.band) Modifier.drawBehind {
                        val band = 3.dp.toPx()
                        drawRoundRect(GanpanColors.quizBarBand, Offset(0f, size.height - band), Size(size.width, band), CornerRadius(band, band))
                    } else Modifier,
                ),
        )
    }
}

/** CMP-19 switch: 54 x 32dp, white 26dp thumb that slides 22dp. */
@Composable
fun GanpanSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    contentDescription: String? = null,
) {
    val track by animateColorAsState(if (checked) GanpanColors.primary else GanpanColors.outlineSoft, tween(150), label = "track")
    val thumbX by animateDpAsState(if (checked) 22.dp else 0.dp, tween(150), label = "thumb")
    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .toggleable(value = checked, role = Role.Switch, onValueChange = onCheckedChange)
            .semantics { if (contentDescription != null) this.contentDescription = contentDescription }
            .width(54.dp)
            .height(32.dp)
            .clip(GanpanShapes.pill)
            .background(track)
            .padding(3.dp),
    ) {
        Box(
            Modifier
                .offset { IntOffset(thumbX.roundToPx(), 0) }
                .size(26.dp)
                .ganpanShadow(GanpanShadow.Button, CircleShape)
                .clip(CircleShape)
                .background(GanpanColors.surface),
        )
    }
}
