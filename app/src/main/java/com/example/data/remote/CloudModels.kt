package com.example.data.remote

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class CloudOperationLog(
    @DocumentId val id: String = "",
    val userId: String = "",
    val category: String = "",
    val title: String = "",
    val details: String = "",
    val status: String = "SUCCESS",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CloudFirmwareRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val fileName: String = "",
    val fileSizeBytes: Long = 0L,
    val sha256Hash: String = "",
    val expectedSha256: String? = null,
    val matchResult: String = "UNCHECKED",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CloudDiagnosticSession(
    @DocumentId val id: String = "",
    val userId: String = "",
    val profileName: String = "",
    val passedCount: Long = 0L,
    val totalCount: Long = 1L,
    val summary: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)
