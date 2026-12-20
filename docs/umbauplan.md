# Umbauplan CinemaSub: Design-Umbau und neue Funktionen

Stand: 2026-12-19. Dieser Plan ist die Arbeitsgrundlage für eine neue Sitzung im Projekt `~/AndroidStudioProjects/CinemaSub`. Er ist nur gelesen und geplant, es wurde noch nichts am Code geändert.

## 0. Hintergrund (bitte zuerst lesen)

- **Dieses Projekt ist das echte CinemaSub** (Room-Version 4, TMDB-Poster, SubDL-Suche, Serien-Gruppierung, Einstellungen, Backup, NextPlayer-Player). Es liegt unter `~/AndroidStudioProjects/CinemaSub`, GitHub: `Herminator11/CinemaSub`, Branch `main`.
- **Ein kleines Schwesterprojekt** liegt unter `~/vscode/Subtitle App` (Room-Version 1, nur Dateiliste und Player). Dort wurde versehentlich ein erster Design-Umbau gemacht und auf `main` gemergt. Es bleibt als Archiv. Daraus wird nur Werkzeug übernommen, kein Design (siehe Abschnitt 6).
- **Vorfall:** Beide Projekte haben dieselbe `applicationId` `com.cinemasub.app`. Beim Test des kleinen Projekts wurde die echte App auf dem Handy überschrieben und ihre Daten per `pm clear` gelöscht. Die Bibliothek wurde nicht aus dem Cloud-Backup wiederhergestellt, es gibt keine Sicherungsdatei. Das echte CinemaSub ist inzwischen wieder installiert, die Bibliothek ist leer. Daraus folgt Leitplanke 1.
- **Die Designsprache existiert bereits** und bleibt: „Cinema Noir / Projektor-Cyan" (siehe `ui/Theme.kt`), Schwesterlinie zur App MyWatchlist (`~/AndroidStudioProjects/MyWatchlist`, deren `CLAUDE.md` ist ein gutes Vorbild für Regeln und Datensicherheit).

## 1. Befund im echten Projekt

- **Theme:** `CinemaTheme` setzt nur ein `darkColorScheme`. Es gibt keine eigene `Typography` und keine `Shapes`. Tokens: Hintergrund `#090C12`, Fläche `#121722`, Fläche 2 `#1D2433`, Akzent `#56C7D8`, Akzent hell `#9BE8F2`, Hairline, Text `#E8EEF4` / `#8A97A8` / `#3F4856`; Schriften Bebas Neue (Display), Barlow (Body), Space Mono (Mono).
- **Literale in den Screens:** 36 `sp`-Werte in `HomeScreen`, 21 in `PlayerScreen`, 11 in `FindSubtitlesScreen`, 6 in `SettingsScreen`; 31 `Color.White/Black` in `PlayerScreen`.
- **Eigenbau im Player:** `CinemaButton`, `RepeatButton`, `RoundIconButton`, `LabeledChip`, `SpeedPanel`, `SettingsPanel`; 9 × `clickable` und 9 × `pointerInput` (Gesten sind teils berechtigt, siehe Leitplanke 5). 5 Unicode-Symbole statt Vektor-Icons (HomeScreen 1, PlayerScreen 4).
- **Architektur:** `MainActivity` navigiert mit drei `rememberSaveable`-Booleans über vier Ziele (Home, Suche, Einstellungen, Player). Koin ist eingebunden, die ViewModels laufen aber über handgeschriebene Factories (`(application as CinemaSubApp).repository`). `Pip` ist ein globales Objekt mit veränderlichem Zustand. `HomeScreen` hat 598 Zeilen, `PlayerScreen` 711. `SubtitleRepository` ist eine konkrete Klasse (Context, DAO, `SettingsRepository`).
- **Darstellungs-Einstellungen gibt es schon** in den Einstellungen: Schriftart, Farbe (Weiß, Gelb, Cyan, Gedimmt), Stärke, Kante (Schatten, Kontur, Keiner), Position (Oben, Mitte, Unten) und Schriftgröße, mit Vorschau. Sie sind global gespeichert (`AppSettings`) und stehen im Backup. Im Player gibt es nur A−/A+. Es fehlen ein Hintergrund hinter dem Text und „Darstellung zurücksetzen".
- **Tests:** JVM-Unit-Tests für die Logik (Parser, Backup, Gruppierung, TMDB, SubDL, Resume). Es gibt keine UI-/Screenshot-Tests und kein `CLAUDE.md`. `TESTLISTE.md` ist die manuelle Geräte-Testliste.

