package com.example.ui.diagnostics

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.ThemeMode
import com.example.diagnostics.ErrorCause
import com.example.diagnostics.ErrorLogItem
import com.example.diagnostics.ErrorSeverity
import com.example.diagnostics.ErrorStatus
import com.example.diagnostics.ExportFormat
import com.example.diagnostics.LogExporter
import com.example.ui.components.GlassCard
import com.example.ui.components.WaveBackground
import com.example.ui.theme.BalanceWaveTheme
import com.example.ui.theme.LocalGlassColors
import com.example.ui.theme.Palette
import com.example.ui.theme.Radii
import com.example.ui.theme.Spacing

@Composable
fun ErrorLogScreen(
  state: ErrorLogUiState,
  onBack: () -> Unit,
  onSearchQueryChanged: (String) -> Unit,
  onSeveritySelected: (ErrorSeverity?) -> Unit,
  onCauseSelected: (ErrorCause?) -> Unit,
  onStatusSelected: (ErrorStatus?) -> Unit,
  onResetFilters: () -> Unit,
  onToggleExpanded: (Long) -> Unit,
  onUpdateStatus: (Long, ErrorStatus) -> Unit,
  onRequestClearAll: () -> Unit,
  onDismissClearAll: () -> Unit,
  onConfirmClearAll: () -> Unit,
  onCopyCompleted: () -> Unit,
  onExportError: (Throwable) -> Unit,
  modifier: Modifier = Modifier,
) {
  BackHandler(onBack = onBack)

  val context = LocalContext.current
  val clipboardManager = LocalClipboardManager.current
  val glass = LocalGlassColors.current
  val listState = rememberLazyListState()
  val chooserTitle = stringResource(R.string.error_log_share_chooser)

  val shareEntries: (List<ErrorLogItem>, ExportFormat) -> Unit = { entries, format ->
    if (entries.isNotEmpty()) {
      runCatching {
        val uri = LogExporter.exportToShareUri(context, entries, format)
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
          type = format.mimeType
          putExtra(Intent.EXTRA_STREAM, uri)
          addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(shareIntent, chooserTitle))
      }.onFailure { throwable ->
        onExportError(throwable)
      }
    }
  }

  val copyEntries: (List<ErrorLogItem>) -> Unit = { entries ->
    if (entries.isNotEmpty()) {
      val report = LogExporter.formatAsText(entries)
      clipboardManager.setText(AnnotatedString(report))
      onCopyCompleted()
    }
  }

  Box(
    modifier = modifier
      .fillMaxSize()
      .testTag("error_log_screen"),
  ) {
    WaveBackground(scrollParallaxPx = listState.firstVisibleItemScrollOffset.toFloat())

    Column(
      modifier = Modifier
        .fillMaxSize()
        .statusBarsPadding()
        .navigationBarsPadding()
        .padding(horizontal = Spacing.md),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Column(
        modifier = Modifier
          .widthIn(max = 760.dp)
          .fillMaxSize(),
      ) {
        Spacer(modifier = Modifier.height(Spacing.xxs))

        // Top Bar
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = Spacing.xxs),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Row(
            horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f),
          ) {
            Box(
              modifier = Modifier
                .size(Spacing.touchTarget)
                .clip(CircleShape)
                .background(glass.glassFillElevated)
                .border(BorderStroke(1.dp, glass.hairline), CircleShape)
                .clickable(
                  interactionSource = remember { MutableInteractionSource() },
                  indication = ripple(bounded = true),
                  role = Role.Button,
                  onClick = onBack,
                )
                .testTag("error_log_back_button"),
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = stringResource(R.string.back_cd),
                tint = glass.ink,
                modifier = Modifier.size(20.dp),
              )
            }

            Column {
              Text(
                text = stringResource(R.string.error_log_title),
                style = MaterialTheme.typography.titleLarge,
                color = glass.ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              Text(
                text = stringResource(R.string.error_log_subtitle),
                style = MaterialTheme.typography.labelSmall,
                color = glass.inkSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }

          Box(
            modifier = Modifier
              .size(Spacing.touchTarget)
              .clip(CircleShape)
              .background(glass.glassFillElevated)
              .border(BorderStroke(1.dp, glass.hairline), CircleShape)
              .clickable(
                enabled = state.allCount > 0,
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(bounded = true),
                role = Role.Button,
                onClick = onRequestClearAll,
              )
              .testTag("error_log_clear_all_button"),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector = Icons.Rounded.DeleteOutline,
              contentDescription = stringResource(R.string.error_log_clear_all),
              tint = if (state.allCount > 0) glass.error else glass.inkSecondary.copy(alpha = 0.4f),
              modifier = Modifier.size(20.dp),
            )
          }
        }

        AnimatedVisibility(
          visible = state.showCopiedToast,
          enter = fadeIn(),
          exit = fadeOut(),
        ) {
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .padding(vertical = 4.dp)
              .clip(RoundedCornerShape(Radii.pill))
              .background(glass.success.copy(alpha = if (glass.isDark) 0.24f else 0.14f))
              .border(
                BorderStroke(1.dp, glass.success.copy(alpha = 0.45f)),
                RoundedCornerShape(Radii.pill),
              )
              .padding(horizontal = Spacing.md, vertical = 6.dp)
              .testTag("error_log_copied_toast"),
            contentAlignment = Alignment.Center,
          ) {
            Text(
              text = stringResource(R.string.error_log_copied),
              style = MaterialTheme.typography.labelLarge,
              color = if (glass.isDark) glass.ink else glass.success,
            )
          }
        }

        Spacer(modifier = Modifier.height(Spacing.xs))

        // Summary Stats Row
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
        ) {
          StatGlassCard(
            label = stringResource(R.string.error_log_stat_total),
            value = state.allCount.toString(),
            accent = glass.accentStart,
            modifier = Modifier.weight(1f),
          )
          StatGlassCard(
            label = stringResource(R.string.error_log_stat_open),
            value = state.openCount.toString(),
            accent = Color(if (glass.isDark) 0xFFFBBF24 else 0xFFD97706),
            modifier = Modifier.weight(1f),
          )
          StatGlassCard(
            label = stringResource(R.string.error_log_stat_critical),
            value = state.criticalCount.toString(),
            accent = glass.error,
            modifier = Modifier.weight(1f),
          )
        }

        Spacer(modifier = Modifier.height(Spacing.xs))

        // Secure Export & Copy Bar
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
        ) {
          ToolbarActionButton(
            label = stringResource(R.string.error_log_export_json),
            enabled = state.filteredLogs.isNotEmpty(),
            icon = {
              Icon(
                imageVector = Icons.Rounded.Share,
                contentDescription = null,
                tint = glass.accentStart,
                modifier = Modifier.size(16.dp),
              )
            },
            onClick = { shareEntries(state.filteredLogs, ExportFormat.JSON) },
            modifier = Modifier
              .weight(1f)
              .testTag("error_log_share_json"),
          )
          ToolbarActionButton(
            label = stringResource(R.string.error_log_export_txt),
            enabled = state.filteredLogs.isNotEmpty(),
            icon = {
              Icon(
                imageVector = Icons.Rounded.Description,
                contentDescription = null,
                tint = glass.accentEnd,
                modifier = Modifier.size(16.dp),
              )
            },
            onClick = { shareEntries(state.filteredLogs, ExportFormat.TEXT) },
            modifier = Modifier
              .weight(1f)
              .testTag("error_log_share_text"),
          )
          ToolbarActionButton(
            label = stringResource(R.string.error_log_copy_all),
            enabled = state.filteredLogs.isNotEmpty(),
            icon = {
              Icon(
                imageVector = Icons.Rounded.ContentCopy,
                contentDescription = null,
                tint = glass.ink,
                modifier = Modifier.size(16.dp),
              )
            },
            onClick = { copyEntries(state.filteredLogs) },
            modifier = Modifier
              .weight(1f)
              .testTag("error_log_copy_report"),
          )
        }

        Spacer(modifier = Modifier.height(Spacing.xs))

        // Search input
        OutlinedTextField(
          value = state.searchQuery,
          onValueChange = onSearchQueryChanged,
          singleLine = true,
          placeholder = {
            Text(
              text = stringResource(R.string.error_log_search_placeholder),
              style = MaterialTheme.typography.bodySmall,
              color = glass.inkSecondary,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          },
          leadingIcon = {
            Icon(
              imageVector = Icons.Rounded.Search,
              contentDescription = null,
              tint = glass.inkSecondary,
            )
          },
          trailingIcon = {
            if (state.searchQuery.isNotEmpty()) {
              IconButton(
                onClick = { onSearchQueryChanged("") },
                modifier = Modifier.size(Spacing.touchTarget),
              ) {
                Icon(
                  imageVector = Icons.Rounded.Close,
                  contentDescription = stringResource(R.string.clear_cd),
                  tint = glass.inkSecondary,
                )
              }
            }
          },
          shape = RoundedCornerShape(Radii.md),
          colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = glass.glassFillElevated,
            unfocusedContainerColor = glass.glassFill,
            focusedBorderColor = glass.accentStart,
            unfocusedBorderColor = glass.hairline,
            focusedTextColor = glass.ink,
            unfocusedTextColor = glass.ink,
          ),
          modifier = Modifier
            .fillMaxWidth()
            .testTag("error_log_search_input"),
        )

        Spacer(modifier = Modifier.height(Spacing.xs))

        // Filter Chips (Severity, Cause, Status)
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          val noFilters = state.selectedSeverity == null &&
            state.selectedCause == null &&
            state.selectedStatus == null &&
            state.searchQuery.isBlank()

          FilterChipPill(
            label = stringResource(R.string.error_log_filter_all),
            selected = noFilters,
            tint = glass.accentStart,
            onClick = onResetFilters,
            modifier = Modifier.testTag("filter_all"),
          )

          ErrorSeverity.entries.forEach { severity ->
            FilterChipPill(
              label = severityLabel(severity),
              selected = state.selectedSeverity == severity,
              tint = severityColor(severity, glass.isDark),
              onClick = { onSeveritySelected(severity) },
              modifier = Modifier.testTag("filter_severity_${severity.name}"),
            )
          }

          ErrorStatus.entries.forEach { status ->
            FilterChipPill(
              label = statusLabel(status),
              selected = state.selectedStatus == status,
              tint = statusColor(status, glass.isDark),
              onClick = { onStatusSelected(status) },
              modifier = Modifier.testTag("filter_status_${status.name}"),
            )
          }

          ErrorCause.entries.forEach { cause ->
            FilterChipPill(
              label = causeLabel(cause),
              selected = state.selectedCause == cause,
              tint = glass.accentEnd,
              onClick = { onCauseSelected(cause) },
              modifier = Modifier.testTag("filter_cause_${cause.name}"),
            )
          }
        }

        Spacer(modifier = Modifier.height(Spacing.xs))

        // Logs list or empty state
        if (state.filteredLogs.isEmpty()) {
          Box(
            modifier = Modifier
              .weight(1f)
              .fillMaxWidth(),
            contentAlignment = Alignment.Center,
          ) {
            GlassCard(
              cornerRadius = Radii.lg,
              modifier = Modifier
                .fillMaxWidth()
                .testTag("error_log_empty_card"),
            ) {
              Column(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(Spacing.xl),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(Spacing.sm),
              ) {
                Icon(
                  painter = painterResource(R.drawable.ic_diagnostics_clear),
                  contentDescription = null,
                  tint = glass.success,
                  modifier = Modifier.size(56.dp),
                )
                Text(
                  text = stringResource(R.string.error_log_empty_title),
                  style = MaterialTheme.typography.titleMedium,
                  color = glass.ink,
                  textAlign = TextAlign.Center,
                )
                Text(
                  text = if (state.allCount == 0) {
                    stringResource(R.string.error_log_empty_body)
                  } else {
                    stringResource(R.string.error_log_filtered_empty)
                  },
                  style = MaterialTheme.typography.bodySmall,
                  color = glass.inkSecondary,
                  textAlign = TextAlign.Center,
                )
              }
            }
          }
        } else {
          LazyColumn(
            state = listState,
            modifier = Modifier
              .weight(1f)
              .fillMaxWidth()
              .testTag("error_log_list"),
            contentPadding = PaddingValues(bottom = Spacing.lg),
            verticalArrangement = Arrangement.spacedBy(Spacing.xs),
          ) {
            items(
              items = state.filteredLogs,
              key = { it.id },
            ) { item ->
              ErrorLogEntryCard(
                item = item,
                expanded = state.expandedEntryId == item.id,
                onToggleExpand = { onToggleExpanded(item.id) },
                onStatusChanged = { status -> onUpdateStatus(item.id, status) },
                onCopyEntry = { copyEntries(listOf(item)) },
                onShareEntry = { shareEntries(listOf(item), ExportFormat.TEXT) },
              )
            }
          }
        }
      }
    }

    if (state.showClearConfirmDialog) {
      AlertDialog(
        onDismissRequest = onDismissClearAll,
        containerColor = if (glass.isDark) Color(0xFF141824) else Color.White,
        titleContentColor = glass.ink,
        textContentColor = glass.inkSecondary,
        title = {
          Text(
            text = stringResource(R.string.error_log_clear_confirm_title),
            style = MaterialTheme.typography.titleMedium,
          )
        },
        text = {
          Text(
            text = stringResource(R.string.error_log_clear_confirm_body),
            style = MaterialTheme.typography.bodySmall,
          )
        },
        confirmButton = {
          TextButton(
            onClick = onConfirmClearAll,
            colors = ButtonDefaults.textButtonColors(contentColor = glass.error),
            modifier = Modifier.testTag("error_log_clear_confirm_button"),
          ) {
            Text(stringResource(R.string.error_log_clear_confirm_action))
          }
        },
        dismissButton = {
          TextButton(
            onClick = onDismissClearAll,
            colors = ButtonDefaults.textButtonColors(contentColor = glass.inkSecondary),
            modifier = Modifier.testTag("error_log_clear_cancel_button"),
          ) {
            Text(stringResource(R.string.error_log_cancel))
          }
        },
        modifier = Modifier.testTag("error_log_clear_confirm_dialog"),
      )
    }
  }
}

