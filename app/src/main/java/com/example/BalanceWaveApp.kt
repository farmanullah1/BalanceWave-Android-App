package com.example

import android.app.Application
import com.example.data.CarrierRepository
import com.example.data.UserPreferencesRepository
import com.example.diagnostics.BreadcrumbTracker
import com.example.diagnostics.CrashHandler
import com.example.diagnostics.ErrorDatabase
import com.example.diagnostics.ErrorLogRepository

class BalanceWaveApp : Application() {
  lateinit var preferencesRepository: UserPreferencesRepository
    private set

  lateinit var carrierRepository: CarrierRepository
    private set

  lateinit var errorLogRepository: ErrorLogRepository
    private set

  override fun onCreate() {
    super.onCreate()
    val database = ErrorDatabase.getInstance(applicationContext)
    val breadcrumbs = BreadcrumbTracker()
    val metadata = ErrorLogRepository.readDeviceMetadata(applicationContext)
    errorLogRepository = ErrorLogRepository(
      dao = database.errorLogDao(),
      breadcrumbs = breadcrumbs,
      metadata = metadata,
    )
    errorLogRepository.recordBreadcrumb("Launched BalanceWave")
    CrashHandler.install(errorLogRepository)

    preferencesRepository = UserPreferencesRepository(applicationContext, errorLogRepository)
    carrierRepository = CarrierRepository(applicationContext, errorLogRepository)
  }
}
