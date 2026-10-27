package com.ganpanchange.app.ui.screen.onboarding

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.ganpanchange.app.R
import com.ganpanchange.app.ui.component.FilledEdgeButton
import com.ganpanchange.app.ui.component.GanpanTextButton
import com.ganpanchange.app.ui.component.sign.PhotoFit
import com.ganpanchange.app.ui.component.sign.SignImage
import com.ganpanchange.app.ui.screen.learn.CardImage
import com.ganpanchange.app.ui.theme.GanpanColors
import com.ganpanchange.app.ui.theme.GanpanShapes
import com.ganpanchange.app.ui.theme.GanpanType
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private const val PHOTO_MS = 2_500L
private const val FADE_MS = 900
private const val ZOOM_MS = 9_000

private val PAGES = listOf(
    R.string.onb1_title to R.string.onb1_body,
    R.string.onb2_title to R.string.onb2_body,
    R.string.onb3_title to R.string.onb3_body,
)

/**
 * SCR-01 onboarding (PRD §4.6): real sign photos fill the screen, changing every 2.5s with a 0.9s
 * crossfade and a slow zoom; three swipeable pages of text; Skip and Get started finish it.
 */
@Composable
fun OnboardingScreen(backgrounds: List<CardImage>, onFinish: () -> Unit) {
    var shown by remember { mutableIntStateOf(0) }
    LaunchedEffect(backgrounds.size) {
        while (backgrounds.size > 1) {
            delay(PHOTO_MS)
            shown = (shown + 1) % backgrounds.size
        }
    }
    val pager = rememberPagerState { PAGES.size }
    val scope = rememberCoroutineScope()
    Box(Modifier.fillMaxSize().background(GanpanColors.background)) {
        // Decorative backdrop that changes every 2.5s: no description for screen readers. Each photo's own label
        // lagged behind the photo on screen and read a different sign (QA T-04).
        Crossfade(backgrounds.getOrNull(shown), Modifier.fillMaxSize().clearAndSetSemantics {}, animationSpec = tween(FADE_MS), label = "photo") { card ->
            if (card != null) {
                val zoom = remember { Animatable(1.12f) }
                LaunchedEffect(Unit) { zoom.animateTo(1f, tween(ZOOM_MS, easing = LinearEasing)) }
                SignImage(card.sign, card.photo, PhotoFit.Crop, Modifier.fillMaxSize().graphicsLayer { scaleX = zoom.value; scaleY = zoom.value })
            }
        }
        // Dark at the top for the status bar and Skip, fading into the cream text area at the bottom.
        Box(
            Modifier.fillMaxSize().background(
                Brush.verticalGradient(
                    0f to Color.Black.copy(alpha = 0.35f), 0.25f to Color.Transparent,
                    0.48f to Color.Transparent, 0.62f to GanpanColors.background, 1f to GanpanColors.background,
                ),
            ),
        )
        Box(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
            Box(Modifier.align(Alignment.TopEnd).padding(12.dp).clip(GanpanShapes.pill).background(GanpanColors.surface)) {
                GanpanTextButton(stringResource(R.string.skip), onClick = onFinish)
            }
            Column(Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(horizontal = 24.dp).padding(bottom = 24.dp)) {
                Text(stringResource(R.string.app_title).uppercase(), style = GanpanType.eyebrow, color = GanpanColors.onPrimaryContainer)
                HorizontalPager(pager, Modifier.fillMaxWidth().heightIn(min = 170.dp)) { page ->
                    Column(Modifier.fillMaxWidth().padding(top = 6.dp)) {
                        Text(stringResource(PAGES[page].first), style = GanpanType.onbTitle, color = GanpanColors.textPrimary, modifier = Modifier.semantics { heading() })
                        Text(stringResource(PAGES[page].second), style = GanpanType.body, color = GanpanColors.textSecondary, modifier = Modifier.padding(top = 10.dp))
                    }
                }
                Row(Modifier.padding(vertical = 16.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    repeat(PAGES.size) { i ->
                        Box(
                            Modifier.height(8.dp).width(if (i == pager.currentPage) 24.dp else 8.dp).clip(GanpanShapes.pill)
                                .background(if (i == pager.currentPage) GanpanColors.primary else GanpanColors.outline),
                        )
                    }
                }
                val last = pager.currentPage == PAGES.lastIndex
                FilledEdgeButton(
                    text = stringResource(if (last) R.string.get_started else R.string.next),
                    onClick = { if (last) onFinish() else scope.launch { pager.animateScrollToPage(pager.currentPage + 1) } },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}
