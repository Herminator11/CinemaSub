package com.cinemasub.app.engine

import android.os.SystemClock
import com.cinemasub.app.data.SubtitleEntry

/**
 * Virtuelle Filmzeit, unabhängig von der Systemuhr (monotone Uhr, keine Wanduhr).
 *
 * filmTime schreitet im Play-Zustand mit [speed] fort; effectiveTime = filmTime + offset
 * wird für die Untertitelsuche genutzt. Die Original-Zeitstempel bleiben unverändert.
 */
class SynchronizationEngine(
    private val nanoClock: () -> Long = SystemClock::elapsedRealtimeNanos,
) {
    private var baseMs = 0.0
    private var anchorNanos = 0L

    var running = false
        private set
    var speed = 1f
        private set
    var offsetMs = 0L

    fun filmTimeMs(): Long = filmTimeExact().toLong()
    fun effectiveTimeMs(): Long = filmTimeMs() + offsetMs

    private fun filmTimeExact(): Double =
        if (running) baseMs + (nanoClock() - anchorNanos) / 1_000_000.0 * speed else baseMs

    private fun rebase() {
        baseMs = filmTimeExact()
        anchorNanos = nanoClock()
    }

    fun play() {
        if (running) return
        anchorNanos = nanoClock()
        running = true
    }

    fun pause() {
        if (!running) return
        rebase()
        running = false
    }

    fun setSpeed(value: Float) {
        rebase()
        speed = value
    }

    fun seekTo(filmMs: Long) {
        baseMs = filmMs.coerceAtLeast(0).toDouble()
        anchorNanos = nanoClock()
    }

    fun seekBy(deltaMs: Long) = seekTo((filmTimeExact() + deltaMs).toLong())
}

/** Findet die Untertitel, die zur Zeit [timeMs] aktiv sind (Liste muss nach Start sortiert sein). */
object SubtitleLookup {
    /** Index des aktiven Eintrags (bei Überlappung der zuletzt begonnene) oder -1. */
    fun activeIndex(entries: List<SubtitleEntry>, timeMs: Long): Int {
        var lo = 0
        var hi = entries.size - 1
        var last = -1
        while (lo <= hi) {
            val mid = (lo + hi) ushr 1
            if (entries[mid].startTimeMs <= timeMs) { last = mid; lo = mid + 1 } else hi = mid - 1
        }
        var i = last
        var steps = 0
        while (i >= 0 && steps < 8) {
            if (entries[i].endTimeMs > timeMs) return i
            i--; steps++
        }
        return -1
    }
}
