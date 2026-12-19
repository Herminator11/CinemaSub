package com.cinemasub.app

import android.content.Context
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.net.Uri
import android.os.Looper
import androidx.activity.ComponentActivity
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.room.Room
import coil3.ColorImage
import coil3.ImageLoader
import coil3.SingletonImageLoader
import coil3.annotation.DelicateCoilApi
import coil3.annotation.ExperimentalCoilApi
import coil3.test.FakeImageLoaderEngine
import com.cinemasub.app.data.AppDatabase
import com.cinemasub.app.data.SettingsRepository
import com.cinemasub.app.data.SubtitleRepository
import com.cinemasub.app.data.TmdbClient
import com.cinemasub.app.ui.CinemaTheme
import com.cinemasub.app.ui.FindSubtitlesScreen
import com.cinemasub.app.ui.FindSubtitlesViewModel
import com.cinemasub.app.ui.HomeScreen
import com.cinemasub.app.ui.HomeViewModel
import com.cinemasub.app.ui.PlayerScreen
import com.cinemasub.app.ui.PlayerViewModel
import com.cinemasub.app.ui.SettingsScreen
import com.cinemasub.app.ui.SettingsViewModel
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.captureScreenRoboImage
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.ExternalResource
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.io.IOException
import java.net.InetSocketAddress
import java.net.Proxy
import java.net.ProxySelector
import java.net.SocketAddress
import java.net.URI

/**
 * Rendert die heutigen Screens auf der JVM (Robolectric + Roborazzi) und speichert sie als PNG.
 * Zielordner: System-Property "screenshots.dir" (Gradle: -Pscreenshots.dir=…), sonst app/build/screenshots.
 * Die Dateinamen sind in jedem Stand gleich ("<zustand>-<hoch|quer>.png"), damit A und B vergleichbar sind.
 *
 * Kein Netzwerk: Alle Testdaten gelten als "geprüft" (kein TMDB-Abgleich beim Start), Poster liefert eine Coil-Fake-Engine,
 * und ein ProxySelector meldet jeden Verbindungsversuch, der den Test fehlschlagen lässt.
 */
@OptIn(ExperimentalRoborazziApi::class, ExperimentalCoilApi::class, DelicateCoilApi::class)
@RunWith(ParameterizedRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], application = ScreenshotTestApp::class)
class ScreenshotTest(private val device: String, private val qualifiers: String) {

    companion object {
        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = "{0}")
        fun devices() = listOf(
            arrayOf("hoch", "de-rDE-w411dp-h891dp-port-xhdpi"),
            arrayOf("quer", "de-rDE-w891dp-h411dp-land-xhdpi"),
        )

