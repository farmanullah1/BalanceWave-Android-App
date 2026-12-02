package com.example.diagnostics

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import java.io.PrintWriter
import java.io.StringWriter
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeoutOrNull

interface ErrorLogStore {
  val logsFlow: Flow<List<ErrorLogItem>>
  val openCountFlow: Flow<Int>

  fun recordBreadcrumb(step: String)

  fun logNonFatal(
    severity: ErrorSeverity,
    message: String,
    throwable: Throwable? = null,
    contextInfo: String = "",
    explicitCause: ErrorCause? = null,
  )

  fun logFatalBlocking(
    threadName: String,
    throwable: Throwable,
  )

  suspend fun updateStatus(id: Long, status: ErrorStatus)
  suspend fun clearAll()
}

data class DeviceDiagnosticsMetadata(
  val appVersion: String,
  val deviceModel: String,
  val osVersion: String,
)

class ErrorLogRepository(
  private val dao: ErrorLogDao,
  private val breadcrumbs: BreadcrumbTracker,
  private val metadata: DeviceDiagnosticsMetadata,
  private val ioScope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO),
) : ErrorLogStore {

  override val logsFlow: Flow<List<ErrorLogItem>> =
    dao.observeAll().map { entities -> entities.map { it.toDomain() } }

  override val openCountFlow: Flow<Int> = dao.observeOpenCount()

  override fun recordBreadcrumb(step: String) {
    breadcrumbs.record(step)
  }

  override fun logNonFatal(
    severity: ErrorSeverity,
    message: String,
    throwable: Throwable?,
    contextInfo: String,
    explicitCause: ErrorCause?,
  ) {
    val item = buildEntry(
      severity = severity,
      message = message,
      throwable = throwable,
      contextInfo = contextInfo,
      explicitCause = explicitCause,
    )
    ioScope.launch {
      runCatching { dao.insertAndTrim(item.toEntity()) }
    }
  }

  override fun logFatalBlocking(
    threadName: String,
    throwable: Throwable,
  ) {
    val item = buildEntry(
      severity = ErrorSeverity.FATAL,
      message = throwable.message?.takeIf { it.isNotBlank() }
        ?: throwable::class.java.simpleName,
      throwable = throwable,
      contextInfo = "Uncaught exception on thread '$threadName'",
      explicitCause = null,
    )
    runBlocking(Dispatchers.IO) {
      withTimeoutOrNull(1_500L) {
        runCatching { dao.insertAndTrim(item.toEntity()) }
      }
    }
  }

  override suspend fun updateStatus(id: Long, status: ErrorStatus) {
    dao.updateStatus(id, status.name)
  }

  override suspend fun clearAll() {
    dao.clearAll()
  }

  internal fun buildEntry(
    severity: ErrorSeverity,
    message: String,
    throwable: Throwable?,
    contextInfo: String,
    explicitCause: ErrorCause?,
  ): ErrorLogItem {
    val rawTrace = throwable?.let { formatStackTrace(it) } ?: ""
    val scrubbedMessage = LogSanitizer.scrub(message).ifBlank { "Unexpected error" }
    val scrubbedTrace = LogSanitizer.scrub(rawTrace)
    val scrubbedContext = LogSanitizer.scrub(contextInfo)
    val cause = explicitCause ?: CauseClassifier.classify(
      throwable = throwable,
      message = scrubbedMessage,
      stackTrace = scrubbedTrace,
    )
    val reproSteps = LogSanitizer.scrub(breadcrumbs.snapshotFormatted())

    return ErrorLogItem(
      timestampMs = System.currentTimeMillis(),
      appVersion = metadata.appVersion,
      deviceModel = metadata.deviceModel,
      osVersion = metadata.osVersion,
      errorMessage = scrubbedMessage,
      stackTrace = scrubbedTrace,
      contextInfo = scrubbedContext,
      cause = cause,
      severity = severity,
      status = ErrorStatus.OPEN,
      reproSteps = reproSteps,
    )
  }

  companion object {
    fun readDeviceMetadata(context: Context): DeviceDiagnosticsMetadata {
      val packageInfo = runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
          context.packageManager.getPackageInfo(
            context.packageName,
            PackageManager.PackageInfoFlags.of(0),
          )
        } else {
          @Suppress("DEPRECATION")
          context.packageManager.getPackageInfo(context.packageName, 0)
        }
      }.getOrNull()

      val versionName = packageInfo?.versionName ?: "1.0"
      val versionCode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        packageInfo?.longVersionCode ?: 1L
      } else {
        @Suppress("DEPRECATION")
        (packageInfo?.versionCode ?: 1).toLong()
      }

      val manufacturer = Build.MANUFACTURER.orEmpty().trim()
      val model = Build.MODEL.orEmpty().trim()
      val deviceLabel = when {
        manufacturer.isEmpty() && model.isEmpty() -> "Android Device"
        model.startsWith(manufacturer, ignoreCase = true) -> model
        else -> "$manufacturer $model".trim()
      }

      return DeviceDiagnosticsMetadata(
        appVersion = "$versionName ($versionCode)",
        deviceModel = deviceLabel,
        osVersion = "Android ${Build.VERSION.RELEASE ?: "Unknown"} (API ${Build.VERSION.SDK_INT})",
      )
    }

    private fun formatStackTrace(throwable: Throwable): String {
      val writer = StringWriter()
      PrintWriter(writer).use { pw -> throwable.printStackTrace(pw) }
      return writer.toString().take(8_000)
    }
  }
}
