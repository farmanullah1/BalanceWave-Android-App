package com.example.ui.calculator

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.Dialpad
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.core.Money
import com.example.core.ReverseRoundingMode
import com.example.core.TaxConfig
import com.example.core.TaxModel
import com.example.data.ThemeMode
import com.example.diagnostics.ErrorCause
import com.example.diagnostics.ErrorSeverity
import com.example.diagnostics.ErrorStatus
import com.example.domain.CalculationMode
import com.example.domain.Carrier
import com.example.domain.PhoneAnalysis
import com.example.domain.TaxResult
import com.example.ui.components.ActiveInputTarget
import com.example.ui.components.AnimatedAmount
import com.example.ui.components.CarrierChip
import com.example.ui.components.CopyPill
import com.example.ui.components.GlassCard
import com.example.ui.components.LiquidGlassNumericKeypad
import com.example.ui.components.SegmentedMode
import com.example.ui.components.SkeletonResult
import com.example.ui.components.WaveBackground
import com.example.ui.components.carrierLabel
import com.example.ui.diagnostics.ErrorLogScreen
import com.example.ui.diagnostics.ErrorLogUiState
import com.example.ui.diagnostics.ErrorLogViewModel
import com.example.ui.settings.SettingsSheet
import com.example.ui.theme.BalanceWaveTheme
import com.example.ui.theme.LocalGlassColors
import com.example.ui.theme.LocalReduceMotion
import com.example.ui.theme.Radii
import com.example.ui.theme.Spacing
import java.math.BigDecimal
import kotlinx.coroutines.delay

@Immutable
data class ErrorLogActions(
  val onSearchQueryChanged: (String) -> Unit = {},
  val onSeveritySelected: (ErrorSeverity?) -> Unit = {},
  val onCauseSelected: (ErrorCause?) -> Unit = {},
  val onStatusSelected: (ErrorStatus?) -> Unit = {},
  val onResetFilters: () -> Unit = {},
  val onToggleExpanded: (Long) -> Unit = {},
  val onUpdateStatus: (Long, ErrorStatus) -> Unit = { _, _ -> },
  val onRequestClearAll: () -> Unit = {},
  val onDismissClearAll: () -> Unit = {},
  val onConfirmClearAll: () -> Unit = {},
  val onCopyCompleted: () -> Unit = {},
  val onExportError: (Throwable) -> Unit = {},
)

fun errorLogActions(viewModel: ErrorLogViewModel): ErrorLogActions = ErrorLogActions(
  onSearchQueryChanged = viewModel::onSearchQueryChanged,
  onSeveritySelected = viewModel::onSeveritySelected,
  onCauseSelected = viewModel::onCauseSelected,
  onStatusSelected = viewModel::onStatusSelected,
  onResetFilters = viewModel::onResetFilters,
  onToggleExpanded = viewModel::onToggleExpanded,
  onUpdateStatus = viewModel::onUpdateStatus,
  onRequestClearAll = viewModel::onRequestClearAll,
  onDismissClearAll = viewModel::onDismissClearAll,
  onConfirmClearAll = viewModel::onConfirmClearAll,
  onCopyCompleted = viewModel::onCopyCompleted,
  onExportError = viewModel::onExportError,
)

