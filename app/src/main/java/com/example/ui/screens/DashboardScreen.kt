package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.BatteryChargingFull
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Sensors
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material.icons.outlined.Usb
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.OperationLogEntity
import com.example.ui.components.OperationStatusBadge
import com.example.ui.components.PrecisionCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.TelemetryStatTile
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberOnContainer
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CyanContainer
import com.example.ui.theme.CyanOnContainer
import com.example.ui.theme.CyanPrimary
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldOnContainer
import com.example.ui.theme.EmeraldSignal
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.ObsidianBackground
import com.example.ui.viewmodel.MainUiState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun DashboardScreen(
    uiState: MainUiState,
    recentLogs: List<OperationLogEntity>,
    compactCards: Boolean,
    onRefreshScan: () -> Unit,
    onNavigateToRoute: (String) -> Unit
) {
    val telemetry = uiState.telemetry
    val timeFormat = SimpleDateFormat("HH:mm:ss", Locale.FRANCE)

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 840.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                // Hero Banner Card with generated schematic artwork
                PrecisionCard(elevated = false) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(148.dp)
                            .clip(RoundedCornerShape(12.dp))
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_diagnostic_hero),
                            contentDescription = "Schéma matériel MobileRepair Pro",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(
                                            Color.Transparent,
                                            ObsidianBackground.copy(alpha = 0.92f)
                                        )
                                    )
                                )
                        )
                        Column(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(14.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                StatusPill(
                                    text = "HORS LIGNE • OWASP",
                                    containerColor = EmeraldContainer,
                                    contentColor = EmeraldOnContainer
                                )
                                StatusPill(
                                    text = if (uiState.usbDevices.isEmpty()) "USB OTG : Prêt" else "USB OTG : ${uiState.usbDevices.size} actif",
                                    containerColor = if (uiState.usbDevices.isEmpty()) CyanContainer else EmeraldContainer,
                                    contentColor = if (uiState.usbDevices.isEmpty()) CyanOnContainer else EmeraldOnContainer
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = if (telemetry != null) "${telemetry.manufacturer} ${telemetry.model}" else "Analyse en cours…",
                                style = MaterialTheme.typography.headlineSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = if (telemetry != null) {
                                    "Android ${telemetry.androidVersion} (API ${telemetry.sdkInt}) • Correctif ${telemetry.securityPatch}"
                                } else {
                                    "Collecte des propriétés système autorisées"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Plateforme : ${telemetry?.hardware ?: "—"} (${telemetry?.supportedAbis ?: "—"})",
                                style = MaterialTheme.typography.labelSmall,
                                color = CyanPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Réseau : ${telemetry?.networkStatusLabel ?: "—"} • ${telemetry?.sensorCount ?: 0} capteurs",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = onRefreshScan,
                            enabled = !uiState.isScanningDevice,
                            colors = ButtonDefaults.buttonColors(containerColor = CyanPrimary),
                            modifier = Modifier.testTag("dashboard_refresh_button")
                        ) {
                            if (uiState.isScanningDevice) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Outlined.Refresh,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Scanner")
                        }
                    }
                }
            }

            if (telemetry != null) {
                item {
                    val storagePct = if (telemetry.storageTotalBytes > 0) {
                        (telemetry.storageUsedBytes.toFloat() / telemetry.storageTotalBytes.toFloat()).coerceIn(0f, 1f)
                    } else 0f
                    val ramUsed = (telemetry.ramTotalBytes - telemetry.ramAvailBytes).coerceAtLeast(0L)
                    val ramPct = if (telemetry.ramTotalBytes > 0) {
                        (ramUsed.toFloat() / telemetry.ramTotalBytes.toFloat()).coerceIn(0f, 1f)
                    } else 0f

                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            TelemetryStatTile(
                                title = "Batterie",
                                value = "${telemetry.batteryLevel}%",
                                detail = "${telemetry.batteryTempCelsius}°C • ${telemetry.batteryHealthLabel}",
                                icon = Icons.Outlined.BatteryChargingFull,
                                accentColor = if (telemetry.batteryLevel >= 25) EmeraldSignal else AmberWarning,
                                modifier = Modifier.weight(1f)
                            )
                            TelemetryStatTile(
                                title = "USB OTG",
                                value = "${uiState.usbDevices.size}",
                                detail = if (telemetry.usbHostSupported) "Hôte OTG supporté" else "Hôte non supporté",
                                icon = Icons.Outlined.Usb,
                                accentColor = CyanPrimary,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        if (!compactCards) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                PrecisionCard(modifier = Modifier.weight(1f), elevated = true) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Outlined.Storage, null, tint = CyanPrimary, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(8.dp))
                                        Text("Stockage interne", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Spacer(Modifier.height(6.dp))
                                    Text(
                                        text = "${formatGigabytes(telemetry.storageUsedBytes)} / ${formatGigabytes(telemetry.storageTotalBytes)}",
                                        style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFontFamily)
                                    )
                                    Spacer(Modifier.height(6.dp))
                                    LinearProgressIndicator(
                                        progress = { storagePct },
                                        modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)),
                                        color = CyanPrimary
                                    )
                                }

                                PrecisionCard(modifier = Modifier.weight(1f), elevated = true) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Outlined.Memory, null, tint = EmeraldSignal, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(8.dp))
                                        Text("Mémoire RAM", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Spacer(Modifier.height(6.dp))
                                    Text(
                                        text = "${formatGigabytes(ramUsed)} / ${formatGigabytes(telemetry.ramTotalBytes)}",
                                        style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFontFamily)
                                    )
                                    Spacer(Modifier.height(6.dp))
                                    LinearProgressIndicator(
                                        progress = { ramPct },
                                        modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)),
                                        color = EmeraldSignal
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item {
                SectionHeader(
                    title = "Modules de maintenance",
                    subtitle = "Accès rapide aux outils autorisés",
                    icon = Icons.Outlined.Build
                )
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        QuickModuleTile(
                            title = "Appareil & USB",
                            subtitle = "Télémétrie, OTG, Apps",
                            icon = Icons.Outlined.PhoneAndroid,
                            accent = CyanPrimary,
                            testTag = "tile_device_manager",
                            modifier = Modifier.weight(1f),
                            onClick = { onNavigateToRoute("device") }
                        )
                        QuickModuleTile(
                            title = "ADB & Fastboot",
                            subtitle = "Validateur OWASP",
                            icon = Icons.Outlined.Terminal,
                            accent = EmeraldSignal,
                            testTag = "tile_adb_fastboot",
                            modifier = Modifier.weight(1f),
                            onClick = { onNavigateToRoute("tools") }
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        QuickModuleTile(
                            title = "Firmwares",
                            subtitle = "Calcul SHA-256 SAF",
                            icon = Icons.Outlined.VerifiedUser,
                            accent = CyanPrimary,
                            testTag = "tile_firmware_manager",
                            modifier = Modifier.weight(1f),
                            onClick = { onNavigateToRoute("firmware") }
                        )
                        QuickModuleTile(
                            title = "Diagnostics",
                            subtitle = "Capteurs & Marques",
                            icon = Icons.Outlined.Sensors,
                            accent = AmberWarning,
                            testTag = "tile_diagnostics",
                            modifier = Modifier.weight(1f),
                            onClick = { onNavigateToRoute("diagnostics") }
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        QuickModuleTile(
                            title = "Pilotes USB",
                            subtitle = "VID/PID & guides OEM",
                            icon = Icons.Outlined.Usb,
                            accent = EmeraldSignal,
                            testTag = "tile_drivers",
                            modifier = Modifier.weight(1f),
                            onClick = { onNavigateToRoute("drivers") }
                        )
                        QuickModuleTile(
                            title = "Sécurité & Rég.",
                            subtitle = "Charte & SQLite local",
                            icon = Icons.Outlined.Security,
                            accent = CyanPrimary,
                            testTag = "tile_settings",
                            modifier = Modifier.weight(1f),
                            onClick = { onNavigateToRoute("settings") }
                        )
                    }
                }
            }

            item {
                SectionHeader(
                    title = "Journal récent",
                    subtitle = "Dernières opérations enregistrées hors ligne",
                    trailing = {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = CyanContainer,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("dashboard_view_all_logs")
                                .clickable { onNavigateToRoute("logs") }
                        ) {
                            Text(
                                text = "Tout voir",
                                style = MaterialTheme.typography.labelLarge,
                                color = CyanOnContainer,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                            )
                        }
                    }
                )
            }

            if (recentLogs.isEmpty()) {
                item {
                    PrecisionCard {
                        Text(
                            text = "Aucune opération enregistrée pour le moment.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                items(recentLogs.take(4), key = { it.id }) { log ->
                    PrecisionCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = log.title,
                                style = MaterialTheme.typography.titleSmall,
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.width(8.dp))
                            OperationStatusBadge(log.status)
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = log.details,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = timeFormat.format(Date(log.timestampMillis)),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            item {
                PrecisionCard(borderColor = AmberContainer) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        StatusPill(
                            text = "USAGE ÉTHIQUE",
                            containerColor = AmberContainer,
                            contentColor = AmberOnContainer
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = "Maintenance logicielle autorisée uniquement",
                            style = MaterialTheme.typography.titleSmall
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "MobileRepair Pro respecte les mécanismes de sécurité Android et constructeur. Aucun contournement FRP, MDM ou verrou antivol n'est pris en charge.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun QuickModuleTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    testTag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    PrecisionCard(
        modifier = modifier
            .testTag(testTag)
            .clickable(onClick = onClick),
        elevated = true
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(22.dp)
            )
            Icon(
                imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
        }
        Spacer(Modifier.height(10.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

private fun formatGigabytes(bytes: Long): String {
    val gb = bytes / (1024.0 * 1024.0 * 1024.0)
    return "%.1f Go".format(gb)
}
