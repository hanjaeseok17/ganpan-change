package com.ganpanchange.app.ui.component.sign

import com.ganpanchange.domain.model.StickerShape
import com.ganpanchange.domain.model.StyleType

/**
 * Size of a drawn sign inside its backdrop, ported from prototype3's container-query CSS (PRD §4.5).
 * Pure math in dp so it is unit-tested; [SignBoard] draws with these numbers.
 */
data class SignBoardMetrics(
    val width: Float,
    val height: Float,
    /** Letter size (per letter for vertical signs). */
    val fontSize: Float,
    /** Text lines: public and sticker signs break at spaces, others stay on one line. */
    val lines: List<String>,
    /** Inner border thickness. */
    val borderWidth: Float,
    val cornerRadius: Float,
    /** Pictogram size (public signs). */
    val pictogramSize: Float,
    /** Phone number / "24시" line (storefront signs) is hidden on small signs. */
    val showSubText: Boolean,
) {
    companion object {
        fun of(type: StyleType, shape: StickerShape, boxW: Float, boxH: Float, text: String): SignBoardMetrics {
            val w = boxW.coerceAtLeast(0f)
            val h = boxH.coerceAtLeast(0f)
            val words = text.split(' ').filter { it.isNotEmpty() }
            val lines = if (type == StyleType.PUBLIC || type == StyleType.STICKER) words.ifEmpty { listOf(text) } else listOf(text)
            val n = lines.maxOf { it.codePointCount(0, it.length) }.coerceAtLeast(1).toFloat()
            val l = lines.size.toFloat()
            val allLetters = text.replace(" ", "").let { it.codePointCount(0, it.length) }.coerceAtLeast(1).toFloat()

            return when (type) {
                StyleType.STOREFRONT -> {
                    val sw = minOf(0.88f * w, 2.06f * h)
                    val sh = sw / 2.6f
                    SignBoardMetrics(
                        width = sw, height = sh,
                        fontSize = minOf(0.55f * sh, 0.78f * sw / n / 1.12f),
                        lines = lines, borderWidth = maxOf(1f, 0.045f * sh), cornerRadius = 4f,
                        pictogramSize = 0f, showSubText = sw > 140f,
                    )
                }
                StyleType.VERTICAL -> {
                    val sh = minOf(0.85f * h, 2.80f * w)
                    val sw = sh / 3.2f
                    SignBoardMetrics(
                        width = sw, height = sh,
                        fontSize = minOf(0.60f * sw, 0.78f * sh / allLetters / 1.25f),
                        lines = lines, borderWidth = maxOf(1f, 0.035f * sw), cornerRadius = 6f,
                        pictogramSize = 0f, showSubText = false,
                    )
                }
                StyleType.PUBLIC -> {
                    val sw = minOf(0.88f * w, 1.60f * h)
                    val sh = sw / 2f
                    SignBoardMetrics(
                        width = sw, height = sh,
                        fontSize = minOf(0.68f * sh / (l + 0.7f), 0.56f * sw / n / 1.08f),
                        lines = lines, borderWidth = 0f, cornerRadius = 0.04f * sh,
                        pictogramSize = 0.5f * sh, showSubText = false,
                    )
                }
                StyleType.STICKER -> if (shape == StickerShape.CIRCLE) {
                    val d = 0.70f * minOf(w, h)
                    SignBoardMetrics(
                        width = d, height = d,
                        fontSize = minOf(0.60f * d / (l + 0.5f), 0.72f * d / n / 1.1f),
                        lines = lines, borderWidth = maxOf(1f, 0.035f * d), cornerRadius = d / 2,
                        pictogramSize = 0f, showSubText = false,
                    )
                } else {
                    val sw = minOf(0.80f * w, 1.40f * h)
                    val sh = sw / 2f
                    SignBoardMetrics(
                        width = sw, height = sh,
                        fontSize = minOf(0.76f * sh / (l + 0.5f), 0.76f * sw / n / 1.1f),
                        lines = lines, borderWidth = maxOf(1f, 0.03f * sh), cornerRadius = 0.06f * sh,
                        pictogramSize = 0f, showSubText = false,
                    )
                }
            }
        }
    }
}
