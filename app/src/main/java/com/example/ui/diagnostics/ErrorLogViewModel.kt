package com.example.ui.diagnostics

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.diagnostics.ErrorCause
import com.example.diagnostics.ErrorLogItem
import com.example.diagnostics.ErrorLogStore
import com.example.diagnostics.ErrorSeverity
import com.example.diagnostics.ErrorStatus
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@Immutable
data class ErrorLogUiState(
  val allCount: Int = 0,
  val openCount: Int = 0,
  val criticalCount: Int = 0,
  val filteredLogs: List<ErrorLogItem> = emptyList(),
  val searchQuery: String = "",
  val selectedSeverity: ErrorSeverity? = null,
  val selectedCause: ErrorCause? = null,
  val selectedStatus: ErrorStatus? = null,
  val expandedEntryId: Long? = null,
  val showClearConfirmDialog: Boolean = false,
  val showCopiedToast: Boolean = false,
)

private data class FilterCriteria(
  val query: String = "",
  val severity: ErrorSeverity? = null,
  val cause: ErrorCause? = null,
  val status: ErrorStatus? = null,
  val expandedId: Long? = null,
  val showClearDialog: Boolean = false,
  val showCopiedToast: Boolean = false,
)

class ErrorLogViewModel(
  private val errorLogStore: ErrorLogStore,
  private val toastDurationMs: Long = 1_600L,
) : ViewModel() {

  private val filters = MutableStateFlow(FilterCriteria())
  private var toastJob: Job? = null

  val uiState: StateFlow<ErrorLogUiState> =
    combine(errorLogStore.logsFlow, filters) { logs, criteria ->
      val normalizedQuery = criteria.query.trim().lowercase()
      val filtered = logs.filter { item ->
        val matchesSeverity = criteria.severity == null || item.severity == criteria.severity
        val matchesCause = criteria.cause == null || item.cause == criteria.cause
        val matchesStatus = criteria.status == null || item.status == criteria.status
        val matchesQuery = normalizedQuery.isEmpty() ||
          item.errorMessage.lowercase().contains(normalizedQuery) ||
          item.contextInfo.lowercase().contains(normalizedQuery) ||
          item.stackTrace.lowercase().contains(normalizedQuery) ||
          item.reproSteps.lowercase().contains(normalizedQuery) ||
          item.cause.name.lowercase().contains(normalizedQuery)

        matchesSeverity && matchesCause && matchesStatus && matchesQuery
      }

      ErrorLogUiState(
        allCount = logs.size,
        openCount = logs.count { it.status != ErrorStatus.RESOLVED },
        criticalCount = logs.count {
          it.severity == ErrorSeverity.FATAL || it.severity == ErrorSeverity.ERROR
        },
        filteredLogs = filtered,
        searchQuery = criteria.query,
        selectedSeverity = criteria.severity,
        selectedCause = criteria.cause,
        selectedStatus = criteria.status,
        expandedEntryId = criteria.expandedId,
        showClearConfirmDialog = criteria.showClearDialog,
        showCopiedToast = criteria.showCopiedToast,
      )
    }.stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5_000L),
      initialValue = ErrorLogUiState(),
    )

  fun onSearchQueryChanged(query: String) {
    filters.value = filters.value.copy(query = query)
  }

  fun onSeveritySelected(severity: ErrorSeverity?) {
    val next = if (filters.value.severity == severity) null else severity
    filters.value = filters.value.copy(severity = next)
  }

  fun onCauseSelected(cause: ErrorCause?) {
    val next = if (filters.value.cause == cause) null else cause
    filters.value = filters.value.copy(cause = next)
  }

  fun onStatusSelected(status: ErrorStatus?) {
    val next = if (filters.value.status == status) null else status
    filters.value = filters.value.copy(status = next)
  }

  fun onResetFilters() {
    filters.value = filters.value.copy(
      query = "",
      severity = null,
      cause = null,
      status = null,
    )
  }

  fun onToggleExpanded(entryId: Long) {
    val nextId = if (filters.value.expandedId == entryId) null else entryId
    filters.value = filters.value.copy(expandedId = nextId)
  }

  fun onUpdateStatus(entryId: Long, status: ErrorStatus) {
    viewModelScope.launch {
      runCatching {
        errorLogStore.updateStatus(entryId, status)
      }.onFailure { throwable ->
        errorLogStore.logNonFatal(
          severity = ErrorSeverity.WARNING,
          message = "Failed to update diagnostic entry status",
          throwable = throwable,
          contextInfo = "ErrorLogViewModel.onUpdateStatus",
          explicitCause = ErrorCause.DEVICE,
        )
      }
    }
  }

  fun onRequestClearAll() {
    filters.value = filters.value.copy(showClearDialog = true)
  }

  fun onDismissClearAll() {
    filters.value = filters.value.copy(showClearDialog = false)
  }

  fun onConfirmClearAll() {
    filters.value = filters.value.copy(showClearDialog = false, expandedId = null)
    viewModelScope.launch {
      runCatching {
        errorLogStore.clearAll()
      }.onFailure { throwable ->
        errorLogStore.logNonFatal(
          severity = ErrorSeverity.WARNING,
          message = "Failed to clear diagnostic logs",
          throwable = throwable,
          contextInfo = "ErrorLogViewModel.onConfirmClearAll",
          explicitCause = ErrorCause.DEVICE,
        )
      }
    }
  }

  fun onCopyCompleted() {
    toastJob?.cancel()
    filters.value = filters.value.copy(showCopiedToast = true)
    toastJob = viewModelScope.launch {
      delay(toastDurationMs)
      filters.value = filters.value.copy(showCopiedToast = false)
    }
  }

  fun onExportError(throwable: Throwable) {
    errorLogStore.logNonFatal(
      severity = ErrorSeverity.WARNING,
      message = "Failed to export sanitized diagnostic report",
      throwable = throwable,
      contextInfo = "ErrorLogViewModel.onExportError",
      explicitCause = ErrorCause.DEVICE,
    )
  }

  class Factory(
    private val errorLogStore: ErrorLogStore,
  ) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
      return ErrorLogViewModel(errorLogStore = errorLogStore) as T
    }
  }
}
