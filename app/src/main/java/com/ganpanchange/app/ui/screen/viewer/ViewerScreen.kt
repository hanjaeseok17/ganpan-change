package com.ganpanchange.app.ui.screen.viewer

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import com.ganpanchange.app.R
import com.ganpanchange.app.ui.component.FilledEdgeButton
import com.ganpanchange.app.ui.component.GanpanTextButton
import com.ganpanchange.app.ui.component.OutlineEdgeButton
import com.ganpanchange.app.ui.component.TextButtonColor
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.text.style.TextAlign
import com.ganpanchange.app.ui.component.GanpanProgressBar
import com.ganpanchange.app.ui.component.GanpanSnackbarHost
import com.ganpanchange.app.ui.component.HeartButton
import com.ganpanchange.app.ui.component.HintPill
import com.ganpanchange.app.ui.component.SpeakState
import com.ganpanchange.app.ui.component.RoundIconButton
import com.ganpanchange.app.ui.component.SnackbarPlace
import com.ganpanchange.app.ui.component.SubTopBar
import com.ganpanchange.app.ui.component.sign.PhotoFit
import com.ganpanchange.app.ui.component.sign.SignBoard
import com.ganpanchange.app.ui.component.sign.SignImage
import com.ganpanchange.app.ui.resolve
import com.ganpanchange.app.ui.theme.GanpanColors
import com.ganpanchange.app.ui.theme.GanpanShadow
import com.ganpanchange.app.ui.theme.GanpanShapes
import com.ganpanchange.app.ui.theme.GanpanType
import com.ganpanchange.app.ui.theme.edge
import com.ganpanchange.app.ui.theme.ganpanShadow

const val ViewerPagerTag = "viewerPager"
const val PositionTag = "position"

/** SCR-11 card viewer, front side (PRD §4.8.1). Stateless: state in, actions out. */
@Composable
fun ViewerScreen(
    state: ViewerUiState,
    snackbar: SnackbarHostState,
    onAction: (ViewerAction) -> Unit,
    onClose: () -> Unit,
    onTakeQuiz: () -> Unit,
) {
    Box(Modifier.fillMaxSize().background(GanpanColors.background)) {
        if (state is ViewerUiState.Ready) ViewerContent(state, onAction, onClose, onTakeQuiz)
        GanpanSnackbarHost(snackbar, SnackbarPlace.Viewer, Modifier.align(Alignment.BottomCenter).navigationBarsPadding())
    }
}

