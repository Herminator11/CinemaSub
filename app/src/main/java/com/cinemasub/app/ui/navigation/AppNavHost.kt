package com.cinemasub.app.ui.navigation

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.lifecycle.Lifecycle
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.cinemasub.app.ui.home.HomeScreen
import com.cinemasub.app.ui.home.HomeViewModel
import com.cinemasub.app.ui.player.PlayerScreen
import com.cinemasub.app.ui.player.PlayerViewModel
import com.cinemasub.app.ui.search.FindSubtitlesScreen
import com.cinemasub.app.ui.search.FindSubtitlesViewModel
import com.cinemasub.app.ui.settings.SettingsScreen
import com.cinemasub.app.ui.settings.SettingsViewModel
import com.cinemasub.app.IncomingFiles
import kotlinx.coroutines.flow.filterNotNull
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel

/**
 * Kurzes Überblenden statt der 700-ms-Standardübergänge: keine Bewegung im Bild (Kino-Regel), aber kein harter
 * Schnitt zwischen Bibliothek und schwarzem Player.
 */
private const val FADE_MS = 150

/**
 * Navigationsgraph der App. ViewModels kommen über Koin (`koinViewModel`) und leben im Scope ihres Back-Stack-Eintrags;
 * der Player liest seine Datei-ID selbst aus der Route (siehe `AppModule`).
 * Die BackHandler der Screens liegen unter dem NavHost und haben deshalb Vorrang vor dem Zurück der Navigation.
 */
@Composable
fun AppNavHost(navController: NavHostController = rememberNavController(), incoming: IncomingFiles = koinInject()) {
    // „Öffnen mit“/„Teilen“: zur Bibliothek wechseln (auch aus dem Player); dort wird importiert
    LaunchedEffect(navController, incoming) {
        incoming.pending.filterNotNull().collect { navController.backToHome() }
    }
    NavHost(
        navController = navController,
        startDestination = Home,
        enterTransition = { fadeIn(tween(FADE_MS)) },
        exitTransition = { fadeOut(tween(FADE_MS)) },
        popEnterTransition = { fadeIn(tween(FADE_MS)) },
        popExitTransition = { fadeOut(tween(FADE_MS)) },
        sizeTransform = null,
    ) {
        composable<Home> { entry ->
            val vm: HomeViewModel = koinViewModel()
            LaunchedEffect(vm, incoming) {
                incoming.pending.filterNotNull().collect { uri -> if (incoming.consume(uri)) vm.import(uri) }
            }
            HomeScreen(
                vm,
                onOpen = { id -> if (entry.isResumed()) navController.openPlayer(id) },
                onFind = { if (entry.isResumed()) navController.openSearch() },
                onSettings = { if (entry.isResumed()) navController.openSettings() },
            )
        }
        composable<Search> { entry ->
            val vm: FindSubtitlesViewModel = koinViewModel()
            FindSubtitlesScreen(
                vm,
                onBack = navController::backToHome,
                onOpen = { id -> if (entry.isResumed()) navController.openPlayerFromSearch(id) },
            )
        }
        composable<Settings> {
            val vm: SettingsViewModel = koinViewModel()
            SettingsScreen(vm, onBack = navController::backToHome)
        }
        composable<Player> {
            val vm: PlayerViewModel = koinViewModel()
            // Stabile Lambda: PlayerScreen merkt sich seine Aktionen mit onExit als Schlüssel
            val onExit = remember(navController) { { navController.backToHome() } }
            PlayerScreen(vm, onExit = onExit)
        }
    }
}

/** Nur der sichtbare, fertig eingeblendete Eintrag navigiert weiter: Ein zweiter Tipp während des Übergangs verpufft. */
private fun NavBackStackEntry.isResumed() = lifecycle.currentState == Lifecycle.State.RESUMED
