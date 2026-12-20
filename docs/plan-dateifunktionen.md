# Plan: Dateifunktionen und Haptik (20.12.2026)

Auf dem Overhaul-Branch `design-overhaul/2026-12-19`, nach Phase 6. Wünsche aus dem eigenen Test des Nutzers.

## Befunde vorab (Gerät, Dev-Build)

- **Poster-Zuordnung hängt am Dateinamen.** `gibberish.srt` wurde zum Film „Gibberish“ (2025), ein Zufallsname wie `skljaslkhghwaha1.srt` bleibt ohne Titel und Poster (nur Dateiname). Die Datei selbst enthält keinen Titel, nur Dialog und Sprecher (CARMY, RICHIE …); daraus lässt sich der Titel nicht verlässlich ableiten (TMDB kennt keine Suche nach Dialog oder Rollennamen).
- **„Öffnen mit → CinemaSub“ geht heute nicht.** Das Manifest hat nur den Launcher-Filter, keinen `VIEW`-Filter für Untertiteldateien.
- **Halten für 2×** gibt keine Haptik.

## Aufgaben

| # | Agent / Worktree | Inhalt |
| --- | --- | --- |
| A | `-details` | Menüpunkt „Dateidetails“ im Karten-Menü → Sheet mit Name, Speicherort, Größe, Format, Sprache, Anzahl Untertitel, Länge, hinzugefügt am, zugeordneter Titel; Knopf „Öffnen mit…“ (System-Auswahl, `FileProvider` für heruntergeladene Dateien) |
| B | `-openwith` | CinemaSub als Ziel für „Öffnen mit“ (und „Teilen“) bei .srt/.vtt; Import ohne dauerhafte SAF-Berechtigung kopiert die Datei in den App-Speicher; Haptik beim Start von Halten für 2× |
| C | `-openwith` (mit B) | Snackbar „Als ‚X‘ erkannt · Ändern“ bzw. „Kein passender Titel gefunden · Titel suchen“ nach dem Import; öffnet die manuelle Titelsuche. Vom Nutzer nach HTML-Entwurf freigegeben. |

## Leitplanken

- Keine Room-Schemaänderung nötig; falls doch: echte `Migration` und Test.
- A und B ändern beide das Manifest (A: Provider, B: Intent-Filter); beim Zusammenführen löse ich das. A fasst `Repository.import` nicht an.
- Nur die Hauptsitzung berührt das Handy. Gerätetest danach nur für das Neue: Details-Sheet, „Öffnen mit“ in beide Richtungen, Haptik.
