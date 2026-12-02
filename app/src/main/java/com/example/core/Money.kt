package com.example.core

import java.math.BigDecimal
import java.math.RoundingMode
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.text.NumberFormat
import java.util.Locale

object Money {
  const val INTERNAL_SCALE = 4
  const val DISPLAY_SCALE = 2
  val MAX_AMOUNT: BigDecimal = BigDecimal("1000000")

  private val pkLocale: Locale = Locale.Builder().setLanguage("en").setRegion("PK").build()

  enum class ValidationError {
    EMPTY,
    NON_POSITIVE,
    EXCEEDS_MAX,
    TOO_MANY_DECIMALS,
    MALFORMED,
  }

  sealed interface AmountValidation {
    data class Valid(val amount: BigDecimal) : AmountValidation

    data class Invalid(val error: ValidationError) : AmountValidation
  }

  fun validateAmount(rawInput: String): AmountValidation {
    val trimmed = rawInput.trim().replace(",", "")
    if (trimmed.isEmpty()) {
      return AmountValidation.Invalid(ValidationError.EMPTY)
    }

    if (trimmed.startsWith("-")) {
      val unsigned = trimmed.removePrefix("-")
      val parsed = unsigned.toBigDecimalOrNull()
      return if (parsed != null) {
        AmountValidation.Invalid(ValidationError.NON_POSITIVE)
      } else {
        AmountValidation.Invalid(ValidationError.MALFORMED)
      }
    }

    if (!Regex("^\\d+(\\.\\d*)?$").matches(trimmed)) {
      return AmountValidation.Invalid(ValidationError.MALFORMED)
    }

    val dotIndex = trimmed.indexOf('.')
    if (dotIndex != -1) {
      val decimals = trimmed.substring(dotIndex + 1)
      if (decimals.length > DISPLAY_SCALE) {
        return AmountValidation.Invalid(ValidationError.TOO_MANY_DECIMALS)
      }
      if (decimals.isEmpty() && trimmed.length == 1) {
        return AmountValidation.Invalid(ValidationError.MALFORMED)
      }
    }

    val value = trimmed.toBigDecimalOrNull()
      ?: return AmountValidation.Invalid(ValidationError.MALFORMED)

    if (value.compareTo(BigDecimal.ZERO) <= 0) {
      return AmountValidation.Invalid(ValidationError.NON_POSITIVE)
    }

    if (value > MAX_AMOUNT) {
      return AmountValidation.Invalid(ValidationError.EXCEEDS_MAX)
    }

    return AmountValidation.Valid(value.setScale(INTERNAL_SCALE, RoundingMode.HALF_UP))
  }

  fun formatRs(amount: BigDecimal): String {
    val rounded = amount.setScale(DISPLAY_SCALE, RoundingMode.HALF_UP)
    val formatter = NumberFormat.getNumberInstance(pkLocale)
    if (formatter is DecimalFormat) {
      val symbols = DecimalFormatSymbols(pkLocale).apply {
        groupingSeparator = ','
        decimalSeparator = '.'
      }
      formatter.decimalFormatSymbols = symbols
      formatter.minimumFractionDigits = DISPLAY_SCALE
      formatter.maximumFractionDigits = DISPLAY_SCALE
      formatter.isGroupingUsed = true
    } else {
      formatter.minimumFractionDigits = DISPLAY_SCALE
      formatter.maximumFractionDigits = DISPLAY_SCALE
      formatter.isGroupingUsed = true
    }
    return "Rs ${formatter.format(rounded)}"
  }

  fun formatPlainNumber(amount: BigDecimal): String {
    val rounded = amount.setScale(DISPLAY_SCALE, RoundingMode.HALF_UP)
    val formatter = NumberFormat.getNumberInstance(pkLocale)
    if (formatter is DecimalFormat) {
      val symbols = DecimalFormatSymbols(pkLocale).apply {
        groupingSeparator = ','
        decimalSeparator = '.'
      }
      formatter.decimalFormatSymbols = symbols
    }
    formatter.minimumFractionDigits = DISPLAY_SCALE
    formatter.maximumFractionDigits = DISPLAY_SCALE
    formatter.isGroupingUsed = true
    return formatter.format(rounded)
  }

  fun formatRatePercent(rate: BigDecimal): String {
    return rate.multiply(BigDecimal("100"))
      .stripTrailingZeros()
      .toPlainString()
  }
}
