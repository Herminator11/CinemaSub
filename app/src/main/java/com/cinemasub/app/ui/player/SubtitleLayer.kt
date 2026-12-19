package com.cinemasub.app.ui.player

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.cinemasub.app.R
import com.cinemasub.app.data.AppSettings
import com.cinemasub.app.data.SubtitleEntry
import com.cinemasub.app.data.SubtitlePosition
import com.cinemasub.app.ui.AppTheme
import com.cinemasub.app.ui.SubtitleText
import com.cinemasub.app.ui.formatClock
import com.cinemasub.app.ui.formatSpeed
import com.cinemasub.app.ui.theme.CinemaType
import com.cinemasub.app.ui.theme.PlayerColors

/**
 * Untertitelebene mit festem Layout (P-E2, P-N1): Sie füllt den Bildschirm und hält oben und unten den Platz
 * für die Steuerung frei – unabhängig davon, ob die Steuerung gerade sichtbar ist. So springt der Text nicht,
 * und die Steuerung liegt als Overlay darüber, ohne ihn zu verdecken. Nur ein offenes Panel schiebt ihn nach oben.
 */
@Composable
internal fun SubtitleLayer(
    state: PlayerUiState,
    filmMs: () -> Long,
    countdownMs: () -> Long?,
    reserved: PaddingValues,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier.fillMaxSize().padding(reserved).padding(16.dp),
        contentAlignment = when (state.settings.subtitlePosition) {
            SubtitlePosition.TOP -> Alignment.TopCenter
            SubtitlePosition.CENTER -> Alignment.Center
            SubtitlePosition.BOTTOM -> Alignment.BottomCenter
        },
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            if (state.countdownActive) {
                Text(stringResource(R.string.player_countdown_label), style = CinemaType.monoCaps, color = AppTheme.TextSecondary)
                Countdown(countdownMs)
            } else {
                // Vor dem Start (Uhr bei 0, angehalten) steht ein Hinweis statt des Untertitels
                val atStart by remember { derivedStateOf { filmMs() == 0L } }
                val text = state.entry?.text
                    ?: if (atStart && !state.running) stringResource(R.string.player_start_hint) else ""
                SubtitleText(text, state.settings, state.fontSize.toFloat(), Modifier.fillMaxWidth())
            }
            Spacer(Modifier.height(18.dp))
            Text(
                state.entry?.let { cueInfo(it) } ?: " ",
                style = CinemaType.bodyCompact, color = PlayerColors.onScrimMuted,
            )
        }
    }
}

@Composable
private fun cueInfo(entry: SubtitleEntry) = stringResource(R.string.player_cue_info, entry.id, formatClock(entry.startTimeMs))

@Composable
private fun Countdown(countdownMs: () -> Long?) {
    Text(formatCountdown(countdownMs() ?: 0L), style = MaterialTheme.typography.displayLarge, color = AppTheme.Accent)
}

/**
 * Gedimmte Uhr oben, solange die Steuerung ausgeblendet ist. Liegt im freigehaltenen oberen Streifen und schiebt den
 * Untertitel nicht (P-N1). Tempo erscheint nur, wenn es vom Standard abweicht; Pause als Symbol (P-U1).
 */
@Composable
internal fun ReadingClock(filmMs: () -> Long, state: PlayerUiState, modifier: Modifier = Modifier) {
    val running = state.running
    val speed = if (state.boosting) state.settings.boostSpeed else state.speed
    Row(modifier.padding(top = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        val clock = formatClock(filmMs()) + if (speed != 1f || state.boosting) " · ${formatSpeed(speed)}" else ""
        Text(clock, style = CinemaType.monoClock, color = PlayerColors.onScrimDim)
        if (!running) {
            Text(" · ", style = CinemaType.monoClock, color = PlayerColors.onScrimDim)
            Icon(Icons.Rounded.Pause, stringResource(R.string.player_paused), Modifier.size(14.dp), tint = PlayerColors.onScrimDim)
        }
    }
}

/** Schwebendes Fenster: nur Untertitel (oder Countdown), ohne Bedienelemente und ohne Gesten. */
@Composable
internal fun PipSubtitle(state: PlayerUiState, countdownMs: () -> Long?) {
    Box(Modifier.fillMaxSize().background(PlayerColors.screen).padding(8.dp), contentAlignment = Alignment.Center) {
        val countdown = countdownMs()
        val text = if (countdown != null) formatCountdown(countdown) else state.entry?.text ?: ""
        SubtitleText(text, state.settings, (state.fontSize * PIP_FONT_SCALE).coerceIn(PIP_FONT_MIN, PIP_FONT_MAX))
    }
}

/** Im kleinen Fenster schrumpft der Text auf gut ein Drittel, in festen Grenzen (Schriftgröße in sp). */
private const val PIP_FONT_SCALE = 0.36f
private const val PIP_FONT_MIN = 12f
private const val PIP_FONT_MAX = 22f
