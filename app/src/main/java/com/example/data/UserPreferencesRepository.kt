package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.core.ReverseRoundingMode
import com.example.core.TaxConfig
import com.example.core.TaxPreset
import com.example.diagnostics.ErrorCause
import com.example.diagnostics.ErrorLogStore
import com.example.diagnostics.ErrorSeverity
import com.example.domain.CalculationMode
import java.io.IOException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

enum class ThemeMode {
  SYSTEM,
  LIGHT,
  DARK,
}

data class UserPreferences(
  val themeMode: ThemeMode = ThemeMode.SYSTEM,
  val lastMode: CalculationMode = CalculationMode.FORWARD,
  val taxConfig: TaxConfig = TaxConfig(),
)

private val Context.balanceWaveDataStore: DataStore<Preferences> by
  preferencesDataStore(name = "balancewave_preferences")

interface PreferencesStorage {
  val preferencesFlow: Flow<UserPreferences>
  suspend fun readInitialPreferences(): UserPreferences
  suspend fun setThemeMode(mode: ThemeMode)
  suspend fun setCalculationMode(mode: CalculationMode)
  suspend fun setTaxPreset(preset: TaxPreset)
  suspend fun setReverseRounding(rounding: ReverseRoundingMode)
}

class UserPreferencesRepository(
  private val context: Context,
  private val errorLogStore: ErrorLogStore? = null,
) : PreferencesStorage {
  private val dataStore = context.balanceWaveDataStore

  override val preferencesFlow: Flow<UserPreferences> =
    dataStore.data
      .catch { exception ->
        if (exception is IOException) {
          errorLogStore?.logNonFatal(
            severity = ErrorSeverity.WARNING,
            message = "Unable to read local preferences; using defaults",
            throwable = exception,
            contextInfo = "UserPreferencesRepository.preferencesFlow",
            explicitCause = ErrorCause.DEVICE,
          )
          emit(emptyPreferences())
        } else {
          throw exception
        }
      }
      .map { prefs -> mapPreferences(prefs) }

  override suspend fun readInitialPreferences(): UserPreferences {
    return preferencesFlow.first()
  }

  override suspend fun setThemeMode(mode: ThemeMode) {
    safeEdit("setThemeMode") { prefs -> prefs[KEY_THEME_MODE] = mode.name }
  }

  override suspend fun setCalculationMode(mode: CalculationMode) {
    safeEdit("setCalculationMode") { prefs -> prefs[KEY_LAST_MODE] = mode.name }
  }

  override suspend fun setTaxPreset(preset: TaxPreset) {
    safeEdit("setTaxPreset") { prefs -> prefs[KEY_TAX_PRESET] = preset.name }
  }

  override suspend fun setReverseRounding(rounding: ReverseRoundingMode) {
    safeEdit("setReverseRounding") { prefs -> prefs[KEY_REVERSE_ROUNDING] = rounding.name }
  }

  private suspend fun safeEdit(
    actionName: String,
    transform: (androidx.datastore.preferences.core.MutablePreferences) -> Unit,
  ) {
    runCatching {
      dataStore.edit { prefs -> transform(prefs) }
    }.onFailure { throwable ->
      errorLogStore?.logNonFatal(
        severity = ErrorSeverity.WARNING,
        message = "Unable to persist preference update",
        throwable = throwable,
        contextInfo = "UserPreferencesRepository.$actionName",
        explicitCause = ErrorCause.DEVICE,
      )
    }
  }

  private fun mapPreferences(prefs: Preferences): UserPreferences {
    val themeMode =
      prefs[KEY_THEME_MODE]?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() }
        ?: ThemeMode.SYSTEM
    val lastMode =
      prefs[KEY_LAST_MODE]?.let { runCatching { CalculationMode.valueOf(it) }.getOrNull() }
        ?: CalculationMode.FORWARD
    val preset =
      prefs[KEY_TAX_PRESET]?.let { runCatching { TaxPreset.valueOf(it) }.getOrNull() }
        ?: TaxPreset.FED_15_INCLUSIVE
    val rounding =
      prefs[KEY_REVERSE_ROUNDING]?.let {
        runCatching { ReverseRoundingMode.valueOf(it) }.getOrNull()
      } ?: ReverseRoundingMode.CEILING_WHOLE_RUPEE

    return UserPreferences(
      themeMode = themeMode,
      lastMode = lastMode,
      taxConfig = TaxConfig(preset = preset, reverseRounding = rounding),
    )
  }

  private companion object {
    val KEY_THEME_MODE = stringPreferencesKey("theme_mode")
    val KEY_LAST_MODE = stringPreferencesKey("last_mode")
    val KEY_TAX_PRESET = stringPreferencesKey("tax_preset")
    val KEY_REVERSE_ROUNDING = stringPreferencesKey("reverse_rounding")
  }
}
