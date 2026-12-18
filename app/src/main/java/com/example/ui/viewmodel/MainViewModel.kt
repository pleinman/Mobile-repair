package com.example.ui.viewmodel

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.model.DeviceTelemetry
import com.example.core.model.InstalledAppInfo
import com.example.core.model.OperationCategory
import com.example.core.model.OperationStatus
import com.example.core.model.SensorLiveReading
import com.example.core.model.SystemPropertyEntry
import com.example.core.model.UsbDeviceInfo
import com.example.core.security.CommandSecurityValidator
import com.example.core.security.CommandValidationResult
import com.example.data.local.AppDatabase
import com.example.data.local.AppPreferences
import com.example.data.local.DiagnosticSessionEntity
import com.example.data.local.FirmwareHistoryEntity
import com.example.data.local.OperationLogEntity
import com.example.data.local.SettingsRepository
import com.example.data.remote.CloudOperationLog
import com.example.data.remote.CloudSyncRepository
import com.example.data.repository.RepairRepository
import com.example.domain.FirmwareSha256Engine
import com.example.domain.LogExporter
import com.example.domain.SystemDeviceInspector
import com.example.domain.UsbOtgInspector
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed class FirmwareHashUiState {
    data object Idle : FirmwareHashUiState()
    data class Computing(val progress: Float) : FirmwareHashUiState()
    data class Verified(
        val fileName: String,
        val fileSizeBytes: Long,
        val sha256Hex: String,
        val expectedSha256: String,
        val matchesExpected: Boolean?
    ) : FirmwareHashUiState()
    data class Error(val messageFr: String) : FirmwareHashUiState()
}

sealed interface CloudUiState<out T> {
    data object Loading : CloudUiState<Nothing>
    data class Success<T>(val data: T) : CloudUiState<T>
    data class Error(val message: String) : CloudUiState<Nothing>
}

data class MainUiState(
    val telemetry: DeviceTelemetry? = null,
    val isScanningDevice: Boolean = false,
    val usbDevices: List<UsbDeviceInfo> = emptyList(),
    val installedApps: List<InstalledAppInfo> = emptyList(),
    val isLoadingApps: Boolean = false,
    val systemProperties: List<SystemPropertyEntry> = emptyList(),
    val sensorReadings: List<SensorLiveReading> = emptyList(),
    val isSensorLiveActive: Boolean = false,
    val commandInput: String = "adb devices",
    val commandValidation: CommandValidationResult? = null,
    val pendingConfirmationCommand: String? = null,
    val expectedSha256Input: String = "",
    val firmwareHashState: FirmwareHashUiState = FirmwareHashUiState.Idle,
    val snackbarMessage: String? = null
)

