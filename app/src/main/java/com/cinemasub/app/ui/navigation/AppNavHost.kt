package com.cinemasub.app.ui.navigation

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.cinemasub.app.data.SubtitleRepository
import com.cinemasub.app.ui.home.HomeScreen
import com.cinemasub.app.ui.home.HomeViewModel
import com.cinemasub.app.ui.player.PlayerScreen
import com.cinemasub.app.ui.player.PlayerViewModel
import com.cinemasub.app.ui.search.FindSubtitlesScreen
import com.cinemasub.app.ui.search.FindSubtitlesViewModel
import com.cinemasub.app.ui.settings.SettingsScreen
import com.cinemasub.app.ui.settings.SettingsViewModel

/**
 * Kurzes Überblenden statt der 700-ms-Standardübergänge: keine Bewegung im Bild (Kino-Regel), aber kein harter
 * Schnitt zwischen Bibliothek und schwarzem Player.
 */
private const val FADE_MS = 150

/**
 * Navigationsgraph der App. ViewModels leben im Scope ihres Back-Stack-Eintrags (bis Phase 5b über die Factories).
 * Die BackHandler der Screens liegen unter dem NavHost und haben deshalb Vorrang vor dem Zurück der Navigation.
 */
@Composable
fun AppNavHost(repo: SubtitleRepository, navController: NavHostController = rememberNavController()) {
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
            val vm: HomeViewModel = viewModel(factory = HomeViewModel.Factory(repo))
            HomeScreen(
                vm,
                onOpen = { id -> if (entry.isResumed()) navController.openPlayer(id) },
                onFind = { if (entry.isResumed()) navController.openSearch() },
                onSettings = { if (entry.isResumed()) navController.openSettings() },
            )
        }
        composable<Search> { entry ->
            val vm: FindSubtitlesViewModel = viewModel(factory = FindSubtitlesViewModel.Factory(repo))
            FindSubtitlesScreen(
                vm,
                onBack = navController::backToHome,
                onOpen = { id -> if (entry.isResumed()) navController.openPlayerFromSearch(id) },
            )
        }
        composable<Settings> {
            val vm: SettingsViewModel = viewModel(factory = SettingsViewModel.Factory(repo))
            SettingsScreen(vm, onBack = navController::backToHome)
        }
        composable<Player> { entry ->
            val id = entry.toRoute<Player>().id
            val vm: PlayerViewModel = viewModel(factory = PlayerViewModel.Factory(repo, id))
            // Stabile Lambda: PlayerScreen merkt sich seine Aktionen mit onExit als Schlüssel
            val onExit = remember(navController) { { navController.backToHome() } }
            PlayerScreen(vm, onExit = onExit)
        }
    }
}

/** Nur der sichtbare, fertig eingeblendete Eintrag navigiert weiter: Ein zweiter Tipp während des Übergangs verpufft. */
private fun NavBackStackEntry.isResumed() = lifecycle.currentState == Lifecycle.State.RESUMED
