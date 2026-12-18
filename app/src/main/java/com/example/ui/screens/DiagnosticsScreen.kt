package com.example.ui.screens

import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.Sensors
import androidx.compose.material.icons.outlined.Vibration
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.local.DiagnosticSessionEntity
import com.example.domain.DiagnosticReferenceCatalog
import com.example.ui.components.KeyValueMonoRow
import com.example.ui.components.PrecisionCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.CoralContainer
import com.example.ui.theme.CoralOnContainer
import com.example.ui.theme.CyanPrimary
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldOnContainer
import com.example.ui.theme.EmeraldSignal
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.viewmodel.MainUiState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun DiagnosticsScreen(
    uiState: MainUiState,
    diagnosticSessions: List<DiagnosticSessionEntity>,
    onToggleLiveSensors: () -> Unit,
    onTriggerVibrationTest: () -> Unit,
    onSaveBrandSession: (brandName: String, checkedCount: Int, totalCount: Int) -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("Tests Matériels", "Constructeurs")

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
                    modifier = Modifier.testTag("diag_tab_$index")
                )
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 840.dp)
        ) {
            when (selectedTab) {
                0 -> HardwareSensorsTab(
                    uiState = uiState,
                    onToggleLiveSensors = onToggleLiveSensors,
                    onTriggerVibrationTest = onTriggerVibrationTest
                )
                1 -> BrandDiagnosticsTab(
                    diagnosticSessions = diagnosticSessions,
                    onSaveBrandSession = onSaveBrandSession
                )
            }
        }
    }
}

@Composable
private fun HardwareSensorsTab(
    uiState: MainUiState,
    onToggleLiveSensors: () -> Unit,
    onTriggerVibrationTest: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionHeader(
                title = "Capteurs et actionneurs en direct",
                subtitle = "Mesures réelles via Android SensorManager & Vibrator",
                icon = Icons.Outlined.Sensors
            )
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onToggleLiveSensors,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (uiState.isSensorLiveActive) EmeraldSignal else CyanPrimary
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("diag_toggle_sensors_button")
                ) {
                    Icon(Icons.Outlined.Sensors, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (uiState.isSensorLiveActive) "Arrêter lecture" else "Lire capteurs")
                }
                OutlinedButton(
                    onClick = onTriggerVibrationTest,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("diag_vibration_button")
                ) {
                    Icon(Icons.Outlined.Vibration, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Tester vibreur")
                }
            }
        }

        items(uiState.sensorReadings, key = { it.type }) { sensor ->
            PrecisionCard(elevated = sensor.isAvailable) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(sensor.categoryLabel, style = MaterialTheme.typography.titleSmall)
                    StatusPill(
                        text = if (sensor.isAvailable) "Disponible" else "Absent",
                        containerColor = if (sensor.isAvailable) EmeraldContainer else CoralContainer,
                        contentColor = if (sensor.isAvailable) EmeraldOnContainer else CoralOnContainer
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "${sensor.name} (${sensor.vendor})",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = sensor.liveValues,
                    style = MaterialTheme.typography.bodyMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                    color = if (sensor.isAvailable) CyanPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun BrandDiagnosticsTab(
    diagnosticSessions: List<DiagnosticSessionEntity>,
    onSaveBrandSession: (brandName: String, checkedCount: Int, totalCount: Int) -> Unit
) {
    val profiles = DiagnosticReferenceCatalog.brandDiagnosticProfiles
    var selectedBrandIndex by remember { mutableIntStateOf(0) }
    val activeProfile = profiles[selectedBrandIndex]
    val checkedStates = remember { mutableStateMapOf<String, Boolean>() }
    val dateFormatter = SimpleDateFormat("dd/MM HH:mm", Locale.FRANCE)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionHeader(
                title = "Diagnostics par constructeur",
                subtitle = "Samsung • Xiaomi • OPPO • TECNO / Infinix",
                icon = Icons.Outlined.PhoneAndroid
            )
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                profiles.forEachIndexed { idx, profile ->
                    FilterChip(
                        selected = selectedBrandIndex == idx,
                        onClick = { selectedBrandIndex = idx },
                        label = { Text(profile.brandName.substringBefore(" ")) },
                        modifier = Modifier.testTag("brand_chip_${profile.id}")
                    )
                }
            }
        }

        item {
            PrecisionCard(elevated = true) {
                Text(activeProfile.brandName, style = MaterialTheme.typography.titleMedium, color = CyanPrimary)
                Text(
                    text = activeProfile.subtitleFr,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(10.dp))
                KeyValueMonoRow("Combinaison Recovery", activeProfile.recoveryComboFr)
                KeyValueMonoRow("Download / Fastboot", activeProfile.downloadOrFastbootComboFr)
                KeyValueMonoRow("Outil officiel", activeProfile.officialToolName, EmeraldSignal)
                Spacer(Modifier.height(8.dp))
                Text(
                    text = activeProfile.officialNotesFr,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        item {
            PrecisionCard {
                Text("Liste de contrôle technique", style = MaterialTheme.typography.titleSmall)
                Spacer(Modifier.height(8.dp))
                activeProfile.checklistItems.forEachIndexed { index, itemText ->
                    val key = "${activeProfile.id}_$index"
                    val isChecked = checkedStates[key] == true
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { checkedStates[key] = !isChecked }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = isChecked,
                            onCheckedChange = { checkedStates[key] = it }
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(itemText, style = MaterialTheme.typography.bodyMedium)
                    }
                }
                Spacer(Modifier.height(10.dp))
                val checkedCount = activeProfile.checklistItems.indices.count { idx ->
                    checkedStates["${activeProfile.id}_$idx"] == true
                }
                Button(
                    onClick = {
                        onSaveBrandSession(
                            activeProfile.brandName,
                            checkedCount,
                            activeProfile.checklistItems.size
                        )
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldSignal),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("save_brand_diag_button")
                ) {
                    Icon(Icons.Outlined.CheckCircle, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Enregistrer session ($checkedCount/${activeProfile.checklistItems.size})")
                }
            }
        }

        if (diagnosticSessions.isNotEmpty()) {
            item {
                SectionHeader(
                    title = "Sessions enregistrées (${diagnosticSessions.size})",
                    subtitle = "Sauvegardées hors ligne dans SQLite"
                )
            }
            items(diagnosticSessions.take(6), key = { it.id }) { session ->
                PrecisionCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(session.profileName, style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = dateFormatter.format(Date(session.timestampMillis)),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = session.summary,
                        style = MaterialTheme.typography.bodySmall,
                        color = EmeraldSignal
                    )
                }
            }
        }
    }
}
