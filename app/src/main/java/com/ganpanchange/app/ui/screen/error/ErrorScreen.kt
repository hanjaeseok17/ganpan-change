package com.ganpanchange.app.ui.screen.error

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ganpanchange.app.R
import com.ganpanchange.app.ui.component.TonalEdgeButton
import com.ganpanchange.app.ui.theme.GanpanPalette
import com.ganpanchange.app.ui.theme.GanpanTheme

/**
 * SCR-90 data error (PRD §4.15) in the CMP-15 empty-state layout: 128dp pink circle with a 64dp `error`
 * icon, title 20/26 800, body 16/24 600, tonal "Try again" button.
 */
@Composable
fun ErrorScreen(onRetry: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxSize().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically),
    ) {
        Box(
            modifier = Modifier
                .padding(bottom = 8.dp)
                .size(128.dp)
                .background(GanpanPalette.primaryContainer, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_error),
                contentDescription = null, // decorative: the title says what happened
                tint = GanpanPalette.primary,
                modifier = Modifier.size(64.dp),
            )
        }
        Text(
            stringResource(R.string.error_title),
            color = GanpanPalette.textPrimary,
            fontSize = 20.sp, lineHeight = 26.sp, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center,
        )
        Text(
            stringResource(R.string.error_body),
            color = GanpanPalette.textSecondary,
            fontSize = 16.sp, lineHeight = 24.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center,
        )
        TonalEdgeButton(
            text = stringResource(R.string.error_retry),
            onClick = onRetry,
            modifier = Modifier.padding(top = 12.dp),
        )
    }
}

@Preview(showBackground = true, backgroundColor = 0xFFFFF6F3, locale = "ko")
@Preview(showBackground = true, backgroundColor = 0xFFFFF6F3, locale = "en")
@Composable
private fun ErrorScreenPreview() {
    GanpanTheme { ErrorScreen(onRetry = {}) }
}