@Composable
private fun ViewerContent(state: ViewerUiState.Ready, onAction: (ViewerAction) -> Unit, onClose: () -> Unit, onTakeQuiz: () -> Unit) {
    val pager = rememberPagerState(initialPage = state.index) { state.total + 1 }
    val index by rememberUpdatedState(state.index)
    // Buttons and shuffle change the index in the ViewModel; the pager follows.
    LaunchedEffect(state.index, state.cards) { if (pager.currentPage != state.index) pager.animateScrollToPage(state.index) }
    // A page the pager settled on by itself was a swipe.
    // Only one card can show its back; moving to another page turns it to the front again (DECK-23).
    var flippedPage by remember { mutableStateOf<Int?>(null) }
    LaunchedEffect(pager.currentPage, state.cards) { flippedPage = null }
    LaunchedEffect(pager) {
        snapshotFlow { pager.settledPage }.collect { page -> if (page != index) onAction(ViewerAction.Move(page, swiped = true)) }
    }

    Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
        SubTopBar(
            title = state.title.resolve(),
            navIcon = R.drawable.ms_close,
            navDescription = stringResource(R.string.close),
            onNav = onClose,
            actions = {
                RoundIconButton(
                    icon = if (state.shuffled) R.drawable.ms_shuffle_on else R.drawable.ms_shuffle,
                    contentDescription = stringResource(R.string.shuffle),
                    onClick = { onAction(ViewerAction.ToggleShuffle) },
                    selected = state.shuffled,
                    iconTint = if (state.shuffled) GanpanColors.primary else GanpanColors.textPrimary,
                )
            },
        )
        HorizontalPager(
            state = pager,
            modifier = Modifier.weight(1f).fillMaxWidth().testTag(ViewerPagerTag),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
            pageSpacing = 12.dp,
        ) { page ->
            val card = state.cards.getOrNull(page)
            if (card != null) {
                val speak = when (card.sign.id) {
                    state.playingId -> SpeakState.Playing
                    in state.speakable -> SpeakState.Ready
                    else -> SpeakState.Unavailable
                }
                FlipCard(
                    card, flipped = flippedPage == page, saved = card.sign.id in state.savedIds,
                    onToggleSave = { onAction(ViewerAction.ToggleSave(card.sign.id)) },
                    speak = speak, onSpeak = { onAction(ViewerAction.Speak(card.sign)) },
                ) {
                    if (flippedPage != page) onAction(ViewerAction.Flipped) else onAction(ViewerAction.StopSpeaking)
                    flippedPage = if (flippedPage == page) null else page
                }
            } else DonePage(state.total, onTakeQuiz, onStartOver = { onAction(ViewerAction.StartOver) }, onBack = onClose)
        }
        Box(Modifier.fillMaxWidth().height(36.dp), contentAlignment = Alignment.Center) {
            if (state.hintVisible && !state.onDonePage) HintPill(stringResource(R.string.flip_hint))
        }
        Row(
            Modifier.fillMaxWidth().heightIn(min = 76.dp).padding(horizontal = 24.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            StepButton(R.drawable.ms_chevron_left, stringResource(R.string.prev_sign), state.canGoBack, filled = false) { onAction(ViewerAction.Previous) }
            Box(
                Modifier.heightIn(min = 36.dp).clip(GanpanShapes.pill).background(GanpanColors.surface)
                    .padding(horizontal = 16.dp, vertical = 6.dp).testTag(PositionTag),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    if (state.onDonePage) stringResource(R.string.position_done) else "${state.index + 1} / ${state.total}",
                    style = GanpanType.position, color = GanpanColors.textPrimary,
                )
            }
            StepButton(R.drawable.ms_chevron_right, stringResource(R.string.next_sign), state.canGoNext, filled = true) { onAction(ViewerAction.Next) }
        }
        GanpanProgressBar(state.progress, Modifier.padding(start = 24.dp, end = 24.dp, bottom = 14.dp))
    }
}

/**
 * [B] study card, front: the largest 3:4 photo that fits the page inside a 12dp white frame (PRD §4.8.1),
 * or a page-sized card with the drawn sign. The "Tap to reveal" chip sits 28dp above the card's bottom.
 */
@Composable
internal fun CardFront(card: ViewerCard, saved: Boolean, onToggleSave: () -> Unit) {
    BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        val cardModifier = if (card.photo != null) {
            val w = min(maxWidth - 24.dp, (maxHeight - 24.dp) * 3 / 4)
            Modifier.size(w + 24.dp, w * 4 / 3 + 24.dp)
        } else Modifier.fillMaxSize()
        Box(
            cardModifier
                .ganpanShadow(GanpanShadow.Sh2, GanpanShapes.studyCard)
                .clip(GanpanShapes.studyCard)
                .background(GanpanColors.surface)
                .padding(12.dp),
        ) {
            val image = Modifier.fillMaxSize().clip(GanpanShapes.cardPhoto)
            if (card.photo != null) SignImage(card.sign, card.photo, PhotoFit.Whole, image.aspectRatio(3f / 4f))
            else SignImage(card.sign, null, PhotoFit.Whole, image)
            RevealChip(Modifier.align(Alignment.BottomCenter).padding(bottom = 16.dp))
            HeartButton(saved, onToggleSave, Modifier.align(Alignment.TopEnd).padding(top = 10.dp, end = 10.dp))
        }
    }
}

/**
 * [C] pink chip that blinks every 1.4s (PRD §4.2.4). Taps go through to the card.
 * The blink is read only while drawing the layer: reading it in composition re-recorded the text 60 times a
 * second, which filled the GPU text cache until screen changes froze for ~10 s on a Galaxy Tab (QA T-01).
 */
