# CinemaSub – Testliste

Stand: `main` ab Commit `e06a9a5` (Folgentitel von TMDB).
Die Punkte sind nach Risiko geordnet: Zuerst kommt, was am ehesten Probleme macht und bisher nicht auf einem echten Gerät geprüft wurde.

**Vorher:** aktuelle Version über Android Studio installieren (Branch `main`). Für Abschnitt 3 und 4 braucht das Handy Internet.

**Wenn etwas anders ist:** Nummer des Punkts notieren und kurz aufschreiben, was zu sehen war. Bei Abstürzen zusätzlich die Fehlermeldung aus dem Logcat (Android Studio → Registerkarte „Logcat“) sowie Gerät und Android-Version.

---

## 1. Schwebendes Fenster und Wiederherstellung

- [ ] 1.1 Titel in der Kino-Ansicht öffnen, Uhr starten (▶), Home-Taste drücken. **Erwartet:** kleines Fenster mit dem aktuellen Untertitel.
- [ ] 1.2 Im Fenster auf Pause und wieder auf Start tippen. **Erwartet:** Uhr stoppt und läuft weiter.
- [ ] 1.3 Auf das Fenster tippen. **Erwartet:** volle Ansicht kommt zurück, die Zeit stimmt.
- [ ] 1.4 Uhr pausieren, Home drücken. **Erwartet:** kein Fenster.
- [ ] 1.5 Kommt kein Fenster? Einstellungen → Apps → CinemaSub → „Bild-im-Bild“ erlauben, dann 1.1 wiederholen.
- [ ] 1.6 Uhr starten, App in der Übersicht wegwischen, etwa eine Minute warten, Titel neu öffnen. **Erwartet:** Uhr läuft an der richtigen Stelle weiter (nicht an der alten Position).

## 2. Timer „Film beginnt in …“

- [ ] 2.1 Titel öffnen, Chip **Timer** antippen, 5 Minuten wählen. **Erwartet:** großer Countdown, der Chip heißt „Timer aus“.
- [ ] 2.2 Mit Home wegwechseln, während der Countdown läuft. **Erwartet:** Fenster zeigt den Countdown.
- [ ] 2.3 Countdown ablaufen lassen. **Erwartet:** Uhr startet von selbst.
- [ ] 2.4 Neuen Timer starten und „Timer aus“ antippen. **Erwartet:** Countdown verschwindet.

## 3. Untertitel suchen (SubDL)

- [ ] 3.1 Startseite → **UNTERTITEL FINDEN** → „Inception“ eingeben. **Erwartet:** Treffer mit Poster.
- [ ] 3.2 Film wählen, Sprache Englisch. **Erwartet:** Liste mit Release-Namen.
- [ ] 3.3 Treffer antippen. **Erwartet:** Meldung „Hinzugefügt“ mit „Öffnen“; der Titel steht mit Poster in der Liste.
- [ ] 3.4 Serie suchen (z. B. „Breaking Bad“), Staffel 1, Folge 1, Sprache Deutsch. **Erwartet:** Treffer mit Folgenmarkierung.
- [ ] 3.5 „My Neighbor Totoro“ suchen. **Erwartet:** „Keine Untertitel gefunden“ (war beim Test so).

## 4. Serien und Folgentitel

- [ ] 4.1 Zwei Folgen derselben Serie hinzufügen. **Erwartet:** eine Serienkarte mit „2 FOLGEN“.
- [ ] 4.2 Karte antippen. **Erwartet:** Folgen klappen auf, sortiert, mit Folgentitel (z. B. „Der Einstieg“).
- [ ] 4.3 Lang auf die Serienkarte drücken. **Erwartet:** Menü mit „Alle Folgen zurücksetzen“ und „Alle Folgen entfernen“; nach dem Entfernen erscheint „Rückgängig“.
- [ ] 4.4 Einstellungen → Serien → Englisch. **Erwartet:** nach kurzer Zeit englische Titel („Pilot“).

