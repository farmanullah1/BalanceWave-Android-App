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
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.ThemeMode
import com.example.domain.CalculationMode
import com.example.ui.theme.BalanceWaveTheme
import com.example.ui.theme.LocalGlassColors
import com.example.ui.theme.LocalReduceMotion
import com.example.ui.theme.Radii
import com.example.ui.theme.Spacing

@Composable
fun SegmentedMode(
  mode: CalculationMode,
  onModeSelected: (CalculationMode) -> Unit,
  modifier: Modifier = Modifier,
) {
  val glass = LocalGlassColors.current
  val reduceMotion = LocalReduceMotion.current
  val pillShape = RoundedCornerShape(Radii.pill)

  BoxWithConstraints(
    modifier = modifier
      .fillMaxWidth()
      .height(48.dp)
      .clip(pillShape)
      .background(glass.glassFill)
      .border(
        BorderStroke(
          1.dp,
          Brush.verticalGradient(listOf(glass.specularTop, glass.hairline)),
        ),
        pillShape,
      )
      .padding(Spacing.xxs),
  ) {
    val segmentWidth = maxWidth / 2
    val targetOffset = if (mode == CalculationMode.FORWARD) 0.dp else segmentWidth
    val thumbOffset by animateDpAsState(
      targetValue = targetOffset,
      animationSpec = if (reduceMotion) {
        tween(0)
      } else {
        spring(
          dampingRatio = Spring.DampingRatioLowBouncy,
          stiffness = Spring.StiffnessMediumLow,
        )
      },
      label = "segmentedThumbOffset",
    )

    Box(
      modifier = Modifier
        .offset(x = thumbOffset)
        .width(segmentWidth)
        .fillMaxHeight()
        .shadow(
          elevation = 6.dp,
          shape = pillShape,
          ambientColor = glass.shadowColor,
          spotColor = glass.shadowColor,
        )
        .clip(pillShape)
        .background(glass.glassFillElevated)
        .border(
          BorderStroke(
            1.dp,
            Brush.verticalGradient(listOf(glass.specularTop, glass.hairline)),
          ),
          pillShape,
        ),
    )

    Row(modifier = Modifier.fillMaxSize()) {
      ModeSegmentButton(
        label = stringResource(R.string.mode_forward),
        iconRes = R.drawable.ic_mode_forward,
        isSelected = mode == CalculationMode.FORWARD,
        onClick = { onModeSelected(CalculationMode.FORWARD) },
        modifier = Modifier
          .weight(1f)
          .fillMaxHeight()
          .testTag("mode_forward"),
      )
      ModeSegmentButton(
        label = stringResource(R.string.mode_reverse),
        iconRes = R.drawable.ic_mode_reverse,
        isSelected = mode == CalculationMode.REVERSE,
        onClick = { onModeSelected(CalculationMode.REVERSE) },
        modifier = Modifier
          .weight(1f)
          .fillMaxHeight()
          .testTag("mode_reverse"),
      )
    }
  }
}

@Composable
private fun ModeSegmentButton(
  label: String,
  iconRes: Int,
  isSelected: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val glass = LocalGlassColors.current
  val textColor by animateColorAsState(
    targetValue = if (isSelected) glass.ink else glass.inkSecondary,
    label = "segmentTextColor",
  )
  val iconTint by animateColorAsState(
    targetValue = if (isSelected) glass.accentStart else glass.inkSecondary,
    label = "segmentIconTint",
  )

  Row(
    modifier = modifier
      .clip(RoundedCornerShape(Radii.pill))
      .semantics { selected = isSelected }
      .clickable(
        interactionSource = remember { MutableInteractionSource() },
        indication = ripple(bounded = true),
        role = Role.Tab,
        onClick = onClick,
      )
      .padding(horizontal = Spacing.xs),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
  ) {
    Icon(
      painter = painterResource(iconRes),
      contentDescription = null,
      tint = iconTint,
      modifier = Modifier.size(16.dp),
    )
    Text(
      text = label,
      style = MaterialTheme.typography.labelLarge.copy(
        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
      ),
      color = textColor,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
  }
}

@Preview(showBackground = true)
@Composable
private fun SegmentedModeLightPreview() {
  BalanceWaveTheme {
    Box(modifier = Modifier.padding(Spacing.md)) {
      SegmentedMode(mode = CalculationMode.FORWARD, onModeSelected = {})
    }
  }
}

@Preview(showBackground = true)
@Composable
private fun SegmentedModeDarkPreview() {
  BalanceWaveTheme(themeMode = ThemeMode.DARK) {
    Box(
      modifier = Modifier
        .background(LocalGlassColors.current.canvas)
        .padding(Spacing.md),
    ) {
      SegmentedMode(mode = CalculationMode.REVERSE, onModeSelected = {})
    }
  }
}
