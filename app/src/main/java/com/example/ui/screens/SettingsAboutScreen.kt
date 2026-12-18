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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.CloudDone
import androidx.compose.material.icons.outlined.DeleteForever
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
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
import com.example.data.local.AppPreferences
import com.example.data.remote.CloudOperationLog
import com.example.ui.components.KeyValueMonoRow
import com.example.ui.components.PrecisionCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.SecurityConfirmationDialog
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
import com.example.ui.viewmodel.CloudUiState

@Composable
fun SettingsAboutScreen(
    userEmail: String,
    userId: String?,
    cloudLogsState: CloudUiState<List<CloudOperationLog>>,
    preferences: AppPreferences,
    onAutoLogScansChanged: (Boolean) -> Unit,
    onRequireConfirmationChanged: (Boolean) -> Unit,
    onShowSystemAppsChanged: (Boolean) -> Unit,
    onCompactCardsChanged: (Boolean) -> Unit,
    onClearAllHistory: () -> Unit,
    onSignOut: () -> Unit,
    onRequestSignIn: () -> Unit
) {
    var showClearDialog by remember { mutableStateOf(false) }

    if (showClearDialog) {
        SecurityConfirmationDialog(
            title = "Effacer l'historique SQLite ?",
            message = "Cette action supprime définitivement tous les journaux locaux sur l'appareil (les documents synchronisés sur Firestore ne sont pas supprimés).",
            confirmLabel = "Tout effacer",
            isDestructive = true,
            onConfirm = {
                showClearDialog = false
                onClearAllHistory()
            },
            onDismiss = { showClearDialog = false }
        )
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
                    title = "Compte Google & Cloud Firestore",
                    subtitle = "Synchronisation chiffrée isolée par utilisateur",
                    icon = Icons.Outlined.CloudDone
                )
            }

            item {
                PrecisionCard(elevated = true) {
                    val isAuthenticated = !userId.isNullOrBlank()
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isAuthenticated) {
                                    userEmail.ifBlank { "Compte Google connecté" }
                                } else {
                                    "Mode hors ligne local"
                                },
                                style = MaterialTheme.typography.titleSmall
                            )
                            Text(
                                text = if (isAuthenticated) {
                                    "UID : ${userId.orEmpty().take(12)}…"
                                } else {
                                    "SQLite Room uniquement (compatible sans services Google)"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (isAuthenticated) {
                            when (cloudLogsState) {
                                is CloudUiState.Loading -> StatusPill("Synchro…", CyanContainer, CyanOnContainer)
                                is CloudUiState.Success -> StatusPill(
                                    "${cloudLogsState.data.size} cloud",
                                    EmeraldContainer,
                                    EmeraldOnContainer
                                )
                                is CloudUiState.Error -> StatusPill("Erreur cloud", CoralContainer, CoralOnContainer)
                            }
                        } else {
                            StatusPill("Hors ligne", CyanContainer, CyanOnContainer)
                        }
                    }

                    if (isAuthenticated && cloudLogsState is CloudUiState.Error) {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = cloudLogsState.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = CoralError
                        )
                    }

                    Spacer(Modifier.height(12.dp))
                    if (isAuthenticated) {
                        OutlinedButton(
                            onClick = onSignOut,
                            modifier = Modifier.testTag("settings_sign_out_button")
                        ) {
                            Icon(Icons.AutoMirrored.Outlined.Logout, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Se déconnecter")
                        }
                    } else {
                        Button(
                            onClick = onRequestSignIn,
                            colors = ButtonDefaults.buttonColors(containerColor = CyanPrimary),
                            modifier = Modifier.testTag("settings_sign_in_button")
                        ) {
                            Icon(Icons.Outlined.CloudDone, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Connecter un compte Google")
                        }
                    }
                }
            }

            item {
                SectionHeader(
                    title = "Paramètres locaux",
                    subtitle = "Stockés hors ligne sur l'appareil (DataStore)",
                    icon = Icons.Outlined.Settings
                )
            }

            item {
                PrecisionCard(elevated = true) {
                    SettingsToggleRow(
                        title = "Journaliser automatiquement les scans",
                        subtitle = "Enregistre une trace SQLite et Firestore lors de chaque actualisation",
                        checked = preferences.autoLogScans,
                        testTag = "setting_auto_log",
                        onCheckedChange = onAutoLogScansChanged
                    )
                    Spacer(Modifier.height(10.dp))
                    SettingsToggleRow(
                        title = "Confirmation pour commandes sensibles",
                        subtitle = "Affiche une boîte modale avant les commandes de redémarrage",
                        checked = preferences.requireConfirmationForPowerCommands,
                        testTag = "setting_confirm_power",
                        onCheckedChange = onRequireConfirmationChanged
                    )
                    Spacer(Modifier.height(10.dp))
                    SettingsToggleRow(
                        title = "Afficher les paquets système par défaut",
                        subtitle = "Inclut les applications système dans le Gestionnaire d'appareil",
                        checked = preferences.showSystemAppsByDefault,
                        testTag = "setting_system_apps",
                        onCheckedChange = onShowSystemAppsChanged
                    )
                    Spacer(Modifier.height(10.dp))
                    SettingsToggleRow(
                        title = "Tableau de bord compact",
                        subtitle = "Réduit l'affichage des barres mémoire sur l'accueil",
                        checked = preferences.compactTelemetryCards,
                        testTag = "setting_compact_cards",
                        onCheckedChange = onCompactCardsChanged
                    )
                }
            }

            item {
                PrecisionCard(borderColor = CoralError.copy(alpha = 0.5f)) {
                    Text("Cache local SQLite", style = MaterialTheme.typography.titleSmall)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Vous pouvez purger l'historique SQLite local à tout moment sans affecter vos archives Firestore.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(10.dp))
                    Button(
                        onClick = { showClearDialog = true },
                        colors = ButtonDefaults.buttonColors(containerColor = CoralError),
                        modifier = Modifier.testTag("settings_clear_db_button")
                    ) {
                        Icon(Icons.Outlined.DeleteForever, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Vider l'historique local")
                    }
                }
            }

            item {
                SectionHeader(
                    title = "Sécurité OWASP & Charte éthique",
                    subtitle = "Principes intégrés à MobileRepair Pro",
                    icon = Icons.Outlined.Security
                )
            }

            item {
                PrecisionCard {
                    Text("• Authentification Google Sign-In via Jetpack Credential Manager.", style = MaterialTheme.typography.bodySmall)
                    Spacer(Modifier.height(4.dp))
                    Text("• Aucun stockage de mots de passe ni accès inter-utilisateurs.", style = MaterialTheme.typography.bodySmall)
                    Spacer(Modifier.height(4.dp))
                    Text("• Validation stricte par liste blanche des commandes ADB/Fastboot.", style = MaterialTheme.typography.bodySmall)
                    Spacer(Modifier.height(4.dp))
                    Text("• Aucun contournement FRP, MDM, compte Google ou verrou antivol.", style = MaterialTheme.typography.bodySmall)
                    Spacer(Modifier.height(4.dp))
                    Text("• Lecture de firmwares via Storage Access Framework (zéro permission intrusive).", style = MaterialTheme.typography.bodySmall)
                }
            }

            item {
                SectionHeader(
                    title = "À propos",
                    subtitle = "Informations techniques de l'application",
                    icon = Icons.Outlined.Info
                )
            }

            item {
                PrecisionCard {
                    KeyValueMonoRow("Application", "MobileRepair Pro", CyanPrimary)
                    KeyValueMonoRow("Version", "1.1.0 (Android Kotlin / Compose)")
                    KeyValueMonoRow("Persistance", "Room SQLite + Cloud Firestore", EmeraldSignal)
                    KeyValueMonoRow("Licence", "Logiciel indépendant de maintenance autorisée")
                }
            }
        }
    }
}

@Composable
private fun SettingsToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    testTag: String,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(Modifier.width(12.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag)
        )
    }
}
