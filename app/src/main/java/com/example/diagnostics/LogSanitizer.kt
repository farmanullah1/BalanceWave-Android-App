package com.example.diagnostics

object LogSanitizer {
  private val pkPhoneRegex = Regex(
    """(?<!\d)(?:\+?92|0092|0)?[\s\-.(]*3\d{2}[\s\-.)]*\d{3}[\s\-.]*\d{4}(?!\d)""",
  )
  private val emailRegex = Regex("""[A-Za-z0-9._%+\-]+@[A-Za-z0-9.\-]+\.[A-Za-z]{2,}""")
  private val longDigitTokenRegex = Regex("""\b\d{9,}\b""")
  private val bearerOrKeyRegex = Regex("""(?i)(bearer|token|secret|password|apikey)\s*[:=]\s*\S+""")

  fun scrub(raw: String?): String {
    if (raw.isNullOrBlank()) return ""
    var sanitized = raw
    sanitized = pkPhoneRegex.replace(sanitized, "[REDACTED_PHONE]")
    sanitized = emailRegex.replace(sanitized, "[REDACTED_EMAIL]")
    sanitized = bearerOrKeyRegex.replace(sanitized) { match ->
      "${match.groupValues[1]}=[REDACTED]"
    }
    sanitized = longDigitTokenRegex.replace(sanitized, "[REDACTED_NUM]")
    return sanitized
  }
}
