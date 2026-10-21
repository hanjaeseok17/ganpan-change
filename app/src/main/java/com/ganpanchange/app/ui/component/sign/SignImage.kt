package com.ganpanchange.app.ui.component.sign

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import coil3.compose.AsyncImage
import com.ganpanchange.app.R
import com.ganpanchange.app.ui.theme.GanpanColors
import com.ganpanchange.domain.model.Focus
import com.ganpanchange.domain.model.Photo
import com.ganpanchange.domain.model.Sign

/** How a photo fills its box (PRD §4.5.1). */
enum class PhotoFit {
    /** Whole photo, never cropped (card front/back, quiz, onboarding, scan result). */
    Whole,
    /** Fill the box and crop around the card's focus point (thumbnails, category tiles). */
    Crop,
}

/**
 * CMP-03: the sign photo if the card has one, otherwise the drawn sign. While the photo loads the box shows
 * a dark placeholder; a photo that fails to load falls back to the drawn sign (§9.4).
 */
@Composable
fun SignImage(sign: Sign, photo: Photo?, fit: PhotoFit, modifier: Modifier = Modifier) {
    val description = when {
        photo == null -> stringResource(R.string.sign_drawn, sign.korean)
        photo.isAi -> stringResource(R.string.sign_photo_ai, sign.korean)
        else -> stringResource(R.string.sign_photo, sign.korean)
    }
    var failed by remember(photo) { mutableStateOf(false) }
    Box(
        modifier.semantics {
            contentDescription = description
            role = Role.Image
        },
    ) {
        if (photo == null || failed) {
            SignBoard(sign.korean, sign.style)
        } else {
            AsyncImage(
                model = "file:///android_asset/${photo.assetPath}",
                contentDescription = null,
                contentScale = if (fit == PhotoFit.Whole) ContentScale.Fit else ContentScale.Crop,
                alignment = if (fit == PhotoFit.Crop) focusAlignment(sign.photoFocus) else Alignment.Center,
                onError = { failed = true },
                modifier = Modifier.fillMaxSize().background(GanpanColors.photoLoading),
            )
        }
    }
}

/** CSS object-position "x% y%" as a Compose alignment (null = center). */
internal fun focusAlignment(focus: Focus?): Alignment =
    if (focus == null) Alignment.Center
    else BiasAlignment((focus.xPercent - 50f) / 50f, (focus.yPercent - 50f) / 50f)
