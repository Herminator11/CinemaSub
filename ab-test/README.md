# A/B-Screenshots

`screenshots/a/` enthält den Vorher-Stand (Design vor dem Umbau, Basis: `design-overhaul/2026-12-19`). Die Bilder entstehen auf der JVM (Robolectric + Roborazzi), ein Emulator oder Gerät ist nicht nötig. Es gibt keine Netzwerkzugriffe; Poster sind einfarbige Platzhalter.

Neu rendern (Zielordner frei wählbar, z. B. `b` für den Nachher-Stand):

```
./gradlew :app:testDebugUnitTest --tests "*ScreenshotTest*" -Pscreenshots.dir="$PWD/ab-test/screenshots/b"
```

Ohne `-Pscreenshots.dir` landen die Bilder in `app/build/screenshots`. Dateinamen: `<zustand>-<hoch|quer>.png` (411×891 dp bzw. 891×411 dp, xhdpi). API-Keys braucht es nicht: Die Suche wird als zustandsloser `SearchScreen` mit festem Zustand gerendert.

Der Test nimmt nur auf (`roborazzi.test.record=true`) und vergleicht nichts; bestehende Bilder werden überschrieben. Der Vergleich A/B geschieht manuell bzw. über die spätere A/B-Seite.

Quelle: `app/src/test/java/com/cinemasub/app/ScreenshotTest.kt`, Testdaten in `ScreenshotFixtures.kt`.
