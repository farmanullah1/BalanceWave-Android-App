package com.example.ui.calculator

import androidx.compose.runtime.Immutable
import com.example.core.Money
import com.example.core.TaxConfig
import com.example.data.ThemeMode
import com.example.domain.CalculationMode
import com.example.domain.Carrier
import com.example.domain.PhoneAnalysis
import com.example.domain.TaxResult
import com.example.ui.components.ActiveInputTarget

sealed interface ResultPanelState {
  data object Idle : ResultPanelState

  data class Invalid(val error: Money.ValidationError) : ResultPanelState

  data class Loading(val mode: CalculationMode) : ResultPanelState

  data class Result(val data: TaxResult) : ResultPanelState
}

@Immutable
data class CalculatorScreenState(
  val amountInput: String = "",
  val phoneInput: String = "",
  val phoneAnalysis: PhoneAnalysis = PhoneAnalysis(
    canonicalNumber = null,
    carrier = Carrier.UNKNOWN,
    hasPrefixCandidate = false,
    isCompleteValid = false,
    isInvalidFormat = false,
  ),
  val mode: CalculationMode = CalculationMode.FORWARD,
  val activeTarget: ActiveInputTarget = ActiveInputTarget.AMOUNT,
  val isKeypadExpanded: Boolean = true,
  val taxConfig: TaxConfig = TaxConfig(),
  val themeMode: ThemeMode = ThemeMode.SYSTEM,
  val resultState: ResultPanelState = ResultPanelState.Idle,
  val showCopiedToast: Boolean = false,
  val isSettingsOpen: Boolean = false,
  val isErrorLogsOpen: Boolean = false,
  val openErrorCount: Int = 0,
)