## 2. Leitplanken (gelten für die Hauptsitzung und alle Subagents)

1. **Datensicherheit zuerst.**
   - Vor jedem Gerätetest gibt es ein Backup (Einstellungen → Sichern, ZIP).
   - Auf dem Gerät gilt: kein `adb uninstall`, kein `pm clear`, kein Installieren über die echte App, kein `run-as` mit Schreibzugriff.
   - Dafür bekommt der Debug-Build `applicationIdSuffix ".dev"`, damit Testbuilds neben der echten App laufen. Das ist eine Build-Änderung und braucht ein ausdrückliches Ja.
   - Room: keine destruktive Migration; jede Schemaänderung braucht eine echte `Migration` und einen Test.
2. **Nur die Hauptsitzung berührt das Handy.** Subagents haben keinen Gerätezugriff (kein `adb`), pushen nicht und mergen nicht nach `main`.
3. **Designsprache bleibt.** Farben, Schriften und Formen kommen nur aus `AppTheme`/`MaterialTheme`. Keine neuen `Color(0xFF…)`-, `fontSize`- oder Radius-Literale in Screens.
4. **Material 3 statt Eigenbau.** Buttons, Chips, Sheets, Dialoge, Menüs, Slider und Switches sind Material-Komponenten.
5. **Berechtigte Ausnahmen** sind Verhalten, das M3 nicht hat: Doppeltippen zum Springen, Halten für 2×, Wischen für Spulen und Helligkeit, Wiederholen bei gedrücktem Button, Entsperren durch Halten. Diese setzen auf `Surface`/Material auf, damit Ripple, Fokus, Mindestgröße und Semantik erhalten bleiben.
6. **Kino-Regeln.** Nur dunkel, keine hellen Flächen, keine Dauer-Animationen, nichts, was Sitznachbarn stört. Pro Screen höchstens ein großer Eye-Catcher (im Player der Untertiteltext). Bewegung nur als Antwort auf eine Eingabe.
7. **Programmierprinzipien.**
   - Zustandslose Screens: State und Callbacks rein, keine ViewModels in tiefen Composables.
   - Eine Quelle pro Token.
   - Eine Aufgabe pro Datei, keine neuen Dateien über etwa 300 Zeilen.
   - Kein doppelter Code: eine Komponente, mehrere Einsatzorte.
   - Barrierefreiheit: mindestens 48 dp Trefferfläche, `contentDescription` bei Icons, TalkBack-Alternativen für Gesten.
   - Die vorhandenen Unit-Tests bleiben grün.
8. **Abhängigkeiten.** Nur über `gradle/libs.versions.toml` bzw. das Compose-BOM, nie geratene Versionen. Vor dem Hinzufügen die offizielle Doku prüfen. Jede neue Abhängigkeit steht im Abschlussbericht.
9. **Git.** Neuer Branch `design-overhaul/<Datum>`, kleine thematische Commits. Nichts mergen und nichts pushen ohne ausdrückliches Wort des Nutzers.

## 3. Arbeitsweise mit Subagents

Die Hauptsitzung ist die Orchestratorin. Sie schreibt die Aufträge, führt Teilergebnisse zusammen und prüft sie. Es sind Subagents (Agent-Tool), keine eigenen Sitzungen.

- **Brief je Auftrag:** Ziel, erlaubte Dateien, Fertig-Kriterium, Prüfbefehle (`./gradlew compileDebugKotlin`, `./gradlew testDebugUnitTest`, später der Screenshot-Test) und die Verbote aus Leitplanke 2.
- **Isolation:** Jeder schreibende Subagent arbeitet in einem eigenen Git-Worktree auf einem Teilbranch. Zwei Schreiber berühren nie dieselben Dateien.
- **Bericht:** geänderte Dateien, Commits, was geprüft wurde, was offen ist. Ein Bericht ist kein Beweis: Nach jedem Auftrag liest die Hauptsitzung den Diff und führt Build, Tests und Screenshots selbst aus, bevor sie den Teilbranch in den Overhaul-Branch zusammenführt und den nächsten Auftrag startet.
- **Zusammenführen** der Teilbranches in den lokalen Overhaul-Branch gehört zum Plan. Der Merge nach `main` geschieht nur auf Zuruf.
- **Vier-Augen-Prinzip:** Wer schreibt, prüft nicht. Nach jeder Schreibphase prüft ein eigener, nur lesender Prüf-Agent den Diff gegen dieses Dokument und `CLAUDE.md`.
- **Modellwahl:** Lesende Aufgaben (Review, Test-Gerüst, A/B-Seite) auf einem günstigeren Modell, Player-Umbau, Architektur und Datenänderungen auf dem stärksten.

