package com.example.diagnostics

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "error_logs")
data class ErrorLogEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0L,
  val timestampMs: Long,
  val appVersion: String,
  val deviceModel: String,
  val osVersion: String,
  val errorMessage: String,
  val stackTrace: String,
  val contextInfo: String,
  val cause: String,
  val severity: String,
  val status: String,
  val reproSteps: String,
)

fun ErrorLogEntity.toDomain(): ErrorLogItem = ErrorLogItem(
  id = id,
  timestampMs = timestampMs,
  appVersion = appVersion,
  deviceModel = deviceModel,
  osVersion = osVersion,
  errorMessage = errorMessage,
  stackTrace = stackTrace,
  contextInfo = contextInfo,
  cause = runCatching { ErrorCause.valueOf(cause) }.getOrDefault(ErrorCause.UNKNOWN),
  severity = runCatching { ErrorSeverity.valueOf(severity) }.getOrDefault(ErrorSeverity.ERROR),
  status = runCatching { ErrorStatus.valueOf(status) }.getOrDefault(ErrorStatus.OPEN),
  reproSteps = reproSteps,
)

fun ErrorLogItem.toEntity(): ErrorLogEntity = ErrorLogEntity(
  id = id,
  timestampMs = timestampMs,
  appVersion = appVersion,
  deviceModel = deviceModel,
  osVersion = osVersion,
  errorMessage = errorMessage,
  stackTrace = stackTrace,
  contextInfo = contextInfo,
  cause = cause.name,
  severity = severity.name,
  status = status.name,
  reproSteps = reproSteps,
)
