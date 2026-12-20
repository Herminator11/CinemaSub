# Design-Review CinemaSub

Stand: 2026-12-19, Branch `design-overhaul/2026-12-19` (Code-Stand `main` @ `3050394`). Phase 1 des Umbauplans (`docs/umbauplan.md`).

**Methode:** Reines Code-Review gegen `CLAUDE.md` und den Umbauplan, aufgeteilt auf drei lesende Prüfer (A Home + Suche, B Player, C Einstellungen + Theme). Die Hauptsitzung hat die Teile zusammengeführt und die wichtigsten Befunde im Code nachgeprüft (markiert mit *geprüft*). Es gibt noch keine Screenshots (kommen in Phase 2) und keinen Gerätetest; Befunde, die nur aus dem Code abgeleitet sind, heißen „Vermutung". Kontrastwerte sind nach der WCAG-Formel gerechnet. Zeilenangaben beziehen sich auf `app/src/main/java/com/cinemasub/app/`.

## 0. Das Wichtigste in Kürze

1. **Theme-Lücken lassen das Material-Baseline durchschlagen.** Im `darkColorScheme` fehlen u. a. `inverseSurface/inverseOnSurface/inversePrimary`, `surfaceContainer*`, `error*`, `outlineVariant`, `tertiary`. Folge heute: **Snackbars erscheinen hell mit violetter Aktion** – eine helle Fläche im Kinosaal (C, S-F1, *geprüft*: `SnackbarHost(snackbar)` ohne Farben in `HomeScreen.kt:141`, `FindSubtitlesScreen.kt:56`). `ModalBottomSheet`, `Card`- und Dialog-Defaults wären violettstichig. **Phase 3 muss vor jedem Sheet-Umbau stehen.**
2. **Es gibt weder `Typography` noch `Shapes`.** 86 `sp`-Literale, 26 × `RoundedCornerShape`, ≈ 66 direkte `AppTheme.Display/Body/Mono` in den Screens (Inventur in C2).
3. **Accessibility-Blocker:**
   - Alle Datei-Aktionen der Bibliothek sind nur per Langdruck erreichbar (A, H-A1).
   - Im Player kann ein TalkBack-Nutzer nach dem Sperren nicht mehr entsperren (B, P-A4).
   - Die Eigenbau-Knöpfe im Player haben keine Rolle und sind teils unter 48 dp (B, P-A1/A2).
   - `TextTertiary` (`#3F4856`) fällt als Text- und Bauteilfarbe durch (≈ 1,7–2,1 : 1).
4. **Player-Layout:**
   - Der Untertitel springt beim Ein- und Ausblenden der Steuerung (feste Spacer 64/250 dp, *geprüft* `PlayerScreen.kt:201,236`).
   - Im Querformat bleibt für den Untertitel kaum Platz.
   - Der Play-Knopf ist ein **weißer 68-dp-Kreis** (*geprüft* `PlayerScreen.kt:431`) und damit die hellste Fläche der App.
5. **Die Statusleisten-Symbole** können bei hellem System-Theme dunkel auf Nachtblau stehen (`enableEdgeToEdge()` ohne Parameter, `MainActivity.kt:71`). Vermutung, am Gerät prüfen.
6. **Struktur:**
   - `HomeScreen.kt` (598 Z.) und `PlayerScreen.kt` (711 Z.) bekommen das ViewModel bis in tiefe Composables durchgereicht.
   - Es gibt viel doppelten Code: Kartenhülle, Poster, Plakette, zwei Repeat-Knöpfe, zwei Tempo-Auswahlen.
   - Alle Texte sind hart kodiert; `strings.xml` hat nur `app_name`.
7. **Flaggen-Emoji als Sprachanzeige** an rund 10 Stellen, dazu 12 weitere Unicode-Zeichen als Icon-Ersatz (A3, B3, C3).

### Korrekturen am Umbauplan

- **NextPlayer-Risiko (Plan §7):** Der Kino-Player nutzt `feature/player` **nicht**. NextPlayer wird nur als Videoplayer aus der Bibliothek gestartet (`HomeScreen.kt:49`, `AppModule.kt:7`). Für ein Sheet im Player bleibt nur das eigene Immersive-Fenster als Prüfpunkt (B, P-S6).
- **Zählungen:** Mit `letterSpacing` sind es 42 / 23 / 13 / 8 `sp`-Literale in Home / Player / Suche / Einstellungen statt 36 / 21 / 11 / 6. Unicode-Icons: Player 5, Home 6 (plus Flaggen), Suche 2.
- **Hinweistext Sync (Plan §5, Funktion 4) widerspricht dem Code.** Im Code bedeutet ein positiver Offset „Untertitel erscheinen früher" (*geprüft* `PlayerScreen.kt:532`, so seit Commit `3050394` korrigiert). Der Plantext „+ wenn die Untertitel zu früh kommen" wäre damit falsch herum. **Muss vor Phase 6 entschieden werden.**
- **Shapes:** Phase 3 soll das Aussehen erhalten. Dazu passt die Zuordnung aus den heute verwendeten Radien (6 / 12 / 16 / 20 dp, siehe C2), nicht die 4 / 8 / 16 dp des Schwesterprojekts.

## Offene Entscheidungen für den Nutzer