## 4. Phasen

| Phase | Inhalt | Ausführung | Parallel? |
| --- | --- | --- | --- |
| **0 Absicherung** | Backup in der App, Branch anlegen, `CLAUDE.md` für dieses Projekt (Leitplanken, Tokens „Cinema Noir", Komponenten-Regeln), diesen Plan committen, `.dev`-Build (nach separatem Ja), Basislauf Build/Tests/Lint notieren | Hauptsitzung | nein |
| **1 Review** (nur lesen) | `docs/design-review.md` mit Fehlern, Eigenbau, Theme-Abweichungen, Accessibility, Animation, Zuständen und priorisierter Liste mit Aufwand | 3 lesende Subagents: (a) Home + Suche, (b) Player, (c) Einstellungen + Theme. Die Hauptsitzung setzt die Teile zusammen | ja, alle drei |
| **2 Screenshot-Tests** | Roborazzi-Gerüst übernehmen (siehe Abschnitt 6), Fakes für Poster (Coil). Zustände: Home (leer, Liste, Serie aufgeklappt, Menü), Suche, Player (Steuerung, Lesen, Sync, Gesperrt, Fehler), Einstellungen, jeweils hoch und quer. Bilder als Vorher-Stand (A) | 1 Subagent + Prüf-Agent | nein, vor Phase 3 fertig |
| **3 Theme-Fundament** | `Typography` (Display/Body/Mono-Rollen) und `Shapes` aus den bestehenden Werten, Scrim-Farben als Token, gemeinsame Bausteine in `ui/components/`. Das Aussehen bleibt gleich (Screenshots A = B) | 1 Subagent (er allein ändert `Theme.kt`) + Prüf-Agent | nein |
| **4 Komponenten** | Literale durch Tokens ersetzen; Eigenbau durch Material ersetzen (`IconButton`, `FilledIconButton`, `FilterChip`, `Button`, Panels als `ModalBottomSheet`); Vektor-Icons statt Unicode; Dateien aufteilen in `ui/home`, `ui/player`, `ui/components`; Zustände (leer, Fehler, Laden) und Accessibility nachbessern | 4 schreibende Subagents mit getrennten Dateien: Home, Player, Einstellungen, Suche. Braucht einer einen neuen gemeinsamen Baustein, meldet er das, statt `ui/components/` zu ändern. Danach 1 Prüf-Agent | ja, alle vier |
| **5 Architektur** (eigene Freigabe) | `navigation-compose` mit typsicheren Routen statt Booleans, Koin-ViewModels statt Factories, `Pip` kapseln | je 1 Subagent nacheinander: 5a Navigation, 5b Koin, 5c Pip, je mit Prüf-Agent | nein, alle berühren `MainActivity` |
| **6 Funktionen** | siehe Abschnitt 5 | 2 Subagents nacheinander + Prüf-Agent | nein |
| **7 Abnahme** | Screenshots B, A/B-Vergleichsseite, Test auf dem Handy mit dem `.dev`-Build (nach Backup), Abschlussbericht | A/B-Seite: 1 Subagent. Gerätetest und Bericht: Hauptsitzung | A/B-Seite parallel zum Gerätetest |

**Freigabe-Stellen:** `.dev`-Suffix (Phase 0), Start von Phase 5, Start von Phase 6, Gerätetest, jeder Merge nach `main`.

Phase 5 hat das höchste Risiko, weil Bild-in-Bild und Player an der Activity hängen. Der Umbau funktioniert auch ohne sie.

## 5. Neue Funktionen (Phase 6)

| Nr. | Funktion | Aufwand | Datenänderung |
| --- | --- | --- | --- |
| 1 | **Darstellung im Player:** neuer Tab im Sheet mit Live-Vorschau (Größe, Farbe, Kante, Position). Die Auswahl ist eine gemeinsame Komponente `AppearancePicker` in `ui/components/`, die der Einstellungs-Screen und das Player-Sheet verwenden | mittel | keine |
| 2 | ~~**Hintergrund hinter dem Text** (Aus / 35 / 55 / 85 %)~~ **Gestrichen (Entscheidung Phase 6, 20.12.):** Auf dem schwarzen Player ist eine schwarze Fläche unsichtbar, eine hellere stört im Kino. | – | keine |
| 3 | **„Darstellung zurücksetzen"** im Player-Sheet und in den Einstellungen | klein | keine |
| 4 | **Hinweistext im Sync-Panel:** „+ wenn die Untertitel zu früh kommen, − wenn sie hinterherhinken" | klein | keine |

**Aufteilung (nacheinander):**
1. **Agent X (Daten und Darstellung):** Funktion 2.
   - Neues Feld in `AppSettings` samt Speicherung, `toJson`/Import und `SettingsViewModel`.
   - Backup-Kompatibilität: Sicherungen ohne das Feld müssen importierbar bleiben, dafür gibt es einen Unit-Test.
   - Darstellung in `SubtitleText` und die Hintergrund-Auswahl im Einstellungs-Screen.
   - `resetAppearance()` im Settings-Repository.
2. **Agent Y (Player-Sheet):** Funktionen 1, 3 und 4.
   - `AppearancePicker`, Tab im Sheet, Reset-Knopf, Hinweistext.
   - Ersetzt den Darstellungsblock im Einstellungs-Screen durch denselben `AppearancePicker`.
3. **Prüf-Agent:** Datenkompatibilität, Screenshots, Accessibility.

Nicht im Umfang, auf Zuruf möglich: TalkBack-Aktionen für die Gesten (±Sprung, Tempo-Boost). Bewusst weggelassen: weitere Schriftarten (z. B. „Casual") und bunte Textfarben, weil sie im Kino wenig bringen und gegen „eine Akzentfarbe" arbeiten.

## 6. Was aus dem kleinen Projekt übernommen wird (nur Werkzeug, kein Design)

Quelle: `~/vscode/Subtitle App` (Branch `main`).
- `app/src/test/java/com/cinemasub/app/ScreenshotTest.kt`: Gerüst für Robolectric + Roborazzi (parametrisiert hoch/quer, Zielordner über `-Pscreenshots.dir`).
- `app/build.gradle.kts`: Test-Abschnitt (`testOptions.unitTests` mit `isIncludeAndroidResources`, JVM-Argument `--add-exports=java.base/jdk.internal.access=ALL-UNNAMED`, Properties `roborazzi.test.record` und `screenshots.dir`) und Testabhängigkeiten (Robolectric 4.17, Roborazzi 1.78.0 und `roborazzi-compose`, `ui-test-junit4`, `ui-test-manifest`). Versionen vor der Übernahme gegen die Doku prüfen.
- `ab-test/index.html`: A/B-Seite (Nebeneinander, Schieberegler, Umschalten, Bewertung mit Export). Die Token-Tabelle muss auf „Cinema Noir" angepasst werden.
- `docs/design-review.md`: als Gliederungsvorlage.
- **Nicht übernehmen:** die „Leinwand"-Tokens, `Theme.kt`, `Icons.kt` (andere Icon-Linie; hier gibt es die Compose-Icons-Abhängigkeit schon), die dortigen Screens und `CLAUDE.md`-Werte.

## 7. Risiken

- Screenshot-Tests brauchen Fakes für TMDB-Poster (Coil), sonst bleiben die Karten leer. `SubtitleRepository` ist eine konkrete Klasse (In-Memory-Room geht, Netzwerk muss ersetzt werden).
- Der Player nutzt das NextPlayer-Overlay (GPL). Ein Sheet im Vollbildmodus muss dort gesondert geprüft werden.
- Das neue Feld in `AppSettings` ist die einzige Datenänderung und braucht den Kompatibilitätstest, bevor sie auf ein Gerät kommt.
- Gradle-Builds sind langsam (der erste dauerte über 5 Minuten). Mehrere Worktrees brauchen Zeit und Platz.
- Robolectric läuft hier nur mit dem JVM-Argument aus Abschnitt 6 (Android 36 auf JDK 23).

## 8. Ergebnis am Ende

Neuer Branch mit kleinen Commits, `CLAUDE.md`, `docs/design-review.md`, Screenshot-Tests, A/B-Seite und Abschlussbericht mit Abhängigkeiten, Fehlern, Nicht-Geprüftem und der Anleitung zum Übernehmen oder Verwerfen. Nichts wird ohne ausdrückliches Wort gemergt oder gepusht.

## 9. Startanweisung für die neue Sitzung

> Arbeite in `~/AndroidStudioProjects/CinemaSub` nach `docs/umbauplan.md`. Starte mit Phase 0. Das `.dev`-Suffix im Build erst nach meinem Ja. Phase 5 und Phase 6 warten auf meine Freigabe. Subagents arbeiten wie in Abschnitt 3 beschrieben. Nichts mergen oder pushen ohne mein Wort.
