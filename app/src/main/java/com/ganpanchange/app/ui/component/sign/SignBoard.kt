package com.ganpanchange.app.ui.component.sign

import android.annotation.SuppressLint
import android.content.Context
import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.core.graphics.toColorInt
import com.ganpanchange.app.ui.theme.GanpanColors
import com.ganpanchange.domain.model.SignStyle
import com.ganpanchange.domain.model.StickerShape
import com.ganpanchange.domain.model.StyleType

/**
 * CMP-03 drawn sign (PRD §4.5): the sign word on a backdrop that hints where it hangs, used when a card has
 * no photo. Sizes come from [SignBoardMetrics]; colors come from the card data, not the theme.
 * Text is sized in dp (not sp) because the sign is a picture: it must not grow with the system font size.
 */
@Composable
fun SignBoard(korean: String, style: SignStyle, modifier: Modifier = Modifier) {
    BoxWithConstraints(modifier.fillMaxSize().background(backdrop(style.type)).glassShine(style.type), contentAlignment = Alignment.Center) {
        val m = remember(style, korean, maxWidth, maxHeight) {
            SignBoardMetrics.of(style.type, style.shape, maxWidth.value, maxHeight.value, korean)
        }
        if (m.width <= 0f || m.height <= 0f) return@BoxWithConstraints
        val bg = parseColor(style.background)
        val fg = parseColor(style.foreground)
        val bd = style.border?.let(::parseColor) ?: Color.Transparent
        val text = signText(m.fontSize.dp, fg)
        val shape = if (style.type == StyleType.STICKER && style.shape == StickerShape.CIRCLE) CircleShape else RoundedCornerShape(m.cornerRadius.dp)
        val signModifier = Modifier
            .size(m.width.dp, m.height.dp)
            .shadow((0.02f * m.height).dp, shape, ambientColor = GanpanColors.signShadow, spotColor = GanpanColors.signShadow)
            .clip(shape)
            .background(bg)

        when (style.type) {
            StyleType.STOREFRONT -> Box(signModifier, contentAlignment = Alignment.Center) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .padding(horizontal = (0.026f * m.width).dp, vertical = (0.07f * m.height).dp)
                        .border(m.borderWidth.dp, bd, RoundedCornerShape(2.dp)),
                )
                Text(korean, style = text.copy(letterSpacing = 0.08.em), maxLines = 1, softWrap = false)
                val sub = style.subText
                if (sub != null && m.showSubText) {
                    Text(
                        sub,
                        style = text.copy(fontSize = with(LocalDensity.current) { (0.09f * m.height).dp.toSp() }, fontWeight = FontWeight.Medium, letterSpacing = 0.em),
                        color = fg.copy(alpha = 0.9f),
                        modifier = Modifier.align(Alignment.BottomEnd).padding(end = (0.06f * m.width).dp, bottom = (0.15f * m.height).dp),
                        maxLines = 1,
                    )
                }
            }
            StyleType.VERTICAL -> Box(signModifier, contentAlignment = Alignment.Center) {
                Box(Modifier.fillMaxSize().padding((0.05f * m.width).dp).border(m.borderWidth.dp, bd, RoundedCornerShape(4.dp)))
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy((0.03f * m.height).dp)) {
                    korean.replace(" ", "").codePoints().toArray().forEach { cp ->
                        Text(String(Character.toChars(cp)), style = text, maxLines = 1, softWrap = false)
                    }
                }
            }
            StyleType.PUBLIC -> Row(
                signModifier.padding(horizontal = (0.07f * m.width).dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy((0.03f * m.width).dp),
            ) {
                val icon = style.icon?.let { pictogramRes(LocalContext.current, it) }
                if (icon != null) Icon(painterResource(icon), contentDescription = null, tint = fg, modifier = Modifier.size(m.pictogramSize.dp))
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    m.lines.forEach { Text(it, style = text.copy(lineHeight = 1.1.em), maxLines = 1, softWrap = false) }
                }
            }
            StyleType.STICKER -> Box(signModifier.border(m.borderWidth.dp, bd, shape), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    m.lines.forEach { Text(it, style = text.copy(lineHeight = 1.1.em), maxLines = 1, softWrap = false) }
                }
            }
        }
    }
}

@Composable
private fun signText(size: Dp, color: Color): TextStyle {
    val sp = with(LocalDensity.current) { size.toSp() }
    // Drawn signs use the system Korean font in Black, like real shop signs (PRD §4.2.2).
    return TextStyle(color = color, fontSize = sp, fontWeight = FontWeight.Black, textAlign = TextAlign.Center, lineHeight = 1.em)
}

private fun backdrop(type: StyleType): Brush = when (type) {
    StyleType.STOREFRONT, StyleType.VERTICAL -> Brush.verticalGradient(listOf(GanpanColors.wallTop, GanpanColors.wallBottom))
    StyleType.PUBLIC -> Brush.verticalGradient(listOf(GanpanColors.concreteTop, GanpanColors.concreteBottom))
    StyleType.STICKER -> Brush.linearGradient(listOf(GanpanColors.glassStart, GanpanColors.glassEnd), Offset.Zero, Offset.Infinite)
}

/** Two diagonal light streaks on shop glass; faint brick lines on walls. */
private fun Modifier.glassShine(type: StyleType): Modifier = when (type) {
    StyleType.STICKER -> drawBehind {
        fun streak(from: Float, to: Float) = Path().apply {
            moveTo(size.width * from, 0f); lineTo(size.width * to, 0f)
            lineTo(size.width * to - size.height * 0.9f, size.height); lineTo(size.width * from - size.height * 0.9f, size.height); close()
        }
        drawPath(streak(0.40f, 0.48f), GanpanColors.glassShine)
        drawPath(streak(0.52f, 0.545f), GanpanColors.glassShine)
    }
    StyleType.STOREFRONT, StyleType.VERTICAL -> drawBehind {
        val step = size.height * 0.07f
        var y = step
        while (y < size.height) { drawLine(GanpanColors.wallLine, Offset(0f, y), Offset(size.width, y), 1f); y += step }
    }
    StyleType.PUBLIC -> this
}

/** "#RRGGBB" from the card data (validated by ContentValidator). */
internal fun parseColor(hex: String): Color = Color(hex.toColorInt())

/**
 * Pictogram drawable for a Material Symbols name in the card data, e.g. "wc" → ms_wc_fill.
 * Looked up by name so a new card's pictogram needs only the drawable (tools/icon/fetch-symbols.js),
 * no Kotlin change (FR-91). Unknown names draw no pictogram.
 */
@SuppressLint("DiscouragedApi") // name-based lookup is the point: pictograms are data, not code
@DrawableRes
internal fun pictogramRes(context: Context, name: String): Int? =
    context.resources.getIdentifier("ms_${name}_fill", "drawable", context.packageName).takeIf { it != 0 }
