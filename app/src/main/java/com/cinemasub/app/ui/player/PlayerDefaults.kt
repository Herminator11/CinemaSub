package com.cinemasub.app.ui.player

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Forward10
import androidx.compose.material.icons.rounded.Forward30
import androidx.compose.material.icons.rounded.Forward5
import androidx.compose.material.icons.rounded.Replay10
import androidx.compose.material.icons.rounded.Replay30
import androidx.compose.material.icons.rounded.Replay5
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Zeitkonstanten des Players an einer Stelle (P-T11). */
internal object PlayerTiming {
    /** Steuerung blendet sich nach dieser Ruhezeit aus (nicht bei aktivem TalkBack). */
    const val AUTO_HIDE_MS = 4000L
    /** Doppeltipp-Sprünge in diesem Abstand werden addiert. */
    const val STREAK_WINDOW_MS = 900L
    /** Einfacher Tipp in diesem Abstand nach einem Sprung springt erneut. */
    const val STREAK_TAP_MS = 700L
    /** Anzeige der Sprungsumme. */
    const val FLASH_MS = 700L
    /** Anzeige der Helligkeit nach dem Wischen. */
    const val HUD_MS = 900L
    /** Hinweis im gesperrten Zustand. */
    const val LOCK_HINT_MS = 3500L
    /** So lange muss das Schloss gehalten werden. */
    const val UNLOCK_HOLD_MS = 1000
}

/**
 * Maße der Kino-Ansicht. Die Untertitelebene hält oben und unten immer so viel Platz frei, wie die Steuerung braucht,
 * damit der Text beim Ein- und Ausblenden nicht springt (P-N1). Im Querformat ist die Steuerung kompakt (P-E2).
 */
internal object PlayerLayout {
    /** Unter dieser Höhe (Querformat am Handy) wird die Steuerung einzeilig. */
    val compactHeight = 480.dp
    /**
     * Zeilenbreite, unter der im Querformat nicht alle Chips mit Text passen. Gemessen am Gerät (S931B): etwa 650 dp,
     * mit „Timer aus" etwa 675 dp; die Zeile dort ist rund 714 dp breit.
     */
    val compactRowMinWidth = 680.dp
    /** Oberer Streifen: Titelzeile bzw. Uhr im Lesemodus. */
    val topReserve = 56.dp
    /** Unterer Streifen: Zeitstrahl, Start/Pause und Chips. */
    fun bottomReserve(compact: Boolean): Dp = if (compact) 128.dp else 236.dp
    val topScrim = 110.dp
    fun bottomScrim(compact: Boolean): Dp = bottomReserve(compact) + 40.dp
    val playButton = 68.dp
    val skipButton = 52.dp
    /** Höchstens dieser Anteil der Bildschirmhöhe für das Panel von unten; der Rest bleibt dem Untertitel. */
    const val SHEET_MAX_FRACTION_COMPACT = 0.55f
    const val SHEET_MAX_FRACTION = 0.6f
}

internal fun formatCountdown(ms: Long): String {
    val total = (ms + 999) / 1000
    return "%d:%02d".format(total / 60, total % 60)
}

internal fun skipIcon(back: Boolean, seconds: Int): ImageVector = when (seconds) {
    10 -> if (back) Icons.Rounded.Replay10 else Icons.Rounded.Forward10
    30 -> if (back) Icons.Rounded.Replay30 else Icons.Rounded.Forward30
    else -> if (back) Icons.Rounded.Replay5 else Icons.Rounded.Forward5
}
