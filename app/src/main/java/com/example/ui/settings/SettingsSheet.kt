package com.example.ui.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.ReverseRoundingMode
import com.example.core.TaxConfig
import com.example.core.TaxPreset
import com.example.data.ThemeMode
import com.example.ui.components.GlassCard
import com.example.ui.components.IosSwitch
import com.example.ui.theme.BalanceWaveTheme
import com.example.ui.theme.LocalGlassColors
import com.example.ui.theme.Radii
import com.example.ui.theme.Spacing

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsSheet(
  themeMode: ThemeMode,
  taxConfig: TaxConfig,
  openErrorCount: Int = 0,
  onThemeModeSelected: (ThemeMode) -> Unit,
  onTaxPresetSelected: (TaxPreset) -> Unit,
  onReverseRoundingSelected: (ReverseRoundingMode) -> Unit,
  onOpenErrorLogs: () -> Unit = {},
  onDismiss: () -> Unit,
) {
  val glass = LocalGlassColors.current
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    shape = RoundedCornerShape(topStart = Radii.lg, topEnd = Radii.lg),
    containerColor = if (glass.isDark) glass.canvas.copy(alpha = 0.96f) else glass.canvas,
    contentColor = glass.ink,
  ) {
    SettingsSheetContent(
      themeMode = themeMode,
      taxConfig = taxConfig,
      openErrorCount = openErrorCount,
      onThemeModeSelected = onThemeModeSelected,
      onTaxPresetSelected = onTaxPresetSelected,
      onReverseRoundingSelected = onReverseRoundingSelected,
      onOpenErrorLogs = onOpenErrorLogs,
      onDismiss = onDismiss,
    )
  }
}

