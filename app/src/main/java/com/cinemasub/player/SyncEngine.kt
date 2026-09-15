package com.cinemasub.player

/** Monotonic-clock virtual timeline; no wall-clock time is used. */
class SyncEngine(
    initialPositionMs: Long = 0,
    initialOffsetMs: Long = 0,
    initialSpeed: Float = 1f
) {
    private var basePositionMs = initialPositionMs.coerceAtLeast(0)
    private var startedAtNanos = 0L
    var isPlaying: Boolean = false
        private set
    var offsetMs: Long = initialOffsetMs
        private set
    var speed: Float = initialSpeed
        private set

    fun basePosition(nowNanos: Long): Long = if (isPlaying) {
        (basePositionMs + ((nowNanos - startedAtNanos) / 1_000_000.0 * speed)).toLong().coerceAtLeast(0)
    } else basePositionMs

    fun effectivePosition(nowNanos: Long): Long = (basePosition(nowNanos) + offsetMs).coerceAtLeast(0)

    fun play(nowNanos: Long) { if (!isPlaying) { startedAtNanos = nowNanos; isPlaying = true } }
    fun pause(nowNanos: Long) { if (isPlaying) { basePositionMs = basePosition(nowNanos); isPlaying = false } }
    fun seek(positionMs: Long, nowNanos: Long) { basePositionMs = positionMs.coerceAtLeast(0); if (isPlaying) startedAtNanos = nowNanos }
    fun jump(deltaMs: Long, nowNanos: Long) = seek(basePosition(nowNanos) + deltaMs, nowNanos)
    fun setOffset(value: Long) { offsetMs = value }
    fun adjustOffset(deltaMs: Long) { offsetMs += deltaMs }
    fun setSpeed(value: Float, nowNanos: Long) { basePositionMs = basePosition(nowNanos); speed = value; if (isPlaying) startedAtNanos = nowNanos }
}
