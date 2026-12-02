package com.example.diagnostics

enum class ErrorSeverity {
  INFO,
  WARNING,
  ERROR,
  FATAL,
}

enum class ErrorCause {
  APP,
  DEVICE,
  NETWORK,
  THIRD_PARTY,
  UNKNOWN,
}

enum class ErrorStatus {
  OPEN,
  INVESTIGATING,
  RESOLVED,
}

data class ErrorLogItem(
  val id: Long = 0L,
  val timestampMs: Long,
  val appVersion: String,
  val deviceModel: String,
  val osVersion: String,
  val errorMessage: String,
  val stackTrace: String,
  val contextInfo: String,
  val cause: ErrorCause,
  val severity: ErrorSeverity,
  val status: ErrorStatus,
  val reproSteps: String,
)
