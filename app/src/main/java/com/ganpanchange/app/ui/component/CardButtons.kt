package com.ganpanchange.app.ui.component

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.ganpanchange.app.R
import com.ganpanchange.app.ui.theme.GanpanColors
import com.ganpanchange.app.ui.theme.GanpanShadow
import com.ganpanchange.app.ui.theme.edge
import com.ganpanchange.app.ui.theme.ganpanShadow

/** Where the heart sits (PRD CMP-11): on a card photo, in a list row, or bare on a Saved tile. */
enum class HeartStyle { OnCard, InList, Plain }

/**
 * CMP-11 save toggle: outline ♡ in pink, saved = filled ♥ in `heart` pink on a pink circle, with a 200ms pop.
 * 44dp visible, 48dp touch target. TalkBack says "Save sign" / "Remove from saved".
 */
@Composable
fun HeartButton(saved: Boolean, onToggle: () -> Unit, modifier: Modifier = Modifier, style: HeartStyle = HeartStyle.OnCard) {
    val pop = remember { Animatable(1f) }
    val first = remember { booleanArrayOf(true) }   // no pop on the first draw
    LaunchedEffect(saved) {
        if (first[0]) { first[0] = false; return@LaunchedEffect }
        pop.snapTo(1f)
        pop.animateTo(1f, keyframes { durationMillis = 200; 1.2f at 100 })
    }
    val label = stringResource(if (saved) R.string.unsave_sign else R.string.save_sign)
    val circle = when {
        style == HeartStyle.Plain -> Color.Transparent
        saved -> GanpanColors.primaryContainer
        style == HeartStyle.OnCard -> GanpanColors.surface
        else -> GanpanColors.background
    }
    Box(
        modifier
            .size(48.dp)
            .clip(CircleShape)
            .clickable(role = Role.Button, onClick = onToggle)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .size(44.dp)
                .then(if (style == HeartStyle.OnCard) Modifier.ganpanShadow(GanpanShadow.Button, CircleShape) else Modifier)
                .clip(CircleShape)
                .background(circle),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painterResource(if (saved) R.drawable.ms_favorite_fill else R.drawable.ms_favorite),
                contentDescription = null,
                tint = if (saved) GanpanColors.heart else GanpanColors.primary,
                modifier = Modifier.size(24.dp).scale(pop.value),
            )
        }
    }
}

enum class SpeakState { Ready, Playing, Unavailable }

/** Sizes of the speaker button (PRD CMP-12). Feedback = white circle inside the quiz feedback panel. */
enum class SpeakStyle(val size: Dp, val edge: Dp) { Card(40.dp, 4.dp), Sheet(48.dp, 4.dp), Scan(40.dp, 3.dp), Feedback(48.dp, 0.dp) }

/**
 * CMP-12 🔊 button: pink circle with a dark-pink edge; while playing the icon becomes `graphic_eq` and blinks.
 * Unavailable (no voice file, no Korean TTS) = grey, but still tappable so the app can explain why (DLG-03).
 */
@Composable
fun SpeakButton(
    state: SpeakState,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: SpeakStyle = SpeakStyle.Card,
    feedbackTint: Color = GanpanColors.primary,
) {
    val label = stringResource(if (state == SpeakState.Playing) R.string.playing else R.string.play_pronunciation)
    // Read while drawing only, so the blink does not recompose the button every frame (QA T-01).
    val blink: State<Float>? = if (state == SpeakState.Playing) {
        rememberInfiniteTransition(label = "speak").animateFloat(
            initialValue = 1f, targetValue = 0.4f,
            animationSpec = infiniteRepeatable(tween(400), RepeatMode.Reverse), label = "blink",
        )
    } else null
    val (container, icon) = when {
        state == SpeakState.Unavailable -> GanpanColors.surfaceVariant to GanpanColors.textDisabled
        style == SpeakStyle.Feedback -> GanpanColors.surface to feedbackTint
        else -> GanpanColors.primary to GanpanColors.onPrimary
    }
    val edge = if (state == SpeakState.Unavailable) 0.dp else style.edge
    Box(
        modifier
            .size(maxOf(48.dp, style.size + edge))
            .clip(CircleShape)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .size(style.size)
                .then(if (edge > 0.dp) Modifier.edge(GanpanColors.primaryEdge, edge) else Modifier)
                .clip(CircleShape)
                .background(container),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painterResource(if (state == SpeakState.Playing) R.drawable.ms_graphic_eq else R.drawable.ms_volume_up),
                contentDescription = null,
                tint = icon,
                modifier = Modifier.size(if (style.size > 40.dp) 24.dp else 20.dp).graphicsLayer { alpha = blink?.value ?: 1f },
            )
        }
    }
}