| # | Frage | Vorschlag | Bis |
| --- | --- | --- | --- |
| E1 | Sync-Hinweis: Was bedeutet „+"? | Code-Semantik behalten („+ = Untertitel früher"); Hinweis: „− wenn die Untertitel zu früh kommen, + wenn sie hinterherhinken" | Phase 6 |
| E2 | „Darstellung zurücksetzen" im Player: auch die Titelgröße? | Im Player ja (auf `defaultFontSize`), in den Einstellungen nein | Phase 6 |
| E3 | Wiederherstellen einer Sicherung ohne `settings`-Block überschreibt heute alle Einstellungen mit Standardwerten (S-F3, *geprüft* `Repository.kt:160`, `AppSettings.kt:70-72`) | Nur übernehmen, wenn der Block da ist; fehlende Schlüssel behalten den aktuellen Wert | Phase 6 (Agent X) |
| E4 | Player-Hintergrund: reines Schwarz (`#000000`, OLED) oder `DarkBg` `#090C12`? | Schwarz behalten, aber als Token `PlayerColors.screen` | Phase 3 |
| E5 | Gesten-Alternativen für TalkBack (Plan: „auf Zuruf") | In Phase 4 mitnehmen: Ohne sie ist der Player mit TalkBack nur halb bedienbar (P-M8, P-A5) | Phase 4 |

## A. Home + Suche

Geprüft: `ui/HomeScreen.kt` (598 Z.), `ui/HomeViewModel.kt`, `ui/FindSubtitlesScreen.kt` (232 Z.), `ui/FindSubtitlesViewModel.kt`. „Vermutung" heißt: aus dem Code abgeleitet, nicht im Bild gesehen.

### A0. Fehler

| # | Befund | Stelle | Empfehlung |
| --- | --- | --- | --- |
| H-F1 | **Leer-Zustand blitzt beim Start auf.** `files` startet mit `emptyList()` ohne Lade-Flag; bis zur ersten Room-Antwort steht „Noch keine Untertitel" da. *(geprüft)* | `HomeViewModel.kt:23-24`, `HomeScreen.kt:163-171` | Lade-Zustand (`null` bzw. `UiState.Loading`), dann nichts oder Skelett zeigen |
| H-F2 | **Letzte Karte liegt unter den FABs.** Zwei gestapelte `ExtendedFloatingActionButton` (2 × 56 dp + 12 dp + Rand) gegen nur 96 dp `contentPadding` unten. *(geprüft)* | `HomeScreen.kt:143-160` gegen `:175` | Ein Haupt-FAB, oder Padding unten ≈ 148 dp |
| H-F3 | **Gleicher Fehler zweimal hintereinander wird nicht erneut gezeigt.** Snackbar hängt an `LaunchedEffect(state.error)`; `download()` setzt erst `null`, dann denselben Text – der `StateFlow` kann das zusammenfassen. Vermutung. | `FindSubtitlesScreen.kt:48-50`, `FindSubtitlesViewModel.kt:111,127` | Fehler als Einmal-Ereignis mit ID |
| H-F4 | **Rohe Exception-Texte** (`e.message`, oft englisch/technisch) in Snackbars | `HomeViewModel.kt:68`, `FindSubtitlesViewModel.kt:101,127` | Fehlerarten abbilden, Texte aus `strings.xml` |
| H-F5 | **Entwicklertext in der Release-App:** „…API-Keys … in der local.properties" *(geprüft)* | `FindSubtitlesScreen.kt:72` | Nutzertext; Hinweis auf `local.properties` nur im Debug-Build |
| H-F6 | **Import ohne Rückmeldung.** `vm.import(it) { }` verwirft das Ergebnis; Duplikate liefern still den alten Eintrag (`Repository.kt:196`); kein Lade-Indikator | `HomeScreen.kt:78-80`, `HomeViewModel.kt:63-71` | `importing`-State, Snackbar „Hinzugefügt" / „Schon in der Liste" |
| H-F7 | **Poster-Suche ohne Fortschritt;** `backfillPosters()` läuft beim Start still über alle Dateien. Ob eine Exception im Init-`launch` abgefangen wird: nicht geprüft. | `HomeViewModel.kt:53,73-81`, `Repository.kt:283-286` | dünner `LinearProgressIndicator`, `runCatching` im Init |
| H-F8 | **Suche schließt nicht per Zurück-Taste** (kein `BackHandler` für `searching`) | `HomeScreen.kt:61,97-121` | `BackHandler(enabled = searching)` |
| H-F9 | **Feste Höhen 110 / 64 dp** bei Texten in `sp`: bei großer Systemschrift wird abgeschnitten | `HomeScreen.kt:296,394,502,572`, `FindSubtitlesScreen.kt:168` | `heightIn(min = …)` |
| H-F10 | Weiterlesen-Folge einer Serie steht zusätzlich im aufgeklappten Block (laut Kommentar gewollt). Eher Verwirrung als Fehler. | `HomeScreen.kt:213-221` | Folge in der Gruppe markieren |
| H-F11 | `SeriesGrouping.group(files)` und `maxByOrNull` laufen bei jeder Recomposition im `LazyColumn`-Inhalt | `HomeScreen.kt:199-222` | ins ViewModel oder `remember(files, expanded)` |

### A1. Eigenbau statt Material 3

| # | Befund | Stelle | Ersatz |
| --- | --- | --- | --- |
| H-E1 | Karten (`FileCard`, `ResumeCard`, `GroupCard`, `EpisodeCard`) als `Card` + `combinedClickable`: keine Rolle, kein `onLongClickLabel` | `HomeScreen.kt:296,394,502,572` | `Card(onClick = …)`; Langdruck bleibt Ausnahme, braucht sichtbaren Zugang (H-A1) |
| H-E2 | Suchfeld in der TopAppBar ist `BasicTextField` + Platzhalter in `Box`: keine Semantik, kein Löschen-Knopf | `HomeScreen.kt:98-111` | `TextField` mit `placeholder`, `leadingIcon`, `trailingIcon` bzw. M3 `SearchBar` |
| H-E3 | Titel- und Untertitel-Zeilen der Suche: `Card` + `clickable` | `FindSubtitlesScreen.kt:168,210` | `Card(onClick, enabled)` bzw. `ListItem` mit Trailing-`IconButton` |
| H-E4 | Plakette/Tag dreifach kopiert (`Surface` + `Text`) | `FindSubtitlesScreen.kt:192-201`, `HomeScreen.kt:338-345,527-532` | eine Komponente `Tag` in `ui/components/` |
| H-E5 | Sortiermenü mit Häkchen als Text „✓  " | `HomeScreen.kt:123-133` | `DropdownMenuItem(leadingIcon = Check)` |
| H-E6 | `Button` mit überflüssigen Handfarben, ohne Token-Shape | `FindSubtitlesScreen.kt:112-115` | Farben aus `colorScheme`, `shape = MaterialTheme.shapes.small` |
| H-E7 | Zwei gestapelte `ExtendedFloatingActionButton` – kein Material-Muster, nimmt der Hauptaktion die Eindeutigkeit | `HomeScreen.kt:143-160` | ein FAB „Untertitel finden", „Datei hinzufügen" in TopAppBar oder FAB-Menü |

### A2. Theme-Abweichungen

Keine `Color(0x…)`-, `Color.White/Black`-Literale (nur `Color.Transparent`, unbedenklich). Abweichungen liegen bei Schrift und Form:

- **sp-Literale:** Home ≈ 42, Suche ≈ 13; rund 14 verschiedene Größen (9, 10, 11, 12, 13, 14, 15, 16, 17, 18, 20, 22, 24, 26, 28, 30 sp) plus `letterSpacing` 1/2 sp. `AppTheme.Display/Body/Mono` und `FontWeight` werden überall direkt gesetzt, `MaterialTheme.typography` kaum. Daraus lassen sich ≈ 8 Typografie-Rollen bilden.
- **Radien:** 17 × `RoundedCornerShape`, 0 × `MaterialTheme.shapes`. Werte: 16 dp (Karten, FAB, Poster), 14 dp (nur `FindSubtitlesScreen.kt:207`), 12 dp (Episode, `HomeScreen.kt:569`), 6 dp (Plaketten), 23 dp (Kreis, Play-Knopf `HomeScreen.kt:420`).
- `AppTheme.*`-Farben direkt statt `MaterialTheme.colorScheme` (≈ 70 Stellen). Quelle einheitlich, aber am Material-System vorbei.
- `AppTheme.Accent.copy(alpha = 0.16f)` doppelt (`HomeScreen.kt:527`, `FindSubtitlesScreen.kt:194`) – fehlendes Token.
- Eigener `TextStyle(...)` im Suchfeld (`HomeScreen.kt:100`).

### A3. Unicode/Emoji als Icon-Ersatz

| # | Zeichen | Stelle | Ersatz |
| --- | --- | --- | --- |
| H-U1 | „▶" Play in der Weiterlesen-Kachel | `HomeScreen.kt:422` | `Icons.Rounded.PlayArrow` |
| H-U2 | „▾" / „▸" Serie auf/zu | `HomeScreen.kt:546` | `ExpandMore` mit Rotation, Beschriftung „Aufklappen/Zuklappen" |
| H-U3 | „↓" Download | `FindSubtitlesScreen.kt:229` | `Icons.Rounded.Download` als `IconButton` |
| H-U4 | „✓" Sortiermenü | `HomeScreen.kt:128` | `Icons.Rounded.Check` |
| H-U5 | „+" im FAB-Text | `HomeScreen.kt:158` | Icon `Add` |
| H-U6 | „🎞" Serien-Platzhalter | `HomeScreen.kt:512` | `Icons.Rounded.Tv` |
| H-U7 | „🎬" Titel-Platzhalter | `FindSubtitlesScreen.kt:177` | `Icons.Rounded.Movie` |
| H-U8 | **Flaggen-Emoji als Sprache** an 7 Stellen (`HomeScreen.kt:311,347,453,473,589`, `FindSubtitlesScreen.kt:123,219`); `Languages.flag()` (`Repository.kt:338`) liefert für unbekannte Codes „🎬" | siehe links | Sprachkürzel-Plakette („EN", „DE") in Space Mono |

### A4. Accessibility

| # | Befund | Stelle | Empfehlung |
| --- | --- | --- | --- |
| H-A1 | **Alle Datei-Aktionen nur per Langdruck** (Mit Video abspielen, Poster neu suchen, Titel suchen, Sprache, Zurücksetzen, Entfernen; Serienmenü ebenso). Kein `onLongClickLabel`, keine Custom Actions: mit TalkBack nicht auffindbar. | `HomeScreen.kt:296,394,502,572` | `MoreVert`-`IconButton` je Karte + `onLongClickLabel` |
| H-A2 | **`TextTertiary` als Textfarbe**: ≈ 2,1 : 1 auf Hintergrund, ≈ 1,9 : 1 auf Fläche. Betrifft die Quellenzeile „Untertitel von SubDL · Titeldaten von TMDB" (10 sp) und das deaktivierte „↓". | `FindSubtitlesScreen.kt:142-145,229` | Text mind. `TextSecondary`; `TextTertiary` nur für Linien/Dekor |
| H-A3 | `TextSecondary` besteht (≈ 5–6 : 1), aber bei 9–10 sp (Plaketten, Zählung, Fortschritt) im dunklen Saal zu klein | `HomeScreen.kt:187,334,341,353` | Mindestgröße 11–12 sp (`labelSmall`) |
| H-A5 | Poster tragen den Titel als `contentDescription` → TalkBack liest den Titel doppelt; ▶/▾/↓ und Flaggen sind das einzige „Label" | `HomeScreen.kt:303,400,508`, `FindSubtitlesScreen.kt:174` | Poster dekorativ (`null`), Karte per `mergeDescendants`, Klartext-Labels |
| H-A6 | Keine Rolle an `combinedClickable`-Karten und `clickable`-Zeilen | siehe H-E1, H-E3 | `Card(onClick)` |
| H-A7 | Gruppenkarte meldet „aufgeklappt/zugeklappt" nicht | `HomeScreen.kt:546` | `stateDescription` |
| H-A8 | `OutlinedTextField` im Dialog „Film oder Serie suchen" ohne `label` | `HomeScreen.kt:270` | `label = { Text(…) }` |

In Ordnung: `FilterChip`- und `IconButton`-Trefferflächen (48 dp), Akzent auf Hintergrund (≈ 9,9 : 1), Snackbars für TalkBack.

### A5. Animation

- Keine Dauer-Animationen (Spinner nur beim Laden).
- Serie auf-/zuklappen, Filter, Sortierung und Suche lassen die Liste hart springen (kein `animateItem()`), der Pfeil wechselt als Textzeichen (`HomeScreen.kt:223-259,546`). Wechsel Trefferliste ↔ Untertitelliste ohne Übergang (`FindSubtitlesScreen.kt:77-148`). → `Modifier.animateItem()`, Pfeil-Rotation, `AnimatedContent` – Bewegung als Antwort auf Eingabe.
- **Zu viel Cyan auf Home:** FAB, Weiterlesen-Kachel (Rand, Play-Knopf, „WEITERLESEN"), Titel in der Leiste und Serien-Pfeile konkurrieren (`HomeScreen.kt:136,146,393,409,422,546`). Titel und Pfeile neutral, Cyan nur für die Hauptaktion.

### A6. Zustände

| Zustand | Befund | Empfehlung |
| --- | --- | --- |
| Leer (Bibliothek) | nur Text, Aktion weit weg unten; blitzt beim Start auf (H-F1) | Vektor-Icon, Button „Untertitel finden", Lade-Zustand davor |
| Leer (Filter) | „Keine Treffer" + „Filter zurücksetzen" – gut | – |
| Import läuft / Fehler | fehlt (H-F6) / rohe Exception (H-F4) | `importing`-Flag, gemappte Texte |
| Löschen | gut gelöst mit Rückgängig-Snackbar. Aber: zwei Löschungen schnell hintereinander überschreiben `_undo.value`, Undo für die erste geht verloren (`HomeViewModel.kt:84-96`) | Undo-Warteschlange |
| Netzwerk weg (TMDB, Suche) | nur Snackbar, Seite zeigt wieder „Titel eingeben" (`FindSubtitlesViewModel.kt:65`, `FindSubtitlesScreen.kt:87-96`) | Fehlerkarte mit „Erneut versuchen" |
| Netzwerk weg (SubDL) | bei Filmen leere Seite + Snackbar (`FindSubtitlesScreen.kt:134-139`) | Fehlerzustand für Film und Serie |
| Serie aufgeklappt | übersteht Drehung, nicht Prozess-Tod (Vermutung) | `SavedStateHandle` |
| Download | Spinner pro Zeile, andere gesperrt – gut | – |

### A7. Struktur

- **H-S1** `HomeScreen.kt` hat 598 Zeilen: Screen, 4 Karten, Filterleiste, Menüs, Intent-Aufbau, `ListRow`.
- **H-S2 Screens nicht zustandslos:** `HomeScreen(vm, …)` sammelt 9 Flows und ruft `vm.…` direkt (`HomeScreen.kt:53-77`); ebenso `FindSubtitlesScreen(vm, …)`. Verhindert Screenshot-Tests mit festen Zuständen. → `HomeRoute(vm)` + `HomeScreen(state, actions)`.
- **H-S3 Doppelter Code:** Poster-Block 4 ×, Kartenhülle (110 dp, 16 dp, 75-dp-Poster) 4 ×, Plakette 3 ×, `FilterChip`-Farben 2 ×, `f.mediaTitle ?: f.name` 6 ×.
- **H-S4** `playWithSubtitle` baut den NextPlayer-Intent mit String-Extras direkt im Screen (`HomeScreen.kt:366-377`).
- **H-S5 Alle Texte hart kodiert** (≈ 45 Stellen in den Screens, dazu Enum-Labels in `LibraryQuery.kt`, `Languages.all` und ViewModel-Meldungen). `strings.xml` enthält nur `app_name`.
- **H-S6** Handgeschriebene Factories trotz Koin; `FindSubtitlesViewModel` greift auf die Singletons `TmdbClient`/`SubdlClient` zu (`:60,96,113`) – erschwert Fakes für Phase 2.

Vorschlag Aufteilung (je < 300 Zeilen): `ui/home/` mit `HomeRoute`, `HomeScreen`, `HomeTopBar`, `FilterBar`, `LibraryCards`, `SeriesGroupCard`, `FileMenu`, `PosterQueryDialog`, `PlayerLauncher`; `ui/find/` mit `FindRoute`, `FindSubtitlesScreen`, `TitleRow`, `SubtitleRow`; `ui/components/` mit `PosterThumb`, `MediaCard`, `Tag`, `LanguageChip`, `EmptyState`.

## B. Player

Geprüft: `ui/PlayerScreen.kt` (711 Z.), `ui/PlayerViewModel.kt`, `ui/SubtitleText.kt`, `ui/Pip.kt`, `MainActivity.kt`, Manifest. Zeilen ohne Datei beziehen sich auf `PlayerScreen.kt`.

### B0. Fehler

| # | Befund | Stelle | Empfehlung |
| --- | --- | --- | --- |
| P-E1 | **Lint-Fehler `ContextCastToActivity`:** `LocalContext.current as Activity` wirft, sobald der Context ein `ContextWrapper` ist (Dialog, Preview, Screenshot-Test) | 107 | `LocalActivity` bzw. null-sicheres `findActivity()` |
| P-E2 | **Querformat: Untertitelfläche fällt zusammen.** Bei sichtbarer Steuerung liegen feste Spacer von 64 dp und 250 dp um die `weight(1f)`-Fläche *(geprüft)*. Bei rund 360 dp Höhe bleibt kaum Platz. `FlowRow` in `BottomControls` kann bei großer Schrift höher als 250 dp werden. | 201, 236, 436–446 | Untertitelebene immer als Vollbild, Steuerung als Overlay mit Scrim |
| P-E3 | **Zurück im Lade- und Fehlerzustand:** `BackHandler` steht erst in `CinemaPlayer`, `MainActivity` hat keinen *(geprüft)*. Zurück beendet dann vermutlich die Activity statt zur Liste zu führen. Vermutung, am Gerät prüfen. | 90–101, 189 | `BackHandler(onBack = onExit)` in beiden Zweigen |
| P-E4 | Fehler- und Ladezustand ohne Immersive: Die Systemleisten werden erst in `CinemaPlayer` versteckt, danach springt das Layout | 90–101 vs. 154–162 | Window-Effekte auf `PlayerScreen`-Ebene |
| P-E5 | **Der ganze `CinemaPlayer` wird alle 33 ms neu aufgebaut,** weil `filmMs` oben gesammelt wird. Das kostet Akku. | 111, 203–209, 338; `PlayerViewModel.kt` Tick | `filmMs` nur in `ClockText`/`SeekBar` lesen (State/Lambda) |
| P-E6 | Kontur-Untertitel: zwei `Text`-Knoten mit gleichem String, TalkBack liest doppelt | `SubtitleText.kt:~41–47` | Stroke-Text `clearAndSetSemantics {}` |
| P-E7 | Schatten in Pixeln (`Offset(0f, 3f)`, Blur 12f): sieht je nach Dichte anders aus | `SubtitleText.kt:~51` | aus dp umrechnen |
| P-E8 | Auto-Ausblenden ignoriert den Timer-Dialog (`showTimer` fehlt im Key) | 183–188 | Key ergänzen |
| P-E9 | **Entsperr-Knopf existiert nur nach einem Tipp** (`AnimatedVisibility(hint \|\| holding)`) und hat keine Semantik | 629–656 | siehe P-M7 |
| P-E10 | Panels sind `Box` + `clickable(enabled = false)` als Klick-Schlucker mit eigenem Scrim, ohne Maximalhöhe (im Querformat bildschirmfüllend). Ob Gesten darunter feuern: Vermutung. | 358–368, 498–523 | `ModalBottomSheet` |
| P-E11 | `fontSizePx` wird als sp verwendet; der Wert pro Titel konkurriert mit der globalen Darstellung | 227, `PlayerViewModel.kt` | umbenennen, Verhältnis in Phase 6 klären |
| P-E12 | Fehlertexte stehen im ViewModel | `PlayerViewModel.kt:~87,94` | Fehler-Enum, Text im Screen aus `strings.xml` |

**Nicht bestätigt:** verschachtelte vertikale Scrolls (das Panel enthält nur eine horizontale Reihe) und schwarze Schrift (`LocalContentColor` wird in Zeile 75 auf Weiß gesetzt, *geprüft*).

### B1. Eigenbau statt Material 3

| # | Baustein | Stelle | Einstufung | Ersatz |
| --- | --- | --- | --- | --- |
| P-M1 | `CinemaButton` | 574–589 | muss Material werden | `FilledTonalButton`/`Button` mit `shapes.small`; Tempo-Auswahl als `FilterChip(selected)`/`SegmentedButton` |
| P-M2 | `LabeledChip` (Timer, Tempo, Sync, Drehen, Sperren), ≈ 34 dp hoch | 484–494 | muss Material werden | `AssistChip`, Timer als `FilterChip` |
| P-M3 | `RoundIconButton` (Zurück) | 450–455 | muss Material werden | `IconButton` |
| P-M4 | Play/Pause als weißer Kreis mit `clickable` *(geprüft)* | 430–433 | muss Material werden | `FilledIconButton` in `primary` |
| P-M5 | `SpeedPanel`, `SettingsPanel` | 496–572 | muss Material werden | ein `ModalBottomSheet` mit Tabs (P-S6) |
| P-M6 | `RepeatButton` und `RepeatIconButton`: zwei fast gleiche Implementierungen | 457–482, 591–619 | berechtigte Ausnahme | ein `HoldRepeatButton` in `ui/components/` auf `FilledTonal(Icon)Button` mit `interactionSource`; ein Tipp löst einmal aus (TalkBack), Wiederholen nur bei Touch |
| P-M7 | `LockOverlay` mit Entsperr-Ring | 621–656 | berechtigte Ausnahme | `Surface(CircleShape)` + `CircularProgressIndicator`; Knopf **immer** im Semantikbaum, Beschriftung „Entsperren, 1 Sekunde halten", `customAction` „Entsperren" |
| P-M8 | Gestenebene (Tippen, Doppeltippen, Halten 2×, Wischen Spulen/Helligkeit) | 241–300 | berechtigte Ausnahme | auslagern nach `PlayerGestureLayer.kt`; `semantics { onClick(…); customActions = [Sprung zurück, Sprung vor, Tempo-Boost] }` |
| P-M9 | Scrim-`Box.clickable` | 359, 366 | entfällt | mit `ModalBottomSheet` |
| P-M10 | Fehler-Button ohne `shape` (Pillenform) | 94 | klein | wird mit `Shapes` aus Phase 3 richtig |
| P-M12 | `TimerDialog` ist `AlertDialog` (gut), aber die Minuten-Knöpfe sind `CinemaButton` | 673–704 | – | `FilterChip`/`AssistChip` |

### B2. Theme-Abweichungen

In `PlayerScreen.kt` gibt es 34 Zeilen mit `Color.White`, `Color.Black` oder `Color(0x…)` (40 Vorkommen), 23 `sp`-Literale, 13 Radien, 17 direkte `fontFamily`. In `SubtitleText.kt` steht 3 × `Color.Black` (Kontur, Schatten).

| # | Gruppe | Zeilen | Token-Vorschlag (Phase 3) |
| --- | --- | --- | --- |
| P-T1 | Weißer Standardtext und weiße Icons | 76, 312–321, 400, 416–423, 453, 481, 491, 503, 650 | `PlayerColors.onScrim` = `TextPrimary`, `onScrimMuted` = `TextSecondary` |
| P-T2 | Reines Schwarz als Hintergrund | 91, 99, 198, 384 | Token `PlayerColors.screen` (Entscheidung E4) |
| P-T3 | Scrim-Verläufe und Overlays (α 0,55 / 0,6 / 0,85 / 0,9, `0xCC222222`) | 320, 330, 334, 359, 366, 377 | `scrimTop`, `scrimBottom`, `scrimModal`, `hudSurface` |
| P-T4 | Weiß mit Alpha für Chips, Sprungknöpfe und gedimmte Uhr | 208, 232, 309, 421, 423, 464, 487, 634 | `secondaryContainer`, `TextSecondary`, Token `clockDim` |
| P-T5 | Feste Hex-Werte `0xFF2B3548` (gedrückt), `0xFF222222` (Entsperr-Knopf) | 71, 637 | entfallen (Ripple, `surfaceVariant`) |
| P-T7 | Slider-Farben pro Stelle (weiß / Akzent) | 421, 555, 567 | einheitlich über das Theme |
| P-T8 | Schriftgrößen 12–96 sp | 208, 221, 223, 232, 313, 321, 377, 400, 416, 423, 492, 503, 527, 530, 533, 585, 618, 634, 651, 680, 685 | `Typography`-Rollen (siehe C2) |
| P-T9 | Radien 12 / 20 / 36 dp, `CircleShape` | 320, 377, 487, 499, 521, 579, 598, 637 | `Shapes` (siehe C2); rund bleibt nur der Entsperr-Knopf |
| P-T10 | Untertitel: Zeilenhöhe `1.22f`, Kontur `0.14f`, Schattenwerte | `SubtitleText.kt` | benannte Konstanten, Token `SubtitleColors.edge` |
| P-T11 | Zeitkonstanten 60–4000 ms ohne Namen | 150, 471–473, 607–609, 625, 642 | `PlayerTiming` / `PlayerDefaults` |
| P-T12 | Alle Player-Texte hart kodiert (≈ 30 Stellen) | 94, 221, 226, 231, 397, 429–445, 503–564, 634, 680–702 | `strings.xml` |

### B3. Unicode/Emoji als Icon-Ersatz

| # | Zeichen | Stelle | Ersatz |
| --- | --- | --- | --- |
| P-U1 | „⏸" im Statustext | 206 | `Icons.Rounded.Pause` inline |
| P-U2 | „▶" in „Drücke ▶, sobald …" | 226 | Text umformulieren oder Icon inline |
| P-U3 | „▶▶" in der 2×-Plakette | 320 | `Icons.Rounded.FastForward` |
| P-U4 | „☀" in der Helligkeitsanzeige | 377 | `Icons.Rounded.LightMode` |
| P-U5 | „🔒" im Entsperr-Knopf | 651 | `Icons.Rounded.Lock` (schon importiert) |

### B4. Accessibility

| # | Befund | Stelle | Empfehlung |
| --- | --- | --- | --- |
| P-A1 | Eigenbau-Knöpfe ohne Rolle und `onClick`-Semantik; die Repeat-Knöpfe haben gar keine Klick-Aktion | 430–433, 450–494, 574–619 | Material-Komponenten, `HoldRepeatButton` |
| P-A2 | **Unter 48 dp:** `LabeledChip` ≈ 34 dp, `CinemaButton` ≈ 43 dp, 6 Sync-Schrittknöpfe mit `minWidth = 0.dp` in einer Reihe | 484, 538, 574 | M3-Komponenten; Sync-Schritte in zwei Zeilen |
| P-A3 | Das gewählte Tempo ist nur an der Farbe erkennbar | 507, 560, 580 | `FilterChip(selected)` / `SegmentedButton` |
| P-A4 | **Sperre ist für TalkBack eine Falle:** Das Overlay schluckt alles, der Knopf ist nicht im Baum, `BackHandler` blockiert (`locked -> {}`) | 191, 629–656 | P-M7; bei Touch-Exploration Entsperren per Doppeltipp |
| P-A5 | Gesten ohne Semantik; Steuerung blendet sich auch bei TalkBack nach 4 s aus | 183–188, 241–300 | P-M8; Auto-Ausblenden aus bei `isTouchExplorationEnabled` |
| P-A6 | Seek-Slider ohne Beschriftung und `stateDescription` (TalkBack liest Prozent) | 417 | „Filmposition", `formatClock(filmMs)` |
| P-A7 | Ladeanzeige ohne Beschreibung | 99 | „Lädt" |
| P-A9 | Untertitel bewusst keine `liveRegion` (Ansagen wären im Kino störend) | `SubtitleText.kt` | so lassen, als Entscheidung festgehalten |

### B5. Animation und Kino-Regeln

- **P-N1 Der Untertitel springt:** Die Spacer schalten hart zwischen 64/250 dp und 0, während die Steuerung weich ausblendet. Dazu schiebt die Uhrzeile im Lesemodus den Text nach unten (200–237). → Untertitel in einer Ebene mit festem Layout, Uhr als eigenes Overlay.
- **P-N4 Helle Flächen:** weißer Play-Kreis (431), weiße Slider-Spur und weißer Thumb (421). → Akzent bzw. `secondaryContainer`.
- Keine Dauer-Animationen; Sprung-Anzeige, Boost-Plakette und Helligkeits-HUD erscheinen nur als Antwort auf eine Eingabe – regelkonform. Der Countdown („FILM BEGINNT IN", 96 sp) steht auf dem Untertitelplatz und ist in Ordnung.
- P-E5 (Neuaufbau mit 30 Hz) ist ein unsichtbarer Dauer-Effekt auf der CPU.

### B6. Zustände

| Zustand | Befund |
| --- | --- |
| Steuerung sichtbar | Text springt (P-N1), im Querformat fällt die Fläche zusammen (P-E2), weißer Play-Kreis (P-N4) |
| Lesen | ruhig; Uhrzeile verschiebt den Text |
| Sync-Panel | soll Sheet werden; verdeckt bei Position „Unten" den Untertitel, den man gerade abgleicht → Scrim transparent, Sheet im Querformat höchstens etwa halbe Höhe. Hinweistext siehe E1. |
| Tempo | **doppelt:** `SpeedPanel` (496) und Tempo-Reihe im `SettingsPanel` (557–562) |
| Gesperrt | Knopf nur nach Tipp; `locked` ist `rememberSaveable`, nach Prozess-Neustart startet der Player gesperrt (gewollt?) |
| Fehler / Laden | nur Text und pillenförmiger Button bzw. nackter Spinner; ohne Zurück-Handler und ohne Immersive |
| PiP | schwarze Box über dem Player; darunter laufen Gesten und Effekte weiter (Vermutung); ignoriert die Position; Schriftgröße über Magic Numbers (386) |
| Querformat | `onRotate` setzt `requestedOrientation` und setzt es nie zurück *(geprüft: einzige Stelle 346)* → die Orientierung bleibt nach dem Verlassen vermutlich gesperrt. `uiMode`/`fontScale` fehlen in `configChanges`. |

### B7. Struktur

- **P-S1** `PlayerScreen.kt` hat 711 Zeilen mit rund 12 Aufgaben: Window-Effekte, Gesten, Layout, Overlays, Panels, Dialog, Sperre, Formatierung.
- **P-S2** `BottomControls(vm, …)` und `SettingsPanel(vm, …)` rufen das ViewModel direkt (338, 360). → `PlayerUiState` + `PlayerActions`.
- **P-S3** `object Pip` mit veränderlichem Zustand (`armed`, `onToggle` hält eine Lambda auf das VM, `inPip`), beschrieben von Activity und Screen. → Phase 5c; bis dahin `inPip` als Parameter.
- **P-S4** Doppelter Code: zwei Repeat-Knöpfe, zwei Tempo-Auswahlen, zwei Scrim-Boxen.
- **P-S5** `formatClock/Offset/Speed` stehen in `Theme.kt` (76–88), `SPEEDS` im ViewModel-File.
- **P-S6 Ein `ModalBottomSheet` mit Tabs:** Tempo, Sync (Offset, Schritte, Hinweis, Reset, Helligkeit, „Bildschirm bleibt an") und später Darstellung (`AppearancePicker`). Was man beachten muss:
  1. Damit der Untertitel sichtbar bleibt, braucht das Sheet einen transparenten Scrim und eine begrenzte Höhe.
  2. Das Sheet ist ein eigenes Fenster und erbt Immersive nicht sicher. Ob die Systemleisten kurz aufblitzen, muss am Gerät geprüft werden; sonst über `DialogWindowProvider` verstecken.
  3. Die Kino-Helligkeit (`window.attributes`) gilt nicht für das Sheet-Fenster. Vermutung: Das Sheet wirkt dann heller als der Film.
  4. Das Auto-Ausblenden hängt an `sheetState.isVisible`.

Vorschlag Aufteilung (je < 300 Zeilen):
- `ui/player/`: `PlayerScreen`, `PlayerUiState`, `PlayerWindowEffects`, `PlayerSubtitleArea`, `PlayerGestureLayer`, `PlayerOverlays`, `PlayerTopBar`, `PlayerBottomControls`, `PlayerSheet`, `LockOverlay`, `TimerDialog`, `PlayerStateScreens`, `PlayerDefaults`
- `ui/components/`: `HoldRepeatButton`, `HoldToUnlockButton`, `PlayerScrim`, `Formatters`

## C. Einstellungen + Theme

Geprüft: `ui/SettingsScreen.kt` (244 Z.), `ui/SettingsViewModel.kt`, `ui/Theme.kt`, `ui/SubtitleText.kt`, `data/AppSettings.kt`, `data/Backup.kt`, `res/values/`, Manifest. Material 3 `1.5.0-alpha15` (BOM 2025.12.01). Aussagen über M3-Standardfarben beruhen auf den bekannten Defaults und sind nicht gegen den Quellcode der Bibliothek geprüft.

### C0. Fehler

| # | Befund | Stelle | Prio |
| --- | --- | --- | --- |
| S-F1 | **Snackbars hell im Kinosaal:** `inverseSurface`, `inverseOnSurface` und `inversePrimary` fehlen → Baseline mit heller Fläche und violetter Aktion („Rückgängig", „Öffnen") *(geprüft)* | `Theme.kt:56-70`; `HomeScreen.kt:141`, `FindSubtitlesScreen.kt:56` | P1 |
| S-F2 | **Statusleisten-Symbole:** `enableEdgeToEdge()` folgt dem System-Theme; bei hellem System dunkle Symbole auf `#090C12`. `statusBarColor` in `themes.xml` greift bei Edge-to-Edge nicht mehr *(Code geprüft, Gerät nicht)* | `MainActivity.kt:71`, `res/values/themes.xml` | P1 |
| S-F3 | **Wiederherstellen überschreibt die Einstellungen,** auch wenn die Sicherung keinen `settings`-Block hat (`fromJson(null)` → Standardwerte) *(geprüft)* | `Repository.kt:160`, `Backup.kt:104`, `AppSettings.kt:70-72` | P2 → E3 |
| S-F4 | Rohe Exception-Texte (z. B. `JSONException`) im Fehlerdialog | `SettingsViewModel.kt:56,74` | P3 |
| S-F5 | Jedes Slider-Event schreibt das ganze JSON in die SharedPreferences | `SettingsScreen.kt:75,80`, `AppSettings.kt:97-101` | P3 |
| S-F6 | Vorschau ist bei „Mitte" 120 dp hoch, sonst 140 dp → die Chips darunter springen beim Antippen | `SettingsScreen.kt:96` | P3 |

**Fehlende ColorScheme-Rollen:** Heute gesetzt sind nur `primary`, `onPrimary`, `secondary`, `onSecondary`, `background`, `onBackground`, `surface`, `onSurface`, `surfaceVariant`, `onSurfaceVariant`, `outline`, `secondaryContainer`, `onSecondaryContainer`.

| Fehlt | Betrifft |
| --- | --- |
| `inverseSurface`, `inverseOnSurface`, `inversePrimary` | Snackbar (S-F1) |
| `error`, `onError`, `errorContainer` | `OutlinedTextField` im Fehlerzustand (Baseline-Rosa) |
| `outlineVariant` | `HorizontalDivider`, Ränder (Baseline-Grau `#49454F`) |
| `surfaceContainer*`, `surfaceDim`, `surfaceBright` | `Card`, `DropdownMenu`, `AlertDialog`, `TopAppBar`, `ModalBottomSheet`. Heute überschreibt jede Stelle `containerColor` einzeln. |
| `primaryContainer`, `onPrimaryContainer` | Die Plaketten bauen `Accent.copy(alpha = 0.16f)` von Hand |
| `tertiary*` | `Slider`-Details, `Badge` |

### C1. Eigenbau im Einstellungs-Screen

Der Screen ist weitgehend Material 3: `Scaffold`, `TopAppBar`, `Slider`, `Switch`, `FilterChip`, `Button`, `AlertDialog`, `LinearProgressIndicator`. Es gibt keinen Eigenbau mit `clickable`.

| # | Befund | Stelle | Ersatz |
| --- | --- | --- | --- |
| S-E1 | `Section` = `Column` + `background` + `RoundedCornerShape(16.dp)` | `SettingsScreen.kt:203-212` | `Surface`/`Card` mit `shapes.medium` |
| S-E2 | Einzelauswahl mit 3–4 Optionen (Schriftart, Stärke, Kante, Position, Wisch-Empfindlichkeit, Sprungweite, Tempo) als `FilterChip` | `SettingsScreen.kt:105-123` | `SingleChoiceSegmentedButtonRow`; Chips bleiben für Farbe und Sprachen |
| S-E4 | `buttonColors(Accent, DarkBg)` doppelt zum Default; Button in Pillenform | `SettingsScreen.kt:146` | Default-Farben, `shapes.small` |
| S-E5 | `AlertDialog` mit Default-Form (28 dp) | `SettingsScreen.kt:174-196` | über `Shapes.large` |

### C2. Theme-Fundament (Vorschlag für Phase 3)

**Inventur der Literale in `ui/*.kt`:**

| Datei | `Color(0x…)` | `Color.White/Black` | `sp` | `RoundedCornerShape` | direkte `AppTheme.Display/Body/Mono` |
| --- | --- | --- | --- | --- | --- |
| `Theme.kt` | 12 (Tokens, Verlauf) | 0 | 0 | 0 | 3 (Definitionen) |
| `HomeScreen.kt` | 0 | 0 | 42 | 12 | 28 |
| `PlayerScreen.kt` | 3 | 34 | 23 | 8 | 16 |
| `FindSubtitlesScreen.kt` | 0 | 0 | 13 | 4 | 11 |
| `SettingsScreen.kt` | 0 | 1 | 8 | 2 | 9 |
| `SubtitleText.kt` | 0 | 2 | 0 (Nutzerwert) | 0 | 2 (je nach Nutzerwahl) |

Dazu: `#090C12` steht doppelt (`res/values/colors.xml` `cs_bg` und `AppTheme.DarkBg`); die Verlaufsfarben von `cinemaBackground()` haben keinen Namen.

**Typography** (Größen wie heute verwendet; 9 sp wird zu 10 sp, 26 sp zu 24 oder 28):

| Rolle | Schrift | Größe | Ersetzt |
| --- | --- | --- | --- |
| `displayLarge` | Bebas Neue | 96 | Countdown |
| `headlineLarge` | Bebas Neue | 30 | Home-Titel |
| `headlineMedium` | Bebas Neue | 28, Spacing 2 | TopAppBar-Titel |
| `headlineSmall` | Bebas Neue | 24 | Dialog-Titel |
| `titleLarge` | Bebas Neue | 22, Spacing 1 | Abschnittstitel |
| `titleMedium` | Barlow SemiBold | 17 | Kartentitel |
| `titleSmall` | Barlow SemiBold | 15 | Kartenunterzeile |
| `bodyLarge` / `bodyMedium` / `bodySmall` | Barlow | 16 / 14–15 / 13 | Fließtext, Hinweise |
| `labelLarge` | Space Mono Bold | 12, Spacing 1 | FAB, Aktionen |
| `labelMedium` / `labelSmall` | Space Mono | 11 / 10 | Zeiten, Plaketten, Fortschritt |
| (Player) | Space Mono Bold 34 | – | Offset-Wert im Sync-Tab |

Der Untertitel bleibt außerhalb der Typography; seine Größe kommt vom Nutzer.

**Shapes** (heute verwendete Radien, damit das Aussehen erhalten bleibt):

| Rolle | Wert | Für |
| --- | --- | --- |
| `extraSmall` | 6 dp | Plaketten |
| `small` | 12 dp | Buttons, Chips, Player-Knöpfe, HUD, Episodenkarte, Vorschau |
| `medium` | 16 dp | Karten, Abschnitte, Menüs, Poster (14 dp wird zu 16 dp) |
| `large` | 20 dp | Sheet oben, Dialoge, Player-Pillen |
| Kreis | `CircleShape` | statt 23 / 36 dp (Play-Knopf Home, Entsperr-Knopf) |

**Fehlende Rollen, Vorschlag:**
- `surfaceContainerLowest`/`surfaceDim` = `DarkBg`
- `surfaceContainerLow`/`surfaceContainer` = `DarkSurface`
- `surfaceContainerHigh`/`Highest`/`surfaceBright` = `DarkSurface2`
- `primaryContainer` = `AccentContainer` (`#263E4D`, entspricht Akzent 16 % auf `DarkSurface2`), `onPrimaryContainer` = `AccentBright`
- `tertiary` = `AccentBright`, `onTertiary` = `DarkBg`
- `error` = `#F2A19B` (8,8 : 1 auf `DarkSurface`), `onError` = `DarkBg`, `errorContainer` = dunkles Rot
- `inverseSurface` = `DarkSurface2`, `inverseOnSurface` = `TextPrimary`, `inversePrimary` = `Accent`
- `outline` = `#667388` (≥ 3 : 1 auf allen Flächen), `outlineVariant` = `Hairline` auf `DarkSurface`
- `scrim` = Schwarz

**Overlay-Tokens:** `ScrimStrong`, `ScrimSoft`, `OnScrim`, `ControlFill`, `AccentContainer`, `SubtitleEdge` (Kontur und Schatten) (`SubtitleBackdrop` war für Phase 6 geplant und ist gestrichen). Dazu Namen für die Verlaufsfarben (`BgTop/BgMid/BgBottom`). Die Untertitelfarben (Weiß, Gelb, Cyan, Gedimmt) sind Nutzerdaten in `AppSettings`, keine Theme-Farben.

### C3. Unicode/Emoji

- S-U1: Flaggen-Emoji in den Sprach-Chips „🇩🇪 Deutsch", „🇬🇧 Englisch" (`SettingsScreen.kt:129,136`)
- S-U2: Die Flaggen kommen aus `Languages.flag()` (`Repository.kt:338-341`), Ersatzwert „🎬". Ersatz überall durch das Sprachkürzel in Space Mono oder den Sprachnamen.

### C4. Accessibility

**Kontrast der Token-Paare:**

| Vordergrund | auf `DarkBg` | auf `DarkSurface` | auf `DarkSurface2` | Urteil |
| --- | --- | --- | --- | --- |
| `TextPrimary` | 16,8 | 15,3 | 13,3 | gut |
| `TextSecondary` | 6,6 | 6,0 | 5,2 | gut |
| `TextTertiary` | 2,1 | 1,9 | 1,7 | **durchgefallen** (Text und Bauteil) |
| `Accent` | 9,8 | 9,0 | 7,8 | gut |
| `DarkBg` auf `Accent` (onPrimary) | 9,8 | | | gut |
| `Hairline` | 1,4 | 1,5 | | nur Dekor, nie als Rand eines Bedienelements |

| # | Befund | Stelle | Empfehlung |
| --- | --- | --- | --- |
| S-A1 | Ausgeschalteter Switch fast unsichtbar (Daumen `outline` auf `DarkSurface2`: 1,7 : 1) | `SettingsScreen.kt:85-88` | Aus-Farben setzen, `outline` anheben |
| S-A2 | Inaktive Slider-Spur 1,15 : 1 gegen die Fläche; TalkBack liest „36 Prozent" statt „40" | `SettingsScreen.kt:74-82` | sichtbare Spur, `stateDescription` |
| S-A3 | „Bildschirm bleibt an": nur der Switch ist antippbar, ohne Namen | `SettingsScreen.kt:83-89` | Zeile `toggleable(role = Switch)` |
| S-A4 | Auswahl nur über Füllung; ungewählter Chip ohne Rand (1,15 : 1) | `SettingsScreen.kt:226-235` | Häkchen und Rand bzw. `SegmentedButton` |
| S-A5 | `FilterChip` meldet Mehrfachauswahl, gemeint ist Einzelauswahl (im Semantik-Test prüfen) | `SettingsScreen.kt:223-238` | `SegmentedButton` |
| S-A6 | Abschnittstitel nicht als Überschrift markiert | `SettingsScreen.kt:209` | `semantics { heading() }` |

In Ordnung: Trefferflächen (M3 vergrößert selbst auf 48 dp), „Zurück" mit Beschriftung.

### C5. Animation und Kino-Regeln

Ruhig. Eigene Animationen gibt es nicht, nur die Standardübergänge. Der unbestimmte Fortschrittsbalken läuft nur während einer Sicherung. Die Vorschau in reinem Schwarz ist gewollt (dunkler Saal).

### C6. Zustände

| Zustand | Befund |
| --- | --- |
| Sichern läuft | Buttons gesperrt, Fortschrittsbalken; kein Abbruch |
| Sichern Erfolg / Fehler | Dialog mit Anzahl bzw. Rohtext (S-F4) |
| Wiederherstellen | Rückfrage vorab (gut), Ergebnis „x hinzugefügt, y aktualisiert, z unverändert" |
| Leere / fremde / neuere Datei | verständliche Texte; beschädigte `library.json` → englischer Rohtext |
| Speicher berechnen | „Wird berechnet …", kein Fehlerzustand (kein `try`) |
| Vorschau | berücksichtigt alle fünf Darstellungswerte; Hintergrund fehlt (Phase 6), Höhe springt (S-F6) |

### C7. Vorbereitung Phase 6

**Heutige Darstellungs-Einstellungen** (`AppSettings.kt:31-45`, gespeichert als JSON unter `app_settings` in den SharedPreferences `settings`): `subtitleFont` (System, Barlow, Serif, Mono), `subtitleColor` (Weiß, Gelb, Cyan, Gedimmt), `subtitleWeight` (400/600/800), `subtitleOutline` (Schatten, Kontur, Keiner), `subtitlePosition` (Oben, Mitte, Unten), `defaultFontSize` (24–80, Vorgabe für neue Titel). Die Größe pro Titel steht in `SubtitleFile.fontSizePx`.

**Backup-Kompatibilität:**
- `fromJson` liest Enums über `enumOr` und fällt bei fehlenden oder unbekannten Schlüsseln auf den Default zurück. Ein neues optionales Feld ist damit rückwärtskompatibel.
- **`BackupCodec.VERSION` bleibt 1** (`Backup.kt:38`). Mit 2 würden ältere App-Stände neue Sicherungen ablehnen.
- Diese Tests kommen in `BackupCodecTest` dazu:
  - Ohne den neuen Schlüssel kommt der Default heraus.
  - Ein gesetzter Wert übersteht den Roundtrip.
  - Ein ungültiger Wert fällt auf den Default zurück.
  - Eine komplette alte `library.json` lässt sich importieren.

**Neues Feld (gestrichen in Phase 6, nicht gebaut):** `enum class SubtitleBackdrop(label, alpha) { OFF(0), P35(.35), P55(.55), P85(.85) }`, `subtitleBackdrop = OFF` am Ende der Parameterliste. `OFF` erhält das heutige Aussehen. Die Darstellung läuft über einen Wrapper in `SubtitleText` mit Hintergrund in `shapes.small` und Innenabstand. Er gilt für alle drei Einsatzorte: Kino-Ansicht (`PlayerScreen.kt:225`), PiP (`:386`) und Vorschau (`SettingsScreen.kt:103`).

**Zurücksetzen:** `resetAppearance()` setzt Schrift, Farbe, Stärke, Kante, Position und Hintergrund auf die Werte von `AppSettings()`. Es ist ein `update`, kein Löschen. Ob auch die Titelgröße zurückgesetzt wird, ist Entscheidung E2.

**`AppearancePicker`** (zustandslos, `ui/components/`):
- Parameter: `appearance: SubtitleAppearance`, `fontSize`, `onFontSize`, `fontSizeRange`, `onChange`, `onReset`.
- Eine kleine Datenklasse `SubtitleAppearance` mit `AppSettings.appearance` und `withAppearance()` sorgt dafür, dass der Picker nicht die ganze `AppSettings` kennen muss.
- Die Vorschau bekommt eine feste Höhe (löst S-F6) und im Player-Sheet einen eigenen schwarzen Grund.
- Die private `Chips`-Funktion (`SettingsScreen.kt:221-238`) wird ein gemeinsamer Baustein `ChoiceSegments`/`ChoiceChips`.

## D. Priorisierte Gesamtliste

P1 = Fehler oder Accessibility-Blocker, P2 = Regelverstoß, P3 = Feinschliff. Aufwand: S klein, M mittel, L groß. Die Phase richtet sich nach dem Umbauplan.

### Phase 3 – Theme-Fundament (Voraussetzung für alles Weitere)

| Prio | IDs | Maßnahme | Aufwand |
| --- | --- | --- | --- |
| P1 | S-F1, S-T1, P-E13 | Vollständiges `colorScheme` (Rollen aus C2), damit Snackbar, Sheet, Dialog und Karte nicht ins Baseline fallen | S |
| P1 | S-F2 | `enableEdgeToEdge(SystemBarStyle.dark(TRANSPARENT), …)` – helle Symbole unabhängig vom System-Theme | S |
| P1 | S-T2 | `Typography` aus den heute verwendeten Größen | M |
| P1 | S-T3 | `Shapes` 6 / 12 / 16 / 20 dp; Buttons und Dialoge über `Shapes` statt Pillenform | S |
| P1 | S-T4, P-T1–T5 | Scrim-, Overlay- und `PlayerColors`-Tokens, `AccentContainer` | S |
| P1 | H-A2, S-T6 | `outline` auf `#667388`; `TextTertiary` nicht mehr als Textfarbe | S |
| P3 | S-T5 | Verlaufsfarben und `cs_bg` als benannte Tokens, eine Quelle für `#090C12` | S |
| P3 | P-E7, P-T10, P-T11 | Schatten dichteunabhängig, Untertitel- und Zeitkonstanten benennen | S |
| P3 | H-N4 | Cyan nur für die Hauptaktion (Home-Titel, Serien-Pfeil neutral) | S |

### Phase 4 – Komponenten (je Screen ein Schreiber)

| Prio | IDs | Maßnahme | Aufwand | Screen |
| --- | --- | --- | --- | --- |
| P1 | P-E9, P-A4, P-M7 | Entsperr-Knopf immer im Semantikbaum, Beschriftung, `customAction` | S | Player |
| P1 | P-M1–M4, P-A1–A3 | Eigenbau-Knöpfe und -Chips durch `Button`, `AssistChip`, `FilterChip`, `IconButton`, `FilledIconButton` ersetzen; Tempo mit `selected` | M | Player |
| P1 | P-E2, P-N1, P-A10 | Untertitelebene mit festem Layout, Steuerung als Overlay | M | Player |
| P1 | P-E1, P-E3, P-E4, P-E6 | `LocalActivity`, Back und Immersive in Laden/Fehler, doppelte Ansage bei Kontur | S | Player |
| P1 | H-A1 | `MoreVert`-Knopf je Karte + `onLongClickLabel` | S | Home |
| P1 | H-F1, H-F2, H-F6, H-F9 | Lade-Zustand, FAB-Überdeckung, Import-Rückmeldung, `heightIn` statt fester Höhen | S | Home |
| P1 | H-F3 | Fehler als Einmal-Ereignis | S | Suche |
| P2 | P-M5, P-S6, P-E10 | `ModalBottomSheet` mit Tabs Tempo und Sync statt `SpeedPanel` und `SettingsPanel` (Immersive und Helligkeit am Gerät prüfen) | L | Player |
| P2 | P-M6 | ein `HoldRepeatButton` auf Material-Basis | M | Player (meldet Baustein) |
| P2 | P-M8, P-A5 | Gestenebene mit Semantik, kein Auto-Ausblenden bei TalkBack (E5) | M | Player |
| P2 | P-E5 | `filmMs` nur dort lesen, wo es angezeigt wird | S | Player |
| P2 | P-N4, P-T6, P-T7 | weißer Play-Kreis und weiße Slider → Akzent / `secondaryContainer` | S | Player |
| P2 | H-U*, P-U*, S-U* | Vektor-Icons statt Unicode; Sprachkürzel statt Flaggen (inkl. `Languages.flag`) | M | alle |
| P2 | H-E1–E7 | `Card(onClick)`, `TextField`-Suche, ein FAB, Token-Shapes | M | Home / Suche |
| P2 | H-S3 | `PosterThumb`, `MediaCard`, `Tag`, `LanguageChip`, `EmptyState` | M | Home (meldet Bausteine) |
| P2 | S-A1–A4, S-E1, S-E2 | Switch-/Slider-Kontrast, Switch-Zeile, Auswahl mit Häkchen, `SegmentedButton`, `Section` als `Surface` | M | Einstellungen |
| P2 | H-S5, P-T12, P-E12, H-F4, H-F5 | Texte in `strings.xml`, Fehler-Enums statt Rohtexte, kein Entwicklertext | M | alle |
| P2 | — | Fehlerzustand mit „Erneut versuchen" für TMDB und SubDL | M | Suche |
| P2 | H-F8 | `BackHandler` für die Suche | S | Home |
| P3 | H-N2, H-N3 | `animateItem()`, Pfeil-Rotation, `AnimatedContent` | S | Home / Suche |
| P3 | P-E8, P-A6, P-A7, S-A6 | Timer-Key, Slider-Beschriftung, Lade-Beschreibung, Überschriften | S | Player / Einstellungen |
| P3 | S-F4, S-F5, H-F7 | Fehlertexte, Slider speichert am Ende, Poster-Fortschritt | S | Einstellungen / Home |
| P3 | — | PiP: Gesten darunter sperren; Orientierung beim Verlassen zurücksetzen | M | Player |

### Phase 5 – Architektur (eigene Freigabe)

| Prio | IDs | Maßnahme | Aufwand |
| --- | --- | --- | --- |
| P2 | H-S2, P-S2 | zustandslose Screens: `HomeRoute`/`PlayerScreen` sammeln State, `UiState` + `Actions` | L |
| P2 | H-S1, P-S1, P-S5 | Aufteilung in `ui/home/`, `ui/find/`, `ui/player/`, `ui/components/`; Formatter aus `Theme.kt` | L |
| P2 | H-S6 | `koinViewModel` statt Factories; `TmdbClient`/`SubdlClient` injizierbar | M |
| P2 | P-S3 | `Pip` kapseln | M |
| P3 | H-F11, H-S4 | Gruppierung ins ViewModel, `playWithSubtitle` auslagern, `expanded` über `SavedStateHandle` | S |

Hinweis: H-S2 und P-S2 (zustandslose Screens) sind die Voraussetzung für Screenshot-Tests mit festen Zuständen. Für Phase 2 genügt vorerst ein schmaler Schnitt (State-Parameter an den bestehenden Composables), der volle Umbau bleibt in Phase 5.

### Phase 6 – Funktionen (eigene Freigabe)

| Prio | IDs | Maßnahme | Aufwand |
| --- | --- | --- | --- |
| – | S-P1 | ~~`subtitleBackdrop`~~ gestrichen (Entscheidung Phase 6) | – |
| P1 | S-P3 | `AppearancePicker` in Einstellungen und Player-Sheet | M |
| P2 | S-P2, E2 | `resetAppearance()`; Umfang des Resets im Player | S |
| P2 | S-F3, E3 | Wiederherstellen ohne `settings`-Block überschreibt nichts | M |
| P2 | E1 | Sync-Hinweis passend zur Offset-Richtung | S |
| P3 | P-E11 | `fontSizePx` umbenennen, Verhältnis pro Titel / global | S |
| P3 | — | Undo-Warteschlange bei schnellen Löschungen; Weiterlesen-Folge in der Gruppe markieren | M |