## 5. Startseite

- [ ] 5.1 In einem Titel weiterlesen und zurückgehen. **Erwartet:** oben die Kachel „WEITERLESEN“ mit Position.
- [ ] 5.2 Lang auf die Kachel drücken. **Erwartet:** dasselbe Menü wie bei normalen Karten.
- [ ] 5.3 Lupe: nach einem Wort aus einem Titel suchen. **Erwartet:** Liste filtert beim Tippen, auch ohne Akzente.
- [ ] 5.4 Filter „Filme“, „Serien“, „Angefangen“, „Neu“ und verschiedene Sortierungen ausprobieren. **Erwartet:** Liste ändert sich passend, Zähler zeigt „x von y Titeln“.
- [ ] 5.5 Einen Titel zurücksetzen, einen anderen entfernen. **Erwartet:** unten „Rückgängig“, und es funktioniert.

## 6. Kino-Ansicht: Bedienung

- [ ] 6.1 Einmal auf den Bildschirm tippen. **Erwartet:** Bedienelemente erscheinen und verschwinden.
- [ ] 6.2 Doppeltippen links, rechts, Mitte. **Erwartet:** zurück, vor (weitere Tipps addieren sich, z. B. „+10 s“), Mitte = Play/Pause.
- [ ] 6.3 Finger gedrückt halten, **auch bei ausgeblendeten Bedienelementen**. **Erwartet:** Tempo-Boost („▶▶ 2×“), beim Loslassen zurück.
- [ ] 6.4 Waagerecht wischen; am linken Rand senkrecht wischen. **Erwartet:** Spulen bzw. Helligkeit.
- [ ] 6.5 **Sync** öffnen, Offset ändern. **Erwartet:** kein Absturz, alle Schriften gut lesbar, Panel in den App-Farben.
- [ ] 6.6 Tempo-Auswahl, **Drehen** und **Sperren** ausprobieren (Entsperren: Schloss 1 Sekunde halten).

## 7. Untertitel-Aussehen und Einstellungen

- [ ] 7.1 Einstellungen → **Untertitel-Aussehen**. **Erwartet:** Vorschau ändert sich bei Schriftart, Farbe (auch „Gedimmt“), Stärke, Rand und Position.
- [ ] 7.2 Titel öffnen. **Erwartet:** Untertitel im gewählten Aussehen (besonders „Kontur“ prüfen), ebenso im schwebenden Fenster.
- [ ] 7.3 Sprungwert auf 10 s und Halten-Tempo ändern. **Erwartet:** Doppeltippen, Tasten und Symbole passen sich an.
- [ ] 7.4 Wisch-Empfindlichkeit ändern. **Erwartet:** Spul-Wisch wird kürzer bzw. länger.

## 8. Sicherung

- [ ] 8.1 Einstellungen → **Sichern**, ZIP z. B. in Downloads speichern. **Erwartet:** Dialog „Sicherung erstellt“.
- [ ] 8.2 Einen Titel (oder alle) entfernen, **Wiederherstellen** wählen. **Erwartet:** Dialog mit Zahlen („x hinzugefügt …“), Titel sind mit Position und Poster zurück.
- [ ] 8.3 Wiederhergestellten Titel öffnen. **Erwartet:** Untertitel laden normal.
- [ ] 8.4 Abschnitt **Speicher** → „Aufräumen“. **Erwartet:** Meldung, nichts bricht ab.

## 9. Video mit NextPlayer-Player

- [ ] 9.1 Lang auf einen Titel drücken → **Mit Video abspielen** → Video wählen. **Erwartet:** NextPlayer-Overlay mit den Untertiteln.
- [ ] 9.2 Doppeltippen, Halten für 2× und Bild-in-Bild (Home-Taste während des Videos) prüfen.

---

## Notizen

(Hier Auffälligkeiten eintragen: Punkt, was zu sehen war.)
