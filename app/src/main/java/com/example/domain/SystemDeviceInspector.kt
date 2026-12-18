package com.example.domain

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.BatteryManager
import android.os.Build
import android.os.Environment
import android.os.StatFs
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import com.example.core.model.DeviceTelemetry
import com.example.core.model.InstalledAppInfo
import com.example.core.model.SensorLiveReading
import com.example.core.model.SystemPropertyEntry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.InputStreamReader
import java.util.Locale

class SystemDeviceInspector(private val context: Context) {

    suspend fun collectTelemetry(): DeviceTelemetry = withContext(Dispatchers.IO) {
        val statFs = StatFs(Environment.getDataDirectory().path)
        val totalStorage = statFs.blockCountLong * statFs.blockSizeLong
        val availStorage = statFs.availableBlocksLong * statFs.blockSizeLong
        val usedStorage = (totalStorage - availStorage).coerceAtLeast(0L)

        val activityManager = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val memInfo = ActivityManager.MemoryInfo()
        activityManager.getMemoryInfo(memInfo)

        val batteryIntent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = batteryIntent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = batteryIntent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
        val batteryPct = if (level >= 0 && scale > 0) (level * 100) / scale else 0
        val tempTenths = batteryIntent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) ?: 0
        val voltageMv = batteryIntent?.getIntExtra(BatteryManager.EXTRA_VOLTAGE, 0) ?: 0
        val statusInt = batteryIntent?.getIntExtra(BatteryManager.EXTRA_STATUS, BatteryManager.BATTERY_STATUS_UNKNOWN)
            ?: BatteryManager.BATTERY_STATUS_UNKNOWN
        val healthInt = batteryIntent?.getIntExtra(BatteryManager.EXTRA_HEALTH, BatteryManager.BATTERY_HEALTH_UNKNOWN)
            ?: BatteryManager.BATTERY_HEALTH_UNKNOWN

        val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
        val sensorCount = sensorManager.getSensorList(Sensor.TYPE_ALL).size

        val usbHostSupported = context.packageManager.hasSystemFeature(PackageManager.FEATURE_USB_HOST)

