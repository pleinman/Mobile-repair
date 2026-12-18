package com.example.data.repository

import com.example.core.model.OperationCategory
import com.example.core.model.OperationStatus
import com.example.data.local.DiagnosticSessionEntity
import com.example.data.local.FirmwareHistoryEntity
import com.example.data.local.OperationLogEntity
import com.example.data.local.RepairDao
import kotlinx.coroutines.flow.Flow

class RepairRepository(private val dao: RepairDao) {

    val operationLogs: Flow<List<OperationLogEntity>> = dao.observeAllLogs()
    val firmwareHistory: Flow<List<FirmwareHistoryEntity>> = dao.observeFirmwareHistory()
    val diagnosticSessions: Flow<List<DiagnosticSessionEntity>> = dao.observeDiagnosticSessions()

    suspend fun logOperation(
        category: OperationCategory,
        title: String,
        details: String,
        status: OperationStatus
    ) {
        dao.insertLog(
            OperationLogEntity(
                timestampMillis = System.currentTimeMillis(),
                category = category.name,
                title = title,
                details = details,
                status = status.name
            )
        )
    }

    suspend fun saveFirmwareVerification(
        fileName: String,
        fileSizeBytes: Long,
        sha256Hash: String,
        expectedSha256: String?,
        isMatch: Boolean?
    ) {
        dao.insertFirmwareHistory(
            FirmwareHistoryEntity(
                timestampMillis = System.currentTimeMillis(),
                fileName = fileName,
                fileSizeBytes = fileSizeBytes,
                sha256Hash = sha256Hash,
                expectedSha256 = expectedSha256,
                isMatch = isMatch
            )
        )
    }

    suspend fun saveDiagnosticSession(
        profileName: String,
        passedCount: Int,
        totalCount: Int,
        summary: String
    ) {
        dao.insertDiagnosticSession(
            DiagnosticSessionEntity(
                timestampMillis = System.currentTimeMillis(),
                profileName = profileName,
                passedCount = passedCount,
                totalCount = totalCount,
                summary = summary
            )
        )
    }

    suspend fun clearAllHistory() {
        dao.clearAllLogs()
        dao.clearFirmwareHistory()
        dao.clearDiagnosticSessions()
    }
}
