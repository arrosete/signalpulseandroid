package com.example

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.Camera
import androidx.compose.material.icons.filled.CellTower
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.KernelInspectorSheet
import com.example.ui.screens.BluetoothScreen
import com.example.ui.screens.CellularScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.GnssScreen
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.WifiScreen
import com.example.ui.theme.CyanNeon
import com.example.ui.theme.DarkBackground
import com.example.ui.theme.DarkSurface
import com.example.ui.theme.EmeraldSignal
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.viewmodel.NavigationTab
import com.example.ui.viewmodel.SignalScopeViewModel

class MainActivity : ComponentActivity() {
    private val viewModel: SignalScopeViewModel by viewModels()

    @OptIn(ExperimentalMaterial3Api::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            MyApplicationTheme(darkTheme = true) {
                val snackbarHostState = remember { SnackbarHostState() }

                // Request necessary wireless permissions on start
                val permissionLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.RequestMultiplePermissions()
                ) { permissions ->
                    val locationGranted = permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true
                    if (locationGranted) {
                        viewModel.repository.resyncAllAgents()
                        viewModel.repository.triggerWifiScan()
                    }
                }

                LaunchedEffect(Unit) {
                    val permsToRequest = mutableListOf(
                        Manifest.permission.ACCESS_FINE_LOCATION,
                        Manifest.permission.ACCESS_COARSE_LOCATION
                    )
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        permsToRequest.add(Manifest.permission.BLUETOOTH_SCAN)
                        permsToRequest.add(Manifest.permission.BLUETOOTH_CONNECT)
                    }
                    permsToRequest.add(Manifest.permission.READ_PHONE_STATE)
                    permissionLauncher.launch(permsToRequest.toTypedArray())
                }

                // Handle snackbar events from ViewModel
                LaunchedEffect(viewModel) {
                    viewModel.userMessage.collect { msg ->
                        snackbarHostState.showSnackbar(msg)
                    }
                }

                val currentTab by viewModel.currentTab.collectAsState()
                val isDemoMode by viewModel.isDemoMode.collectAsState()
                val wifiState by viewModel.wifiConnection.collectAsState()
                val wifiScanResults by viewModel.filteredWifiAccessPoints.collectAsState()
                val bandDistribution by viewModel.wifiBandDistribution.collectAsState()
                val cellularState by viewModel.cellularState.collectAsState()
                val cellTowers by viewModel.cellTowers.collectAsState()
                val gnssState by viewModel.gnssState.collectAsState()
                val bluetoothState by viewModel.bluetoothState.collectAsState()
                val logs by viewModel.filteredLogs.collectAsState()
                val kernelDiagnostics by viewModel.kernelDiagnostics.collectAsState()
                val showKernelInspector by viewModel.showKernelInspector.collectAsState()

                val wifiSearchQuery by viewModel.wifiSearchQuery.collectAsState()
                val wifiBandFilter by viewModel.wifiBandFilter.collectAsState()
                val historySearchQuery by viewModel.historySearchQuery.collectAsState()
                val historyFilterType by viewModel.historyFilterType.collectAsState()

