package com.example.diagnostics

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
  entities = [ErrorLogEntity::class],
  version = 1,
  exportSchema = false,
)
abstract class ErrorDatabase : RoomDatabase() {
  abstract fun errorLogDao(): ErrorLogDao

  companion object {
    @Volatile
    private var instance: ErrorDatabase? = null

    fun getInstance(context: Context): ErrorDatabase {
      return instance ?: synchronized(this) {
        instance ?: Room.databaseBuilder(
          context.applicationContext,
          ErrorDatabase::class.java,
          "balancewave_diagnostics.db",
        ).build().also { instance = it }
      }
    }
  }
}
