package com.example.diagnostics

import java.io.IOException
import java.net.ConnectException
import java.net.NoRouteToHostException
import java.net.SocketException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import javax.net.ssl.SSLException

object CauseClassifier {
  fun classify(
    throwable: Throwable?,
    message: String = "",
    stackTrace: String = "",
  ): ErrorCause {
    if (throwable != null && isNetworkException(throwable)) {
      return ErrorCause.NETWORK
    }
    if (throwable != null && isDeviceException(throwable)) {
      return ErrorCause.DEVICE
    }

    val combined = "$message\n$stackTrace"
    val lower = combined.lowercase()

    if (lower.contains("unknownhostexception") ||
      lower.contains("sockettimeoutexception") ||
      lower.contains("connectexception") ||
      lower.contains("network") && lower.contains("unreachable")
    ) {
      return ErrorCause.NETWORK
    }

    if (lower.contains("outofmemoryerror") ||
      lower.contains("sqlitefullexception") ||
      lower.contains("no space left") ||
      lower.contains("enospc") ||
      lower.contains("deadobjectexception") ||
      lower.contains("securityexception")
    ) {
      return ErrorCause.DEVICE
    }

    val frames = stackTrace.lineSequence()
      .map { it.trim() }
      .filter { it.startsWith("at ") }
      .toList()

    val firstFrame = frames.firstOrNull()?.removePrefix("at ") ?: ""
    val hasAppFrame = frames.any { it.contains("com.example.") || it.contains("pk.balancewave.") }

    return when {
      firstFrame.startsWith("com.example.") || firstFrame.startsWith("pk.balancewave.") -> ErrorCause.APP
      firstFrame.startsWith("androidx.") ||
        firstFrame.startsWith("com.google.") ||
        firstFrame.startsWith("kotlinx.") ||
        firstFrame.startsWith("org.json.") -> ErrorCause.THIRD_PARTY
      hasAppFrame -> ErrorCause.APP
      throwable is IllegalArgumentException ||
        throwable is IllegalStateException ||
        throwable is ArithmeticException ||
        throwable is IndexOutOfBoundsException ||
        throwable is NullPointerException -> ErrorCause.APP
      frames.isNotEmpty() && firstFrame.startsWith("android.") -> ErrorCause.DEVICE
      else -> ErrorCause.UNKNOWN
    }
  }

  private fun isNetworkException(throwable: Throwable): Boolean {
    var current: Throwable? = throwable
    while (current != null) {
      if (current is UnknownHostException ||
        current is SocketException ||
        current is SocketTimeoutException ||
        current is ConnectException ||
        current is NoRouteToHostException ||
        current is SSLException
      ) {
        return true
      }
      current = current.cause
    }
    return false
  }

  private fun isDeviceException(throwable: Throwable): Boolean {
    var current: Throwable? = throwable
    while (current != null) {
      if (current is OutOfMemoryError ||
        current is SecurityException ||
        (current is IOException && current.message?.contains("space", ignoreCase = true) == true)
      ) {
        return true
      }
      current = current.cause
    }
    return false
  }
}
