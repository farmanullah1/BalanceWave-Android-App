package com.example.ui.components

import android.os.Build
import android.view.HapticFeedbackConstants
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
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
import androidx.compose.material.icons.rounded.Check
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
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

@Composable
fun CopyPill(
  enabled: Boolean,
  showCopiedToast: Boolean,
  onCopyClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val glass = LocalGlassColors.current
  val reduceMotion = LocalReduceMotion.current
  val view = LocalView.current
  val pillShape = RoundedCornerShape(Radii.pill)
  val copyCd = stringResource(R.string.copy_cd)
  val interactionSource = remember { MutableInteractionSource() }
  val isPressed by interactionSource.collectIsPressedAsState()
  val pressScale by animateFloatAsState(
    targetValue = if (isPressed && enabled && !reduceMotion) 0.96f else 1f,
    animationSpec = spring(
      dampingRatio = Spring.DampingRatioMediumBouncy,
      stiffness = Spring.StiffnessMedium,
    ),
    label = "copyPillScale",
  )

  Column(
    modifier = modifier,
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.spacedBy(Spacing.xs),
  ) {
    AnimatedVisibility(
      visible = showCopiedToast,
      enter = if (reduceMotion) {
        fadeIn()
      } else {
        fadeIn() + slideInVertically { it / 2 } + scaleIn(
          initialScale = 0.86f,
          animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium,
          ),
        )
      },
      exit = fadeOut() + slideOutVertically { it / 2 } + scaleOut(targetScale = 0.9f),
    ) {
      Row(
        modifier = Modifier
          .shadow(12.dp, pillShape)
          .clip(pillShape)
          .background(glass.ink)
          .padding(horizontal = Spacing.md, vertical = Spacing.xs)
          .testTag("copied_toast"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
      ) {
        Icon(
          imageVector = Icons.Rounded.Check,
          contentDescription = null,
          tint = glass.success,
          modifier = Modifier.size(16.dp),
        )
        Text(
          text = stringResource(R.string.copied_toast),
          style = MaterialTheme.typography.labelLarge,
          color = glass.canvas,
        )
      }
    }

    val containerBrush = if (enabled) {
      Brush.horizontalGradient(listOf(glass.accentStart, glass.accentEnd))
    } else {
      Brush.horizontalGradient(listOf(glass.glassFill, glass.glassFill))
    }

    Box(
      modifier = Modifier
        .fillMaxWidth()
        .heightIn(min = 50.dp)
        .graphicsLayer {
          scaleX = pressScale
          scaleY = pressScale
        }
        .shadow(
          elevation = if (enabled) 18.dp else 4.dp,
          shape = pillShape,
          ambientColor = if (enabled) glass.accentStart.copy(alpha = 0.45f) else glass.shadowColor,
          spotColor = if (enabled) glass.accentEnd.copy(alpha = 0.45f) else glass.shadowColor,
        )
        .clip(pillShape)
        .background(containerBrush)
        .border(
          BorderStroke(
            1.dp,
            if (enabled) Color.White.copy(alpha = 0.40f) else glass.hairline,
          ),
          pillShape,
        )
        .semantics { contentDescription = copyCd }
        .clickable(
          enabled = enabled,
          interactionSource = interactionSource,
          indication = ripple(bounded = true, color = Color.White),
          role = Role.Button,
          onClick = {
            val constant = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
              HapticFeedbackConstants.CONFIRM
            } else {
              HapticFeedbackConstants.KEYBOARD_TAP
            }
            view.performHapticFeedback(constant)
            onCopyClick()
          },
        )
        .padding(horizontal = Spacing.xl, vertical = Spacing.sm)
        .testTag("copy_pill_button"),
      contentAlignment = Alignment.Center,
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
      ) {
        Icon(
          painter = painterResource(R.drawable.ic_copy_receipt),
          contentDescription = null,
          tint = if (enabled) Color.White else glass.inkSecondary.copy(alpha = 0.6f),
          modifier = Modifier.size(18.dp),
        )
        Text(
          text = stringResource(R.string.copy_button),
          style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
          color = if (enabled) Color.White else glass.inkSecondary.copy(alpha = 0.6f),
        )
      }
    }
  }
}

@Preview(showBackground = true)
@Composable
private fun CopyPillLightPreview() {
  BalanceWaveTheme {
    Box(modifier = Modifier.padding(Spacing.md)) {
      CopyPill(enabled = true, showCopiedToast = true, onCopyClick = {})
    }
  }
}

@Preview(showBackground = true)
@Composable
private fun CopyPillDarkPreview() {
  BalanceWaveTheme(themeMode = ThemeMode.DARK) {
    Box(
      modifier = Modifier
        .background(LocalGlassColors.current.canvas)
        .padding(Spacing.md),
    ) {
      CopyPill(enabled = false, showCopiedToast = false, onCopyClick = {})
    }
  }
}
