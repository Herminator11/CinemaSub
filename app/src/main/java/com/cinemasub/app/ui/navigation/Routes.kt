package com.cinemasub.app.ui.navigation

import androidx.navigation.NavController
import androidx.navigation.NavOptionsBuilder
import kotlinx.serialization.Serializable

/** Ziele der App. Navigation speichert den Back-Stack mit diesen Routen über Drehung und Prozess-Tod hinweg. */
@Serializable data object Home

@Serializable data object Search

@Serializable data object Settings

/** Kino-Ansicht für die Untertiteldatei mit dieser ID. */
@Serializable data class Player(val id: String)

/*
 * Übergänge zwischen den Zielen. Home liegt immer unten im Stack; jedes andere Ziel liegt höchstens einmal darüber.
 * launchSingleTop verhindert doppelte Einträge bei schnellem Doppeltippen.
 */

private val singleTop: NavOptionsBuilder.() -> Unit = { launchSingleTop = true }

fun NavController.openSearch() = navigate(Search, singleTop)

fun NavController.openSettings() = navigate(Settings, singleTop)

fun NavController.openPlayer(id: String) = navigate(Player(id), singleTop)

/** Aus der Suche in den Player: Die Suche verlässt den Stack, Zurück aus dem Player führt auf Home. */
fun NavController.openPlayerFromSearch(id: String) = navigate(Player(id)) {
    popUpTo<Home>()
    launchSingleTop = true
}

/** Zurück auf Home. Mehrfach aufgerufen (Doppeltipp) bleibt es bei Home; Home selbst wird nie entfernt. */
fun NavController.backToHome() {
    popBackStack<Home>(inclusive = false)
}
