package com.cinemasub.app

import android.content.Context
import android.net.Uri
import android.os.Looper
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.performClick
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavHostController
import androidx.navigation.compose.rememberNavController
import androidx.room.Room
import com.cinemasub.app.data.AppDatabase
import com.cinemasub.app.data.SettingsRepository
import com.cinemasub.app.data.SubtitleRepository
import com.cinemasub.app.data.SubtitleSource
import com.cinemasub.app.data.TitleSearch
import com.cinemasub.app.ui.CinemaTheme
import com.cinemasub.app.ui.navigation.AppNavHost
import com.cinemasub.app.ui.navigation.Home
import com.cinemasub.app.ui.navigation.Player
import com.cinemasub.app.ui.navigation.Search
import com.cinemasub.app.ui.navigation.Settings
import com.cinemasub.app.ui.navigation.openPlayer
import com.cinemasub.app.ui.navigation.openPlayerFromSearch
import com.cinemasub.app.ui.navigation.openSearch
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.GlobalContext
import org.koin.core.context.stopKoin
import org.koin.dsl.module
import org.koin.plugin.module.dsl.startKoin
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.io.IOException
import java.net.InetSocketAddress
import java.net.Proxy
import java.net.ProxySelector
import java.net.SocketAddress
import java.net.URI