                // BackHandler: Navigate back to Dashboard if in secondary tab
                BackHandler(enabled = currentTab != NavigationTab.DASHBOARD) {
                    viewModel.setTab(NavigationTab.DASHBOARD)
                }

                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    containerColor = DarkBackground,
                    contentWindowInsets = WindowInsets(0, 0, 0, 0),
                    topBar = {
                        TopAppBar(
                            title = {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(28.dp)
                                            .clip(CircleShape)
                                            .background(CyanNeon.copy(alpha = 0.2f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Sensors,
                                            contentDescription = null,
                                            tint = CyanNeon,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column {
                                        Text(
                                            text = "SignalScope",
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 18.sp,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            letterSpacing = 0.5.sp
                                        )
                                        Text(
                                            text = if (isDemoMode) "SIMULATED TELEMETRY" else "LIVE HARDWARE RF",
                                            fontSize = 9.sp,
                                            fontFamily = FontFamily.Monospace,
                                            color = if (isDemoMode) Color(0xFFF59E0B) else EmeraldSignal,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            },
                            actions = {
                                IconButton(
                                    onClick = { viewModel.openKernelInspector() },
                                    modifier = Modifier.testTag("topbar_kernel_inspector_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Memory,
                                        contentDescription = "Open Kernel Inspector",
                                        tint = if (kernelDiagnostics.isPaused) Color(0xFFF59E0B) else EmeraldSignal
                                    )
                                }
                                IconButton(
                                    onClick = { viewModel.takeSnapshot() },
                                    modifier = Modifier.testTag("topbar_snapshot_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Camera,
                                        contentDescription = "Take Snapshot",
                                        tint = CyanNeon
                                    )
                                }
                            },
                            colors = TopAppBarDefaults.topAppBarColors(
                                containerColor = DarkSurface
                            )
                        )
                    },
                    bottomBar = {
                        NavigationBar(
                            containerColor = DarkSurface,
                            modifier = Modifier.testTag("bottom_nav_bar")
                        ) {
                            NavigationTab.entries.forEach { tab ->
                                val selected = currentTab == tab
                                val icon = when (tab) {
                                    NavigationTab.DASHBOARD -> Icons.Default.Dashboard
                                    NavigationTab.WIFI -> Icons.Default.Wifi
                                    NavigationTab.CELLULAR -> Icons.Default.CellTower
                                    NavigationTab.GNSS -> Icons.Default.Public
                                    NavigationTab.BLUETOOTH -> Icons.Default.Bluetooth
                                    NavigationTab.HISTORY -> Icons.Default.History
                                }
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { viewModel.setTab(tab) },
                                    icon = {
                                        Icon(
                                            imageVector = icon,
                                            contentDescription = tab.label,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = when (tab) {
                                                NavigationTab.DASHBOARD -> "Dash"
                                                NavigationTab.WIFI -> "Wi-Fi"
                                                NavigationTab.CELLULAR -> "Cell"
                                                NavigationTab.GNSS -> "GNSS"
                                                NavigationTab.BLUETOOTH -> "BT"
                                                NavigationTab.HISTORY -> "Logs"
                                            },
                                            fontSize = 10.sp,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                                        )
                                    },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = Color(0xFF003549),
                                        selectedTextColor = CyanNeon,
                                        indicatorColor = CyanNeon,
                                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                    ),
                                    modifier = Modifier.testTag("nav_tab_${tab.name.lowercase()}")
                                )
                            }
                        }
                    },
                    snackbarHost = { SnackbarHost(snackbarHostState) }
                ) { innerPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        when (currentTab) {
                            NavigationTab.DASHBOARD -> DashboardScreen(
                                wifiState = wifiState,
                                topWifiAp = wifiScanResults.firstOrNull(),
                                cellularState = cellularState,
                                gnssState = gnssState,
                                bluetoothState = bluetoothState,
                                onNavigateTab = { viewModel.setTab(it) },
                                onTakeSnapshot = { viewModel.takeSnapshot() },
                                onToggleDemoMode = { viewModel.toggleDemoMode() },
                                isDemoMode = isDemoMode,
                                kernelDiagnostics = kernelDiagnostics,
                                onOpenKernelInspector = { viewModel.openKernelInspector() }
                            )
                            NavigationTab.WIFI -> WifiScreen(
                                connectionState = wifiState,
                                accessPoints = wifiScanResults,
                                bandDistribution = bandDistribution,
                                searchQuery = wifiSearchQuery,
                                onSearchQueryChange = { viewModel.wifiSearchQuery.value = it },
                                bandFilter = wifiBandFilter,
                                onBandFilterChange = { viewModel.wifiBandFilter.value = it },
                                onTriggerScan = { viewModel.triggerWifiScan() }
                            )
                            NavigationTab.CELLULAR -> CellularScreen(
                                cellularState = cellularState,
                                cellTowers = cellTowers,
                                onRefresh = { viewModel.repository.refreshCellular() },
                                onUpdateCarrierConfig = { msg, transform ->
                                    viewModel.updateCellularCarrierConfig(msg, transform)
                                },
                                onResetCarrierConfig = { viewModel.resetCellularCarrierConfig() }
                            )
                            NavigationTab.GNSS -> GnssScreen(
                                gnssState = gnssState,
                                onToggleConstellation = { viewModel.toggleGnssConstellation(it) },
                                onEnableAllConstellations = { viewModel.enableAllGnssConstellations() },
                                onResetDefaultConstellations = { viewModel.resetDefaultGnssConstellations() },
                                onRefreshGnss = { viewModel.refreshGnssReceiver() },
                                onColdStartGnss = { viewModel.coldStartGnssReceiver() },
                                onSetFullTracking = { viewModel.setGnssFullTracking(it) },
                                onTogglePauseDebugLog = { viewModel.setGnssDebugLogPaused(it) },
                                onClearDebugLog = { viewModel.clearGnssDebugLog() }
                            )
                            NavigationTab.BLUETOOTH -> BluetoothScreen(
                                bluetoothState = bluetoothState,
                                onToggleScan = { viewModel.toggleBluetoothScan() }
                            )
                            NavigationTab.HISTORY -> HistoryScreen(
                                logs = logs,
                                selectedTypeFilter = historyFilterType,
                                onFilterChange = { viewModel.historyFilterType.value = it },
                                searchQuery = historySearchQuery,
                                onSearchQueryChange = { viewModel.historySearchQuery.value = it },
                                onDeleteLog = { viewModel.deleteLog(it) },
                                onClearAll = { viewModel.clearHistory() },
                                onExportCsv = { viewModel.exportLogsToCsv() }
                            )
                        }
                    }
                }

                if (showKernelInspector) {
                    KernelInspectorSheet(
                        diagnostics = kernelDiagnostics,
                        onDismiss = { viewModel.closeKernelInspector() },
                        onTogglePause = { viewModel.toggleKernelPaused() },
                        onStepOnce = { viewModel.stepKernelOnce() },
                        onResyncAll = { viewModel.resyncAllAgents() },
                        onClearTransitions = { viewModel.clearKernelTransitions() },
                        onClearFaults = { viewModel.clearKernelFaults() }
                    )
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.repository.resyncAllAgents()
    }
}
