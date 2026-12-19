package com.cinemasub.app

import androidx.compose.ui.graphics.toArgb
import com.cinemasub.app.ui.AppTheme
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/** `#090C12` steht zweimal: als Token [AppTheme.DarkBg] und als `cs_bg` für den Fensterhintergrund vor Compose. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = ScreenshotTestApp::class)
class ThemeTokenTest {
    @Test
    fun windowBackgroundMatchesDarkBg() {
        val xml = RuntimeEnvironment.getApplication().getColor(R.color.cs_bg)
        assertEquals(AppTheme.DarkBg.toArgb(), xml)
    }
}