@Composable
private fun StatGlassCard(
  label: String,
  value: String,
  accent: Color,
  modifier: Modifier = Modifier,
) {
  val glass = LocalGlassColors.current
  GlassCard(
    cornerRadius = Radii.sm,
    modifier = modifier,
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = Spacing.sm, vertical = Spacing.xs),
      verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        color = glass.inkSecondary,
        maxLines = 1,
      )
      Text(
        text = value,
        style = MaterialTheme.typography.titleLarge.copy(
          fontWeight = FontWeight.Bold,
          fontFeatureSettings = "tnum",
        ),
        color = accent,
      )
    }
  }
}

@Composable
private fun ToolbarActionButton(
  label: String,
  enabled: Boolean,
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
      .background(if (enabled) glass.glassFillElevated else glass.glassFill)
      .border(BorderStroke(1.dp, glass.hairline), shape)
      .clickable(
        enabled = enabled,
        interactionSource = remember { MutableInteractionSource() },
        indication = ripple(bounded = true),
        role = Role.Button,
        onClick = onClick,
      )
      .padding(horizontal = Spacing.xs),
    horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    icon()
    Text(
      text = label,
      style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
      color = if (enabled) glass.ink else glass.inkSecondary.copy(alpha = 0.45f),
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
  }
}

