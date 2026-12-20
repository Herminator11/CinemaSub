package com.cinemasub.app.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.ui.graphics.Color
import com.cinemasub.app.ui.AppTheme

/**
 * Vollständiges dunkles Farbschema: Jede Material-Rolle zeigt auf ein Token aus [AppTheme],
 * damit Snackbar, Sheet, Dialog, Karte, Menü und Switch nie auf das Baseline-Schema (Violett, hell) zurückfallen.
 */
val CinemaColorScheme = darkColorScheme(
    primary = AppTheme.Accent,
    onPrimary = AppTheme.DarkBg,
    primaryContainer = AppTheme.AccentContainer,
    onPrimaryContainer = AppTheme.AccentBright,
    inversePrimary = AppTheme.Accent,

    secondary = AppTheme.AccentBright,
    onSecondary = AppTheme.DarkBg,
    secondaryContainer = AppTheme.DarkSurface2,
    onSecondaryContainer = AppTheme.TextPrimary,

    tertiary = AppTheme.AccentBright,
    onTertiary = AppTheme.DarkBg,
    tertiaryContainer = AppTheme.AccentContainer,
    onTertiaryContainer = AppTheme.AccentBright,

    background = AppTheme.DarkBg,
    onBackground = AppTheme.TextPrimary,

    surface = AppTheme.DarkSurface,
    onSurface = AppTheme.TextPrimary,
    surfaceVariant = AppTheme.DarkSurface2,
    onSurfaceVariant = AppTheme.TextSecondary,
    // Gleich surface: keine Cyan-Tönung von Flächen mit tonalElevation (Menü, Sheet, Dialog)
    surfaceTint = AppTheme.DarkSurface,
    surfaceDim = AppTheme.DarkBg,
    surfaceBright = AppTheme.DarkSurface2,
    surfaceContainerLowest = AppTheme.DarkBg,
    surfaceContainerLow = AppTheme.DarkSurface,
    surfaceContainer = AppTheme.DarkSurface,
    surfaceContainerHigh = AppTheme.DarkSurface2,
    surfaceContainerHighest = AppTheme.DarkSurface2,

    inverseSurface = AppTheme.DarkSurface2,
    inverseOnSurface = AppTheme.TextPrimary,

    error = AppTheme.Error,
    onError = AppTheme.DarkBg,
    errorContainer = AppTheme.ErrorContainer,
    onErrorContainer = AppTheme.OnErrorContainer,

    outline = AppTheme.Outline,
    outlineVariant = AppTheme.HairlineOpaque,
    scrim = Color.Black,

    // Fixed-Rollen (Expressive-Komponenten): ebenfalls auf Theme-Werte, damit keine Baseline-Rolle übrig bleibt
    primaryFixed = AppTheme.AccentBright,
    primaryFixedDim = AppTheme.Accent,
    onPrimaryFixed = AppTheme.DarkBg,
    onPrimaryFixedVariant = AppTheme.DarkSurface2,
    secondaryFixed = AppTheme.DarkSurface2,
    secondaryFixedDim = AppTheme.DarkSurface,
    onSecondaryFixed = AppTheme.TextPrimary,
    onSecondaryFixedVariant = AppTheme.TextSecondary,
    tertiaryFixed = AppTheme.AccentBright,
    tertiaryFixedDim = AppTheme.Accent,
    onTertiaryFixed = AppTheme.DarkBg,
    onTertiaryFixedVariant = AppTheme.DarkSurface2,
)

/**
 * Player-Farben: Inhalte liegen auf reinem Schwarz und auf Scrims, nicht auf einer Material-Fläche.
 * Werte 1:1 wie vor Phase 3. Offen: E4 (Schwarz oder DarkBg als `screen`), Zusammenführen der Alpha-Stufen und
 * `onScrim` = TextPrimary statt Weiß (design-review B2) – beides ändert das Bild und gehört in Phase 4.
 */
object PlayerColors {
    /** Hintergrund von Player, schwebendem Fenster und Untertitel-Vorschau (OLED-Schwarz, Entscheidung E4 offen). */
    val screen = Color.Black

    /** Standard-Text und Symbole auf Schwarz bzw. Scrim. */
    val onScrim = Color.White
    /** Gedimmte Uhr, wenn die Steuerung ausgeblendet ist. */
    val onScrimDim = Color.White.copy(alpha = 0.4f)
    /** Untertitel-Nummer unter dem Text. */
    val onScrimMuted = Color.White.copy(alpha = 0.55f)
    /** Gesamtlänge neben dem Zeitstrahl. */
    val onScrimSoft = Color.White.copy(alpha = 0.6f)
    /** Hinweis im gesperrten Zustand. */
    val onScrimHint = Color.White.copy(alpha = 0.7f)

    /** Füllung von Chips und Sprungknöpfen. */
    val controlFill = Color.White.copy(alpha = 0.12f)
    /** Sprungknopf gedrückt; inaktiver Teil des Zeitstrahls. */
    val controlFillStrong = Color.White.copy(alpha = 0.25f)
    /** Kreis der Doppeltipp-Anzeige. */
    val skipFlash = Color.White.copy(alpha = 0.16f)
    /** Gedrückter Zustand von Sync-/Tempo-Knöpfen (deckend). */
    val controlPressed = Color(0xFF2B3548)

    /** Verlauf hinter der unteren Steuerung. */
    val scrimStrong = Color.Black.copy(alpha = 0.9f)
    /** Verlauf hinter der oberen Leiste. */
    val scrimTop = Color.Black.copy(alpha = 0.85f)
    /** Abdunklung hinter Panels. */
    val scrimSoft = Color.Black.copy(alpha = 0.55f)
    /** Pille der Tempo-Anzeige beim Halten. */
    val pill = Color.Black.copy(alpha = 0.6f)
    /** Helligkeitsanzeige. */
    val hudSurface = Color(0xCC222222)
    /** Entsperr-Knopf. */
    val unlockFill = Color(0xFF222222)
}

/** Untertitel: Kontur, Schatten und Hintergrundfläche. Textfarbe, Größe und Deckkraft der Fläche sind Nutzerwerte aus AppSettings. */
object SubtitleColors {
    val edge = Color.Black
    /** Fläche hinter dem Text; die Deckkraft kommt aus `SubtitleBackdrop.alpha`. */
    val backdrop = Color.Black
}
