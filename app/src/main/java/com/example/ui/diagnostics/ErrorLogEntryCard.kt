package com.example.ui.diagnostics

import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.diagnostics.ErrorCause
import com.example.diagnostics.ErrorLogItem
import com.example.diagnostics.ErrorSeverity
import com.example.diagnostics.ErrorStatus
import com.example.diagnostics.LogExporter
import com.example.ui.components.GlassCard
import com.example.ui.theme.LocalGlassColors
import com.example.ui.theme.LocalReduceMotion
import com.example.ui.theme.Palette
import com.example.ui.theme.Radii
import com.example.ui.theme.Spacing

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ErrorLogEntryCard(
  item: ErrorLogItem,
  expanded: Boolean,
  onToggleExpand: () -> Unit,
  onStatusChanged: (ErrorStatus) -> Unit,
  onCopyEntry: () -> Unit,
  onShareEntry: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val glass = LocalGlassColors.current
  val reduceMotion = LocalReduceMotion.current
  val severityTint = severityColor(item.severity, glass.isDark)
  val borderTint = if (item.severity == ErrorSeverity.FATAL || item.severity == ErrorSeverity.ERROR) {
    severityTint.copy(alpha = 0.55f)
  } else {
    null
  }

  GlassCard(
    cornerRadius = Radii.md,
    elevated = expanded,
    borderAccent = borderTint,
    modifier = modifier
      .fillMaxWidth()
      .then(
        if (reduceMotion) Modifier
        else Modifier.animateContentSize(
          animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow,
          ),
        ),
      )
      .testTag("error_log_card_${item.id}"),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth(),
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = ripple(bounded = true),
            role = Role.Button,
            onClick = onToggleExpand,
          )
          .padding(Spacing.md)
          .testTag("error_log_card_header_${item.id}"),
        verticalArrangement = Arrangement.spacedBy(Spacing.xs),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f),
          ) {
            Box(
              modifier = Modifier
                .size(28.dp)
                .clip(CircleShape)
                .background(severityTint.copy(alpha = if (glass.isDark) 0.22f else 0.14f)),
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                painter = painterResource(severityIconRes(item.severity)),
                contentDescription = severityLabel(item.severity),
                tint = severityTint,
                modifier = Modifier.size(16.dp),
              )
            }

            BadgePill(
              text = severityLabel(item.severity),
              tint = severityTint,
            )

            BadgePill(
              text = causeLabel(item.cause),
              tint = glass.accentStart,
              iconRes = causeIconRes(item.cause),
            )
          }

          Row(
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            BadgePill(
              text = statusLabel(item.status),
              tint = statusColor(item.status, glass.isDark),
            )
            Icon(
              imageVector = if (expanded) {
                Icons.Rounded.KeyboardArrowUp
              } else {
                Icons.Rounded.KeyboardArrowDown
              },
              contentDescription = if (expanded) {
                stringResource(R.string.error_log_collapse_cd)
              } else {
                stringResource(R.string.error_log_expand_cd)
              },
              tint = glass.inkSecondary,
              modifier = Modifier.size(20.dp),
            )
          }
        }

        Text(
          text = item.errorMessage,
          style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
          color = glass.ink,
          maxLines = if (expanded) Int.MAX_VALUE else 2,
          overflow = TextOverflow.Ellipsis,
        )

        Text(
          text = LogExporter.formatTimestampReadable(item.timestampMs),
          style = MaterialTheme.typography.labelSmall,
          color = glass.inkSecondary,
        )
      }

      AnimatedVisibility(
        visible = expanded,
        enter = fadeIn() + expandVertically(),
        exit = fadeOut() + shrinkVertically(),
      ) {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = Spacing.md)
            .padding(bottom = Spacing.md),
          verticalArrangement = Arrangement.spacedBy(Spacing.xs),
        ) {
          HorizontalDivider(color = glass.hairline)

          MetadataRow(
            label = stringResource(R.string.error_log_field_timestamp),
            value = LogExporter.formatTimestampReadable(item.timestampMs),
          )
          MetadataRow(
            label = stringResource(R.string.error_log_field_app_version),
            value = item.appVersion,
          )
          MetadataRow(
            label = stringResource(R.string.error_log_field_device),
            value = item.deviceModel,
          )
          MetadataRow(
            label = stringResource(R.string.error_log_field_os),
            value = item.osVersion,
          )
          MetadataRow(
            label = stringResource(R.string.error_log_field_cause),
            value = causeLabel(item.cause),
          )

          if (item.contextInfo.isNotBlank()) {
            MetadataBlock(
              label = stringResource(R.string.error_log_field_context),
              value = item.contextInfo,
            )
          }

          MetadataBlock(
            label = stringResource(R.string.error_log_field_repro),
            value = item.reproSteps.ifBlank { stringResource(R.string.error_log_no_repro) },
          )

          if (item.stackTrace.isNotBlank()) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
              Text(
                text = stringResource(R.string.error_log_field_trace),
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = glass.inkSecondary,
              )
              Box(
                modifier = Modifier
                  .fillMaxWidth()
                  .clip(RoundedCornerShape(Radii.sm))
                  .background(glass.canvas.copy(alpha = if (glass.isDark) 0.55f else 0.72f))
                  .border(BorderStroke(1.dp, glass.hairline), RoundedCornerShape(Radii.sm))
                  .horizontalScroll(rememberScrollState())
                  .padding(Spacing.xs),
              ) {
                Text(
                  text = item.stackTrace,
                  style = MaterialTheme.typography.bodySmall.copy(
                    fontFamily = FontFamily.Monospace,
                  ),
                  color = glass.ink,
                )
              }
            }
          }

          // Status toggle pills
          FlowRow(
            modifier = Modifier
              .fillMaxWidth()
              .padding(top = Spacing.xxs),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            ErrorStatus.entries.forEach { status ->
              val selected = item.status == status
              val pillTint = statusColor(status, glass.isDark)
              Box(
                modifier = Modifier
                  .heightIn(min = Spacing.touchTarget)
                  .clip(RoundedCornerShape(Radii.pill))
                  .background(
                    if (selected) pillTint.copy(alpha = if (glass.isDark) 0.28f else 0.16f)
                    else glass.keypadKeyFill,
                  )
                  .border(
                    BorderStroke(1.dp, if (selected) pillTint else glass.hairline),
                    RoundedCornerShape(Radii.pill),
                  )
                  .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = ripple(bounded = true),
                    role = Role.RadioButton,
                    onClick = { onStatusChanged(status) },
                  )
                  .padding(horizontal = Spacing.sm)
                  .testTag("status_toggle_${item.id}_${status.name}"),
                contentAlignment = Alignment.Center,
              ) {
                Text(
                  text = statusLabel(status),
                  style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                  ),
                  color = if (selected) glass.ink else glass.inkSecondary,
                )
              }
            }
          }

          // Per-entry Copy / Share actions
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
          ) {
            EntryActionPill(
              label = stringResource(R.string.error_log_copy_entry),
              icon = {
                Icon(
                  imageVector = Icons.Rounded.ContentCopy,
                  contentDescription = null,
                  tint = glass.ink,
                  modifier = Modifier.size(16.dp),
                )
              },
              onClick = onCopyEntry,
              modifier = Modifier
                .weight(1f)
                .testTag("error_log_copy_entry_${item.id}"),
            )
            EntryActionPill(
              label = stringResource(R.string.error_log_share_entry),
              icon = {
                Icon(
                  imageVector = Icons.Rounded.Share,
                  contentDescription = null,
                  tint = glass.ink,
                  modifier = Modifier.size(16.dp),
                )
              },
              onClick = onShareEntry,
              modifier = Modifier
                .weight(1f)
                .testTag("error_log_share_entry_${item.id}"),
            )
          }
        }
      }
    }
  }
}

