package com.cinemasub.player

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.cinemasub.data.SubtitleEntryEntity
import com.cinemasub.data.SubtitleFileEntity
import com.cinemasub.data.SubtitleRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class PlayerState(
    val file: SubtitleFileEntity? = null,
    val entries: List<SubtitleEntryEntity> = emptyList(),
    val basePositionMs: Long = 0,
    val effectivePositionMs: Long = 0,
    val playing: Boolean = false,
    val error: String? = null
) {
    val activeEntry: SubtitleEntryEntity? get() = entries.firstOrNull { effectivePositionMs in it.startTimeMs..it.endTimeMs }
    val durationMs: Long get() = entries.maxOfOrNull { it.endTimeMs } ?: 1L
}

class PlayerViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = SubtitleRepository(application)
    private var engine = SyncEngine()
    private val _state = MutableStateFlow(PlayerState())
    val state: StateFlow<PlayerState> = _state.asStateFlow()

    fun load(id: String) = viewModelScope.launch {
        repository.load(id)?.let { (file, entries) ->
            engine = SyncEngine(file.lastPositionMs, file.offsetMs, file.playbackSpeed)
            _state.value = PlayerState(file = file, entries = entries, basePositionMs = file.lastPositionMs, effectivePositionMs = (file.lastPositionMs + file.offsetMs).coerceAtLeast(0))
        } ?: run { _state.value = PlayerState(error = "Untertiteldatei wurde nicht gefunden.") }
    }

    fun tick(nowNanos: Long) = update(nowNanos)
    fun toggle(nowNanos: Long) { if (engine.isPlaying) engine.pause(nowNanos) else engine.play(nowNanos); update(nowNanos) }
    fun jump(deltaMs: Long, nowNanos: Long) { engine.jump(deltaMs, nowNanos); update(nowNanos) }
    fun seek(positionMs: Long, nowNanos: Long) { engine.seek(positionMs, nowNanos); update(nowNanos) }
    fun setOffset(value: Long, nowNanos: Long) { engine.setOffset(value); update(nowNanos) }
    fun adjustOffset(deltaMs: Long, nowNanos: Long) { engine.adjustOffset(deltaMs); update(nowNanos) }
    fun setSpeed(speed: Float, nowNanos: Long) {
        engine.setSpeed(speed, nowNanos)
        _state.value = _state.value.copy(file = _state.value.file?.copy(playbackSpeed = speed))
        update(nowNanos)
    }
    fun setFontSize(size: Int) = updateFile { it.copy(fontSizeSp = size.coerceIn(32, 64)) }
    fun setBrightness(percent: Int) = updateFile { it.copy(brightnessPercent = percent.coerceIn(1, 100)) }
    fun setKeepScreenOn(enabled: Boolean) = updateFile { it.copy(keepScreenOn = enabled) }

    private fun update(nowNanos: Long) {
        val current = _state.value
        _state.value = current.copy(basePositionMs = engine.basePosition(nowNanos), effectivePositionMs = engine.effectivePosition(nowNanos), playing = engine.isPlaying)
    }
    private fun updateFile(transform: (SubtitleFileEntity) -> SubtitleFileEntity) {
        val file = _state.value.file ?: return
        val updated = transform(file)
        _state.value = _state.value.copy(file = updated)
        viewModelScope.launch { repository.save(updated.copy(lastPositionMs = engine.basePosition(System.nanoTime()), offsetMs = engine.offsetMs, playbackSpeed = engine.speed, lastUsedAt = System.currentTimeMillis())) }
    }
    fun persist() = updateFile { it }
}
