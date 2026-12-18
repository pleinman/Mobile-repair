package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface RepairDao {

    @Query("SELECT * FROM operation_logs ORDER BY timestampMillis DESC")
    fun observeAllLogs(): Flow<List<OperationLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLog(log: OperationLogEntity)

    @Query("DELETE FROM operation_logs")
    suspend fun clearAllLogs()

    @Query("SELECT * FROM firmware_history ORDER BY timestampMillis DESC")
    fun observeFirmwareHistory(): Flow<List<FirmwareHistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFirmwareHistory(entry: FirmwareHistoryEntity)

    @Query("DELETE FROM firmware_history")
    suspend fun clearFirmwareHistory()

    @Query("SELECT * FROM diagnostic_sessions ORDER BY timestampMillis DESC")
    fun observeDiagnosticSessions(): Flow<List<DiagnosticSessionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDiagnosticSession(session: DiagnosticSessionEntity)

    @Query("DELETE FROM diagnostic_sessions")
    suspend fun clearDiagnosticSessions()
}
