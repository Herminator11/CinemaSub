package com.cinemasub.app.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.ui.graphics.Color
import com.cinemasub.app.ui.AppTheme

/**
 * Vollständiges dunkles Farbschema: Jede Material-Rolle zeigt auf ein Token aus [AppTheme],
 * damit Snackbar, Sheet, Dialog, Karte, Menü und Switch nie auf das Baseline-Schema (Violett, hell) zurückfallen.
 */
val CinemaColorScheme = darkColorScheme(
    primary = AppTheme.Accent,
    onPrimary = AppTheme.DarkBg,
    primaryContainer = AppTheme.AccentContainer,
    onPrimaryContainer = AppTheme.AccentBright,
    inversePrimary = AppTheme.Accent,

    secondary = AppTheme.AccentBright,
    onSecondary = AppTheme.DarkBg,
    secondaryContainer = AppTheme.DarkSurface2,
    onSecondaryContainer = AppTheme.TextPrimary,

    tertiary = AppTheme.AccentBright,
    onTertiary = AppTheme.DarkBg,
    tertiaryContainer = AppTheme.AccentContainer,
    onTertiaryContainer = AppTheme.AccentBright,

    background = AppTheme.DarkBg,
    onBackground = AppTheme.TextPrimary,

    surface = AppTheme.DarkSurface,
    onSurface = AppTheme.TextPrimary,
    surfaceVariant = AppTheme.DarkSurface2,
    onSurfaceVariant = AppTheme.TextSecondary,
    surfaceTint = AppTheme.Accent,
    surfaceDim = AppTheme.DarkBg,
    surfaceBright = AppTheme.DarkSurface2,
    surfaceContainerLowest = AppTheme.DarkBg,
    surfaceContainerLow = AppTheme.DarkSurface,
    surfaceContainer = AppTheme.DarkSurface,
    surfaceContainerHigh = AppTheme.DarkSurface2,
    surfaceContainerHighest = AppTheme.DarkSurface2,

    inverseSurface = AppTheme.DarkSurface2,
    inverseOnSurface = AppTheme.TextPrimary,

    error = AppTheme.Error,
    onError = AppTheme.DarkBg,
    errorContainer = AppTheme.ErrorContainer,
    onErrorContainer = AppTheme.OnErrorContainer,

    outline = AppTheme.Outline,
    outlineVariant = AppTheme.HairlineOpaque,
    scrim = Color.Black,
)