@Composable
fun CalculatorScreen(
  state: CalculatorScreenState,
  errorLogState: ErrorLogUiState = ErrorLogUiState(),
  errorLogActions: ErrorLogActions = ErrorLogActions(),
  onModeSelected: (CalculationMode) -> Unit,
  onActiveTargetChanged: (ActiveInputTarget) -> Unit,
  onToggleKeypadExpanded: () -> Unit,
  onKeypadDigit: (Char) -> Unit,
  onKeypadDotOrPlus: () -> Unit,
  onKeypadBackspace: () -> Unit,
  onKeypadClear: () -> Unit,
  onQuickAmountSelected: (String) -> Unit,
  onQuickPrefixPlus92: () -> Unit,
  onPastePhone: (String?) -> Unit,
  onClearPhone: () -> Unit,
  onOpenSettings: () -> Unit,
  onDismissSettings: () -> Unit,
  onOpenErrorLogs: () -> Unit = {},
  onDismissErrorLogs: () -> Unit = {},
  onThemeModeSelected: (ThemeMode) -> Unit,
  onTaxPresetSelected: (com.example.core.TaxPreset) -> Unit,
  onReverseRoundingSelected: (ReverseRoundingMode) -> Unit,
  onCopyCompleted: () -> Unit,
) {
  val clipboardManager = LocalClipboardManager.current
  val compactScrollState = rememberScrollState()
  val tabletLeftScrollState = rememberScrollState()
  val reduceMotion = LocalReduceMotion.current
  val currentResult = (state.resultState as? ResultPanelState.Result)?.data
  val detectedCarrierName = if (state.phoneAnalysis.carrier != Carrier.UNKNOWN) {
    carrierLabel(state.phoneAnalysis.carrier)
  } else {
    null
  }

  val copyPayload = currentResult?.let {
    buildClipboardText(result = it, carrierName = detectedCarrierName)
  }

  val handleCopy: () -> Unit = {
    if (copyPayload != null) {
      clipboardManager.setText(AnnotatedString(copyPayload))
      onCopyCompleted()
    }
  }

  val handlePasteFromClipboard: () -> Unit = {
    val clipText = clipboardManager.getText()?.text
    onPastePhone(clipText)
  }

  Box(modifier = Modifier.fillMaxSize()) {
    WaveBackground(
      scrollParallaxPx = compactScrollState.value.toFloat() + tabletLeftScrollState.value.toFloat(),
    )

    Scaffold(
      containerColor = Color.Transparent,
      contentWindowInsets = WindowInsets(0, 0, 0, 0),
    ) { innerPadding ->
      BoxWithConstraints(
        modifier = Modifier
          .fillMaxSize()
          .padding(innerPadding)
          .statusBarsPadding(),
      ) {
        val isWide = maxWidth >= 600.dp

        if (isWide) {
          TabletCalculatorLayout(
            state = state,
            leftScroll = tabletLeftScrollState,
            onModeSelected = onModeSelected,
            onActiveTargetChanged = onActiveTargetChanged,
            onKeypadDigit = onKeypadDigit,
            onKeypadDotOrPlus = onKeypadDotOrPlus,
            onKeypadBackspace = onKeypadBackspace,
            onKeypadClear = onKeypadClear,
            onQuickAmountSelected = onQuickAmountSelected,
            onQuickPrefixPlus92 = onQuickPrefixPlus92,
            onPastePhone = handlePasteFromClipboard,
            onClearPhone = onClearPhone,
            onOpenSettings = onOpenSettings,
            onCopyClick = handleCopy,
          )
        } else {
          CompactCalculatorLayout(
            state = state,
            scrollState = compactScrollState,
            onModeSelected = onModeSelected,
            onActiveTargetChanged = onActiveTargetChanged,
            onToggleKeypadExpanded = onToggleKeypadExpanded,
            onKeypadDigit = onKeypadDigit,
            onKeypadDotOrPlus = onKeypadDotOrPlus,
            onKeypadBackspace = onKeypadBackspace,
            onKeypadClear = onKeypadClear,
            onQuickAmountSelected = onQuickAmountSelected,
            onQuickPrefixPlus92 = onQuickPrefixPlus92,
            onPastePhone = handlePasteFromClipboard,
            onClearPhone = onClearPhone,
            onOpenSettings = onOpenSettings,
            onCopyClick = handleCopy,
          )
        }
      }
    }

    if (state.isSettingsOpen) {
      SettingsSheet(
        themeMode = state.themeMode,
        taxConfig = state.taxConfig,
        openErrorCount = state.openErrorCount,
        onThemeModeSelected = onThemeModeSelected,
        onTaxPresetSelected = onTaxPresetSelected,
        onReverseRoundingSelected = onReverseRoundingSelected,
        onOpenErrorLogs = onOpenErrorLogs,
        onDismiss = onDismissSettings,
      )
    }

    AnimatedVisibility(
      visible = state.isErrorLogsOpen,
      enter = if (reduceMotion) fadeIn(tween(0)) else fadeIn(tween(200)) + slideInVertically { it / 10 },
      exit = if (reduceMotion) fadeOut(tween(0)) else fadeOut(tween(160)),
    ) {
      ErrorLogScreen(
        state = errorLogState,
        onBack = onDismissErrorLogs,
        onSearchQueryChanged = errorLogActions.onSearchQueryChanged,
        onSeveritySelected = errorLogActions.onSeveritySelected,
        onCauseSelected = errorLogActions.onCauseSelected,
        onStatusSelected = errorLogActions.onStatusSelected,
        onResetFilters = errorLogActions.onResetFilters,
        onToggleExpanded = errorLogActions.onToggleExpanded,
        onUpdateStatus = errorLogActions.onUpdateStatus,
        onRequestClearAll = errorLogActions.onRequestClearAll,
        onDismissClearAll = errorLogActions.onDismissClearAll,
        onConfirmClearAll = errorLogActions.onConfirmClearAll,
        onCopyCompleted = errorLogActions.onCopyCompleted,
        onExportError = errorLogActions.onExportError,
      )
    }
  }
}

