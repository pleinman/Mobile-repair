package com.example.data.remote

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class CloudSyncRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("L'utilisateur doit être connecté avec Google pour accéder à Firestore.")
    }

    fun observeOperationLogs(userId: String): Flow<List<CloudOperationLog>> = flow {
        require(userId.isNotBlank()) { "UID utilisateur requis." }
        val path = "users/$userId/operation_logs"
        emitAll(
            db.collection("users").document(userId).collection("operation_logs")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        CloudOperationLog::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeFirmwareRecords(userId: String): Flow<List<CloudFirmwareRecord>> = flow {
        require(userId.isNotBlank()) { "UID utilisateur requis." }
        val path = "users/$userId/firmware_verifications"
        emitAll(
            db.collection("users").document(userId).collection("firmware_verifications")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        CloudFirmwareRecord::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeDiagnosticSessions(userId: String): Flow<List<CloudDiagnosticSession>> = flow {
        require(userId.isNotBlank()) { "UID utilisateur requis." }
        val path = "users/$userId/diagnostic_sessions"
        emitAll(
            db.collection("users").document(userId).collection("diagnostic_sessions")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        CloudDiagnosticSession::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun saveOperationLog(
        userId: String,
        category: String,
        title: String,
        details: String,
        status: String
    ): Result<Unit> {
        var docPath = "users/$userId/operation_logs"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "L'utilisateur connecté ne correspond pas." }
            val safeCategory = category.ifBlank { "DEVICE_SCAN" }.take(40)
            val safeTitle = title.ifBlank { "Opération" }.take(160)
            val safeDetails = details.take(600)
            val safeStatus = if (status in listOf("SUCCESS", "WARNING", "ERROR", "BLOCKED")) status else "SUCCESS"

            val docRef = db.collection("users").document(uid).collection("operation_logs").document()
            docPath = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "category" to safeCategory,
                "title" to safeTitle,
                "details" to safeDetails,
                "status" to safeStatus,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun saveFirmwareRecord(
        userId: String,
        fileName: String,
        fileSizeBytes: Long,
        sha256Hash: String,
        expectedSha256: String?,
        isMatch: Boolean?
    ): Result<Unit> {
        var docPath = "users/$userId/firmware_verifications"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "L'utilisateur connecté ne correspond pas." }
            require(sha256Hash.length == 64) { "Empreinte SHA-256 invalide." }
            val matchResult = when (isMatch) {
                true -> "MATCH"
                false -> "MISMATCH"
                null -> "UNCHECKED"
            }

            val docRef = db.collection("users").document(uid).collection("firmware_verifications").document()
            docPath = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "fileName" to fileName.ifBlank { "firmware.bin" }.take(200),
                "fileSizeBytes" to fileSizeBytes.coerceAtLeast(0L),
                "sha256Hash" to sha256Hash,
                "expectedSha256" to expectedSha256?.takeIf { it.isNotBlank() }?.take(128),
                "matchResult" to matchResult,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun saveDiagnosticSession(
        userId: String,
        profileName: String,
        passedCount: Int,
        totalCount: Int,
        summary: String
    ): Result<Unit> {
        var docPath = "users/$userId/diagnostic_sessions"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "L'utilisateur connecté ne correspond pas." }
            val safeTotal = totalCount.coerceAtLeast(1)
            val safePassed = passedCount.coerceIn(0, safeTotal)

            val docRef = db.collection("users").document(uid).collection("diagnostic_sessions").document()
            docPath = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "profileName" to profileName.ifBlank { "Diagnostic" }.take(100),
                "passedCount" to safePassed.toLong(),
                "totalCount" to safeTotal.toLong(),
                "summary" to summary.ifBlank { "Session enregistrée" }.take(400),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }
}
