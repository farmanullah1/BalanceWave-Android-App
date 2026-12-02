package com.example.diagnostics

import android.content.Context
import android.net.Uri
import androidx.core.content.FileProvider
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import org.json.JSONArray
import org.json.JSONObject

enum class ExportFormat(val extension: String, val mimeType: String) {
  JSON("json", "application/json"),
  TEXT("txt", "text/plain"),
}

object LogExporter {
  private const val EXPORTS_DIR_NAME = "exports"

  fun formatAsText(entries: List<ErrorLogItem>): String {
    val formatter = utcFormatter()
    val raw = buildString {
      appendLine("BalanceWave Diagnostic Error Report")
      appendLine("Generated (UTC): ${formatter.format(Date())}")
      appendLine("Entries: ${entries.size}")
      appendLine("Privacy: All sensitive numbers, emails, and tokens are redacted.")
      appendLine("==================================================")
      entries.forEachIndexed { index, item ->
        appendLine()
        appendLine("[#${index + 1}] ${item.severity.name} | ${item.cause.name} | ${item.status.name}")
        appendLine("Timestamp (UTC): ${formatter.format(Date(item.timestampMs))}")
        appendLine("App Version: ${item.appVersion}")
        appendLine("Device: ${item.deviceModel}")
        appendLine("OS Version: ${item.osVersion}")
        appendLine("Message: ${item.errorMessage}")
        if (item.contextInfo.isNotBlank()) {
          appendLine("Context: ${item.contextInfo}")
        }
        if (item.reproSteps.isNotBlank()) {
          appendLine("Steps to Reproduce:")
          appendLine(item.reproSteps)
        }
        if (item.stackTrace.isNotBlank()) {
          appendLine("Stack Trace:")
          appendLine(item.stackTrace.trimEnd())
        }
        appendLine("--------------------------------------------------")
      }
    }
    return LogSanitizer.scrub(raw)
  }

  fun formatAsJson(entries: List<ErrorLogItem>): String {
    val formatter = utcFormatter()
    val root = JSONObject().apply {
      put("app", "BalanceWave")
      put("generatedAtUtc", formatter.format(Date()))
      put("entryCount", entries.size)
      put("sanitized", true)
      val array = JSONArray()
      for (item in entries) {
        array.put(
          JSONObject().apply {
            put("id", item.id)
            put("timestampUtc", formatter.format(Date(item.timestampMs)))
            put("timestampMs", item.timestampMs)
            put("appVersion", LogSanitizer.scrub(item.appVersion))
            put("deviceModel", LogSanitizer.scrub(item.deviceModel))
            put("osVersion", LogSanitizer.scrub(item.osVersion))
            put("severity", item.severity.name)
            put("cause", item.cause.name)
            put("status", item.status.name)
            put("errorMessage", LogSanitizer.scrub(item.errorMessage))
            put("contextInfo", LogSanitizer.scrub(item.contextInfo))
            put("reproSteps", LogSanitizer.scrub(item.reproSteps))
            put("stackTrace", LogSanitizer.scrub(item.stackTrace))
          },
        )
      }
      put("entries", array)
    }
    return LogSanitizer.scrub(root.toString(2))
  }

  fun exportToShareUri(
    context: Context,
    entries: List<ErrorLogItem>,
    format: ExportFormat,
  ): Uri {
    val exportsDir = File(context.cacheDir, EXPORTS_DIR_NAME).apply { mkdirs() }
    cleanPreviousExports(exportsDir)

    val safeStamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).apply {
      timeZone = TimeZone.getTimeZone("UTC")
    }.format(Date())
    val fileName = "balancewave_logs_$safeStamp.${format.extension}"
    val targetFile = File(exportsDir, fileName)

    val canonicalRoot = exportsDir.canonicalPath + File.separator
    require(targetFile.canonicalPath.startsWith(canonicalRoot)) {
      "Export path escaped cache exports directory"
    }

    val payload = when (format) {
      ExportFormat.JSON -> formatAsJson(entries)
      ExportFormat.TEXT -> formatAsText(entries)
    }
    targetFile.writeText(payload, Charsets.UTF_8)

    return FileProvider.getUriForFile(
      context,
      "${context.packageName}.fileprovider",
      targetFile,
    )
  }

  fun formatTimestampReadable(timestampMs: Long): String {
    return SimpleDateFormat("MMM dd, yyyy • HH:mm:ss", Locale.getDefault()).format(Date(timestampMs))
  }

  private fun cleanPreviousExports(exportsDir: File) {
    exportsDir.listFiles()?.forEach { file ->
      if (file.isFile) {
        runCatching { file.delete() }
      }
    }
  }

  private fun utcFormatter(): SimpleDateFormat {
    return SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply {
      timeZone = TimeZone.getTimeZone("UTC")
    }
  }
}
