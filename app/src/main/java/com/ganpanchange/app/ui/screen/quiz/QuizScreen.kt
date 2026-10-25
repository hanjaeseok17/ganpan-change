package com.ganpanchange.app.ui.screen.quiz

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.ganpanchange.app.R
import com.ganpanchange.app.ui.component.FilledEdgeButton
import com.ganpanchange.app.ui.component.FilledTone
import com.ganpanchange.app.ui.component.GanpanProgressBar
import com.ganpanchange.app.ui.component.ProgressStyle
import com.ganpanchange.app.ui.component.SpeakButton
import com.ganpanchange.app.ui.component.SpeakState
import com.ganpanchange.app.ui.component.SpeakStyle
import com.ganpanchange.app.ui.component.SubTopBar
import com.ganpanchange.app.ui.component.sign.PhotoFit
import com.ganpanchange.app.ui.component.sign.SignImage
import com.ganpanchange.app.ui.resolve
import com.ganpanchange.app.ui.theme.GanpanColors
import com.ganpanchange.app.ui.theme.GanpanShadow
import com.ganpanchange.app.ui.theme.GanpanShapes
import com.ganpanchange.app.ui.theme.GanpanType
import com.ganpanchange.app.ui.theme.edge
import com.ganpanchange.app.ui.theme.ganpanShadow
import com.ganpanchange.domain.model.QuestionType

const val ChoiceTag = "choice"
const val FeedbackTag = "feedback"

/** SCR-21 quiz question (PRD §4.11). Stateless; dialogs are drawn by the Route. */
@Composable
fun QuizScreen(state: QuizUiState, onAction: (QuizAction) -> Unit) {
    Box(Modifier.fillMaxSize().background(GanpanColors.background)) {
        if (state is QuizUiState.Playing) Playing(state, onAction)
    }
}

@Composable
private fun Playing(s: QuizUiState.Playing, onAction: (QuizAction) -> Unit) {
    Box(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
        Column(Modifier.fillMaxSize()) {
            SubTopBar(
                title = s.title.resolve(),
                navIcon = R.drawable.ms_close,
                navDescription = stringResource(R.string.close),
                onNav = { onAction(QuizAction.RequestQuit) },
                actions = {
                    Box(Modifier.width(48.dp), contentAlignment = Alignment.Center) {
                        Text("${s.number}/${s.total}", style = GanpanType.quizCount, color = GanpanColors.primary)
                    }
                },
            )
            GanpanProgressBar(s.progress, Modifier.padding(horizontal = 20.dp), ProgressStyle.Quiz)
            Column(
                Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    // After an answer the panel covers the bottom: leave room to scroll the choices out from under it.
                    .padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = if (s.answered) 220.dp else 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                QuestionArea(s, onAction)
                Text(
                    stringResource(
                        when (s.type) {
                            QuestionType.SIGN_TO_MEANING -> R.string.question_a
                            QuestionType.MEANING_TO_WORD -> R.string.question_b
                            QuestionType.LISTEN_TO_WORD -> R.string.question_c
                        },
                    ),
                    style = GanpanType.question, color = GanpanColors.textPrimary, textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 16.dp, bottom = 14.dp),
                )
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    s.choices.forEachIndexed { i, text -> Choice(i, text, s) { onAction(QuizAction.Answer(i)) } }
                }
            }
        }
        AnimatedVisibility(
            visible = s.answered,
            modifier = Modifier.align(Alignment.BottomCenter),
            enter = slideInVertically(tween(200)) { it },
        ) { Feedback(s, onAction) }
    }
}

/** [A] 300dp question area: photo card (A), big meaning (B) or the big speaker (C). */
@Composable
private fun QuestionArea(s: QuizUiState.Playing, onAction: (QuizAction) -> Unit) {
    val card = Modifier.ganpanShadow(GanpanShadow.Sh2, GanpanShapes.quizCard).clip(GanpanShapes.quizCard).background(GanpanColors.surface)
    when (s.type) {
        QuestionType.SIGN_TO_MEANING -> Box(
            card.then(if (s.photo != null) Modifier.width(231.dp) else Modifier.fillMaxWidth()).height(300.dp).padding(12.dp),
        ) {
            SignImage(
                s.sign, s.photo, PhotoFit.Whole,
                Modifier.fillMaxSize().clip(GanpanShapes.quizPhoto).then(if (s.photo != null) Modifier.aspectRatio(3f / 4f) else Modifier),
            )
        }
        QuestionType.MEANING_TO_WORD -> Box(card.fillMaxWidth().height(300.dp).padding(20.dp), contentAlignment = Alignment.Center) {
            Text(s.meaning, style = GanpanType.quizMeaning, color = GanpanColors.primary, textAlign = TextAlign.Center)
        }
        QuestionType.LISTEN_TO_WORD -> Column(
            card.fillMaxWidth().height(300.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            val label = stringResource(R.string.listen_again)
            Box(
                Modifier
                    .size(96.dp)
                    .edge(GanpanColors.primaryEdge, 5.dp)
                    .clip(CircleShape)
                    .background(GanpanColors.primary)
                    .clickable(role = Role.Button, onClick = { onAction(QuizAction.Speak) })
                    .semantics { contentDescription = label },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painterResource(if (s.playingId == s.sign.id) R.drawable.ms_graphic_eq else R.drawable.ms_volume_up),
                    null, tint = GanpanColors.onPrimary, modifier = Modifier.size(40.dp),
                )
            }
            Text(label, style = GanpanType.caption, color = GanpanColors.textSecondary, modifier = Modifier.padding(top = 12.dp))
        }
    }
}

