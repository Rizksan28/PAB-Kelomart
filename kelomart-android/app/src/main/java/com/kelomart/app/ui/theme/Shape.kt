package com.kelomart.app.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

object KeloRadius {
    val Card = 20.dp
    val Field = 16.dp
    val Chip = 14.dp
    val SheetTop = 28.dp
    val Pill = 999.dp
}

object KeloSpace {
    val Xs = 8.dp
    val Sm = 12.dp
    val Md = 16.dp
    val Screen = 20.dp
    val Lg = 24.dp
    val Xl = 32.dp
}

val KeloShapes = Shapes(
    small = RoundedCornerShape(KeloRadius.Chip),
    medium = RoundedCornerShape(KeloRadius.Field),
    large = RoundedCornerShape(KeloRadius.Card),
    extraLarge = RoundedCornerShape(KeloRadius.SheetTop)
)
