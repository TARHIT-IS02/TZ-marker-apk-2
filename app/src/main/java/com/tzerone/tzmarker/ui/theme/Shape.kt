package com.tzerone.tzmarker.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

object StudioRadii {
    val segmented = 8.dp
    val brandTile = 8.dp
    val button = 12.dp
    val input = 12.dp
    val card = 14.dp
    val sheetTop = 20.dp
    val dialog = 20.dp
    val toolbar = 16.dp
    val toolbarToggle = 12.dp
}

val StudioShapes = Shapes(
    extraSmall = RoundedCornerShape(StudioRadii.segmented),
    small = RoundedCornerShape(StudioRadii.button),
    medium = RoundedCornerShape(StudioRadii.card),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(StudioRadii.dialog),
)
