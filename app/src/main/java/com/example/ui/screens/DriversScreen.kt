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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Usb
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.domain.DiagnosticReferenceCatalog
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
import com.example.ui.viewmodel.MainUiState

@Composable
fun DriversScreen(
    uiState: MainUiState,
    onLogDriverLookup: (driverName: String, vidHex: String) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    val drivers = remember(searchQuery) {
        DiagnosticReferenceCatalog.driverReferences.filter {
            searchQuery.isBlank() ||
                it.vendorName.contains(searchQuery, ignoreCase = true) ||
                it.vendorIdHex.contains(searchQuery, ignoreCase = true) ||
                it.chipsetOrProtocol.contains(searchQuery, ignoreCase = true)
        }
    }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 840.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                SectionHeader(
                    title = "Gestionnaire de pilotes USB",
                    subtitle = "Identification VID/PID et guides d'installation officiels Windows",
                    icon = Icons.Outlined.Usb
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    label = { Text("Rechercher par marque, VID (0x04E8) ou chipset…") },
                    leadingIcon = { Icon(Icons.Outlined.Search, null) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("drivers_search_input")
                )
            }

            if (uiState.usbDevices.isNotEmpty()) {
                item {
                    PrecisionCard(borderColor = EmeraldSignal, elevated = true) {
                        Text(
                            text = "Périphériques USB OTG détectés à l'instant",
                            style = MaterialTheme.typography.titleSmall,
                            color = EmeraldSignal
                        )
                        Spacer(Modifier.height(6.dp))
                        uiState.usbDevices.forEach { dev ->
                            KeyValueMonoRow(
                                label = "${dev.knownVendorBrand} (${dev.vendorHex}:${dev.productHex})",
                                value = dev.recommendedDriver
                            )
                        }
                    }
                }
            }

            items(drivers, key = { it.id }) { driver ->
                PrecisionCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(driver.vendorName, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                        Spacer(Modifier.width(8.dp))
                        StatusPill(
                            text = "VID ${driver.vendorIdHex}",
                            containerColor = CyanContainer,
                            contentColor = CyanOnContainer
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    KeyValueMonoRow("Package officiel", driver.officialPackageName, CyanPrimary)
                    KeyValueMonoRow("Protocole / SoC", driver.chipsetOrProtocol)
                    KeyValueMonoRow("Modes supportés", driver.supportedModes, EmeraldSignal)
                    Spacer(Modifier.height(8.dp))
                    driver.installStepsFr.forEachIndexed { idx, step ->
                        Text(
                            text = "${idx + 1}. $step",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 2.dp)
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = { onLogDriverLookup(driver.officialPackageName, driver.vendorIdHex) },
                        modifier = Modifier.testTag("driver_log_${driver.id}")
                    ) {
                        Text("Journaliser vérification pilote")
                    }
                }
            }
        }
    }
}
