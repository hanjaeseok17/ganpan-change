package com.ganpanchange.app.ui.screen.scan

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.ganpanchange.app.R
import com.ganpanchange.app.media.BitmapScanImage
import com.ganpanchange.app.ui.component.FilledEdgeButton
import com.ganpanchange.app.ui.component.GanpanTextButton
import com.ganpanchange.app.ui.component.HeartButton
import com.ganpanchange.app.ui.component.HeartStyle
import com.ganpanchange.app.ui.component.HintPill
import com.ganpanchange.app.ui.component.OutlineEdgeButton
import com.ganpanchange.app.ui.component.SpeakButton
import com.ganpanchange.app.ui.component.SpeakState
import com.ganpanchange.app.ui.component.SpeakStyle
import com.ganpanchange.app.ui.component.SubTopBar
import com.ganpanchange.app.ui.component.sign.PhotoFit
import com.ganpanchange.app.ui.component.sign.SignImage
import com.ganpanchange.app.ui.theme.GanpanColors
import com.ganpanchange.app.ui.theme.GanpanShadow
import com.ganpanchange.app.ui.theme.GanpanShapes
import com.ganpanchange.app.ui.theme.GanpanType
import com.ganpanchange.app.ui.theme.edge
import com.ganpanchange.app.ui.theme.ganpanShadow
import com.ganpanchange.domain.model.SignId
import com.ganpanchange.domain.port.ScanImage

/** SCR-50 photo translate (PRD §4.16). The camera preview is passed in so this stays testable. */
@Composable
fun ScanScreen(
    state: ScanUiState,
    cameraPreview: @Composable (Modifier) -> Unit,
    onShoot: () -> Unit,
    onPick: () -> Unit,
    onAction: (ScanAction) -> Unit,
    onClose: () -> Unit,
    onOpenCard: (SignId) -> Unit,
    onAllowCamera: (() -> Unit)? = null,   // camera refused: ask again or open the app settings (QA T-06)
) {
    Column(Modifier.fillMaxSize().background(GanpanColors.background).statusBarsPadding().navigationBarsPadding()) {
        SubTopBar(stringResource(R.string.scan_title), R.drawable.ms_close, stringResource(R.string.close), onClose)
        when (state) {
            ScanUiState.Camera -> Camera(cameraPreview, onShoot, onPick)
            is ScanUiState.Pick -> PickPhoto(state.noCamera, onPick, onAllowCamera)
            is ScanUiState.Reading -> Column(Modifier.fillMaxSize().padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                PhotoView(state.image)
                HintPill(stringResource(R.string.scan_reading), Modifier.padding(top = 16.dp))
            }
            is ScanUiState.NothingFound -> Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                PhotoView(state.image)
                Text(stringResource(R.string.scan_none), style = GanpanType.screenTitle, color = GanpanColors.textPrimary, modifier = Modifier.padding(top = 20.dp))
                Text(stringResource(R.string.scan_none_body), style = GanpanType.body, color = GanpanColors.textSecondary, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 6.dp))
                Again(onAction)
            }
            is ScanUiState.Result -> Result(state, onAction, onOpenCard)
        }
    }
}

