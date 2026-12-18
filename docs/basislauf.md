# Basislauf vor dem Umbau (Phase 0)

Stand: 2026-12-19, Branch `design-overhaul/2026-12-19`, Code-Stand `main` @ `3050394` (vor der Einführung des `.dev`-Suffixes).
Maschine: macOS, Gradle 9.3.1, AGP 9.1.0, Kotlin 2.3.10.

| Prüfung | Befehl | Ergebnis |
| --- | --- | --- |
| Build | `./gradlew assembleDebug` | grün |
| Unit-Tests | `./gradlew :app:testDebugUnitTest` | grün, 61 Tests, 0 Fehler, 0 übersprungen |
| Lint | `./gradlew :app:lintDebug` | **rot: 2 Fehler, 65 Warnungen** (Lauf ca. 6 min) |

## Lint-Fehler (bestanden schon vor dem Umbau)

1. `PlayerScreen.kt:107` – `ContextCastToActivity`: `LocalContext.current as Activity`, empfohlen ist `LocalActivity`. Gehört zum Player-Umbau (Phase 4) bzw. zum Kapseln von `Pip` (Phase 5c).
2. `SubtitleParser.kt:50` – `ByteOrderMark`: Das BOM steht als Zeichen-Literal in `removePrefix("\uFEFF")`. Lösung: Escape `"\uFEFF"` statt des unsichtbaren Zeichens. Verhalten bleibt gleich.

## Lint-Warnungen nach Art

| Anzahl | Art |
| --- | --- |
| 21 | `GradleDependency` |
| 19 | `NewerVersionAvailable` |
| 12 | `UseTomlInstead` (u. a. Room hart `2.8.4` in `app/build.gradle.kts`, Katalog hat `2.8.5`) |
| 5 | `UseKtx` |
| 3 | `AndroidGradlePluginVersion` |
| 1 | `PictureInPictureIssue` |
| 1 | `MonochromeLauncherIcon` |

Vollständiger Bericht nach jedem Lauf: `app/build/reports/lint-results-debug.html`.

## Nach dem `.dev`-Suffix

`./gradlew assembleDebug :app:testDebugUnitTest` erneut grün. Debug-APK: Paket `com.cinemasub.app.dev`, `versionName` `1.0-dev`, Name „CinemaSub Dev". Release bleibt `com.cinemasub.app`.