@Composable
private fun RevealChip(modifier: Modifier = Modifier) {
    val blink = rememberInfiniteTransition(label = "reveal").animateFloat(
        initialValue = 1f, targetValue = 0.55f, animationSpec = infiniteRepeatable(tween(700), RepeatMode.Reverse), label = "blink",
    )
    Row(
        modifier
            .graphicsLayer { alpha = blink.value }
            .heightIn(min = 40.dp)
            .edge(GanpanColors.primaryEdge, 3.dp)
            .clip(GanpanShapes.pill)
            .background(GanpanColors.primary)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Icon(painterResource(R.drawable.ms_touch_app), contentDescription = null, tint = GanpanColors.onPrimary, modifier = Modifier.size(18.dp))
        Text(stringResource(R.string.tap_reveal), style = GanpanType.chipStrong, color = GanpanColors.onPrimary)
    }
}

/** [E] 52dp ‹ (white, outlined) and › (pink) buttons; disabled = grey without the raised edge. */
@Composable
private fun StepButton(@DrawableRes icon: Int, label: String, enabled: Boolean, filled: Boolean, onClick: () -> Unit) {
    val container = when {
        !enabled -> GanpanColors.surfaceVariant
        filled -> GanpanColors.primary
        else -> GanpanColors.surface
    }
    val tint = when {
        !enabled -> GanpanColors.textDisabled
        filled -> GanpanColors.onPrimary
        else -> GanpanColors.primary
    }
    Box(
        Modifier
            .size(56.dp)
            .clip(CircleShape)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .size(52.dp)
                .then(if (enabled) Modifier.edge(if (filled) GanpanColors.primaryEdge else GanpanColors.outline, 4.dp) else Modifier)
                .clip(CircleShape)
                .background(container)
                .then(if (enabled && !filled) Modifier.border(2.dp, GanpanColors.outline, CircleShape) else Modifier),
            contentAlignment = Alignment.Center,
        ) { Icon(painterResource(icon), contentDescription = null, tint = tint) }
    }
}

/**
 * SCR-12 all-seen page (PRD §4.9): the page after the last card. Celebration circle with two dots,
 * "You've seen all N signs!", Take quiz, Shuffle & start over, Back to categories.
 */
@Composable
private fun DonePage(count: Int, onTakeQuiz: () -> Unit, onStartOver: () -> Unit, onBack: () -> Unit) {
    Column(
        Modifier
            .fillMaxSize()
            .ganpanShadow(GanpanShadow.Sh2, GanpanShapes.studyCard)
            .clip(GanpanShapes.studyCard)
            .background(GanpanColors.surface)
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
    ) {
        Box(Modifier.size(150.dp), contentAlignment = Alignment.Center) {
            Box(Modifier.size(122.dp).background(GanpanColors.primaryContainer, CircleShape), contentAlignment = Alignment.Center) {
                Icon(painterResource(R.drawable.ms_celebration), contentDescription = null, tint = GanpanColors.primary, modifier = Modifier.size(60.dp))
            }
            Box(Modifier.align(Alignment.TopStart).padding(8.dp).size(14.dp).background(GanpanColors.dotYellow, CircleShape))
            Box(Modifier.align(Alignment.BottomEnd).padding(10.dp).size(12.dp).background(GanpanColors.dotLavender, CircleShape))
        }
        Text(
            pluralStringResource(R.plurals.seen_all, count, count),
            style = GanpanType.doneTitle, color = GanpanColors.textPrimary, textAlign = TextAlign.Center,
            modifier = Modifier.semantics { heading() },
        )
        Text(stringResource(R.string.ready_quiz), style = GanpanType.body, color = GanpanColors.textSecondary, textAlign = TextAlign.Center)
        FilledEdgeButton(stringResource(R.string.take_quiz), onClick = onTakeQuiz, modifier = Modifier.fillMaxWidth().padding(top = 8.dp))
        OutlineEdgeButton(stringResource(R.string.start_over), onClick = onStartOver, modifier = Modifier.fillMaxWidth())
        GanpanTextButton(stringResource(R.string.back_to_categories), onClick = onBack, color = TextButtonColor.Secondary)
    }
}
