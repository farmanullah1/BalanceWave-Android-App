package com.example.domain

data class PhoneAnalysis(
  val canonicalNumber: String?,
  val carrier: Carrier,
  val hasPrefixCandidate: Boolean,
  val isCompleteValid: Boolean,
  val isInvalidFormat: Boolean,
)

class CarrierDetector(
  // TODO verify against PTA numbering plan
  private val prefixMap: Map<String, Carrier>,
) {
  fun normalize(raw: String): String? {
    val cleaned = cleanInput(raw) ?: return null
    val candidate = when {
      cleaned.startsWith("+92") -> "0" + cleaned.removePrefix("+92")
      cleaned.startsWith("0092") -> "0" + cleaned.removePrefix("0092")
      cleaned.startsWith("923") && cleaned.length == 12 -> "0" + cleaned.removePrefix("92")
      cleaned.startsWith("3") && cleaned.length == 10 -> "0$cleaned"
      else -> cleaned
    }
    return if (candidate.length == 11 && candidate.startsWith("03") && candidate.all(Char::isDigit)) {
      candidate
    } else {
      null
    }
  }

  fun detect(canonical: String): Carrier {
    if (canonical.length < 3 || !canonical.startsWith("03") || !canonical.all(Char::isDigit)) {
      return Carrier.UNKNOWN
    }
    if (canonical.length >= 4) {
      val fourDigit = canonical.substring(0, 4)
      prefixMap[fourDigit]?.let { return it }
    }
    val threeDigit = canonical.substring(0, 3)
    return prefixMap[threeDigit] ?: Carrier.UNKNOWN
  }

  fun analyze(raw: String): PhoneAnalysis {
    if (raw.isBlank()) {
      return PhoneAnalysis(
        canonicalNumber = null,
        carrier = Carrier.UNKNOWN,
        hasPrefixCandidate = false,
        isCompleteValid = false,
        isInvalidFormat = false,
      )
    }

    val cleaned = cleanInput(raw)
      ?: return PhoneAnalysis(
        canonicalNumber = null,
        carrier = Carrier.UNKNOWN,
        hasPrefixCandidate = false,
        isCompleteValid = false,
        isInvalidFormat = true,
      )

    val partialCanonical = toPartialCanonical(cleaned)
      ?: return PhoneAnalysis(
        canonicalNumber = null,
        carrier = Carrier.UNKNOWN,
        hasPrefixCandidate = false,
        isCompleteValid = false,
        isInvalidFormat = true,
      )

    val isFullValid = partialCanonical.length == 11 && partialCanonical.startsWith("03")
    val isTooLong = partialCanonical.length > 11
    val wrongStart = (partialCanonical.length >= 2 && !partialCanonical.startsWith("03"))

    if (isTooLong || wrongStart) {
      return PhoneAnalysis(
        canonicalNumber = null,
        carrier = Carrier.UNKNOWN,
        hasPrefixCandidate = false,
        isCompleteValid = false,
        isInvalidFormat = true,
      )
    }

    val detected = if (partialCanonical.length >= 3) detect(partialCanonical) else Carrier.UNKNOWN
    return PhoneAnalysis(
      canonicalNumber = if (isFullValid) partialCanonical else null,
      carrier = detected,
      hasPrefixCandidate = partialCanonical.length >= 3,
      isCompleteValid = isFullValid,
      isInvalidFormat = false,
    )
  }

  private fun cleanInput(raw: String): String? {
    val stripped = raw.replace(Regex("[\\s\\-().]"), "")
    if (stripped.isEmpty()) return ""
    val plusCount = stripped.count { it == '+' }
    if (plusCount > 1 || (plusCount == 1 && !stripped.startsWith("+"))) {
      return null
    }
    val digitsOnly = stripped.removePrefix("+")
    if (digitsOnly.isNotEmpty() && !digitsOnly.all(Char::isDigit)) {
      return null
    }
    return stripped
  }

  private fun toPartialCanonical(cleaned: String): String? {
    return when {
      cleaned == "+" || cleaned == "0" -> "0"
      cleaned.startsWith("+92") -> {
        val rest = cleaned.removePrefix("+92")
        if (rest.isEmpty()) "0" else "0$rest"
      }
      cleaned.startsWith("+9") -> "0"
      cleaned.startsWith("+") -> null
      cleaned.startsWith("0092") -> {
        val rest = cleaned.removePrefix("0092")
        if (rest.isEmpty()) "0" else "0$rest"
      }
      cleaned == "009" || cleaned == "00" -> "0"
      cleaned.startsWith("923") -> "0" + cleaned.removePrefix("92")
      cleaned.startsWith("3") -> "0$cleaned"
      else -> cleaned
    }
  }
}
