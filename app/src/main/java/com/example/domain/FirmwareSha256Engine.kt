package com.example.domain

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.security.MessageDigest

data class FirmwareHashResult(
    val fileName: String,
    val fileSizeBytes: Long,
    val sha256Hex: String
)

class FirmwareSha256Engine(private val context: Context) {

    suspend fun computeSha256(
        uri: Uri,
        onProgress: (Float) -> Unit
    ): FirmwareHashResult = withContext(Dispatchers.IO) {
        val resolver = context.contentResolver
        var displayName = "firmware_inconnu"
        var totalSize = -1L

        resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)
            ?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                    if (nameIdx >= 0) displayName = cursor.getString(nameIdx) ?: displayName
                    if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) totalSize = cursor.getLong(sizeIdx)
                }
            }

        val digest = MessageDigest.getInstance("SHA-256")
        val buffer = ByteArray(64 * 1024) // 64 Ko pour préserver la RAM (8 Go / machines modestes)
        var bytesReadTotal = 0L

        resolver.openInputStream(uri)?.use { input ->
            var read = input.read(buffer)
            while (read != -1) {
                digest.update(buffer, 0, read)
                bytesReadTotal += read
                if (totalSize > 0) {
                    onProgress((bytesReadTotal.toFloat() / totalSize.toFloat()).coerceIn(0f, 1f))
                }
                read = input.read(buffer)
            }
        } ?: throw IllegalStateException("Impossible d'ouvrir le fichier firmware sélectionné.")

        onProgress(1f)
        val hexHash = digest.digest().joinToString("") { "%02x".format(it) }
        FirmwareHashResult(
            fileName = displayName,
            fileSizeBytes = if (totalSize > 0) totalSize else bytesReadTotal,
            sha256Hex = hexHash
        )
    }
}
