package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.tooling.preview.Preview
import com.example.data.ThemeMode
import com.example.domain.Carrier
import com.example.ui.theme.BalanceWaveTheme
import com.example.ui.theme.LocalGlassColors
import com.example.ui.theme.LocalReduceMotion
import kotlin.math.PI
import kotlin.math.sin

@Composable
fun WaveBackground(
  modifier: Modifier = Modifier,
  scrollParallaxPx: Float = 0f,
) {
  val glass = LocalGlassColors.current
  val reduceMotion = LocalReduceMotion.current

  val phaseOne: Float
  val phaseTwo: Float

  if (reduceMotion) {
    phaseOne = 0.4f
    phaseTwo = 1.9f
  } else {
    val transition = rememberInfiniteTransition(label = "waveBackground")
    val animOne by transition.animateFloat(
      initialValue = 0f,
      targetValue = (2f * PI).toFloat(),
      animationSpec = infiniteRepeatable(
        animation = tween(durationMillis = 20_000, easing = LinearEasing),
        repeatMode = RepeatMode.Restart,
      ),
      label = "wavePhaseOne",
    )
    val animTwo by transition.animateFloat(
      initialValue = 0f,
      targetValue = (2f * PI).toFloat(),
      animationSpec = infiniteRepeatable(
        animation = tween(durationMillis = 28_000, easing = LinearEasing),
        repeatMode = RepeatMode.Restart,
      ),
      label = "wavePhaseTwo",
    )
    phaseOne = animOne
    phaseTwo = animTwo
  }

  val parallaxOffset = if (reduceMotion) 0f else (scrollParallaxPx * 0.14f).coerceIn(-60f, 60f)

  Box(
    modifier = modifier
      .fillMaxSize()
      .background(glass.canvas),
  ) {
    Canvas(modifier = Modifier.fillMaxSize()) {
      val width = size.width
      val height = size.height
      if (width <= 0f || height <= 0f) return@Canvas

      // Soft ambient glow behind top glass cards
      drawCircle(
        brush = Brush.radialGradient(
          colors = listOf(
            glass.accentStart.copy(alpha = if (glass.isDark) 0.24f else 0.17f),
            Color.Transparent,
          ),
          center = Offset(width * 0.22f, height * 0.16f - parallaxOffset * 0.5f),
          radius = width * 0.85f,
        ),
        radius = width * 0.85f,
        center = Offset(width * 0.22f, height * 0.16f - parallaxOffset * 0.5f),
      )

      drawCircle(
        brush = Brush.radialGradient(
          colors = listOf(
            glass.accentEnd.copy(alpha = if (glass.isDark) 0.19f else 0.14f),
            Color.Transparent,
          ),
          center = Offset(width * 0.82f, height * 0.36f - parallaxOffset * 0.3f),
          radius = width * 0.75f,
        ),
        radius = width * 0.75f,
        center = Offset(width * 0.82f, height * 0.36f - parallaxOffset * 0.3f),
      )

      // Sine-wave layer 1 (~20s loop, 1.8% amplitude)
      val waveOnePath = buildWavePath(
        width = width,
        height = height,
        baseY = height * 0.56f - parallaxOffset,
        amplitude = height * 0.018f,
        frequency = 1.6f,
        phase = phaseOne,
      )
      drawPath(
        path = waveOnePath,
        brush = Brush.verticalGradient(
          colors = listOf(
            glass.accentStart.copy(alpha = if (glass.isDark) 0.15f else 0.12f),
            glass.accentEnd.copy(alpha = if (glass.isDark) 0.03f else 0.02f),
          ),
          startY = height * 0.52f - parallaxOffset,
          endY = height,
        ),
      )

      // Sine-wave layer 2 (~28s loop, 1.4% amplitude)
      val waveTwoPath = buildWavePath(
        width = width,
        height = height,
        baseY = height * 0.64f - parallaxOffset * 0.65f,
        amplitude = height * 0.014f,
        frequency = 2.1f,
        phase = phaseTwo,
      )
      drawPath(
        path = waveTwoPath,
        brush = Brush.verticalGradient(
          colors = listOf(
            glass.accentEnd.copy(alpha = if (glass.isDark) 0.13f else 0.10f),
            Color.Transparent,
          ),
          startY = height * 0.60f - parallaxOffset * 0.65f,
          endY = height,
        ),
      )
    }
  }
}

private fun buildWavePath(
  width: Float,
  height: Float,
  baseY: Float,
  amplitude: Float,
  frequency: Float,
  phase: Float,
): Path {
  val path = Path()
  path.moveTo(0f, height)
  val steps = 48
  val dx = width / steps
  for (i in 0..steps) {
    val x = i * dx
    val normalizedX = x / width
    val angle = (normalizedX * frequency * 2f * PI.toFloat()) + phase
    val y = baseY + sin(angle) * amplitude
    path.lineTo(x, y)
  }
  path.lineTo(width, height)
  path.close()
  return path
}

@Preview(showBackground = true)
@Composable
private fun WaveBackgroundLightPreview() {
  BalanceWaveTheme(accentCarrier = Carrier.JAZZ) {
    WaveBackground()
  }
}

@Preview(showBackground = true)
@Composable
private fun WaveBackgroundDarkPreview() {
  BalanceWaveTheme(
    themeMode = ThemeMode.DARK,
    accentCarrier = Carrier.TELENOR,
  ) {
    WaveBackground()
  }
}
