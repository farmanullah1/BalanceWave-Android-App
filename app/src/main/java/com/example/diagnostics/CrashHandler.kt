package com.example.diagnostics

class CrashHandler(
  private val errorLogStore: ErrorLogStore,
  private val previousHandler: Thread.UncaughtExceptionHandler?,
) : Thread.UncaughtExceptionHandler {

  override fun uncaughtException(thread: Thread, throwable: Throwable) {
    runCatching {
      errorLogStore.logFatalBlocking(thread.name, throwable)
    }
    previousHandler?.uncaughtException(thread, throwable)
  }

  companion object {
    @Volatile
    private var installed = false

    fun install(errorLogStore: ErrorLogStore) {
      if (installed) return
      synchronized(this) {
        if (installed) return
        val existing = Thread.getDefaultUncaughtExceptionHandler()
        if (existing !is CrashHandler) {
          Thread.setDefaultUncaughtExceptionHandler(CrashHandler(errorLogStore, existing))
        }
        installed = true
      }
    }
  }
}
