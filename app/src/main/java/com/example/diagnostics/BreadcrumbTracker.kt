package com.example.diagnostics

class BreadcrumbTracker(
  private val maxSteps: Int = 10,
) {
  private val lock = Any()
  private val steps = ArrayDeque<String>(maxSteps + 1)

  fun record(step: String) {
    val sanitized = LogSanitizer.scrub(step).trim()
    if (sanitized.isEmpty()) return
    synchronized(lock) {
      if (steps.lastOrNull() == sanitized) return
      if (steps.size >= maxSteps) {
        steps.removeFirst()
      }
      steps.addLast(sanitized)
    }
  }

  fun snapshotList(): List<String> = synchronized(lock) { steps.toList() }

  fun snapshotFormatted(): String {
    val list = snapshotList()
    if (list.isEmpty()) return ""
    return list.mapIndexed { index, step -> "${index + 1}. $step" }.joinToString("\n")
  }

  fun clear() {
    synchronized(lock) { steps.clear() }
  }
}
