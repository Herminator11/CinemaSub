# Gerätetest 20.12.2026 (nach Phase 5)

Gerät: Samsung SM-S931B, Android 17. Getestet wurde nur „CinemaSub Dev“ (`com.cinemasub.app.dev`, per `./gradlew installDebug`). Die echte App blieb unberührt. Backup vorher: `cinemasub-sicherung-2026-12-20.zip` auf dem Handy, Kopie unter `~/CinemaSub-Backups/`. Gesteuert per adb, ohne TalkBack.

## Bestanden

| Bereich | Ergebnis |
| --- | --- |
| Kaltstart (Koin) | ohne Absturz, 641 ms bis zur Anzeige, Leerzustand korrekt |
| Suche mit echten Keys | TMDB-Treffer mit Poster, SubDL-Liste, Sprach-Chips, Download, Snackbar dunkel mit „Öffnen“ |
| Navigation | Zurück: Untertitelliste → Trefferliste → Home; Player aus der Suche → Zurück landet auf Home |
| Player | Play in Cyan, Untertitel bleibt beim Ein-/Ausblenden der Steuerung an seinem Platz, Text erscheint (Interstellar 11:12) |
| Drehen | Position bleibt, Sheet Tempo/Sync öffnet quer, Zurück schließt zuerst das Sheet |
| Sperren | Tipp zeigt nur Schloss und Hinweis, kurzer Tipp entsperrt nicht, 1,5 s Halten entsperrt |
| Doppeltippen | springt 5 s vor |
| Prozess-Tod (`am kill` im Hintergrund) | Player und Position kommen zurück, Zurück führt auf Home, Weiterlesen-Kachel stimmt |
| Bild-im-Bild (Android 12+) | öffnet bei laufender Uhr von selbst (16:9), nicht bei Pause und nicht nach Verlassen des Players; Play/Pause im Fenster wirkt und setzt Auto-Enter zurück; Vergrößern ohne Absturz |
| Wechsel A → Bibliothek → B | Fenster gehört B, Umschalten trifft B; B pausiert → kein Fenster |
| Abstürze | keine im Crash-Log |

## Gefunden und behoben

1. **Bibliothek blieb nach Prozess-Tod quer** (`b8dd3b6`): Der Player merkte sich als „Ausrichtung von vorher“ das von Android wiederhergestellte Querformat. Der Wert liegt jetzt in `rememberSaveable`. Auf dem Gerät geprüft: danach fordert die App wieder `UNSPECIFIED` an.
2. **FAB „Untertitel finden“ ohne TalkBack-Namen** (`2ae021c`): Material 3 1.5.0-alpha15 setzt im `ExtendedFloatingActionButton` `ClearAndSetSemantics` um den Text. Die Beschriftung hängt jetzt am Symbol; Test in `HomeScreenshotTest.homeList`. Auf dem Gerät: kein unbeschrifteter Knopf mehr (uiautomator NAF = 0).

## Nachträglich behoben (`22379f6`)

1. **Sync-Knopf im Querformat abgeschnitten**: Die Chip-Gruppen links und rechts bekamen gleiche Hälften der Zeile; links stehen aber drei Chips. Jetzt nimmt jede Gruppe ihre eigene Breite, unter 680 dp werden Drehen und Sperren zu Symbolknöpfen. Auf dem Gerät geprüft: alle Chips vollständig.
2. **FAB überdeckte quer die Karte**: Im Querformat passt die Liste ohne Scrollen auf den Schirm, der untere Abstand griff nicht. Dort schrumpft der FAB jetzt zum Symbol, und die Karten lassen rechts seine Spalte frei. Geprüft im Screenshot `home-liste-quer.png`; am Gerät noch nicht, weil die Bibliothek nur per Sensor quer geht.

## Nicht per adb prüfbar (bitte von Hand)

- TalkBack: Vorlesen, Entsperren per Doppeltippen, Steuerung blendet nicht aus
- Wischen für Helligkeit, Halten für 2×, Wiederholen bei gedrücktem ±-Knopf
- Import einer .srt über die Dateiauswahl mit Snackbar
- Bild-im-Bild unter Android 12 (kein Gerät)

Hinweis für spätere adb-Tests: Die Player-Steuerung blendet sich nach wenigen Sekunden aus. Ein Tipp nach einer Pause blendet sie dann nur ein; vor jedem Tipp den Zustand prüfen. `uiautomator dump` direkt vor einem Tipp kann ihn verschlucken.

## Nachtest Phase 6 (nur Neues)

Backup vorher: `cinemasub-sicherung-2026-12-20 (1).zip` aus der echten App (10:17), Kopie unter `~/CinemaSub-Backups/`.

- Tab „Darstellung“: Farbe und Größe wirken sofort auf den echten Untertitel; „Darstellung zurücksetzen“ bringt Farbe und Titelgröße (40) zurück (E2). Querformat: Sheet scrollt, Untertitel bleibt sichtbar.
- **Behoben:** „Darstellung“ brach im Hochformat (411 dp) in zwei Zeilen um. Die Tabs nutzen jetzt den Inhalt-Parameter ohne 16 dp Innenabstand; auf dem Gerät geprüft.

## Dateifunktionen (nur Neues)

- Poster-Zuordnung: `gibberish.srt` → Film „Gibberish“ (2025), Zufallsname → kein Titel. Die Datei enthält keinen Titel; Zuordnung bleibt namensabhängig, Korrektur jetzt über die Snackbar.
- „Öffnen mit“ von außen: CinemaSub Dev erscheint für .srt (MediaStore meldet `application/x-subrip`). Import einer frischen Datei → Snackbar „Kein passender Titel gefunden · Titel suchen“; dieselbe Datei erneut → kein Duplikat.
- Dateidetails: Ort, Größe (45,4 kB), 639 Einträge, Länge 00:31:14, Datum stimmen; „Öffnen mit…“ öffnet die Systemauswahl (FileProvider für Kopien).
- **Behoben:** CinemaSub bot sich in der eigenen Auswahl selbst an (jetzt ausgeschlossen); Ort „App-Speicher (heruntergeladen)“ heißt jetzt „App-Speicher (Kopie in CinemaSub)“, weil dort auch Kopien aus „Öffnen mit“ liegen.
- Haptik bei Halten für 2× nur von Hand prüfbar.