@Composable
private fun CompactCalculatorLayout(
  state: CalculatorScreenState,
  scrollState: ScrollState,
  onModeSelected: (CalculationMode) -> Unit,
  onActiveTargetChanged: (ActiveInputTarget) -> Unit,
  onToggleKeypadExpanded: () -> Unit,
  onKeypadDigit: (Char) -> Unit,
  onKeypadDotOrPlus: () -> Unit,
  onKeypadBackspace: () -> Unit,
  onKeypadClear: () -> Unit,
  onQuickAmountSelected: (String) -> Unit,
  onQuickPrefixPlus92: () -> Unit,
  onPastePhone: () -> Unit,
  onClearPhone: () -> Unit,
  onOpenSettings: () -> Unit,
  onCopyClick: () -> Unit,
) {

  Column(
    modifier = Modifier
      .fillMaxSize()
      .navigationBarsPadding(),
  ) {
    Column(
      modifier = Modifier
        .weight(1f)
        .fillMaxWidth()
        .verticalScroll(scrollState)
        .padding(horizontal = Spacing.md),
      verticalArrangement = Arrangement.spacedBy(Spacing.sm),
    ) {
      Spacer(modifier = Modifier.height(2.dp))
      CollapsingHeader(
        scrollState = scrollState,
        taxConfig = state.taxConfig,
        openErrorCount = state.openErrorCount,
        onOpenSettings = onOpenSettings,
      )

      SegmentedMode(
        mode = state.mode,
        onModeSelected = onModeSelected,
      )

      InputDeckCard(
        state = state,
        onActiveTargetChanged = onActiveTargetChanged,
        onPastePhone = onPastePhone,
        onClearPhone = onClearPhone,
      )

      ResultStage(
        resultState = state.resultState,
        taxConfig = state.taxConfig,
      )

      Spacer(modifier = Modifier.height(Spacing.xs))
    }

    // Bottom-anchored controls: Copy capsule + collapsible Liquid Glass keypad
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = Spacing.md)
        .padding(bottom = Spacing.sm),
      verticalArrangement = Arrangement.spacedBy(Spacing.xs),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
        verticalAlignment = Alignment.Bottom,
      ) {
        CopyPill(
          enabled = state.resultState is ResultPanelState.Result,
          showCopiedToast = state.showCopiedToast,
          onCopyClick = onCopyClick,
          modifier = Modifier.weight(1f),
        )

        if (!state.isKeypadExpanded) {
          ShowKeypadPillButton(
            onClick = onToggleKeypadExpanded,
            modifier = Modifier.testTag("keypad_expand_button"),
          )
        }
      }

      AnimatedVisibility(visible = state.isKeypadExpanded) {
        LiquidGlassNumericKeypad(
          activeTarget = state.activeTarget,
          onDigit = onKeypadDigit,
          onDotOrPlus = onKeypadDotOrPlus,
          onBackspace = onKeypadBackspace,
          onClear = onKeypadClear,
          onQuickAmount = onQuickAmountSelected,
          onQuickPrefixPlus92 = onQuickPrefixPlus92,
          onPastePhone = onPastePhone,
          onCollapse = onToggleKeypadExpanded,
        )
      }
    }
  }
}

@Composable
private fun TabletCalculatorLayout(
  state: CalculatorScreenState,
  leftScroll: ScrollState,
  onModeSelected: (CalculationMode) -> Unit,
  onActiveTargetChanged: (ActiveInputTarget) -> Unit,
  onKeypadDigit: (Char) -> Unit,
  onKeypadDotOrPlus: () -> Unit,
  onKeypadBackspace: () -> Unit,
  onKeypadClear: () -> Unit,
  onQuickAmountSelected: (String) -> Unit,
  onQuickPrefixPlus92: () -> Unit,
  onPastePhone: () -> Unit,
  onClearPhone: () -> Unit,
  onOpenSettings: () -> Unit,
  onCopyClick: () -> Unit,
) {
  val rightScroll = rememberScrollState()

  Box(
    modifier = Modifier
      .fillMaxSize()
      .navigationBarsPadding()
      .padding(horizontal = Spacing.lg, vertical = Spacing.sm),
    contentAlignment = Alignment.TopCenter,
  ) {
    Column(
      modifier = Modifier
        .widthIn(max = 1040.dp)
        .fillMaxSize(),
      verticalArrangement = Arrangement.spacedBy(Spacing.md),
    ) {
      CollapsingHeader(
        scrollState = leftScroll,
        taxConfig = state.taxConfig,
        openErrorCount = state.openErrorCount,
        onOpenSettings = onOpenSettings,
      )

      Row(
        modifier = Modifier
          .weight(1f)
          .fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(Spacing.lg),
      ) {
        Column(
          modifier = Modifier
            .weight(1f)
            .fillMaxHeight()
            .verticalScroll(leftScroll),
          verticalArrangement = Arrangement.spacedBy(Spacing.sm),
        ) {
          SegmentedMode(
            mode = state.mode,
            onModeSelected = onModeSelected,
          )
          InputDeckCard(
            state = state,
            onActiveTargetChanged = onActiveTargetChanged,
            onPastePhone = onPastePhone,
            onClearPhone = onClearPhone,
          )
          LiquidGlassNumericKeypad(
            activeTarget = state.activeTarget,
            onDigit = onKeypadDigit,
            onDotOrPlus = onKeypadDotOrPlus,
            onBackspace = onKeypadBackspace,
            onClear = onKeypadClear,
            onQuickAmount = onQuickAmountSelected,
            onQuickPrefixPlus92 = onQuickPrefixPlus92,
            onPastePhone = onPastePhone,
            onCollapse = null,
          )
        }

        Column(
          modifier = Modifier
            .weight(1f)
            .fillMaxHeight()
            .verticalScroll(rightScroll),
          verticalArrangement = Arrangement.SpaceBetween,
        ) {
          ResultStage(
            resultState = state.resultState,
            taxConfig = state.taxConfig,
          )
          Spacer(modifier = Modifier.height(Spacing.md))
          CopyPill(
            enabled = state.resultState is ResultPanelState.Result,
            showCopiedToast = state.showCopiedToast,
            onCopyClick = onCopyClick,
            modifier = Modifier.fillMaxWidth(),
          )
        }
      }
    }
  }
}

