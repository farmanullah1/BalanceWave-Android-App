package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.data.ThemeMode
import com.example.ui.theme.BalanceWaveTheme
import com.example.ui.theme.LocalGlassColors
import com.example.ui.theme.LocalReduceMotion
import com.example.ui.theme.Radii
import com.example.ui.theme.Spacing

@Composable
fun IosSwitch(
  checked: Boolean,
  onCheckedChange: (Boolean) -> Unit,
  contentDescriptionText: String,
  modifier: Modifier = Modifier,
) {
  val glass = LocalGlassColors.current
  val reduceMotion = LocalReduceMotion.current
  val haptic = LocalHapticFeedback.current

  val trackColor by animateColorAsState(
    targetValue = if (checked) glass.accentStart else glass.hairline.copy(alpha = 0.30f),
    animationSpec = tween(if (reduceMotion) 0 else 200),
    label = "iosSwitchTrack",
  )

  val thumbOffset by animateDpAsState(
    targetValue = if (checked) 22.dp else 2.dp,
    animationSpec = if (reduceMotion) {
      tween(0)
    } else {
      spring(
        dampingRatio = Spring.DampingRatioMediumBouncy,
        stiffness = Spring.StiffnessMedium,
      )
    },
    label = "iosSwitchThumb",
  )

  Box(
    modifier = modifier
      .minimumInteractiveComponentSize()
      .semantics {
        contentDescription = contentDescriptionText
        stateDescription = if (checked) "On" else "Off"
      }
      .clip(RoundedCornerShape(Radii.pill))
      .clickable(
        interactionSource = remember { MutableInteractionSource() },
        indication = ripple(bounded = false, radius = 26.dp),
        role = Role.Switch,
        onClick = {
          haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
          onCheckedChange(!checked)
        },
      )
      .padding(Spacing.xxs),
    contentAlignment = Alignment.Center,
  ) {
    Box(
      modifier = Modifier
        .width(52.dp)
        .height(32.dp)
        .clip(RoundedCornerShape(Radii.pill))
        .background(trackColor)
        .border(BorderStroke(1.dp, glass.hairline), RoundedCornerShape(Radii.pill)),
      contentAlignment = Alignment.CenterStart,
    ) {
      Box(
        modifier = Modifier
          .offset(x = thumbOffset)
          .size(28.dp)
          .shadow(4.dp, CircleShape)
          .clip(CircleShape)
          .background(Color.White),
      )
    }
  }
}

@Preview(showBackground = true)
@Composable
private fun IosSwitchLightPreview() {
  BalanceWaveTheme {
    Row(modifier = Modifier.padding(Spacing.md)) {
      IosSwitch(checked = true, onCheckedChange = {}, contentDescriptionText = "Enabled")
      IosSwitch(checked = false, onCheckedChange = {}, contentDescriptionText = "Disabled")
    }
  }
}

@Preview(showBackground = true)
@Composable
private fun IosSwitchDarkPreview() {
  BalanceWaveTheme(themeMode = ThemeMode.DARK) {
    Row(
      modifier = Modifier
        .background(LocalGlassColors.current.canvas)
        .padding(Spacing.md),
    ) {
      IosSwitch(checked = true, onCheckedChange = {}, contentDescriptionText = "Enabled")
      IosSwitch(checked = false, onCheckedChange = {}, contentDescriptionText = "Disabled")
    }
  }
}
