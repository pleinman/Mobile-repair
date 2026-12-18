package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.FileOpen
import androidx.compose.material.icons.outlined.FolderZip
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.FirmwareHistoryEntity
import com.example.domain.DiagnosticReferenceCatalog
import com.example.ui.components.KeyValueMonoRow
import com.example.ui.components.PrecisionCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.CoralContainer
import com.example.ui.theme.CoralError
import com.example.ui.theme.CoralOnContainer
import com.example.ui.theme.CyanContainer
import com.example.ui.theme.CyanOnContainer
import com.example.ui.theme.CyanPrimary
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldOnContainer
import com.example.ui.theme.EmeraldSignal
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.viewmodel.FirmwareHashUiState
import com.example.ui.viewmodel.MainUiState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun FirmwareScreen(
    uiState: MainUiState,
    firmwareHistory: List<FirmwareHistoryEntity>,
    onVerifyFirmwareUri: (android.net.Uri) -> Unit,
    onExpectedShaChanged: (String) -> Unit
) {
    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            onVerifyFirmwareUri(uri)
        }
    }

    val dateFormatter = SimpleDateFormat("dd/MM HH:mm", Locale.FRANCE)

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
                    title = "Vérificateur Firmware SHA-256",
                    subtitle = "Importation sécurisée SAF sans permission stockage étendue",
                    icon = Icons.Outlined.VerifiedUser
                )
            }

            item {
                PrecisionCard(elevated = true) {
                    OutlinedTextField(
                        value = uiState.expectedSha256Input,
                        onValueChange = onExpectedShaChanged,
                        label = { Text("Empreinte SHA-256 officielle attendue (optionnel)") },
                        placeholder = { Text("64 caractères hexadécimaux…") },
                        textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("firmware_expected_sha_input")
                    )
                    Spacer(Modifier.height(12.dp))
                    Button(
                        onClick = { filePickerLauncher.launch(arrayOf("*/*")) },
                        enabled = uiState.firmwareHashState !is FirmwareHashUiState.Computing,
                        colors = ButtonDefaults.buttonColors(containerColor = CyanPrimary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("firmware_pick_file_button")
                    ) {
                        Icon(Icons.Outlined.FileOpen, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Sélectionner un firmware (.zip, .tar, .img, .bin)")
                    }

                    Spacer(Modifier.height(12.dp))

                    when (val hashState = uiState.firmwareHashState) {
                        is FirmwareHashUiState.Idle -> {
                            Text(
                                text = "Le fichier est lu par blocs de 64 Ko pour préserver la mémoire vive.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        is FirmwareHashUiState.Computing -> {
                            Text(
                                text = "Calcul SHA-256 en cours : ${(hashState.progress * 100).toInt()}%",
                                style = MaterialTheme.typography.titleSmall,
                                color = CyanPrimary
                            )
                            Spacer(Modifier.height(6.dp))
                            LinearProgressIndicator(
                                progress = { hashState.progress },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(7.dp)
                                    .clip(RoundedCornerShape(4.dp)),
                                color = CyanPrimary
                            )
                        }
                        is FirmwareHashUiState.Verified -> {
                            PrecisionCard(
                                borderColor = when (hashState.matchesExpected) {
                                    true -> EmeraldSignal
                                    false -> CoralError
                                    null -> CyanPrimary
                                }
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        modifier = Modifier.weight(1f),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = if (hashState.matchesExpected == false) {
                                                Icons.Outlined.ErrorOutline
                                            } else {
                                                Icons.Outlined.CheckCircle
                                            },
                                            contentDescription = null,
                                            tint = if (hashState.matchesExpected == false) CoralError else EmeraldSignal,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            text = hashState.fileName,
                                            style = MaterialTheme.typography.titleSmall,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    StatusPill(
                                        text = when (hashState.matchesExpected) {
                                            true -> "Conforme"
                                            false -> "Invalide"
                                            null -> "Calculé"
                                        },
                                        containerColor = when (hashState.matchesExpected) {
                                            true -> EmeraldContainer
                                            false -> CoralContainer
                                            null -> CyanContainer
                                        },
                                        contentColor = when (hashState.matchesExpected) {
                                            true -> EmeraldOnContainer
                                            false -> CoralOnContainer
                                            null -> CyanOnContainer
                                        }
                                    )
                                }
                                Spacer(Modifier.height(8.dp))
                                KeyValueMonoRow("Taille", formatBytes(hashState.fileSizeBytes))
                                KeyValueMonoRow("SHA-256 calculé", hashState.sha256Hex, CyanPrimary)
                            }
                        }
                        is FirmwareHashUiState.Error -> {
                            Text(
                                text = hashState.messageFr,
                                style = MaterialTheme.typography.bodySmall,
                                color = CoralError
                            )
                        }
                    }
                }
            }

            item {
                SectionHeader(
                    title = "Procédures officielles de restauration",
                    subtitle = "Bonnes pratiques constructeur sans modification non autorisée",
                    icon = Icons.Outlined.FolderZip
                )
            }

            items(DiagnosticReferenceCatalog.brandDiagnosticProfiles, key = { it.id }) { profile ->
                PrecisionCard {
                    Text(profile.brandName, style = MaterialTheme.typography.titleSmall, color = CyanPrimary)
                    Spacer(Modifier.height(4.dp))
                    Text("Outil officiel : ${profile.officialToolName}", style = MaterialTheme.typography.labelMedium)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = profile.officialNotesFr,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (firmwareHistory.isNotEmpty()) {
                item {
                    SectionHeader(
                        title = "Historique des vérifications (${firmwareHistory.size})",
                        subtitle = "Enregistré localement dans SQLite"
                    )
                }
                items(firmwareHistory, key = { it.id }) { item ->
                    PrecisionCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = item.fileName,
                                style = MaterialTheme.typography.titleSmall,
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = dateFormatter.format(Date(item.timestampMillis)),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "SHA-256 : ${item.sha256Hash}",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                            color = CyanPrimary
                        )
                    }
                }
            }
        }
    }
}

private fun formatBytes(bytes: Long): String {
    val mb = bytes / (1024.0 * 1024.0)
    return if (mb >= 1024.0) "%.2f Go".format(mb / 1024.0) else "%.2f Mo".format(mb)
}
