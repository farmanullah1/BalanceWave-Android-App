package com.example.diagnostics

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface ErrorLogDao {
  @Query("SELECT * FROM error_logs ORDER BY timestampMs DESC, id DESC")
  fun observeAll(): Flow<List<ErrorLogEntity>>

  @Query("SELECT COUNT(*) FROM error_logs WHERE status != :resolvedStatus")
  fun observeOpenCount(resolvedStatus: String = ErrorStatus.RESOLVED.name): Flow<Int>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insert(entry: ErrorLogEntity): Long

  @Query(
    """
    DELETE FROM error_logs
    WHERE id NOT IN (
      SELECT id FROM error_logs ORDER BY timestampMs DESC, id DESC LIMIT :maxEntries
    )
    """,
  )
  suspend fun trimToLimit(maxEntries: Int = MAX_LOG_ENTRIES)

  @Transaction
  suspend fun insertAndTrim(entry: ErrorLogEntity, maxEntries: Int = MAX_LOG_ENTRIES) {
    insert(entry)
    trimToLimit(maxEntries)
  }

  @Query("UPDATE error_logs SET status = :status WHERE id = :id")
  suspend fun updateStatus(id: Long, status: String)

  @Query("DELETE FROM error_logs")
  suspend fun clearAll()

  companion object {
    const val MAX_LOG_ENTRIES = 100
  }
}