        DeviceTelemetry(
            manufacturer = Build.MANUFACTURER.replaceFirstChar { it.uppercase(Locale.FRANCE) },
            brand = Build.BRAND.replaceFirstChar { it.uppercase(Locale.FRANCE) },
            model = Build.MODEL,
            deviceCode = Build.DEVICE,
            hardware = Build.HARDWARE,
            board = Build.BOARD,
            supportedAbis = Build.SUPPORTED_ABIS.joinToString(", "),
            androidVersion = Build.VERSION.RELEASE,
            sdkInt = Build.VERSION.SDK_INT,
            securityPatch = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) Build.VERSION.SECURITY_PATCH else "N/D",
            buildDisplay = Build.DISPLAY,
            buildFingerprint = Build.FINGERPRINT,
            bootloader = Build.BOOTLOADER,
            radioVersion = Build.getRadioVersion() ?: "Indisponible",
            storageUsedBytes = usedStorage,
            storageTotalBytes = totalStorage,
            ramAvailBytes = memInfo.availMem,
            ramTotalBytes = memInfo.totalMem,
            batteryLevel = batteryPct,
            batteryTempCelsius = tempTenths / 10f,
            batteryVoltageMv = voltageMv,
            batteryStatusLabel = mapBatteryStatus(statusInt),
            batteryHealthLabel = mapBatteryHealth(healthInt),
            networkStatusLabel = readNetworkSummary(),
            sensorCount = sensorCount,
            usbHostSupported = usbHostSupported
        )
    }

    suspend fun getInstalledApplications(): List<InstalledAppInfo> = withContext(Dispatchers.IO) {
        val pm = context.packageManager
        val packages = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.getInstalledPackages(PackageManager.PackageInfoFlags.of(0))
        } else {
            @Suppress("DEPRECATION")
            pm.getInstalledPackages(0)
        }

        packages.mapNotNull { pkgInfo ->
            val appInfo = pkgInfo.applicationInfo ?: return@mapNotNull null
            val isSystem = (appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0
            val label = pm.getApplicationLabel(appInfo).toString().ifBlank { pkgInfo.packageName }
            InstalledAppInfo(
                appName = label,
                packageName = pkgInfo.packageName,
                versionName = pkgInfo.versionName ?: "N/D",
                isSystemApp = isSystem,
                targetSdk = appInfo.targetSdkVersion
            )
        }.sortedBy { it.appName.lowercase(Locale.FRANCE) }
    }

    suspend fun readSafeSystemProperties(): List<SystemPropertyEntry> = withContext(Dispatchers.IO) {
        val entries = mutableListOf<SystemPropertyEntry>()
        entries.add(SystemPropertyEntry("ro.product.manufacturer", Build.MANUFACTURER, "Appareil"))
        entries.add(SystemPropertyEntry("ro.product.brand", Build.BRAND, "Appareil"))
        entries.add(SystemPropertyEntry("ro.product.model", Build.MODEL, "Appareil"))
        entries.add(SystemPropertyEntry("ro.product.device", Build.DEVICE, "Appareil"))
        entries.add(SystemPropertyEntry("ro.hardware", Build.HARDWARE, "Matériel"))
        entries.add(SystemPropertyEntry("ro.board.platform", Build.BOARD, "Matériel"))
        entries.add(SystemPropertyEntry("ro.bootloader", Build.BOOTLOADER, "Système"))
        entries.add(SystemPropertyEntry("ro.build.version.release", Build.VERSION.RELEASE, "Système"))
        entries.add(SystemPropertyEntry("ro.build.version.sdk", Build.VERSION.SDK_INT.toString(), "Système"))
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            entries.add(SystemPropertyEntry("ro.build.version.security_patch", Build.VERSION.SECURITY_PATCH, "Sécurité"))
        }
        entries.add(SystemPropertyEntry("ro.build.display.id", Build.DISPLAY, "Système"))
        entries.add(SystemPropertyEntry("ro.build.tags", Build.TAGS, "Sécurité"))
        entries.add(SystemPropertyEntry("ro.build.type", Build.TYPE, "Sécurité"))

        val safeReadOnlyKeys = listOf(
            "ro.product.cpu.abi" to "Matériel",
            "ro.debuggable" to "Sécurité",
            "ro.secure" to "Sécurité",
            "persist.sys.usb.config" to "USB",
            "sys.usb.state" to "USB",
            "ro.boot.verifiedbootstate" to "Sécurité",
            "ro.boot.flash.locked" to "Bootloader"
        )
        safeReadOnlyKeys.forEach { (key, group) ->
            val value = readSingleGetProp(key)
            if (!value.isNullOrBlank()) {
                entries.add(SystemPropertyEntry(key, value, group))
            }
        }
        entries
    }

    fun getHardwareSensorsOverview(): List<SensorLiveReading> {
        val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
        val targetTypes = listOf(
            Sensor.TYPE_ACCELEROMETER to "Accéléromètre",
            Sensor.TYPE_GYROSCOPE to "Gyroscope",
            Sensor.TYPE_MAGNETIC_FIELD to "Magnétomètre",
            Sensor.TYPE_PROXIMITY to "Proximité",
            Sensor.TYPE_LIGHT to "Luminosité",
            Sensor.TYPE_PRESSURE to "Baromètre"
        )
        return targetTypes.map { (type, label) ->
            val sensor = sensorManager.getDefaultSensor(type)
            SensorLiveReading(
                name = sensor?.name ?: "Non détecté",
                vendor = sensor?.vendor ?: "N/D",
                type = type,
                categoryLabel = label,
                isAvailable = sensor != null,
                liveValues = if (sensor != null) "En attente de lecture…" else "Capteur absent sur cet appareil"
            )
        }
    }

    fun triggerDiagnosticVibration(): Boolean {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
                val vibrator = vm.defaultVibrator
                if (!vibrator.hasVibrator()) return false
                vibrator.vibrate(VibrationEffect.createOneShot(180L, VibrationEffect.DEFAULT_AMPLITUDE))
                true
            } else {
                @Suppress("DEPRECATION")
                val vibrator = context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
                if (!vibrator.hasVibrator()) return false
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    vibrator.vibrate(VibrationEffect.createOneShot(180L, VibrationEffect.DEFAULT_AMPLITUDE))
                } else {
                    @Suppress("DEPRECATION")
                    vibrator.vibrate(180L)
                }
                true
            }
        } catch (_: Exception) {
            false
        }
    }

    private fun readSingleGetProp(key: String): String? {
        return try {
            val process = ProcessBuilder("getprop", key).start()
            val output = BufferedReader(InputStreamReader(process.inputStream)).use { it.readText() }.trim()
            process.waitFor()
            output.ifBlank { null }
        } catch (_: Exception) {
            null
        }
    }

    private fun readNetworkSummary(): String {
        return try {
            val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
            val network = cm.activeNetwork ?: return "Hors ligne"
            val caps = cm.getNetworkCapabilities(network) ?: return "Hors ligne"
            when {
                caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "Wi-Fi actif"
                caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "Données mobiles actives"
                caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> "Ethernet actif"
                else -> "Connecté"
            }
        } catch (_: Exception) {
            "Indisponible"
        }
    }

    private fun mapBatteryStatus(status: Int): String = when (status) {
        BatteryManager.BATTERY_STATUS_CHARGING -> "En charge"
        BatteryManager.BATTERY_STATUS_DISCHARGING -> "En décharge"
        BatteryManager.BATTERY_STATUS_FULL -> "Chargée (100%)"
        BatteryManager.BATTERY_STATUS_NOT_CHARGING -> "Non en charge"
        else -> "Inconnu"
    }

    private fun mapBatteryHealth(health: Int): String = when (health) {
        BatteryManager.BATTERY_HEALTH_GOOD -> "Bonne"
        BatteryManager.BATTERY_HEALTH_OVERHEAT -> "Surchauffe"
        BatteryManager.BATTERY_HEALTH_DEAD -> "Défaillante"
        BatteryManager.BATTERY_HEALTH_OVER_VOLTAGE -> "Surtension"
        BatteryManager.BATTERY_HEALTH_COLD -> "Température basse"
        else -> "Standard"
    }
}
