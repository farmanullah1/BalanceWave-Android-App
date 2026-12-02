package com.example

import com.example.core.Money
import com.example.core.ReverseRoundingMode
import com.example.core.TaxConfig
import com.example.core.TaxModel
import com.example.core.TaxPreset
import com.example.domain.CalculationMode
import com.example.domain.TaxCalculator
import java.math.BigDecimal
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TaxCalculatorTest {
  private val calculator = TaxCalculator()

  @Test
  fun `forward 15 percent inclusive divisor on 100 yields 86_96 and 13_04`() {
    val result = calculator.calculate(BigDecimal("100"), CalculationMode.FORWARD)
    assertEquals(BigDecimal("100.00"), result.rechargeAmount)
    assertEquals(BigDecimal("86.96"), result.netBalance)
    assertEquals(BigDecimal("13.04"), result.taxAmount)
    assertEquals("15", result.effectiveRatePercent)
    assertEquals(TaxModel.INCLUSIVE_DIVISOR, result.taxModel)
  }

  @Test
  fun `forward 15 percent inclusive divisor on 1000 yields 869_57 and 130_43`() {
    val result = calculator.calculate(BigDecimal("1000"), CalculationMode.FORWARD)
    assertEquals(BigDecimal("869.57"), result.netBalance)
    assertEquals(BigDecimal("130.43"), result.taxAmount)
    assertEquals(BigDecimal("1000.00"), result.netBalance.add(result.taxAmount))
  }

  @Test
  fun `forward 15 percent inclusive divisor on 500 yields 434_78 and 65_22`() {
    val result = calculator.calculate(BigDecimal("500"), CalculationMode.FORWARD)
    assertEquals(BigDecimal("434.78"), result.netBalance)
    assertEquals(BigDecimal("65.22"), result.taxAmount)
  }

  @Test
  fun `forward 13_5 percent inclusive divisor on 100 yields 88_11 and 11_89`() {
    val config = TaxConfig(preset = TaxPreset.FED_135_INCLUSIVE)
    val result = calculator.calculate(BigDecimal("100"), CalculationMode.FORWARD, config)
    assertEquals(BigDecimal("88.11"), result.netBalance)
    assertEquals(BigDecimal("11.89"), result.taxAmount)
    assertEquals("13.5", result.effectiveRatePercent)
  }

  @Test
  fun `forward 13_5 percent subtractive on 100 yields 86_50 and 13_50`() {
    val config = TaxConfig(preset = TaxPreset.FED_135_SUBTRACTIVE)
    val result = calculator.calculate(BigDecimal("100"), CalculationMode.FORWARD, config)
    assertEquals(BigDecimal("86.50"), result.netBalance)
    assertEquals(BigDecimal("13.50"), result.taxAmount)
    assertEquals(TaxModel.SUBTRACTIVE, result.taxModel)
  }

  @Test
  fun `reverse 15 percent on 100 yields exact 115_00`() {
    val result = calculator.calculate(BigDecimal("100"), CalculationMode.REVERSE)
    assertEquals(BigDecimal("115.00"), result.rechargeAmount)
    assertEquals(BigDecimal("100.00"), result.netBalance)
    assertEquals(BigDecimal("15.00"), result.taxAmount)
  }

  @Test
  fun `reverse 15 percent on 87 rounds up to 101_00 in ceiling mode`() {
    val config = TaxConfig(
      preset = TaxPreset.FED_15_INCLUSIVE,
      reverseRounding = ReverseRoundingMode.CEILING_WHOLE_RUPEE,
    )
    val result = calculator.calculate(BigDecimal("87"), CalculationMode.REVERSE, config)
    assertEquals(BigDecimal("101.00"), result.rechargeAmount)
    assertEquals(BigDecimal("87.83"), result.netBalance)
    assertEquals(BigDecimal("13.17"), result.taxAmount)
  }

  @Test
  fun `reverse 15 percent on 87 keeps 100_05 in two decimal mode`() {
    val config = TaxConfig(
      preset = TaxPreset.FED_15_INCLUSIVE,
      reverseRounding = ReverseRoundingMode.HALF_UP_TWO_DECIMALS,
    )
    val result = calculator.calculate(BigDecimal("87"), CalculationMode.REVERSE, config)
    assertEquals(BigDecimal("100.05"), result.rechargeAmount)
    assertEquals(BigDecimal("87.00"), result.netBalance)
    assertEquals(BigDecimal("13.05"), result.taxAmount)
  }

  @Test
  fun `reverse 13_5 percent subtractive on 86_50 yields 100_00`() {
    val config = TaxConfig(
      preset = TaxPreset.FED_135_SUBTRACTIVE,
      reverseRounding = ReverseRoundingMode.CEILING_WHOLE_RUPEE,
    )
    val result = calculator.calculate(BigDecimal("86.50"), CalculationMode.REVERSE, config)
    assertEquals(BigDecimal("100.00"), result.rechargeAmount)
    assertEquals(BigDecimal("86.50"), result.netBalance)
  }

  @Test
  fun `forward max amount 1000000 computes cleanly without overflow`() {
    val result = calculator.calculate(BigDecimal("1000000"), CalculationMode.FORWARD)
    assertEquals(BigDecimal("1000000.00"), result.rechargeAmount)
    assertEquals(BigDecimal("869565.22"), result.netBalance)
    assertEquals(BigDecimal("130434.78"), result.taxAmount)
  }

  @Test
  fun `forward small fractional amount 0_01 handles rounding cleanly`() {
    val result = calculator.calculate(BigDecimal("0.01"), CalculationMode.FORWARD)
    assertEquals(BigDecimal("0.01"), result.netBalance)
    assertEquals(BigDecimal("0.00"), result.taxAmount)
  }

  @Test
  fun `validation rejects empty input`() {
    val validation = Money.validateAmount("")
    assertEquals(Money.AmountValidation.Invalid(Money.ValidationError.EMPTY), validation)
  }

  @Test
  fun `validation rejects zero and negative amounts`() {
    assertEquals(
      Money.AmountValidation.Invalid(Money.ValidationError.NON_POSITIVE),
      Money.validateAmount("0"),
    )
    assertEquals(
      Money.AmountValidation.Invalid(Money.ValidationError.NON_POSITIVE),
      Money.validateAmount("-50"),
    )
  }

  @Test
  fun `validation rejects amount over 1000000`() {
    assertEquals(
      Money.AmountValidation.Invalid(Money.ValidationError.EXCEEDS_MAX),
      Money.validateAmount("1000000.01"),
    )
  }

  @Test
  fun `validation rejects more than two decimal places`() {
    assertEquals(
      Money.AmountValidation.Invalid(Money.ValidationError.TOO_MANY_DECIMALS),
      Money.validateAmount("100.123"),
    )
  }

  @Test
  fun `validation rejects non-numeric malformed input`() {
    assertEquals(
      Money.AmountValidation.Invalid(Money.ValidationError.MALFORMED),
      Money.validateAmount("12abc"),
    )
    assertEquals(
      Money.AmountValidation.Invalid(Money.ValidationError.MALFORMED),
      Money.validateAmount("12.3.4"),
    )
  }

  @Test
  fun `money formatting outputs en_PK thousands separator and Rs prefix`() {
    assertEquals("Rs 1,000.00", Money.formatRs(BigDecimal("1000")))
    assertEquals("Rs 86.96", Money.formatRs(BigDecimal("86.9565")))
    assertTrue(Money.validateAmount("1000000") is Money.AmountValidation.Valid)
  }
}