@Composable
private fun CollapsingHeader(
  scrollState: ScrollState,
  taxConfig: TaxConfig,
  openErrorCount: Int,
  onOpenSettings: () -> Unit,
) {
  val glass = LocalGlassColors.current
  val collapseFraction = (scrollState.value / 120f).coerceIn(0f, 1f)
  val titleSize = (28f - (6f * collapseFraction)).sp
  val rateText = Money.formatRatePercent(taxConfig.rate)
  val rateBadge = if (taxConfig.model == TaxModel.INCLUSIVE_DIVISOR) {
    stringResource(R.string.effective_rate_inclusive, rateText)
  } else {
    stringResource(R.string.effective_rate_subtractive, rateText)
  }

  Row(
    modifier = Modifier
      .fillMaxWidth()
      .padding(vertical = 2.dp),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Row(
      modifier = Modifier
        .weight(1f)
        .padding(end = Spacing.sm),
      horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Box(
        modifier = Modifier
          .size(36.dp)
          .clip(RoundedCornerShape(11.dp))
          .background(
            Brush.linearGradient(
              colors = listOf(glass.accentStart, glass.accentEnd),
            ),
          )
          .border(1.dp, glass.specularTop.copy(alpha = 0.45f), RoundedCornerShape(11.dp)),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          painter = painterResource(R.drawable.ic_balance_wave_mark),
          contentDescription = null,
          tint = Color.White,
          modifier = Modifier.size(20.dp),
        )
      }

      Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
        Text(
          text = stringResource(R.string.app_name),
          style = MaterialTheme.typography.displayLarge.copy(fontSize = titleSize),
          color = glass.ink,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text = rateBadge,
          style = MaterialTheme.typography.bodySmall,
          color = glass.inkSecondary,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.testTag("effective_rate_badge"),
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
          interactionSource = remember { MutableInteractionSource() },
          indication = ripple(bounded = true),
          role = Role.Button,
          onClick = onOpenSettings,
        )
        .testTag("settings_button"),
      contentAlignment = Alignment.Center,
    ) {
      Icon(
        painter = painterResource(R.drawable.ic_glass_tune),
        contentDescription = stringResource(R.string.settings_cd),
        tint = glass.ink,
        modifier = Modifier.size(22.dp),
      )
      if (openErrorCount > 0) {
        Box(
          modifier = Modifier
            .align(Alignment.TopEnd)
            .padding(8.dp)
            .size(8.dp)
            .clip(CircleShape)
            .background(glass.error),
        )
      }
    }
  }
}

@Composable
private fun ActiveFocusDot(visible: Boolean) {
  val glass = LocalGlassColors.current
  val reduceMotion = LocalReduceMotion.current
  if (!visible) return

  val pulseScale = if (reduceMotion) {
    1f
  } else {
    val transition = rememberInfiniteTransition(label = "focusPulse")
    val scale by transition.animateFloat(
      initialValue = 0.85f,
      targetValue = 1.2f,
      animationSpec = infiniteRepeatable(
        animation = tween(durationMillis = 900),
        repeatMode = RepeatMode.Reverse,
      ),
      label = "focusDotScale",
    )
    scale
  }

  Box(
    modifier = Modifier
      .size(7.dp)
      .graphicsLayer {
        scaleX = pulseScale
        scaleY = pulseScale
      }
      .clip(CircleShape)
      .background(glass.accentStart),
  )
}