class MainViewModel(
    appContext: Context,
    private val cloudRepository: CloudSyncRepository?,
    private val currentUserId: String?
) : ViewModel(), SensorEventListener {

    private val context = appContext.applicationContext
    private val database = AppDatabase.getInstance(context)
    private val repository = RepairRepository(database.repairDao())
    private val settingsRepository = SettingsRepository(context)
    private val deviceInspector = SystemDeviceInspector(context)
    private val usbOtgInspector = UsbOtgInspector(context)
    private val firmwareEngine = FirmwareSha256Engine(context)
    private val logExporter = LogExporter(context)
    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager

    private val _uiState = MutableStateFlow(MainUiState())
    val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()

    val operationLogs: StateFlow<List<OperationLogEntity>> = repository.operationLogs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val firmwareHistory: StateFlow<List<FirmwareHistoryEntity>> = repository.firmwareHistory
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val diagnosticSessions: StateFlow<List<DiagnosticSessionEntity>> = repository.diagnosticSessions
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val appPreferences: StateFlow<AppPreferences> = settingsRepository.preferences
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AppPreferences())

    val cloudLogsState: StateFlow<CloudUiState<List<CloudOperationLog>>> =
        if (cloudRepository != null && !currentUserId.isNullOrBlank()) {
            cloudRepository.observeOperationLogs(currentUserId)
                .map<List<CloudOperationLog>, CloudUiState<List<CloudOperationLog>>> { CloudUiState.Success(it) }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val rootError = firestoreError ?: error
                    Log.w(TAG, "Error observing cloud logs", rootError)
                    emit(CloudUiState.Error(rootError.message ?: "Erreur de synchronisation Firestore"))
                }
                .stateIn(
                    scope = viewModelScope,
                    started = SharingStarted.WhileSubscribed(5000L),
                    initialValue = CloudUiState.Loading
                )
        } else {
            MutableStateFlow(CloudUiState.Error("Mode hors ligne local actif (SQLite uniquement)"))
        }

    init {
        refreshAllInitialData()
    }

    private fun refreshAllInitialData() {
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isScanningDevice = true,
                    sensorReadings = deviceInspector.getHardwareSensorsOverview()
                )
            }
            val telemetry = deviceInspector.collectTelemetry()
            val usbList = usbOtgInspector.scanConnectedUsbDevices()
            val props = deviceInspector.readSafeSystemProperties()
            _uiState.update {
                it.copy(
                    telemetry = telemetry,
                    usbDevices = usbList,
                    systemProperties = props,
                    isScanningDevice = false
                )
            }
            recordOperation(
                category = OperationCategory.DEVICE_SCAN,
                title = "Initialisation télémétrie (${telemetry.model})",
                details = "Android ${telemetry.androidVersion} (API ${telemetry.sdkInt}) • Batterie ${telemetry.batteryLevel}% • ${usbList.size} périphérique(s) USB OTG",
                status = OperationStatus.SUCCESS
            )
            loadInstalledApps()
        }
    }

    fun refreshDeviceScan() {
        viewModelScope.launch {
            _uiState.update { it.copy(isScanningDevice = true) }
            val telemetry = deviceInspector.collectTelemetry()
            val usbList = usbOtgInspector.scanConnectedUsbDevices()
            val props = deviceInspector.readSafeSystemProperties()
            _uiState.update {
                it.copy(
                    telemetry = telemetry,
                    usbDevices = usbList,
                    systemProperties = props,
                    isScanningDevice = false,
                    snackbarMessage = "Télémétrie appareil actualisée."
                )
            }
            if (appPreferences.value.autoLogScans) {
                recordOperation(
                    category = OperationCategory.DEVICE_SCAN,
                    title = "Scan système complet",
                    details = "${telemetry.manufacturer} ${telemetry.model} • Stockage utilisé ${formatSizeMb(telemetry.storageUsedBytes)} • USB OTG : ${usbList.size}",
                    status = OperationStatus.SUCCESS
                )
            }
        }
    }

    fun scanUsbOtg() {
        viewModelScope.launch {
            val usbList = usbOtgInspector.scanConnectedUsbDevices()
            _uiState.update {
                it.copy(
                    usbDevices = usbList,
                    snackbarMessage = if (usbList.isEmpty()) {
                        "Aucun périphérique USB OTG détecté actuellement."
                    } else {
                        "${usbList.size} périphérique(s) USB OTG détecté(s)."
                    }
                )
            }
            recordOperation(
                category = OperationCategory.USB_OTG,
                title = "Inspection bus USB OTG",
                details = if (usbList.isEmpty()) {
                    "Aucun périphérique USB détecté sur le contrôleur hôte."
                } else {
                    usbList.joinToString(" | ") { "${it.knownVendorBrand} (${it.vendorHex}:${it.productHex})" }
                },
                status = if (usbList.isEmpty()) OperationStatus.WARNING else OperationStatus.SUCCESS
            )
        }
    }

    fun loadInstalledApps() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingApps = true) }
            val apps = deviceInspector.getInstalledApplications()
            _uiState.update { it.copy(installedApps = apps, isLoadingApps = false) }
        }
    }

    fun updateCommandInput(command: String) {
        _uiState.update { it.copy(commandInput = command) }
    }

    fun validateAndPrepareCommand(rawCommand: String = _uiState.value.commandInput) {
        val result = CommandSecurityValidator.validate(rawCommand)
        _uiState.update { it.copy(commandInput = rawCommand, commandValidation = result) }

        viewModelScope.launch {
            when (result) {
                is CommandValidationResult.AllowedReadOnly -> {
                    val toolCategory = if (result.normalizedCommand.startsWith("fastboot")) {
                        OperationCategory.FASTBOOT_TOOL
                    } else {
                        OperationCategory.ADB_TOOL
                    }
                    recordOperation(
                        category = toolCategory,
                        title = "Validation commande autorisée",
                        details = result.normalizedCommand,
                        status = OperationStatus.SUCCESS
                    )
                }
                is CommandValidationResult.RequiresConfirmation -> {
                    if (appPreferences.value.requireConfirmationForPowerCommands) {
                        _uiState.update { it.copy(pendingConfirmationCommand = result.normalizedCommand) }
                    } else {
                        confirmSensitiveCommand(result.normalizedCommand)
                    }
                }
                is CommandValidationResult.Blocked -> {
                    recordOperation(
                        category = OperationCategory.SECURITY,
                        title = "Commande bloquée (OWASP)",
                        details = "${result.rawCommand} — ${result.reasonFr}",
                        status = OperationStatus.BLOCKED
                    )
                }
            }
        }
    }

    fun dismissCommandConfirmation() {
        _uiState.update { it.copy(pendingConfirmationCommand = null) }
    }

    fun confirmSensitiveCommand(overrideCommand: String? = null) {
        val cmd = overrideCommand ?: _uiState.value.pendingConfirmationCommand ?: return
        _uiState.update {
            it.copy(
                pendingConfirmationCommand = null,
                snackbarMessage = "Commande sensible validée et prête pour le terminal hôte : $cmd"
            )
        }
        viewModelScope.launch {
            val cat = if (cmd.startsWith("fastboot")) OperationCategory.FASTBOOT_TOOL else OperationCategory.ADB_TOOL
            recordOperation(
                category = cat,
                title = "Commande sensible confirmée",
                details = cmd,
                status = OperationStatus.WARNING
            )
        }
    }

    fun updateExpectedSha256(value: String) {
        val cleaned = value.trim().lowercase()
        _uiState.update { state ->
            val updatedHashState = when (val current = state.firmwareHashState) {
                is FirmwareHashUiState.Verified -> {
                    val matches = if (cleaned.isBlank()) null else current.sha256Hex.equals(cleaned, ignoreCase = true)
                    current.copy(expectedSha256 = cleaned, matchesExpected = matches)
                }
                else -> current
            }
            state.copy(expectedSha256Input = value, firmwareHashState = updatedHashState)
        }
    }

    fun computeFirmwareSha256(uri: Uri) {
        viewModelScope.launch {
            _uiState.update { it.copy(firmwareHashState = FirmwareHashUiState.Computing(0f)) }
            try {
                val result = firmwareEngine.computeSha256(uri) { progress ->
                    _uiState.update { it.copy(firmwareHashState = FirmwareHashUiState.Computing(progress)) }
                }
                val expected = _uiState.value.expectedSha256Input.trim().lowercase()
                val matches = if (expected.isBlank()) null else result.sha256Hex.equals(expected, ignoreCase = true)

                _uiState.update {
                    it.copy(
                        firmwareHashState = FirmwareHashUiState.Verified(
                            fileName = result.fileName,
                            fileSizeBytes = result.fileSizeBytes,
                            sha256Hex = result.sha256Hex,
                            expectedSha256 = expected,
                            matchesExpected = matches
                        ),
                        snackbarMessage = when (matches) {
                            true -> "Empreinte SHA-256 vérifiée et conforme !"
                            false -> "Attention : l'empreinte SHA-256 ne correspond pas !"
                            null -> "Empreinte SHA-256 calculée avec succès."
                        }
                    )
                }

                repository.saveFirmwareVerification(
                    fileName = result.fileName,
                    fileSizeBytes = result.fileSizeBytes,
                    sha256Hash = result.sha256Hex,
                    expectedSha256 = expected.ifBlank { null },
                    isMatch = matches
                )

                if (cloudRepository != null && !currentUserId.isNullOrBlank()) {
                    cloudRepository.saveFirmwareRecord(
                        userId = currentUserId,
                        fileName = result.fileName,
                        fileSizeBytes = result.fileSizeBytes,
                        sha256Hash = result.sha256Hex,
                        expectedSha256 = expected.ifBlank { null },
                        isMatch = matches
                    )
                }

                recordOperation(
                    category = OperationCategory.FIRMWARE_SHA256,
                    title = "Vérification firmware : ${result.fileName}",
                    details = "SHA-256 : ${result.sha256Hex.take(16)}… (${formatSizeMb(result.fileSizeBytes)})",
                    status = if (matches == false) OperationStatus.ERROR else OperationStatus.SUCCESS
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val errorMsg = e.message ?: "Erreur lors du calcul SHA-256."
                _uiState.update {
                    it.copy(
                        firmwareHashState = FirmwareHashUiState.Error(errorMsg),
                        snackbarMessage = errorMsg
                    )
                }
                recordOperation(
                    category = OperationCategory.FIRMWARE_SHA256,
                    title = "Échec vérification firmware",
                    details = errorMsg,
                    status = OperationStatus.ERROR
                )
            }
        }
    }

    fun toggleLiveSensors() {
        val currentlyActive = _uiState.value.isSensorLiveActive
        if (currentlyActive) {
            sensorManager.unregisterListener(this)
            _uiState.update { it.copy(isSensorLiveActive = false) }
        } else {
            val types = listOf(
                Sensor.TYPE_ACCELEROMETER,
                Sensor.TYPE_GYROSCOPE,
                Sensor.TYPE_MAGNETIC_FIELD,
                Sensor.TYPE_PROXIMITY,
                Sensor.TYPE_LIGHT,
                Sensor.TYPE_PRESSURE
            )
            types.forEach { type ->
                sensorManager.getDefaultSensor(type)?.let { sensor ->
                    sensorManager.registerListener(this, sensor, SensorManager.SENSOR_DELAY_UI)
                }
            }
            _uiState.update { it.copy(isSensorLiveActive = true) }
            viewModelScope.launch {
                recordOperation(
                    category = OperationCategory.DIAGNOSTIC,
                    title = "Test capteurs matériels démarré",
                    details = "Lecture temps réel des capteurs disponibles activée.",
                    status = OperationStatus.SUCCESS
                )
            }
        }
    }

    override fun onSensorChanged(event: SensorEvent?) {
        event ?: return
        val formatted = when (event.sensor.type) {
            Sensor.TYPE_ACCELEROMETER -> "X=%.2f Y=%.2f Z=%.2f m/s²".format(event.values[0], event.values[1], event.values[2])
            Sensor.TYPE_GYROSCOPE -> "X=%.2f Y=%.2f Z=%.2f rad/s".format(event.values[0], event.values[1], event.values[2])
            Sensor.TYPE_MAGNETIC_FIELD -> "X=%.1f Y=%.1f Z=%.1f µT".format(event.values[0], event.values[1], event.values[2])
            Sensor.TYPE_PROXIMITY -> "%.1f cm".format(event.values[0])
            Sensor.TYPE_LIGHT -> "%.0f lux".format(event.values[0])
            Sensor.TYPE_PRESSURE -> "%.1f hPa".format(event.values[0])
            else -> event.values.joinToString(", ") { "%.2f".format(it) }
        }

        _uiState.update { state ->
            val updated = state.sensorReadings.map { item ->
                if (item.type == event.sensor.type) item.copy(liveValues = formatted) else item
            }
            state.copy(sensorReadings = updated)
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit

    fun triggerVibrationTest() {
        val ok = deviceInspector.triggerDiagnosticVibration()
        val msg = if (ok) "Test vibreur exécuté avec succès." else "Aucun vibreur matériel détecté sur cet appareil."
        _uiState.update { it.copy(snackbarMessage = msg) }
        viewModelScope.launch {
            recordOperation(
                category = OperationCategory.DIAGNOSTIC,
                title = "Test moteur haptique / vibreur",
                details = msg,
                status = if (ok) OperationStatus.SUCCESS else OperationStatus.WARNING
            )
        }
    }

    fun saveBrandDiagnosticSession(brandName: String, checkedCount: Int, totalCount: Int) {
        viewModelScope.launch {
            val summary = "$checkedCount/$totalCount points de contrôle validés pour $brandName"
            repository.saveDiagnosticSession(
                profileName = brandName,
                passedCount = checkedCount,
                totalCount = totalCount,
                summary = summary
            )
            if (cloudRepository != null && !currentUserId.isNullOrBlank()) {
                cloudRepository.saveDiagnosticSession(
                    userId = currentUserId,
                    profileName = brandName,
                    passedCount = checkedCount,
                    totalCount = totalCount,
                    summary = summary
                )
            }
            recordOperation(
                category = OperationCategory.DIAGNOSTIC,
                title = "Diagnostic constructeur : $brandName",
                details = summary,
                status = if (checkedCount == totalCount) OperationStatus.SUCCESS else OperationStatus.WARNING
            )
            _uiState.update {
                val suffix = if (cloudRepository != null && !currentUserId.isNullOrBlank()) "SQLite + Firestore" else "SQLite local"
                it.copy(snackbarMessage = "Session $brandName enregistrée ($suffix).")
            }
        }
    }

    fun logDriverLookup(driverName: String, vidHex: String) {
        viewModelScope.launch {
            recordOperation(
                category = OperationCategory.DRIVER_CHECK,
                title = "Consultation pilote : $driverName",
                details = "Vendor ID : $vidHex — Procédure officielle consultée.",
                status = OperationStatus.SUCCESS
            )
        }
    }

    fun shareLogsReport() {
        val report = logExporter.formatAsPlainText(operationLogs.value)
        logExporter.shareReport(report)
    }

    fun exportLogsToUri(uri: Uri, asJson: Boolean) {
        viewModelScope.launch {
            val logs = operationLogs.value
            val payload = if (asJson) logExporter.formatAsJson(logs) else logExporter.formatAsPlainText(logs)
            val success = logExporter.writeToUri(uri, payload)
            _uiState.update {
                it.copy(
                    snackbarMessage = if (success) {
                        "Journaux exportés (${logs.size} entrées)."
                    } else {
                        "Impossible d'écrire le fichier d'export."
                    }
                )
            }
        }
    }

    fun clearAllHistory() {
        viewModelScope.launch {
            repository.clearAllHistory()
            _uiState.update { it.copy(snackbarMessage = "Historique local SQLite effacé.") }
        }
    }

    fun setAutoLogScans(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setAutoLogScans(enabled) }
    }

    fun setRequireConfirmation(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setRequireConfirmation(enabled) }
    }

    fun setShowSystemApps(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setShowSystemApps(enabled) }
    }

    fun setCompactCards(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setCompactCards(enabled) }
    }

    fun notifyMessage(message: String) {
        _uiState.update { it.copy(snackbarMessage = message) }
    }

    fun clearSnackbar() {
        _uiState.update { it.copy(snackbarMessage = null) }
    }

    private suspend fun recordOperation(
        category: OperationCategory,
        title: String,
        details: String,
        status: OperationStatus
    ) {
        repository.logOperation(category, title, details, status)
        if (cloudRepository != null && !currentUserId.isNullOrBlank()) {
            cloudRepository.saveOperationLog(
                userId = currentUserId,
                category = category.name,
                title = title,
                details = details,
                status = status.name
            )
        }
    }

    override fun onCleared() {
        super.onCleared()
        sensorManager.unregisterListener(this)
    }

    private fun formatSizeMb(bytes: Long): String {
        val mb = bytes / (1024.0 * 1024.0)
        return if (mb >= 1024.0) "%.2f Go".format(mb / 1024.0) else "%.1f Mo".format(mb)
    }

    private companion object {
        const val TAG = "MainViewModel"
    }
}
