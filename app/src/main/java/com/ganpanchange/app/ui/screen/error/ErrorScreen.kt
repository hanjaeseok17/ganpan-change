package com.ganpanchange.app.ui.screen.error

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.ganpanchange.app.R
import com.ganpanchange.app.ui.component.EmptyState
import com.ganpanchange.app.ui.theme.GanpanTheme

/** SCR-90 data error (PRD §4.15) in the CMP-15 empty-state layout with a "Try again" button. */
@Composable
fun ErrorScreen(onRetry: () -> Unit, modifier: Modifier = Modifier) {
    EmptyState(
        icon = R.drawable.ms_error,
        title = stringResource(R.string.error_title),
        body = stringResource(R.string.error_body),
        actionText = stringResource(R.string.error_retry),
        onAction = onRetry,
        modifier = modifier,
    )
}

@Preview(showBackground = true, backgroundColor = 0xFFFFF6F3, locale = "ko")
@Preview(showBackground = true, backgroundColor = 0xFFFFF6F3, locale = "en")
@Composable
private fun ErrorScreenPreview() {
    GanpanTheme { ErrorScreen(onRetry = {}) }
}
