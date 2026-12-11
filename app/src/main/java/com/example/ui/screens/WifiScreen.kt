package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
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
import com.example.data.model.WifiAccessPoint
import com.example.data.model.WifiBandDistribution
import com.example.data.model.WifiConnectionState
import com.example.data.model.WifiLinkDiagnosticReport
import com.example.data.model.WifiUtils
import com.example.ui.components.SignalBarMeter
import com.example.ui.components.SignalQualityBadge
import com.example.ui.components.SnrMeter
import com.example.ui.components.WifiChannelSpectrumView
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CyanNeon
import com.example.ui.theme.EmeraldSignal
import com.example.ui.theme.PurpleAccent

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WifiScreen(
    connectionState: WifiConnectionState,
    accessPoints: List<WifiAccessPoint>,
    bandDistribution: WifiBandDistribution,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    bandFilter: String,
    onBandFilterChange: (String) -> Unit,
    onTriggerScan: () -> Unit,
    modifier: Modifier = Modifier
) {
    var expandAllCards by remember { mutableStateOf(false) }
    val expandedApMap = remember { mutableStateMapOf<String, Boolean>() }
    var showActiveCapGlossary by remember { mutableStateOf(false) }

    val linkDiagnostic = remember(connectionState, accessPoints, bandDistribution) {
        WifiUtils.analyzeLinkHealth(connectionState, accessPoints, bandDistribution)
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Spacer(modifier = Modifier.height(2.dp))
            // Header & Scan Trigger
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Wi-Fi Telemetry & AP Scan",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "${accessPoints.size} Access Points • OUI Vendor & RTT Parsing",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Button(
                    onClick = onTriggerScan,
                    modifier = Modifier.testTag("wifi_scan_button"),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = CyanNeon)
                ) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = "Scan",
                        tint = Color(0xFF003549),
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(text = "Scan", color = Color(0xFF003549), fontWeight = FontWeight.Bold)
                }
            }
        }

        // Active Connection Detailed Card + Plain-English Link Health & Bottleneck Banner
        item {
            Card(
                modifier = Modifier.fillMaxWidth().testTag("wifi_active_connection_card"),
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
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(CyanNeon.copy(alpha = 0.15f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Wifi,
                                    contentDescription = "Active Wi-Fi",
                                    tint = CyanNeon,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = if (connectionState.isConnected) connectionState.ssid else "No Active Connection",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    if (connectionState.isConnected) {
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(5.dp))
                                                .background(CyanNeon.copy(alpha = 0.18f))
                                                .padding(horizontal = 6.dp, vertical = 2.dp)
                                        ) {
                                            Text(
                                                text = WifiUtils.shortGenerationLabel(connectionState.wifiStandard),
                                                fontSize = 10.sp,
                                                fontFamily = FontFamily.Monospace,
                                                fontWeight = FontWeight.Bold,
                                                color = CyanNeon
                                            )
                                        }
                                    }
                                }
                                Text(
                                    text = "BSSID: ${connectionState.bssid}",
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (connectionState.isConnected) {
                                    Text(
                                        text = "OUI Vendor: ${connectionState.manufacturer}",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = CyanNeon
                                    )
                                }
                            }
                        }

                        if (connectionState.isConnected) {
                            SignalQualityBadge(dbm = connectionState.rssi)
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Plain-English Link Health & Bottleneck Diagnostic Banner (#4)
                    WifiLinkHealthBanner(report = linkDiagnostic)

                    if (connectionState.isConnected) {
                        Spacer(modifier = Modifier.height(14.dp))
                        SignalBarMeter(dbm = connectionState.rssi)
                        Spacer(modifier = Modifier.height(12.dp))

                        // SNR Meter
                        SnrMeter(snrDb = connectionState.snrDb)
                        Spacer(modifier = Modifier.height(12.dp))

                        // Detailed Specs Grid
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            WifiMetricTile(
                                label = "Channel & Bandwidth",
                                value = "Ch ${connectionState.channel} (${connectionState.band})",
                                sub = "${connectionState.channelWidth} • ${connectionState.startFreqMhz}–${connectionState.endFreqMhz} MHz",
                                modifier = Modifier.weight(1f)
                            )
                            WifiMetricTile(
                                label = "Link Speeds",
                                value = "${connectionState.linkSpeedMbps} Mbps",
                                sub = "Rx: ${connectionState.rxLinkSpeedMbps} / Tx: ${connectionState.txLinkSpeedMbps}",
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            WifiMetricTile(
                                label = "Security & Cipher",
                                value = connectionState.securityProtocol,
                                sub = "Cipher: ${connectionState.encryption}",
                                modifier = Modifier.weight(1f)
                            )
                            WifiMetricTile(
                                label = "Standard & RTT",
                                value = connectionState.wifiStandard,
                                sub = "RTT: ${connectionState.rttProtocol}",
                                modifier = Modifier.weight(1f)
                            )
                        }

                        if (connectionState.advertisedCapabilities.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Advertised AP Capabilities",
                                    fontSize = 10.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = if (showActiveCapGlossary) "Hide Plain-English Guide" else "What do these mean?",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = CyanNeon,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(4.dp))
                                        .clickable { showActiveCapGlossary = !showActiveCapGlossary }
                                        .padding(horizontal = 4.dp, vertical = 2.dp)
                                        .testTag("wifi_active_capabilities_guide_toggle")
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                connectionState.advertisedCapabilities.forEach { cap ->
                                    CapabilityTagChip(label = cap, highlight = cap.contains("RTT"))
                                }
                            }

                            AnimatedVisibility(visible = showActiveCapGlossary) {
                                Column(
                                    modifier = Modifier
                                        .padding(top = 8.dp)
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(Color(0xFF090D16))
                                        .border(1.dp, Color(0xFF1E293B), RoundedCornerShape(8.dp))
                                        .padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    connectionState.advertisedCapabilities.forEach { cap ->
                                        Text(
                                            text = "• $cap: ${WifiUtils.explainCapability(cap)}",
                                            fontSize = 10.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Channel Spectrum Chart (Supports 2.4 GHz, 5 GHz, and 6 GHz with Channel # and Vertical Center Frequency in MHz)
        item {
            WifiChannelSpectrumView(
                accessPoints = accessPoints,
                connectedBssid = connectionState.bssid
            )
        }

        // Channel Recommendation / Congestion Card across 2.4 GHz, 5 GHz, and 6 GHz
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Card(
                    modifier = Modifier.weight(1f),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text(text = "2.4 GHz Band", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            text = "Rec: Ch ${bandDistribution.recommendedChannel24Ghz}",
                            fontWeight = FontWeight.Bold,
                            color = EmeraldSignal,
                            fontSize = 13.sp
                        )
                        Text(
                            text = "${bandDistribution.band24GhzCount} APs",
                            fontSize = 10.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Card(
                    modifier = Modifier.weight(1f),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text(text = "5 GHz Band", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            text = "Rec: Ch ${bandDistribution.recommendedChannel5Ghz}",
                            fontWeight = FontWeight.Bold,
                            color = CyanNeon,
                            fontSize = 13.sp
                        )
                        Text(
                            text = "${bandDistribution.band5GhzCount} APs",
                            fontSize = 10.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Card(
                    modifier = Modifier.weight(1f),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text(text = "6 GHz (UWB)", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            text = "Rec: Ch ${bandDistribution.recommendedChannel6Ghz}",
                            fontWeight = FontWeight.Bold,
                            color = PurpleAccent,
                            fontSize = 13.sp
                        )
                        Text(
                            text = "${bandDistribution.band6GhzCount} APs",
                            fontSize = 10.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Filter, Search & Progressive Disclosure Mode Header
        item {
            Column(modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = onSearchQueryChange,
                    modifier = Modifier.fillMaxWidth().testTag("wifi_search_input"),
                    placeholder = { Text("Search SSID, BSSID, OUI vendor, or RTT...") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Search") },
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant
                    ),
                    singleLine = true
                )

                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("All", "2.4 GHz", "5 GHz", "6 GHz").forEach { band ->
                            FilterChip(
                                selected = bandFilter == band,
                                onClick = { onBandFilterChange(band) },
                                label = { Text(band, fontSize = 11.sp) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = CyanNeon.copy(alpha = 0.2f),
                                    selectedLabelColor = CyanNeon
                                )
                            )
                        }
                    }

                    FilterChip(
                        selected = expandAllCards,
                        onClick = { expandAllCards = !expandAllCards },
                        label = {
                            Text(
                                text = if (expandAllCards) "Compact Cards" else "Expand All",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        },
                        modifier = Modifier.testTag("wifi_toggle_expand_all_button"),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = EmeraldSignal.copy(alpha = 0.22f),
                            selectedLabelColor = EmeraldSignal
                        )
                    )
                }
            }
        }

        // AP Scan Items (Progressive Disclosure: Compact summary by default, tap card to expand full RF details)
        items(accessPoints, key = { it.bssid + it.frequencyMhz }) { ap ->
            val key = ap.bssid + "_" + ap.frequencyMhz
            val isConnected = ap.bssid.equals(connectionState.bssid, ignoreCase = true)
            val isExpanded = expandAllCards || (expandedApMap[key] ?: isConnected)

            WifiAccessPointCard(
                ap = ap,
                isConnected = isConnected,
                isExpanded = isExpanded,
                onToggleExpand = {
                    expandedApMap[key] = !isExpanded
                }
            )
        }

        item {
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
fun WifiLinkHealthBanner(
    report: WifiLinkDiagnosticReport,
    modifier: Modifier = Modifier
) {
    val accentColor = when (report.severity) {
        "OPTIMAL" -> EmeraldSignal
        "ADVISORY" -> CyanNeon
        else -> AmberWarning
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xFF090D16))
            .border(1.dp, accentColor.copy(alpha = 0.6f), RoundedCornerShape(12.dp))
            .padding(12.dp)
            .testTag("wifi_link_health_banner")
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
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(accentColor)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Link Health & Bottleneck Diagnosis",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(accentColor.copy(alpha = 0.18f))
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = report.overallVerdict,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = accentColor
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = report.headlineSummary,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                color = Color.White.copy(alpha = 0.92f)
            )

            if (report.diagnosticBullets.isNotEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    report.diagnosticBullets.forEach { bullet ->
                        Text(
                            text = "• $bullet",
                            fontSize = 10.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WifiAccessPointCard(
    ap: WifiAccessPoint,
    isConnected: Boolean,
    isExpanded: Boolean = true,
    onToggleExpand: () -> Unit = {}
) {
    val genShort = WifiUtils.shortGenerationLabel(ap.wifiStandard)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable { onToggleExpand() }
            .testTag("wifi_ap_${ap.bssid.replace(":", "_")}"),
        colors = CardDefaults.cardColors(
            containerColor = if (isConnected) MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.9f) else MaterialTheme.colorScheme.surfaceVariant
        ),
        shape = RoundedCornerShape(14.dp),
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            if (isConnected) EmeraldSignal.copy(alpha = 0.7f) else Color(0xFF1E293B)
        )
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            // Line 1 (Compact Header): SSID + Connected Badge + Vendor | Signal Quality + Generation Badge + Chevron
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = ap.ssid,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (isConnected) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(EmeraldSignal.copy(alpha = 0.2f))
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = "Connected",
                                    color = EmeraldSignal,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    // Resolved MAC OUI Manufacturer
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(top = 3.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Memory,
                            contentDescription = "Manufacturer",
                            tint = CyanNeon,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = ap.manufacturer,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = CyanNeon
                        )
                    }
                }

                Column(horizontalAlignment = Alignment.End) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        SignalQualityBadge(dbm = ap.rssi)
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                            imageVector = if (isExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                            contentDescription = if (isExpanded) "Collapse AP Details" else "Expand AP Details",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(5.dp))
                            .background(Color(0xFF090D16))
                            .border(1.dp, CyanNeon.copy(alpha = 0.45f), RoundedCornerShape(5.dp))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = genShort,
                            fontSize = 10.sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            color = CyanNeon
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Line 2 (Compact Summary Row): Band • Channel • Width | Security | RTT Status
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${ap.band} • Ch ${ap.channel} (${ap.channelWidth})",
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (ap.supportsRtt) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(EmeraldSignal.copy(alpha = 0.18f))
                                .padding(horizontal = 5.dp, vertical = 1.dp)
                        ) {
                            Text(
                                text = "RTT",
                                fontSize = 9.sp,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                color = EmeraldSignal
                            )
                        }
                    }
                    Text(
                        text = ap.securityStandard.substringBefore(" ("),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = PurpleAccent
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            SignalBarMeter(dbm = ap.rssi)

            if (!isExpanded) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Tap to inspect BSSID, ${ap.startFreqMhz}–${ap.endFreqMhz} MHz span, SNR & ${ap.advertisedCapabilities.size} capabilities",
                    fontSize = 10.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Progressive Disclosure: Expanded Deep RF Telemetry Section (#3)
            AnimatedVisibility(visible = isExpanded) {
                Column(modifier = Modifier.padding(top = 10.dp)) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xFF090D16))
                            .border(1.dp, Color(0xFF1E293B), RoundedCornerShape(10.dp))
                            .padding(10.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "BSSID: ${ap.bssid}",
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 11.sp,
                                    color = Color.White
                                )
                                Text(
                                    text = ap.wifiStandard,
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 10.sp,
                                    color = CyanNeon
                                )
                            }

                            // Protocol security and encryption standards
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.Security,
                                        contentDescription = "Security",
                                        tint = PurpleAccent,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = ap.securityStandard,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = PurpleAccent
                                    )
                                }

                                Text(
                                    text = "Cipher: ${ap.encryptionStandard}",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            // Channel, Center Freq, Start-Stop Span, Bandwidth, SNR, and Distance
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Span: ${ap.startFreqMhz}–${ap.endFreqMhz} MHz (Center ${ap.effectiveCenterFreqMhz} MHz)",
                                    fontSize = 10.sp,
                                    fontFamily = FontFamily.Monospace,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "SNR: ${ap.snrDb} dB • ~${ap.estimatedDistanceMeters}m",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = CyanNeon
                                )
                            }

                            // RTT Ranging Section
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Radar,
                                    contentDescription = "RTT Support",
                                    tint = if (ap.supportsRtt) EmeraldSignal else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = if (ap.supportsRtt) {
                                        "RTT Ranging: ${ap.rttProtocol ?: "802.11mc FTM Responder"}"
                                    } else {
                                        "RTT Ranging: Not Advertised"
                                    },
                                    fontSize = 11.sp,
                                    fontWeight = if (ap.supportsRtt) FontWeight.Bold else FontWeight.Normal,
                                    color = if (ap.supportsRtt) EmeraldSignal else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    if (ap.advertisedCapabilities.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "802.11 Capabilities & Plain-English Meaning",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            ap.advertisedCapabilities.forEach { cap ->
                                CapabilityTagChip(
                                    label = cap,
                                    highlight = cap.contains("RTT") || cap.contains("MLO") || cap.contains("320")
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(6.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            ap.advertisedCapabilities.forEach { cap ->
                                Text(
                                    text = "• $cap: ${WifiUtils.explainCapability(cap)}",
                                    fontSize = 9.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CapabilityTagChip(
    label: String,
    highlight: Boolean = false
) {
    val bgColor = if (highlight) AmberWarning.copy(alpha = 0.16f) else Color(0xFF090D16)
    val borderColor = if (highlight) AmberWarning.copy(alpha = 0.5f) else Color(0xFF334155)
    val textColor = if (highlight) AmberWarning else MaterialTheme.colorScheme.onSurfaceVariant

    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(bgColor)
            .border(1.dp, borderColor, RoundedCornerShape(6.dp))
            .padding(horizontal = 7.dp, vertical = 3.dp)
    ) {
        Text(
            text = label,
            fontSize = 10.sp,
            fontFamily = FontFamily.Monospace,
            fontWeight = if (highlight) FontWeight.Bold else FontWeight.Medium,
            color = textColor
        )
    }
}

@Composable
fun WifiMetricTile(
    label: String,
    value: String,
    sub: String,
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
            Text(text = sub, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