@Composable
private fun InputDeckCard(
  state: CalculatorScreenState,
  onActiveTargetChanged: (ActiveInputTarget) -> Unit,
  onPastePhone: () -> Unit,
  onClearPhone: () -> Unit,
) {
  val glass = LocalGlassColors.current
  val amountFocused = state.activeTarget == ActiveInputTarget.AMOUNT
  val phoneFocused = state.activeTarget == ActiveInputTarget.PHONE

  Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
    // Primary Amount Glass Input Box
    val amountBorder = if (amountFocused) glass.accentStart else null
    GlassCard(
      cornerRadius = Radii.md,
      elevated = amountFocused,
      borderAccent = amountBorder,
      modifier = Modifier
        .fillMaxWidth()
        .clip(RoundedCornerShape(Radii.md))
        .clickable(
          interactionSource = remember { MutableInteractionSource() },
          indication = ripple(bounded = true),
          onClick = { onActiveTargetChanged(ActiveInputTarget.AMOUNT) },
        )
        .testTag("amount_input_card"),
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = Spacing.md, vertical = Spacing.xs),
        verticalArrangement = Arrangement.spacedBy(2.dp),
      ) {
        Row(
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = if (state.mode == CalculationMode.FORWARD) {
              stringResource(R.string.amount_label_forward)
            } else {
              stringResource(R.string.amount_label_reverse)
            },
            style = MaterialTheme.typography.labelSmall,
            color = if (amountFocused) glass.accentStart else glass.inkSecondary,
          )
          ActiveFocusDot(visible = amountFocused)
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.Bottom,
          horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
        ) {
          Text(
            text = stringResource(R.string.currency_prefix),
            style = MaterialTheme.typography.titleLarge,
            color = glass.inkSecondary,
            modifier = Modifier.padding(bottom = 3.dp),
          )
          Text(
            text = state.amountInput.ifEmpty { stringResource(R.string.amount_placeholder) },
            style = MaterialTheme.typography.displayMedium.copy(fontFeatureSettings = "tnum"),
            color = if (state.amountInput.isEmpty()) glass.inkSecondary.copy(alpha = 0.5f) else glass.ink,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
              .weight(1f)
              .testTag("amount_display_text"),
          )
        }
      }
    }

    // Optional Mobile Number & Carrier Detection Glass Box
    val phoneBorder = if (phoneFocused) glass.accentStart else null
    GlassCard(
      cornerRadius = Radii.md,
      elevated = phoneFocused,
      borderAccent = phoneBorder,
      modifier = Modifier
        .fillMaxWidth()
        .clip(RoundedCornerShape(Radii.md))
        .clickable(
          interactionSource = remember { MutableInteractionSource() },
          indication = ripple(bounded = true),
          onClick = { onActiveTargetChanged(ActiveInputTarget.PHONE) },
        )
        .testTag("phone_input_card"),
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = Spacing.md, vertical = Spacing.xs),
        verticalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Row(
            modifier = Modifier.weight(1f),
            horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Icon(
              imageVector = Icons.Rounded.PhoneAndroid,
              contentDescription = null,
              tint = if (phoneFocused) glass.accentStart else glass.inkSecondary,
              modifier = Modifier.size(18.dp),
            )
            Column(modifier = Modifier.weight(1f)) {
              Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text(
                  text = stringResource(R.string.phone_label),
                  style = MaterialTheme.typography.labelSmall,
                  color = if (phoneFocused) glass.accentStart else glass.inkSecondary,
                )
                ActiveFocusDot(visible = phoneFocused)
              }
              Text(
                text = state.phoneInput.ifEmpty { stringResource(R.string.phone_placeholder) },
                style = MaterialTheme.typography.bodyLarge.copy(fontFeatureSettings = "tnum"),
                color = if (state.phoneInput.isEmpty()) glass.inkSecondary.copy(alpha = 0.55f) else glass.ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.testTag("phone_display_text"),
              )
            }
          }

          Row(verticalAlignment = Alignment.CenterVertically) {
            if (state.phoneInput.isEmpty()) {
              IconButton(
                onClick = onPastePhone,
                modifier = Modifier
                  .size(Spacing.touchTarget)
                  .testTag("phone_paste_icon"),
              ) {
                Icon(
                  imageVector = Icons.Rounded.ContentPaste,
                  contentDescription = stringResource(R.string.paste_cd),
                  tint = glass.inkSecondary,
                  modifier = Modifier.size(18.dp),
                )
              }
            } else {
              IconButton(
                onClick = onClearPhone,
                modifier = Modifier
                  .size(Spacing.touchTarget)
                  .testTag("phone_clear_icon"),
              ) {
                Icon(
                  imageVector = Icons.Rounded.Close,
                  contentDescription = stringResource(R.string.clear_cd),
                  tint = glass.inkSecondary,
                  modifier = Modifier.size(18.dp),
                )
              }
            }
          }
        }

        if (state.phoneAnalysis.isInvalidFormat) {
          Text(
            text = stringResource(R.string.phone_invalid_format),
            style = MaterialTheme.typography.bodySmall,
            color = glass.error,
            modifier = Modifier.testTag("phone_error_text"),
          )
        } else if (state.phoneAnalysis.hasPrefixCandidate) {
          CarrierChip(
            carrier = state.phoneAnalysis.carrier,
            visible = true,
            showMnpHint = state.phoneAnalysis.isCompleteValid,
          )
        } else {
          Text(
            text = stringResource(R.string.phone_helper),
            style = MaterialTheme.typography.bodySmall,
            color = glass.inkSecondary,
          )
        }
      }
    }
  }
}

