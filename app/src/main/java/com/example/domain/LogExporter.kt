package com.example.domain

import android.content.Context
import android.content.Intent
import android.net.Uri
import com.example.data.local.OperationLogEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class LogExporter(private val context: Context) {

    private val dateFormatter = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.FRANCE)

    fun formatAsPlainText(logs: List<OperationLogEntity>): String {
        if (logs.isEmpty()) {
            return "MobileRepair Pro — Aucun journal d'opération enregistré."
        }
        val builder = StringBuilder()
        builder.appendLine("====================================================")
        builder.appendLine("MOBILEREPAIR PRO — RAPPORT D'OPÉRATIONS HORS LIGNE")
        builder.appendLine("Généré le : ${dateFormatter.format(Date())}")
        builder.appendLine("Nombre d'entrées : ${logs.size}")
        builder.appendLine("====================================================")
        builder.appendLine()
        logs.forEach { log ->
            builder.appendLine("[${dateFormatter.format(Date(log.timestampMillis))}] [${log.status}] (${log.category})")
            builder.appendLine("  Opération : ${log.title}")
            builder.appendLine("  Détails   : ${log.details}")
            builder.appendLine("----------------------------------------------------")
        }
        return builder.toString()
    }

    fun formatAsJson(logs: List<OperationLogEntity>): String {
        val items = logs.joinToString(",\n") { log ->
            """  {
    "id": ${log.id},
    "timestamp": "${escapeJson(dateFormatter.format(Date(log.timestampMillis)))}",
    "category": "${escapeJson(log.category)}",
    "status": "${escapeJson(log.status)}",
    "title": "${escapeJson(log.title)}",
    "details": "${escapeJson(log.details)}"
  }"""
        }
        return "[\n$items\n]"
    }

    suspend fun writeToUri(uri: Uri, content: String): Boolean = withContext(Dispatchers.IO) {
        try {
            context.contentResolver.openOutputStream(uri)?.use { stream ->
                stream.write(content.toByteArray(Charsets.UTF_8))
                stream.flush()
            } ?: return@withContext false
            true
        } catch (_: Exception) {
            false
        }
    }

    fun shareReport(content: String) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "Rapport MobileRepair Pro")
            putExtra(Intent.EXTRA_TEXT, content)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val chooser = Intent.createChooser(intent, "Exporter les journaux MobileRepair Pro").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    }

    private fun escapeJson(value: String): String =
        value.replace("\\", "\\\\")
            .replace("\"", "\\\"")
            .replace("\n", "\\n")
            .replace("\r", "\\r")
}
