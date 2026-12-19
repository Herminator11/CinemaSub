# CinemaSub

Android-App (Kotlin, Jetpack Compose, Material 3, Room, Koin), mit der man im Kino Untertitel auf dem Handy mitliest. Eigener App-Code liegt in `:app` (`com.cinemasub.app`): Bibliothek (`HomeScreen`), Untertitelsuche über SubDL (`FindSubtitlesScreen`), Einstellungen mit Backup (`SettingsScreen`) und Player (`PlayerScreen`, Bild-im-Bild über `Pip`). Die Module unter `core/` und `feature/player` stammen aus NextPlayer (GPL-3.0, siehe `LICENSE-NextPlayer-GPL3`).

Laufender Umbau: `docs/umbauplan.md` (Phasen, Freigabe-Stellen, Arbeitsweise mit Subagents).

## Befehle

- Build: `./gradlew assembleDebug`
- Typecheck: `./gradlew :app:compileDebugKotlin`
- Unit-Tests: `./gradlew :app:testDebugUnitTest`
- Lint: `./gradlew :app:lintDebug`
- Manuelle Geräte-Testliste: `TESTLISTE.md`

## Datensicherheit (höchste Priorität)

Die installierte App `com.cinemasub.app` auf dem Handy enthält echte Nutzerdaten. Am 19.12.2026 wurde sie durch einen Fremdbuild mit derselben `applicationId` überschrieben und per `pm clear` geleert; es gab keine Sicherung.

