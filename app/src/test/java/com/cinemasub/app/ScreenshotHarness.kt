package com.cinemasub.app

import android.content.Context
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.net.Uri
import android.os.Looper
import androidx.activity.ComponentActivity
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.remember
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onRoot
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
import com.cinemasub.app.data.FileDetailsReader
import com.cinemasub.app.data.SettingsRepository
import com.cinemasub.app.data.SubtitleRepository
import com.cinemasub.app.data.TmdbClient
import com.cinemasub.app.ui.CinemaTheme
import com.cinemasub.app.ui.home.HomeScreen
import com.cinemasub.app.ui.home.HomeViewModel
import com.cinemasub.app.ui.player.PlayerScreen
import com.cinemasub.app.ui.player.PlayerViewModel
import com.cinemasub.app.ui.search.FindState
import com.cinemasub.app.ui.search.SearchActions
import com.cinemasub.app.ui.search.SearchScreen
import com.cinemasub.app.ui.settings.SettingsScreen
import com.cinemasub.app.ui.settings.SettingsViewModel
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.captureScreenRoboImage
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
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
import java.util.TimeZone

/** Klartext-Beschriftungen, über die die Tests die Zustände herstellen. Ändert die UI einen Text, wird er nur hier angepasst. */
object Sel {
    const val SEARCH_TITLE = "UNTERTITEL FINDEN"
    const val SETTINGS_TITLE = "EINSTELLUNGEN"
    const val SYNC_CHIP = "Sync"
    const val SYNC_PANEL = "Offset zurücksetzen"
    const val SPEED_CHIP = "1×"
    const val SPEED_PANEL = "0.5×"
    const val APPEARANCE_TAB = "Darstellung"
    const val APPEARANCE_RESET = "Darstellung zurücksetzen"
    const val SETTINGS_APPEARANCE = "UNTERTITEL-AUSSEHEN"
    const val LOCK_CHIP = "Sperren"
    const val LOCKED_HINT = "Gesperrt"
    const val PLAYER_ERROR = "Datei kann nicht gelesen werden"
    const val MENU_LAST_ITEM = "Aus Liste entfernen"
    const val MENU_DETAILS = "Dateidetails"
    const val DETAILS_OPEN_WITH = "Öffnen mit…"
    const val DETAILS_UNREADABLE = "kann nicht mehr gelesen werden"
    const val MENU_CARD = "Chihiros Reise ins Zauberland"
    const val HOME_FIRST_CARD = "Mein Nachbar Totoro"
    const val HOME_EMPTY = "Noch keine Untertitel"
    const val HOME_FAB = "Untertitel finden"
    const val EPISODE = "Ankunft"
    const val ERROR_FILE_ID = "chihiro" // Eintrag ohne lesbare Datei dahinter
}

/**
 * Gemeinsame Basis der Screenshot-Tests: Robolectric + Roborazzi auf der JVM, hoch und quer.
 * Zielordner: System-Property "screenshots.dir" (Gradle: -Pscreenshots.dir=…), sonst app/build/screenshots.
 * Dateinamen: "<zustand>-<hoch|quer>.png", in jedem Stand gleich, damit A und B vergleichbar sind.
 *
 * Kein Netzwerk: Alle Testdaten gelten als "geprüft" (kein TMDB-Abgleich beim Start), Poster liefert eine Coil-Fake-Engine,
 * und ein ProxySelector leitet jeden Verbindungsversuch ins Leere (127.0.0.1:9) und lässt den Test danach fehlschlagen.
 */
@OptIn(ExperimentalRoborazziApi::class, ExperimentalCoilApi::class, DelicateCoilApi::class)
@RunWith(ParameterizedRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], application = ScreenshotTestApp::class)
abstract class ScreenshotHarness(private val device: String, private val qualifiers: String) {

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

    protected val landscape: Boolean get() = device == "quer"
    protected lateinit var db: AppDatabase
    protected lateinit var repo: SubtitleRepository
    private val connectionAttempts = mutableListOf<String>()
    private var previousProxySelector: ProxySelector? = null
    private var previousTimeZone: TimeZone? = null

