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

enum class SubtitleFont(val label: String) { SYSTEM("System"), BARLOW("Barlow"), SERIF("Serif"), MONO("Mono") }

/** [argb] sind ARGB-Farbwerte; „Gedimmt“ blendet im dunklen Saal weniger. */
enum class SubtitleColor(val label: String, val argb: Long) {
    WHITE("Weiß", 0xFFFFFFFF),
    YELLOW("Gelb", 0xFFFFE066),
    CYAN("Cyan", 0xFF9BE8F2),
    DIM("Gedimmt", 0xFFB8B8B8),
}

enum class SubtitleWeight(val label: String, val weight: Int) { NORMAL("Normal", 400), MEDIUM("Mittel", 600), BOLD("Fett", 800) }

enum class SubtitleOutline(val label: String) { SHADOW("Schatten"), OUTLINE("Kontur"), NONE("Keiner") }

enum class SubtitlePosition(val label: String) { TOP("Oben"), CENTER("Mitte"), BOTTOM("Unten") }

/** Abgedunkelte Fläche hinter dem Untertitel; [alpha] ist ihre Deckkraft, [OFF] zeichnet nichts. */
enum class SubtitleBackdrop(val label: String, val alpha: Float) { OFF("Aus", 0f), P35("35 %", .35f), P55("55 %", .55f), P85("85 %", .85f) }

/** Globale Standardwerte und Bedienung. Pro Titel gespeicherte Werte (Schrift, Helligkeit …) haben Vorrang. */
data class AppSettings(
    val defaultFontSize: Int = 40,
    val defaultBrightness: Int = 15,
    val keepScreenOn: Boolean = true,
    val skipSeconds: Int = 5,
    val boostSpeed: Float = 2f,
    val swipeSensitivity: SwipeSensitivity = SwipeSensitivity.MEDIUM,
    val searchLanguage: String = "en",
    val episodeTitleLanguage: String = "de", // "de" | "en"
    val subtitleFont: SubtitleFont = SubtitleFont.SYSTEM,
    val subtitleColor: SubtitleColor = SubtitleColor.WHITE,
    val subtitleWeight: SubtitleWeight = SubtitleWeight.MEDIUM,
    val subtitleOutline: SubtitleOutline = SubtitleOutline.SHADOW,
    val subtitlePosition: SubtitlePosition = SubtitlePosition.CENTER,
    val subtitleBackdrop: SubtitleBackdrop = SubtitleBackdrop.OFF,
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
        .put("episodeTitleLanguage", episodeTitleLanguage)
        .put("subtitleFont", subtitleFont.name)
        .put("subtitleColor", subtitleColor.name)
        .put("subtitleWeight", subtitleWeight.name)
        .put("subtitleOutline", subtitleOutline.name)
        .put("subtitlePosition", subtitlePosition.name)
        .put("subtitleBackdrop", subtitleBackdrop.name)

    /** Nur die Darstellungswerte (Schrift, Farbe, Stärke, Kante, Position, Hintergrund) auf Standard; alles andere bleibt. */
    fun withDefaultAppearance(): AppSettings {
        val d = AppSettings()
        return copy(
            subtitleFont = d.subtitleFont, subtitleColor = d.subtitleColor, subtitleWeight = d.subtitleWeight,
            subtitleOutline = d.subtitleOutline, subtitlePosition = d.subtitlePosition, subtitleBackdrop = d.subtitleBackdrop,
        )
    }

    companion object {
        private inline fun <reified E : Enum<E>> enumOr(o: JSONObject, key: String, default: E): E =
            enumValues<E>().firstOrNull { it.name == o.optString(key) } ?: default

        val SKIP_OPTIONS = listOf(5, 10, 30)
        val BOOST_OPTIONS = listOf(1.5f, 2f, 3f, 4f)

        /**
         * Liest Einstellungen tolerant: Fehlende oder unsinnige Werte fallen auf [base] zurück. Beim Laden ist das der
         * Standard, beim Wiederherstellen einer Sicherung der aktuelle Stand (E3: nichts überschreiben, was die Sicherung
         * nicht enthält).
         */
        fun fromJson(o: JSONObject?, base: AppSettings = AppSettings()): AppSettings {
            val d = base
            if (o == null) return d
            return AppSettings(
                defaultFontSize = o.optInt("defaultFontSize", d.defaultFontSize).coerceIn(24, 80),
                defaultBrightness = o.optInt("defaultBrightness", d.defaultBrightness).coerceIn(1, 100),
                keepScreenOn = o.optBoolean("keepScreenOn", d.keepScreenOn),
                skipSeconds = o.optInt("skipSeconds", d.skipSeconds).takeIf { it in SKIP_OPTIONS } ?: d.skipSeconds,
                boostSpeed = o.optDouble("boostSpeed", d.boostSpeed.toDouble()).toFloat().takeIf { it in BOOST_OPTIONS } ?: d.boostSpeed,
                swipeSensitivity = enumOr(o, "swipeSensitivity", d.swipeSensitivity),
                searchLanguage = o.optString("searchLanguage").takeIf { code -> Languages.all.any { it.first == code } } ?: d.searchLanguage,
                episodeTitleLanguage = o.optString("episodeTitleLanguage").takeIf { it == "de" || it == "en" } ?: d.episodeTitleLanguage,
                subtitleFont = enumOr(o, "subtitleFont", d.subtitleFont),
                subtitleColor = enumOr(o, "subtitleColor", d.subtitleColor),
                subtitleWeight = enumOr(o, "subtitleWeight", d.subtitleWeight),
                subtitleOutline = enumOr(o, "subtitleOutline", d.subtitleOutline),
                subtitlePosition = enumOr(o, "subtitlePosition", d.subtitlePosition),
                subtitleBackdrop = enumOr(o, "subtitleBackdrop", d.subtitleBackdrop),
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

    /** „Darstellung zurücksetzen“: Schrift, Farbe, Stärke, Kante, Position und Hintergrund auf Standard (ein [update], kein Löschen). */
    fun resetAppearance() = update { it.withDefaultAppearance() }

    private fun load(): AppSettings =
        runCatching { AppSettings.fromJson(prefs.getString(KEY, null)?.let(::JSONObject)) }.getOrDefault(AppSettings())

    private companion object { const val KEY = "app_settings" }
}
