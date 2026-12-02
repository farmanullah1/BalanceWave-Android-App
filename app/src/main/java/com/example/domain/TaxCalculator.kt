package com.example.domain

import com.example.core.Money
import com.example.core.ReverseRoundingMode
import com.example.core.TaxConfig
import com.example.core.TaxModel
import java.math.BigDecimal
import java.math.RoundingMode

enum class CalculationMode {
  FORWARD,
  REVERSE,
}

data class TaxResult(
  val inputAmount: BigDecimal,
  val rechargeAmount: BigDecimal,
  val netBalance: BigDecimal,
  val taxAmount: BigDecimal,
  val effectiveRatePercent: String,
  val taxModel: TaxModel,
  val mode: CalculationMode,
  val reverseRoundedUp: Boolean,
)

class TaxCalculator {
  fun calculate(
    input: BigDecimal,
    mode: CalculationMode,
    config: TaxConfig = TaxConfig(),
  ): TaxResult {
    require(input > BigDecimal.ZERO) { "Input amount must be positive" }
    require(input <= Money.MAX_AMOUNT) { "Input amount exceeds maximum" }

    val rate = config.rate
    val ratePercent = Money.formatRatePercent(rate)

    return when (mode) {
      CalculationMode.FORWARD -> {
        val rechargeRounded = input.setScale(Money.DISPLAY_SCALE, RoundingMode.HALF_UP)
        val netRaw = when (config.model) {
          TaxModel.INCLUSIVE_DIVISOR -> {
            val divisor = BigDecimal.ONE.add(rate)
            input.divide(divisor, Money.INTERNAL_SCALE, RoundingMode.HALF_UP)
          }
          TaxModel.SUBTRACTIVE -> {
            val multiplier = BigDecimal.ONE.subtract(rate)
            input.multiply(multiplier).setScale(Money.INTERNAL_SCALE, RoundingMode.HALF_UP)
          }
        }
        val netDisplay = netRaw.setScale(Money.DISPLAY_SCALE, RoundingMode.HALF_UP)
        val taxDisplay = rechargeRounded.subtract(netDisplay)

        TaxResult(
          inputAmount = rechargeRounded,
          rechargeAmount = rechargeRounded,
          netBalance = netDisplay,
          taxAmount = taxDisplay,
          effectiveRatePercent = ratePercent,
          taxModel = config.model,
          mode = mode,
          reverseRoundedUp = false,
        )
      }

      CalculationMode.REVERSE -> {
        val rawRecharge = when (config.model) {
          TaxModel.INCLUSIVE_DIVISOR -> {
            val multiplier = BigDecimal.ONE.add(rate)
            input.multiply(multiplier).setScale(Money.INTERNAL_SCALE, RoundingMode.HALF_UP)
          }
          TaxModel.SUBTRACTIVE -> {
            val divisor = BigDecimal.ONE.subtract(rate)
            input.divide(divisor, Money.INTERNAL_SCALE, RoundingMode.HALF_UP)
          }
        }

        val rechargeDisplay = when (config.reverseRounding) {
          ReverseRoundingMode.CEILING_WHOLE_RUPEE -> {
            rawRecharge.setScale(0, RoundingMode.CEILING)
              .setScale(Money.DISPLAY_SCALE, RoundingMode.HALF_UP)
          }
          ReverseRoundingMode.HALF_UP_TWO_DECIMALS -> {
            rawRecharge.setScale(Money.DISPLAY_SCALE, RoundingMode.HALF_UP)
          }
        }

        val creditedRaw = when (config.model) {
          TaxModel.INCLUSIVE_DIVISOR -> {
            val divisor = BigDecimal.ONE.add(rate)
            rechargeDisplay.divide(divisor, Money.INTERNAL_SCALE, RoundingMode.HALF_UP)
          }
          TaxModel.SUBTRACTIVE -> {
            val multiplier = BigDecimal.ONE.subtract(rate)
            rechargeDisplay.multiply(multiplier).setScale(Money.INTERNAL_SCALE, RoundingMode.HALF_UP)
          }
        }
        val creditedDisplay = creditedRaw.setScale(Money.DISPLAY_SCALE, RoundingMode.HALF_UP)
        val taxDisplay = rechargeDisplay.subtract(creditedDisplay)

        TaxResult(
          inputAmount = input.setScale(Money.DISPLAY_SCALE, RoundingMode.HALF_UP),
          rechargeAmount = rechargeDisplay,
          netBalance = creditedDisplay,
          taxAmount = taxDisplay,
          effectiveRatePercent = ratePercent,
          taxModel = config.model,
          mode = mode,
          reverseRoundedUp = config.reverseRounding == ReverseRoundingMode.CEILING_WHOLE_RUPEE,
        )
      }
    }
  }
}
