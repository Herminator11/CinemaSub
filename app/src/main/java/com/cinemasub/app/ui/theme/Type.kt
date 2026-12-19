package com.cinemasub.app.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.cinemasub.app.ui.AppTheme

/*
 * Schriftrollen „Cinema Noir": Bebas Neue (Display), Barlow (Body), Space Mono (Zeiten, Daten, Labels).
 *
 * Phase 3 übernimmt die heute sichtbaren Werte 1:1. Darum erben die Rollen Zeilenhöhe und Laufweite von dem
 * Material-Stil, in dem der Text bisher stand: Fließtext von `bodyLarge` (24 sp / 0,5 sp), Titel in der
 * TopAppBar von `titleLarge` (28 sp), Dialogtitel von `headlineSmall` (32 sp), Buttons/Chips/Menüs von
 * `labelLarge` (20 sp). Rollen, die Material-Komponenten selbst lesen (bodyLarge/Medium/Small, labelLarge,
 * headlineSmall), behalten die Material-Maße und tauschen nur die Schrift. Feinschliff der Maße: Phase 4.
 */
private val M3 = Typography()

/** Basis für Text, der bisher ohne eigenen Stil in einer Column/Card stand (geerbtes `bodyLarge`). */
private val Inline = M3.bodyLarge

val CinemaTypography = Typography(
    displayLarge = Inline.copy(fontFamily = AppTheme.Display, fontSize = 96.sp),
    headlineLarge = M3.titleLarge.copy(fontFamily = AppTheme.Display, fontSize = 30.sp, letterSpacing = 2.sp),
    headlineMedium = M3.titleLarge.copy(fontFamily = AppTheme.Display, fontSize = 28.sp, letterSpacing = 2.sp),
    headlineSmall = M3.headlineSmall.copy(fontFamily = AppTheme.Display),
    titleLarge = Inline.copy(fontFamily = AppTheme.Display, fontSize = 22.sp, letterSpacing = 1.sp),
    titleMedium = Inline.copy(fontFamily = AppTheme.Body, fontWeight = FontWeight.SemiBold, fontSize = 17.sp),
    titleSmall = Inline.copy(fontFamily = AppTheme.Body, fontWeight = FontWeight.Medium, fontSize = 15.sp),
    bodyLarge = M3.bodyLarge.copy(fontFamily = AppTheme.Body),
    bodyMedium = M3.bodyMedium.copy(fontFamily = AppTheme.Body),
    bodySmall = M3.bodySmall.copy(fontFamily = AppTheme.Body),
    labelLarge = M3.labelLarge.copy(fontFamily = AppTheme.Body),
    labelMedium = Inline.copy(fontFamily = AppTheme.Mono, fontSize = 11.sp),
    labelSmall = Inline.copy(fontFamily = AppTheme.Mono, fontSize = 10.sp),
)

/**
 * Stile, für die Material keine eigene Rolle hat (heute verwendete Größen, die zwischen den Rollen liegen).
 * Phase 4 kann sie beim Komponenten-Umbau auf die Typography-Rollen zusammenführen.
 */
object CinemaType {
    /** Titel von Player-Panels und Hinweisen (Tempo-Panel, „Titel eingeben"); Maße wie Fließtext, anders als Dialogtitel. */
    val panelTitle = Inline.copy(fontFamily = AppTheme.Display, fontSize = 24.sp)
    /** Panel-Titel mit Laufweite 1 („SYNCHRONISATION"). */
    val panelTitleWide = Inline.copy(fontFamily = AppTheme.Display, fontSize = 24.sp, letterSpacing = 1.sp)
    /** Titel eines leeren Zustands („Keine Treffer"). */
    val emptyTitle = Inline.copy(fontFamily = AppTheme.Display, fontSize = 28.sp)

    /** Titel in Listenkarten (Bibliothek). */
    val cardTitle = Inline.copy(fontFamily = AppTheme.Body, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, lineHeight = 19.sp)
    /** Großer Fließtext: Suchfeld, Player-Titel (mit SemiBold), Helligkeitsanzeige. */
    val bodyXLarge = Inline.copy(fontFamily = AppTheme.Body, fontSize = 18.sp)
    /** Kompakter Fließtext in Listen: Folgentitel, Untertitel-Nummer im Player. */
    val bodyCompact = Inline.copy(fontFamily = AppTheme.Body, fontSize = 14.sp)
    /** Hinweise und Unterzeilen. */
    val caption = Inline.copy(fontFamily = AppTheme.Body, fontSize = 13.sp)
    /** Kleinster Fließtext: Erklärung im Sync-Panel. */
    val captionSmall = Inline.copy(fontFamily = AppTheme.Body, fontSize = 12.sp)

    /** Aktionen in Großbuchstaben (FAB); erbt die Maße von `labelLarge`. */
    val monoAction = M3.labelLarge.copy(fontFamily = AppTheme.Mono, fontWeight = FontWeight.Bold, fontSize = 12.sp, letterSpacing = 1.sp)
    /** Plaketten („FILM", „SERIE", „HI" …). */
    val monoBadge = Inline.copy(fontFamily = AppTheme.Mono, fontWeight = FontWeight.Bold, fontSize = 10.sp, letterSpacing = 1.sp)
    /** Überzeile in Großbuchstaben („WEITERLESEN"). */
    val monoOverline = Inline.copy(fontFamily = AppTheme.Mono, fontWeight = FontWeight.Bold, fontSize = 10.sp, letterSpacing = 2.sp)
    /** Zeiten im Player. */
    val monoClock = Inline.copy(fontFamily = AppTheme.Mono, fontSize = 12.sp)
    /** Kurze Werte: Sprunganzeige, Folgennummer (mit Bold). */
    val monoBody = Inline.copy(fontFamily = AppTheme.Mono, fontSize = 13.sp)
    /** Gesperrte Großbuchstaben über dem Countdown („FILM BEGINNT IN"). */
    val monoCaps = Inline.copy(fontFamily = AppTheme.Mono, fontSize = 14.sp, letterSpacing = 2.sp)
    /** Hervorgehobener kurzer Wert (Tempo-Anzeige beim Halten). */
    val monoStrong = Inline.copy(fontFamily = AppTheme.Mono, fontWeight = FontWeight.Bold, fontSize = 14.sp)
    /** Großer Zahlenwert (Offset im Sync-Panel). */
    val monoValue = Inline.copy(fontFamily = AppTheme.Mono, fontWeight = FontWeight.Bold, fontSize = 34.sp)
}