@Composable
private fun MetadataRow(
  label: String,
  value: String,
) {
  val glass = LocalGlassColors.current
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.Top,
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall,
      color = glass.inkSecondary,
      modifier = Modifier.padding(end = Spacing.sm),
    )
    Text(
      text = value,
      style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
      color = glass.ink,
    )
  }
}

@Composable
private fun MetadataBlock(
  label: String,
  value: String,
) {
  val glass = LocalGlassColors.current
  Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
      color = glass.inkSecondary,
    )
    Text(
      text = value,
      style = MaterialTheme.typography.bodySmall,
      color = glass.ink,
    )
  }
}

@Composable
private fun BadgePill(
  text: String,
  tint: Color,
  @DrawableRes iconRes: Int? = null,
) {
  val glass = LocalGlassColors.current
  Row(
    modifier = Modifier
      .clip(RoundedCornerShape(Radii.pill))
      .background(tint.copy(alpha = if (glass.isDark) 0.22f else 0.12f))
      .border(
        BorderStroke(0.75.dp, tint.copy(alpha = 0.35f)),
        RoundedCornerShape(Radii.pill),
      )
      .padding(horizontal = 8.dp, vertical = 3.dp),
    horizontalArrangement = Arrangement.spacedBy(4.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    if (iconRes != null) {
      Icon(
        painter = painterResource(iconRes),
        contentDescription = null,
        tint = tint,
        modifier = Modifier.size(12.dp),
      )
    }
    Text(
      text = text,
      style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
      color = if (glass.isDark) glass.ink else tint,
      maxLines = 1,
    )
  }
}

@Composable
private fun EntryActionPill(
  label: String,
  icon: @Composable () -> Unit,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val glass = LocalGlassColors.current
  val shape = RoundedCornerShape(Radii.sm)
  Row(
    modifier = modifier
      .heightIn(min = Spacing.touchTarget)
      .clip(shape)
      .background(glass.keypadKeyFill)
      .border(BorderStroke(1.dp, glass.hairline), shape)
      .clickable(
        interactionSource = remember { MutableInteractionSource() },
        indication = ripple(bounded = true),
        role = Role.Button,
        onClick = onClick,
      )
      .padding(horizontal = Spacing.sm),
    horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    icon()
    Text(
      text = label,
      style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
      color = glass.ink,
      maxLines = 1,
    )
  }
}

@Composable
internal fun severityLabel(severity: ErrorSeverity): String = when (severity) {
  ErrorSeverity.FATAL -> stringResource(R.string.severity_fatal)
  ErrorSeverity.ERROR -> stringResource(R.string.severity_error)
  ErrorSeverity.WARNING -> stringResource(R.string.severity_warning)
  ErrorSeverity.INFO -> stringResource(R.string.severity_info)
}

@Composable
internal fun causeLabel(cause: ErrorCause): String = when (cause) {
  ErrorCause.APP -> stringResource(R.string.cause_app)
  ErrorCause.DEVICE -> stringResource(R.string.cause_device)
  ErrorCause.NETWORK -> stringResource(R.string.cause_network)
  ErrorCause.THIRD_PARTY -> stringResource(R.string.cause_third_party)
  ErrorCause.UNKNOWN -> stringResource(R.string.cause_unknown)
}

@Composable
internal fun statusLabel(status: ErrorStatus): String = when (status) {
  ErrorStatus.OPEN -> stringResource(R.string.status_open)
  ErrorStatus.INVESTIGATING -> stringResource(R.string.status_investigating)
  ErrorStatus.RESOLVED -> stringResource(R.string.status_resolved)
}

internal fun severityColor(severity: ErrorSeverity, isDark: Boolean): Color = when (severity) {
  ErrorSeverity.FATAL, ErrorSeverity.ERROR ->
    if (isDark) Palette.ErrorRedDark else Palette.ErrorRedLight
  ErrorSeverity.WARNING -> Color(if (isDark) 0xFFFBBF24 else 0xFFD97706)
  ErrorSeverity.INFO -> Color(if (isDark) 0xFF38BDF8 else 0xFF0284C7)
}

internal fun statusColor(status: ErrorStatus, isDark: Boolean): Color = when (status) {
  ErrorStatus.OPEN -> if (isDark) Palette.ErrorRedDark else Palette.ErrorRedLight
  ErrorStatus.INVESTIGATING -> Color(if (isDark) 0xFFFBBF24 else 0xFFD97706)
  ErrorStatus.RESOLVED -> if (isDark) Palette.SuccessEmeraldDark else Palette.SuccessEmeraldLight
}

@DrawableRes
internal fun severityIconRes(severity: ErrorSeverity): Int = when (severity) {
  ErrorSeverity.FATAL -> R.drawable.ic_severity_fatal
  ErrorSeverity.ERROR -> R.drawable.ic_severity_error
  ErrorSeverity.WARNING -> R.drawable.ic_severity_warning
  ErrorSeverity.INFO -> R.drawable.ic_severity_info
}

@DrawableRes
internal fun causeIconRes(cause: ErrorCause): Int = when (cause) {
  ErrorCause.APP -> R.drawable.ic_cause_app
  ErrorCause.DEVICE -> R.drawable.ic_cause_device
  ErrorCause.NETWORK -> R.drawable.ic_cause_network
  ErrorCause.THIRD_PARTY -> R.drawable.ic_cause_third_party
  ErrorCause.UNKNOWN -> R.drawable.ic_cause_unknown
}
