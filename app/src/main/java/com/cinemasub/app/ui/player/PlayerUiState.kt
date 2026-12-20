package com.cinemasub.app.ui.player

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import com.cinemasub.app.data.AppSettings
import com.cinemasub.app.data.SubtitleAppearance
import com.cinemasub.app.data.SubtitleEntry

/**
 * Was die Kino-Ansicht zeigt. Die Filmzeit und der Countdown fehlen hier absichtlich: Sie ändern sich 30-mal pro
 * Sekunde und werden als Lambda nur dort gelesen, wo sie angezeigt werden (P-E5).
 */
@Immutable
internal data class PlayerUiState(
    val title: String,
    val running: Boolean,
    val speed: Float,
    val boosting: Boolean,
    val offsetMs: Long,
    val fontSize: Int,
    val brightness: Int,
    val keepScreenOn: Boolean,
    val countdownActive: Boolean,
    val entry: SubtitleEntry?,
    val lengthMs: Long,
    val settings: AppSettings,
)

/** Alle Eingaben der Kino-Ansicht. Nur [PlayerScreen] kennt das ViewModel. */
@Stable
internal class PlayerActions(
    val togglePlay: () -> Unit,
    val seekBy: (Long) -> Unit,
    val seekTo: (Long) -> Unit,
    val setSpeed: (Float) -> Unit,
    val startBoost: () -> Unit,
    val endBoost: () -> Unit,
    val adjustOffset: (Long) -> Unit,
    val setOffset: (Long) -> Unit,
    val setFontSize: (Int) -> Unit,
    val setAppearance: (SubtitleAppearance) -> Unit,
    /** Darstellung auf Standard und die Titelgröße auf die Vorgabe für neue Titel (E2). */
    val resetAppearance: () -> Unit,
    val setBrightness: (Int) -> Unit,
    val setKeepScreenOn: (Boolean) -> Unit,
    val startCountdown: (Int) -> Unit,
    val cancelCountdown: () -> Unit,
    val save: () -> Unit,
    /** Uhr anhalten, speichern und die Kino-Ansicht verlassen. */
    val leave: () -> Unit,
)

internal fun PlayerViewModel.actions(onExit: () -> Unit) = PlayerActions(
    togglePlay = ::togglePlay,
    seekBy = ::seekBy,
    seekTo = ::seekTo,
    setSpeed = ::setSpeed,
    startBoost = ::startBoost,
    endBoost = ::endBoost,
    adjustOffset = ::adjustOffset,
    setOffset = ::setOffset,
    setFontSize = ::setFontSize,
    setAppearance = ::setAppearance,
    resetAppearance = ::resetAppearance,
    setBrightness = ::setBrightness,
    setKeepScreenOn = ::setKeepScreenOn,
    startCountdown = ::startCountdown,
    cancelCountdown = ::cancelCountdown,
    save = ::save,
    leave = { pauseAndSave(); onExit() },
)
