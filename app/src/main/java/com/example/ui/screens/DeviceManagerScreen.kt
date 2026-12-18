package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Usb
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.components.KeyValueMonoRow
import com.example.ui.components.PrecisionCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.CyanContainer
import com.example.ui.theme.CyanOnContainer
import com.example.ui.theme.CyanPrimary
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldOnContainer
import com.example.ui.theme.EmeraldSignal
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.viewmodel.MainUiState

@Composable
fun DeviceManagerScreen(
    uiState: MainUiState,
    defaultShowSystemApps: Boolean,
    onRefreshDevice: () -> Unit,
    onScanUsbOtg: () -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("Télémétrie", "USB OTG", "Applications")

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        TabRow(selectedTabIndex = selectedTab) {
            tabs.forEachIndexed { index, title ->
                Tab(
                    selected = selectedTab == index,
                    onClick = { selectedTab = index },
                    text = { Text(title) },
                    modifier = Modifier.testTag("device_tab_$index")
                )
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 840.dp)
        ) {
            when (selectedTab) {
                0 -> DeviceTelemetryTab(uiState = uiState, onRefreshDevice = onRefreshDevice)
                1 -> UsbOtgTab(uiState = uiState, onScanUsbOtg = onScanUsbOtg)
                2 -> InstalledAppsTab(uiState = uiState, defaultShowSystemApps = defaultShowSystemApps)
            }
        }
    }
}

@Composable
private fun DeviceTelemetryTab(
    uiState: MainUiState,
    onRefreshDevice: () -> Unit
) {
    val t = uiState.telemetry
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionHeader(
                title = "Identité et système",
                subtitle = "Informations matérielles et Android autorisées",
                icon = Icons.Outlined.PhoneAndroid,
                trailing = {
                    Button(
                        onClick = onRefreshDevice,
                        colors = ButtonDefaults.buttonColors(containerColor = CyanPrimary),
                        modifier = Modifier.testTag("device_refresh_button")
                    ) {
                        Icon(Icons.Outlined.Refresh, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Actualiser")
                    }
                }
            )
        }

        if (t == null) {
            item {
                PrecisionCard {
                    Text("Collecte des informations système en cours…")
                }
            }
        } else {
            item {
                PrecisionCard(elevated = true) {
                    KeyValueMonoRow("Fabricant", t.manufacturer, CyanPrimary)
                    KeyValueMonoRow("Marque", t.brand)
                    KeyValueMonoRow("Modèle", t.model, EmeraldSignal)
                    KeyValueMonoRow("Nom de code", t.deviceCode)
                    KeyValueMonoRow("Matériel / SoC", "${t.hardware} / ${t.board}")
                    KeyValueMonoRow("Architectures ABI", t.supportedAbis)
                }
            }

            item {
                PrecisionCard {
                    KeyValueMonoRow("Version Android", "${t.androidVersion} (API ${t.sdkInt})", CyanPrimary)
                    KeyValueMonoRow("Correctif sécurité", t.securityPatch)
                    KeyValueMonoRow("Bootloader", t.bootloader)
                    KeyValueMonoRow("Baseband / Radio", t.radioVersion)
                    KeyValueMonoRow("Numéro de build", t.buildDisplay)
                    KeyValueMonoRow("Empreinte Build", t.buildFingerprint)
                }
            }

            item {
                PrecisionCard {
                    KeyValueMonoRow("Batterie", "${t.batteryLevel}% (${t.batteryStatusLabel})", EmeraldSignal)
                    KeyValueMonoRow("Santé & Température", "${t.batteryHealthLabel} • ${t.batteryTempCelsius}°C • ${t.batteryVoltageMv} mV")
                    KeyValueMonoRow("Connectivité", t.networkStatusLabel)
                    KeyValueMonoRow("Capteurs détectés", "${t.sensorCount} capteurs matériels")
                    KeyValueMonoRow("Mode USB Host OTG", if (t.usbHostSupported) "Pris en charge" else "Non pris en charge")
                }
            }
        }
    }
}

