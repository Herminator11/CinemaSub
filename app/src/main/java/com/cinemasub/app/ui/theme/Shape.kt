package com.cinemasub.app.ui.theme

import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.ZeroCornerSize
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

/**
 * Formen aus den heute verwendeten Radien. Kreise (Play-Knopf, Entsperr-Knopf) nehmen `CircleShape`.
 * - extraSmall 6 dp: Plaketten (Material: Menüs, Textfelder, Snackbar)
 * - small 12 dp: Buttons, Chips, Player-Knöpfe, HUD, Folgenkarte, Vorschau
 * - medium 16 dp: Karten, Abschnitte, FAB, Poster
 * - large / extraLarge 20 dp: Panels von unten, Dialoge, Player-Pillen
 */
val CinemaShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(20.dp),
)

/** Nur die linken Ecken gerundet (Poster am linken Kartenrand). */
fun CornerBasedShape.start(): CornerBasedShape = copy(topEnd = ZeroCornerSize, bottomEnd = ZeroCornerSize)

/** Nur die oberen Ecken gerundet (Panel von unten). */
fun CornerBasedShape.top(): CornerBasedShape = copy(bottomStart = ZeroCornerSize, bottomEnd = ZeroCornerSize)