/**
 * Navigationsgraph mit den echten Screens: Start, Vorwärts, Zurück, Suche → Player, Doppeltipp, gesperrter Player.
 * Kein Netzwerk: leere bzw. Fixture-Datenbank, ProxySelector wie im [ScreenshotHarness].
 *
 * Koin läuft mit dem echten [AppModule] (ViewModel-Definitionen, SavedStateHandle des Players); nur Datenbank,
 * Repository und Netzwerkquellen werden durch In-Memory-Room und Fakes ersetzt.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = ScreenshotTestApp::class, qualifiers = "de-rDE-w411dp-h891dp-port-xhdpi")
class AppNavHostTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private lateinit var db: AppDatabase
    private lateinit var nav: NavHostController
    private val connectionAttempts = mutableListOf<String>()
    private var previousProxySelector: ProxySelector? = null

    @Before
    fun setUp() {
        previousProxySelector = ProxySelector.getDefault()
        ProxySelector.setDefault(object : ProxySelector() {
            override fun select(uri: URI?): List<Proxy> {
                connectionAttempts += uri.toString()
                return listOf(Proxy(Proxy.Type.HTTP, InetSocketAddress("127.0.0.1", 9)))
            }
            override fun connectFailed(uri: URI?, sa: SocketAddress?, ioe: IOException?) {}
        })
        val context: Context = RuntimeEnvironment.getApplication()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).allowMainThreadQueries().build()
        val repo = SubtitleRepository(context, db.subtitleFileDao(), SettingsRepository(context))
        startKoin<CinemaSubApp> {
            androidContext(context)
            // Später geladene Module überschreiben die Definitionen aus AppModule
            modules(
                module {
                    single { db }
                    single { repo }
                    single<TitleSearch> { FakeTitleSearch() }
                    single<SubtitleSource> { FakeSubtitleSource() }
                },
            )
        }
        // Der Override muss greifen: sonst liefen die Tests gegen die echte Datei-DB und echte Netzquellen
        val koin = GlobalContext.get()
        assertSame(db, koin.get<AppDatabase>())
        assertSame(repo, koin.get<SubtitleRepository>())
        assertTrue(koin.get<TitleSearch>() is FakeTitleSearch)
        assertTrue(koin.get<SubtitleSource>() is FakeSubtitleSource)
        shadowOf(context.contentResolver).registerInputStreamSupplier(Uri.parse(ScreenshotFixtures.SRT_URI)) {
            ScreenshotFixtures.SRT.byteInputStream()
        }
        rule.mainClock.autoAdvance = false
        rule.setContent {
            nav = rememberNavController()
            CinemaTheme { AppNavHost(nav) }
        }
        advance(300)
    }

    @After
    fun tearDown() {
        stopKoin()
        db.close()
        ProxySelector.setDefault(previousProxySelector)
        assertTrue("Unerlaubter Netzwerkzugriff: $connectionAttempts", connectionAttempts.isEmpty())
    }

    @Test
    fun startIsHomeAndBackLeavesApp() {
        assertEquals(listOf("Home"), stack())
        // Kein aktiver Zurück-Callback: Das System beendet die Activity wie bisher
        assertFalse(rule.activity.onBackPressedDispatcher.hasEnabledCallbacks())
    }

    @Test
    fun settingsAndBack() {
        rule.onNode(hasContentDescription("Einstellungen")).performClick()
        advance(400)
        assertEquals(listOf("Home", "Settings"), stack())
        assertTrue(exists(Sel.SETTINGS_TITLE))
        back()
        assertEquals(listOf("Home"), stack())
    }

    @Test
    fun doubleTapOpensSettingsOnce() {
        val button = rule.onNode(hasContentDescription("Einstellungen"))
        button.performClick()
        button.performClick()
        advance(400)
        assertEquals(listOf("Home", "Settings"), stack())
    }

    @Test
    fun searchToPlayerReplacesSearch() {
        seedPlayable()
        onMain { nav.openSearch() }
        advance(400)
        assertEquals(listOf("Home", "Search"), stack())
        assertTrue(exists(Sel.SEARCH_TITLE))
        onMain { nav.openPlayerFromSearch(ScreenshotFixtures.RESUME_ID) }
        advance(400)
        assertEquals(listOf("Home", "Player"), stack())
        back()
        assertEquals(listOf("Home"), stack())
    }

    @Test
    fun lockedPlayerIgnoresBack() {
        seedPlayable()
        onMain { nav.openPlayer(ScreenshotFixtures.RESUME_ID) }
        settle { exists(Sel.LOCK_CHIP) }
        rule.onNode(hasText(Sel.LOCK_CHIP) or hasContentDescription(Sel.LOCK_CHIP)).performClick()
        advance(600)
        back()
        assertEquals(listOf("Home", "Player"), stack())
    }

    @Test
    fun playerBackReturnsHome() {
        onMain { nav.openPlayer("fehlt") } // unbekannte ID: Fehlerzustand mit eigenem Zurück
        advance(600)
        back()
        back() // zweites Zurück auf Home: Home bleibt (popBackStack<Home> entfernt Home nie)
        assertEquals(listOf("Home"), stack())
    }

    // --- Hilfen ---

    /** Nur der lesbare Fixture-Eintrag, ohne Poster: Home lädt dann kein Bild (kein Coil-Netzwerk). */
    private fun seedPlayable() = runBlocking {
        val file = ScreenshotFixtures.files.first { it.id == ScreenshotFixtures.RESUME_ID }
        db.subtitleFileDao().insert(file.copy(posterPath = null))
    }

    private fun stack(): List<String> = nav.currentBackStack.value.mapNotNull { it.destination.name() }

    private fun NavDestination.name() = when {
        hasRoute<Home>() -> "Home"
        hasRoute<Search>() -> "Search"
        hasRoute<Settings>() -> "Settings"
        hasRoute<Player>() -> "Player"
        else -> null // Graph-Knoten
    }

    private fun back() {
        onMain { rule.activity.onBackPressedDispatcher.onBackPressed() }
        advance(400)
    }

    private fun onMain(block: () -> Unit) {
        rule.runOnUiThread(block)
        shadowOf(Looper.getMainLooper()).idle()
    }

    private fun exists(label: String) =
        rule.onAllNodes(hasText(label, substring = true) or hasContentDescription(label), useUnmergedTree = true)
            .fetchSemanticsNodes().isNotEmpty()

    private fun settle(until: () -> Boolean) {
        val deadline = System.currentTimeMillis() + 30_000
        while (!until()) {
            advance(16)
            check(System.currentTimeMillis() < deadline) { "Zustand wurde nicht erreicht" }
            Thread.sleep(20)
        }
        advance(300)
    }

    private fun advance(ms: Long) {
        repeat((ms / 16).toInt().coerceAtLeast(1)) {
            shadowOf(Looper.getMainLooper()).idle()
            rule.mainClock.advanceTimeByFrame()
        }
        shadowOf(Looper.getMainLooper()).idle()
    }
}
