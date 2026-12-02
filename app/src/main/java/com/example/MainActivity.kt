package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.domain.TaxCalculator
import com.example.ui.calculator.CalculatorScreen
import com.example.ui.calculator.CalculatorViewModel
import com.example.ui.calculator.errorLogActions
import com.example.ui.diagnostics.ErrorLogViewModel
import com.example.ui.theme.BalanceWaveTheme
import kotlinx.coroutines.runBlocking

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    val app = application as BalanceWaveApp
    val initialPrefs = runBlocking { app.preferencesRepository.readInitialPreferences() }
    val viewModel: CalculatorViewModel by viewModels {
      CalculatorViewModel.Factory(TaxCalculator(), app.carrierRepository.detector, app.preferencesRepository, initialPrefs, app.errorLogRepository)
    }
    val errorLogViewModel: ErrorLogViewModel by viewModels { ErrorLogViewModel.Factory(app.errorLogRepository) }
    enableEdgeToEdge()
    setContent {
      val state by viewModel.uiState.collectAsStateWithLifecycle()
      val errorLogState by errorLogViewModel.uiState.collectAsStateWithLifecycle()
      BalanceWaveTheme(themeMode = state.themeMode, accentCarrier = state.phoneAnalysis.carrier) {
        CalculatorScreen(
          state = state,
          errorLogState = errorLogState,
          errorLogActions = errorLogActions(errorLogViewModel),
          onModeSelected = viewModel::onModeSelected,
          onActiveTargetChanged = viewModel::onActiveTargetChanged,
          onToggleKeypadExpanded = viewModel::onToggleKeypadExpanded,
          onKeypadDigit = viewModel::onKeypadDigit,
          onKeypadDotOrPlus = viewModel::onKeypadDotOrPlus,
          onKeypadBackspace = viewModel::onKeypadBackspace,
          onKeypadClear = viewModel::onKeypadClear,
          onQuickAmountSelected = viewModel::onQuickAmountSelected,
          onQuickPrefixPlus92 = viewModel::onQuickPrefixPlus92,
          onPastePhone = viewModel::onPastePhone,
          onClearPhone = viewModel::onClearPhone,
          onOpenSettings = viewModel::onOpenSettings,
          onDismissSettings = viewModel::onDismissSettings,
          onOpenErrorLogs = viewModel::onOpenErrorLogs,
          onDismissErrorLogs = viewModel::onDismissErrorLogs,
          onThemeModeSelected = viewModel::onThemeModeSelected,
          onTaxPresetSelected = viewModel::onTaxPresetSelected,
          onReverseRoundingSelected = viewModel::onReverseRoundingSelected,
          onCopyCompleted = viewModel::onCopyCompleted,
        )
      }
    }
  }
}
