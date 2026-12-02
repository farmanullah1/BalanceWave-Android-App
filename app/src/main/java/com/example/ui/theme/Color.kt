package com.example.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import com.example.domain.Carrier

object Palette {
  val LightCanvas = Color(0xFFF6F7FB)
  val LightSurfaceGlass = Color(0xB8FFFFFF) // 0.72 alpha
  val LightSurfaceGlassElevated = Color(0xD9FFFFFF) // 0.85 alpha
  val LightInk = Color(0xFF0B0B0F)
  val LightInkSecondary = Color(0xFF4D5263)
  val LightHairline = Color(0x1F0B0B0F)
  val LightSpecularTop = Color(0xE6FFFFFF)

  val DarkCanvas = Color(0xFF08090C)
  val DarkSurfaceGlass = Color(0x14FFFFFF) // ~0.08 alpha
  val DarkSurfaceGlassElevated = Color(0x1CFFFFFF) // ~0.11 alpha
  val DarkInk = Color(0xFFF5F6FA)
  val DarkInkSecondary = Color(0xFFA7B0C4)
  val DarkHairline = Color(0x1FFFFFFF)
  val DarkSpecularTop = Color(0x47FFFFFF)

  val ErrorRedLight = Color(0xFFC62828)
  val ErrorRedDark = Color(0xFFFF6B6B)
  val SuccessEmeraldLight = Color(0xFF0A7E5C)
  val SuccessEmeraldDark = Color(0xFF34D399)

  // Carrier accents
  val DefaultAccentStart = Color(0xFF2F6FED)
  val DefaultAccentEnd = Color(0xFF00B4D8)

  val JazzStart = Color(0xFFD91E36)
  val JazzEnd = Color(0xFFFF5168)

  val ZongStart = Color(0xFFC8105E)
  val ZongEnd = Color(0xFFFF408C)

  val UfoneStart = Color(0xFFE05206)
  val UfoneEnd = Color(0xFFFF8833)

  val TelenorStart = Color(0xFF0086C9)
  val TelenorEnd = Color(0xFF2EC4FF)

  val ScomStart = Color(0xFF00897B)
  val ScomEnd = Color(0xFF26C6B4)
}

@Immutable
data class CarrierAccent(
  val start: Color,
  val end: Color,
)

fun Carrier.accentColors(): CarrierAccent = when (this) {
  Carrier.JAZZ -> CarrierAccent(Palette.JazzStart, Palette.JazzEnd)
  Carrier.ZONG -> CarrierAccent(Palette.ZongStart, Palette.ZongEnd)
  Carrier.UFONE -> CarrierAccent(Palette.UfoneStart, Palette.UfoneEnd)
  Carrier.TELENOR -> CarrierAccent(Palette.TelenorStart, Palette.TelenorEnd)
  Carrier.SCOM -> CarrierAccent(Palette.ScomStart, Palette.ScomEnd)
  Carrier.UNKNOWN -> CarrierAccent(Palette.DefaultAccentStart, Palette.DefaultAccentEnd)
}

@Immutable
data class GlassColors(
  val isDark: Boolean,
  val canvas: Color,
  val glassFill: Color,
  val glassFillElevated: Color,
  val keypadKeyFill: Color,
  val keypadKeyPressedFill: Color,
  val ink: Color,
  val inkSecondary: Color,
  val hairline: Color,
  val specularTop: Color,
  val specularSweep: Color,
  val shadowColor: Color,
  val accentStart: Color,
  val accentEnd: Color,
  val error: Color,
  val success: Color,
)
