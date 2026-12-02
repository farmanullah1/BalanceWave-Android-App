package com.example.ui.calculator

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.core.Money
import com.example.core.ReverseRoundingMode
import com.example.core.TaxPreset
import com.example.data.PreferencesStorage
import com.example.data.ThemeMode
import com.example.data.UserPreferences
import com.example.diagnostics.ErrorCause
import com.example.diagnostics.ErrorLogStore
import com.example.diagnostics.ErrorSeverity
import com.example.domain.CalculationMode
import com.example.domain.Carrier
import com.example.domain.CarrierDetector
import com.example.domain.PhoneAnalysis
import com.example.domain.TaxCalculator
import com.example.ui.components.ActiveInputTarget
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class CalculatorViewModel(
  private val calculator: TaxCalculator,
  private val carrierDetector: CarrierDetector,
  private val preferencesStorage: PreferencesStorage,
  initialPreferences: UserPreferences = UserPreferences(),
  private val errorLogStore: ErrorLogStore? = null,
  private val debounceMs: Long = 250L,
  private val skeletonMinMs: Long = 750L,
  private val toastDurationMs: Long = 1_600L,
) : ViewModel() {

  private val _uiState = MutableStateFlow(
    CalculatorScreenState(
      mode = initialPreferences.lastMode,
      taxConfig = initialPreferences.taxConfig,
      themeMode = initialPreferences.themeMode,
    ),
  )
  val uiState: StateFlow<CalculatorScreenState> = _uiState.asStateFlow()

  private var amountJob: Job? = null
  private var phoneJob: Job? = null
  private var toastJob: Job? = null

  init {
    viewModelScope.launch {
      preferencesStorage.preferencesFlow.collect { prefs ->
        _uiState.update { current ->
          val configChanged = current.taxConfig != prefs.taxConfig
          val next = current.copy(
            themeMode = prefs.themeMode,
            taxConfig = prefs.taxConfig,
          )
          if (configChanged) {
            recomputeImmediately(next)
          } else {
            next
          }
        }
      }
    }

    errorLogStore?.let { store ->
      viewModelScope.launch {
        store.openCountFlow.collect { openCount ->
          _uiState.update { it.copy(openErrorCount = openCount) }
        }
      }
    }
  }

  fun onActiveTargetChanged(target: ActiveInputTarget) {
    if (_uiState.value.activeTarget != target) {
      errorLogStore?.recordBreadcrumb("Focused ${target.name.lowercase()} input")
    }
    _uiState.update { it.copy(activeTarget = target, isKeypadExpanded = true) }
  }

  fun onToggleKeypadExpanded() {
    _uiState.update { it.copy(isKeypadExpanded = !it.isKeypadExpanded) }
  }

  fun onKeypadDigit(digit: Char) {
    if (!digit.isDigit()) return
    when (_uiState.value.activeTarget) {
      ActiveInputTarget.AMOUNT -> {
        val current = _uiState.value.amountInput
        if (current.length >= 12) return
        val next = if (current == "0") digit.toString() else current + digit
        onAmountInputChanged(next)
      }
      ActiveInputTarget.PHONE -> {
        val current = _uiState.value.phoneInput
        if (current.length >= 16) return
        onPhoneInputChanged(current + digit)
      }
    }
  }

  fun onKeypadDotOrPlus() {
    when (_uiState.value.activeTarget) {
      ActiveInputTarget.AMOUNT -> {
        val current = _uiState.value.amountInput
        if (current.contains('.') || current.length >= 12) return
        val next = if (current.isEmpty()) "0." else "$current."
        onAmountInputChanged(next)
      }
      ActiveInputTarget.PHONE -> {
        val current = _uiState.value.phoneInput
        if (current.isEmpty()) {
          onPhoneInputChanged("+")
        }
      }
    }
  }

  fun onKeypadBackspace() {
    when (_uiState.value.activeTarget) {
      ActiveInputTarget.AMOUNT -> {
        val current = _uiState.value.amountInput
        if (current.isNotEmpty()) {
          onAmountInputChanged(current.dropLast(1))
        }
      }
      ActiveInputTarget.PHONE -> {
        val current = _uiState.value.phoneInput
        if (current.isNotEmpty()) {
          onPhoneInputChanged(current.dropLast(1))
        }
      }
    }
  }

  fun onKeypadClear() {
    when (_uiState.value.activeTarget) {
      ActiveInputTarget.AMOUNT -> onAmountInputChanged("")
      ActiveInputTarget.PHONE -> onPhoneInputChanged("")
    }
  }

  fun onQuickAmountSelected(amount: String) {
    errorLogStore?.recordBreadcrumb("Selected quick preset Rs $amount")
    _uiState.update { it.copy(activeTarget = ActiveInputTarget.AMOUNT) }
    onAmountInputChanged(amount)
  }

  fun onQuickPrefixPlus92() {
    errorLogStore?.recordBreadcrumb("Selected +92 prefix chip")
    _uiState.update { it.copy(activeTarget = ActiveInputTarget.PHONE) }
    val current = _uiState.value.phoneInput
    if (!current.startsWith("+92")) {
      onPhoneInputChanged("+92")
    }
  }

  fun onPastePhone(pastedText: String?) {
    if (pastedText.isNullOrBlank()) {
      errorLogStore?.recordBreadcrumb("Paste phone skipped (empty clipboard)")
      return
    }
    val sanitized = pastedText.trim().take(20)
    errorLogStore?.recordBreadcrumb("Pasted candidate phone input")
    _uiState.update { it.copy(activeTarget = ActiveInputTarget.PHONE) }
    onPhoneInputChanged(sanitized)
  }

  fun onAmountInputChanged(raw: String) {
    val validation = Money.validateAmount(raw)
    amountJob?.cancel()

    when (validation) {
      is Money.AmountValidation.Invalid -> {
        val nextState = if (validation.error == Money.ValidationError.EMPTY) {
          ResultPanelState.Idle
        } else {
          ResultPanelState.Invalid(validation.error)
        }
        _uiState.update {
          it.copy(
            amountInput = raw,
            resultState = nextState,
          )
        }
      }
      is Money.AmountValidation.Valid -> {
        val hadVisibleResult = _uiState.value.resultState is ResultPanelState.Result
        _uiState.update { it.copy(amountInput = raw) }

        amountJob = viewModelScope.launch {
          delay(debounceMs)
          val snapshot = _uiState.value
          if (!hadVisibleResult) {
            _uiState.update { it.copy(resultState = ResultPanelState.Loading(snapshot.mode)) }
            delay(skeletonMinMs)
          }
          val latest = _uiState.value
          val latestValidation = Money.validateAmount(latest.amountInput)
          if (latestValidation is Money.AmountValidation.Valid) {
            runCatching {
              calculator.calculate(
                input = latestValidation.amount,
                mode = latest.mode,
                config = latest.taxConfig,
              )
            }.onSuccess { result ->
              _uiState.update { it.copy(resultState = ResultPanelState.Result(result)) }
            }.onFailure { throwable ->
              errorLogStore?.logNonFatal(
                severity = ErrorSeverity.ERROR,
                message = "Tax calculation failed",
                throwable = throwable,
                contextInfo = "CalculatorViewModel.onAmountInputChanged (mode=${latest.mode})",
                explicitCause = ErrorCause.APP,
              )
              _uiState.update {
                it.copy(resultState = ResultPanelState.Invalid(Money.ValidationError.MALFORMED))
              }
            }
          }
        }
      }
    }
  }

  fun onPhoneInputChanged(raw: String) {
    _uiState.update { it.copy(phoneInput = raw) }
    phoneJob?.cancel()
    phoneJob = viewModelScope.launch {
      delay(debounceMs)
      runCatching {
        carrierDetector.analyze(_uiState.value.phoneInput)
      }.onSuccess { analysis ->
        _uiState.update { it.copy(phoneAnalysis = analysis) }
      }.onFailure { throwable ->
        errorLogStore?.logNonFatal(
          severity = ErrorSeverity.ERROR,
          message = "Carrier detection failed",
          throwable = throwable,
          contextInfo = "CalculatorViewModel.onPhoneInputChanged",
          explicitCause = ErrorCause.APP,
        )
      }
    }
  }

  fun onClearPhone() {
    phoneJob?.cancel()
    _uiState.update {
      it.copy(
        phoneInput = "",
        phoneAnalysis = PhoneAnalysis(
          canonicalNumber = null,
          carrier = Carrier.UNKNOWN,
          hasPrefixCandidate = false,
          isCompleteValid = false,
          isInvalidFormat = false,
        ),
      )
    }
  }

  fun onModeSelected(mode: CalculationMode) {
    if (_uiState.value.mode == mode) return
    errorLogStore?.recordBreadcrumb("Switched mode to ${mode.name}")
    amountJob?.cancel()
    _uiState.update { current ->
      val updated = current.copy(mode = mode)
      recomputeImmediately(updated)
    }
    viewModelScope.launch {
      preferencesStorage.setCalculationMode(mode)
    }
  }

  fun onOpenSettings() {
    errorLogStore?.recordBreadcrumb("Opened Settings sheet")
    _uiState.update { it.copy(isSettingsOpen = true) }
  }

  fun onDismissSettings() {
    _uiState.update { it.copy(isSettingsOpen = false) }
  }

  fun onOpenErrorLogs() {
    errorLogStore?.recordBreadcrumb("Opened Error Log & Diagnostics")
    _uiState.update { it.copy(isSettingsOpen = false, isErrorLogsOpen = true) }
  }

  fun onDismissErrorLogs() {
    errorLogStore?.recordBreadcrumb("Returned from Error Log & Diagnostics")
    _uiState.update { it.copy(isErrorLogsOpen = false, isSettingsOpen = true) }
  }

  fun onThemeModeSelected(themeMode: ThemeMode) {
    errorLogStore?.recordBreadcrumb("Changed theme to ${themeMode.name}")
    _uiState.update { it.copy(themeMode = themeMode) }
    viewModelScope.launch {
      preferencesStorage.setThemeMode(themeMode)
    }
  }

  fun onTaxPresetSelected(preset: TaxPreset) {
    errorLogStore?.recordBreadcrumb("Selected tax preset ${preset.name}")
    _uiState.update { current ->
      val updatedConfig = current.taxConfig.copy(preset = preset)
      recomputeImmediately(current.copy(taxConfig = updatedConfig))
    }
    viewModelScope.launch {
      preferencesStorage.setTaxPreset(preset)
    }
  }

  fun onReverseRoundingSelected(rounding: ReverseRoundingMode) {
    errorLogStore?.recordBreadcrumb("Changed reverse rounding to ${rounding.name}")
    _uiState.update { current ->
      val updatedConfig = current.taxConfig.copy(reverseRounding = rounding)
      recomputeImmediately(current.copy(taxConfig = updatedConfig))
    }
    viewModelScope.launch {
      preferencesStorage.setReverseRounding(rounding)
    }
  }

  fun onCopyCompleted() {
    errorLogStore?.recordBreadcrumb("Copied breakdown to clipboard")
    toastJob?.cancel()
    _uiState.update { it.copy(showCopiedToast = true) }
    toastJob = viewModelScope.launch {
      delay(toastDurationMs)
      _uiState.update { it.copy(showCopiedToast = false) }
    }
  }

  private fun recomputeImmediately(state: CalculatorScreenState): CalculatorScreenState {
    return when (val validation = Money.validateAmount(state.amountInput)) {
      is Money.AmountValidation.Valid -> {
        runCatching {
          calculator.calculate(
            input = validation.amount,
            mode = state.mode,
            config = state.taxConfig,
          )
        }.fold(
          onSuccess = { result -> state.copy(resultState = ResultPanelState.Result(result)) },
          onFailure = { throwable ->
            errorLogStore?.logNonFatal(
              severity = ErrorSeverity.ERROR,
              message = "Tax recomputation failed",
              throwable = throwable,
              contextInfo = "CalculatorViewModel.recomputeImmediately",
              explicitCause = ErrorCause.APP,
            )
            state.copy(resultState = ResultPanelState.Invalid(Money.ValidationError.MALFORMED))
          },
        )
      }
      is Money.AmountValidation.Invalid -> {
        val panelState = if (validation.error == Money.ValidationError.EMPTY) {
          ResultPanelState.Idle
        } else {
          ResultPanelState.Invalid(validation.error)
        }
        state.copy(resultState = panelState)
      }
    }
  }

  class Factory(
    private val calculator: TaxCalculator,
    private val carrierDetector: CarrierDetector,
    private val preferencesStorage: PreferencesStorage,
    private val initialPreferences: UserPreferences,
    private val errorLogStore: ErrorLogStore? = null,
  ) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
      return CalculatorViewModel(
        calculator = calculator,
        carrierDetector = carrierDetector,
        preferencesStorage = preferencesStorage,
        initialPreferences = initialPreferences,
        errorLogStore = errorLogStore,
      ) as T
    }
  }
}
