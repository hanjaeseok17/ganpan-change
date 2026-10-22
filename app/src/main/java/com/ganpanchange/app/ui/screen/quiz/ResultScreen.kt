package com.ganpanchange.app.ui.screen.quiz

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.ganpanchange.app.R
import com.ganpanchange.app.ui.component.FilledEdgeButton
import com.ganpanchange.app.ui.component.GanpanSnackbarHost
import com.ganpanchange.app.ui.component.HeartButton
import com.ganpanchange.app.ui.component.HeartStyle
import com.ganpanchange.app.ui.component.OutlineEdgeButton
import com.ganpanchange.app.ui.component.SnackbarPlace
import com.ganpanchange.app.ui.component.TonalEdgeButton
import com.ganpanchange.app.ui.component.sign.PhotoFit
import com.ganpanchange.app.ui.component.sign.SignImage
import com.ganpanchange.app.ui.theme.GanpanColors
import com.ganpanchange.app.ui.theme.GanpanShadow
import com.ganpanchange.app.ui.theme.GanpanShapes
import com.ganpanchange.app.ui.theme.GanpanType
import com.ganpanchange.app.ui.theme.edge
import com.ganpanchange.app.ui.theme.ganpanShadow
import com.ganpanchange.domain.model.ScoreGrade
import com.ganpanchange.domain.model.SignId

/** SCR-22 quiz result (PRD §4.12). Stateless. */
@Composable
fun ResultScreen(
    state: ResultUiState?,
    snackbar: SnackbarHostState,
    onDone: () -> Unit,
    onToggleSave: (SignId) -> Unit,
    onSaveAll: () -> Unit,
    onOpenMissed: (MissedCard) -> Unit,
    onRetry: () -> Unit,
    onNewQuiz: () -> Unit,
) {
    Box(Modifier.fillMaxSize().background(GanpanColors.background)) {
        if (state != null) Column(
            Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(Modifier.fillMaxWidth().padding(top = 12.dp), contentAlignment = Alignment.CenterEnd) {
                TonalEdgeButton(stringResource(R.string.position_done), onClick = onDone, small = true)
            }
            ScoreRing(state)
            Text(
                stringResource(
                    when (state.grade) {
                        ScoreGrade.PERFECT -> R.string.grade_perfect
                        ScoreGrade.GREAT -> R.string.grade_great
                        ScoreGrade.GOOD -> R.string.grade_good
                        ScoreGrade.KEEP_PRACTICING -> R.string.grade_keep
                    },
                ),
                style = GanpanType.resultMsg, color = GanpanColors.textPrimary, textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 16.dp).semantics { heading() },
            )
            if (state.newBest) NewBestBadge()
            if (state.missed.isEmpty()) {
                Icon(painterResource(R.drawable.ms_celebration), null, tint = GanpanColors.primary, modifier = Modifier.padding(top = 24.dp).size(64.dp))
                Text(stringResource(R.string.all_right), style = GanpanType.body, color = GanpanColors.textSecondary, modifier = Modifier.padding(top = 8.dp))
            } else {
                Row(Modifier.fillMaxWidth().padding(top = 24.dp, bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("${stringResource(R.string.missed)} (${state.missed.size})", style = GanpanType.screenTitle, color = GanpanColors.textPrimary, modifier = Modifier.weight(1f))
                    TonalEdgeButton(stringResource(R.string.save_all), onClick = onSaveAll, small = true, enabled = state.canSaveAll)
                }
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    state.missed.forEach { m -> MissedRow(m, onOpen = { onOpenMissed(m) }, onToggle = { onToggleSave(m.sign.id) }) }
                }
            }
            Column(Modifier.fillMaxWidth().padding(top = 24.dp, bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (state.missed.isNotEmpty()) FilledEdgeButton(stringResource(R.string.retry_mistakes), onRetry, Modifier.fillMaxWidth())
                OutlineEdgeButton(stringResource(R.string.new_quiz), onNewQuiz, Modifier.fillMaxWidth())
            }
        }
        GanpanSnackbarHost(snackbar, SnackbarPlace.Other, Modifier.align(Alignment.BottomCenter).navigationBarsPadding())
    }
}

/** [A] 160dp ring that fills to the score in 800ms, "8/10" and "80%" inside, two dots. */
@Composable
private fun ScoreRing(state: ResultUiState) {
    val sweep = remember { Animatable(0f) }
    LaunchedEffect(state.percent) { sweep.animateTo(state.percent / 100f, tween(800)) }
    Box(Modifier.padding(top = 12.dp).size(200.dp), contentAlignment = Alignment.Center) {
        Box(Modifier.align(Alignment.TopStart).padding(16.dp).size(14.dp).background(GanpanColors.dotYellow, CircleShape))
        Box(Modifier.align(Alignment.BottomEnd).padding(18.dp).size(12.dp).background(GanpanColors.dotMint, CircleShape))
        Canvas(Modifier.size(160.dp)) {
            val stroke = 14.dp.toPx()
            drawCircle(GanpanColors.surface, radius = size.minDimension / 2 - stroke / 2)
            drawArc(GanpanColors.primaryContainer, 0f, 360f, false, style = Stroke(stroke))
            drawArc(GanpanColors.primary, -90f, 360f * sweep.value, false, style = Stroke(stroke, cap = StrokeCap.Round))
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("${state.correct}/${state.total}", style = GanpanType.score, color = GanpanColors.textPrimary)
            Text("${state.percent}%", style = GanpanType.countLabel, color = GanpanColors.textSecondary)
        }
    }
}

@Composable
private fun NewBestBadge() {
    Row(
        Modifier.padding(top = 10.dp).heightIn(min = 30.dp).edge(GanpanColors.goldEdge, 3.dp).clip(GanpanShapes.pill)
            .background(GanpanColors.gold).padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Icon(painterResource(R.drawable.ms_star_fill), null, tint = GanpanColors.onGold, modifier = Modifier.size(14.dp))
        Text(stringResource(R.string.new_best), style = GanpanType.chipStrong, color = GanpanColors.onGold)
    }
}

@Composable
private fun MissedRow(m: MissedCard, onOpen: () -> Unit, onToggle: () -> Unit) {
    val shape = RoundedCornerShape(22.dp)
    Row(
        Modifier.fillMaxWidth().heightIn(min = 72.dp).ganpanShadow(GanpanShadow.Sh1, shape).clip(shape).background(GanpanColors.surface)
            .clickable(role = Role.Button, onClick = onOpen).padding(8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        SignImage(m.sign, m.photo, PhotoFit.Crop, Modifier.size(56.dp).clip(GanpanShapes.thumb))
        Column(Modifier.weight(1f)) {
            Text(m.sign.korean, style = GanpanType.koWordTile, color = GanpanColors.textPrimary)
            Text(m.meaning, style = GanpanType.label, color = GanpanColors.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        HeartButton(m.saved, onToggle, style = HeartStyle.InList)
    }
}
