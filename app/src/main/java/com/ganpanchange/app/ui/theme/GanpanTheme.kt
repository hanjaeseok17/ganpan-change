package com.ganpanchange.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

/**
 * Light pink theme (PRD §4.2, NFR-32: light only — the device's dark mode is ignored).
 * Our own components read [GanpanColors] / [GanpanType] / [GanpanShapes] directly; the Material color
 * scheme is filled from the same tokens so stock Material parts do not look off.
 */
private val colorScheme = lightColorScheme(
    primary = GanpanColors.primary,
    onPrimary = GanpanColors.onPrimary,
    primaryContainer = GanpanColors.primaryContainer,
    onPrimaryContainer = GanpanColors.onPrimaryContainer,
    secondary = GanpanColors.primary,
    onSecondary = GanpanColors.onPrimary,
    secondaryContainer = GanpanColors.primaryContainer,
    onSecondaryContainer = GanpanColors.onPrimaryContainer,
    background = GanpanColors.background,
    onBackground = GanpanColors.textPrimary,
    surface = GanpanColors.surface,
    onSurface = GanpanColors.textPrimary,
    surfaceVariant = GanpanColors.surfaceVariant,
    onSurfaceVariant = GanpanColors.textSecondary,
    outline = GanpanColors.outline,
    outlineVariant = GanpanColors.outlineSoft,
    error = GanpanColors.error,
    errorContainer = GanpanColors.errorContainer,
    onErrorContainer = GanpanColors.onErrorContainer,
    scrim = GanpanColors.scrim,
)

@Composable
fun GanpanTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = colorScheme, typography = GanpanMaterialTypography, content = content)
}
