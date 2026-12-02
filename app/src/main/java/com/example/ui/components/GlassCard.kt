package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.ThemeMode
import com.example.ui.theme.BalanceWaveTheme
import com.example.ui.theme.LocalGlassColors
import com.example.ui.theme.LocalReduceMotion
import com.example.ui.theme.Radii
import com.example.ui.theme.Spacing

@Composable
fun GlassCard(
  modifier: Modifier = Modifier,
  cornerRadius: Dp = Radii.lg,
  elevated: Boolean = false,
  specularSweep: Boolean = false,
  borderAccent: Color? = null,
  content: @Composable BoxScope.() -> Unit,
) {
  val glass = LocalGlassColors.current
  val reduceMotion = LocalReduceMotion.current
  val shape = RoundedCornerShape(cornerRadius)

  val sweepOffset = if (specularSweep && !reduceMotion) {
    val transition = rememberInfiniteTransition(label = "glassSweep")
    val progress by transition.animateFloat(
      initialValue = -0.5f,
      targetValue = 1.5f,
      animationSpec = infiniteRepeatable(
        animation = tween(durationMillis = 4_200, easing = LinearEasing),
        repeatMode = RepeatMode.Restart,
      ),
      label = "sweepProgress",
    )
    progress
  } else {
    -1f
  }

  val baseFill = if (elevated) glass.glassFillElevated else glass.glassFill
  val borderBrush = if (borderAccent != null) {
    Brush.verticalGradient(
      colors = listOf(
        borderAccent.copy(alpha = 0.65f),
        borderAccent.copy(alpha = 0.25f),
      ),
    )
  } else {
    Brush.verticalGradient(
      colors = listOf(
        glass.specularTop,
        glass.hairline,
        glass.hairline.copy(alpha = 0.08f),
      ),
    )
  }

  Box(
    modifier = modifier
      .shadow(
        elevation = if (elevated) 24.dp else 16.dp,
        shape = shape,
        ambientColor = glass.shadowColor,
        spotColor = glass.shadowColor,
        clip = false,
      )
      .clip(shape)
      .background(baseFill)
      .border(BorderStroke(1.dp, borderBrush), shape),
  ) {
    // Soft diffused refraction tint layer (blurred behind crisp text)
    Box(
      modifier = Modifier
        .matchParentSize()
        .blur(18.dp)
        .background(
          Brush.linearGradient(
            colors = listOf(
              glass.accentStart.copy(alpha = if (glass.isDark) 0.12f else 0.07f),
              Color.Transparent,
              glass.accentEnd.copy(alpha = if (glass.isDark) 0.10f else 0.06f),
            ),
            start = Offset.Zero,
            end = Offset(900f, 900f),
          ),
        ),
    )

    // Optional specular sweep sheen for primary result card
    if (specularSweep && sweepOffset > -0.6f) {
      Box(
        modifier = Modifier
          .matchParentSize()
          .background(
            Brush.linearGradient(
              colors = listOf(
                Color.Transparent,
                glass.specularSweep,
                Color.Transparent,
              ),
              start = Offset(sweepOffset * 600f, 0f),
              end = Offset((sweepOffset + 0.35f) * 600f, 500f),
            ),
          ),
      )
    }

    content()
  }
}

@Preview(showBackground = true)
@Composable
private fun GlassCardLightPreview() {
  BalanceWaveTheme {
    Box(modifier = Modifier.padding(Spacing.md)) {
      GlassCard(
        modifier = Modifier.fillMaxWidth(),
        elevated = true,
        specularSweep = true,
      ) {
        Text(
          text = "Rs 86.96",
          modifier = Modifier.padding(Spacing.xl),
          color = LocalGlassColors.current.ink,
        )
      }
    }
  }
}

@Preview(showBackground = true)
@Composable
private fun GlassCardDarkPreview() {
  BalanceWaveTheme(themeMode = ThemeMode.DARK) {
    Box(
      modifier = Modifier
        .background(LocalGlassColors.current.canvas)
        .padding(Spacing.md),
    ) {
      GlassCard(
        modifier = Modifier.fillMaxWidth(),
        elevated = true,
        specularSweep = true,
      ) {
        Text(
          text = "Rs 86.96",
          modifier = Modifier.padding(Spacing.xl),
          color = LocalGlassColors.current.ink,
        )
      }
    }
  }
}
