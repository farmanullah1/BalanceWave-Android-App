package com.example.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.KeyboardHide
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.ThemeMode
import com.example.ui.theme.BalanceWaveTheme
import com.example.ui.theme.LocalGlassColors
import com.example.ui.theme.LocalReduceMotion
import com.example.ui.theme.Radii
import com.example.ui.theme.Spacing

enum class ActiveInputTarget {
  AMOUNT,
  PHONE,
}

@Composable
fun LiquidGlassNumericKeypad(
  activeTarget: ActiveInputTarget,
  onDigit: (Char) -> Unit,
  onDotOrPlus: () -> Unit,
  onBackspace: () -> Unit,
  onClear: () -> Unit,
  onQuickAmount: (String) -> Unit,
  onQuickPrefixPlus92: () -> Unit,
  onPastePhone: () -> Unit,
  onCollapse: (() -> Unit)? = null,
  modifier: Modifier = Modifier,
) {
  val glass = LocalGlassColors.current

  GlassCard(
    modifier = modifier
      .fillMaxWidth()
      .testTag("liquid_glass_keypad"),
    cornerRadius = Radii.lg,
    elevated = true,
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(Spacing.xs),
      verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      // Utility & quick-action row
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        if (activeTarget == ActiveInputTarget.AMOUNT) {
          QuickActionChip(
            label = "100",
            onClick = { onQuickAmount("100") },
            modifier = Modifier
              .weight(1f)
              .testTag("preset_100"),
          )
          QuickActionChip(
            label = "500",
            onClick = { onQuickAmount("500") },
            modifier = Modifier
              .weight(1f)
              .testTag("preset_500"),
          )
          QuickActionChip(
            label = "1,000",
            onClick = { onQuickAmount("1000") },
            modifier = Modifier
              .weight(1f)
              .testTag("preset_1000"),
          )
        } else {
          QuickActionChip(
            label = "+92",
            onClick = onQuickPrefixPlus92,
            modifier = Modifier
              .weight(1f)
              .testTag("preset_plus92"),
          )
          QuickActionChip(
            label = stringResource(R.string.keypad_paste_label),
            leadingIcon = {
              Icon(
                imageVector = Icons.Rounded.ContentPaste,
                contentDescription = stringResource(R.string.paste_cd),
                tint = glass.ink,
                modifier = Modifier.size(15.dp),
              )
            },
            onClick = onPastePhone,
            modifier = Modifier
              .weight(1.2f)
              .testTag("key_paste"),
          )
        }

        QuickActionChip(
          label = stringResource(R.string.keypad_clear_label),
          onClick = onClear,
          modifier = Modifier
            .weight(0.9f)
            .testTag("key_clear"),
        )

        if (onCollapse != null) {
          val hideCd = stringResource(R.string.keypad_toggle_hide_cd)
          val interactionSource = remember { MutableInteractionSource() }
          val isPressed by interactionSource.collectIsPressedAsState()
          val pressScale = rememberPressScale(isPressed)
          Box(
            modifier = Modifier
              .heightIn(min = Spacing.touchTarget)
              .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
              }
              .clip(RoundedCornerShape(Radii.sm))
              .background(glass.keypadKeyFill)
              .border(BorderStroke(1.dp, glass.hairline), RoundedCornerShape(Radii.sm))
              .clickable(
                interactionSource = interactionSource,
                indication = ripple(bounded = true),
                role = Role.Button,
                onClick = onCollapse,
              )
              .padding(horizontal = Spacing.sm)
              .testTag("keypad_collapse_button"),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector = Icons.Rounded.KeyboardHide,
              contentDescription = hideCd,
              tint = glass.inkSecondary,
              modifier = Modifier.size(20.dp),
            )
          }
        }
      }

      KeypadRow(keys = listOf('1', '2', '3'), onDigit = onDigit)
      KeypadRow(keys = listOf('4', '5', '6'), onDigit = onDigit)
      KeypadRow(keys = listOf('7', '8', '9'), onDigit = onDigit)

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        val secondarySymbol = if (activeTarget == ActiveInputTarget.AMOUNT) "." else "+"
        val secondaryTag = if (activeTarget == ActiveInputTarget.AMOUNT) "key_dot" else "key_plus"
        KeypadButton(
          label = secondarySymbol,
          onClick = onDotOrPlus,
          modifier = Modifier
            .weight(1f)
            .testTag(secondaryTag),
        )
        KeypadButton(
          label = "0",
          onClick = { onDigit('0') },
          modifier = Modifier
            .weight(1f)
            .testTag("key_0"),
        )
        KeypadIconButton(
          onClick = onBackspace,
          contentDescription = stringResource(R.string.keypad_backspace_cd),
          modifier = Modifier
            .weight(1f)
            .testTag("key_backspace"),
        )
      }
    }
  }
}

@Composable
private fun KeypadRow(
  keys: List<Char>,
  onDigit: (Char) -> Unit,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.spacedBy(6.dp),
  ) {
    keys.forEach { digit ->
      KeypadButton(
        label = digit.toString(),
        onClick = { onDigit(digit) },
        modifier = Modifier
          .weight(1f)
          .testTag("key_$digit"),
      )
    }
  }
}

