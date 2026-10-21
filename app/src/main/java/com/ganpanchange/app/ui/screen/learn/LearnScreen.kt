package com.ganpanchange.app.ui.screen.learn

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.ganpanchange.app.R
import com.ganpanchange.app.ui.component.CategoryTile
import com.ganpanchange.app.ui.component.ContinueCard
import com.ganpanchange.app.ui.component.sign.PhotoFit
import com.ganpanchange.app.ui.component.sign.SignImage
import com.ganpanchange.app.ui.nav.ScanMode
import com.ganpanchange.app.ui.resolve
import com.ganpanchange.app.ui.theme.GanpanColors
import com.ganpanchange.app.ui.theme.GanpanShadow
import com.ganpanchange.app.ui.theme.GanpanType
import com.ganpanchange.app.ui.theme.edge
import com.ganpanchange.app.ui.theme.ganpanShadow
import com.ganpanchange.domain.model.DeckId
import com.ganpanchange.domain.model.SignId

const val LearnGridTag = "learnGrid"

/**
 * SCR-10 Learn tab (PRD §4.7): [A] photo-translate buttons, [B] Continue card, [C] "Categories · 60 signs",
 * [D] photo grid (All Signs two columns wide, then categories in data order). Stateless.
 */
@Composable
fun LearnScreen(
    state: LearnUiState,
    onOpenDeck: (DeckId, SignId?) -> Unit,
    onScan: (ScanMode) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (state !is LearnUiState.Ready) return
    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        modifier = modifier.fillMaxSize().testTag(LearnGridTag),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 24.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(span = { GridItemSpan(2) }, key = "scan") {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ScanButton(R.drawable.ms_photo_camera, stringResource(R.string.scan_camera), Modifier.weight(1f)) { onScan(ScanMode.Camera) }
                ScanButton(R.drawable.ms_add_photo_alternate, stringResource(R.string.scan_pick), Modifier.weight(1f)) { onScan(ScanMode.Pick) }
            }
        }
        state.continueCard?.let { c ->
            item(span = { GridItemSpan(2) }, key = "continue") {
                ContinueCard(
                    eyebrow = stringResource(R.string.continue_label),
                    title = c.title.resolve(),
                    subtitle = stringResource(R.string.sign_position, c.position, c.total),
                    progress = c.progress,
                    onClick = { onOpenDeck(c.deck, c.card.sign.id) },
                ) { SignImage(c.card.sign, c.card.photo, PhotoFit.Crop, Modifier.fillMaxSize()) }
            }
        }
        item(span = { GridItemSpan(2) }, key = "section") {
            Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    stringResource(R.string.categories), style = GanpanType.screenTitle, color = GanpanColors.textPrimary,
                    modifier = Modifier.weight(1f).semantics { heading() },
                )
                Text(pluralStringResource(R.plurals.signs_count, state.totalSigns, state.totalSigns), style = GanpanType.sectionCount, color = GanpanColors.textSecondary)
            }
        }
        items(state.tiles, key = { it.deck.key }, span = { GridItemSpan(if (it.deck == DeckId.All) 2 else 1) }) { tile ->
            val count = pluralStringResource(R.plurals.signs_count, tile.count, tile.count)
            CategoryTile(
                name = tile.title.resolve(),
                subtitle = if (tile.position != null) "$count · ${tile.position}/${tile.count}" else count,
                progress = tile.progress,
                onClick = { onOpenDeck(tile.deck, null) },
                wide = tile.deck == DeckId.All,
            ) { SignImage(tile.cover.sign, tile.cover.photo, PhotoFit.Crop, Modifier.fillMaxSize()) }
        }
    }
}

/** [A] 64dp white button with a pink round icon (PRD §4.7). */
@Composable
private fun ScanButton(@DrawableRes icon: Int, label: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val shape = RoundedCornerShape(22.dp)
    Row(
        modifier
            .heightIn(min = 64.dp)
            .ganpanShadow(GanpanShadow.Sh1, shape)
            .clip(shape)
            .background(GanpanColors.surface)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(
            Modifier.size(38.dp).edge(GanpanColors.primaryEdge, 3.dp).clip(CircleShape).background(GanpanColors.primary),
            contentAlignment = Alignment.Center,
        ) { Icon(painterResource(icon), contentDescription = null, tint = GanpanColors.onPrimary, modifier = Modifier.size(22.dp)) }
        Text(label, style = GanpanType.scanButton, color = GanpanColors.textPrimary, maxLines = 2)
    }
}
