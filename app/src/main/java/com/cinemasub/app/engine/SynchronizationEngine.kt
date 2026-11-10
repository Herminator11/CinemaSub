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
    /** maxEnd[i] = größte Endzeit der Einträge 0..i; begrenzt die Rückwärtssuche in [activeIndex]. */
    fun prefixMaxEnd(entries: List<SubtitleEntry>): LongArray {
        val out = LongArray(entries.size)
        var max = Long.MIN_VALUE
        for (i in entries.indices) {
            max = maxOf(max, entries[i].endTimeMs)
            out[i] = max
        }
        return out
    }

    /**
     * Index des aktiven Eintrags (bei Überlappung der zuletzt begonnene) oder -1.
     * [maxEnd] aus [prefixMaxEnd] ist optional und beendet die Rückwärtssuche früh.
     */
    fun activeIndex(entries: List<SubtitleEntry>, timeMs: Long, maxEnd: LongArray? = null): Int {
        var lo = 0
        var hi = entries.size - 1
        var last = -1
        while (lo <= hi) {
            val mid = (lo + hi) ushr 1
            if (entries[mid].startTimeMs <= timeMs) { last = mid; lo = mid + 1 } else hi = mid - 1
        }
        var i = last
        while (i >= 0) {
            if (entries[i].endTimeMs > timeMs) return i
            if (maxEnd != null && maxEnd[i] <= timeMs) break // kein früherer Eintrag läuft noch
            i--
        }
        return -1
    }
}
