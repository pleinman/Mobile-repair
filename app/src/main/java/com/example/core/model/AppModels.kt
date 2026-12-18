package com.example.core.model

enum class OperationCategory(val labelFr: String) {
    DEVICE_SCAN("Scan appareil"),
    USB_OTG("Inspection USB"),
    ADB_TOOL("Outil ADB"),
    FASTBOOT_TOOL("Outil Fastboot"),
    FIRMWARE_SHA256("Firmware SHA-256"),
    DIAGNOSTIC("Diagnostic"),
    DRIVER_CHECK("Pilotes USB"),
    SECURITY("Sécurité")
}

enum class OperationStatus(val labelFr: String) {
    SUCCESS("Succès"),
    WARNING("Avertissement"),
    ERROR("Erreur"),
    BLOCKED("Bloqué")
}

data class DeviceTelemetry(
    val manufacturer: String,
    val brand: String,
    val model: String,
    val deviceCode: String,
    val hardware: String,
    val board: String,
    val supportedAbis: String,
    val androidVersion: String,
    val sdkInt: Int,
    val securityPatch: String,
    val buildDisplay: String,
    val buildFingerprint: String,
    val bootloader: String,
    val radioVersion: String,
    val storageUsedBytes: Long,
    val storageTotalBytes: Long,
    val ramAvailBytes: Long,
    val ramTotalBytes: Long,
    val batteryLevel: Int,
    val batteryTempCelsius: Float,
    val batteryVoltageMv: Int,
    val batteryStatusLabel: String,
    val batteryHealthLabel: String,
    val networkStatusLabel: String,
    val sensorCount: Int,
    val usbHostSupported: Boolean
)

data class UsbDeviceInfo(
    val deviceName: String,
    val vendorId: Int,
    val productId: Int,
    val vendorHex: String,
    val productHex: String,
    val manufacturerName: String,
    val productName: String,
    val knownVendorBrand: String,
    val deviceClassLabel: String,
    val interfaceCount: Int,
    val recommendedDriver: String
)

data class InstalledAppInfo(
    val appName: String,
    val packageName: String,
    val versionName: String,
    val isSystemApp: Boolean,
    val targetSdk: Int
)

data class SystemPropertyEntry(
    val key: String,
    val value: String,
    val group: String
)

data class SensorLiveReading(
    val name: String,
    val vendor: String,
    val type: Int,
    val categoryLabel: String,
    val isAvailable: Boolean,
    val liveValues: String
)

data class DriverReferenceItem(
    val id: String,
    val vendorName: String,
    val vendorIdHex: String,
    val chipsetOrProtocol: String,
    val officialPackageName: String,
    val supportedModes: String,
    val installStepsFr: List<String>
)

data class BrandDiagnosticProfile(
    val id: String,
    val brandName: String,
    val subtitleFr: String,
    val recoveryComboFr: String,
    val downloadOrFastbootComboFr: String,
    val officialToolName: String,
    val checklistItems: List<String>,
    val officialNotesFr: String
)

data class AdbFastbootPreset(
    val id: String,
    val toolType: String,
    val titleFr: String,
    val command: String,
    val descriptionFr: String,
    val isSensitive: Boolean
)
