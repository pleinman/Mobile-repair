package com.example.ui

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.Sensors
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Usb
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.R
import com.example.data.remote.CloudSyncRepository
import com.example.ui.auth.authStateFlow
import com.example.ui.auth.signOutFromFirebase
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.DeviceManagerScreen
import com.example.ui.screens.DiagnosticsScreen
import com.example.ui.screens.DriversScreen
import com.example.ui.screens.FirmwareScreen
import com.example.ui.screens.LogsScreen
import com.example.ui.screens.SettingsAboutScreen
import com.example.ui.screens.ToolsScreen
import com.example.ui.theme.CarbonSurface
import com.example.ui.theme.CyanContainer
import com.example.ui.theme.CyanPrimary
import com.example.ui.theme.ObsidianBackground
import com.example.ui.viewmodel.MainViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

object AppRoutes {
    const val DASHBOARD = "dashboard"
    const val DEVICE = "device"
    const val TOOLS = "tools"
    const val FIRMWARE = "firmware"
    const val LOGS = "logs"
    const val DIAGNOSTICS = "diagnostics"
    const val DRIVERS = "drivers"
    const val SETTINGS = "settings"
}

private data class NavTabItem(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private val primaryTabs = listOf(
    NavTabItem(AppRoutes.DASHBOARD, "Tableau", Icons.Filled.Dashboard, Icons.Outlined.Dashboard),
    NavTabItem(AppRoutes.DEVICE, "Appareil", Icons.Filled.PhoneAndroid, Icons.Outlined.PhoneAndroid),
    NavTabItem(AppRoutes.TOOLS, "Outils", Icons.Filled.Build, Icons.Outlined.Build),
    NavTabItem(AppRoutes.FIRMWARE, "Firmware", Icons.Filled.VerifiedUser, Icons.Outlined.VerifiedUser),
    NavTabItem(AppRoutes.LOGS, "Journaux", Icons.Filled.Description, Icons.Outlined.Description)
)

@Composable
fun MobileRepairRoot(auth: FirebaseAuth = Firebase.auth) {
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
    var useOfflineMode by remember { mutableStateOf(false) }
    val user = currentUser

    if (user == null && !useOfflineMode) {
        AuthScreen(
            onAuthSuccess = { useOfflineMode = false },
            onContinueOffline = { useOfflineMode = true }
        )
    } else if (user != null) {
        key(user.uid) {
            MobileRepairApp(
                currentUserId = user.uid,
                userEmail = user.email.orEmpty(),
                onRequestSignIn = {}
            )
        }
    } else {
        key("offline_local") {
            MobileRepairApp(
                currentUserId = null,
                userEmail = "",
                onRequestSignIn = { useOfflineMode = false }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MobileRepairApp(
    currentUserId: String?,
    userEmail: String,
    onRequestSignIn: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: MainViewModel = viewModel(
        key = currentUserId ?: "offline_local",
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val cloudRepo = if (!currentUserId.isNullOrBlank()) {
                    val databaseId = app.getString(R.string.firestore_database_id)
                    CloudSyncRepository(FirebaseFirestore.getInstance(databaseId))
                } else {
                    null
                }
                MainViewModel(
                    appContext = app.applicationContext,
                    cloudRepository = cloudRepo,
                    currentUserId = currentUserId
                )
            }
        }
    )

    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: AppRoutes.DASHBOARD

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val logs by viewModel.operationLogs.collectAsStateWithLifecycle()
    val firmwareHistory by viewModel.firmwareHistory.collectAsStateWithLifecycle()
    val diagnosticSessions by viewModel.diagnosticSessions.collectAsStateWithLifecycle()
    val preferences by viewModel.appPreferences.collectAsStateWithLifecycle()
    val cloudLogsState by viewModel.cloudLogsState.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(uiState.snackbarMessage) {
        val msg = uiState.snackbarMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearSnackbar()
        }
    }

    val isSecondaryScreen = currentRoute in setOf(
        AppRoutes.DIAGNOSTICS,
        AppRoutes.DRIVERS,
        AppRoutes.SETTINGS
    )

    val topBarTitle = when (currentRoute) {
        AppRoutes.DASHBOARD -> "MobileRepair Pro"
        AppRoutes.DEVICE -> "Appareil & USB OTG"
        AppRoutes.TOOLS -> "Outils ADB & Fastboot"
        AppRoutes.FIRMWARE -> "Gestionnaire Firmware"
        AppRoutes.LOGS -> "Journaux d'opérations"
        AppRoutes.DIAGNOSTICS -> "Diagnostics & Marques"
        AppRoutes.DRIVERS -> "Pilotes USB officiels"
        AppRoutes.SETTINGS -> "Paramètres & À propos"
        else -> "MobileRepair Pro"
    }

    fun navigateToRoute(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = ObsidianBackground,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            topBar = {
                TopAppBar(
                    title = {
                        Text(
                            text = topBarTitle,
                            style = MaterialTheme.typography.titleLarge
                        )
                    },
                    navigationIcon = {
                        if (isSecondaryScreen) {
                            IconButton(
                                onClick = { navController.popBackStack() },
                                modifier = Modifier.testTag("topbar_back_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = "Retour"
                                )
                            }
                        }
                    },
                    actions = {
                        IconButton(
                            onClick = { navigateToRoute(AppRoutes.DIAGNOSTICS) },
                            modifier = Modifier.testTag("topbar_diagnostics_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Sensors,
                                contentDescription = "Diagnostics matériels et constructeurs",
                                tint = if (currentRoute == AppRoutes.DIAGNOSTICS) CyanPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(
                            onClick = { navigateToRoute(AppRoutes.DRIVERS) },
                            modifier = Modifier.testTag("topbar_drivers_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Usb,
                                contentDescription = "Gestionnaire de pilotes USB",
                                tint = if (currentRoute == AppRoutes.DRIVERS) CyanPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(
                            onClick = { navigateToRoute(AppRoutes.SETTINGS) },
                            modifier = Modifier.testTag("topbar_settings_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Settings,
                                contentDescription = "Paramètres et À propos",
                                tint = if (currentRoute == AppRoutes.SETTINGS) CyanPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = CarbonSurface,
                        titleContentColor = MaterialTheme.colorScheme.onSurface
                    )
                )
            },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        containerColor = CarbonSurface,
                        windowInsets = WindowInsets(0, 0, 0, 0)
                    ) {
                        primaryTabs.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateToRoute(tab.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label, maxLines = 1) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = CyanPrimary,
                                    selectedTextColor = CyanPrimary,
                                    indicatorColor = CyanContainer
                                ),
                                modifier = Modifier.testTag("nav_${tab.route}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail(containerColor = CarbonSurface) {
                        primaryTabs.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateToRoute(tab.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = CyanPrimary,
                                    selectedTextColor = CyanPrimary,
                                    indicatorColor = CyanContainer
                                ),
                                modifier = Modifier.testTag("rail_${tab.route}")
                            )
                        }
                    }
                }

                NavHost(
                    navController = navController,
                    startDestination = AppRoutes.DASHBOARD,
                    modifier = Modifier.fillMaxSize()
                ) {
                    composable(AppRoutes.DASHBOARD) {
                        DashboardScreen(
                            uiState = uiState,
                            recentLogs = logs,
                            compactCards = preferences.compactTelemetryCards,
                            onRefreshScan = viewModel::refreshDeviceScan,
                            onNavigateToRoute = { route -> navigateToRoute(route) }
                        )
                    }
                    composable(AppRoutes.DEVICE) {
                        DeviceManagerScreen(
                            uiState = uiState,
                            defaultShowSystemApps = preferences.showSystemAppsByDefault,
                            onRefreshDevice = viewModel::refreshDeviceScan,
                            onScanUsbOtg = viewModel::scanUsbOtg
                        )
                    }
                    composable(AppRoutes.TOOLS) {
                        ToolsScreen(
                            uiState = uiState,
                            onCommandInputChanged = viewModel::updateCommandInput,
                            onValidateCommand = viewModel::validateAndPrepareCommand,
                            onConfirmSensitiveCommand = { viewModel.confirmSensitiveCommand() },
                            onDismissConfirmation = viewModel::dismissCommandConfirmation,
                            onNotifyCopied = viewModel::notifyMessage
                        )
                    }
                    composable(AppRoutes.FIRMWARE) {
                        FirmwareScreen(
                            uiState = uiState,
                            firmwareHistory = firmwareHistory,
                            onVerifyFirmwareUri = viewModel::computeFirmwareSha256,
                            onExpectedShaChanged = viewModel::updateExpectedSha256
                        )
                    }
                    composable(AppRoutes.LOGS) {
                        LogsScreen(
                            logs = logs,
                            onShareLogs = viewModel::shareLogsReport,
                            onExportLogsToUri = viewModel::exportLogsToUri
                        )
                    }
                    composable(AppRoutes.DIAGNOSTICS) {
                        DiagnosticsScreen(
                            uiState = uiState,
                            diagnosticSessions = diagnosticSessions,
                            onToggleLiveSensors = viewModel::toggleLiveSensors,
                            onTriggerVibrationTest = viewModel::triggerVibrationTest,
                            onSaveBrandSession = viewModel::saveBrandDiagnosticSession
                        )
                    }
                    composable(AppRoutes.DRIVERS) {
                        DriversScreen(
                            uiState = uiState,
                            onLogDriverLookup = viewModel::logDriverLookup
                        )
                    }
                    composable(AppRoutes.SETTINGS) {
                        SettingsAboutScreen(
                            userEmail = userEmail,
                            userId = currentUserId,
                            cloudLogsState = cloudLogsState,
                            preferences = preferences,
                            onAutoLogScansChanged = viewModel::setAutoLogScans,
                            onRequireConfirmationChanged = viewModel::setRequireConfirmation,
                            onShowSystemAppsChanged = viewModel::setShowSystemApps,
                            onCompactCardsChanged = viewModel::setCompactCards,
                            onClearAllHistory = viewModel::clearAllHistory,
                            onSignOut = {
                                signOutFromFirebase(
                                    credentialManager = credentialManager,
                                    scope = scope
                                )
                            },
                            onRequestSignIn = onRequestSignIn
                        )
                    }
                }
            }
        }
    }
}
