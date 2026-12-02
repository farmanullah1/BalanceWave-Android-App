package com.example.core

import java.math.BigDecimal

enum class TaxModel {
  INCLUSIVE_DIVISOR,
  SUBTRACTIVE,
}

enum class TaxPreset(
  val rate: BigDecimal,
  val model: TaxModel,
) {
  FED_15_INCLUSIVE(BigDecimal("0.15"), TaxModel.INCLUSIVE_DIVISOR),
  FED_135_INCLUSIVE(BigDecimal("0.135"), TaxModel.INCLUSIVE_DIVISOR),
  FED_135_SUBTRACTIVE(BigDecimal("0.135"), TaxModel.SUBTRACTIVE),
}

enum class ReverseRoundingMode {
  CEILING_WHOLE_RUPEE,
  HALF_UP_TWO_DECIMALS,
}

data class TaxConfig(
  val preset: TaxPreset = TaxPreset.FED_15_INCLUSIVE,
  val reverseRounding: ReverseRoundingMode = ReverseRoundingMode.CEILING_WHOLE_RUPEE,
) {
  val rate: BigDecimal
    get() = preset.rate

  val model: TaxModel
    get() = preset.model
}
