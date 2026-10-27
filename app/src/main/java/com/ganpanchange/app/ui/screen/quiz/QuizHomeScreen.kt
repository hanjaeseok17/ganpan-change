package com.ganpanchange.app.ui.screen.quiz

import android.text.format.DateFormat
import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.ganpanchange.app.R
import com.ganpanchange.app.ui.component.TonalEdgeButton
import com.ganpanchange.app.ui.component.sign.PhotoFit
import com.ganpanchange.app.ui.component.sign.SignImage
import com.ganpanchange.app.ui.resolve
import com.ganpanchange.app.ui.theme.GanpanColors
import com.ganpanchange.app.ui.theme.GanpanShadow
import com.ganpanchange.app.ui.theme.GanpanShapes
import com.ganpanchange.app.ui.theme.GanpanType
import com.ganpanchange.app.ui.theme.ganpanShadow
import com.ganpanchange.domain.model.DeckId
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

const val QuizListTag = "quizList"

/** SCR-20 Quiz tab (PRD §4.10): lavender info card, "Choose a category", one row per deck. Stateless. */
@Composable
fun QuizHomeScreen(state: QuizHomeUiState, onStart: (DeckId) -> Unit) {
    if (state !is QuizHomeUiState.Ready) return
    LazyColumn(
        Modifier.fillMaxSize().testTag(QuizListTag),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "info") { InfoCard(state.canListen) }
        item(key = "title") {
            Text(
                stringResource(R.string.choose_category), style = GanpanType.screenTitle, color = GanpanColors.textPrimary,
                modifier = Modifier.padding(top = 4.dp).semantics { heading() },
            )
        }
        items(state.rows, key = { it.deck.key }) { row -> QuizRow(row) { onStart(row.deck) } }
    }
}

@Composable
private fun InfoCard(canListen: Boolean) {
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(GanpanColors.quizInfo).padding(horizontal = 18.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(stringResource(R.string.quiz_per_round), style = GanpanType.screenTitle, color = GanpanColors.onQuizInfo)
        TypeLine(R.drawable.ms_image, stringResource(R.string.quiz_type_a), enabled = true)
        TypeLine(R.drawable.ms_translate, stringResource(R.string.quiz_type_b), enabled = true)
        TypeLine(
            R.drawable.ms_hearing,
            stringResource(R.string.quiz_type_c) + if (canListen) "" else " · " + stringResource(R.string.needs_voice),
            enabled = canListen,
        )
    }
}

@Composable
private fun TypeLine(@DrawableRes icon: Int, text: String, enabled: Boolean) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Box(Modifier.size(30.dp).background(GanpanColors.surface, CircleShape), contentAlignment = Alignment.Center) {
            Icon(painterResource(icon), null, tint = if (enabled) GanpanColors.quizInfoIcon else GanpanColors.textDisabled, modifier = Modifier.size(18.dp))
        }
        Text(text, style = GanpanType.label, color = if (enabled) GanpanColors.onQuizInfo else GanpanColors.textDisabled)
    }
}

@Composable
private fun QuizRow(row: QuizRowUi, onStart: () -> Unit) {
    val shape = RoundedCornerShape(24.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 72.dp)
            .ganpanShadow(GanpanShadow.Sh1, shape)
            .clip(shape)
            .background(GanpanColors.surface)
            .clickable(enabled = row.enabled, role = Role.Button, onClick = onStart)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        row.thumbnail?.let { SignImage(it.sign, it.photo, PhotoFit.Crop, Modifier.size(46.dp).clip(GanpanShapes.thumb)) }
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                if (row.deck == DeckId.Saved) Icon(painterResource(R.drawable.ms_favorite_fill), null, tint = GanpanColors.heart, modifier = Modifier.size(18.dp))
                Text(row.title.resolve(), style = GanpanType.rowName, color = GanpanColors.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Text(subtitle(row), style = GanpanType.caption.copy(fontWeight = GanpanType.label.fontWeight), color = GanpanColors.textSecondary, maxLines = 2)
        }
        TonalEdgeButton(stringResource(R.string.start), onClick = onStart, small = true, enabled = row.enabled)
    }
}

/** "Paused at 4/10 · Best 80% · Oct 7", "3 signs · Best 80%", "Not taken yet", "Save some signs first." */
@Composable
private fun subtitle(row: QuizRowUi): String {
    if (!row.enabled) return stringResource(R.string.save_first)
    val locale = LocalConfiguration.current.locales[0]
    val dateFormat = remember(locale) { DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, "MMMd"), locale) }
    val parts = mutableListOf<String>()
    row.paused?.let { (d, t) -> parts += stringResource(R.string.quiz_paused, d, t) }
    if (row.deck == DeckId.Saved) parts += pluralStringResource(R.plurals.signs_count, row.count, row.count)
    val best = row.best
    when {
        best != null -> {
            parts += "${stringResource(R.string.best_label)} ${best.percent}%"
            if (row.deck != DeckId.Saved) parts += dateFormat.format(Instant.ofEpochMilli(best.atMillis).atZone(ZoneId.systemDefault()))
        }
        // A paused quiz is already "taken": "Paused at 1/10 · Not taken yet" contradicted itself (QA T-05).
        row.deck != DeckId.Saved && row.paused == null -> parts += stringResource(R.string.not_taken)
    }
    return parts.joinToString(" · ")
}
