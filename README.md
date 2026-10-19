# CinemaSub

An Android app that shows subtitles on your phone during a cinema screening, for watching films in the original language. Load a subtitle file, start a timer when the film begins, and the subtitles follow along. The display can be dimmed and locked so it does not disturb others.

Features include a library with search, sorting and filters, series grouped into expandable cards, subtitle search through [SubDL](https://subdl.com/) with TMDB posters and episode titles, a floating subtitle window with a "film starts in" timer, resuming after the app was closed, adjustable subtitle appearance, backup and restore, and a video player for local files.

## Based on Next Player

The video player is based on [Next Player](https://github.com/anilbeesetti/NextPlayer) by Anil Beesetti, which is licensed under the GPL-3.0. Because of that, CinemaSub as a whole is distributed under the **GPL-3.0**, see [LICENSE](LICENSE) and [LICENSE-NextPlayer-GPL3](LICENSE-NextPlayer-GPL3).

## Stack

Kotlin, Jetpack Compose, Room, Media3, TMDB, SubDL.

## Build

1. Get free API keys from TMDB and SubDL.
2. Add them to `local.properties` in the project root (this file is not committed):

   ```properties
   TMDB_API_KEY=your_tmdb_key
   SUBDL_API_KEY=your_subdl_key
   ```

3. Open the project in Android Studio and run the `app` configuration.

This product uses the TMDB API but is not endorsed or certified by TMDB.