@Composable
fun SettingsSheetContent(
  themeMode: ThemeMode,
  taxConfig: TaxConfig,
  openErrorCount: Int = 0,
  onThemeModeSelected: (ThemeMode) -> Unit,
  onTaxPresetSelected: (TaxPreset) -> Unit,
  onReverseRoundingSelected: (ReverseRoundingMode) -> Unit,
  onOpenErrorLogs: () -> Unit = {},
  onDismiss: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val glass = LocalGlassColors.current

  Column(
    modifier = modifier
      .fillMaxWidth()
      .verticalScroll(rememberScrollState())
      .navigationBarsPadding()
      .padding(horizontal = Spacing.md)
      .padding(bottom = Spacing.xl)
      .testTag("settings_sheet"),
    verticalArrangement = Arrangement.spacedBy(Spacing.md),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(
        text = stringResource(R.string.settings_title),
        style = MaterialTheme.typography.titleLarge,
        color = glass.ink,
      )
      IconButton(
        onClick = onDismiss,
        modifier = Modifier
          .size(Spacing.touchTarget)
          .testTag("settings_close_button"),
      ) {
        Icon(
          imageVector = Icons.Rounded.Close,
          contentDescription = stringResource(R.string.clear_cd),
          tint = glass.inkSecondary,
        )
      }
    }

    // Appearance Section
    SectionHeader(text = stringResource(R.string.settings_section_appearance))
    GlassCard(cornerRadius = Radii.md, elevated = true) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(Spacing.md),
        verticalArrangement = Arrangement.spacedBy(Spacing.sm),
      ) {
        Text(
          text = stringResource(R.string.settings_theme_label),
          style = MaterialTheme.typography.bodyMedium,
          color = glass.ink,
        )
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
        ) {
          ThemeOptionPill(
            label = stringResource(R.string.theme_system),
            selected = themeMode == ThemeMode.SYSTEM,
            onClick = { onThemeModeSelected(ThemeMode.SYSTEM) },
            modifier = Modifier
              .weight(1f)
              .testTag("theme_system"),
          )
          ThemeOptionPill(
            label = stringResource(R.string.theme_light),
            selected = themeMode == ThemeMode.LIGHT,
            onClick = { onThemeModeSelected(ThemeMode.LIGHT) },
            modifier = Modifier
              .weight(1f)
              .testTag("theme_light"),
          )
          ThemeOptionPill(
            label = stringResource(R.string.theme_dark),
            selected = themeMode == ThemeMode.DARK,
            onClick = { onThemeModeSelected(ThemeMode.DARK) },
            modifier = Modifier
              .weight(1f)
              .testTag("theme_dark"),
          )
        }
      }
    }

    // Tax & Calculation Section
    SectionHeader(text = stringResource(R.string.settings_section_tax))
    GlassCard(cornerRadius = Radii.md, elevated = true) {
      Column(modifier = Modifier.fillMaxWidth()) {
        TaxModelOptionRow(
          title = stringResource(R.string.tax_model_15_inclusive),
          subtitle = stringResource(R.string.tax_model_15_inclusive_desc),
          selected = taxConfig.preset == TaxPreset.FED_15_INCLUSIVE,
          onClick = { onTaxPresetSelected(TaxPreset.FED_15_INCLUSIVE) },
          modifier = Modifier.testTag("tax_preset_15_inclusive"),
        )
        HorizontalDivider(color = glass.hairline, modifier = Modifier.padding(horizontal = Spacing.md))
        TaxModelOptionRow(
          title = stringResource(R.string.tax_model_135_inclusive),
          subtitle = stringResource(R.string.tax_model_135_inclusive_desc),
          selected = taxConfig.preset == TaxPreset.FED_135_INCLUSIVE,
          onClick = { onTaxPresetSelected(TaxPreset.FED_135_INCLUSIVE) },
          modifier = Modifier.testTag("tax_preset_135_inclusive"),
        )
        HorizontalDivider(color = glass.hairline, modifier = Modifier.padding(horizontal = Spacing.md))
        TaxModelOptionRow(
          title = stringResource(R.string.tax_model_135_subtractive),
          subtitle = stringResource(R.string.tax_model_135_subtractive_desc),
          selected = taxConfig.preset == TaxPreset.FED_135_SUBTRACTIVE,
          onClick = { onTaxPresetSelected(TaxPreset.FED_135_SUBTRACTIVE) },
          modifier = Modifier.testTag("tax_preset_135_subtractive"),
        )
      }
    }

    // Reverse mode rounding toggle
    GlassCard(cornerRadius = Radii.md, elevated = true) {
      val ceilEnabled = taxConfig.reverseRounding == ReverseRoundingMode.CEILING_WHOLE_RUPEE
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = Spacing.md, vertical = Spacing.sm),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(
          modifier = Modifier
            .weight(1f)
            .padding(end = Spacing.sm),
          verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
          Text(
            text = stringResource(R.string.settings_reverse_rounding_label),
            style = MaterialTheme.typography.bodyMedium,
            color = glass.ink,
          )
          Text(
            text = if (ceilEnabled) {
              stringResource(R.string.rounding_whole_rupee_desc)
            } else {
              stringResource(R.string.rounding_two_decimals_desc)
            },
            style = MaterialTheme.typography.bodySmall,
            color = glass.inkSecondary,
          )
        }
        IosSwitch(
          checked = ceilEnabled,
          onCheckedChange = { enabled ->
            onReverseRoundingSelected(
              if (enabled) ReverseRoundingMode.CEILING_WHOLE_RUPEE
              else ReverseRoundingMode.HALF_UP_TWO_DECIMALS,
            )
          },
          contentDescriptionText = stringResource(R.string.rounding_whole_rupee),
          modifier = Modifier.testTag("reverse_rounding_switch"),
        )
      }
    }

    // Diagnostics & Error Logs Section
    SectionHeader(text = stringResource(R.string.settings_section_diagnostics))
    GlassCard(cornerRadius = Radii.md, elevated = true) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .heightIn(min = 60.dp)
          .clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = ripple(bounded = true),
            role = Role.Button,
            onClick = onOpenErrorLogs,
          )
          .padding(horizontal = Spacing.md, vertical = Spacing.sm)
          .testTag("settings_error_logs_row"),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(
          modifier = Modifier.weight(1f),
          horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Box(
            modifier = Modifier
              .size(36.dp)
              .clip(CircleShape)
              .background(
                (if (openErrorCount > 0) glass.error else glass.accentStart)
                  .copy(alpha = if (glass.isDark) 0.22f else 0.12f),
              ),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              painter = painterResource(R.drawable.ic_diagnostics),
              contentDescription = null,
              tint = if (openErrorCount > 0) glass.error else glass.accentStart,
              modifier = Modifier.size(18.dp),
            )
          }
          Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
              text = stringResource(R.string.settings_error_logs),
              style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
              color = glass.ink,
            )
            Text(
              text = if (openErrorCount > 0) {
                stringResource(R.string.settings_error_logs_desc_count, openErrorCount)
              } else {
                stringResource(R.string.settings_error_logs_desc_empty)
              },
              style = MaterialTheme.typography.bodySmall,
              color = if (openErrorCount > 0) glass.error else glass.inkSecondary,
            )
          }
        }

        Row(
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          if (openErrorCount > 0) {
            Box(
              modifier = Modifier
                .clip(RoundedCornerShape(Radii.pill))
                .background(glass.error.copy(alpha = if (glass.isDark) 0.26f else 0.14f))
                .padding(horizontal = 8.dp, vertical = 2.dp)
                .testTag("settings_error_count_badge"),
            ) {
              Text(
                text = openErrorCount.toString(),
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = if (glass.isDark) glass.ink else glass.error,
              )
            }
          }
          Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = glass.inkSecondary,
          )
        }
      }
    }

    // About & Disclaimer
    SectionHeader(text = stringResource(R.string.settings_section_about))
    GlassCard(cornerRadius = Radii.md) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(Spacing.md),
        verticalArrangement = Arrangement.spacedBy(Spacing.sm),
      ) {
        Row(
          horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Icon(
            painter = painterResource(R.drawable.ic_wave_shield),
            contentDescription = null,
            tint = glass.accentStart,
            modifier = Modifier.size(18.dp),
          )
          Text(
            text = stringResource(R.string.about_formula_title),
            style = MaterialTheme.typography.titleMedium,
            color = glass.ink,
          )
        }
        Text(
          text = stringResource(R.string.about_formula_body),
          style = MaterialTheme.typography.bodySmall,
          color = glass.inkSecondary,
        )

        HorizontalDivider(color = glass.hairline)

        Row(
          horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Icon(
            imageVector = Icons.Rounded.Info,
            contentDescription = null,
            tint = glass.inkSecondary,
            modifier = Modifier.size(18.dp),
          )
          Text(
            text = stringResource(R.string.disclaimer_title),
            style = MaterialTheme.typography.titleMedium,
            color = glass.ink,
          )
        }
        Text(
          text = stringResource(R.string.disclaimer_body),
          style = MaterialTheme.typography.bodySmall,
          color = glass.inkSecondary,
        )
      }
    }

    Spacer(modifier = Modifier.height(Spacing.xs))
  }
}

