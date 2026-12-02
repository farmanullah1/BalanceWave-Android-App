package com.example

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.test.core.app.ApplicationProvider
import com.example.core.ReverseRoundingMode
import com.example.core.TaxPreset
import com.example.data.CarrierRepository
import com.example.data.PreferencesStorage
import com.example.data.ThemeMode
import com.example.data.UserPreferences
import com.example.diagnostics.ErrorCause
import com.example.diagnostics.ErrorLogItem
import com.example.diagnostics.ErrorLogStore
import com.example.diagnostics.ErrorSeverity
import com.example.diagnostics.ErrorStatus
import com.example.domain.CalculationMode
import com.example.domain.TaxCalculator
import com.example.ui.calculator.CalculatorScreen
import com.example.ui.calculator.CalculatorViewModel
import com.example.ui.calculator.errorLogActions
import com.example.ui.diagnostics.ErrorLogViewModel
import com.example.ui.theme.BalanceWaveTheme
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h915dp-mdpi")
class CalculatorScreenRobolectricTest {

  @get:Rule
  val composeTestRule = createComposeRule()

  private class FakePreferencesStorage : PreferencesStorage {
    private val state = MutableStateFlow(UserPreferences())
    override val preferencesFlow: Flow<UserPreferences> = state

    override suspend fun readInitialPreferences(): UserPreferences = state.value

    override suspend fun setThemeMode(mode: ThemeMode) {
      state.value = state.value.copy(themeMode = mode)
    }

    override suspend fun setCalculationMode(mode: CalculationMode) {
      state.value = state.value.copy(lastMode = mode)
    }

    override suspend fun setTaxPreset(preset: TaxPreset) {
      state.value = state.value.copy(taxConfig = state.value.taxConfig.copy(preset = preset))
    }

    override suspend fun setReverseRounding(rounding: ReverseRoundingMode) {
      state.value = state.value.copy(
        taxConfig = state.value.taxConfig.copy(reverseRounding = rounding),
      )
    }
  }

  private class FakeErrorLogStore(initialLogs: List<ErrorLogItem> = emptyList()) : ErrorLogStore {
    private val state = MutableStateFlow(initialLogs)
    override val logsFlow: Flow<List<ErrorLogItem>> = state
    override val openCountFlow: Flow<Int> = state.map { list ->
      list.count { it.status != ErrorStatus.RESOLVED }
    }

    override fun recordBreadcrumb(step: String) {}

    override fun logNonFatal(
      severity: ErrorSeverity,
      message: String,
      throwable: Throwable?,
      contextInfo: String,
      explicitCause: ErrorCause?,
    ) {}

    override fun logFatalBlocking(threadName: String, throwable: Throwable) {}

    override suspend fun updateStatus(id: Long, status: ErrorStatus) {
      state.value = state.value.map { if (it.id == id) it.copy(status = status) else it }
    }

    override suspend fun clearAll() {
      state.value = emptyList()
    }
  }

