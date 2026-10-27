package com.ganpanchange.app.ui.component

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.ganpanchange.app.R
import com.ganpanchange.app.ui.theme.GanpanColors
import com.ganpanchange.app.ui.theme.GanpanShapes
import com.ganpanchange.app.ui.theme.GanpanType
import com.ganpanchange.app.ui.theme.edge

/**
 * CMP-15 empty state: 128dp pink circle with a 64dp icon, title 20/26 800, body, optional tonal button.
 * Used by the Saved tab (no saved signs) and SCR-90.
 */
@Composable
fun EmptyState(
    @DrawableRes icon: Int,
    title: String,
    body: String,
    modifier: Modifier = Modifier,
    actionText: String? = null,
    onAction: () -> Unit = {},
) {
    Column(
        modifier = modifier.fillMaxSize().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically),
    ) {
        Box(
            Modifier.padding(bottom = 8.dp).size(128.dp).background(GanpanColors.primaryContainer, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(painterResource(icon), contentDescription = null, tint = GanpanColors.primary, modifier = Modifier.size(64.dp))
        }
        Text(title, style = GanpanType.emptyTitle, color = GanpanColors.textPrimary, textAlign = TextAlign.Center)
        Text(body, style = GanpanType.body, color = GanpanColors.textSecondary, textAlign = TextAlign.Center)
        if (actionText != null) TonalEdgeButton(actionText, onClick = onAction, modifier = Modifier.padding(top = 12.dp))
    }
}

/**
 * CMP-16 "Continue" card on the Learn tab (PRD §4.7 [B]): pink container, 60dp thumbnail with a white frame,
 * eyebrow, deck name, position, white-track progress bar, round play button. The whole card is one button.
 */
@Composable
fun ContinueCard(
    eyebrow: String,
    title: String,
    subtitle: String,
    progress: Float,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    thumbnail: @Composable () -> Unit,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 88.dp)
            .clip(GanpanShapes.listItem)
            .background(GanpanColors.primaryContainer)
            .clickable(onClick = onClick)
            .clearAndSetSemantics {
                contentDescription = "$eyebrow, $title, $subtitle"
                role = Role.Button
            }
            .padding(start = 14.dp, top = 14.dp, end = 16.dp, bottom = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            Modifier.size(60.dp).clip(GanpanShapes.tileThumb).background(GanpanColors.surface)
                .border(3.dp, GanpanColors.surface, GanpanShapes.tileThumb).padding(3.dp).clip(RoundedCornerShape(15.dp)),
        ) { thumbnail() }
        Column(Modifier.weight(1f)) {
            Text(eyebrow.uppercase(), style = GanpanType.eyebrow, color = GanpanColors.onPrimaryContainer, maxLines = 1)
            Text(title, style = GanpanType.screenTitle, color = GanpanColors.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(subtitle, style = GanpanType.labelMedium, color = GanpanColors.textSecondary, maxLines = 1)
            GanpanProgressBar(progress, Modifier.padding(top = 6.dp), ProgressStyle.OnContainer)
        }
        Box(
            Modifier.size(44.dp).edge(GanpanColors.primaryEdge, 4.dp).clip(CircleShape).background(GanpanColors.primary),
            contentAlignment = Alignment.Center,
        ) {
            Icon(painterResource(R.drawable.ms_play_arrow_fill), contentDescription = null, tint = GanpanColors.onPrimary)
        }
    }
}

/**
 * CMP-05 category photo tile (PRD §4.7 [D]): photo fills the tile (crop), dark fade at the bottom, white name
 * and subtitle, thin progress bar when the deck was opened. [wide] = All Signs (two columns, 140dp).
 */
@Composable
fun CategoryTile(
    name: String,
    subtitle: String,
    progress: Float?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    wide: Boolean = false,
    image: @Composable () -> Unit,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(if (wide) 140.dp else 168.dp)
            .clip(GanpanShapes.categoryTile)
            .clickable(onClick = onClick)
            .clearAndSetSemantics {
                contentDescription = "$name, $subtitle"
                role = Role.Button
            },
    ) {
        Box(Modifier.fillMaxSize()) { image() }
        Box(
            Modifier.fillMaxSize().background(
                Brush.verticalGradient(0.38f to Color.Transparent, 1f to GanpanColors.tileFadeEnd),
            ),
        )
        Column(Modifier.align(Alignment.BottomStart).fillMaxWidth().padding(start = 14.dp, end = 14.dp, bottom = 12.dp)) {
            Text(name, style = GanpanType.cardName, color = GanpanColors.onPhoto, maxLines = 2, overflow = TextOverflow.Ellipsis)   // QA-08: long English names wrap
            Text(subtitle, style = GanpanType.captionMedium, color = GanpanColors.onPhotoSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (progress != null) GanpanProgressBar(progress, Modifier.padding(top = 6.dp), ProgressStyle.OnPhoto)
        }
    }
}
