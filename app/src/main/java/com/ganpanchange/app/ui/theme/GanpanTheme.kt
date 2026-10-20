package com.ganpanchange.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

/**
 * Light pink theme (PRD §4.2, NFR-32: light only, the device's dark mode is ignored).
 * Phase 2 adds the full token set (GanpanColors, typography, shapes, edges).
 */
object GanpanPalette {
    val primary = Color(0xFFD6336C)
    val onPrimary = Color(0xFFFFFFFF)
    val primaryContainer = Color(0xFFFFE3EC)
    val onPrimaryContainer = Color(0xFFA8244F)
    val background = Color(0xFFFFF6F3)
    val surface = Color(0xFFFFFFFF)
    val textPrimary = Color(0xFF3B2B33)
    val textSecondary = Color(0xFF7A6570)
    /** Outline and button edge (PRD §4.2.1 `outline`). */
    val outline = Color(0xFFF5C2D3)
    val error = Color(0xFFD93A3A)
}

private val colorScheme = lightColorScheme(
    primary = GanpanPalette.primary,
    onPrimary = GanpanPalette.onPrimary,
    primaryContainer = GanpanPalette.primaryContainer,
    onPrimaryContainer = GanpanPalette.onPrimaryContainer,
    // Tonal buttons use the pink container too (CMP-07)
    secondaryContainer = GanpanPalette.primaryContainer,
    onSecondaryContainer = GanpanPalette.onPrimaryContainer,
    background = GanpanPalette.background,
    onBackground = GanpanPalette.textPrimary,
    surface = GanpanPalette.surface,
    onSurface = GanpanPalette.textPrimary,
    onSurfaceVariant = GanpanPalette.textSecondary,
    error = GanpanPalette.error,
)

@Composable
fun GanpanTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = colorScheme, content = content)
}
