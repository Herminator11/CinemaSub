# CinemaSub

Android-App (Kotlin, Jetpack Compose, Material 3, Room, Koin), mit der man im Kino Untertitel auf dem Handy mitliest. Eigener App-Code liegt in `:app` (`com.cinemasub.app`): Bibliothek (`HomeScreen`), Untertitelsuche über SubDL (`FindSubtitlesScreen`), Einstellungen mit Backup (`SettingsScreen`) und Player (`PlayerScreen`, Bild-im-Bild über `PipController`, den `MainActivity` besitzt und per `LocalPipController` an den Player reicht). Navigation über `navigation-compose` mit typsicheren Routen (`ui/navigation/`), ViewModels, Datenbank und Repositories über Koin (`AppModule`). Je Screen ein Paket unter `ui/` (`home`, `search`, `settings`, `player`) mit zustandslosem Inhalt (`…Content(state, actions)`) und eigener Textdatei `res/values/strings_<screen>.xml`; gemeinsame Bausteine in `ui/components/`, der Untertiteltext in `ui/SubtitleText.kt`. Die Module unter `core/` und `feature/player` stammen aus NextPlayer (GPL-3.0, siehe `LICENSE-NextPlayer-GPL3`).

Laufender Umbau: `docs/umbauplan.md` (Phasen, Freigabe-Stellen, Arbeitsweise mit Subagents).

## Befehle

- Build: `./gradlew assembleDebug`
- Typecheck: `./gradlew :app:compileDebugKotlin`
- Unit-Tests: `./gradlew :app:testDebugUnitTest`
- Lint: `./gradlew :app:lintDebug`
- Manuelle Geräte-Testliste: `TESTLISTE.md`

## Testen ohne Zeitverschwendung

- Nur testen, was sich geändert hat. Was schon geprüft und grün ist, nicht noch einmal durchgehen.
- Gerätetests decken nur neues oder geändertes Verhalten ab, plus das, was JVM-Tests nicht sehen können (echte Bildschirmbreite, Gesten, Bild-im-Bild). Bereits bestandene Punkte aus früheren Gerätetests (`docs/geraetetest-*.md`) werden nicht wiederholt.
- Den vollen Unit- und Screenshot-Lauf einmal vor dem Zusammenführen bzw. Commit machen, nicht nach jeder Kleinigkeit; dazwischen nur gezielt die betroffenen Tests (`--tests "*Name*"`).
- Ergebnisse kurz melden, nicht jeden bestandenen Einzelschritt aufzählen.

## Datensicherheit (höchste Priorität)

Die installierte App `com.cinemasub.app` auf dem Handy enthält echte Nutzerdaten. Am 19.12.2026 wurde sie durch einen Fremdbuild mit derselben `applicationId` überschrieben und per `pm clear` geleert; es gab keine Sicherung.

