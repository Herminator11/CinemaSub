package com.cinemasub.app.ui

import androidx.compose.foundation.background
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import com.cinemasub.app.R
import com.cinemasub.app.ui.theme.CinemaColorScheme
import com.cinemasub.app.ui.theme.CinemaShapes
import com.cinemasub.app.ui.theme.CinemaTypography

// ─────────────────────────────────────────────────────────────
// DESIGN TOKENS · "Cinema Noir / Projektor-Cyan"
//
// Schwesterapp der Watchlist (Noir + Bernsteingold): gleiche Schriften,
// gleiche Kartenform und Abstufung der Flächen – aber auf Nachtblau
// und mit kühlem Cyan als Gegenspieler zum warmen Gold.
//
// Farb-, Schrift- und Formwerte stehen nur hier und in ui/theme/ (Color.kt, Type.kt, Shape.kt).
// Screens lesen sie über MaterialTheme bzw. die Token-Objekte, nie als Literal.
// ─────────────────────────────────────────────────────────────
object AppTheme {
    /** Hintergrund. Derselbe Wert steht als `cs_bg` in `res/values/colors.xml` (Fenster vor Compose); `ThemeTokenTest` hält beide gleich. */
    val DarkBg = Color(0xFF090C12)
    val DarkSurface = Color(0xFF121722)
    val DarkSurface2 = Color(0xFF1D2433)

    val Accent = Color(0xFF56C7D8)
    val AccentBright = Color(0xFF9BE8F2)
    /** Deckend: Akzent 16 % auf [DarkSurface2]; Material-Rolle `primaryContainer`. */
    val AccentContainer = Color(0xFF263E4D)
    /** Durchscheinend: Akzent 16 % für Plaketten auf Karten („FOLGEN", „STAFFELPAKET"). */
    val AccentTint = Accent.copy(alpha = 0.16f)
    val Hairline = Color(0x3356C7D8)
    /** Deckend: [Hairline] auf [DarkSurface]; Material-Rolle `outlineVariant`. */
    val HairlineOpaque = Color(0xFF203A46)

    val TextPrimary = Color(0xFFE8EEF4)
    val TextSecondary = Color(0xFF8A97A8)
    val TextTertiary = Color(0xFF3F4856)
    /** Rahmen von Feldern und Umrandungs-Buttons (≥ 3 : 1 auf allen Flächen); Material-Rolle `outline`. */
    val Outline = Color(0xFF667388)

    val Error = Color(0xFFF2A19B)
    val ErrorContainer = Color(0xFF4A1C1C)
    val OnErrorContainer = Color(0xFFFFDAD6)

    /** Verlauf von [cinemaBackground], oben nach unten. */
    val BgTop = Color(0xFF111624)
    val BgMid = Color(0xFF0A0D14)
    val BgBottom = Color(0xFF06080C)

    val Display = FontFamily(Font(R.font.bebas_neue_regular, FontWeight.Normal))
    val Mono = FontFamily(
        Font(R.font.space_mono_regular, FontWeight.Normal),
        Font(R.font.space_mono_bold, FontWeight.Bold),
    )
    val Body = FontFamily(
        Font(R.font.barlow_regular, FontWeight.Normal),
        Font(R.font.barlow_medium, FontWeight.Medium),
        Font(R.font.barlow_semibold, FontWeight.SemiBold),
        Font(R.font.barlow_bold, FontWeight.Bold),
    )
}

fun Modifier.cinemaBackground(): Modifier = background(
    Brush.verticalGradient(
        0.0f to AppTheme.BgTop,
        0.45f to AppTheme.BgMid,
        1.0f to AppTheme.BgBottom,
    ),
)

@Composable
fun CinemaTheme(content: @Composable () -> Unit) =
    MaterialTheme(colorScheme = CinemaColorScheme, typography = CinemaTypography, shapes = CinemaShapes, content = content)

fun formatClock(ms: Long): String {
    val s = (ms.coerceAtLeast(0)) / 1000
    return "%02d:%02d:%02d".format(s / 3600, (s % 3600) / 60, s % 60)
}

fun formatOffset(ms: Long): String {
    val sign = if (ms < 0) "−" else if (ms > 0) "+" else "±"
    val abs = kotlin.math.abs(ms)
    return "$sign${abs / 1000},${(abs % 1000) / 100} s"
}

fun formatSpeed(v: Float): String =
    (if (v == v.toInt().toFloat()) v.toInt().toString() else v.toString().trimEnd('0')) + "×"
