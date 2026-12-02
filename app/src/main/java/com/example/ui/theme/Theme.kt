package com.example.ui.theme

import android.app.Activity
import android.provider.Settings
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.example.data.ThemeMode
import com.example.domain.Carrier

val LocalGlassColors = staticCompositionLocalOf {
  GlassColors(
    isDark = false,
    canvas = Palette.LightCanvas,
    glassFill = Palette.LightSurfaceGlass,
    glassFillElevated = Palette.LightSurfaceGlassElevated,
    keypadKeyFill = Color(0xCCFFFFFF),
    keypadKeyPressedFill = Color(0xFFE5EAF5),
    ink = Palette.LightInk,
    inkSecondary = Palette.LightInkSecondary,
    hairline = Palette.LightHairline,
    specularTop = Palette.LightSpecularTop,
    specularSweep = Color(0x4DFFFFFF),
    shadowColor = Color(0x140B0B0F),
    accentStart = Palette.DefaultAccentStart,
    accentEnd = Palette.DefaultAccentEnd,
    error = Palette.ErrorRedLight,
    success = Palette.SuccessEmeraldLight,
  )
}

val LocalReduceMotion = staticCompositionLocalOf { false }

@Composable
fun BalanceWaveTheme(
  themeMode: ThemeMode = ThemeMode.SYSTEM,
  accentCarrier: Carrier = Carrier.UNKNOWN,
  content: @Composable () -> Unit,
) {
  val context = LocalContext.current
  val reduceMotion = remember(context) {
    runCatching {
      Settings.Global.getFloat(
        context.contentResolver,
        Settings.Global.ANIMATOR_DURATION_SCALE,
        1f,
      ) == 0f
    }.getOrDefault(false)
  }

  val isDark = when (themeMode) {
    ThemeMode.SYSTEM -> isSystemInDarkTheme()
    ThemeMode.LIGHT -> false
    ThemeMode.DARK -> true
  }

  val targetAccent = accentCarrier.accentColors()
  val animDuration = if (reduceMotion) 0 else 420
  val animatedStart by animateColorAsState(
    targetValue = targetAccent.start,
    animationSpec = tween(durationMillis = animDuration),
    label = "accentStart",
  )
  val animatedEnd by animateColorAsState(
    targetValue = targetAccent.end,
    animationSpec = tween(durationMillis = animDuration),
    label = "accentEnd",
  )

  val glassColors = if (isDark) {
    GlassColors(
      isDark = true,
      canvas = Palette.DarkCanvas,
      glassFill = Palette.DarkSurfaceGlass,
      glassFillElevated = Palette.DarkSurfaceGlassElevated,
      keypadKeyFill = Color(0x1AFFFFFF),
      keypadKeyPressedFill = Color(0x2EFFFFFF),
      ink = Palette.DarkInk,
      inkSecondary = Palette.DarkInkSecondary,
      hairline = Palette.DarkHairline,
      specularTop = Palette.DarkSpecularTop,
      specularSweep = Color(0x26FFFFFF),
      shadowColor = Color(0x40000000),
      accentStart = animatedStart,
      accentEnd = animatedEnd,
      error = Palette.ErrorRedDark,
      success = Palette.SuccessEmeraldDark,
    )
  } else {
    GlassColors(
      isDark = false,
      canvas = Palette.LightCanvas,
      glassFill = Palette.LightSurfaceGlass,
      glassFillElevated = Palette.LightSurfaceGlassElevated,
      keypadKeyFill = Color(0xD9FFFFFF),
      keypadKeyPressedFill = Color(0xFFE4E9F4),
      ink = Palette.LightInk,
      inkSecondary = Palette.LightInkSecondary,
      hairline = Palette.LightHairline,
      specularTop = Palette.LightSpecularTop,
      specularSweep = Color(0x59FFFFFF),
      shadowColor = Color(0x140B0B0F),
      accentStart = animatedStart,
      accentEnd = animatedEnd,
      error = Palette.ErrorRedLight,
      success = Palette.SuccessEmeraldLight,
    )
  }

  val colorScheme = if (isDark) {
    darkColorScheme(
      primary = animatedStart,
      onPrimary = Color.White,
      secondary = animatedEnd,
      onSecondary = Color.White,
      background = Palette.DarkCanvas,
      onBackground = Palette.DarkInk,
      surface = Color(0xFF12141B),
      onSurface = Palette.DarkInk,
      surfaceVariant = Color(0xFF1A1E29),
      onSurfaceVariant = Palette.DarkInkSecondary,
      outline = Palette.DarkHairline,
      error = Palette.ErrorRedDark,
    )
  } else {
    lightColorScheme(
      primary = animatedStart,
      onPrimary = Color.White,
      secondary = animatedEnd,
      onSecondary = Color.White,
      background = Palette.LightCanvas,
      onBackground = Palette.LightInk,
      surface = Color.White,
      onSurface = Palette.LightInk,
      surfaceVariant = Color(0xFFECEEF6),
      onSurfaceVariant = Palette.LightInkSecondary,
      outline = Palette.LightHairline,
      error = Palette.ErrorRedLight,
    )
  }

  val view = LocalView.current
  if (!view.isInEditMode) {
    SideEffect {
      val activity = view.context as? Activity
      val window = activity?.window
      if (window != null) {
        WindowCompat.getInsetsController(window, view).apply {
          isAppearanceLightStatusBars = !isDark
          isAppearanceLightNavigationBars = !isDark
        }
      }
    }
  }

  CompositionLocalProvider(
    LocalGlassColors provides glassColors,
    LocalReduceMotion provides reduceMotion,
  ) {
    MaterialTheme(
      colorScheme = colorScheme,
      typography = BalanceWaveTypography,
      shapes = BalanceWaveShapes,
      content = content,
    )
  }
}
