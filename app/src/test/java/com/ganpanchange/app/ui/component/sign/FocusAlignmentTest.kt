package com.ganpanchange.app.ui.component.sign

import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import com.ganpanchange.domain.model.Focus
import kotlin.test.Test
import kotlin.test.assertEquals

/** CSS object-position percentages map to Compose bias (-1..1) for cropped photos (PRD §4.5.1). */
class FocusAlignmentTest {

    @Test fun `기준점이 없으면 가운데`() = assertEquals(Alignment.Center, focusAlignment(null))

    @Test fun `50% 50%는 가운데, 0%는 왼쪽 위, 100%는 오른쪽 아래`() {
        assertEquals(BiasAlignment(0f, 0f), focusAlignment(Focus(50f, 50f)))
        assertEquals(BiasAlignment(-1f, -1f), focusAlignment(Focus(0f, 0f)))
        assertEquals(BiasAlignment(1f, 1f), focusAlignment(Focus(100f, 100f)))
    }

    @Test fun `50% 30%는 위쪽으로 치우친다`() = assertEquals(BiasAlignment(0f, -0.4f), focusAlignment(Focus(50f, 30f)))
}
