package com.cinemasub.app.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.sp
import com.cinemasub.app.data.AppSettings
import com.cinemasub.app.data.SubtitleAppearance
import com.cinemasub.app.data.appearance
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

/** Grundstil des Untertitels (ohne Farbe und Kante); auch zum Ausmessen der Vorschau. */
internal fun subtitleTextStyle(appearance: SubtitleAppearance, fontSizeSp: Float) = TextStyle(
    fontSize = fontSizeSp.sp,
    lineHeight = (fontSizeSp * LINE_HEIGHT_FACTOR).sp,
    fontFamily = fontFamilyOf(appearance.font),
    fontWeight = FontWeight(appearance.weight.weight),
    textAlign = TextAlign.Center,
)

/** Der Untertitel-Text im gewählten Aussehen – gemeinsam für Kino-Ansicht, schwebendes Fenster und Vorschau. */
@Composable
fun SubtitleText(text: String, settings: AppSettings, fontSizeSp: Float, modifier: Modifier = Modifier) =
    SubtitleText(text, settings.appearance, fontSizeSp, modifier)

/** Wie oben, nur mit der Darstellung allein (für die Vorschau im `AppearancePicker`). */
@Composable
fun SubtitleText(text: String, appearance: SubtitleAppearance, fontSizeSp: Float, modifier: Modifier = Modifier) {
    val color = Color(appearance.color.argb)
    val base = subtitleTextStyle(appearance, fontSizeSp)
    when (appearance.outline) {
        SubtitleOutline.OUTLINE -> {
            val strokePx = with(LocalDensity.current) { (fontSizeSp * OUTLINE_WIDTH_FACTOR).sp.toPx() }
            Box(modifier) {
                // Nur Zeichnung: TalkBack soll den Text nicht doppelt lesen (P-E6)
                Text(
                    text, Modifier.fillMaxWidth().clearAndSetSemantics {}, color = SubtitleColors.edge,
                    style = base.copy(drawStyle = Stroke(width = strokePx, join = StrokeJoin.Round)),
                )
                Text(text, Modifier.fillMaxWidth(), color = color, style = base)
            }
        }
        SubtitleOutline.SHADOW -> Text(
            text, modifier, color = color,
            style = base.copy(shadow = Shadow(SubtitleColors.edge, SHADOW_OFFSET, SHADOW_BLUR)),
        )
        SubtitleOutline.NONE -> Text(text, modifier, color = color, style = base)
    }
}
