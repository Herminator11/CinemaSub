package com.cinemasub.app

import androidx.compose.material3.surfaceColorAtElevation
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.dp
import com.cinemasub.app.ui.AppTheme
import com.cinemasub.app.ui.theme.CinemaColorScheme
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/** Theme-Regeln, die die Screenshot-Tests nicht abdecken. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = ScreenshotTestApp::class)
class ThemeTokenTest {
    /** `#090C12` steht zweimal: als Token [AppTheme.DarkBg] und als `cs_bg` für den Fensterhintergrund vor Compose. */
    @Test
    fun windowBackgroundMatchesDarkBg() {
        val xml = RuntimeEnvironment.getApplication().getColor(R.color.cs_bg)
        assertEquals(AppTheme.DarkBg.toArgb(), xml)
    }

    /** Flächen mit tonalElevation (Menü, Sheet, Dialog) werden nicht cyan getönt. */
    @Test
    fun tonalElevationKeepsSurface() {
        val surface = CinemaColorScheme.surface.toArgb()
        listOf(1.dp, 3.dp, 6.dp, 12.dp).forEach {
            assertEquals("Elevation $it", surface, CinemaColorScheme.surfaceColorAtElevation(it).toArgb())
        }
    }
}
