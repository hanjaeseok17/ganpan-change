package com.ganpanchange.app.ui.screen.language

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.ganpanchange.app.R
import com.ganpanchange.app.ui.component.FilledEdgeButton
import com.ganpanchange.app.ui.component.SubTopBar
import com.ganpanchange.app.ui.theme.GanpanColors
import com.ganpanchange.app.ui.theme.GanpanType
import com.ganpanchange.domain.model.Language
import com.ganpanchange.domain.model.LanguageTag

/**
 * SCR-02 language picker (PRD §4.6): five rows in their own language (English name added when different),
 * tapping one switches the app at once; no back button on first launch.
 */
@Composable
fun LanguageScreen(
    languages: List<Language>,
    selected: LanguageTag?,
    first: Boolean,
    onSelect: (LanguageTag) -> Unit,
    onBack: () -> Unit,
    onDone: () -> Unit,
) {
    Column(Modifier.fillMaxSize().background(GanpanColors.background).statusBarsPadding().navigationBarsPadding()) {
        SubTopBar("", R.drawable.ms_arrow_back, stringResource(R.string.back), onNav = if (first) null else onBack)
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(Modifier.size(96.dp).background(GanpanColors.primaryContainer, CircleShape), contentAlignment = Alignment.Center) {
                Icon(painterResource(R.drawable.ms_translate), null, tint = GanpanColors.primary, modifier = Modifier.size(48.dp))
            }
            Text(
                stringResource(R.string.lang_title), style = GanpanType.resultMsg, color = GanpanColors.textPrimary, textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 16.dp).semantics { heading() },
            )
            // QA-11: "change it in Settings" only on first launch; from Settings the screen just confirms.
            if (first) Text(stringResource(R.string.lang_body), style = GanpanType.body, color = GanpanColors.textSecondary, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 6.dp, bottom = 20.dp))
            else Spacer(Modifier.height(20.dp))
            Column(Modifier.fillMaxWidth().selectableGroup(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                languages.forEach { lang -> LanguageRow(lang, lang.tag == selected) { onSelect(lang.tag) } }
            }
        }
        FilledEdgeButton(stringResource(if (first) R.string.lang_go else R.string.position_done), onDone, Modifier.fillMaxWidth().padding(start = 24.dp, end = 24.dp, bottom = 16.dp, top = 8.dp))
    }
}

@Composable
private fun LanguageRow(lang: Language, selected: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(20.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 60.dp)
            .clip(shape)
            .background(if (selected) GanpanColors.primaryContainer else GanpanColors.surface)
            .border(2.dp, if (selected) GanpanColors.primary else GanpanColors.outlineSoft, shape)
            .selectable(selected, role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(lang.nativeName, style = GanpanType.rowTitleStrong, color = GanpanColors.textPrimary)
            if (lang.englishName != lang.nativeName) Text(lang.englishName, style = GanpanType.rowSubtitle, color = GanpanColors.textSecondary)
        }
        Icon(
            painterResource(if (selected) R.drawable.ms_radio_button_checked_fill else R.drawable.ms_radio_button_unchecked), null,
            tint = if (selected) GanpanColors.primary else GanpanColors.textDisabled,
        )
    }
}
