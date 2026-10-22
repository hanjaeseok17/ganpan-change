package com.ganpanchange.app.ui.screen.saved

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.ganpanchange.app.R
import com.ganpanchange.app.ui.component.EmptyState
import com.ganpanchange.app.ui.component.FilledEdgeButton
import com.ganpanchange.app.ui.component.HeartButton
import com.ganpanchange.app.ui.component.HeartStyle
import com.ganpanchange.app.ui.component.OutlineEdgeButton
import com.ganpanchange.app.ui.component.sign.PhotoFit
import com.ganpanchange.app.ui.component.sign.SignImage
import com.ganpanchange.app.ui.theme.GanpanColors
import com.ganpanchange.app.ui.theme.GanpanShadow
import com.ganpanchange.app.ui.theme.GanpanShapes
import com.ganpanchange.app.ui.theme.GanpanType
import com.ganpanchange.app.ui.theme.ganpanShadow
import com.ganpanchange.domain.model.SignId

const val SavedGridTag = "savedGrid"

/**
 * SCR-30 Saved tab (PRD §4.13): Study / Quiz row and a two-column grid of white tiles (photo 96dp,
 * Jua word, meaning, ♥). Empty: CMP-15 with "Browse categories". Stateless.
 */
@Composable
fun SavedScreen(
    state: SavedUiState,
    onAction: (SavedAction) -> Unit,
    onStudy: () -> Unit,
    onQuiz: () -> Unit,
    onOpenCard: (SignId) -> Unit,
    onBrowse: () -> Unit,
) {
    when (state) {
        SavedUiState.Loading -> Unit
        SavedUiState.Empty -> EmptyState(
            icon = R.drawable.ms_favorite_fill,
            title = stringResource(R.string.no_saved),
            body = stringResource(R.string.no_saved_hint),
            actionText = stringResource(R.string.browse_categories),
            onAction = onBrowse,
        )
        is SavedUiState.List -> LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            modifier = Modifier.fillMaxSize().testTag(SavedGridTag),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 24.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(span = { GridItemSpan(2) }, key = "actions") {
                Row(Modifier.fillMaxWidth().padding(bottom = 4.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    FilledEdgeButton(stringResource(R.string.study), onStudy, Modifier.weight(1f), medium = true, leadingIcon = R.drawable.ms_play_arrow_fill)
                    OutlineEdgeButton(stringResource(R.string.tab_quiz), onQuiz, Modifier.weight(1f), leadingIcon = R.drawable.ms_quiz)
                }
            }
            items(state.tiles, key = { it.sign.id.value }) { tile ->
                SavedTileView(tile, onOpen = { onOpenCard(tile.sign.id) }, onUnsave = { onAction(SavedAction.Unsave(tile.sign.id)) })
            }
        }
    }
}

@Composable
private fun SavedTileView(tile: SavedTile, onOpen: () -> Unit, onUnsave: () -> Unit) {
    val shape = RoundedCornerShape(24.dp)
    Column(
        Modifier
            .heightIn(min = 168.dp)
            .ganpanShadow(GanpanShadow.Sh1, shape)
            .clip(shape)
            .background(GanpanColors.surface)
            .clickable(role = Role.Button, onClick = onOpen)
            .padding(8.dp),
    ) {
        SignImage(tile.sign, tile.photo, PhotoFit.Crop, Modifier.fillMaxWidth().height(96.dp).clip(GanpanShapes.tileThumb))
        Row(Modifier.fillMaxWidth().padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f).padding(start = 6.dp)) {
                Text(tile.sign.korean, style = GanpanType.koWordTile, color = GanpanColors.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(tile.meaning, style = GanpanType.tileMeaning, color = GanpanColors.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Box { HeartButton(saved = true, onToggle = onUnsave, style = HeartStyle.Plain) }
        }
    }
}
