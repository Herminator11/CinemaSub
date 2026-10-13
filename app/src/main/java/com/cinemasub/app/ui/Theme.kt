package com.cinemasub.app.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val Scheme = darkColorScheme(
    background = Color.Black,
    surface = Color(0xFF111111),
    surfaceVariant = Color(0xFF1A1A1A),
    onBackground = Color.White,
    onSurface = Color.White,
    primary = Color.White,
    onPrimary = Color.Black,
    secondaryContainer = Color(0xFF2A2A2A),
    onSecondaryContainer = Color.White,
)

@Composable
fun CinemaTheme(content: @Composable () -> Unit) =
    MaterialTheme(colorScheme = Scheme, content = content)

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