@Composable
private fun FilterChipPill(
  label: String,
  selected: Boolean,
  tint: Color,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val glass = LocalGlassColors.current
  val shape = RoundedCornerShape(Radii.pill)
  Box(
    modifier = modifier
      .heightIn(min = Spacing.touchTarget)
      .clip(shape)
      .background(
        if (selected) tint.copy(alpha = if (glass.isDark) 0.28f else 0.16f)
        else glass.glassFill,
      )
      .border(
        BorderStroke(1.dp, if (selected) tint else glass.hairline),
        shape,
      )
      .clickable(
        interactionSource = remember { MutableInteractionSource() },
        indication = ripple(bounded = true),
        role = Role.Checkbox,
        onClick = onClick,
      )
      .padding(horizontal = Spacing.sm),
    contentAlignment = Alignment.Center,
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.labelMedium.copy(
        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
      ),
      color = if (selected) glass.ink else glass.inkSecondary,
      maxLines = 1,
    )
  }
}

@Preview(showBackground = true, widthDp = 380, heightDp = 760)
@Composable
private fun ErrorLogScreenPopulatedLightPreview() {
  BalanceWaveTheme {
    ErrorLogScreen(
      state = ErrorLogUiState(
        allCount = 2,
        openCount = 1,
        criticalCount = 1,
        expandedEntryId = 1L,
        filteredLogs = listOf(
          ErrorLogItem(
            id = 1L,
            timestampMs = 1_764_640_000_000L,
            appVersion = "1.0 (1)",
            deviceModel = "Pixel 9",
            osVersion = "Android 15 (API 35)",
            errorMessage = "Carrier prefix asset parse warning",
            stackTrace = "org.json.JSONException: Value at carriers[0]",
            contextInfo = "CarrierRepository.prefixMap",
            cause = ErrorCause.APP,
            severity = ErrorSeverity.ERROR,
            status = ErrorStatus.OPEN,
            reproSteps = "1. Launched BalanceWave\n2. Switched to Reverse mode",
          ),
          ErrorLogItem(
            id = 2L,
            timestampMs = 1_764_639_000_000L,
            appVersion = "1.0 (1)",
            deviceModel = "Pixel 9",
            osVersion = "Android 15 (API 35)",
            errorMessage = "Clipboard read returned empty payload",
            stackTrace = "",
            contextInfo = "CalculatorViewModel.onPastePhone",
            cause = ErrorCause.DEVICE,
            severity = ErrorSeverity.INFO,
            status = ErrorStatus.RESOLVED,
            reproSteps = "1. Selected Mobile Number field",
          ),
        ),
      ),
      onBack = {},
      onSearchQueryChanged = {},
      onSeveritySelected = {},
      onCauseSelected = {},
      onStatusSelected = {},
      onResetFilters = {},
      onToggleExpanded = {},
      onUpdateStatus = { _, _ -> },
      onRequestClearAll = {},
      onDismissClearAll = {},
      onConfirmClearAll = {},
      onCopyCompleted = {},
      onExportError = {},
    )
  }
}

@Preview(showBackground = true, widthDp = 380, heightDp = 760)
@Composable
private fun ErrorLogScreenEmptyDarkPreview() {
  BalanceWaveTheme(themeMode = ThemeMode.DARK) {
    ErrorLogScreen(
      state = ErrorLogUiState(),
      onBack = {},
      onSearchQueryChanged = {},
      onSeveritySelected = {},
      onCauseSelected = {},
      onStatusSelected = {},
      onResetFilters = {},
      onToggleExpanded = {},
      onUpdateStatus = { _, _ -> },
      onRequestClearAll = {},
      onDismissClearAll = {},
      onConfirmClearAll = {},
      onCopyCompleted = {},
      onExportError = {},
    )
  }
}
