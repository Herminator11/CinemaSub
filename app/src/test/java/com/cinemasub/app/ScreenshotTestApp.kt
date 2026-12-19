package com.cinemasub.app

import android.app.Application

/**
 * Leere Application für Screenshot-Tests. Die echte [CinemaSubApp] startet Koin mit den NextPlayer-Modulen
 * und baut die Datenbank; im Test soll nichts davon laufen.
 */
class ScreenshotTestApp : Application()
