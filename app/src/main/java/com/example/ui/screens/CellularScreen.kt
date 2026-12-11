package com.example.ui.screens

import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CellTower
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.PhoneInTalk
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SimCard
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.WifiCalling3
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.CellTowerData
import com.example.data.model.CellularCarrierConfig
import com.example.data.model.CellularCarrierFrequency
import com.example.data.model.CellularConnectionState
import com.example.data.model.PreferredNetworkMode
import com.example.data.model.VoWifiMode
import com.example.ui.components.CarrierLogoView
import com.example.ui.components.CellularChannelSpectrumView
import com.example.ui.components.SignalBarMeter
import com.example.ui.components.SignalQualityBadge
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CyanNeon
import com.example.ui.theme.EmeraldSignal
import com.example.ui.theme.PurpleAccent

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CellularScreen(
    cellularState: CellularConnectionState,
    cellTowers: List<CellTowerData>,
    onRefresh: () -> Unit,
    onUpdateCarrierConfig: (String?, (CellularCarrierConfig) -> CellularCarrierConfig) -> Unit = { _, _ -> },
    onResetCarrierConfig: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    var showCarrierConfigDialog by remember { mutableStateOf(false) }
    val config = cellularState.carrierConfig

    if (showCarrierConfigDialog) {
        CellularCarrierConfigDialog(
            cellularState = cellularState,
            onDismiss = {
                onRefresh()
                showCarrierConfigDialog = false
            },
            onRefresh = onRefresh,
            onUpdateCarrierConfig = onUpdateCarrierConfig,
            onResetCarrierConfig = onResetCarrierConfig
        )
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Spacer(modifier = Modifier.height(2.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Cellular Radio & Towers",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Generation, RAT, Carrier Aggregation & IMS Provisioning",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = onRefresh,
                        modifier = Modifier.testTag("cellular_refresh_button"),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldSignal)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Refresh",
                            tint = Color(0xFF003922),
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(text = "Refresh", color = Color(0xFF003922), fontWeight = FontWeight.Bold)
                    }

                    // Top-right wrench icon button to configure Carrier Settings & Wi-Fi Calling Provisioning
                    IconButton(
                        onClick = { showCarrierConfigDialog = true },
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFF0E1525))
                            .border(
                                1.dp,
                                if (config.voWifiProvisioned) CyanNeon.copy(alpha = 0.7f) else AmberWarning.copy(alpha = 0.7f),
                                RoundedCornerShape(12.dp)
                            )
                            .testTag("cell_wrench_config_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Build,
                            contentDescription = "Configure Carrier Settings & Wi-Fi Calling",
                            tint = if (config.voWifiProvisioned) CyanNeon else AmberWarning,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }

        // Primary Serving Operator, Logo, Generation & RAT Card
        item {
            Card(
                modifier = Modifier.fillMaxWidth().testTag("cellular_carrier_card"),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF1E293B))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Cellular Network Operator Logo & Name
                        CarrierLogoView(
                            carrierName = cellularState.carrierName,
                            plmn = cellularState.plmn ?: cellularState.simOperator
                        )

                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = cellularState.carrierName,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "MCC-MNC: ${cellularState.plmn ?: cellularState.simOperator}",
                                fontSize = 11.sp,
                                fontFamily = FontFamily.Monospace,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Prominent Generation (2G/3G/4G/5G) and Radio Access Technology (GSM/HSPA/HSPA+/LTE/NR) Banner
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFF090D16))
                            .border(1.dp, EmeraldSignal.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
                            .padding(12.dp)
                            .testTag("cellular_tech_banner"),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "GENERATION",
                                fontSize = 10.sp,
                                fontFamily = FontFamily.Monospace,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = cellularState.generation,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.ExtraBold,
                                fontFamily = FontFamily.Monospace,
                                color = EmeraldSignal
                            )
                            Text(
                                text = "2G / 3G / 4G / 5G",
                                fontSize = 9.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Box(
                            modifier = Modifier
                                .width(1.dp)
                                .height(38.dp)
                                .background(Color(0xFF1E293B))
                        )

                        Column(
                            modifier = Modifier.weight(1.2f).padding(start = 12.dp)
                        ) {
                            Text(
                                text = "RADIO ACCESS TECH (RAT)",
                                fontSize = 10.sp,
                                fontFamily = FontFamily.Monospace,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = cellularState.radioAccessTechnology,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.ExtraBold,
                                fontFamily = FontFamily.Monospace,
                                color = CyanNeon
                            )
                            Text(
                                text = "GSM • HSPA • HSPA+ • LTE • NR",
                                fontSize = 9.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        SignalQualityBadge(dbm = cellularState.signalDbm)
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Visual Generation + RAT Step Strip (2G GSM -> 3G HSPA/HSPA+ -> 4G LTE -> 5G NR)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(
                            "2G" to "GSM",
                            "3G" to "HSPA / HSPA+",
                            "4G" to "LTE",
                            "5G" to "NR"
                        ).forEach { (gen, ratLabel) ->
                            val isActive = cellularState.generation == gen
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(
                                        if (isActive) EmeraldSignal.copy(alpha = 0.2f)
                                        else Color(0xFF090D16)
                                    )
                                    .border(
                                        1.dp,
                                        if (isActive) EmeraldSignal else Color(0xFF1E293B),
                                        RoundedCornerShape(8.dp)
                                    )
                                    .padding(vertical = 6.dp, horizontal = 4.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = gen,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = FontFamily.Monospace,
                                        color = if (isActive) EmeraldSignal else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = ratLabel,
                                        fontSize = 9.sp,
                                        color = if (isActive) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // IMS & Wi-Fi Calling Provisioning Status Strip
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xFF090D16))
                            .border(1.dp, CyanNeon.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
                            .clickable { showCarrierConfigDialog = true }
                            .padding(10.dp)
                            .testTag("cellular_ims_status_strip"),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.WifiCalling3,
                                    contentDescription = "Wi-Fi Calling & IMS Status",
                                    tint = if (config.voWifiProvisioned) EmeraldSignal else AmberWarning,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = cellularState.imsStatusLabel,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Text(
                                text = "APN: ${cellularState.apnName}",
                                fontSize = 10.sp,
                                fontFamily = FontFamily.Monospace,
                                color = CyanNeon
                            )
                        }

                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            CarrierProvisionChip(
                                label = if (config.voWifiProvisioned) "VoWiFi: ${config.voWifiMode.label}" else "VoWiFi: Off",
                                active = config.voWifiProvisioned,
                                activeColor = EmeraldSignal
                            )
                            CarrierProvisionChip(
                                label = if (config.voLteProvisioned) "VoLTE: Provisioned" else "VoLTE: Off",
                                active = config.voLteProvisioned,
                                activeColor = CyanNeon
                            )
                            CarrierProvisionChip(
                                label = if (config.voNrProvisioned) "VoNR: Provisioned" else "VoNR: Off",
                                active = config.voNrProvisioned,
                                activeColor = PurpleAccent
                            )
                            CarrierProvisionChip(
                                label = "Mode: ${config.preferredNetworkMode.shortLabel}",
                                active = true,
                                activeColor = CyanNeon
                            )
                            if (config.e911AddressProvisioned && config.voWifiProvisioned) {
                                CarrierProvisionChip(
                                    label = "E911 Verified",
                                    active = true,
                                    activeColor = EmeraldSignal
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    SignalBarMeter(dbm = cellularState.signalDbm)
                    Spacer(modifier = Modifier.height(14.dp))

                    // Serving Cell RF Telemetry Parameters
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CellMetricTile(
                            label = "RSRP",
                            value = cellularState.rsrp?.let { "$it dBm" } ?: "${cellularState.signalDbm} dBm",
                            desc = "Signal Power",
                            modifier = Modifier.weight(1f)
                        )
                        CellMetricTile(
                            label = "RSRQ",
                            value = cellularState.rsrq?.let { "$it dB" } ?: "N/A",
                            desc = "Signal Quality",
                            modifier = Modifier.weight(1f)
                        )
                        CellMetricTile(
                            label = "RSSNR / SINR",
                            value = cellularState.rssnr?.let { "$it dB" } ?: "N/A",
                            desc = "Signal-to-Noise",
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CellMetricTile(
                            label = "Physical Cell ID (PCI)",
                            value = cellularState.pci?.toString() ?: "N/A",
                            desc = "Radio Cell Sector",
                            modifier = Modifier.weight(1f)
                        )
                        CellMetricTile(
                            label = "Tracking Area (TAC)",
                            value = cellularState.tac?.toString() ?: "N/A",
                            desc = "Registration Area",
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CellMetricTile(
                            label = "Cell Identity (CI / NCI)",
                            value = cellularState.cellId?.toString() ?: "N/A",
                            desc = "Global Tower ECI",
                            modifier = Modifier.weight(1f)
                        )
                        CellMetricTile(
                            label = "Primary Channel #",
                            value = cellularState.earfcn?.toString() ?: "N/A",
                            desc = "NR-ARFCN / EARFCN",
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // Carrier Aggregation (CA) & Active Frequencies In Use Card
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("cellular_ca_frequencies_card"),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                border = androidx.compose.foundation.BorderStroke(
                    1.dp,
                    if (cellularState.isCarrierAggregationActive) CyanNeon.copy(alpha = 0.6f) else Color(0xFF1E293B)
                )
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(CyanNeon.copy(alpha = 0.15f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Hub,
                                    contentDescription = "Carrier Aggregation",
                                    tint = CyanNeon,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "Carrier Aggregation & Frequencies",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = cellularState.carrierAggregationSummary,
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(
                                    if (cellularState.isCarrierAggregationActive) EmeraldSignal.copy(alpha = 0.2f)
                                    else AmberWarning.copy(alpha = 0.2f)
                                )
                                .border(
                                    1.dp,
                                    if (cellularState.isCarrierAggregationActive) EmeraldSignal.copy(alpha = 0.6f)
                                    else AmberWarning.copy(alpha = 0.6f),
                                    RoundedCornerShape(6.dp)
                                )
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = if (cellularState.isCarrierAggregationActive) {
                                    "CA ACTIVE (${cellularState.activeFrequencies.size}CC)"
                                } else {
                                    "NO CA (1CC)"
                                },
                                color = if (cellularState.isCarrierAggregationActive) EmeraldSignal else AmberWarning,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.ExtraBold,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Aggregated Bandwidth & Frequency Summary Bar
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xFF090D16))
                            .padding(10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Speed,
                                contentDescription = "Total Bandwidth",
                                tint = CyanNeon,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Total Spectrum Bandwidth:",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = "${cellularState.totalAggregatedBandwidthMhz} MHz (${cellularState.activeFrequencies.size} Active Frequencies)",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace,
                            color = CyanNeon
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "ALL FREQUENCIES IN USE (PCC + SCC COMPONENT CARRIERS)",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        cellularState.activeFrequencies.forEach { freqItem ->
                            ActiveCarrierFrequencyRow(item = freqItem)
                        }
                    }
                }
            }
        }

        // Cellular Channel Spectrum Analyzer Card (3GPP Trapezoidal Start & Stop Spans)
        item {
            CellularChannelSpectrumView(
                activeFrequencies = cellularState.activeFrequencies,
                cellTowers = cellTowers
            )
        }

        // SIM & Roaming Status
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Row(
                    modifier = Modifier.padding(14.dp).fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.SimCard,
                            contentDescription = "SIM",
                            tint = CyanNeon,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(text = "SIM State & Roaming", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                            Text(
                                text = "Status: ${cellularState.dataState} • Roaming: ${if (cellularState.isRoaming) "Active" else "Disabled"}",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Text(
                        text = "ASU: ${cellularState.asuLevel}",
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        color = CyanNeon,
                        fontSize = 12.sp
                    )
                }
            }
        }

        // Section Title: Cell Towers
        item {
            Text(
                text = "Cell Towers & Sectors (${cellTowers.size})",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
        }

        // Towers List
        items(cellTowers) { tower ->
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                border = androidx.compose.foundation.BorderStroke(
                    1.dp,
                    if (tower.isRegistered) EmeraldSignal.copy(alpha = 0.6f) else Color(0xFF1E293B)
                )
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(CyanNeon.copy(alpha = 0.18f))
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = "${tower.generation} • ${tower.rat}",
                                    color = CyanNeon,
                                    fontSize = 11.sp,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(
                                        if (tower.isRegistered) EmeraldSignal.copy(alpha = 0.2f)
                                        else Color(0xFF1E293B)
                                    )
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = tower.componentRole,
                                    color = if (tower.isRegistered) EmeraldSignal else MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        SignalQualityBadge(dbm = tower.signalDbm)
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    SignalBarMeter(dbm = tower.signalDbm)
                    Spacer(modifier = Modifier.height(8.dp))

                    if (tower.frequencyMhz != null || tower.bandLabel != null) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Band: ${tower.bandLabel ?: "Cellular"}",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = PurpleAccent
                            )
                            val spanInfo = if (tower.startFreqMhz != null && tower.endFreqMhz != null) {
                                "${tower.startFreqMhz}–${tower.endFreqMhz} MHz"
                            } else {
                                "${tower.frequencyMhz ?: 0.0} MHz"
                            }
                            Text(
                                text = "$spanInfo (${tower.bandwidthMhz ?: 20} MHz BW)",
                                fontFamily = FontFamily.Monospace,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = EmeraldSignal
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "PCI: ${tower.pci ?: "N/A"} • TAC: ${tower.tac ?: "N/A"}",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "CID: ${tower.cellId ?: "N/A"} • Ch: ${tower.earfcn ?: "N/A"}",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp,
                            color = CyanNeon
                        )
                    }
                }
            }
        }

        item {
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
fun ActiveCarrierFrequencyRow(item: CellularCarrierFrequency) {
    val isPrimary = item.componentRole.startsWith("PCC")
    val roleColor = if (isPrimary) EmeraldSignal else CyanNeon

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(Color(0xFF090D16))
            .border(1.dp, roleColor.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
            .padding(10.dp)
    ) {
        Column {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(roleColor.copy(alpha = 0.2f))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = item.componentRole,
                            color = roleColor,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(PurpleAccent.copy(alpha = 0.2f))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = "${item.generation} ${item.rat}",
                            color = PurpleAccent,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "${item.bandNumber} (${item.bandName})",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                Text(
                    text = "${item.frequencyMhz} MHz",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.ExtraBold,
                    fontFamily = FontFamily.Monospace,
                    color = roleColor
                )
            }

            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "${item.channelType}: ${item.channelNumber} • Span: ${item.startFreqMhz}–${item.endFreqMhz} MHz",
                    fontSize = 10.sp,
                    fontFamily = FontFamily.Monospace,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "BW: ${item.bandwidthMhz} MHz • ${item.signalDbm ?: -85} dBm",
                    fontSize = 10.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

@Composable
fun CellMetricTile(
    label: String,
    value: String,
    desc: String,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(MaterialTheme.colorScheme.surface)
            .padding(10.dp)
    ) {
        Column {
            Text(text = label, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(
                text = value,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                fontFamily = FontFamily.Monospace
            )
            Text(text = desc, fontSize = 9.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun CarrierProvisionChip(
    label: String,
    active: Boolean,
    activeColor: Color
) {
    val color = if (active) activeColor else Color(0xFF64748B)
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(color.copy(alpha = if (active) 0.16f else 0.10f))
            .border(1.dp, color.copy(alpha = if (active) 0.55f else 0.30f), RoundedCornerShape(6.dp))
            .padding(horizontal = 7.dp, vertical = 3.dp)
    ) {
        Text(
            text = label,
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace,
            color = if (active) color else Color(0xFF94A3B8)
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CellularCarrierConfigDialog(
    cellularState: CellularConnectionState,
    onDismiss: () -> Unit,
    onRefresh: () -> Unit,
    onUpdateCarrierConfig: (String?, (CellularCarrierConfig) -> CellularCarrierConfig) -> Unit,
    onResetCarrierConfig: () -> Unit
) {
    val context = LocalContext.current
    val config = cellularState.carrierConfig

    fun launchSystemSetting(primaryAction: String, fallbackAction: String = Settings.ACTION_WIRELESS_SETTINGS) {
        try {
            val intent = Intent(primaryAction).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (_: Exception) {
            try {
                val fallback = Intent(fallbackAction).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(fallback)
            } catch (_: Exception) {}
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.testTag("cell_carrier_config_menu"),
        containerColor = Color(0xFF0E1525),
        titleContentColor = Color.White,
        textContentColor = Color(0xFFCBD5E1),
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(CyanNeon.copy(alpha = 0.16f))
                        .border(1.dp, CyanNeon.copy(alpha = 0.5f), RoundedCornerShape(9.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Build,
                        contentDescription = null,
                        tint = CyanNeon,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Column {
                    Text(
                        text = "Carrier & IMS Configuration",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Text(
                        text = "OS Radio Settings (VoWiFi, VoLTE, Roaming, APN) & Analyzer Filters",
                        fontSize = 11.sp,
                        color = Color(0xFF94A3B8)
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // 1. Serving Carrier Logo & IMS Status Preview
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xFF090D16))
                        .border(1.dp, Color(0xFF1E293B), RoundedCornerShape(10.dp))
                        .padding(10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CarrierLogoView(
                        carrierName = cellularState.carrierName,
                        plmn = cellularState.plmn ?: cellularState.simOperator
                    )
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = "APN: ${cellularState.apnName}",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace,
                            color = CyanNeon
                        )
                        val osDetectedText = when (config.osVoWifiDetected) {
                            true -> "OS VoWiFi: Enabled"
                            false -> "OS VoWiFi: Disabled"
                            null -> if (config.voWifiProvisioned) "VoWiFi Provisioned" else "VoWiFi Off"
                        }
                        Text(
                            text = osDetectedText,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (config.voWifiProvisioned) EmeraldSignal else AmberWarning
                        )
                    }
                }

                // 2. Wi-Fi Calling (VoWiFi) Provisioning Section
                Text(
                    text = "WI-FI CALLING (VoWiFi / ePDG) PROVISIONING",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.ExtraBold,
                    fontFamily = FontFamily.Monospace,
                    color = CyanNeon
                )

                // Hardware Privilege Explanation + Direct OS Wi-Fi Calling Launcher
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xFF090D16))
                        .border(1.dp, CyanNeon.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "Android OS Modem Security: Third-party apps cannot directly mutate hardware Wi-Fi Calling without system/carrier privileges (MODIFY_PHONE_STATE). Use the button below to toggle real Wi-Fi Calling in Android OS Settings; SignalScope automatically syncs your phone's live VoWiFi status.",
                        fontSize = 10.sp,
                        color = Color(0xFFCBD5E1)
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                launchSystemSetting(
                                    "android.settings.WIFI_CALLING_SETTINGS",
                                    Settings.ACTION_NETWORK_OPERATOR_SETTINGS
                                )
                            },
                            modifier = Modifier
                                .weight(1.4f)
                                .testTag("cell_open_wfc_settings_primary"),
                            shape = RoundedCornerShape(8.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = CyanNeon)
                        ) {
                            Icon(
                                imageVector = Icons.Default.PhoneInTalk,
                                contentDescription = null,
                                tint = Color(0xFF002B3D),
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Toggle in Android OS Settings",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF002B3D)
                            )
                        }
                        OutlinedButton(
                            onClick = onRefresh,
                            modifier = Modifier
                                .weight(0.8f)
                                .testTag("cell_sync_os_wfc_button"),
                            shape = RoundedCornerShape(8.dp),
                            border = androidx.compose.foundation.BorderStroke(1.dp, EmeraldSignal.copy(alpha = 0.6f))
                        ) {
                            Text(
                                text = "Sync OS",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = EmeraldSignal
                            )
                        }
                    }
                }

                CarrierToggleRow(
                    title = "Wi-Fi Calling (VoWiFi) Telemetry State",
                    subtitle = if (config.osVoWifiDetected != null) {
                        "Live OS Status: ${if (config.osVoWifiDetected) "ON" else "OFF"} (Tap to open OS Wi-Fi Calling or override telemetry)"
                    } else {
                        "IMS voice & SMS over IEEE 802.11 via ePDG IPSec tunnel"
                    },
                    checked = config.voWifiProvisioned,
                    accentColor = EmeraldSignal,
                    testTag = "cell_toggle_vowifi",
                    onCheckedChange = { enabled ->
                        onUpdateCarrierConfig(
                            if (enabled) "Wi-Fi Calling (VoWiFi) telemetry state set to Enabled"
                            else "Wi-Fi Calling (VoWiFi) telemetry state set to Disabled"
                        ) { it.copy(voWifiProvisioned = enabled) }
                    }
                )

                // Wi-Fi Calling Mode Preference
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xFF090D16))
                        .border(1.dp, Color(0xFF1E293B), RoundedCornerShape(10.dp))
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "Wi-Fi Calling Handover Preference",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        VoWifiMode.entries.forEach { mode ->
                            val selected = config.voWifiMode == mode
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(
                                        if (selected) EmeraldSignal.copy(alpha = 0.22f)
                                        else Color(0xFF111827)
                                    )
                                    .border(
                                        1.dp,
                                        if (selected) EmeraldSignal else Color(0xFF1E293B),
                                        RoundedCornerShape(8.dp)
                                    )
                                    .clickable {
                                        onUpdateCarrierConfig("Wi-Fi Calling mode: ${mode.label}") {
                                            it.copy(voWifiMode = mode, voWifiProvisioned = true)
                                        }
                                    }
                                    .padding(vertical = 8.dp, horizontal = 4.dp)
                                    .testTag("cell_vowifi_mode_${mode.name}"),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = mode.label,
                                    fontSize = 9.sp,
                                    fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Medium,
                                    color = if (selected) EmeraldSignal else Color(0xFF94A3B8)
                                )
                            }
                        }
                    }
                }

                CarrierToggleRow(
                    title = "E911 Emergency Location Registered",
                    subtitle = "Carrier E911 civic address & dispatchable location for VoWiFi",
                    checked = config.e911AddressProvisioned,
                    accentColor = EmeraldSignal,
                    testTag = "cell_toggle_e911",
                    onCheckedChange = { enabled ->
                        onUpdateCarrierConfig(
                            if (enabled) "VoWiFi E911 emergency address verified"
                            else "VoWiFi E911 address marked unverified"
                        ) { it.copy(e911AddressProvisioned = enabled) }
                    }
                )

                HorizontalDivider(color = Color(0xFF1E293B))

                // 3. VoLTE & VoNR HD Voice Provisioning
                Text(
                    text = "IMS HD VOICE (VoLTE & VoNR)",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.ExtraBold,
                    fontFamily = FontFamily.Monospace,
                    color = CyanNeon
                )

                CarrierToggleRow(
                    title = "VoLTE (Voice over 4G LTE)",
                    subtitle = "EVS / AMR-WB HD voice over LTE QCI-1 bearer",
                    checked = config.voLteProvisioned,
                    accentColor = CyanNeon,
                    testTag = "cell_toggle_volte",
                    onCheckedChange = { enabled ->
                        onUpdateCarrierConfig(
                            if (enabled) "VoLTE HD Voice provisioning enabled"
                            else "VoLTE provisioning disabled"
                        ) { it.copy(voLteProvisioned = enabled) }
                    }
                )

                CarrierToggleRow(
                    title = "VoNR (Voice over 5G New Radio)",
                    subtitle = "Native 5G SA IMS packet voice over 5QI-1 bearer",
                    checked = config.voNrProvisioned,
                    accentColor = PurpleAccent,
                    testTag = "cell_toggle_vonr",
                    onCheckedChange = { enabled ->
                        onUpdateCarrierConfig(
                            if (enabled) "VoNR 5G Voice provisioning enabled"
                            else "VoNR 5G Voice fallback to EPS/VoLTE"
                        ) { it.copy(voNrProvisioned = enabled) }
                    }
                )

                HorizontalDivider(color = Color(0xFF1E293B))

                // 4. Analyzer Spectrum Filter: Preferred Network Mode, 5G SA, Carrier Aggregation & Roaming
                Text(
                    text = "ANALYZER SPECTRUM & CA DISPLAY POLICY",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.ExtraBold,
                    fontFamily = FontFamily.Monospace,
                    color = CyanNeon
                )

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xFF090D16))
                        .border(1.dp, Color(0xFF1E293B), RoundedCornerShape(10.dp))
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "Preferred RAT Network Mode Filter",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        PreferredNetworkMode.entries.forEach { mode ->
                            val selected = config.preferredNetworkMode == mode
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(
                                        if (selected) CyanNeon.copy(alpha = 0.22f)
                                        else Color(0xFF111827)
                                    )
                                    .border(
                                        1.dp,
                                        if (selected) CyanNeon else Color(0xFF1E293B),
                                        RoundedCornerShape(8.dp)
                                    )
                                    .clickable {
                                        onUpdateCarrierConfig("Preferred network mode: ${mode.label}") {
                                            it.copy(preferredNetworkMode = mode)
                                        }
                                    }
                                    .padding(vertical = 8.dp, horizontal = 4.dp)
                                    .testTag("cell_net_mode_${mode.name}"),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = mode.shortLabel,
                                    fontSize = 9.sp,
                                    fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Medium,
                                    color = if (selected) CyanNeon else Color(0xFF94A3B8)
                                )
                            }
                        }
                    }
                }

                CarrierToggleRow(
                    title = "5G Standalone (NR SA) Mode",
                    subtitle = "Prefer 5G Core (5GC) Standalone over EN-DC Non-Standalone",
                    checked = config.nrStandaloneEnabled,
                    accentColor = EmeraldSignal,
                    testTag = "cell_toggle_5g_sa",
                    onCheckedChange = { enabled ->
                        onUpdateCarrierConfig(
                            if (enabled) "5G Standalone (NR SA) enabled"
                            else "Switched to 5G Non-Standalone (NR NSA)"
                        ) { it.copy(nrStandaloneEnabled = enabled) }
                    }
                )

                CarrierToggleRow(
                    title = "Carrier Aggregation (Multi-CC CA)",
                    subtitle = "Aggregate Primary (PCC) + Secondary (SCC) component carriers",
                    checked = config.carrierAggregationEnabled,
                    accentColor = CyanNeon,
                    testTag = "cell_toggle_ca_policy",
                    onCheckedChange = { enabled ->
                        onUpdateCarrierConfig(
                            if (enabled) "Multi-carrier aggregation (CA) enabled"
                            else "Restricted to Single Component Carrier (1CC)"
                        ) { it.copy(carrierAggregationEnabled = enabled) }
                    }
                )

                CarrierToggleRow(
                    title = "Data Roaming Provisioning",
                    subtitle = "Allow packet data on partner PLMNs",
                    checked = config.dataRoamingEnabled,
                    accentColor = AmberWarning,
                    testTag = "cell_toggle_data_roaming",
                    onCheckedChange = { enabled ->
                        onUpdateCarrierConfig(
                            if (enabled) "Data roaming enabled"
                            else "Data roaming disabled"
                        ) { it.copy(dataRoamingEnabled = enabled) }
                    }
                )

                HorizontalDivider(color = Color(0xFF1E293B))

                // 5. Android System Radio & SIM Settings Shortcuts
                Text(
                    text = "ANDROID SYSTEM RADIO & SIM SHORTCUTS",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.ExtraBold,
                    fontFamily = FontFamily.Monospace,
                    color = CyanNeon
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            launchSystemSetting("android.settings.WIFI_CALLING_SETTINGS")
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("cell_open_wfc_settings"),
                        shape = RoundedCornerShape(8.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, CyanNeon.copy(alpha = 0.5f))
                    ) {
                        Icon(
                            imageVector = Icons.Default.PhoneInTalk,
                            contentDescription = null,
                            tint = CyanNeon,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("OS VoWiFi", fontSize = 10.sp, color = CyanNeon)
                    }

                    OutlinedButton(
                        onClick = {
                            launchSystemSetting(
                                Settings.ACTION_NETWORK_OPERATOR_SETTINGS,
                                Settings.ACTION_DATA_ROAMING_SETTINGS
                            )
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("cell_open_network_settings"),
                        shape = RoundedCornerShape(8.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, EmeraldSignal.copy(alpha = 0.5f))
                    ) {
                        Icon(
                            imageVector = Icons.Default.OpenInNew,
                            contentDescription = null,
                            tint = EmeraldSignal,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("OS Carrier", fontSize = 10.sp, color = EmeraldSignal)
                    }

                    OutlinedButton(
                        onClick = {
                            launchSystemSetting(Settings.ACTION_APN_SETTINGS)
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("cell_open_apn_settings"),
                        shape = RoundedCornerShape(8.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, PurpleAccent.copy(alpha = 0.5f))
                    ) {
                        Icon(
                            imageVector = Icons.Default.SimCard,
                            contentDescription = null,
                            tint = PurpleAccent,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("OS APNs", fontSize = 10.sp, color = PurpleAccent)
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                modifier = Modifier.testTag("cell_config_done_button"),
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldSignal),
                shape = RoundedCornerShape(8.dp)
            ) {
                Text("Done", color = Color(0xFF003922), fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onResetCarrierConfig,
                modifier = Modifier.testTag("cell_config_reset_button")
            ) {
                Text("Reset Defaults", color = Color(0xFF94A3B8), fontSize = 12.sp)
            }
        }
    )
}

@Composable
private fun CarrierToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    accentColor: Color,
    testTag: String,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(if (checked) accentColor.copy(alpha = 0.10f) else Color(0xFF090D16))
            .border(
                1.dp,
                if (checked) accentColor.copy(alpha = 0.45f) else Color(0xFF1E293B),
                RoundedCornerShape(10.dp)
            )
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 10.dp, vertical = 8.dp)
            .testTag(testTag),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
            Text(
                text = title,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
            Text(
                text = subtitle,
                fontSize = 10.sp,
                color = Color(0xFF94A3B8)
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color(0xFF003922),
                checkedTrackColor = accentColor
            )
        )
    }
}