@Composable
private fun Camera(cameraPreview: @Composable (Modifier) -> Unit, onShoot: () -> Unit, onPick: () -> Unit) {
    Column(Modifier.fillMaxSize()) {
        Box(Modifier.weight(1f).fillMaxWidth().padding(horizontal = 16.dp).clip(RoundedCornerShape(28.dp)).background(GanpanColors.scanStage)) {
            cameraPreview(Modifier.fillMaxSize())
            // Guide frame: where to put the sign.
            Box(Modifier.align(Alignment.Center).fillMaxWidth(0.8f).heightIn(min = 160.dp).border(3.dp, GanpanColors.onPhoto, RoundedCornerShape(20.dp)))
            HintPill(stringResource(R.string.scan_guide), Modifier.align(Alignment.BottomCenter).padding(bottom = 20.dp))
        }
        Row(Modifier.fillMaxWidth().heightIn(min = 108.dp).padding(horizontal = 32.dp), verticalAlignment = Alignment.CenterVertically) {
            val galleryLabel = stringResource(R.string.scan_gallery)
            Box(
                Modifier.size(52.dp).clip(CircleShape).background(GanpanColors.surface).clickable(role = Role.Button, onClick = onPick)
                    .semantics { contentDescription = galleryLabel },
                contentAlignment = Alignment.Center,
            ) { Icon(painterResource(R.drawable.ms_photo_library), null, tint = GanpanColors.primary) }
            Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                val shootLabel = stringResource(R.string.scan_shoot)
                Box(
                    Modifier.size(76.dp).edge(GanpanColors.primaryEdge, 5.dp).clip(CircleShape).background(GanpanColors.primary)
                        .clickable(role = Role.Button, onClick = onShoot).semantics { contentDescription = shootLabel },
                    contentAlignment = Alignment.Center,
                ) { Icon(painterResource(R.drawable.ms_photo_camera), null, tint = GanpanColors.onPrimary, modifier = Modifier.size(34.dp)) }
            }
            Box(Modifier.size(52.dp))
        }
    }
}

@Composable
private fun PickPhoto(noCamera: Boolean, onPick: () -> Unit, onAllowCamera: (() -> Unit)?) {
    // Same dark stage as the camera (prototype3): icon and hint inside, the camera note at its bottom,
    // the gallery button and "Upload photo" below.
    Column(Modifier.fillMaxSize()) {
        Box(Modifier.weight(1f).fillMaxWidth().padding(horizontal = 16.dp).clip(RoundedCornerShape(28.dp)).background(GanpanColors.scanStage)) {
            Column(
                Modifier.align(Alignment.Center).padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Icon(painterResource(R.drawable.ms_add_photo_alternate), null, tint = GanpanColors.onPhotoSecondary, modifier = Modifier.size(48.dp))
                Text(stringResource(R.string.scan_pick_body), style = GanpanType.label, color = GanpanColors.onPhotoSecondary, textAlign = TextAlign.Center)
            }
            if (noCamera) {
                Column(Modifier.align(Alignment.BottomStart).padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(stringResource(R.string.scan_no_camera), style = GanpanType.label, color = GanpanColors.onPhoto)
                    if (onAllowCamera != null) {
                        Box(Modifier.clip(GanpanShapes.pill).background(GanpanColors.surface)) {
                            GanpanTextButton(stringResource(R.string.scan_allow_camera), onClick = onAllowCamera)
                        }
                    }
                }
            }
        }
        Row(Modifier.fillMaxWidth().heightIn(min = 108.dp).padding(horizontal = 32.dp), verticalAlignment = Alignment.CenterVertically) {
            val galleryLabel = stringResource(R.string.scan_gallery)
            Box(
                Modifier.size(52.dp).clip(CircleShape).background(GanpanColors.surface).clickable(role = Role.Button, onClick = onPick)
                    .semantics { contentDescription = galleryLabel },
                contentAlignment = Alignment.Center,
            ) { Icon(painterResource(R.drawable.ms_photo_library), null, tint = GanpanColors.primary) }
            Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                FilledEdgeButton(galleryLabel, onPick, leadingIcon = R.drawable.ms_upload)
            }
            Box(Modifier.size(52.dp))
        }
    }
}

@Composable
private fun PhotoView(image: ScanImage) {
    val bitmap = (image as? BitmapScanImage)?.bitmap ?: return
    val img = remember(bitmap) { bitmap.asImageBitmap() }
    Image(img, null, Modifier.fillMaxWidth().heightIn(max = 300.dp).clip(RoundedCornerShape(22.dp)), contentScale = ContentScale.Fit)
}

