package com.cinemasub.app.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import org.json.JSONObject

enum class SwipeSensitivity(val label: String, val stepDp: Int) {
    LOW("Niedrig", 160),
    MEDIUM("Mittel", 120),
    HIGH("Hoch", 80),
}

/** Globale Standardwerte und Bedienung. Pro Titel gespeicherte Werte (Schrift, Helligkeit …) haben Vorrang. */
data class AppSettings(
    val defaultFontSize: Int = 40,
    val defaultBrightness: Int = 15,
    val keepScreenOn: Boolean = true,
    val skipSeconds: Int = 5,
    val boostSpeed: Float = 2f,
    val swipeSensitivity: SwipeSensitivity = SwipeSensitivity.MEDIUM,
    val searchLanguage: String = "en",
) {
    /** Für Sicherungsdatei. */
    fun toJson(): JSONObject = JSONObject()
        .put("defaultFontSize", defaultFontSize)
        .put("defaultBrightness", defaultBrightness)
        .put("keepScreenOn", keepScreenOn)
        .put("skipSeconds", skipSeconds)
        .put("boostSpeed", boostSpeed.toDouble())
        .put("swipeSensitivity", swipeSensitivity.name)
        .put("searchLanguage", searchLanguage)

    companion object {
        val SKIP_OPTIONS = listOf(5, 10, 30)
        val BOOST_OPTIONS = listOf(1.5f, 2f, 3f, 4f)

        /** Liest Einstellungen tolerant: fehlende oder unsinnige Werte fallen auf den Standard zurück. */
        fun fromJson(o: JSONObject?): AppSettings {
            val d = AppSettings()
            if (o == null) return d
            return AppSettings(
                defaultFontSize = o.optInt("defaultFontSize", d.defaultFontSize).coerceIn(24, 80),
                defaultBrightness = o.optInt("defaultBrightness", d.defaultBrightness).coerceIn(1, 100),
                keepScreenOn = o.optBoolean("keepScreenOn", d.keepScreenOn),
                skipSeconds = o.optInt("skipSeconds", d.skipSeconds).takeIf { it in SKIP_OPTIONS } ?: d.skipSeconds,
                boostSpeed = o.optDouble("boostSpeed", d.boostSpeed.toDouble()).toFloat().takeIf { it in BOOST_OPTIONS } ?: d.boostSpeed,
                swipeSensitivity = SwipeSensitivity.entries.firstOrNull { it.name == o.optString("swipeSensitivity") } ?: d.swipeSensitivity,
                searchLanguage = o.optString("searchLanguage").takeIf { code -> Languages.all.any { it.first == code } } ?: d.searchLanguage,
            )
        }
    }
}

class SettingsRepository(context: Context) {
    private val prefs = context.getSharedPreferences("settings", Context.MODE_PRIVATE)
    private val _settings = MutableStateFlow(load())
    val settings: StateFlow<AppSettings> = _settings

    fun update(transform: (AppSettings) -> AppSettings) {
        val next = transform(_settings.value)
        _settings.value = next
        prefs.edit().putString(KEY, next.toJson().toString()).apply()
    }

    private fun load(): AppSettings =
        runCatching { AppSettings.fromJson(prefs.getString(KEY, null)?.let(::JSONObject)) }.getOrDefault(AppSettings())

    private companion object { const val KEY = "app_settings" }
}
