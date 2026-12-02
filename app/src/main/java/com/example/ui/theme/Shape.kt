package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

object Radii {
  val sm = 12.dp
  val md = 20.dp
  val lg = 28.dp
  val pill = 999.dp
}

val BalanceWaveShapes = Shapes(
  extraSmall = RoundedCornerShape(Radii.sm),
  small = RoundedCornerShape(Radii.sm),
  medium = RoundedCornerShape(Radii.md),
  large = RoundedCornerShape(Radii.lg),
  extraLarge = RoundedCornerShape(Radii.lg),
)
