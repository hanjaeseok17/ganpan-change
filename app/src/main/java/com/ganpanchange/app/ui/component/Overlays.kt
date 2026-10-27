package com.ganpanchange.app.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SnackbarData
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.ganpanchange.app.ui.theme.GanpanColors
import com.ganpanchange.app.ui.theme.GanpanShadow
import com.ganpanchange.app.ui.theme.GanpanShapes
import com.ganpanchange.app.ui.theme.GanpanType
import com.ganpanchange.app.ui.theme.ganpanShadow

/** Where the snackbar sits above the bottom edge, per screen (PRD CMP-13). */
enum class SnackbarPlace(val bottom: Dp) { Tabs(112.dp), Viewer(120.dp), Quiz(24.dp), Other(32.dp) }

const val SnackbarTag = "snackbar"

/**
 * CMP-13 snackbar host: dark plum bar, 16dp corners, 14sp 700 text, pink action 800. Material's short
 * duration is the 4 seconds the PRD asks for; pass `duration = SnackbarDuration.Short` with an action
 * (Undo), or Material keeps that snackbar up until it is dismissed.
 */
@Composable
fun GanpanSnackbarHost(state: SnackbarHostState, place: SnackbarPlace, modifier: Modifier = Modifier) {
    SnackbarHost(state, modifier.padding(start = 16.dp, end = 16.dp, bottom = place.bottom)) { data -> GanpanSnackbar(data) }
}

@Composable
private fun GanpanSnackbar(data: SnackbarData) {
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .ganpanShadow(GanpanShadow.Sh2, GanpanShapes.snackbar)
            .clip(GanpanShapes.snackbar)
            .background(GanpanColors.snackbar)
            .semantics { liveRegion = LiveRegionMode.Polite }
            .testTag(SnackbarTag)
            .padding(start = 16.dp, top = 4.dp, end = 4.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(data.visuals.message, style = GanpanType.snackbar, color = GanpanColors.onSnackbar, modifier = Modifier.weight(1f).padding(vertical = 10.dp))
        data.visuals.actionLabel?.let { label ->
            Box(
                Modifier.clip(GanpanShapes.pill).heightIn(min = 48.dp)
                    .clickable(role = Role.Button, onClick = data::performAction).padding(horizontal = 12.dp),
                contentAlignment = Alignment.Center,
            ) { Text(label, style = GanpanType.buttonSmall.copy(fontSize = GanpanType.snackbar.fontSize), color = GanpanColors.snackbarAction) }
        }
    }
}

/**
 * DLG-01..04 frame: white card with 28dp corners over the pink scrim, title 22/28 800, body 15/22 600,
 * text buttons on the right (confirm last). Back or a tap outside dismisses.
 */
@Composable
fun GanpanDialog(
    title: String,
    body: String,
    dismissText: String,
    confirmText: String,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
    confirmColor: TextButtonColor = TextButtonColor.Default,
    onDismissRequest: () -> Unit = onDismiss,   // back / tap outside, when that must not mean the dismiss button
) {
    Dialog(onDismissRequest = onDismissRequest, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(
            Modifier
                .padding(horizontal = 24.dp)
                .fillMaxWidth()
                .ganpanShadow(GanpanShadow.Sh2, GanpanShapes.dialog)
                .clip(GanpanShapes.dialog)
                .background(GanpanColors.surface)
                .semantics { paneTitle = title }
                .padding(start = 24.dp, top = 24.dp, end = 16.dp, bottom = 12.dp),
        ) {
            Text(title, style = GanpanType.dialogTitle, color = GanpanColors.textPrimary, modifier = Modifier.padding(end = 8.dp))
            Text(body, style = GanpanType.dialogBody, color = GanpanColors.textSecondary, modifier = Modifier.padding(top = 16.dp, end = 8.dp))
            Row(Modifier.fillMaxWidth().padding(top = 20.dp), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)) {
                GanpanTextButton(dismissText, onClick = onDismiss, color = TextButtonColor.Default)
                GanpanTextButton(confirmText, onClick = onConfirm, color = confirmColor)
            }
        }
    }
}

/**
 * SHT-01 frame: white sheet, 28dp top corners, 40×5dp pink handle, at most 60% of the screen,
 * pink scrim. Swipe down, back or a tap outside closes it.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GanpanBottomSheet(onDismiss: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    val maxHeight = with(LocalDensity.current) { (LocalWindowInfo.current.containerSize.height * 0.6f).toDp() }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        shape = GanpanShapes.sheet,
        containerColor = GanpanColors.surface,
        scrimColor = GanpanColors.scrim,
        dragHandle = {
            Box(Modifier.padding(top = 12.dp).size(40.dp, 5.dp).clip(GanpanShapes.pill).background(GanpanColors.outline))
        },
    ) {
        Column(Modifier.fillMaxWidth().heightIn(max = maxHeight).padding(bottom = 16.dp), content = content)
    }
}