        private val POSTER_COLORS = listOf(0xFF2B3A55.toInt(), 0xFF4A3B52.toInt(), 0xFF2F4A44.toInt(), 0xFF55473A.toInt())
    }

    @get:Rule(order = 0)
    val screenSize = object : ExternalResource() {
        override fun before() = RuntimeEnvironment.setQualifiers(qualifiers)
    }

    @get:Rule(order = 1)
    val rule = createAndroidComposeRule<ComponentActivity>()

    private lateinit var db: AppDatabase
    private lateinit var repo: SubtitleRepository
    private val connectionAttempts = mutableListOf<String>()
    private var previousProxySelector: ProxySelector? = null

    @Before
    fun setUp() {
        previousProxySelector = ProxySelector.getDefault()
        ProxySelector.setDefault(object : ProxySelector() {
            override fun select(uri: URI?): List<Proxy> {
                connectionAttempts += uri.toString()
                return listOf(Proxy.NO_PROXY)
            }
            override fun connectFailed(uri: URI?, sa: SocketAddress?, ioe: IOException?) {}
        })

        val context: Context = RuntimeEnvironment.getApplication()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).allowMainThreadQueries().build()
        repo = SubtitleRepository(context, db.subtitleFileDao(), SettingsRepository(context))
        shadowOf(context.contentResolver).registerInputStreamSupplier(Uri.parse(ScreenshotFixtures.SRT_URI)) {
            ScreenshotFixtures.SRT.byteInputStream()
        }
        installFakePosters(context)
        // Die App setzt den Fensterhintergrund über ihr Theme auf Schwarz
        rule.runOnUiThread { rule.activity.window.setBackgroundDrawable(ColorDrawable(Color.BLACK)) }
        rule.mainClock.autoAdvance = false
    }

    @After
    fun tearDown() {
        db.close()
        ProxySelector.setDefault(previousProxySelector)
        assertTrue("Unerlaubter Netzwerkzugriff im Screenshot-Test: $connectionAttempts", connectionAttempts.isEmpty())
    }

    /** Jedes Poster ist eine einfarbige Fläche (Farbe nach Pfad), damit Karten deterministisch und ohne Netzwerk erscheinen. */
    private fun installFakePosters(context: Context) {
        val engine = FakeImageLoaderEngine.Builder().apply {
            ScreenshotFixtures.files.mapNotNull { it.posterPath }.distinct().sorted().forEachIndexed { i, path ->
                intercept("${TmdbClient.IMAGE_BASE}$path", ColorImage(POSTER_COLORS[i % POSTER_COLORS.size], 300, 450))
            }
            default(ColorImage(POSTER_COLORS[0], 300, 450))
        }.build()
        SingletonImageLoader.setUnsafe(ImageLoader.Builder(context).components { add(engine) }.build())
    }

    private fun seed() = runBlocking { ScreenshotFixtures.files.forEach { db.subtitleFileDao().insert(it) } }

    private fun showHome() = rule.setContent {
        CinemaTheme { HomeScreen(viewModel(factory = HomeViewModel.Factory(repo)), onOpen = {}, onFind = {}, onSettings = {}) }
    }

    private fun showFind() = rule.setContent {
        CinemaTheme { FindSubtitlesScreen(viewModel(factory = FindSubtitlesViewModel.Factory(repo)), onBack = {}, onOpen = {}) }
    }

    private fun showSettings() = rule.setContent {
        CinemaTheme { SettingsScreen(viewModel(factory = SettingsViewModel.Factory(repo)), onBack = {}) }
    }

    private fun showPlayer(id: String) = rule.setContent {
        CinemaTheme { PlayerScreen(viewModel(key = id, factory = PlayerViewModel.Factory(repo, id)), onExit = {}) }
    }

    private fun labelled(label: String): SemanticsMatcher = hasText(label) or hasContentDescription(label)

    private fun exists(matcher: SemanticsMatcher) =
        rule.onAllNodes(matcher, useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty()

    /** Lässt Hintergrundarbeit (Room, Datei lesen) und die Compose-Uhr laufen, bis die Bedingung gilt. */
    private fun settle(until: () -> Boolean) {
        val deadline = System.currentTimeMillis() + 15_000
        while (true) {
            shadowOf(Looper.getMainLooper()).idle()
            rule.mainClock.advanceTimeByFrame()
            if (until()) break
            check(System.currentTimeMillis() < deadline) { "Zustand wurde nicht erreicht" }
            Thread.sleep(20)
        }
        advance(600)
    }

    /**
     * Zustandsänderungen werden über den Main-Looper an Compose gemeldet. Deshalb in Einzelbildern
     * vorrücken und den Looper vor jedem Bild abarbeiten, sonst wird nicht neu gezeichnet.
     */
    private fun advance(ms: Long) {
        repeat((ms / 16).toInt().coerceAtLeast(1)) {
            shadowOf(Looper.getMainLooper()).idle()
            rule.mainClock.advanceTimeByFrame()
        }
        shadowOf(Looper.getMainLooper()).idle()
    }

    private fun capture(state: String) {
        val dir = File(System.getProperty("screenshots.dir") ?: "build/screenshots").apply { mkdirs() }
        captureScreenRoboImage(File(dir, "$state-$device.png").path)
    }

    /**
     * Wischt die Liste nach oben, bis der Eintrag sichtbar ist (im Querformat liegen Karten außerhalb).
     * performScrollToNode wartet auf die Compose-Uhr und hängt bei abgeschaltetem autoAdvance, deshalb per Touch.
     */
    private fun scrollTo(matcher: SemanticsMatcher) {
        val list = hasScrollToIndexAction() and SemanticsMatcher.keyIsDefined(SemanticsProperties.VerticalScrollAxisRange)
        var tries = 0
        while (!exists(matcher)) {
            check(++tries <= 8) { "Eintrag nicht erreichbar" }
            rule.onNode(list).performTouchInput { swipeUp(startY = bottom * 0.8f, endY = top + height * 0.2f, durationMillis = 200) }
            advance(800)
        }
        advance(300)
    }

    private fun showHomeWithList() {
        seed()
        showHome()
        settle { exists(hasText("Mein Nachbar Totoro", substring = true)) }
    }

    // --- Home ---

    @Test
    fun homeEmpty() {
        showHome()
        advance(600)
        capture("home-leer")
    }

    @Test
    fun homeList() {
        showHomeWithList()
        capture("home-liste")
    }

    @Test
    fun homeSeriesExpanded() {
        showHomeWithList()
        val series = hasText(ScreenshotFixtures.SERIES_TITLE, substring = true)
        scrollTo(series)
        rule.onNode(series).performClick()
        advance(600)
        scrollTo(hasText("Ankunft", substring = true)) // Folgen liegen im Querformat unter dem Bildrand
        capture("home-serie-offen")
    }

    @Test
    fun homeMenu() {
        showHomeWithList()
        val card = hasText("Chihiros Reise ins Zauberland", substring = true)
        scrollTo(card)
        rule.onNode(card).performTouchInput { longClick() }
        settle { exists(hasText("Aus Liste entfernen")) }
        capture("home-menue")
    }

    // --- Suche und Einstellungen ---

    @Test
    fun find() {
        showFind()
        settle { exists(hasText("UNTERTITEL FINDEN")) }
        capture("suche-start")
    }

    @Test
    fun settings() {
        showSettings()
        settle { exists(hasText("EINSTELLUNGEN")) }
        capture("einstellungen")
    }

    // --- Player ---

    @Test
    fun playerControls() {
        seed()
        showPlayer(ScreenshotFixtures.RESUME_ID)
        settle { exists(labelled("Sync")) }
        capture("player-steuerung")
    }

    @Test
    fun playerReading() {
        seed()
        showPlayer(ScreenshotFixtures.RESUME_ID)
        settle { exists(labelled("Sync")) }
        advance(5_000) // Steuerung blendet sich nach 4 s aus
        capture("player-lesen")
    }

    @Test
    fun playerSync() {
        seed()
        showPlayer(ScreenshotFixtures.RESUME_ID)
        settle { exists(labelled("Sync")) }
        rule.onNode(labelled("Sync")).performClick()
        settle { exists(hasText("SYNCHRONISATION")) }
        advance(1_000)
        capture("player-sync")
    }

    @Test
    fun playerSpeed() {
        seed()
        showPlayer(ScreenshotFixtures.RESUME_ID)
        settle { exists(labelled("Sync")) }
        rule.onNode(labelled("1×")).performClick()
        settle { exists(hasText("Wiedergabegeschwindigkeit")) }
        advance(1_000)
        capture("player-tempo")
    }

    @Test
    fun playerLocked() {
        seed()
        showPlayer(ScreenshotFixtures.RESUME_ID)
        settle { exists(labelled("Sperren")) }
        rule.onNode(labelled("Sperren")).performClick()
        advance(600)
        rule.onRoot().performTouchInput { click(center) } // Tippen zeigt den Entsperr-Hinweis
        settle { exists(hasText("Gesperrt", substring = true)) }
        capture("player-gesperrt")
    }

    @Test
    fun playerError() {
        // Eintrag existiert, die Datei dahinter nicht: "nicht lesbare Datei"
        runBlocking {
            db.subtitleFileDao().insert(ScreenshotFixtures.files.first { it.id == "chihiro" })
        }
        showPlayer("chihiro")
        settle { exists(hasText("Datei kann nicht gelesen werden", substring = true)) }
        capture("player-fehler")
    }
}
