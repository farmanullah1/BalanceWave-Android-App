package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.diagnostics.BreadcrumbTracker
import com.example.diagnostics.CauseClassifier
import com.example.diagnostics.CrashHandler
import com.example.diagnostics.DeviceDiagnosticsMetadata
import com.example.diagnostics.ErrorCause
import com.example.diagnostics.ErrorDatabase
import com.example.diagnostics.ErrorLogDao
import com.example.diagnostics.ErrorLogEntity
import com.example.diagnostics.ErrorLogItem
import com.example.diagnostics.ErrorLogRepository
import com.example.diagnostics.ErrorSeverity
import com.example.diagnostics.ErrorStatus
import com.example.diagnostics.ExportFormat
import com.example.diagnostics.LogExporter
import com.example.diagnostics.LogSanitizer
import java.io.IOException
import java.net.UnknownHostException
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class DiagnosticsTest {

  private lateinit var context: Context
  private lateinit var database: ErrorDatabase
  private lateinit var dao: ErrorLogDao

  @Before
  fun setup() {
    context = ApplicationProvider.getApplicationContext()
    database = Room.inMemoryDatabaseBuilder(context, ErrorDatabase::class.java)
      .allowMainThreadQueries()
      .build()
    dao = database.errorLogDao()
  }

  @After
  fun tearDown() {
    database.close()
  }

  @Test
  fun `logSanitizer scrubs phone numbers emails tokens and long numeric ids`() {
    val raw = "Failed for 03001234567 and +92 345-1234567 email user@example.pk " +
      "token=abc123xyz account 9876543210"
    val scrubbed = LogSanitizer.scrub(raw)

    assertFalse(scrubbed.contains("03001234567"))
    assertFalse(scrubbed.contains("345-1234567"))
    assertFalse(scrubbed.contains("user@example.pk"))
    assertFalse(scrubbed.contains("abc123xyz"))
    assertFalse(scrubbed.contains("9876543210"))
    assertTrue(scrubbed.contains("[REDACTED_PHONE]"))
    assertTrue(scrubbed.contains("[REDACTED_EMAIL]"))
    assertTrue(scrubbed.contains("token=[REDACTED]"))
    assertTrue(scrubbed.contains("[REDACTED_NUM]"))
  }

  @Test
  fun `causeClassifier categorizes app device network thirdParty and unknown`() {
    assertEquals(
      ErrorCause.NETWORK,
      CauseClassifier.classify(UnknownHostException("offline")),
    )
    assertEquals(
      ErrorCause.DEVICE,
      CauseClassifier.classify(IOException("No space left on device")),
    )
    assertEquals(
      ErrorCause.APP,
      CauseClassifier.classify(
        throwable = null,
        message = "Calc crash",
        stackTrace = "at com.example.domain.TaxCalculator.calculate(TaxCalculator.kt:42)",
      ),
    )
    assertEquals(
      ErrorCause.THIRD_PARTY,
      CauseClassifier.classify(
        throwable = null,
        message = "JSON parse issue",
        stackTrace = "at org.json.JSONObject.get(JSONObject.java:120)",
      ),
    )
    assertEquals(
      ErrorCause.UNKNOWN,
      CauseClassifier.classify(throwable = null, message = "Opaque issue", stackTrace = ""),
    )
  }

  @Test
  fun `breadcrumbTracker keeps latest steps deduplicated and scrubbed`() {
    val tracker = BreadcrumbTracker(maxSteps = 3)
    tracker.record("Launched app")
    tracker.record("Launched app") // adjacent duplicate ignored
    tracker.record("Typed 03001234567")
    tracker.record("Switched mode")
    tracker.record("Opened settings")

    val snapshot = tracker.snapshotList()
    assertEquals(3, snapshot.size)
    assertFalse(snapshot.any { it.contains("03001234567") })
    assertEquals("Opened settings", snapshot.last())
  }

  @Test
  fun `dao insertAndTrim enforces 100 entry cap updates status and clears`() = runBlocking {
    repeat(105) { index ->
      dao.insertAndTrim(
        ErrorLogEntity(
          timestampMs = 1_000L + index,
          appVersion = "1.0 (1)",
          deviceModel = "TestDevice",
          osVersion = "Android 16 (API 36)",
          errorMessage = "Error #$index",
          stackTrace = "",
          contextInfo = "Test",
          cause = ErrorCause.APP.name,
          severity = ErrorSeverity.ERROR.name,
          status = ErrorStatus.OPEN.name,
          reproSteps = "",
        ),
      )
    }

    val all = dao.observeAll().first()
    assertEquals(ErrorLogDao.MAX_LOG_ENTRIES, all.size)
    assertEquals("Error #104", all.first().errorMessage)
    assertEquals(100, dao.observeOpenCount().first())

    val firstId = all.first().id
    dao.updateStatus(firstId, ErrorStatus.RESOLVED.name)
    assertEquals(99, dao.observeOpenCount().first())

    dao.clearAll()
    assertEquals(0, dao.observeAll().first().size)
  }

  @Test
  fun `repository buildEntry populates full metadata and repro steps cleanly`() {
    val breadcrumbs = BreadcrumbTracker()
    breadcrumbs.record("Switched mode to REVERSE")
    val repo = ErrorLogRepository(
      dao = dao,
      breadcrumbs = breadcrumbs,
      metadata = DeviceDiagnosticsMetadata("1.0 (1)", "Pixel Test", "Android 16 (API 36)"),
    )

    val entry = repo.buildEntry(
      severity = ErrorSeverity.ERROR,
      message = "Bad input for 03001234567",
      throwable = IllegalArgumentException("Invalid arg"),
      contextInfo = "CalculatorViewModel",
      explicitCause = null,
    )

    assertEquals("1.0 (1)", entry.appVersion)
    assertEquals("Pixel Test", entry.deviceModel)
    assertEquals("Android 16 (API 36)", entry.osVersion)
    assertEquals(ErrorCause.APP, entry.cause)
    assertEquals(ErrorStatus.OPEN, entry.status)
    assertTrue(entry.errorMessage.contains("[REDACTED_PHONE]"))
    assertTrue(entry.reproSteps.contains("Switched mode to REVERSE"))
    assertTrue(entry.stackTrace.contains("IllegalArgumentException"))
  }

  @Test
  fun `logExporter formats sanitized json and text and creates fileProvider uri`() {
    val item = ErrorLogItem(
      id = 7L,
      timestampMs = 1_764_640_000_000L,
      appVersion = "1.0 (1)",
      deviceModel = "Pixel Test",
      osVersion = "Android 16 (API 36)",
      errorMessage = "Failure on 03001234567",
      stackTrace = "at com.example.Test(Test.kt:1)",
      contextInfo = "Context user@test.pk",
      cause = ErrorCause.APP,
      severity = ErrorSeverity.FATAL,
      status = ErrorStatus.INVESTIGATING,
      reproSteps = "1. Opened screen",
    )

    val textReport = LogExporter.formatAsText(listOf(item))
    assertFalse(textReport.contains("03001234567"))
    assertFalse(textReport.contains("user@test.pk"))
    assertTrue(textReport.contains("FATAL | APP | INVESTIGATING"))

    val jsonReport = LogExporter.formatAsJson(listOf(item))
    val parsed = JSONObject(jsonReport)
    assertEquals(1, parsed.getInt("entryCount"))
    assertTrue(parsed.getBoolean("sanitized"))
    assertFalse(jsonReport.contains("03001234567"))

    val shareUri = LogExporter.exportToShareUri(context, listOf(item), ExportFormat.JSON)
    assertEquals("${context.packageName}.fileprovider", shareUri.authority)
    assertTrue(shareUri.toString().contains("balancewave_logs_"))
    assertTrue(shareUri.toString().endsWith(".json"))

    val textUri = LogExporter.exportToShareUri(context, listOf(item), ExportFormat.TEXT)
    assertEquals("${context.packageName}.fileprovider", textUri.authority)
    assertTrue(textUri.toString().endsWith(".txt"))
  }

  @Test
  fun `crashHandler logs fatal exception synchronously and delegates to previous handler`() = runBlocking {
    val breadcrumbs = BreadcrumbTracker()
    breadcrumbs.record("Entered amount 500")
    val repo = ErrorLogRepository(
      dao = dao,
      breadcrumbs = breadcrumbs,
      metadata = DeviceDiagnosticsMetadata("1.0 (1)", "Pixel Test", "Android 16 (API 36)"),
    )
    var delegated = false
    val handler = CrashHandler(
      errorLogStore = repo,
      previousHandler = Thread.UncaughtExceptionHandler { _, _ -> delegated = true },
    )

    handler.uncaughtException(Thread.currentThread(), IllegalStateException("Boom 03001234567"))

    assertTrue(delegated)
    val stored = dao.observeAll().first()
    assertEquals(1, stored.size)
    assertEquals(ErrorSeverity.FATAL.name, stored.first().severity)
    assertEquals(ErrorStatus.OPEN.name, stored.first().status)
    assertFalse(stored.first().errorMessage.contains("03001234567"))
    assertTrue(stored.first().errorMessage.contains("[REDACTED_PHONE]"))
    assertTrue(stored.first().reproSteps.contains("Entered amount 500"))
  }
}
