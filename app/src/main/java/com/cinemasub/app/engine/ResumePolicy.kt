package com.cinemasub.app.engine

import com.cinemasub.app.data.SubtitleFile

data class ResumeState(val positionMs: Long, val running: Boolean)

/**
 * Stellt die Filmzeit nach dem Beenden der App wieder her. Lief die Uhr beim letzten Speichern,
 * rechnen wir mit der Wanduhr nach, wie weit der Film seither gekommen ist. Ist die Pause zu lang
 * (z.B. App gestern beendet), bleibt es bei der gespeicherten Position, pausiert.
 */
object ResumePolicy {
    const val MAX_GAP_MS = 4 * 3_600_000L

    fun compute(file: SubtitleFile, nowMs: Long): ResumeState {
        val saved = file.lastSavedWallMs
        if (!file.wasRunning || saved == null) return ResumeState(file.lastPositionMs, false)
        val gap = nowMs - saved
        if (gap < 0 || gap > MAX_GAP_MS) return ResumeState(file.lastPositionMs, false)
        return ResumeState(file.lastPositionMs + (gap * file.playbackSpeed).toLong(), true)
    }
}
