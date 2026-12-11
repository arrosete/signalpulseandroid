package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.Camera
import androidx.compose.material.icons.filled.CellTower
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.kernel.KernelDiagnosticsSnapshot
import com.example.data.model.BluetoothState
import com.example.data.model.CellularConnectionState
import com.example.data.model.GnssConnectionState
import com.example.data.model.WifiAccessPoint
import com.example.data.model.WifiConnectionState
import com.example.ui.components.BatteryLevelIndicator
import com.example.ui.components.SignalBarMeter
import com.example.ui.components.SignalQualityBadge
import com.example.ui.theme.CyanNeon
import com.example.ui.theme.EmeraldSignal
import com.example.ui.theme.PurpleAccent
import com.example.ui.viewmodel.NavigationTab

@Composable
fun DashboardScreen(
    wifiState: WifiConnectionState,
    topWifiAp: WifiAccessPoint?,
    cellularState: CellularConnectionState,
    gnssState: GnssConnectionState,
    bluetoothState: BluetoothState,
    onNavigateTab: (NavigationTab) -> Unit,
    onTakeSnapshot: () -> Unit,
    onToggleDemoMode: () -> Unit,
    isDemoMode: Boolean,
    kernelDiagnostics: KernelDiagnosticsSnapshot = KernelDiagnosticsSnapshot(),
    onOpenKernelInspector: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val scrollState = rememberScrollState()

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Quick Actions & Telemetry Banner
        Card(
            modifier = Modifier.fillMaxWidth().testTag("dashboard_banner"),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(if (isDemoMode) Color(0xFFF59E0B) else EmeraldSignal)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (isDemoMode) "SIMULATED TELEMETRY FEED" else "LIVE HARDWARE TELEMETRY",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isDemoMode) Color(0xFFF59E0B) else EmeraldSignal,
                            fontFamily = FontFamily.Monospace,
                            letterSpacing = 1.sp
                        )
                    }

                    OutlinedButton(
                        onClick = onToggleDemoMode,
                        modifier = Modifier.height(32.dp).testTag("toggle_demo_feed_button"),
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                    ) {
                        Text(
                            text = if (isDemoMode) "Use Real Sensors" else "Demo Feed",
                            fontSize = 11.sp
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "Wireless Signal Monitor",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Monitoring Wi-Fi, Cellular base stations, GNSS satellite constellations, and Bluetooth beacons in real-time.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(14.dp))
                Button(
                    onClick = onTakeSnapshot,
                    modifier = Modifier.fillMaxWidth().testTag("take_snapshot_button"),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = CyanNeon)
                ) {
                    Icon(
                        imageVector = Icons.Default.Camera,
                        contentDescription = "Snapshot",
                        tint = Color(0xFF003549),
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Take Instant Signal Snapshot",
                        color = Color(0xFF003549),
                        fontWeight = FontWeight.Bold
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Copeland / Dominatus Runtime Kernel Live Strip
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(MaterialTheme.colorScheme.surface)
                        .border(1.dp, Color(0xFF334155), RoundedCornerShape(10.dp))
                        .clickable(onClick = onOpenKernelInspector)
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                        .testTag("dashboard_kernel_inspector_button"),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(
                            imageVector = Icons.Default.Memory,
                            contentDescription = "Open Kernel Inspector",
                            tint = CyanNeon,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                text = "Dominatus HFSM Kernel",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "${kernelDiagnostics.agents.size} agents • Tick #${kernelDiagnostics.tickCount} • Rev #${kernelDiagnostics.totalBlackboardRevisions}",
                                fontSize = 10.sp,
                                fontFamily = FontFamily.Monospace,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(CyanNeon.copy(alpha = 0.16f))
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = if (kernelDiagnostics.isPaused) "PAUSED" else "INSPECT",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace,
                            color = if (kernelDiagnostics.isPaused) Color(0xFFF59E0B) else CyanNeon
                        )
                    }
                }
            }
        }

        // Domain 1: Wi-Fi Signal Card
        SignalOverviewCard(
            title = "Wi-Fi Network",
            icon = Icons.Default.Wifi,
            accentColor = CyanNeon,
            statusBadge = if (wifiState.isConnected) "Connected" else "Scanning",
            onClick = { onNavigateTab(NavigationTab.WIFI) },
            testTag = "card_wifi_overview"
        ) {
            if (wifiState.isConnected) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = wifiState.ssid,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "BSSID: ${wifiState.bssid}",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    SignalQualityBadge(dbm = wifiState.rssi)
                }

                Spacer(modifier = Modifier.height(12.dp))
                SignalBarMeter(dbm = wifiState.rssi)
                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    MetricPill(label = "Channel", value = "Ch ${wifiState.channel} (${wifiState.band})")
                    MetricPill(label = "SNR", value = "${wifiState.snrDb} dB")
                    MetricPill(label = "Security", value = wifiState.securityProtocol.take(12))
                }
            } else if (topWifiAp != null) {
                Text(
                    text = "Nearest AP: ${topWifiAp.ssid}",
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "BSSID: ${topWifiAp.bssid} • Ch ${topWifiAp.channel} (${topWifiAp.band})",
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(8.dp))
                SignalBarMeter(dbm = topWifiAp.rssi)
            } else {
                Text(
                    text = "Wi-Fi scanner active. Tap to view AP scan list.",
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Domain 2: Cellular Signal Card
        SignalOverviewCard(
            title = "Cellular Radio",
            icon = Icons.Default.CellTower,
            accentColor = EmeraldSignal,
            statusBadge = cellularState.networkType,
            onClick = { onNavigateTab(NavigationTab.CELLULAR) },
            testTag = "card_cellular_overview"
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = cellularState.carrierName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "SIM: ${cellularState.simOperator} • ${if (cellularState.isRoaming) "Roaming" else "Home Network"}",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                SignalQualityBadge(dbm = cellularState.signalDbm)
            }

            Spacer(modifier = Modifier.height(12.dp))
            SignalBarMeter(dbm = cellularState.signalDbm)
            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                MetricPill(label = "RSRP", value = cellularState.rsrp?.let { "$it dBm" } ?: "N/A")
                MetricPill(label = "RSRQ", value = cellularState.rsrq?.let { "$it dB" } ?: "N/A")
                MetricPill(label = "Cell ID", value = cellularState.cellId?.toString()?.takeLast(6) ?: "N/A")
            }
        }

        // Domain 3: GNSS Satellite Card
        SignalOverviewCard(
            title = "GNSS / Satellites",
            icon = Icons.Default.Public,
            accentColor = Color(0xFFF59E0B),
            statusBadge = if (gnssState.hasFix) "3D Fix" else "Tracking",
            onClick = { onNavigateTab(NavigationTab.GNSS) },
            testTag = "card_gnss_overview"
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "${gnssState.satellitesUsedInFix} of ${gnssState.satellitesInView} Satellites In Fix",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    val coords = if (gnssState.latitude != null && gnssState.longitude != null) {
                        String.format("%.4f°, %.4f°", gnssState.latitude, gnssState.longitude)
                    } else {
                        "Searching for orbital lock..."
                    }
                    Text(
                        text = coords,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color(0xFFF59E0B).copy(alpha = 0.15f))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "Avg: ${gnssState.avgCn0DbHz.toInt()} dB-Hz",
                        color = Color(0xFFF59E0B),
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                gnssState.constellationCounts.entries.take(4).forEach { (constellation, count) ->
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(MaterialTheme.colorScheme.surface)
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "${constellation.flag} ${constellation.shortCode}: $count",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }

        // Domain 4: Bluetooth Card
        SignalOverviewCard(
            title = "Bluetooth Telemetry",
            icon = Icons.Default.Bluetooth,
            accentColor = PurpleAccent,
            statusBadge = if (bluetoothState.isScanning) "Scanning" else "${bluetoothState.totalCount} Devices",
            onClick = { onNavigateTab(NavigationTab.BLUETOOTH) },
            testTag = "card_bluetooth_overview"
        ) {
            val allBt = bluetoothState.bondedDevices + bluetoothState.discoveredDevices
            if (allBt.isNotEmpty()) {
                val topDevice = allBt.maxByOrNull { it.rssi } ?: allBt.first()
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = topDevice.name,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "MAC: ${topDevice.address} • ${topDevice.majorClass}",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    topDevice.batteryLevel?.let {
                        BatteryLevelIndicator(batteryLevel = it)
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                SignalBarMeter(dbm = topDevice.rssi)
                Spacer(modifier = Modifier.height(6.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Proximity: ${topDevice.proximityLabel}",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "${bluetoothState.bondedDevices.size} Paired / ${bluetoothState.discoveredDevices.size} Discovered",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = CyanNeon
                    )
                }
            } else {
                Text(
                    text = "No Bluetooth devices currently discovered. Tap to start BLE discovery.",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
fun SignalOverviewCard(
    title: String,
    icon: ImageVector,
    accentColor: Color,
    statusBadge: String,
    onClick: () -> Unit,
    testTag: String,
    content: @Composable () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .border(1.dp, Color(0xFF1E293B), RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag(testTag),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(accentColor.copy(alpha = 0.15f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = title,
                            tint = accentColor,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(accentColor.copy(alpha = 0.15f))
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = statusBadge,
                            color = accentColor,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = "View Details",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            content()
        }
    }
}

@Composable
fun MetricPill(label: String, value: String) {
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(MaterialTheme.colorScheme.surface)
            .padding(horizontal = 10.dp, vertical = 6.dp)
    ) {
        Text(text = label, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(
            text = value,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            fontFamily = FontFamily.Monospace
        )
    }
}