- Vor jedem Gerätetest ein Backup in der App (Einstellungen → Sichern, ZIP).
- **Niemals** auf dem Gerät: `adb uninstall com.cinemasub.app`, `adb shell pm clear com.cinemasub.app`, `run-as com.cinemasub.app` mit Schreibzugriff, Installieren über die echte App.
- Testbuilds laufen als eigene App: Der Debug-Build hat `applicationIdSuffix ".dev"` (`com.cinemasub.app.dev`, Name „CinemaSub Dev"). Auf dem Gerät nur den Debug-Build installieren (`./gradlew installDebug`), nie `installRelease`. Das Suffix nicht entfernen.
- Der Nutzer will auf dem Handy nur eine App, die echte „CinemaSub“. „CinemaSub Dev“ nur für einen Gerätetest installieren und danach wieder entfernen (`adb uninstall com.cinemasub.app.dev`, nur dieses Paket). Neue Stände kommen über den Update-Weg unten in die echte App.
- Die echte App aktualisieren (nur auf ausdrückliches Wort des Nutzers und nach frischem Backup): Sie ist mit dem Debug-Schlüssel `~/.android/debug.keystore` signiert (Zertifikat „Android Debug“, SHA-256 `18:04:8C:…:5C:30`; Kopie in `~/CinemaSub-Backups/`). Release-Build mit diesem Schlüssel bauen, ohne die Build-Datei zu ändern: `./gradlew :app:assembleRelease -Pandroid.injected.signing.store.file=$HOME/.android/debug.keystore -Pandroid.injected.signing.store.password=android -Pandroid.injected.signing.key.alias=androiddebugkey -Pandroid.injected.signing.key.password=android`, dann `adb install -r app/build/outputs/apk/release/app-release.apk`. Vorher Signatur (`apksigner verify --print-certs`) und Paketname prüfen, nachher `firstInstallTime` (muss gleich bleiben). Ein anderer Schlüssel ginge nur per Deinstallation, also mit Datenverlust.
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
- Farben, Formen und Schriften kommen nur aus `AppTheme`, `MaterialTheme`, `CinemaType` und `PlayerColors`/`SubtitleColors` (`ui/Theme.kt`, `ui/theme/`). Keine neuen `Color(0xFF…)`-, `Color.White/Black`-, `fontSize`/`sp`- oder Radius-Literale in Screens.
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

Quelle: `app/src/main/java/com/cinemasub/app/ui/Theme.kt` (`AppTheme`, `CinemaTheme`, `cinemaBackground()`) und `ui/theme/` (`Color.kt`: `CinemaColorScheme`, `PlayerColors`, `SubtitleColors`; `Type.kt`: `CinemaTypography`, `CinemaType`; `Shape.kt`: `CinemaShapes`). Schwesterlinie zu MyWatchlist (Noir + Bernsteingold): gleiche Schriften, gleiche Flächenabstufung, kühles Cyan statt Gold. Die App ist immer dunkel.

| Token | Wert | Material-Rolle |
| --- | --- | --- |
| `DarkBg` | `#090C12` | `background`, `onPrimary`, `onSecondary`, `onTertiary`, `onError`, `surfaceDim`, `surfaceContainerLowest` |
| `DarkSurface` | `#121722` | `surface`, `surfaceContainerLow`, `surfaceContainer`, `surfaceTint` (keine Cyan-Tönung bei tonalElevation, `ThemeTokenTest`) |
| `DarkSurface2` | `#1D2433` | `surfaceVariant`, `secondaryContainer`, `surfaceContainerHigh(est)`, `surfaceBright`, `inverseSurface` |
| `Accent` (Projektor-Cyan) | `#56C7D8` | `primary`, `inversePrimary`, `primaryFixedDim`, `tertiaryFixedDim` |
| `AccentBright` | `#9BE8F2` | `secondary`, `tertiary`, `onPrimaryContainer`, `onTertiaryContainer`, `primaryFixed`, `tertiaryFixed` |
| `AccentContainer` | `#263E4D` (Akzent 16 % auf `DarkSurface2`) | `primaryContainer`, `tertiaryContainer` |
| `AccentTint` | `#56C7D8` @ 16 % | Plaketten auf Karten (`Tag`) |
| `Hairline` | `#56C7D8` @ 20 % | Trennlinien, Rahmen |
| `HairlineOpaque` | `#203A46` (`Hairline` auf `DarkSurface`) | `outlineVariant` |
| `TextPrimary` | `#E8EEF4` | `onBackground`, `onSurface`, `onSecondaryContainer`, `inverseOnSurface` |
| `TextSecondary` | `#8A97A8` | `onSurfaceVariant` |
| `TextTertiary` | `#3F4856` | Fußnoten, deaktiviert (nicht mehr `outline`) |
| `Outline` | `#667388` | `outline` (Feldrahmen, Umrandungs-Buttons, Switch) |
| `Error` / `ErrorContainer` / `OnErrorContainer` | `#F2A19B` / `#4A1C1C` / `#FFDAD6` | `error`, `errorContainer`, `onErrorContainer` |
| Scrim | Schwarz | `scrim` |
| `BgTop` → `BgMid` → `BgBottom` | Verlauf `#111624` → `#0A0D14` → `#06080C` | `cinemaBackground()` |
| `PlayerColors` | `screen` Schwarz (E4 offen), `onScrim` Weiß, `onScrimDim/Muted/Soft/Hint` (Weiß 40/55/60/70 %), `controlFill` (Weiß 12 %), `controlFillStrong` (25 %), `skipFlash` (16 %), `controlPressed` `#2B3548`, `scrimStrong/Top/Soft` (Schwarz 90/85/55 %), `pill` (60 %), `hudSurface` `#CC222222`, `unlockFill` `#222222` | Player, schwebendes Fenster, Untertitel-Vorschau |
| `SubtitleColors.edge` | Schwarz | Kontur und Schatten des Untertitels |
| Display-Schrift | Bebas Neue | Titel |
| Body-Schrift | Barlow (Regular bis Bold) | Fließtext |
| Mono-Schrift | Space Mono | Zeiten, Offsets, Daten, Labels |

Schriftrollen (`CinemaTypography`; Material-Komponenten lesen sie direkt):

| Rolle | Stil | Einsatz |
| --- | --- | --- |
| `displayLarge` | Bebas 96 | Countdown |
| `headlineLarge` / `headlineMedium` | Bebas 30 / 28, Laufweite 2 | Titel der TopAppBar |
| `headlineSmall` | Bebas 24 (Zeilenhöhe 32) | Dialogtitel |
| `titleLarge` | Bebas 22, Laufweite 1 | Abschnittstitel |
| `titleMedium` / `titleSmall` | Barlow SemiBold 17 / Medium 15 | Kartentitel, Beschriftungen |
| `bodyLarge` / `bodyMedium` / `bodySmall` | Barlow 16 / 14 / 12 | Fließtext, Dialogtext |
| `labelLarge` | Barlow Medium 14 | Buttons, Chips, Menüs |
| `labelMedium` / `labelSmall` | Space Mono 11 / 10 | Jahr, Zähler, Fortschritt |

Ohne passende Material-Rolle: `CinemaType` (`panelTitle` / `panelTitleWide`: Bebas 24 für Player-Panels und den Such-Hinweis; `emptyTitle`: Bebas 28 für „Keine Treffer“; `cardTitle`, `bodyXLarge`, `bodyCompact`, `caption`, `captionSmall`, `monoAction`, `monoBadge`, `monoOverline`, `monoClock`, `monoBody`, `monoCaps`, `monoStrong`, `monoValue`).

Formen (`CinemaShapes`): `extraSmall` 6 dp (Plaketten, Menüs, Textfelder), `small` 12 dp (Buttons, Chips, Player-Knöpfe), `medium` 16 dp (Karten, Abschnitte, FAB, Poster), `large`/`extraLarge` 20 dp (Panels, Dialoge, Pillen), Kreise `CircleShape`. Teilrundungen: `shapes.medium.start()`, `shapes.large.top()`. Material-Buttons bekommen `shape = MaterialTheme.shapes.small` (ihr Standard ist die Pillenform).

Regeln dazu:

- Eine Akzentfarbe (Cyan). Sie markiert die Hauptaktion eines Screens und Werte, die vom Standard abweichen (Offset ungleich 0, Tempo ungleich 1×).
- Farb-, Schrift- und Radius-Literale (`Color(0x…)`, `Color.White/Black`, `sp`, `RoundedCornerShape(x.dp)`) stehen nur in `ui/Theme.kt` und `ui/theme/`. Screens nehmen `MaterialTheme.colorScheme/typography/shapes`, `AppTheme`, `CinemaType`, `PlayerColors`. Neue Werte erst als Token anlegen. Ausnahmen bis Phase 4: Schriftgrößen von Unicode-/Emoji-Platzhaltern (werden Vektor-Icons) und die Untertitelgröße (Nutzerwert).
- `cs_bg` in `res/values/colors.xml` ist der Fensterhintergrund vor Compose und muss `AppTheme.DarkBg` entsprechen (`ThemeTokenTest`).
- Der Untertiteltext richtet sich nach den Darstellungs-Einstellungen des Nutzers (`AppSettings`, `SubtitleText.kt`).

## Screenshots

`./gradlew :app:testDebugUnitTest --tests "*ScreenshotTest*" -Pscreenshots.dir="$PWD/ab-test/screenshots/b"` rendert alle Zustände (Home, Suche, Einstellungen, Player; hoch und quer) auf der JVM (Robolectric + Roborazzi), ohne Emulator, ohne Netzwerk und ohne API-Keys (die Suche wird als zustandsloser `SearchScreen` mit festem Zustand gerendert). Vorher-Stand: `ab-test/screenshots/a/`. Die Tests finden Elemente über Texte; alle Selektoren stehen in `object Sel` (`ScreenshotHarness.kt`) und müssen bei Textänderungen mitgezogen werden. Nach UI-Änderungen die Bilder ansehen. Details: `ab-test/README.md`.