@Composable
private fun Again(onAction: (ScanAction) -> Unit) {
    Column(Modifier.fillMaxWidth().padding(top = 24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        FilledEdgeButton(stringResource(R.string.scan_retake), { onAction(ScanAction.Retake) }, Modifier.fillMaxWidth(), leadingIcon = R.drawable.ms_photo_camera)
        OutlineEdgeButton(stringResource(R.string.scan_another), { onAction(ScanAction.Another) }, Modifier.fillMaxWidth(), leadingIcon = R.drawable.ms_photo_library)
    }
}

@Composable
private fun Result(s: ScanUiState.Result, onAction: (ScanAction) -> Unit, onOpenCard: (SignId) -> Unit) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 12.dp)) {
        PhotoView(s.image)
        if (s.hits.isNotEmpty()) Section(R.string.scan_found)
        s.hits.forEach { CardRow(it, s, onAction, onOpenCard) }
        if (s.maybe.isNotEmpty()) Section(R.string.scan_maybe)
        s.maybe.forEach { CardRow(it, s, onAction, onOpenCard) }
        if (s.others.isNotEmpty()) Section(R.string.scan_other)
        s.others.forEach { o ->
            Column(Modifier.fillMaxWidth().padding(bottom = 10.dp).clip(RoundedCornerShape(18.dp)).background(GanpanColors.surface).padding(14.dp)) {
                Text(o.text, style = GanpanType.koWordTile, color = GanpanColors.textPrimary)
                Text(o.romanization, style = GanpanType.rowSubtitle, color = GanpanColors.textSecondary)
                o.translation?.let { Text(it, style = GanpanType.rowTitleStrong, color = GanpanColors.primary) }
            }
        }
        if (s.showNoTranslationNote) Text(stringResource(R.string.scan_no_translation), style = GanpanType.caption, color = GanpanColors.textSecondary)
        Again(onAction)
        Box(Modifier.padding(bottom = 16.dp))
    }
}

@Composable
private fun Section(title: Int) {
    Text(stringResource(title), style = GanpanType.screenTitle, color = GanpanColors.textPrimary, modifier = Modifier.padding(top = 20.dp, bottom = 10.dp).semantics { heading() })
}

@Composable
private fun CardRow(card: ScanCard, s: ScanUiState.Result, onAction: (ScanAction) -> Unit, onOpenCard: (SignId) -> Unit) {
    val shape = RoundedCornerShape(22.dp)
    Row(
        Modifier.fillMaxWidth().padding(bottom = 10.dp).ganpanShadow(GanpanShadow.Sh1, shape).clip(shape).background(GanpanColors.surface)
            .clickable(role = Role.Button) { onOpenCard(card.sign.id) }.padding(10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        SignImage(card.sign, card.photo, PhotoFit.Crop, Modifier.size(64.dp).clip(RoundedCornerShape(16.dp)))
        Column(Modifier.weight(1f)) {
            Text(card.sign.korean, style = GanpanType.koWordTile, color = GanpanColors.textPrimary)
            Text(listOfNotNull(card.pronunciation, card.meaning).joinToString(" · "), style = GanpanType.rowSubtitle, color = GanpanColors.textSecondary)
            if (card.note.isNotEmpty()) Text(card.note, style = GanpanType.caption.copy(fontWeight = GanpanType.rowSubtitle.fontWeight), color = GanpanColors.textNote, maxLines = 2)
        }
        val speak = when {
            s.playingId == card.sign.id -> SpeakState.Playing
            card.sign.id in s.speakable -> SpeakState.Ready
            else -> SpeakState.Unavailable
        }
        SpeakButton(speak, { onAction(ScanAction.Speak(card.sign)) }, style = SpeakStyle.Scan)
        HeartButton(card.sign.id in s.savedIds, { onAction(ScanAction.ToggleSave(card.sign.id)) }, style = HeartStyle.InList)
    }
}