- Vor jedem Gerätetest ein Backup in der App (Einstellungen → Sichern, ZIP).
- **Niemals** auf dem Gerät: `adb uninstall com.cinemasub.app`, `adb shell pm clear com.cinemasub.app`, `run-as com.cinemasub.app` mit Schreibzugriff, Installieren über die echte App.
- Testbuilds laufen als eigene App: Der Debug-Build hat `applicationIdSuffix ".dev"` (`com.cinemasub.app.dev`, Name „CinemaSub Dev"). Auf dem Gerät nur den Debug-Build installieren (`./gradlew installDebug`), nie `installRelease`. Das Suffix nicht entfernen.
- Nur die Hauptsitzung berührt das Handy. Subagents haben keinen Gerätezugriff, pushen nicht und mergen nicht nach `main`.
- Room: keine destruktive Migration. Jede Schemaänderung braucht eine echte `Migration`, ein neues Schema unter `app/schemas/` und einen Test.
- Änderungen an `AppSettings` müssen alte Backups importierbar lassen (Unit-Test in `BackupCodecTest`).

## Git

- Arbeit auf Branches (`design-overhaul/<Datum>` und Teilbranches), kleine thematische Commits.
- Nichts nach `main` mergen und nichts pushen ohne ausdrückliches Wort des Nutzers.

## UI-Komponenten-Regeln

**Grundprinzip:** Komponenten mit Verhalten (Button, Chip, Snackbar, Bottom Sheet, Dialog, Menü, Tabs, Slider, Switch) nie selbst aus `Box` + `clickable` + `pointerInput` bauen. Die Material-3-Komponente nehmen.

**Berechtigte Ausnahmen** sind Gesten, die Material 3 nicht hat: Doppeltippen zum Springen, Halten für 2×, Wischen für Spulen und Helligkeit, Wiederholen bei gedrücktem Button, Entsperren durch Halten. Sie setzen auf `Surface` bzw. einer Material-Komponente auf, damit Ripple, Fokus, Mindestgröße und Semantik erhalten bleiben, und bekommen eine TalkBack-Alternative.

### Foundations

- `androidx.compose.material3` ist die Basis; Compose-Versionen kommen aus dem BOM, alle anderen aus `gradle/libs.versions.toml`.
- Farben, Formen und Schriften kommen nur aus `AppTheme` bzw. `MaterialTheme` (`ui/Theme.kt`). Keine neuen `Color(0xFF…)`-, `Color.White/Black`-, `fontSize`/`sp`- oder Radius-Literale in Screens.
- Das Material-Baseline-Theme (Violett, Roboto, Pillenform) ist tabu. Dynamic Color bleibt aus.
- Icons sind Vektor-Icons mit `contentDescription`, keine Emoji oder Unicode-Zeichen als Icon-Ersatz.
- Jedes Bedienelement hat mindestens 48 dp Trefferfläche und eine Rolle bzw. Beschriftung für TalkBack.

### Specialists (eine Lösung pro Aufgabe)

| Aufgabe | Lösung |
| --- | --- |
| Kurzmeldungen, Rückgängig | `SnackbarHost` + `SnackbarHostState` |
| Panels von unten (Tempo, Sync, Darstellung) | `ModalBottomSheet` |
| Bestätigungen | `AlertDialog` |
| Kontextmenü | `DropdownMenu` |
| Umschalter und Auswahl | `FilterChip`, `SegmentedButton`, `Switch` |
| Animierte Zahlen | `AnimatedContent`, Ziffern in Space Mono |
| Navigation | `navigation-compose` (Umstellung in Phase 5, nur nach Freigabe) |
| Poster | Coil |

### Effekte und Kino-Regeln

- Die App wird im dunklen Kinosaal benutzt: nur dunkel, keine hellen Flächen, keine Dauer-Animationen, nichts, was Sitznachbarn stört.
- Höchstens ein großer Eye-Catcher pro Screen; im Player ist das der Untertiteltext.
- Bewegung nur als Antwort auf eine Eingabe (`animate*AsState`, `AnimatedVisibility`, `AnimatedContent`).

### Programmierprinzipien

- Zustandslose Screens: State und Callbacks rein, keine ViewModels in tiefen Composables.
- Eine Quelle pro Token; gemeinsame Bausteine in `ui/components/`, kein doppelter Code.
- Eine Aufgabe pro Datei, neue Dateien nicht über etwa 300 Zeilen.
- Die vorhandenen Unit-Tests bleiben grün.

### Installation

Neue Abhängigkeiten nur über `gradle/libs.versions.toml` bzw. das Compose-BOM. Vor dem Hinzufügen Artefaktname und Version in der offiziellen Doku prüfen, nichts raten. Jede neue Abhängigkeit im Abschlussbericht nennen.

## Design-Tokens „Cinema Noir / Projektor-Cyan"

Quelle: `app/src/main/java/com/cinemasub/app/ui/Theme.kt` (`AppTheme`, `CinemaTheme`, `cinemaBackground()`). Schwesterlinie zu MyWatchlist (Noir + Bernsteingold): gleiche Schriften, gleiche Flächenabstufung, kühles Cyan statt Gold. Die App ist immer dunkel.

| Token | Wert | Material-Rolle |
| --- | --- | --- |
| `DarkBg` | `#090C12` | `background`, `onPrimary` |
| `DarkSurface` | `#121722` | `surface` |
| `DarkSurface2` | `#1D2433` | `surfaceVariant`, `secondaryContainer` |
| `Accent` (Projektor-Cyan) | `#56C7D8` | `primary` |
| `AccentBright` | `#9BE8F2` | `secondary` |
| `Hairline` | `#56C7D8` @ 20 % | Trennlinien, Rahmen |
| `TextPrimary` | `#E8EEF4` | `onBackground`, `onSurface` |
| `TextSecondary` | `#8A97A8` | `onSurfaceVariant` |
| `TextTertiary` | `#3F4856` | `outline` |
| Hintergrund | Verlauf `#111624` → `#0A0D14` → `#06080C` | `cinemaBackground()` |
| Display-Schrift | Bebas Neue | Titel |
| Body-Schrift | Barlow (Regular bis Bold) | Fließtext |
| Mono-Schrift | Space Mono | Zeiten, Offsets, Daten, Labels |

Regeln dazu:

- Eine Akzentfarbe (Cyan). Sie markiert die Hauptaktion eines Screens und Werte, die vom Standard abweichen (Offset ungleich 0, Tempo ungleich 1×).
- `Typography`, `Shapes` und Scrim-Farben für den Player werden in Phase 3 aus den bestehenden Werten als Tokens angelegt; bis dahin keine neuen Literale.
- Der Untertiteltext richtet sich nach den Darstellungs-Einstellungen des Nutzers (`AppSettings`, `SubtitleText.kt`).

## Screenshots

`./gradlew :app:testDebugUnitTest --tests "*ScreenshotTest*" -Pscreenshots.dir="$PWD/ab-test/screenshots/b"` rendert alle Zustände (Home, Suche, Einstellungen, Player; hoch und quer) auf der JVM (Robolectric + Roborazzi), ohne Emulator und ohne Netzwerk (die API-Keys in `local.properties` müssen gesetzt sein, sonst bricht der Suche-Test mit Meldung ab). Vorher-Stand: `ab-test/screenshots/a/`. Nach UI-Änderungen die Bilder ansehen. Details: `ab-test/README.md`.