  private fun launchCalculator(initialLogs: List<ErrorLogItem> = emptyList()): CalculatorViewModel {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val carrierRepo = CarrierRepository(context)
    val prefs = FakePreferencesStorage()
    val errorLogStore = FakeErrorLogStore(initialLogs)
    val viewModel = CalculatorViewModel(
      calculator = TaxCalculator(),
      carrierDetector = carrierRepo.detector,
      preferencesStorage = prefs,
      initialPreferences = UserPreferences(),
      errorLogStore = errorLogStore,
      debounceMs = 0L,
      skeletonMinMs = 0L,
      toastDurationMs = 2_000L,
    )
    val errorLogViewModel = ErrorLogViewModel(
      errorLogStore = errorLogStore,
      toastDurationMs = 2_000L,
    )

    composeTestRule.setContent {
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
    composeTestRule.waitForIdle()
    return viewModel
  }

  private fun settleAnimations() {
    composeTestRule.mainClock.advanceTimeBy(800L)
    composeTestRule.waitForIdle()
  }

  @Test
  fun `flow1 forward recharge 100 computes 86_96 and 13_04 and copies with toast`() {
    launchCalculator()

    composeTestRule.onNodeWithTag("idle_card").performScrollTo().assertIsDisplayed()
    composeTestRule.onNodeWithTag("key_1").performClick()
    composeTestRule.onNodeWithTag("key_0").performClick()
    composeTestRule.onNodeWithTag("key_0").performClick()
    settleAnimations()

    composeTestRule.onNodeWithTag("result_card").performScrollTo().assertIsDisplayed()
    composeTestRule.onNodeWithTag("result_hero_amount").assertTextContains("Rs 86.96")
    composeTestRule.onNodeWithTag("breakdown_tax_value").assertTextContains("Rs 13.04")
    composeTestRule.onNodeWithTag("breakdown_input_value").assertTextContains("Rs 100.00")

    composeTestRule.onNodeWithTag("copy_pill_button").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("copied_toast").assertIsDisplayed()
  }

  @Test
  fun `flow2 reverse mode and settings tax model switch update result`() {
    launchCalculator()

    composeTestRule.onNodeWithTag("preset_100").performClick()
    settleAnimations()

    composeTestRule.onNodeWithTag("mode_reverse").performScrollTo().performClick()
    settleAnimations()
    composeTestRule.onNodeWithTag("result_hero_amount").performScrollTo().assertTextContains("Rs 115.00")

    composeTestRule.onNodeWithTag("settings_button").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("settings_sheet").assertIsDisplayed()

    composeTestRule.onNodeWithTag("tax_preset_135_subtractive").performClick()
    composeTestRule.onNodeWithTag("settings_close_button").performClick()
    settleAnimations()

    // 100 / 0.865 = 115.6069 -> ceil whole rupee = Rs 116.00
    composeTestRule.onNodeWithTag("result_hero_amount").performScrollTo().assertTextContains("Rs 116.00")
  }

  @Test
  fun `flow3 carrier detection and invalid amount validation do not crash`() {
    launchCalculator()

    composeTestRule.onNodeWithTag("phone_input_card").performScrollTo().performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("preset_plus92").performClick()
    composeTestRule.onNodeWithTag("key_3").performClick()
    composeTestRule.onNodeWithTag("key_0").performClick()
    composeTestRule.onNodeWithTag("key_0").performClick()
    settleAnimations()

    composeTestRule.onNodeWithTag("phone_input_card").performScrollTo()
    composeTestRule.onNodeWithTag("carrier_chip", useUnmergedTree = true).assertIsDisplayed()
    composeTestRule.onNodeWithText("Jazz", useUnmergedTree = true).assertIsDisplayed()

    composeTestRule.onNodeWithTag("amount_input_card").performScrollTo().performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("key_0").performClick()
    settleAnimations()

    composeTestRule.onNodeWithTag("validation_error_card").performScrollTo().assertIsDisplayed()
  }

  @Test
  fun `flow4 settings error logs view filter toggle status copy and clear`() {
    val sampleLogs = listOf(
      ErrorLogItem(
        id = 1L,
        timestampMs = 1_764_640_000_000L,
        appVersion = "1.0 (1)",
        deviceModel = "Pixel Test",
        osVersion = "Android 16 (API 36)",
        errorMessage = "Sample fatal crash report",
        stackTrace = "at com.example.CalculatorViewModel.onAmount(CalculatorViewModel.kt:88)",
        contextInfo = "CalculatorViewModel",
        cause = ErrorCause.APP,
        severity = ErrorSeverity.FATAL,
        status = ErrorStatus.OPEN,
        reproSteps = "1. Selected Reverse mode",
      ),
      ErrorLogItem(
        id = 2L,
        timestampMs = 1_764_639_000_000L,
        appVersion = "1.0 (1)",
        deviceModel = "Pixel Test",
        osVersion = "Android 16 (API 36)",
        errorMessage = "Minor preference I/O warning",
        stackTrace = "",
        contextInfo = "UserPreferencesRepository",
        cause = ErrorCause.DEVICE,
        severity = ErrorSeverity.WARNING,
        status = ErrorStatus.OPEN,
        reproSteps = "",
      ),
    )

    launchCalculator(initialLogs = sampleLogs)

    composeTestRule.onNodeWithTag("settings_button").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("settings_error_logs_row").performScrollTo().performClick()
    settleAnimations()

    composeTestRule.onNodeWithTag("error_log_screen").assertIsDisplayed()
    composeTestRule.onNodeWithTag("error_log_card_1").assertIsDisplayed()
    composeTestRule.onNodeWithTag("error_log_card_2").assertIsDisplayed()

    // Filter to FATAL only
    composeTestRule.onNodeWithTag("filter_severity_FATAL").performScrollTo().performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("error_log_card_1").assertIsDisplayed()
    composeTestRule.onNodeWithTag("error_log_card_2").assertDoesNotExist()

    // Expand entry #1 and toggle status to Resolved
    composeTestRule.onNodeWithTag("error_log_card_header_1").performClick()
    settleAnimations()
    composeTestRule.onNodeWithText("Sample fatal crash report").assertIsDisplayed()
    composeTestRule.onNodeWithTag("status_toggle_1_RESOLVED").performScrollTo().performClick()
    composeTestRule.waitForIdle()

    // Copy filtered report
    composeTestRule.onNodeWithTag("error_log_copy_report").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("error_log_copied_toast").assertIsDisplayed()

    // Reset filters and clear all with confirmation dialog
    composeTestRule.onNodeWithTag("filter_all").performScrollTo().performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("error_log_clear_all_button").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("error_log_clear_confirm_dialog").assertIsDisplayed()
    composeTestRule.onNodeWithTag("error_log_clear_confirm_button").performClick()
    settleAnimations()

    composeTestRule.onNodeWithTag("error_log_empty_card").assertIsDisplayed()
  }

  @Test
  @Config(sdk = [36], qualifiers = "w320dp-h640dp-mdpi")
  fun `compact 320dp screen renders keypad and result without crash`() {
    launchCalculator()
    composeTestRule.onNodeWithTag("preset_100").performClick()
    settleAnimations()
    composeTestRule.onNodeWithTag("result_card").performScrollTo().assertIsDisplayed()
    composeTestRule.onNodeWithTag("liquid_glass_keypad").assertIsDisplayed()
  }

  @Test
  @Config(sdk = [36], qualifiers = "w840dp-h600dp-mdpi")
  fun `tablet 840dp screen renders two-column layout cleanly`() {
    launchCalculator()
    composeTestRule.onNodeWithTag("preset_1000").performClick()
    settleAnimations()
    composeTestRule.onNodeWithTag("result_card").assertIsDisplayed()
    composeTestRule.onNodeWithTag("result_hero_amount").assertTextContains("Rs 869.57")
    composeTestRule.onNodeWithTag("liquid_glass_keypad").assertIsDisplayed()
  }
}
