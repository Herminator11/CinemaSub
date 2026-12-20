package com.cinemasub.app.data

/**
 * Nur die Darstellungswerte des Untertitels (Schrift, Farbe, Stärke, Kante, Position). So muss der gemeinsame
 * `AppearancePicker` nicht die ganze [AppSettings] kennen. Die Schriftgröße gehört nicht dazu: Sie ist pro Titel
 * gespeichert bzw. in den Einstellungen die Vorgabe für neue Titel.
 */
data class SubtitleAppearance(
    val font: SubtitleFont,
    val color: SubtitleColor,
    val weight: SubtitleWeight,
    val outline: SubtitleOutline,
    val position: SubtitlePosition,
) {
    companion object {
        /** Standard-Darstellung, abgeleitet aus [AppSettings], damit es nur eine Quelle gibt. */
        val DEFAULT: SubtitleAppearance get() = AppSettings().appearance
    }
}

val AppSettings.appearance: SubtitleAppearance
    get() = SubtitleAppearance(subtitleFont, subtitleColor, subtitleWeight, subtitleOutline, subtitlePosition)

/** Übernimmt die Darstellung; alle anderen Einstellungen bleiben. */
fun AppSettings.withAppearance(a: SubtitleAppearance): AppSettings = copy(
    subtitleFont = a.font, subtitleColor = a.color, subtitleWeight = a.weight,
    subtitleOutline = a.outline, subtitlePosition = a.position,
)