@Composable
private fun UsbOtgTab(
    uiState: MainUiState,
    onScanUsbOtg: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionHeader(
                title = "Inspecteur USB OTG",
                subtitle = "Détection en direct via UsbManager Android",
                icon = Icons.Outlined.Usb,
                trailing = {
                    Button(
                        onClick = onScanUsbOtg,
                        colors = ButtonDefaults.buttonColors(containerColor = CyanPrimary),
                        modifier = Modifier.testTag("usb_scan_button")
                    ) {
                        Icon(Icons.Outlined.Refresh, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Scanner")
                    }
                }
            )
        }

        if (uiState.usbDevices.isEmpty()) {
            item {
                PrecisionCard {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Usb,
                            contentDescription = null,
                            tint = CyanPrimary,
                            modifier = Modifier.size(44.dp)
                        )
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = "Aucun périphérique USB OTG détecté",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Branchez un smartphone cible via un adaptateur USB-C OTG puis appuyez sur Scanner pour lire son Vendor ID (VID), Product ID (PID) et le pilote recommandé.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            items(uiState.usbDevices, key = { it.deviceName }) { dev ->
                PrecisionCard(elevated = true) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = dev.productName,
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.weight(1f)
                        )
                        StatusPill(
                            text = dev.knownVendorBrand,
                            containerColor = EmeraldContainer,
                            contentColor = EmeraldOnContainer
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    KeyValueMonoRow("Vendor ID (VID)", dev.vendorHex, CyanPrimary)
                    KeyValueMonoRow("Product ID (PID)", dev.productHex, CyanPrimary)
                    KeyValueMonoRow("Classe USB", dev.deviceClassLabel)
                    KeyValueMonoRow("Interfaces", "${dev.interfaceCount}")
                    KeyValueMonoRow("Chemin système", dev.deviceName)
                    KeyValueMonoRow("Pilote recommandé", dev.recommendedDriver, EmeraldSignal)
                }
            }
        }
    }
}

@Composable
private fun InstalledAppsTab(
    uiState: MainUiState,
    defaultShowSystemApps: Boolean
) {
    var searchQuery by remember { mutableStateOf("") }
    var includeSystemApps by remember(defaultShowSystemApps) { mutableStateOf(defaultShowSystemApps) }

    val filteredApps = remember(uiState.installedApps, searchQuery, includeSystemApps) {
        uiState.installedApps.filter { app ->
            val matchesType = includeSystemApps || !app.isSystemApp
            val matchesSearch = searchQuery.isBlank() ||
                app.appName.contains(searchQuery, ignoreCase = true) ||
                app.packageName.contains(searchQuery, ignoreCase = true)
            matchesType && matchesSearch
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            SectionHeader(
                title = "Applications installées (${filteredApps.size})",
                subtitle = "Lecture directe PackageManager",
                icon = Icons.Outlined.Apps
            )
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                label = { Text("Rechercher un nom ou package…") },
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("apps_search_input")
            )
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = !includeSystemApps,
                    onClick = { includeSystemApps = false },
                    label = { Text("Applications utilisateur") },
                    modifier = Modifier.testTag("filter_user_apps")
                )
                FilterChip(
                    selected = includeSystemApps,
                    onClick = { includeSystemApps = true },
                    label = { Text("Inclure paquets système") },
                    modifier = Modifier.testTag("filter_system_apps")
                )
            }
        }

        if (uiState.isLoadingApps) {
            item {
                Box(modifier = Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = CyanPrimary)
                }
            }
        } else {
            items(filteredApps, key = { it.packageName }) { app ->
                PrecisionCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = app.appName,
                                style = MaterialTheme.typography.titleSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = app.packageName,
                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                color = CyanPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        StatusPill(
                            text = if (app.isSystemApp) "Système" else "Utilisateur",
                            containerColor = if (app.isSystemApp) CyanContainer else EmeraldContainer,
                            contentColor = if (app.isSystemApp) CyanOnContainer else EmeraldOnContainer
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Version ${app.versionName} • Target SDK ${app.targetSdk}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
