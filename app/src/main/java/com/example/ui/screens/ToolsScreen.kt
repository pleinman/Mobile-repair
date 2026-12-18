package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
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
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.GppBad
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.SettingsSystemDaydream
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.core.security.CommandValidationResult
import com.example.domain.DiagnosticReferenceCatalog
import com.example.ui.components.KeyValueMonoRow
import com.example.ui.components.PrecisionCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.SecurityConfirmationDialog
import com.example.ui.components.StatusPill
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberOnContainer
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CoralContainer
import com.example.ui.theme.CoralError
import com.example.ui.theme.CoralOnContainer
import com.example.ui.theme.CyanPrimary
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldOnContainer
import com.example.ui.theme.EmeraldSignal
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.viewmodel.MainUiState

@Composable
fun ToolsScreen(
    uiState: MainUiState,
    onCommandInputChanged: (String) -> Unit,
    onValidateCommand: (String) -> Unit,
    onConfirmSensitiveCommand: () -> Unit,
    onDismissConfirmation: () -> Unit,
    onNotifyCopied: (String) -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("ADB Tools", "Fastboot Tools", "Propriétés")
    val context = LocalContext.current

    uiState.pendingConfirmationCommand?.let { pendingCmd ->
        SecurityConfirmationDialog(
            title = "Confirmation d'action sensible",
            message = "La commande suivante modifie l'état de démarrage de l'appareil cible :\n\n$pendingCmd\n\nSouhaitez-vous valider et préparer cette commande ?",
            confirmLabel = "Confirmer",
            isDestructive = false,
            onConfirm = onConfirmSensitiveCommand,
            onDismiss = onDismissConfirmation
        )
    }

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
                    modifier = Modifier.testTag("tools_tab_$index")
                )
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 840.dp)
        ) {
            when (selectedTab) {
                0 -> CommandWorkbenchTab(
                    toolFilter = "ADB",
                    uiState = uiState,
                    onCommandInputChanged = onCommandInputChanged,
                    onValidateCommand = onValidateCommand,
                    onCopy = { cmd ->
                        copyToClipboard(context, cmd)
                        onNotifyCopied("Commande copiée : $cmd")
                    }
                )
                1 -> CommandWorkbenchTab(
                    toolFilter = "FASTBOOT",
                    uiState = uiState,
                    onCommandInputChanged = onCommandInputChanged,
                    onValidateCommand = onValidateCommand,
                    onCopy = { cmd ->
                        copyToClipboard(context, cmd)
                        onNotifyCopied("Commande copiée : $cmd")
                    }
                )
                2 -> SystemPropertiesTab(uiState = uiState)
            }
        }
    }
}

@Composable
private fun CommandWorkbenchTab(
    toolFilter: String,
    uiState: MainUiState,
    onCommandInputChanged: (String) -> Unit,
    onValidateCommand: (String) -> Unit,
    onCopy: (String) -> Unit
) {
    val presets = remember(toolFilter) {
        DiagnosticReferenceCatalog.adbFastbootPresets.filter { it.toolType == toolFilter }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionHeader(
                title = if (toolFilter == "ADB") "Validateur & Console ADB" else "Validateur & Console Fastboot",
                subtitle = "Contrôle OWASP par liste blanche (sans exécution non autorisée)",
                icon = Icons.Outlined.Terminal
            )
            Spacer(Modifier.height(8.dp))
            PrecisionCard(elevated = true) {
                OutlinedTextField(
                    value = uiState.commandInput,
                    onValueChange = onCommandInputChanged,
                    label = { Text("Commande à valider ou préparer") },
                    textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("command_workbench_input")
                )
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { onValidateCommand(uiState.commandInput) },
                        colors = ButtonDefaults.buttonColors(containerColor = CyanPrimary),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("command_validate_button")
                    ) {
                        Icon(Icons.Outlined.PlayArrow, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Valider OWASP")
                    }
                    OutlinedButton(
                        onClick = { onCopy(uiState.commandInput) },
                        modifier = Modifier.testTag("command_copy_button")
                    ) {
                        Icon(Icons.Outlined.ContentCopy, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Copier")
                    }
                }

                uiState.commandValidation?.let { res ->
                    Spacer(Modifier.height(12.dp))
                    when (res) {
                        is CommandValidationResult.AllowedReadOnly -> {
                            PrecisionCard(borderColor = EmeraldSignal) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Outlined.CheckCircle, null, tint = EmeraldSignal, modifier = Modifier.size(20.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text("Autorisée", style = MaterialTheme.typography.titleSmall, color = EmeraldSignal)
                                }
                                Spacer(Modifier.height(4.dp))
                                Text(res.summaryFr, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                        is CommandValidationResult.RequiresConfirmation -> {
                            PrecisionCard(borderColor = AmberWarning) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Outlined.WarningAmber, null, tint = AmberWarning, modifier = Modifier.size(20.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text("Confirmation requise", style = MaterialTheme.typography.titleSmall, color = AmberWarning)
                                }
                                Spacer(Modifier.height(4.dp))
                                Text(res.warningFr, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                        is CommandValidationResult.Blocked -> {
                            PrecisionCard(borderColor = CoralError) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Outlined.GppBad, null, tint = CoralError, modifier = Modifier.size(20.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text("Bloquée par sécurité", style = MaterialTheme.typography.titleSmall, color = CoralError)
                                }
                                Spacer(Modifier.height(4.dp))
                                Text(res.reasonFr, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }
        }

        item {
            SectionHeader(
                title = "Commandes standards vérifiées",
                subtitle = "Appuyez pour charger dans le validateur"
            )
        }

        items(presets, key = { it.id }) { preset ->
            PrecisionCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = preset.titleFr,
                                style = MaterialTheme.typography.titleSmall,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            Spacer(Modifier.width(8.dp))
                            StatusPill(
                                text = if (preset.isSensitive) "Sensible" else "Lecture",
                                containerColor = if (preset.isSensitive) AmberContainer else EmeraldContainer,
                                contentColor = if (preset.isSensitive) AmberOnContainer else EmeraldOnContainer
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = preset.command,
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                            color = CyanPrimary
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = preset.descriptionFr,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = { onValidateCommand(preset.command) },
                        modifier = Modifier.testTag("preset_${preset.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.PlayArrow,
                            contentDescription = "Tester ${preset.titleFr}",
                            tint = CyanPrimary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SystemPropertiesTab(uiState: MainUiState) {
    var filterQuery by remember { mutableStateOf("") }
    val filteredProps = remember(uiState.systemProperties, filterQuery) {
        uiState.systemProperties.filter {
            filterQuery.isBlank() ||
                it.key.contains(filterQuery, ignoreCase = true) ||
                it.value.contains(filterQuery, ignoreCase = true)
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            SectionHeader(
                title = "Propriétés Android autorisées",
                subtitle = "Lecture locale Build & getprop sans privilèges root",
                icon = Icons.Outlined.SettingsSystemDaydream
            )
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = filterQuery,
                onValueChange = { filterQuery = it },
                label = { Text("Filtrer une propriété (ex: ro.build, usb)…") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("props_filter_input")
            )
        }

        items(filteredProps, key = { it.key }) { prop ->
            PrecisionCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = prop.group,
                        style = MaterialTheme.typography.labelMedium,
                        color = CyanPrimary
                    )
                }
                KeyValueMonoRow(label = prop.key, value = prop.value)
            }
        }
    }
}

private fun copyToClipboard(context: Context, text: String) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    cm.setPrimaryClip(ClipData.newPlainText("MobileRepair Pro", text))
}
