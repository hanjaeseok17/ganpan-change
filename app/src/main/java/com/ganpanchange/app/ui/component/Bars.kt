package com.ganpanchange.app.ui.component

import androidx.annotation.DrawableRes
import androidx.annotation.Keep
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.ganpanchange.app.R
import com.ganpanchange.app.ui.theme.GanpanColors
import com.ganpanchange.app.ui.theme.GanpanShadow
import com.ganpanchange.app.ui.theme.GanpanShapes
import com.ganpanchange.app.ui.theme.GanpanType
import com.ganpanchange.app.ui.theme.ganpanShadow

private val BarHeight = 64.dp

/** Faint pink shadow under a top bar once the content below has scrolled (PRD CMP-01). */
private fun Modifier.scrolledShadow(scrolled: Boolean): Modifier =
    if (scrolled) ganpanShadow(GanpanShadow.Sh1, RectangleShape) else this

/**
 * CMP-01 tab-screen top bar: tab title in pink on the left (the Learn tab adds a ✦), an optional count on the
 * same line (Saved tab), and the ⚙ round button on the right.
 */
@Composable
fun TabTopBar(
    title: String,
    onSettings: () -> Unit,
    modifier: Modifier = Modifier,
    count: String? = null,
    sparkle: Boolean = false,
    scrolled: Boolean = false,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .scrolledShadow(scrolled)
            .background(GanpanColors.background)
            .heightIn(min = BarHeight)
            .padding(start = 20.dp, end = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                title,
                style = GanpanType.appTitle,
                color = GanpanColors.primary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false).semantics { heading() },
            )
            if (sparkle) {
                Icon(painterResource(R.drawable.ic_sparkle), contentDescription = null, tint = GanpanColors.sparkle, modifier = Modifier.size(16.dp))
            }
            if (count != null) Text(count, style = GanpanType.countLabel, color = GanpanColors.textSecondary, maxLines = 1, modifier = Modifier.padding(start = 2.dp))
        }
        RoundIconButton(R.drawable.ms_settings, stringResource(R.string.settings), onSettings)
    }
}

/**
 * CMP-01 sub-screen top bar: round ✕ or ← on the left, a one-line centered title, and a right-hand slot
 * (round button, text button, or nothing: an empty 48dp keeps the title centered).
 * [onNav] = null keeps the space but hides the button (first launch of the language screen).
 */
@Composable
fun SubTopBar(
    title: String,
    @DrawableRes navIcon: Int,
    navDescription: String,
    onNav: (() -> Unit)?,
    modifier: Modifier = Modifier,
    scrolled: Boolean = false,
    actions: @Composable RowScope.() -> Unit = { Box(Modifier.size(48.dp)) },
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .scrolledShadow(scrolled)
            .background(GanpanColors.background)
            .heightIn(min = BarHeight)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (onNav != null) RoundIconButton(navIcon, navDescription, onNav) else Box(Modifier.size(48.dp))
        Text(
            title,
            style = GanpanType.screenTitle,
            color = GanpanColors.textPrimary,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f).semantics { heading() },
        )
        Row(verticalAlignment = Alignment.CenterVertically, content = actions)
    }
}

/** The three tabs of the main screen (PRD §4.6). Kept from R8 renaming: it is a route argument. */
@Keep
enum class MainTab(@StringRes val label: Int, @DrawableRes val icon: Int, @DrawableRes val selectedIcon: Int) {
    Learn(R.string.tab_learn, R.drawable.ms_menu_book, R.drawable.ms_menu_book_fill),
    Quiz(R.string.tab_quiz, R.drawable.ms_quiz, R.drawable.ms_quiz_fill),
    Saved(R.string.tab_saved, R.drawable.ms_favorite, R.drawable.ms_favorite_fill),
}

const val BottomBarTag = "bottomBar"

/**
 * CMP-02 bottom tab bar: white, 28dp top corners, pink shadow above. Selected tab = filled icon in a 64×32dp
 * pink pill and a pink 800 label. The bar sits above the system navigation bar.
 */
@Composable
fun GanpanBottomBar(selected: MainTab, onSelect: (MainTab) -> Unit, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .ganpanShadow(GanpanShadow.Sh2, shape)
            .background(GanpanColors.surface, shape)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .heightIn(min = 68.dp)   // grows with large system fonts (NFR-23, QA-02)
            .padding(horizontal = 12.dp)
            .selectableGroup()
            .testTag(BottomBarTag),
    ) {
        MainTab.entries.forEach { tab ->
            val isSelected = tab == selected
            val color = if (isSelected) GanpanColors.primary else GanpanColors.textSecondary
            Column(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 68.dp)
                    .padding(vertical = 6.dp)
                    .clip(GanpanShapes.listItem)
                    .selectable(isSelected, role = Role.Tab, onClick = { onSelect(tab) }),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically),
            ) {
                Box(
                    Modifier
                        .width(64.dp)
                        .height(32.dp)
                        .clip(GanpanShapes.pill)
                        .background(if (isSelected) GanpanColors.primaryContainer else GanpanColors.surface),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(painterResource(if (isSelected) tab.selectedIcon else tab.icon), contentDescription = null, tint = color)
                }
                Text(
                    stringResource(tab.label),
                    style = if (isSelected) GanpanType.navLabelSelected else GanpanType.navLabel,
                    color = color,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
