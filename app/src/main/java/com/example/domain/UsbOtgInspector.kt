package com.example.domain

import android.content.Context
import android.hardware.usb.UsbConstants
import android.hardware.usb.UsbManager
import com.example.core.model.UsbDeviceInfo

class UsbOtgInspector(private val context: Context) {

    fun scanConnectedUsbDevices(): List<UsbDeviceInfo> {
        val usbManager = context.getSystemService(Context.USB_SERVICE) as? UsbManager ?: return emptyList()
        return usbManager.deviceList.values.map { device ->
            val vendorHex = "0x%04X".format(device.vendorId)
            val productHex = "0x%04X".format(device.productId)
            val (brand, driver) = resolveVendorBrandAndDriver(device.vendorId)
            UsbDeviceInfo(
                deviceName = device.deviceName,
                vendorId = device.vendorId,
                productId = device.productId,
                vendorHex = vendorHex,
                productHex = productHex,
                manufacturerName = device.manufacturerName ?: brand,
                productName = device.productName ?: "Périphérique USB ($productHex)",
                knownVendorBrand = brand,
                deviceClassLabel = mapUsbClass(device.deviceClass),
                interfaceCount = device.interfaceCount,
                recommendedDriver = driver
            )
        }
    }

    private fun resolveVendorBrandAndDriver(vendorId: Int): Pair<String, String> = when (vendorId) {
        0x04E8 -> "Samsung Electronics" to "Samsung Android USB Driver"
        0x18D1 -> "Google / Android ADB" to "Google USB Driver (ADB/Fastboot)"
        0x2717 -> "Xiaomi Inc." to "Xiaomi USB / Mi Flash Driver"
        0x22D9 -> "OPPO / Realme" to "OPPO USB & ADB Driver"
        0x2A70 -> "OnePlus" to "OnePlus USB Driver"
        0x0E8D -> "MediaTek (MTK)" to "MediaTek USB VCOM / Preloader Driver"
        0x05C6 -> "Qualcomm" to "Qualcomm HS-USB Diagnostics / QDLoader"
        0x1782 -> "Unisoc / Spreadtrum (TECNO/Infinix)" to "Unisoc SCI USB2Serial Driver"
        0x12D1 -> "Huawei" to "Huawei HiSuite USB Driver"
        0x22B8 -> "Motorola" to "Motorola Device Manager USB"
        0x0FCE -> "Sony Mobile" to "Sony Xperia ADB/Fastboot Driver"
        else -> "Constructeur générique" to "Pilote USB standard / WinUSB"
    }

    private fun mapUsbClass(deviceClass: Int): String = when (deviceClass) {
        UsbConstants.USB_CLASS_PER_INTERFACE -> "Interface composite (ADB/MTP/CDC)"
        UsbConstants.USB_CLASS_COMM -> "Communication / CDC Modem"
        UsbConstants.USB_CLASS_MASS_STORAGE -> "Stockage de masse"
        UsbConstants.USB_CLASS_HID -> "Périphérique HID"
        UsbConstants.USB_CLASS_HUB -> "Hub USB"
        UsbConstants.USB_CLASS_VENDOR_SPEC -> "Classe constructeur (ADB/Fastboot/Diag)"
        else -> "Classe 0x%02X".format(deviceClass)
    }
}
