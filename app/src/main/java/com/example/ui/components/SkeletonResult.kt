package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.data.ThemeMode
import com.example.ui.theme.BalanceWaveTheme
import com.example.ui.theme.LocalGlassColors
import com.example.ui.theme.LocalReduceMotion
import com.example.ui.theme.Radii
import com.example.ui.theme.Spacing

@Composable
fun SkeletonResult(
  modifier: Modifier = Modifier,
) {
  val glass = LocalGlassColors.current
  val reduceMotion = LocalReduceMotion.current

  val shimmerBrush = if (reduceMotion) {
    Brush.linearGradient(
      colors = listOf(
        glass.hairline.copy(alpha = 0.14f),
        glass.hairline.copy(alpha = 0.22f),
      ),
    )
  } else {
    val transition = rememberInfiniteTransition(label = "skeletonShimmer")
    val translate by transition.animateFloat(
      initialValue = 0f,
      targetValue = 900f,
      animationSpec = infiniteRepeatable(
        animation = tween(durationMillis = 850, easing = LinearEasing),
        repeatMode = RepeatMode.Restart,
      ),
      label = "shimmerOffset",
    )
    Brush.linearGradient(
      colors = listOf(
        glass.hairline.copy(alpha = 0.10f),
        glass.specularTop.copy(alpha = if (glass.isDark) 0.24f else 0.72f),
        glass.hairline.copy(alpha = 0.10f),
      ),
      start = Offset(translate - 260f, 0f),
      end = Offset(translate, 260f),
    )
  }

  GlassCard(
    modifier = modifier
      .fillMaxWidth()
      .testTag("skeleton_result_card"),
    elevated = true,
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(Spacing.lg),
      verticalArrangement = Arrangement.spacedBy(Spacing.md),
    ) {
      Box(
        modifier = Modifier
          .width(140.dp)
          .height(14.dp)
          .clip(RoundedCornerShape(Radii.pill))
          .background(shimmerBrush),
      )
      Box(
        modifier = Modifier
          .width(210.dp)
          .height(38.dp)
          .clip(RoundedCornerShape(Radii.sm))
          .background(shimmerBrush),
      )
      Spacer(modifier = Modifier.height(Spacing.xxs))
      repeat(3) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Box(
            modifier = Modifier
              .width(104.dp)
              .height(14.dp)
              .clip(RoundedCornerShape(Radii.pill))
              .background(shimmerBrush),
          )
          Box(
            modifier = Modifier
              .width(84.dp)
              .height(14.dp)
              .clip(RoundedCornerShape(Radii.pill))
              .background(shimmerBrush),
          )
        }
      }
    }
  }
}

@Preview(showBackground = true)
@Composable
private fun SkeletonResultLightPreview() {
  BalanceWaveTheme {
    Box(modifier = Modifier.padding(Spacing.md)) {
      SkeletonResult()
    }
  }
}

@Preview(showBackground = true)
@Composable
private fun SkeletonResultDarkPreview() {
  BalanceWaveTheme(themeMode = ThemeMode.DARK) {
    Box(
      modifier = Modifier
        .background(LocalGlassColors.current.canvas)
        .padding(Spacing.md),
    ) {
      SkeletonResult()
    }
  }
}
