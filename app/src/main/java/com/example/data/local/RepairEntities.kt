package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "operation_logs")
data class OperationLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val timestampMillis: Long = System.currentTimeMillis(),
    val category: String,
    val title: String,
    val details: String,
    val status: String
)

@Entity(tableName = "firmware_history")
data class FirmwareHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val timestampMillis: Long = System.currentTimeMillis(),
    val fileName: String,
    val fileSizeBytes: Long,
    val sha256Hash: String,
    val expectedSha256: String?,
    val isMatch: Boolean?
)

@Entity(tableName = "diagnostic_sessions")
data class DiagnosticSessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val timestampMillis: Long = System.currentTimeMillis(),
    val profileName: String,
    val passedCount: Int,
    val totalCount: Int,
    val summary: String
)
