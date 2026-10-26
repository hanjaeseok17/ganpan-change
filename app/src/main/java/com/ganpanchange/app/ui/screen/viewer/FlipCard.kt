package com.ganpanchange.app.ui.screen.viewer

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ganpanchange.app.R
import com.ganpanchange.app.ui.component.ChipKind
import com.ganpanchange.app.ui.component.GanpanChip
import com.ganpanchange.app.ui.component.HeartButton
import com.ganpanchange.app.ui.component.SpeakButton
import com.ganpanchange.app.ui.component.SpeakState
import androidx.compose.foundation.layout.Row
import com.ganpanchange.app.ui.component.sign.PhotoFit
import com.ganpanchange.app.ui.component.sign.SignImage
import com.ganpanchange.app.ui.theme.GanpanColors
import com.ganpanchange.app.ui.theme.GanpanShadow
import com.ganpanchange.app.ui.theme.GanpanShapes
import com.ganpanchange.app.ui.theme.GanpanType
import com.ganpanchange.app.ui.theme.ganpanShadow
import com.ganpanchange.domain.model.Loanword

private const val FLIP_MS = 300

const val CardBackTag = "cardBack"

/**
 * Tap to flip (PRD §4.2.4): Y-axis turn in 300ms. The 3D camera is only used while turning;
 * at rest the card is flat. The back faces the user un-mirrored.
 */
@Composable
fun FlipCard(
    card: ViewerCard,
    flipped: Boolean,
    saved: Boolean,
    onToggleSave: () -> Unit,
    speak: SpeakState,
    onSpeak: () -> Unit,
    onTap: () -> Unit,
) {
    val angle by animateFloatAsState(if (flipped) 180f else 0f, tween(FLIP_MS), label = "flip")
    val label = stringResource(if (flipped) R.string.card_back else R.string.card_front)
    Box(
        Modifier
            .fillMaxSize()
            .graphicsLayer {
                rotationY = angle
                cameraDistance = 12f * density
            }
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, role = Role.Button, onClickLabel = label, onClick = onTap),
        contentAlignment = Alignment.Center,
    ) {
        if (angle <= 90f) CardFront(card, saved, onToggleSave)
        else Box(Modifier.fillMaxSize().graphicsLayer { rotationY = 180f }) {
            CardBack(card, speak, onSpeak)
            HeartButton(saved, onToggleSave, Modifier.align(Alignment.TopEnd).padding(top = 22.dp, end = 22.dp))
        }
    }
}

/** Card back (PRD §4.8.2): page-sized white card; content scrolls inside the card. */
@Composable
private fun CardBack(card: ViewerCard, speak: SpeakState, onSpeak: () -> Unit) {
    Column(
        Modifier
            .fillMaxSize()
            .ganpanShadow(GanpanShadow.Sh2, GanpanShapes.studyCard)
            .clip(GanpanShapes.studyCard)
            .background(GanpanColors.surface)
            .verticalScroll(rememberScrollState())
            .testTag(CardBackTag),
    ) {
        if (card.photo != null) {
            // QA-05: a 4:3 crop leaves room for the meaning and note, so they show without scrolling.
            SignImage(
                card.sign, card.photo, PhotoFit.Crop,
                Modifier.padding(start = 12.dp, top = 12.dp, end = 12.dp).fillMaxWidth().aspectRatio(4f / 3f).clip(GanpanShapes.cardPhoto),
            )
        }
        Column(
            Modifier.fillMaxWidth().padding(start = 18.dp, top = 14.dp, end = 18.dp, bottom = 18.dp),
            verticalArrangement = Arrangement.spacedBy(0.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(card.sign.korean, style = GanpanType.koWordCard, color = GanpanColors.textPrimary)
                SpeakButton(speak, onSpeak)
            }
            card.pronunciation?.let {
                GanpanChip(it, Modifier.padding(top = 4.dp), ChipKind.Pronunciation, fontSize = 13.sp)
            }
            Text(card.meaning, style = GanpanType.meaningCard, color = GanpanColors.primary, modifier = Modifier.padding(top = 10.dp))
            card.loanword?.let { GanpanChip(loanText(it), Modifier.padding(top = 8.dp), ChipKind.Loanword) }
            if (card.note.isNotEmpty()) {
                Text(card.note, style = GanpanType.note, color = GanpanColors.textNote, modifier = Modifier.padding(top = 6.dp))
            }
            GanpanChip("#${card.category}", Modifier.padding(top = 14.dp), ChipKind.Category)
        }
    }
}

/** "from café" in the UI language, naming the source language where the language does (FR-13). */
@Composable
private fun loanText(loan: Loanword): String = stringResource(
    when (loan.language?.value) {
        "en" -> R.string.loan_en
        "fr" -> R.string.loan_fr
        else -> R.string.loan_other
    },
    loan.word,
)
