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
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.sp
import com.cinemasub.app.data.AppSettings
import com.cinemasub.app.data.SubtitleFont
import com.cinemasub.app.data.SubtitleOutline

private fun fontFamilyOf(f: SubtitleFont): FontFamily = when (f) {
    SubtitleFont.SYSTEM -> FontFamily.Default
    SubtitleFont.BARLOW -> AppTheme.Body
    SubtitleFont.SERIF -> FontFamily.Serif
    SubtitleFont.MONO -> AppTheme.Mono
}

/** Der Untertitel-Text im gewählten Aussehen – gemeinsam für Kino-Ansicht, schwebendes Fenster und Vorschau. */
@Composable
fun SubtitleText(text: String, settings: AppSettings, fontSizeSp: Float, modifier: Modifier = Modifier) {
    val color = Color(settings.subtitleColor.argb)
    val base = TextStyle(
        fontSize = fontSizeSp.sp,
        lineHeight = (fontSizeSp * 1.22f).sp,
        fontFamily = fontFamilyOf(settings.subtitleFont),
        fontWeight = FontWeight(settings.subtitleWeight.weight),
        textAlign = TextAlign.Center,
    )
    when (settings.subtitleOutline) {
        SubtitleOutline.OUTLINE -> {
            val strokePx = with(LocalDensity.current) { (fontSizeSp * 0.14f).sp.toPx() }
            Box(modifier) {
                Text(
                    text, Modifier.fillMaxWidth(), color = Color.Black,
                    style = base.copy(drawStyle = Stroke(width = strokePx, join = StrokeJoin.Round)),
                )
                Text(text, Modifier.fillMaxWidth(), color = color, style = base)
            }
        }
        SubtitleOutline.SHADOW -> Text(
            text, modifier, color = color,
            style = base.copy(shadow = Shadow(Color.Black, Offset(0f, 3f), 12f)),
        )
        SubtitleOutline.NONE -> Text(text, modifier, color = color, style = base)
    }
}
