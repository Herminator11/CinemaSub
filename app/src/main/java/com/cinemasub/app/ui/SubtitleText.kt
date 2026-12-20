package com.cinemasub.app.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cinemasub.app.data.AppSettings
import com.cinemasub.app.data.SubtitleBackdrop
import com.cinemasub.app.data.SubtitleFont
import com.cinemasub.app.data.SubtitleOutline
import com.cinemasub.app.ui.theme.SubtitleColors


private fun fontFamilyOf(f: SubtitleFont): FontFamily = when (f) {
    SubtitleFont.SYSTEM -> FontFamily.Default
    SubtitleFont.BARLOW -> AppTheme.Body
    SubtitleFont.SERIF -> FontFamily.Serif
    SubtitleFont.MONO -> AppTheme.Mono
}

/** Zeilenhöhe als Vielfaches der Schriftgröße. */
private const val LINE_HEIGHT_FACTOR = 1.22f
/** Konturbreite als Anteil der Schriftgröße. */
private const val OUTLINE_WIDTH_FACTOR = 0.14f
/** Schatten in Pixeln (wie bisher dichteabhängig, vgl. P-E7). */
private val SHADOW_OFFSET = Offset(0f, 3f)
private const val SHADOW_BLUR = 12f
/**
 * Innenabstand der Hintergrundfläche um den Text. Die Fläche wird nur gezeichnet (drawBehind) und ragt in den
 * vorhandenen Rand der Untertitelebene (16 dp im Player, 8 dp im schwebenden Fenster, 12 dp in der Vorschau);
 * das Layout ändert sich nicht, der Text springt beim Umschalten nicht.
 */
private val BACKDROP_PAD_H = 8.dp
private val BACKDROP_PAD_V = 4.dp

/** Der Untertitel-Text im gewählten Aussehen – gemeinsam für Kino-Ansicht, schwebendes Fenster und Vorschau. */
@Composable
fun SubtitleText(text: String, settings: AppSettings, fontSizeSp: Float, modifier: Modifier = Modifier) {
    val color = Color(settings.subtitleColor.argb)
    // Bei OFF bleibt der Modifier leer: kein Pixel anders als vor Phase 6.
    var layout by remember { mutableStateOf<TextLayoutResult?>(null) }
    val onLayout: (TextLayoutResult) -> Unit = { layout = it }
    val backdrop = if (settings.subtitleBackdrop == SubtitleBackdrop.OFF) Modifier else Modifier.subtitleBackdrop(
        layout = { layout },
        color = SubtitleColors.backdrop.copy(alpha = settings.subtitleBackdrop.alpha),
        shape = MaterialTheme.shapes.small,
    )
    val base = TextStyle(
        fontSize = fontSizeSp.sp,
        lineHeight = (fontSizeSp * LINE_HEIGHT_FACTOR).sp,
        fontFamily = fontFamilyOf(settings.subtitleFont),
        fontWeight = FontWeight(settings.subtitleWeight.weight),
        textAlign = TextAlign.Center,
    )
    when (settings.subtitleOutline) {
        SubtitleOutline.OUTLINE -> {
            val strokePx = with(LocalDensity.current) { (fontSizeSp * OUTLINE_WIDTH_FACTOR).sp.toPx() }
            Box(modifier.then(backdrop)) {
                // Nur Zeichnung: TalkBack soll den Text nicht doppelt lesen (P-E6)
                Text(
                    text, Modifier.fillMaxWidth().clearAndSetSemantics {}, color = SubtitleColors.edge,
                    style = base.copy(drawStyle = Stroke(width = strokePx, join = StrokeJoin.Round)),
                )
                Text(text, Modifier.fillMaxWidth(), color = color, style = base, onTextLayout = onLayout)
            }
        }
        SubtitleOutline.SHADOW -> Text(
            text, modifier.then(backdrop), color = color,
            style = base.copy(shadow = Shadow(SubtitleColors.edge, SHADOW_OFFSET, SHADOW_BLUR)),
            onTextLayout = onLayout,
        )
        SubtitleOutline.NONE -> Text(text, modifier.then(backdrop), color = color, style = base, onTextLayout = onLayout)
    }
}

/**
 * Zeichnet eine Fläche in [shape] hinter die tatsächlich belegten Zeilen (nicht die volle Breite) plus Innenabstand.
 * Reine Zeichnung ohne Layout-Einfluss; bei leerem Text nichts.
 */
private fun Modifier.subtitleBackdrop(layout: () -> TextLayoutResult?, color: Color, shape: Shape): Modifier = drawBehind {
    val l = layout() ?: return@drawBehind
    if (l.layoutInput.text.isBlank() || l.lineCount == 0) return@drawBehind
    var left = Float.MAX_VALUE
    var right = -Float.MAX_VALUE
    for (i in 0 until l.lineCount) {
        if (l.getLineRight(i) <= l.getLineLeft(i)) continue // Leerzeile
        left = minOf(left, l.getLineLeft(i))
        right = maxOf(right, l.getLineRight(i))
    }
    if (right <= left) return@drawBehind
    val padH = BACKDROP_PAD_H.toPx()
    val padV = BACKDROP_PAD_V.toPx()
    val top = l.getLineTop(0) - padV
    val bottom = l.getLineBottom(l.lineCount - 1) + padV
    val outline = shape.createOutline(Size(right - left + 2 * padH, bottom - top), layoutDirection, this)
    translate(left - padH, top) { drawOutline(outline, color) }
}
