package com.cinemasub.app.ui.player

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cinemasub.app.data.SubtitleAppearance
import com.cinemasub.app.data.SubtitleEntry
import com.cinemasub.app.data.SubtitleRepository
import com.cinemasub.app.data.withAppearance
import android.os.SystemClock
import com.cinemasub.app.engine.ResumePolicy
import com.cinemasub.app.engine.SubtitleLookup
import com.cinemasub.app.engine.SynchronizationEngine
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

val SPEEDS = listOf(0.5f, 0.75f, 1f, 1.25f, 1.5f, 2f, 4f, 8f)
const val MIN_FONT = 24
const val MAX_FONT = 80
const val DEFAULT_BRIGHTNESS = 15

/** Warum der Player nicht öffnen kann; den Text wählt der Screen aus den Ressourcen (P-E12). */
enum class PlayerError { FILE_NOT_FOUND, FILE_UNREADABLE }

class PlayerViewModel(private val repo: SubtitleRepository, private val fileId: String) : ViewModel() {

    val settings = repo.settings.settings

    private val engine = SynchronizationEngine()
    private var job: Job? = null
    private var entries: List<SubtitleEntry> = emptyList()
    private var maxEnd = LongArray(0)
    private var speedBeforeBoost: Float? = null

    private val _loaded = MutableStateFlow(false)
    val loaded: StateFlow<Boolean> = _loaded
    private val _error = MutableStateFlow<PlayerError?>(null)
    val error: StateFlow<PlayerError?> = _error

    private val _title = MutableStateFlow("")
    val title: StateFlow<String> = _title
    /** Virtuelle Filmzeit in ms (Uhr + Seek-Slider). */
    private val _filmMs = MutableStateFlow(0L)
    val filmMs: StateFlow<Long> = _filmMs
    private val _running = MutableStateFlow(false)
    val running: StateFlow<Boolean> = _running
    private val _speed = MutableStateFlow(1f)
    val speed: StateFlow<Float> = _speed
    private val _boosting = MutableStateFlow(false)
    val boosting: StateFlow<Boolean> = _boosting
    private val _offsetMs = MutableStateFlow(0L)
    val offsetMs: StateFlow<Long> = _offsetMs
    private val _fontSize = MutableStateFlow(40)
    val fontSize: StateFlow<Int> = _fontSize
    private val _brightness = MutableStateFlow(DEFAULT_BRIGHTNESS)
    val brightness: StateFlow<Int> = _brightness
    private val _keepScreenOn = MutableStateFlow(true)
    val keepScreenOn: StateFlow<Boolean> = _keepScreenOn
    /** Verbleibende Zeit bis zum geplanten Filmstart (Kino-Werbung), null wenn kein Timer läuft. */
    private val _countdownMs = MutableStateFlow<Long?>(null)
    val countdownMs: StateFlow<Long?> = _countdownMs
    private var countdownEndsAt: Long? = null
    private val _currentIndex = MutableStateFlow(-1)
    val currentIndex: StateFlow<Int> = _currentIndex

    /** Länge der virtuellen Filmzeit für den Slider. */
    var lengthMs: Long = 2 * 3_600_000L
        private set

    fun entryAt(index: Int): SubtitleEntry? = entries.getOrNull(index)

    /**
     * Lädt den Titel frisch aus der Datenbank und startet die Uhr-Schleife. Wird beim Betreten des Players aufgerufen;
     * so zeigt ein erneutes Öffnen immer den aktuellen Stand (z.B. nach „Zurücksetzen“ oder einer Wiederherstellung).
     */
    fun start() {
        job?.cancel()
        job = viewModelScope.launch {
            _loaded.value = false
            _error.value = null
            val f = repo.get(fileId)
            if (f == null) { _error.value = PlayerError.FILE_NOT_FOUND; return@launch }
            try {
                val loadedEntries = repo.load(f)
                // Erst die Hilfstabelle, dann die Liste: beide müssen für publish() zusammenpassen
                maxEnd = SubtitleLookup.prefixMaxEnd(loadedEntries)
                entries = loadedEntries
            } catch (e: Exception) {
                if (e is kotlin.coroutines.cancellation.CancellationException) throw e
                _error.value = PlayerError.FILE_UNREADABLE
                return@launch
            }
            _title.value = listOfNotNull(f.mediaTitle ?: f.name.substringBeforeLast('.'), f.episodeTitle).joinToString(" – ")
            lengthMs = maxOf((entries.lastOrNull()?.endTimeMs ?: 0L) + 10 * 60_000L, 30 * 60_000L)
            speedBeforeBoost = null
            _boosting.value = false
            engine.pause()
            engine.offsetMs = f.offsetMs
            engine.setSpeed(f.playbackSpeed)
            val resume = ResumePolicy.compute(f, System.currentTimeMillis())
            engine.seekTo(resume.positionMs)
            if (resume.running) engine.play()
            _offsetMs.value = f.offsetMs
            _speed.value = f.playbackSpeed
            _fontSize.value = f.fontSizePx
            _brightness.value = f.brightnessPercent ?: DEFAULT_BRIGHTNESS
            _keepScreenOn.value = f.keepScreenOn
            publish()
            _loaded.value = true
            tickLoop()
        }
    }

