package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.ThemeMode
import com.example.domain.Carrier
import com.example.ui.theme.BalanceWaveTheme
import com.example.ui.theme.LocalGlassColors
import com.example.ui.theme.LocalReduceMotion
import com.example.ui.theme.Radii
import com.example.ui.theme.Spacing
import com.example.ui.theme.accentColors

@Composable
fun CarrierChip(
  carrier: Carrier,
  visible: Boolean,
  showMnpHint: Boolean,
  modifier: Modifier = Modifier,
) {
  val glass = LocalGlassColors.current
  val reduceMotion = LocalReduceMotion.current

  AnimatedVisibility(
    visible = visible,
    enter = if (reduceMotion) {
      fadeIn()
    } else {
      fadeIn() + scaleIn(
        initialScale = 0.84f,
        animationSpec = spring(
          dampingRatio = Spring.DampingRatioMediumBouncy,
          stiffness = Spring.StiffnessMedium,
        ),
      )
    },
    exit = fadeOut() + scaleOut(targetScale = 0.9f),
    modifier = modifier,
  ) {
    val isUnknown = carrier == Carrier.UNKNOWN
    val accent = carrier.accentColors()
    val badgeShape = RoundedCornerShape(Radii.pill)

    val chipBackground = if (isUnknown) {
      glass.glassFillElevated
    } else {
      accent.start.copy(alpha = if (glass.isDark) 0.22f else 0.12f)
    }

    val chipBorder = if (isUnknown) {
      glass.hairline
    } else {
      accent.start.copy(alpha = 0.45f)
    }

    Row(
      modifier = Modifier
        .clip(badgeShape)
        .background(chipBackground)
        .border(BorderStroke(1.dp, chipBorder), badgeShape)
        .padding(horizontal = Spacing.sm, vertical = 6.dp)
        .testTag("carrier_chip"),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
    ) {
      // Custom non-trademarked geometric vector emblem
      Box(
        modifier = Modifier
          .size(26.dp)
          .clip(CircleShape)
          .background(
            if (isUnknown) {
              Brush.linearGradient(listOf(glass.inkSecondary, glass.inkSecondary))
            } else {
              Brush.linearGradient(listOf(accent.start, accent.end))
            },
          ),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          painter = painterResource(carrierIconRes(carrier)),
          contentDescription = carrierLabel(carrier),
          tint = Color.White,
          modifier = Modifier.size(16.dp),
        )
      }

      Column {
        Text(
          text = carrierLabel(carrier),
          style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
          color = glass.ink,
          modifier = Modifier.testTag("carrier_chip_label"),
        )
        if (showMnpHint) {
          Text(
            text = stringResource(R.string.carrier_mnp_note),
            style = MaterialTheme.typography.labelSmall,
            color = glass.inkSecondary,
          )
        }
      }
    }
  }
}

@Composable
fun carrierLabel(carrier: Carrier): String = when (carrier) {
  Carrier.JAZZ -> stringResource(R.string.carrier_jazz)
  Carrier.ZONG -> stringResource(R.string.carrier_zong)
  Carrier.UFONE -> stringResource(R.string.carrier_ufone)
  Carrier.TELENOR -> stringResource(R.string.carrier_telenor)
  Carrier.SCOM -> stringResource(R.string.carrier_scom)
  Carrier.UNKNOWN -> stringResource(R.string.carrier_unknown)
}

private fun carrierIconRes(carrier: Carrier): Int = when (carrier) {
  Carrier.JAZZ -> R.drawable.ic_carrier_jazz
  Carrier.ZONG -> R.drawable.ic_carrier_zong
  Carrier.UFONE -> R.drawable.ic_carrier_ufone
  Carrier.TELENOR -> R.drawable.ic_carrier_telenor
  Carrier.SCOM -> R.drawable.ic_carrier_scom
  Carrier.UNKNOWN -> R.drawable.ic_carrier_unknown
}

@Preview(showBackground = true)
@Composable
private fun CarrierChipLightPreview() {
  BalanceWaveTheme(accentCarrier = Carrier.JAZZ) {
    Row(
      modifier = Modifier.padding(Spacing.md),
      horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
    ) {
      CarrierChip(carrier = Carrier.JAZZ, visible = true, showMnpHint = true)
      CarrierChip(carrier = Carrier.UNKNOWN, visible = true, showMnpHint = false)
    }
  }
}

@Preview(showBackground = true)
@Composable
private fun CarrierChipDarkPreview() {
  BalanceWaveTheme(themeMode = ThemeMode.DARK, accentCarrier = Carrier.SCOM) {
    Row(
      modifier = Modifier
        .background(LocalGlassColors.current.canvas)
        .padding(Spacing.md),
      horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
    ) {
      CarrierChip(carrier = Carrier.SCOM, visible = true, showMnpHint = true)
    }
  }
}
