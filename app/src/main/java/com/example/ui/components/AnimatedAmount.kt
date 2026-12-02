package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import com.example.core.Money
import com.example.data.ThemeMode
import com.example.ui.theme.BalanceWaveTheme
import com.example.ui.theme.LocalGlassColors
import com.example.ui.theme.LocalReduceMotion
import com.example.ui.theme.Spacing
import java.math.BigDecimal
import java.math.RoundingMode

@Composable
fun AnimatedAmount(
  targetAmount: BigDecimal,
  modifier: Modifier = Modifier,
  style: TextStyle = MaterialTheme.typography.displayLarge,
  color: Color = LocalGlassColors.current.ink,
) {
  val reduceMotion = LocalReduceMotion.current
  var startAmount by remember { mutableStateOf(BigDecimal.ZERO) }
  var currentDisplay by remember { mutableStateOf(targetAmount) }
  val progress = remember { Animatable(1f) }

  LaunchedEffect(targetAmount, reduceMotion) {
    if (reduceMotion) {
      startAmount = targetAmount
      currentDisplay = targetAmount
      progress.snapTo(1f)
    } else {
      startAmount = currentDisplay
      progress.snapTo(0f)
      progress.animateTo(
        targetValue = 1f,
        animationSpec = spring(
          dampingRatio = Spring.DampingRatioNoBouncy,
          stiffness = Spring.StiffnessMediumLow,
        ),
      ) {
        val t = value
        currentDisplay = if (t >= 0.999f) {
          targetAmount
        } else {
          val delta = targetAmount.subtract(startAmount)
          startAmount.add(delta.multiply(BigDecimal.valueOf(t.toDouble())))
            .setScale(Money.DISPLAY_SCALE, RoundingMode.HALF_UP)
        }
      }
      currentDisplay = targetAmount
    }
  }

  Text(
    text = Money.formatRs(currentDisplay),
    style = style,
    color = color,
    maxLines = 1,
    overflow = TextOverflow.Ellipsis,
    modifier = modifier,
  )
}

@Preview(showBackground = true)
@Composable
private fun AnimatedAmountLightPreview() {
  BalanceWaveTheme {
    Box(modifier = Modifier.padding(Spacing.md)) {
      AnimatedAmount(targetAmount = BigDecimal("86.96"))
    }
  }
}

@Preview(showBackground = true)
@Composable
private fun AnimatedAmountDarkPreview() {
  BalanceWaveTheme(themeMode = ThemeMode.DARK) {
    Box(modifier = Modifier.padding(Spacing.md)) {
      AnimatedAmount(targetAmount = BigDecimal("869.57"))
    }
  }
}