    /** Verlässt den Player-Bildschirm: Zustand sichern und die Schleife beenden (die Uhr läuft rechnerisch weiter, siehe [ResumePolicy]). */
    fun stop() {
        save()
        job?.cancel()
        job = null
    }

    private fun publish() {
        val film = engine.filmTimeMs()
        _filmMs.value = film
        _running.value = engine.running
        _currentIndex.value = SubtitleLookup.activeIndex(entries, film + engine.offsetMs, maxEnd)
    }

    private suspend fun tickLoop() {
        var sinceSave = 0
        while (true) {
            publish()
            countdownEndsAt?.let { end ->
                val left = end - SystemClock.elapsedRealtime()
                if (left <= 0) { countdownEndsAt = null; _countdownMs.value = null; engine.play(); publish(); save() }
                else _countdownMs.value = left
            }
            delay(33)
            if (engine.running && ++sinceSave >= 150) { sinceSave = 0; save() }
        }
    }

    // --- Wiedergabe ---
    fun togglePlay() {
        if (countdownEndsAt != null) cancelCountdown()
        if (engine.running) { engine.pause(); save() } else engine.play()
        publish()
    }

    /** Startet die Uhr automatisch in [minutes] Minuten – für die Werbung vor dem Film. */
    fun startCountdown(minutes: Int) {
        engine.pause()
        countdownEndsAt = SystemClock.elapsedRealtime() + minutes * 60_000L
        _countdownMs.value = minutes * 60_000L
        publish()
    }

    fun cancelCountdown() { countdownEndsAt = null; _countdownMs.value = null }

    /** Verlässt den Titel bewusst: Uhr anhalten und speichern, damit nichts „weiterläuft“. */
    fun pauseAndSave() {
        cancelCountdown()
        engine.pause()
        publish()
        save()
    }

    fun seekBy(deltaMs: Long) { engine.seekBy(deltaMs); publish() }
    fun seekTo(filmMs: Long) { engine.seekTo(filmMs); publish() }

    fun setSpeed(value: Float) {
        if (speedBeforeBoost != null) speedBeforeBoost = value else engine.setSpeed(value)
        _speed.value = value
        publish()
    }

    fun startBoost() {
        if (speedBeforeBoost != null) return
        speedBeforeBoost = engine.speed
        engine.setSpeed(settings.value.boostSpeed)
        _boosting.value = true
    }

    fun endBoost() {
        val prev = speedBeforeBoost ?: return
        speedBeforeBoost = null
        engine.setSpeed(prev)
        _boosting.value = false
    }

    // --- Synchronisation / Darstellung ---
    fun adjustOffset(deltaMs: Long) { setOffset(engine.offsetMs + deltaMs) }
    fun setOffset(ms: Long) {
        engine.offsetMs = ms.coerceIn(-3_600_000L, 3_600_000L)
        _offsetMs.value = engine.offsetMs
        publish()
    }

    fun setFontSize(px: Int) { _fontSize.value = px.coerceIn(MIN_FONT, MAX_FONT) }

    /** Darstellung gilt global (alle Titel, auch die Einstellungen) und wirkt sofort auf den Untertitel. */
    fun setAppearance(appearance: SubtitleAppearance) { repo.settings.update { it.withAppearance(appearance) } }

    /** „Darstellung zurücksetzen“ im Player: Darstellung auf Standard und die Titelgröße auf die Vorgabe (E2). */
    fun resetAppearance() {
        repo.settings.resetAppearance()
        setFontSize(settings.value.defaultFontSize)
    }

    fun setBrightness(percent: Int) { _brightness.value = percent.coerceIn(1, 100) }
    fun setKeepScreenOn(on: Boolean) { _keepScreenOn.value = on }

    // --- Persistenz ---
    fun save() {
        if (!_loaded.value) return
        val now = System.currentTimeMillis()
        repo.savePlayerState(
            id = fileId,
            offsetMs = engine.offsetMs,
            position = engine.filmTimeMs(),
            speed = speedBeforeBoost ?: engine.speed,
            fontSize = _fontSize.value,
            brightness = _brightness.value,
            keepOn = _keepScreenOn.value,
            usedAt = now,
            wallMs = now,
            running = engine.running,
        )
    }

    override fun onCleared() = save()
}