/** [C] one choice (PRD §4.11.3): default, right (green ✔), picked wrong (red ✖), the rest greyed after answering. */
@Composable
private fun Choice(i: Int, text: String, s: QuizUiState.Playing, onClick: () -> Unit) {
    val right = s.answered && i == s.correctIndex
    val wrong = s.answered && i == s.answer && i != s.correctIndex
    val (container, border, edgeColor, content) = when {
        right -> listOf(GanpanColors.successContainer, GanpanColors.success, GanpanColors.successEdge, GanpanColors.onSuccessContainer)
        wrong -> listOf(GanpanColors.errorContainer, GanpanColors.error, GanpanColors.errorEdge, GanpanColors.onErrorContainer)
        s.answered -> listOf(GanpanColors.surface, GanpanColors.outlineSoft, GanpanColors.outlineSoft, GanpanColors.textDisabled)
        else -> listOf(GanpanColors.surface, GanpanColors.outlineSoft, GanpanColors.outlineSoft, GanpanColors.textPrimary)
    }
    val shape = RoundedCornerShape(20.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 54.dp)
            .raisedEdge(edgeColor)
            .clip(shape)
            .background(container)
            .border(2.dp, border, shape)
            .clickable(enabled = !s.answered, role = Role.Button, onClick = onClick)
            .padding(start = 18.dp, top = 12.dp, end = 14.dp, bottom = 12.dp)
            .testTag("$ChoiceTag$i"),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text, style = if (s.koreanChoices) GanpanType.koChoice else GanpanType.choice, color = content, modifier = Modifier.weight(1f))
        if (right) Icon(painterResource(R.drawable.ms_check_circle_fill), null, tint = GanpanColors.success, modifier = Modifier.size(28.dp))
        if (wrong) Icon(painterResource(R.drawable.ms_cancel_fill), null, tint = GanpanColors.error, modifier = Modifier.size(28.dp))
    }
}

/** 4dp raised edge drawn under the choice (its "3D" bottom), same 20dp corners. */
private fun Modifier.raisedEdge(color: Color): Modifier = drawBehind {
    drawRoundRect(color, topLeft = Offset(0f, 4.dp.toPx()), size = size, cornerRadius = CornerRadius(20.dp.toPx()))
}

/** Feedback panel (PRD §4.11.4): green or red sheet with the answer, 🔊, and Next / See results. */
@Composable
private fun Feedback(s: QuizUiState.Playing, onAction: (QuizAction) -> Unit) {
    val ok = s.wasCorrect
    Column(
        Modifier
            .fillMaxWidth()
            .ganpanShadow(GanpanShadow.Sh2, GanpanShapes.sheet)
            .clip(GanpanShapes.sheet)
            .background(if (ok) GanpanColors.successContainer else GanpanColors.errorContainer)
            .padding(start = 20.dp, top = 18.dp, end = 20.dp, bottom = 30.dp)
            .testTag(FeedbackTag),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(
                        painterResource(if (ok) R.drawable.ms_check_circle_fill else R.drawable.ms_cancel_fill), null,
                        tint = if (ok) GanpanColors.successTitle else GanpanColors.errorTitle, modifier = Modifier.size(24.dp),
                    )
                    Text(
                        stringResource(if (ok) R.string.answer_correct else R.string.answer_wrong),
                        style = GanpanType.feedbackTitle, color = if (ok) GanpanColors.successTitle else GanpanColors.errorTitle,
                    )
                }
                Text(
                    listOfNotNull(s.sign.korean, s.pronunciation, s.meaning).joinToString(" · "),
                    style = GanpanType.feedbackInfo, color = GanpanColors.textNote,
                )
            }
            SpeakButton(
                state = when {
                    s.playingId == s.sign.id -> SpeakState.Playing
                    s.canSpeak -> SpeakState.Ready
                    else -> SpeakState.Unavailable
                },
                onClick = { onAction(QuizAction.Speak) },
                style = SpeakStyle.Feedback,
                feedbackTint = if (ok) GanpanColors.success else GanpanColors.error,
            )
        }
        FilledEdgeButton(
            text = stringResource(if (s.isLast) R.string.see_results else R.string.next) + if (s.isLast) "" else "  →",
            onClick = { onAction(QuizAction.Next) },
            modifier = Modifier.fillMaxWidth(),
            tone = if (ok) FilledTone.Success else FilledTone.Error,
        )
    }
}
