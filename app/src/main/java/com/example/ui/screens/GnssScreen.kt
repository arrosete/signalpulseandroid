package com.example.ui.screens

import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.GpsNotFixed
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.data.model.GnssBandSignal
import com.example.data.model.GnssConnectionState
import com.example.data.model.GnssConstellation
import com.example.data.model.GnssSatelliteItem
import com.example.ui.components.ConstellationBadge
import com.example.ui.components.GnssCallbackDebugPanel
import com.example.ui.components.GnssChannelSpectrumView
import com.example.ui.components.SkyPlotView
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CyanNeon
import com.example.ui.theme.EmeraldSignal
import com.example.ui.theme.PurpleAccent

@OptIn(ExperimentalLayoutApi::class, ExperimentalFoundationApi::class)
@Composable
fun GnssScreen(
    gnssState: GnssConnectionState,
    onToggleConstellation: (GnssConstellation) -> Unit = {},
    onEnableAllConstellations: () -> Unit = {},
    onResetDefaultConstellations: () -> Unit = {},
    onRefreshGnss: () -> Unit = {},
    onColdStartGnss: () -> Unit = {},
    onSetFullTracking: (Boolean) -> Unit = {},
    onTogglePauseDebugLog: (Boolean) -> Unit = {},
    onClearDebugLog: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    var selectedBandFilter by remember { mutableStateOf("All") }
    var showConstellationConfigMenu by remember { mutableStateOf(false) }
    var showCallbackDebugMonitor by remember { mutableStateOf(false) }

    val filteredSatellites = remember(gnssState.satellites, selectedBandFilter) {
        if (selectedBandFilter == "All") {
            gnssState.satellites
        } else {
            gnssState.satellites.filter { sat ->
                sat.resolvedBands.any {
                    it.bandLabel.contains(selectedBandFilter, ignoreCase = true) ||
                        it.canonicalBand.contains(selectedBandFilter, ignoreCase = true)
                }
            }
        }
    }

    val disabledConstellations = remember(gnssState.enabledConstellations) {
        GnssConstellation.CONFIGURABLE_CONSTELLATIONS.filter { it !in gnssState.enabledConstellations }
    }

    if (showConstellationConfigMenu) {
        GnssConstellationConfigDialog(
            gnssState = gnssState,
            enabledConstellations = gnssState.enabledConstellations,
            hardwareModelName = gnssState.hardwareModelName,
            onToggleConstellation = onToggleConstellation,
            onEnableAll = onEnableAllConstellations,
            onResetDefaults = onResetDefaultConstellations,
            onRefreshGnss = onRefreshGnss,
            onColdStartGnss = onColdStartGnss,
            onSetFullTracking = onSetFullTracking,
            isDebugMonitorOpen = showCallbackDebugMonitor,
            onToggleDebugMonitor = {
                showCallbackDebugMonitor = !showCallbackDebugMonitor
                showConstellationConfigMenu = false
            },
            onDismiss = { showConstellationConfigMenu = false }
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
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(8.dp))
                        .combinedClickable(
                            onClick = {},
                            onLongClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                showCallbackDebugMonitor = !showCallbackDebugMonitor
                            }
                        )
                        .padding(vertical = 2.dp)
                        .testTag("gnss_title_header")
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "GNSS & Satellite Constellations",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (showCallbackDebugMonitor) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(CyanNeon.copy(alpha = 0.22f))
                                    .padding(horizontal = 5.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = "DEBUG",
                                    fontSize = 9.sp,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    color = CyanNeon
                                )
                            }
                        }
                    }
                    Text(
                        text = "${gnssState.satellitesUsedInFix} of ${gnssState.satellitesInView} SVs locked (Raw HW: ${gnssState.rawHardwareSatelliteCount}) • Long-press title for Raw Callback Debug",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (gnssState.hasFix) EmeraldSignal.copy(alpha = 0.2f) else Color(0xFFF59E0B).copy(alpha = 0.2f))
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = if (gnssState.hasFix) Icons.Default.GpsFixed else Icons.Default.GpsNotFixed,
                                contentDescription = "Fix Status",
                                tint = if (gnssState.hasFix) EmeraldSignal else Color(0xFFF59E0B),
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = if (gnssState.hasFix) "3D FIX" else "SEARCHING",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (gnssState.hasFix) EmeraldSignal else Color(0xFFF59E0B)
                            )
                        }
                    }

                    // Refresh / Restart GNSS Receiver & Inject XTRA Button
                    IconButton(
                        onClick = onRefreshGnss,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(EmeraldSignal.copy(alpha = 0.18f))
                            .border(1.dp, EmeraldSignal.copy(alpha = 0.65f), RoundedCornerShape(10.dp))
                            .testTag("gnss_refresh_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Restart GNSS Receiver & Inject XTRA",
                            tint = EmeraldSignal,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    // Top-Right Wrench Icon Button to configure satellite constellations & full tracking
                    IconButton(
                        onClick = { showConstellationConfigMenu = true },
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xFF090D16))
                            .border(
                                1.dp,
                                if (disabledConstellations.isNotEmpty()) AmberWarning.copy(alpha = 0.7f)
                                else CyanNeon.copy(alpha = 0.7f),
                                RoundedCornerShape(10.dp)
                            )
                            .testTag("gnss_wrench_config_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Build,
                            contentDescription = "Configure GNSS Constellations",
                            tint = if (disabledConstellations.isNotEmpty()) AmberWarning else CyanNeon,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }

        // Real-Time GnssStatus.Callback & GnssMeasurementsEvent Hardware Debug Monitor (Toggled via Long-Press on GNSS Title)
        if (showCallbackDebugMonitor) {
            item {
                GnssCallbackDebugPanel(
                    gnssState = gnssState,
                    onRefreshCallback = onRefreshGnss,
                    onColdStartReset = onColdStartGnss,
                    onTogglePauseLog = onTogglePauseDebugLog,
                    onClearLog = onClearDebugLog,
                    onClose = { showCallbackDebugMonitor = false }
                )
            }
        }

        // Hardware Receiver Status & Acquisition Diagnostics Strip
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("gnss_receiver_diagnostics_strip"),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF090D16)),
                border = androidx.compose.foundation.BorderStroke(
                    1.dp,
                    if (!gnssState.hasFineLocationPermission || !gnssState.isGpsProviderEnabled) AmberWarning.copy(alpha = 0.65f)
                    else CyanNeon.copy(alpha = 0.4f)
                )
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = gnssState.receiverStatusMessage,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (!gnssState.hasFineLocationPermission || !gnssState.isGpsProviderEnabled) AmberWarning else CyanNeon,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = "Raw HW: ${gnssState.rawHardwareSatelliteCount} SVs",
                            fontSize = 10.sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            color = EmeraldSignal
                        )
                    }

                    if (!gnssState.isGpsProviderEnabled || !gnssState.hasFineLocationPermission || gnssState.rawHardwareSatelliteCount == 0) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedButton(
                                onClick = onColdStartGnss,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("gnss_acquire_sky_button"),
                                shape = RoundedCornerShape(8.dp),
                                border = androidx.compose.foundation.BorderStroke(1.dp, EmeraldSignal.copy(alpha = 0.6f))
                            ) {
                                Text(
                                    text = "Cold Reset A-GPS + XTRA",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = EmeraldSignal
                                )
                            }

                            OutlinedButton(
                                onClick = {
                                    try {
                                        val intent = Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS).apply {
                                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                        }
                                        context.startActivity(intent)
                                    } catch (_: Exception) {}
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("gnss_open_os_location_settings"),
                                shape = RoundedCornerShape(8.dp),
                                border = androidx.compose.foundation.BorderStroke(1.dp, CyanNeon.copy(alpha = 0.6f))
                            ) {
                                Text(
                                    text = "OS Location Settings",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = CyanNeon
                                )
                            }
                        }
                    }
                }
            }
        }

        // Fix Coordinates Card
        item {
            Card(
                modifier = Modifier.fillMaxWidth().testTag("gnss_fix_card"),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF1E293B))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Orbital Position & Accuracy",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(10.dp))

                    val latStr = gnssState.latitude?.let { String.format("%.6f°", it) } ?: "Acquiring..."
                    val lonStr = gnssState.longitude?.let { String.format("%.6f°", it) } ?: "Acquiring..."
                    val altStr = gnssState.altitudeMeters?.let { String.format("%.1f m", it) } ?: "N/A"
                    val accStr = gnssState.accuracyMeters?.let { String.format("±%.1f m", it) } ?: "N/A"
                    val spdStr = gnssState.speedMps?.let { String.format("%.1f m/s", it) } ?: "0.0 m/s"

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        GnssMetricTile(label = "Latitude", value = latStr, modifier = Modifier.weight(1f))
                        GnssMetricTile(label = "Longitude", value = lonStr, modifier = Modifier.weight(1f))
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        GnssMetricTile(label = "Altitude", value = altStr, modifier = Modifier.weight(1f))
                        GnssMetricTile(label = "Accuracy", value = accStr, modifier = Modifier.weight(1f))
                        GnssMetricTile(label = "Speed", value = spdStr, modifier = Modifier.weight(1f))
                    }
                }
            }
        }

        // Sky Plot Radar Card
        item {
            Card(
                modifier = Modifier.fillMaxWidth().testTag("gnss_sky_plot_card"),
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
                        Text(
                            text = "Polar Sky Radar Plot",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Zenith (90°) Center • Horizon Outer",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    SkyPlotView(satellites = filteredSatellites)
                }
            }
        }

        // Constellations & GNSS Frequency Bands (L1, L5, L2, E1, E5a, B1, G1) Summary Card
        item {
            Card(
                modifier = Modifier.fillMaxWidth().testTag("gnss_bands_summary_card"),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF1E293B))
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Listening Constellations (${gnssState.enabledConstellations.size}/${GnssConstellation.CONFIGURABLE_CONSTELLATIONS.size} Enabled)",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .clickable { showConstellationConfigMenu = true }
                                .padding(horizontal = 6.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Build,
                                contentDescription = null,
                                tint = CyanNeon,
                                modifier = Modifier.size(12.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Configure",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = CyanNeon
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        gnssState.constellationCounts.forEach { (constellation, count) ->
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                ConstellationBadge(constellation = constellation)
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "×$count",
                                    fontSize = 11.sp,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }

                    if (disabledConstellations.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color(0xFF090D16))
                                .border(1.dp, AmberWarning.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                                .clickable { showConstellationConfigMenu = true }
                                .padding(horizontal = 10.dp, vertical = 8.dp)
                                .testTag("gnss_disabled_constellations_banner"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Build,
                                    contentDescription = null,
                                    tint = AmberWarning,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "HW supported but off by default: ${disabledConstellations.joinToString(", ") { it.displayName.substringBefore(" ") }}. Tap wrench to enable.",
                                    fontSize = 11.sp,
                                    color = AmberWarning
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "GNSS Carrier Frequency Bands (Filter SVs by Band)",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf("All", "L1", "L5", "L2", "E1", "E5a", "B1", "G1").forEach { bandFilter ->
                            FilterChip(
                                selected = selectedBandFilter == bandFilter,
                                onClick = { selectedBandFilter = bandFilter },
                                label = { Text(bandFilter, fontSize = 11.sp) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = CyanNeon.copy(alpha = 0.22f),
                                    selectedLabelColor = CyanNeon
                                )
                            )
                        }
                    }
                }
            }
        }

        // GNSS Channel Spectrum Analyzer Card (Trapezoidal L-Band & S-Band ICD Start/Stop Spans)
        item {
            GnssChannelSpectrumView(
                satellites = filteredSatellites
            )
        }

        // Carrier-to-Noise (C/N0 dB-Hz) Signal Bar Chart
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Carrier-to-Noise Ratio (C/N0)",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Avg: ${gnssState.avgCn0DbHz.toInt()} dB-Hz",
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            color = CyanNeon
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(60.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xFF090D16))
                            .padding(8.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.Bottom
                    ) {
                        filteredSatellites.take(15).forEach { sat ->
                            val heightFraction = (sat.cn0DbHz / 50f).coerceIn(0.1f, 1f)
                            val barColor = when {
                                sat.usedInFix -> EmeraldSignal
                                sat.cn0DbHz >= 35f -> CyanNeon
                                else -> Color(0xFFF59E0B)
                            }
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.width(18.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .fillMaxHeight(heightFraction)
                                        .clip(RoundedCornerShape(topStart = 3.dp, topEnd = 3.dp))
                                        .background(barColor)
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "${sat.svid}",
                                    fontSize = 8.sp,
                                    color = Color.White,
                                    fontFamily = FontFamily.Monospace
                                )
                            }
                        }
                    }
                }
            }
        }

        // Section Title: Space Vehicles & GNSS Bands
        item {
            Text(
                text = "Space Vehicles & GNSS Bands (${filteredSatellites.size})",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
        }

        // Satellite Items List
        items(filteredSatellites, key = { "${it.constellation.name}_${it.svid}" }) { sat ->
            GnssSatelliteCard(sat = sat)
        }

        item {
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
fun GnssConstellationConfigDialog(
    gnssState: GnssConnectionState,
    enabledConstellations: Set<GnssConstellation>,
    hardwareModelName: String,
    onToggleConstellation: (GnssConstellation) -> Unit,
    onEnableAll: () -> Unit,
    onResetDefaults: () -> Unit,
    onRefreshGnss: () -> Unit = {},
    onColdStartGnss: () -> Unit = {},
    onSetFullTracking: (Boolean) -> Unit = {},
    isDebugMonitorOpen: Boolean = false,
    onToggleDebugMonitor: () -> Unit = {},
    onDismiss: () -> Unit
) {
    val context = LocalContext.current

    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("gnss_constellation_config_menu"),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
            border = androidx.compose.foundation.BorderStroke(1.dp, CyanNeon.copy(alpha = 0.5f))
        ) {
            Column(
                modifier = Modifier
                    .padding(16.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(CyanNeon.copy(alpha = 0.18f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Build,
                                contentDescription = null,
                                tint = CyanNeon,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "GNSS Receiver & Constellations",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "HW: $hardwareModelName",
                                fontSize = 10.sp,
                                fontFamily = FontFamily.Monospace,
                                color = CyanNeon
                            )
                        }
                    }

                    OutlinedButton(
                        onClick = onToggleDebugMonitor,
                        modifier = Modifier.testTag("gnss_dialog_toggle_debug_button"),
                        shape = RoundedCornerShape(8.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, CyanNeon.copy(alpha = 0.65f))
                    ) {
                        Text(
                            text = if (isDebugMonitorOpen) "Hide Debug" else "Raw Debug",
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            color = CyanNeon
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xFF090D16))
                        .border(1.dp, CyanNeon.copy(alpha = 0.4f), RoundedCornerShape(10.dp))
                        .padding(10.dp)
                ) {
                    Column {
                        Text(
                            text = "Xiaomi 15 Ultra / Qualcomm Multi-Band GNSS Architecture:",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = CyanNeon
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = "Snapdragon 8 Elite supports all 7 constellations (GPS L1+L5, BeiDou B1I+B1C+B2a, Galileo E1+E5a+E5b, GLONASS G1, QZSS L1+L5, NavIC L5, SBAS). To unlock all constellations in hardware without duty-cycling:\n1. Tap 'Cold Reset A-GPS' below to flush cached NVRAM constellation masks & inject fresh XTRA ephemeris.\n2. Enable 'Force full GNSS measurements' in OS Developer Options.\n3. In HyperOS App Permissions, ensure 'Precise Location' is ON and 'Return blank info' is OFF.",
                            fontSize = 10.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Hardware Full-Tracking Mode & OS Developer Option Status Row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xFF090D16))
                        .border(1.dp, EmeraldSignal.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "HW Full-Tracking Mode (No Duty-Cycling)",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Text(
                            text = "OS Dev Full-Tracking: ${if (gnssState.osForceFullGnssMeasurements) "ENABLED" else "OFF"} • Raw HW: ${gnssState.rawHardwareSatelliteCount} SVs",
                            fontSize = 9.sp,
                            fontFamily = FontFamily.Monospace,
                            color = if (gnssState.osForceFullGnssMeasurements) EmeraldSignal else AmberWarning
                        )
                    }
                    Switch(
                        checked = gnssState.isFullTrackingActive,
                        onCheckedChange = { onSetFullTracking(it) },
                        modifier = Modifier.testTag("gnss_toggle_full_tracking"),
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color(0xFF003922),
                            checkedTrackColor = EmeraldSignal
                        )
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Quick Action Buttons: Enable All + Cold Reset A-GPS + Defaults
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Button(
                        onClick = onEnableAll,
                        modifier = Modifier
                            .weight(1.1f)
                            .testTag("gnss_enable_all_button"),
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldSignal)
                    ) {
                        Text(
                            text = "Enable All (7/7)",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF003922)
                        )
                    }

                    OutlinedButton(
                        onClick = onColdStartGnss,
                        modifier = Modifier
                            .weight(1.25f)
                            .testTag("gnss_inject_xtra_button"),
                        shape = RoundedCornerShape(8.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, CyanNeon.copy(alpha = 0.6f))
                    ) {
                        Text(
                            text = "Cold Reset A-GPS",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = CyanNeon
                        )
                    }

                    OutlinedButton(
                        onClick = onResetDefaults,
                        modifier = Modifier
                            .weight(0.8f)
                            .testTag("gnss_reset_defaults_button"),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = "Defaults",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                // Xiaomi HyperOS / Android Developer Options Shortcuts
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            try {
                                val intent = Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS).apply {
                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                }
                                context.startActivity(intent)
                            } catch (_: Exception) {
                                try {
                                    val fallback = Intent(Settings.ACTION_SETTINGS).apply {
                                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                    }
                                    context.startActivity(fallback)
                                } catch (_: Exception) {}
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("gnss_open_dev_options_button"),
                        shape = RoundedCornerShape(8.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, AmberWarning.copy(alpha = 0.6f))
                    ) {
                        Text(
                            text = "OS Developer Options",
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            color = AmberWarning
                        )
                    }

                    OutlinedButton(
                        onClick = {
                            try {
                                val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                                    data = android.net.Uri.fromParts("package", context.packageName, null)
                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                }
                                context.startActivity(intent)
                            } catch (_: Exception) {}
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("gnss_open_app_perms_button"),
                        shape = RoundedCornerShape(8.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, PurpleAccent.copy(alpha = 0.6f))
                    ) {
                        Text(
                            text = "HyperOS App Perms",
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            color = PurpleAccent
                        )
                    }

                    OutlinedButton(
                        onClick = {
                            try {
                                val intent = Intent(Intent.ACTION_DIAL).apply {
                                    data = android.net.Uri.parse("tel:" + android.net.Uri.encode("*#*#6484#*#*"))
                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                }
                                context.startActivity(intent)
                            } catch (_: Exception) {}
                        },
                        modifier = Modifier
                            .weight(0.95f)
                            .testTag("gnss_open_xiaomi_cit_button"),
                        shape = RoundedCornerShape(8.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, CyanNeon.copy(alpha = 0.6f))
                    ) {
                        Text(
                            text = "Xiaomi CIT",
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            color = CyanNeon
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    GnssConstellation.CONFIGURABLE_CONSTELLATIONS.forEach { constellation ->
                        val isEnabled = constellation in enabledConstellations
                        val isDefaultOff = !constellation.enabledByDefault
                        val rawCount = gnssState.rawConstellationCounts[constellation] ?: 0

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0xFF090D16))
                                .border(
                                    1.dp,
                                    if (isEnabled) EmeraldSignal.copy(alpha = 0.55f)
                                    else Color(0xFF1E293B),
                                    RoundedCornerShape(10.dp)
                                )
                                .clickable { onToggleConstellation(constellation) }
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    ConstellationBadge(constellation = constellation)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = constellation.displayName,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp,
                                        color = Color.White
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "(Raw HW: $rawCount SVs)",
                                        fontSize = 10.sp,
                                        fontFamily = FontFamily.Monospace,
                                        color = CyanNeon
                                    )
                                }
                                Spacer(modifier = Modifier.height(3.dp))
                                Text(
                                    text = constellation.supportedBandsDescription,
                                    fontSize = 10.sp,
                                    fontFamily = FontFamily.Monospace,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = when {
                                        isEnabled && isDefaultOff -> "Analyzer Enabled + Full-Tracking Requested"
                                        isEnabled -> "Analyzer Active (Default)"
                                        isDefaultOff -> "HW Supported • Filtered Off by Default"
                                        else -> "Filtered Off in Analyzer"
                                    },
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (isEnabled) EmeraldSignal else AmberWarning
                                )
                            }

                            Switch(
                                checked = isEnabled,
                                onCheckedChange = { onToggleConstellation(constellation) },
                                modifier = Modifier.testTag("gnss_toggle_${constellation.name.lowercase()}"),
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = Color(0xFF003922),
                                    checkedTrackColor = EmeraldSignal,
                                    uncheckedThumbColor = Color(0xFF94A3B8),
                                    uncheckedTrackColor = Color(0xFF1E293B)
                                )
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("gnss_config_done_button")
                    ) {
                        Text(
                            text = "Done",
                            color = CyanNeon,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GnssSatelliteCard(sat: GnssSatelliteItem) {
    val bands = sat.resolvedBands
    val isMultiBand = bands.size > 1

    Card(
        modifier = Modifier.fillMaxWidth().testTag("satellite_item_${sat.svid}"),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            if (sat.usedInFix) EmeraldSignal.copy(alpha = 0.6f) else Color(0xFF1E293B)
        )
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    ConstellationBadge(constellation = sat.constellation)
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "SV / PRN ${sat.svid}",
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            if (sat.usedInFix) {
                                Spacer(modifier = Modifier.width(6.dp))
                                Icon(
                                    imageVector = Icons.Default.Star,
                                    contentDescription = "Used in Fix",
                                    tint = EmeraldSignal,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                            if (isMultiBand) {
                                Spacer(modifier = Modifier.width(6.dp))
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(PurpleAccent.copy(alpha = 0.2f))
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = "DUAL/MULTI-BAND",
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = FontFamily.Monospace,
                                        color = PurpleAccent
                                    )
                                }
                            }
                        }

                        Text(
                            text = "${sat.constellation.displayName} • El: ${sat.elevationDegrees.toInt()}° • Az: ${sat.azimuthDegrees.toInt()}°",
                            fontSize = 11.sp,
                            fontFamily = FontFamily.Monospace,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "${sat.cn0DbHz.toInt()} dB-Hz",
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = if (sat.usedInFix) EmeraldSignal else CyanNeon
                    )
                    Text(
                        text = if (sat.usedInFix) "USED IN FIX" else "TRACKING",
                        fontSize = 9.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (sat.usedInFix) EmeraldSignal else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // GNSS Carrier Bands Row for this Space Vehicle (e.g. L1, L5, L2, E1, E5a, B1C, B2a, G1, G2)
            Text(
                text = "GNSS Carrier Bands (${bands.joinToString(" + ") { it.bandLabel }}):",
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(6.dp))

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                bands.forEach { bandSig ->
                    GnssBandBadge(bandSignal = bandSig)
                }
            }
        }
    }
}