    @Before
    fun setUp() {
        previousTimeZone = TimeZone.getDefault()
        TimeZone.setDefault(TimeZone.getTimeZone("UTC"))
        previousProxySelector = ProxySelector.getDefault()
        ProxySelector.setDefault(object : ProxySelector() {
            override fun select(uri: URI?): List<Proxy> {
                connectionAttempts += uri.toString()
                return listOf(Proxy(Proxy.Type.HTTP, InetSocketAddress("127.0.0.1", 9))) // Discard-Port: nichts verlässt den Rechner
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
        SingletonImageLoader.reset()
        ProxySelector.setDefault(previousProxySelector)
        TimeZone.setDefault(previousTimeZone)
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

    protected fun seed() = runBlocking { ScreenshotFixtures.files.forEach { db.subtitleFileDao().insert(it) } }

    // --- Screens ---

    protected fun showHome() = rule.setContent {
        CinemaTheme { HomeScreen(viewModel { HomeViewModel(repo, FileDetailsReader(RuntimeEnvironment.getApplication())) }, onOpen = {}, onFind = {}, onSettings = {}) }
    }

    /** Die Suche läuft über den zustandslosen [SearchScreen] mit festem Zustand (kein Netzwerk, keine API-Keys nötig). */
    protected fun showSearch(state: FindState = FindState(), configured: Boolean = true) = rule.setContent {
        CinemaTheme { SearchScreen(state, configured, remember { SnackbarHostState() }, SearchActions()) }
    }

    protected fun showSettings() = rule.setContent {
        CinemaTheme { SettingsScreen(viewModel { SettingsViewModel(repo) }, onBack = {}) }
    }

    protected fun showPlayer(id: String) = rule.setContent {
        CinemaTheme { PlayerScreen(viewModel(key = id) { PlayerViewModel(repo, id) }, onExit = {}) }
    }

    // --- Zeit, Suche, Aufnahme ---

    protected fun labelled(label: String): SemanticsMatcher = hasText(label) or hasContentDescription(label)

    protected fun exists(matcher: SemanticsMatcher) =
        rule.onAllNodes(matcher, useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty()

    /** Lässt Hintergrundarbeit (Room, Datei lesen) und die Compose-Uhr laufen, bis die Bedingung gilt. */
    protected fun settle(until: () -> Boolean) {
        val deadline = System.currentTimeMillis() + 30_000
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
    protected fun advance(ms: Long) {
        repeat((ms / 16).toInt().coerceAtLeast(1)) {
            shadowOf(Looper.getMainLooper()).idle()
            rule.mainClock.advanceTimeByFrame()
        }
        shadowOf(Looper.getMainLooper()).idle()
    }

    /**
     * Wischt die Liste nach oben, bis der Eintrag sichtbar ist (im Querformat liegen Karten außerhalb).
     * performScrollToNode wartet auf die Compose-Uhr und hängt bei abgeschaltetem autoAdvance, deshalb per Touch.
     */
    protected fun scrollTo(matcher: SemanticsMatcher) {
        val list = hasScrollToIndexAction() and SemanticsMatcher.keyIsDefined(SemanticsProperties.VerticalScrollAxisRange)
        var tries = 0
        while (!exists(matcher)) {
            check(++tries <= 8) { "Eintrag nicht erreichbar" }
            rule.onNode(list).performTouchInput { swipeUp(startY = bottom * 0.8f, endY = top + height * 0.2f, durationMillis = 200) }
            advance(800)
        }
        advance(300)
    }

    /**
     * Wischt eine `verticalScroll`-Fläche in kurzen Zügen nach oben, bis [done] gilt (performScrollTo hängt bei
     * angehaltener Uhr). Kurze Züge, damit der Schwung nicht weit über das Ziel hinausträgt.
     */
    protected fun swipeUpUntil(done: () -> Boolean) {
        val scroller = SemanticsMatcher.keyIsDefined(SemanticsProperties.VerticalScrollAxisRange)
        var tries = 0
        while (!done()) {
            check(++tries <= 12) { "Ziel nicht erreichbar" }
            rule.onAllNodes(scroller)[0].performTouchInput { swipeUp(startY = bottom * 0.7f, endY = bottom * 0.45f, durationMillis = 400) }
            advance(800)
        }
        advance(300)
    }

    /** Oberkante eines Knotens relativ zur Höhe des Bildschirms (0 = oben, 1 = unten); ungeclippt, auch außerhalb des Bilds. */
    protected fun relativeTop(matcher: SemanticsMatcher): Float {
        val top = rule.onNode(matcher, useUnmergedTree = true).fetchSemanticsNode().positionInRoot.y
        val height = rule.onRoot().fetchSemanticsNode().boundsInRoot.height
        return top / height
    }

    protected fun capture(state: String) {
        val dir = File(System.getProperty("screenshots.dir") ?: "build/screenshots").apply { mkdirs() }
        captureScreenRoboImage(File(dir, "$state-$device.png").path)
    }
}
