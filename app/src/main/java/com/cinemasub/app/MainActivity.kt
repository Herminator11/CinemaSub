package com.cinemasub.app

import android.content.Intent
import android.content.res.Configuration
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.CompositionLocalProvider
import com.cinemasub.app.ui.CinemaTheme
import com.cinemasub.app.ui.navigation.AppNavHost
import com.cinemasub.app.ui.player.ActivityPipWindow
import com.cinemasub.app.ui.player.LocalPipController
import com.cinemasub.app.ui.player.PipController
import org.koin.android.ext.android.inject

class MainActivity : ComponentActivity() {
    /** Bild-in-Bild gehört zu dieser Activity: neu je Instanz, nur hier und in ihrer Composition referenziert. */
    private val pip = PipController(ActivityPipWindow(this))

    /** „Öffnen mit“/„Teilen“: Die Bibliothek holt die Datei hier ab (siehe [IncomingFiles]). */
    private val incoming: IncomingFiles by inject()

    private fun receive(intent: Intent?) {
        IncomingSubtitleIntent.uriOf(intent)?.let(incoming::offer)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        receive(intent)
    }

    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        pip.onUserLeaveHint()
    }

    @Suppress("OVERRIDE_DEPRECATION")
    override fun onPictureInPictureModeChanged(isInPictureInPictureMode: Boolean, newConfig: Configuration) {
        super.onPictureInPictureModeChanged(isInPictureInPictureMode, newConfig)
        pip.onPictureInPictureModeChanged(isInPictureInPictureMode)
    }

    override fun onResume() {
        super.onResume()
        pip.onResume(isInPictureInPictureMode)
    }

    override fun onDestroy() {
        pip.onDestroy()
        super.onDestroy()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Nur beim ersten Start: Nach Neuaufbau (Prozess-Tod) wäre der Intent schon verarbeitet
        if (savedInstanceState == null) receive(intent)
        // Systemleisten immer mit hellen Symbolen, unabhängig vom System-Theme (die App ist nur dunkel)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        setContent {
            CompositionLocalProvider(LocalPipController provides pip) {
                CinemaTheme { AppNavHost() }
            }
        }
    }
}