@Composable
fun GnssBandBadge(bandSignal: GnssBandSignal) {
    val isL5Class = bandSignal.bandLabel.contains("L5") ||
        bandSignal.bandLabel.contains("E5") ||
        bandSignal.bandLabel.contains("B2") ||
        bandSignal.bandLabel.contains("S-Band")
    val isL2Class = bandSignal.bandLabel.contains("L2") ||
        bandSignal.bandLabel.contains("G2") ||
        bandSignal.bandLabel.contains("B3") ||
        bandSignal.bandLabel.contains("E6")

    val badgeColor = when {
        isL5Class -> AmberWarning
        isL2Class -> PurpleAccent
        else -> CyanNeon // L1 / E1 / B1 / G1
    }

    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(Color(0xFF090D16))
            .border(1.dp, badgeColor.copy(alpha = 0.6f), RoundedCornerShape(8.dp))
            .padding(horizontal = 8.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(4.dp))
                .background(badgeColor.copy(alpha = 0.22f))
                .padding(horizontal = 6.dp, vertical = 2.dp)
        ) {
            Text(
                text = bandSignal.bandLabel,
                color = badgeColor,
                fontSize = 11.sp,
                fontWeight = FontWeight.ExtraBold,
                fontFamily = FontFamily.Monospace
            )
        }

        Column {
            Text(
                text = "${bandSignal.frequencyMhz} MHz (${bandSignal.startFreqMhz}–${bandSignal.endFreqMhz} MHz)",
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace,
                color = Color.White
            )
            bandSignal.cn0DbHz?.let { cn0 ->
                Text(
                    text = "C/N0: ${String.format("%.1f", cn0)} dB-Hz • BW: ${bandSignal.bandwidthMhz} MHz",
                    fontSize = 9.sp,
                    fontFamily = FontFamily.Monospace,
                    color = EmeraldSignal
                )
            }
        }
    }
}

@Composable
fun GnssMetricTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(MaterialTheme.colorScheme.surface)
            .padding(8.dp)
    ) {
        Column {
            Text(text = label, fontSize = 9.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(
                text = value,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                fontFamily = FontFamily.Monospace
            )
        }
    }
}
