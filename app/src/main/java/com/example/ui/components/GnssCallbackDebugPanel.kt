package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.GnssCallbackLogEntry
import com.example.data.model.GnssConnectionState
import com.example.data.model.GnssConstellation
import com.example.data.model.RawGnssMeasurementRow
import com.example.data.model.RawGnssStatusRow
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CyanNeon
import com.example.ui.theme.EmeraldSignal
import com.example.ui.theme.PurpleAccent
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GnssCallbackDebugPanel(
    gnssState: GnssConnectionState,
    onRefreshCallback: () -> Unit,
    onColdStartReset: () -> Unit,
    onTogglePauseLog: (Boolean) -> Unit,
    onClearLog: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val debug = gnssState.callbackDebugState
    var selectedSubTab by remember { mutableIntStateOf(0) } // 0 = Raw GnssStatus Table, 1 = GnssMeasurements & Clock, 2 = Callback Event Log

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("gnss_callback_debug_panel"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF090D16)),
        border = androidx.compose.foundation.BorderStroke(1.5.dp, CyanNeon.copy(alpha = 0.75f))
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            // Header Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(
                                when {
                                    debug.rawSignalChannelCount > 0 -> EmeraldSignal
                                    debug.isCallbackRegistered -> CyanNeon
                                    else -> AmberWarning
                                }
                            )
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = "GnssStatus.Callback Hardware Debugger",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Text(
                            text = "Unfiltered Raw OS Callback Stream • ${gnssState.deviceModelInfo}",
                            fontSize = 10.sp,
                            fontFamily = FontFamily.Monospace,
                            color = CyanNeon
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onRefreshCallback,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("gnss_debug_reregister_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Re-register GnssStatus.Callback",
                            tint = EmeraldSignal,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(
                        onClick = onClose,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("gnss_debug_close_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close GNSS Debug Panel",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // 4-Tile Real-Time Callback Lifecycle & Signal Summary
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                DebugMetricBox(
                    title = "CALLBACK STATE",
                    primaryValue = debug.lifecycleStatus,
                    secondaryValue = "Start:${debug.onStartedCount} • Fix:${debug.onFirstFixCount} • Stop:${debug.onStoppedCount}",
                    accentColor = if (debug.isCallbackRegistered) EmeraldSignal else AmberWarning,
                    modifier = Modifier.weight(1f)
                )
                DebugMetricBox(
                    title = "CALLBACK CADENCE",
                    primaryValue = "#${debug.statusCallbackCount} (${debug.callbackIntervalDeltaMs}ms)",
                    secondaryValue = "Last: ${debug.lastCallbackTimestamp}",
                    accentColor = CyanNeon,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                DebugMetricBox(
                    title = "RAW VS FILTERED SVs",
                    primaryValue = "${debug.rawSignalChannelCount} Ch / ${debug.rawUniqueSvCount} Raw SVs",
                    secondaryValue = "Filtered: ${gnssState.satellitesInView} • Raw InFix: ${debug.rawUsedInFixChannelCount}",
                    accentColor = EmeraldSignal,
                    modifier = Modifier.weight(1f)
                )
                DebugMetricBox(
                    title = "RAW C/N0 (dB-Hz)",
                    primaryValue = String.format(
                        Locale.US,
                        "Max %.1f • Avg %.1f",
                        debug.rawMaxCn0DbHz,
                        debug.rawAvgCn0DbHz
                    ),
                    secondaryValue = String.format(
                        Locale.US,
                        "Min %.1f • Meas #%d",
                        debug.rawMinCn0DbHz,
                        debug.measurementCallbackCount
                    ),
                    accentColor = PurpleAccent,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Unfiltered Raw vs. Filtered Constellation Comparison Strip
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFF0F172A))
                    .border(1.dp, Color(0xFF1E293B), RoundedCornerShape(10.dp))
                    .padding(10.dp)
            ) {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Unfiltered Raw GnssStatus vs. Analyzer Filter",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = CyanNeon
                        )
                        Text(
                            text = "TTFF: ${gnssState.ttffMs?.let { "${it} ms" } ?: "Pending"} • LocFixes: ${debug.locationFixCount}",
                            fontSize = 9.sp,
                            fontFamily = FontFamily.Monospace,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val rawChannelCountsByConst = debug.rawStatusRows
                            .groupBy { it.constellation }
                            .mapValues { it.value.size }
                        val rawUsedByConst = debug.rawStatusRows
                            .filter { it.usedInFix }
                            .groupBy { it.constellation }
                            .mapValues { it.value.size }

                        GnssConstellation.CONFIGURABLE_CONSTELLATIONS.forEach { const ->
                            val rawCh = rawChannelCountsByConst[const] ?: 0
                            val rawSv = gnssState.rawConstellationCounts[const] ?: 0
                            val inFixCh = rawUsedByConst[const] ?: 0
                            val isEnabledInUi = const in gnssState.enabledConstellations
                            val badgeColor = Color(const.defaultColorHex)

                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(Color(0xFF090D16))
                                    .border(
                                        1.dp,
                                        if (rawCh > 0) badgeColor.copy(alpha = 0.7f) else Color(0xFF1E293B),
                                        RoundedCornerShape(6.dp)
                                    )
                                    .padding(horizontal = 7.dp, vertical = 4.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = "${const.flag} ${const.shortCode}",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (rawCh > 0) badgeColor else Color(0xFF64748B)
                                    )
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Text(
                                        text = "SV:$rawSv(Ch:$rawCh/Fix:$inFixCh)",
                                        fontSize = 9.sp,
                                        fontFamily = FontFamily.Monospace,
                                        color = Color.White
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = if (isEnabledInUi) "ON" else "FILT",
                                        fontSize = 8.sp,
                                        fontFamily = FontFamily.Monospace,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isEnabledInUi) EmeraldSignal else AmberWarning
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Sub-Tab Selector: Raw GnssStatus Table | GnssMeasurements & Clock | Callback Event Log
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FilterChip(
                    selected = selectedSubTab == 0,
                    onClick = { selectedSubTab = 0 },
                    label = {
                        Text(
                            text = "Raw GnssStatus (${debug.rawStatusRows.size})",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    },
                    modifier = Modifier.testTag("gnss_debug_tab_raw_table"),
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = CyanNeon.copy(alpha = 0.22f),
                        selectedLabelColor = CyanNeon
                    )
                )

                FilterChip(
                    selected = selectedSubTab == 1,
                    onClick = { selectedSubTab = 1 },
                    label = {
                        Text(
                            text = "Measurements (${debug.rawMeasurements.size})",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    },
                    modifier = Modifier.testTag("gnss_debug_tab_measurements"),
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = PurpleAccent.copy(alpha = 0.22f),
                        selectedLabelColor = PurpleAccent
                    )
                )

                FilterChip(
                    selected = selectedSubTab == 2,
                    onClick = { selectedSubTab = 2 },
                    label = {
                        Text(
                            text = "Tick Log (${debug.callbackLogs.size})",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    },
                    modifier = Modifier.testTag("gnss_debug_tab_event_log"),
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = EmeraldSignal.copy(alpha = 0.22f),
                        selectedLabelColor = EmeraldSignal
                    )
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            when (selectedSubTab) {
                0 -> RawGnssStatusTableSection(
                    rows = debug.rawStatusRows,
                    enabledConstellations = gnssState.enabledConstellations,
                    onColdStartReset = onColdStartReset
                )
                1 -> RawGnssMeasurementsSection(
                    clock = debug.clockState,
                    measurements = debug.rawMeasurements,
                    measurementCallbackCount = debug.measurementCallbackCount
                )
                2 -> CallbackEventLogSection(
                    logs = debug.callbackLogs,
                    isPaused = debug.isDebugLogPaused,
                    onTogglePause = { onTogglePauseLog(!debug.isDebugLogPaused) },
                    onClear = onClearLog,
                    onColdStartReset = onColdStartReset
                )
            }
        }
    }
}

@Composable
private fun DebugMetricBox(
    title: String,
    primaryValue: String,
    secondaryValue: String,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(Color(0xFF0F172A))
            .border(1.dp, accentColor.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
            .padding(10.dp)
    ) {
        Column {
            Text(
                text = title,
                fontSize = 9.sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = primaryValue,
                fontSize = 12.sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                color = accentColor
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = secondaryValue,
                fontSize = 9.sp,
                fontFamily = FontFamily.Monospace,
                color = Color.White.copy(alpha = 0.85f)
            )
        }
    }
}

@Composable
private fun RawGnssStatusTableSection(
    rows: List<RawGnssStatusRow>,
    enabledConstellations: Set<GnssConstellation>,
    onColdStartReset: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(Color(0xFF060911))
            .border(1.dp, Color(0xFF1E293B), RoundedCornerShape(10.dp))
            .padding(10.dp)
            .testTag("gnss_debug_raw_status_table")
    ) {
        // Table Column Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "#IDX  CONST/SVID   BAND/FREQ      ANT/BB C/N0    EL/AZ     FLAGS",
                fontSize = 9.sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                color = CyanNeon
            )
        }

        if (rows.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "0 raw satellite signals in last GnssStatus.Callback",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = AmberWarning
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "If outdoors with 0 raw channels: verify HyperOS 'Use precise location' is ON ('Return blank info' OFF) or run Cold Reset A-GPS below.",
                    fontSize = 10.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedButton(
                    onClick = onColdStartReset,
                    shape = RoundedCornerShape(8.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, CyanNeon.copy(alpha = 0.6f))
                ) {
                    Text(
                        text = "Cold Reset A-GPS + Inject XTRA",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = CyanNeon
                    )
                }
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                rows.take(36).forEach { row ->
                    val isFilteredOutInUi = row.constellation !in enabledConstellations && row.constellation != GnssConstellation.UNKNOWN
                    val rowColor = when {
                        row.usedInFix -> EmeraldSignal
                        row.cn0DbHz >= 30f -> CyanNeon
                        else -> AmberWarning
                    }
                    val bbStr = row.basebandCn0DbHz?.let { String.format(Locale.US, "%.1f", it) } ?: "--"
                    val freqStr = row.carrierFrequencyMhz?.let { String.format(Locale.US, "%.2f", it) } ?: "--"
                    val flags = buildString {
                        append(if (row.usedInFix) "FIX " else "--- ")
                        append(if (row.hasEphemeris) "EPH " else "--- ")
                        append(if (row.hasAlmanac) "ALM" else "---")
                        if (isFilteredOutInUi) append(" [FILT]")
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(6.dp))
                            .background(Color(0xFF0F172A))
                            .padding(horizontal = 8.dp, vertical = 5.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = String.format(
                                Locale.US,
                                "#%02d %s%-3d %-8s %7sMHz",
                                row.rawIndex,
                                row.constellation.shortCode,
                                row.svid,
                                row.bandLabel.take(8),
                                freqStr
                            ),
                            fontSize = 9.sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            modifier = Modifier.weight(1.25f)
                        )
                        Text(
                            text = String.format(
                                Locale.US,
                                "%4.1f/%4s dB  %2.0f°/%3.0f°",
                                row.cn0DbHz,
                                bbStr,
                                row.elevationDegrees,
                                row.azimuthDegrees
                            ),
                            fontSize = 9.sp,
                            fontFamily = FontFamily.Monospace,
                            color = rowColor,
                            modifier = Modifier.weight(1.05f)
                        )
                        Text(
                            text = flags,
                            fontSize = 8.sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            color = if (isFilteredOutInUi) AmberWarning else rowColor
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RawGnssMeasurementsSection(
    clock: com.example.data.model.GnssHardwareClockState,
    measurements: List<RawGnssMeasurementRow>,
    measurementCallbackCount: Int
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(Color(0xFF060911))
            .border(1.dp, Color(0xFF1E293B), RoundedCornerShape(10.dp))
            .padding(10.dp)
            .testTag("gnss_debug_measurements_section")
    ) {
        Text(
            text = "Hardware GNSS Clock (GnssClock) • Events: #$measurementCallbackCount",
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            color = PurpleAccent
        )
        Spacer(modifier = Modifier.height(6.dp))

        val biasStr = clock.fullBiasNanos?.let { "${it} ns" } ?: "N/A"
        val uncStr = clock.biasUncertaintyNanos?.let { String.format(Locale.US, "±%.2f ns", it) } ?: "N/A"
        val driftStr = clock.driftNanosPerSecond?.let { String.format(Locale.US, "%.2f ns/s", it) } ?: "N/A"

        Text(
            text = "timeNanos: ${clock.timeNanos} • fullBias: $biasStr\nbiasUnc: $uncStr • drift: $driftStr • clkDiscont: ${clock.hardwareClockDiscontinuityCount} • leapSec: ${clock.leapSecond ?: "N/A"}",
            fontSize = 9.sp,
            fontFamily = FontFamily.Monospace,
            color = Color.White.copy(alpha = 0.9f)
        )

        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "Raw Carrier Phase & Pseudorange Channels (${measurements.size})",
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            color = CyanNeon
        )
        Spacer(modifier = Modifier.height(4.dp))

        if (measurements.isEmpty()) {
            Text(
                text = "Waiting for GnssMeasurementsEvent callback (enable 'Force full GNSS measurements' in OS Developer Options for continuous raw carrier-phase telemetry).",
                fontSize = 9.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                measurements.take(20).forEach { m ->
                    val agcStr = m.agcLevelDb?.let { String.format(Locale.US, "%.1fdB", it) } ?: "N/A"
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(6.dp))
                            .background(Color(0xFF0F172A))
                            .padding(horizontal = 8.dp, vertical = 5.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${m.constellation.shortCode} SVID ${m.svid} (${m.bandLabel}) • C/N0 ${String.format(Locale.US, "%.1f", m.cn0DbHz)} dB-Hz • AGC $agcStr",
                                fontSize = 9.sp,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            Text(
                                text = "PRate: ${m.pseudorangeRateMps} m/s • ADR: ${m.accumulatedDeltaRangeMeters}m [${m.accumulatedDeltaRangeStateLabel}] • MP: ${m.multipathIndicatorLabel}",
                                fontSize = 8.sp,
                                fontFamily = FontFamily.Monospace,
                                color = CyanNeon
                            )
                            Text(
                                text = "Sync: ${m.trackingStateLabel} • rxSvTime: ${m.receivedSvTimeNanos} ns (±${m.receivedSvTimeUncertaintyNanos} ns)",
                                fontSize = 8.sp,
                                fontFamily = FontFamily.Monospace,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CallbackEventLogSection(
    logs: List<GnssCallbackLogEntry>,
    isPaused: Boolean,
    onTogglePause: () -> Unit,
    onClear: () -> Unit,
    onColdStartReset: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(Color(0xFF060911))
            .border(1.dp, Color(0xFF1E293B), RoundedCornerShape(10.dp))
            .padding(10.dp)
            .testTag("gnss_debug_event_log_section")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (isPaused) "Callback Tick Log (PAUSED)" else "Live Callback Tick Stream (Latest 60)",
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = if (isPaused) AmberWarning else EmeraldSignal
            )

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(if (isPaused) EmeraldSignal.copy(alpha = 0.2f) else AmberWarning.copy(alpha = 0.2f))
                        .clickable { onTogglePause() }
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                        .testTag("gnss_debug_pause_button")
                ) {
                    Text(
                        text = if (isPaused) "Resume" else "Pause",
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isPaused) EmeraldSignal else AmberWarning
                    )
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color(0xFF1E293B))
                        .clickable { onClear() }
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                        .testTag("gnss_debug_clear_button")
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(11.dp)
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = "Clear",
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(CyanNeon.copy(alpha = 0.18f))
                        .clickable { onColdStartReset() }
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                        .testTag("gnss_debug_cold_reset_button")
                ) {
                    Text(
                        text = "Cold Reset",
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        color = CyanNeon
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        if (logs.isEmpty()) {
            Text(
                text = "No GnssStatus.Callback events logged yet.",
                fontSize = 10.sp,
                fontFamily = FontFamily.Monospace,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                logs.take(25).forEach { entry ->
                    val badgeColor = when (entry.eventType) {
                        "ON_FIRST_FIX" -> EmeraldSignal
                        "ON_SAT_STATUS" -> CyanNeon
                        "ON_MEASUREMENT" -> PurpleAccent
                        "ON_STARTED" -> EmeraldSignal
                        "ON_STOPPED" -> AmberWarning
                        else -> Color(0xFF94A3B8)
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(5.dp))
                            .background(Color(0xFF0F172A))
                            .padding(horizontal = 7.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Text(
                            text = "[${entry.timestampFormatted}]",
                            fontSize = 8.sp,
                            fontFamily = FontFamily.Monospace,
                            color = Color(0xFF94A3B8)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = entry.eventType,
                            fontSize = 8.sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            color = badgeColor
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = entry.summary,
                            fontSize = 8.sp,
                            fontFamily = FontFamily.Monospace,
                            color = Color.White,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}