@Composable
private fun KeypadButton(
  label: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val glass = LocalGlassColors.current
  val haptic = LocalHapticFeedback.current
  val keyShape = RoundedCornerShape(Radii.sm)
  val interactionSource = remember { MutableInteractionSource() }
  val isPressed by interactionSource.collectIsPressedAsState()
  val pressScale = rememberPressScale(isPressed)

  Box(
    modifier = modifier
      .heightIn(min = Spacing.touchTarget)
      .graphicsLayer {
        scaleX = pressScale
        scaleY = pressScale
      }
      .clip(keyShape)
      .background(if (isPressed) glass.keypadKeyPressedFill else glass.keypadKeyFill)
      .border(
        BorderStroke(
          1.dp,
          Brush.verticalGradient(listOf(glass.specularTop, glass.hairline)),
        ),
        keyShape,
      )
      .clickable(
        interactionSource = interactionSource,
        indication = ripple(bounded = true),
        role = Role.Button,
        onClick = {
          haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
          onClick()
        },
      ),
    contentAlignment = Alignment.Center,
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.titleLarge.copy(
        fontFeatureSettings = "tnum",
        fontWeight = FontWeight.Medium,
      ),
      color = glass.ink,
    )
  }
}

@Composable
private fun KeypadIconButton(
  onClick: () -> Unit,
  contentDescription: String,
  modifier: Modifier = Modifier,
) {
  val glass = LocalGlassColors.current
  val haptic = LocalHapticFeedback.current
  val keyShape = RoundedCornerShape(Radii.sm)
  val interactionSource = remember { MutableInteractionSource() }
  val isPressed by interactionSource.collectIsPressedAsState()
  val pressScale = rememberPressScale(isPressed)

  Box(
    modifier = modifier
      .heightIn(min = Spacing.touchTarget)
      .graphicsLayer {
        scaleX = pressScale
        scaleY = pressScale
      }
      .clip(keyShape)
      .background(if (isPressed) glass.keypadKeyPressedFill else glass.keypadKeyFill)
      .border(
        BorderStroke(
          1.dp,
          Brush.verticalGradient(listOf(glass.specularTop, glass.hairline)),
        ),
        keyShape,
      )
      .clickable(
        interactionSource = interactionSource,
        indication = ripple(bounded = true),
        role = Role.Button,
        onClick = {
          haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
          onClick()
        },
      ),
    contentAlignment = Alignment.Center,
  ) {
    Icon(
      imageVector = Icons.AutoMirrored.Rounded.Backspace,
      contentDescription = contentDescription,
      tint = glass.ink,
      modifier = Modifier.size(21.dp),
    )
  }
}

@Composable
private fun QuickActionChip(
  label: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  leadingIcon: (@Composable () -> Unit)? = null,
) {
  val glass = LocalGlassColors.current
  val haptic = LocalHapticFeedback.current
  val shape = RoundedCornerShape(Radii.sm)
  val interactionSource = remember { MutableInteractionSource() }
  val isPressed by interactionSource.collectIsPressedAsState()
  val pressScale = rememberPressScale(isPressed)

  Row(
    modifier = modifier
      .heightIn(min = Spacing.touchTarget)
      .graphicsLayer {
        scaleX = pressScale
        scaleY = pressScale
      }
      .clip(shape)
      .background(glass.accentStart.copy(alpha = if (glass.isDark) 0.16f else 0.10f))
      .border(
        BorderStroke(1.dp, glass.accentStart.copy(alpha = 0.30f)),
        shape,
      )
      .clickable(
        interactionSource = interactionSource,
        indication = ripple(bounded = true),
        role = Role.Button,
        onClick = {
          haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
          onClick()
        },
      )
      .padding(horizontal = Spacing.xs),
    horizontalArrangement = Arrangement.spacedBy(Spacing.xxs, Alignment.CenterHorizontally),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    leadingIcon?.invoke()
    Text(
      text = label,
      style = MaterialTheme.typography.labelLarge,
      color = glass.ink,
      maxLines = 1,
    )
  }
}

@Composable
private fun rememberPressScale(isPressed: Boolean): Float {
  val reduceMotion = LocalReduceMotion.current
  val scale by animateFloatAsState(
    targetValue = if (isPressed && !reduceMotion) 0.94f else 1f,
    animationSpec = spring(
      dampingRatio = Spring.DampingRatioMediumBouncy,
      stiffness = Spring.StiffnessMedium,
    ),
    label = "keypadPressScale",
  )
  return scale
}

@Preview(showBackground = true)
@Composable
private fun NumericKeypadLightPreview() {
  BalanceWaveTheme {
    Box(modifier = Modifier.padding(Spacing.md)) {
      LiquidGlassNumericKeypad(
        activeTarget = ActiveInputTarget.AMOUNT,
        onDigit = {},
        onDotOrPlus = {},
        onBackspace = {},
        onClear = {},
        onQuickAmount = {},
        onQuickPrefixPlus92 = {},
        onPastePhone = {},
        onCollapse = {},
      )
    }
  }
}

@Preview(showBackground = true)
@Composable
private fun NumericKeypadDarkPreview() {
  BalanceWaveTheme(themeMode = ThemeMode.DARK) {
    Box(
      modifier = Modifier
        .background(LocalGlassColors.current.canvas)
        .padding(Spacing.md),
    ) {
      LiquidGlassNumericKeypad(
        activeTarget = ActiveInputTarget.PHONE,
        onDigit = {},
        onDotOrPlus = {},
        onBackspace = {},
        onClear = {},
        onQuickAmount = {},
        onQuickPrefixPlus92 = {},
        onPastePhone = {},
        onCollapse = {},
      )
    }
  }
}
