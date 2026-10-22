package com.ganpanchange.app.ui.screen.settings

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.ganpanchange.app.R
import com.ganpanchange.app.ui.component.GanpanSnackbarHost
import com.ganpanchange.app.ui.component.GanpanSwitch
import com.ganpanchange.app.ui.component.SnackbarPlace
import com.ganpanchange.app.ui.component.SubTopBar
import com.ganpanchange.app.ui.theme.GanpanColors
import com.ganpanchange.app.ui.theme.GanpanType
import com.ganpanchange.domain.port.TtsStatus

/** What a settings row leads to; the Route turns these into navigation, dialogs or system screens. */
enum class SettingsLink { Voice, Language, ReplayIntro, Reset, Licenses }

/**
 * SCR-40 settings (PRD §4.14): white rounded groups under capital section labels. Stateless.
 * [version] = BuildConfig.VERSION_NAME.
 */
@Composable
fun SettingsScreen(
    state: SettingsUiState,
    version: String,
    snackbar: SnackbarHostState,
    onAction: (SettingsAction) -> Unit,
    onLink: (SettingsLink) -> Unit,
    onBack: () -> Unit,
) {
    Box(Modifier.fillMaxSize().background(GanpanColors.background)) {
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
            SubTopBar(stringResource(R.string.settings), R.drawable.ms_arrow_back, stringResource(R.string.back), onBack)
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = 24.dp)) {
                Section(R.string.section_learning) {
                    Row(
                        Modifier.fillMaxWidth().heightIn(min = 72.dp).padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RowText(stringResource(R.string.show_romanization), stringResource(R.string.romanization_example), Modifier.weight(1f))
                        GanpanSwitch(
                            state.showRomanization, { onAction(SettingsAction.SetRomanization(it)) },
                            contentDescription = stringResource(R.string.show_romanization),
                        )
                    }
                    Divider()
                    LinkRow(
                        title = stringResource(R.string.korean_voice),
                        subtitle = stringResource(
                            when (state.voice) {
                                TtsStatus.CHECKING -> R.string.voice_checking
                                TtsStatus.READY -> R.string.voice_ready
                                TtsStatus.MISSING -> R.string.voice_missing
                            },
                        ),
                        icon = R.drawable.ms_chevron_right,
                    ) { onLink(SettingsLink.Voice) }
                    Divider()
                    LinkRow(stringResource(R.string.language_row), stringResource(R.string.language_name), icon = R.drawable.ms_translate) {
                        onLink(SettingsLink.Language)
                    }
                }
                Section(R.string.section_help) {
                    LinkRow(stringResource(R.string.replay_intro), null, icon = R.drawable.ms_chevron_right) { onLink(SettingsLink.ReplayIntro) }
                }
                Section(R.string.section_data) {
                    LinkRow(stringResource(R.string.reset_progress), stringResource(R.string.reset_progress_sub), titleColor = GanpanColors.danger) {
                        onLink(SettingsLink.Reset)
                    }
                }
                Section(R.string.section_about) {
                    Row(Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(horizontal = 16.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        RowText(stringResource(R.string.version), null, Modifier.weight(1f))
                        Text(version, style = GanpanType.rowSubtitle, color = GanpanColors.textSecondary)
                    }
                    Divider()
                    LinkRow(stringResource(R.string.licenses), null, icon = R.drawable.ms_chevron_right) { onLink(SettingsLink.Licenses) }
                }
            }
        }
        GanpanSnackbarHost(snackbar, SnackbarPlace.Other, Modifier.align(Alignment.BottomCenter).navigationBarsPadding())
    }
}

@Composable
private fun Section(label: Int, rows: @Composable ColumnScope.() -> Unit) {
    Text(
        stringResource(label).uppercase(),
        style = GanpanType.sectionLabel,
        color = GanpanColors.onPrimaryContainer,
        modifier = Modifier.padding(start = 24.dp, end = 24.dp, top = 16.dp, bottom = 8.dp).semantics { heading() },
    )
    Column(Modifier.padding(horizontal = 16.dp).fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(GanpanColors.surface), content = rows)
}

@Composable
private fun LinkRow(
    title: String,
    subtitle: String?,
    @DrawableRes icon: Int? = null,
    titleColor: Color = GanpanColors.textPrimary,
    onClick: () -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = if (subtitle != null) 72.dp else 56.dp)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        RowText(title, subtitle, Modifier.weight(1f), titleColor)
        if (icon != null) Icon(painterResource(icon), contentDescription = null, tint = GanpanColors.textDisabled)
    }
}

@Composable
private fun RowText(title: String, subtitle: String?, modifier: Modifier = Modifier, titleColor: Color = GanpanColors.textPrimary) {
    Column(modifier) {
        Text(title, style = if (titleColor == GanpanColors.danger) GanpanType.rowTitleStrong else GanpanType.rowTitle, color = titleColor)
        if (subtitle != null) Text(subtitle, style = GanpanType.rowSubtitle, color = GanpanColors.textSecondary)
    }
}

/** 2dp pink line between rows of one group, inset 16dp. */
@Composable
private fun Divider() {
    Box(Modifier.padding(horizontal = 16.dp).fillMaxWidth().height(2.dp).background(GanpanColors.primaryTint))
}