@Composable
private fun SectionHeader(text: String) {
  Text(
    text = text.uppercase(),
    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
    color = LocalGlassColors.current.inkSecondary,
    modifier = Modifier.padding(horizontal = Spacing.xxs),
  )
}

@Composable
private fun ThemeOptionPill(
  label: String,
  selected: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val glass = LocalGlassColors.current
  val shape = RoundedCornerShape(Radii.sm)
  Box(
    modifier = modifier
      .heightIn(min = Spacing.touchTarget)
      .clip(shape)
      .background(
        if (selected) glass.accentStart.copy(alpha = if (glass.isDark) 0.28f else 0.16f)
        else glass.keypadKeyFill,
      )
      .border(
        BorderStroke(
          1.dp,
          if (selected) glass.accentStart else glass.hairline,
        ),
        shape,
      )
      .clickable(
        interactionSource = remember { MutableInteractionSource() },
        indication = ripple(bounded = true),
        role = Role.RadioButton,
        onClick = onClick,
      )
      .padding(horizontal = Spacing.xs),
    contentAlignment = Alignment.Center,
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.labelLarge.copy(
        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
      ),
      color = if (selected) glass.ink else glass.inkSecondary,
      maxLines = 1,
    )
  }
}

@Composable
private fun TaxModelOptionRow(
  title: String,
  subtitle: String,
  selected: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val glass = LocalGlassColors.current
  Row(
    modifier = modifier
      .fillMaxWidth()
      .heightIn(min = 56.dp)
      .clickable(
        interactionSource = remember { MutableInteractionSource() },
        indication = ripple(bounded = true),
        role = Role.RadioButton,
        onClick = onClick,
      )
      .padding(horizontal = Spacing.md, vertical = Spacing.sm),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Column(
      modifier = Modifier
        .weight(1f)
        .padding(end = Spacing.sm),
      verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
      Text(
        text = title,
        style = MaterialTheme.typography.bodyMedium.copy(
          fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
        ),
        color = glass.ink,
      )
      Text(
        text = subtitle,
        style = MaterialTheme.typography.bodySmall,
        color = glass.inkSecondary,
      )
    }

    if (selected) {
      Icon(
        imageVector = Icons.Rounded.Check,
        contentDescription = null,
        tint = glass.accentStart,
        modifier = Modifier.size(20.dp),
      )
    }
  }
}

@Preview(showBackground = true)
@Composable
private fun SettingsSheetLightPreview() {
  BalanceWaveTheme {
    Box(modifier = Modifier.background(LocalGlassColors.current.canvas)) {
      SettingsSheetContent(
        themeMode = ThemeMode.SYSTEM,
        taxConfig = TaxConfig(),
        openErrorCount = 2,
        onThemeModeSelected = {},
        onTaxPresetSelected = {},
        onReverseRoundingSelected = {},
        onOpenErrorLogs = {},
        onDismiss = {},
      )
    }
  }
}

@Preview(showBackground = true)
@Composable
private fun SettingsSheetDarkPreview() {
  BalanceWaveTheme(themeMode = ThemeMode.DARK) {
    Box(modifier = Modifier.background(LocalGlassColors.current.canvas)) {
      SettingsSheetContent(
        themeMode = ThemeMode.DARK,
        taxConfig = TaxConfig(
          preset = TaxPreset.FED_135_INCLUSIVE,
          reverseRounding = ReverseRoundingMode.HALF_UP_TWO_DECIMALS,
        ),
        openErrorCount = 0,
        onThemeModeSelected = {},
        onTaxPresetSelected = {},
        onReverseRoundingSelected = {},
        onOpenErrorLogs = {},
        onDismiss = {},
      )
    }
  }
}