private enum class ResultStageKey {
  IDLE,
  INVALID,
  LOADING,
  RESULT,
}

@Composable
private fun ResultStage(
  resultState: ResultPanelState,
  taxConfig: TaxConfig,
) {
  val glass = LocalGlassColors.current
  val reduceMotion = LocalReduceMotion.current

  AnimatedContent(
    targetState = resultState,
    contentKey = { panelState ->
      when (panelState) {
        ResultPanelState.Idle -> ResultStageKey.IDLE
        is ResultPanelState.Invalid -> ResultStageKey.INVALID
        is ResultPanelState.Loading -> ResultStageKey.LOADING
        is ResultPanelState.Result -> ResultStageKey.RESULT
      }
    },
    transitionSpec = {
      if (reduceMotion) {
        fadeIn(tween(0)) togetherWith fadeOut(tween(0))
      } else {
        (fadeIn(tween(220)) + scaleIn(
          initialScale = 0.96f,
          animationSpec = spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessMediumLow,
          ),
        )) togetherWith fadeOut(tween(140))
      }
    },
    label = "resultStageTransition",
  ) { panelState ->
    when (panelState) {
      ResultPanelState.Idle -> {
        GlassCard(
          cornerRadius = Radii.lg,
          modifier = Modifier
            .fillMaxWidth()
            .testTag("idle_card"),
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(Spacing.md),
            horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Box(
              modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(glass.accentStart.copy(alpha = if (glass.isDark) 0.22f else 0.12f)),
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                painter = painterResource(R.drawable.ic_wave_shield),
                contentDescription = null,
                tint = glass.accentStart,
                modifier = Modifier.size(22.dp),
              )
            }
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.xxs)) {
              Text(
                text = stringResource(R.string.idle_prompt_title),
                style = MaterialTheme.typography.titleMedium,
                color = glass.ink,
              )
              Text(
                text = stringResource(R.string.idle_prompt_body),
                style = MaterialTheme.typography.bodySmall,
                color = glass.inkSecondary,
              )
            }
          }
        }
      }

      is ResultPanelState.Invalid -> {
        GlassCard(
          cornerRadius = Radii.lg,
          borderAccent = glass.error,
          modifier = Modifier
            .fillMaxWidth()
            .testTag("validation_error_card"),
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(Spacing.md),
            horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Icon(
              imageVector = Icons.Rounded.ErrorOutline,
              contentDescription = null,
              tint = glass.error,
              modifier = Modifier.size(22.dp),
            )
            Text(
              text = validationErrorMessage(panelState.error),
              style = MaterialTheme.typography.bodyMedium,
              color = glass.error,
              modifier = Modifier.testTag("validation_error_text"),
            )
          }
        }
      }

      is ResultPanelState.Loading -> {
        SkeletonResult()
      }

      is ResultPanelState.Result -> {
        val result = panelState.data
        var revealStage by remember(result.mode) { mutableStateOf(0) }

        LaunchedEffect(result) {
          if (reduceMotion) {
            revealStage = 3
          } else if (revealStage < 3) {
            revealStage = 1
            delay(65)
            revealStage = 2
            delay(65)
            revealStage = 3
          }
        }

        val heroAmount = if (result.mode == CalculationMode.FORWARD) {
          result.netBalance
        } else {
          result.rechargeAmount
        }

        GlassCard(
          cornerRadius = Radii.lg,
          elevated = true,
          specularSweep = true,
          modifier = Modifier
            .fillMaxWidth()
            .testTag("result_card"),
        ) {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .padding(Spacing.md),
            verticalArrangement = Arrangement.spacedBy(Spacing.xs),
          ) {
            Text(
              text = if (result.mode == CalculationMode.FORWARD) {
                stringResource(R.string.result_title_forward)
              } else {
                stringResource(R.string.result_title_reverse)
              },
              style = MaterialTheme.typography.labelLarge,
              color = glass.inkSecondary,
            )

            AnimatedAmount(
              targetAmount = heroAmount,
              style = MaterialTheme.typography.displayLarge,
              color = glass.ink,
              modifier = Modifier.testTag("result_hero_amount"),
            )

            if (result.mode == CalculationMode.REVERSE) {
              Text(
                text = if (taxConfig.reverseRounding == ReverseRoundingMode.CEILING_WHOLE_RUPEE) {
                  stringResource(R.string.reverse_ceil_note)
                } else {
                  stringResource(R.string.reverse_exact_note)
                },
                style = MaterialTheme.typography.labelSmall,
                color = glass.accentStart,
              )
            }

            HorizontalDivider(color = glass.hairline)

            // Staggered row 1: Input / Recharge
            AnimatedVisibility(
              visible = revealStage >= 1 || reduceMotion,
              enter = fadeIn(tween(180)) + slideInVertically(tween(180)) { it / 4 },
              exit = fadeOut(),
            ) {
              BreakdownRow(
                label = if (result.mode == CalculationMode.FORWARD) {
                  stringResource(R.string.breakdown_input_forward)
                } else {
                  stringResource(R.string.breakdown_input_reverse)
                },
                value = Money.formatRs(result.inputAmount),
                valueTag = "breakdown_input_value",
              )
            }

            // Staggered row 2: FED Tax
            AnimatedVisibility(
              visible = revealStage >= 2 || reduceMotion,
              enter = fadeIn(tween(180)) + slideInVertically(tween(180)) { it / 4 },
              exit = fadeOut(),
            ) {
              BreakdownRow(
                label = "${stringResource(R.string.breakdown_tax_label)} (${result.effectiveRatePercent}%)",
                value = Money.formatRs(result.taxAmount),
                valueColor = glass.error,
                valueTag = "breakdown_tax_value",
              )
            }

            // Staggered row 3: Net Balance
            AnimatedVisibility(
              visible = revealStage >= 3 || reduceMotion,
              enter = fadeIn(tween(180)) + slideInVertically(tween(180)) { it / 4 },
              exit = fadeOut(),
            ) {
              BreakdownRow(
                label = if (result.mode == CalculationMode.FORWARD) {
                  stringResource(R.string.breakdown_net_forward)
                } else {
                  stringResource(R.string.breakdown_net_reverse)
                },
                value = Money.formatRs(result.netBalance),
                valueColor = glass.success,
                emphasize = true,
                valueTag = "breakdown_net_value",
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun BreakdownRow(
  label: String,
  value: String,
  valueTag: String,
  valueColor: Color = LocalGlassColors.current.ink,
  emphasize: Boolean = false,
) {
  val glass = LocalGlassColors.current
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.bodyMedium,
      color = glass.inkSecondary,
      modifier = Modifier
        .weight(1f)
        .padding(end = Spacing.sm),
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
    Text(
      text = value,
      style = MaterialTheme.typography.bodyLarge.copy(
        fontWeight = if (emphasize) FontWeight.SemiBold else FontWeight.Medium,
        fontFeatureSettings = "tnum",
      ),
      color = valueColor,
      maxLines = 1,
      modifier = Modifier.testTag(valueTag),
    )
  }
}

@Composable
private fun ShowKeypadPillButton(
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val glass = LocalGlassColors.current
  val cd = stringResource(R.string.keypad_toggle_show_cd)
  Box(
    modifier = modifier
      .heightIn(min = 52.dp)
      .clip(RoundedCornerShape(Radii.pill))
      .background(glass.glassFillElevated)
      .border(BorderStroke(1.dp, glass.hairline), RoundedCornerShape(Radii.pill))
      .semantics { contentDescription = cd }
      .clickable(
        interactionSource = remember { MutableInteractionSource() },
        indication = ripple(bounded = true),
        role = Role.Button,
        onClick = onClick,
      )
      .padding(horizontal = Spacing.md),
    contentAlignment = Alignment.Center,
  ) {
    Icon(
      imageVector = Icons.Rounded.Dialpad,
      contentDescription = null,
      tint = glass.ink,
      modifier = Modifier.size(22.dp),
    )
  }
}

@Composable
private fun validationErrorMessage(error: Money.ValidationError): String = when (error) {
  Money.ValidationError.EMPTY -> stringResource(R.string.error_empty)
  Money.ValidationError.NON_POSITIVE -> stringResource(R.string.error_non_positive)
  Money.ValidationError.EXCEEDS_MAX -> stringResource(R.string.error_exceeds_max)
  Money.ValidationError.TOO_MANY_DECIMALS -> stringResource(R.string.error_too_many_decimals)
  Money.ValidationError.MALFORMED -> stringResource(R.string.error_malformed)
}

@Composable
private fun buildClipboardText(
  result: TaxResult,
  carrierName: String?,
): String {
  val header = if (result.mode == CalculationMode.FORWARD) {
    stringResource(R.string.copy_header_forward)
  } else {
    stringResource(R.string.copy_header_reverse)
  }
  val rechargeLine = stringResource(R.string.copy_line_recharge, Money.formatRs(result.rechargeAmount))
  val taxLine = stringResource(
    R.string.copy_line_tax,
    result.effectiveRatePercent,
    Money.formatRs(result.taxAmount),
  )
  val balanceLine = stringResource(R.string.copy_line_balance, Money.formatRs(result.netBalance))

  return buildString {
    appendLine(header)
    if (carrierName != null) {
      appendLine(stringResource(R.string.copy_line_carrier, carrierName))
    }
    if (result.mode == CalculationMode.REVERSE) {
      appendLine(stringResource(R.string.copy_line_target, Money.formatRs(result.inputAmount)))
    }
    appendLine(rechargeLine)
    appendLine(taxLine)
    append(balanceLine)
  }
}

@Preview(showBackground = true, widthDp = 360, heightDp = 760)
@Composable
private fun CalculatorIdleLightPreview() {
  BalanceWaveTheme {
    PreviewHost(CalculatorScreenState())
  }
}

@Preview(showBackground = true, widthDp = 360, heightDp = 760)
@Composable
private fun CalculatorResultDarkPreview() {
  BalanceWaveTheme(themeMode = ThemeMode.DARK, accentCarrier = Carrier.JAZZ) {
    PreviewHost(
      CalculatorScreenState(
        amountInput = "100",
        phoneInput = "03001234567",
        phoneAnalysis = PhoneAnalysis(
          canonicalNumber = "03001234567",
          carrier = Carrier.JAZZ,
          hasPrefixCandidate = true,
          isCompleteValid = true,
          isInvalidFormat = false,
        ),
        themeMode = ThemeMode.DARK,
        resultState = ResultPanelState.Result(
          TaxResult(
            inputAmount = BigDecimal("100.00"),
            rechargeAmount = BigDecimal("100.00"),
            netBalance = BigDecimal("86.96"),
            taxAmount = BigDecimal("13.04"),
            effectiveRatePercent = "15",
            taxModel = TaxModel.INCLUSIVE_DIVISOR,
            mode = CalculationMode.FORWARD,
            reverseRoundedUp = false,
          ),
        ),
      ),
    )
  }
}

@Preview(showBackground = true, widthDp = 360, heightDp = 760)
@Composable
private fun CalculatorLoadingLightPreview() {
  BalanceWaveTheme {
    PreviewHost(
      CalculatorScreenState(
        amountInput = "500",
        resultState = ResultPanelState.Loading(CalculationMode.FORWARD),
      ),
    )
  }
}

@Preview(showBackground = true, widthDp = 360, heightDp = 760)
@Composable
private fun CalculatorInvalidDarkPreview() {
  BalanceWaveTheme(themeMode = ThemeMode.DARK) {
    PreviewHost(
      CalculatorScreenState(
        amountInput = "1000001",
        themeMode = ThemeMode.DARK,
        resultState = ResultPanelState.Invalid(Money.ValidationError.EXCEEDS_MAX),
      ),
    )
  }
}

@Preview(showBackground = true, widthDp = 840, heightDp = 620)
@Composable
private fun CalculatorTabletPreview() {
  BalanceWaveTheme(accentCarrier = Carrier.TELENOR) {
    PreviewHost(
      CalculatorScreenState(
        amountInput = "1000",
        phoneInput = "+92 345 1234567",
        phoneAnalysis = PhoneAnalysis(
          canonicalNumber = "03451234567",
          carrier = Carrier.TELENOR,
          hasPrefixCandidate = true,
          isCompleteValid = true,
          isInvalidFormat = false,
        ),
        resultState = ResultPanelState.Result(
          TaxResult(
            inputAmount = BigDecimal("1000.00"),
            rechargeAmount = BigDecimal("1000.00"),
            netBalance = BigDecimal("869.57"),
            taxAmount = BigDecimal("130.43"),
            effectiveRatePercent = "15",
            taxModel = TaxModel.INCLUSIVE_DIVISOR,
            mode = CalculationMode.FORWARD,
            reverseRoundedUp = false,
          ),
        ),
      ),
    )
  }
}

@Composable
private fun PreviewHost(state: CalculatorScreenState) {
  CalculatorScreen(
    state = state,
    onModeSelected = {},
    onActiveTargetChanged = {},
    onToggleKeypadExpanded = {},
    onKeypadDigit = {},
    onKeypadDotOrPlus = {},
    onKeypadBackspace = {},
    onKeypadClear = {},
    onQuickAmountSelected = {},
    onQuickPrefixPlus92 = {},
    onPastePhone = {},
    onClearPhone = {},
    onOpenSettings = {},
    onDismissSettings = {},
    onThemeModeSelected = {},
    onTaxPresetSelected = {},
    onReverseRoundingSelected = {},
    onCopyCompleted = {},
  )
}
