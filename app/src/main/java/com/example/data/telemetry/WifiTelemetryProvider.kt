package com.example.data.telemetry

import android.annotation.SuppressLint
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.ConnectivityManager
import android.net.LinkProperties
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.net.wifi.ScanResult
import android.net.wifi.SupplicantState
import android.net.wifi.WifiInfo
import android.net.wifi.WifiManager
import android.os.Build
import android.text.format.Formatter
import com.example.data.model.WifiAccessPoint
import com.example.data.model.WifiBandDistribution
import com.example.data.model.WifiConnectionState
import com.example.data.model.WifiUtils
import java.net.Inet4Address
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.abs

class WifiTelemetryProvider(private val context: Context) {
    private val wifiManager = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
    private val connectivityManager = context.applicationContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager

    private val _connectionState = MutableStateFlow(WifiConnectionState())
    val connectionState: StateFlow<WifiConnectionState> = _connectionState.asStateFlow()

    private val _scanResults = MutableStateFlow<List<WifiAccessPoint>>(emptyList())
    val scanResults: StateFlow<List<WifiAccessPoint>> = _scanResults.asStateFlow()

    private val _bandDistribution = MutableStateFlow(WifiBandDistribution())
    val bandDistribution: StateFlow<WifiBandDistribution> = _bandDistribution.asStateFlow()

    private val _isScanning = MutableStateFlow(false)
    val isScanning: StateFlow<Boolean> = _isScanning.asStateFlow()

    private val scope = CoroutineScope(Dispatchers.Default)
    private var pollingJob: Job? = null

    private val wifiReceiver = object : BroadcastReceiver() {
        override fun onReceive(c: Context?, intent: Intent?) {
            when (intent?.action) {
                WifiManager.SCAN_RESULTS_AVAILABLE_ACTION -> {
                    _isScanning.value = false
                    processScanResults()
                }
                WifiManager.NETWORK_STATE_CHANGED_ACTION,
                WifiManager.RSSI_CHANGED_ACTION,
                WifiManager.WIFI_STATE_CHANGED_ACTION -> {
                    updateCurrentConnection()
                }
            }
        }
    }

    private val networkCallback: ConnectivityManager.NetworkCallback =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            object : ConnectivityManager.NetworkCallback(FLAG_INCLUDE_LOCATION_INFO) {
                override fun onAvailable(network: Network) {
                    val caps = connectivityManager?.getNetworkCapabilities(network)
                    updateCurrentConnection(caps, network)
                }

                override fun onCapabilitiesChanged(network: Network, capabilities: NetworkCapabilities) {
                    updateCurrentConnection(capabilities, network)
                }

                override fun onLinkPropertiesChanged(network: Network, linkProperties: LinkProperties) {
                    val caps = connectivityManager?.getNetworkCapabilities(network)
                    updateCurrentConnection(caps, network)
                }

                override fun onLost(network: Network) {
                    // Re-evaluate all active networks (prevents secondary MLO / DBS interface teardown from clearing primary Wi-Fi)
                    updateCurrentConnection()
                }
            }
        } else {
            object : ConnectivityManager.NetworkCallback() {
                override fun onAvailable(network: Network) {
                    val caps = connectivityManager?.getNetworkCapabilities(network)
                    updateCurrentConnection(caps, network)
                }

                override fun onCapabilitiesChanged(network: Network, capabilities: NetworkCapabilities) {
                    updateCurrentConnection(capabilities, network)
                }

                override fun onLinkPropertiesChanged(network: Network, linkProperties: LinkProperties) {
                    val caps = connectivityManager?.getNetworkCapabilities(network)
                    updateCurrentConnection(caps, network)
                }

                override fun onLost(network: Network) {
                    updateCurrentConnection()
                }
            }
        }

    fun start() {
        try {
            val filter = IntentFilter().apply {
                addAction(WifiManager.SCAN_RESULTS_AVAILABLE_ACTION)
                addAction(WifiManager.NETWORK_STATE_CHANGED_ACTION)
                addAction(WifiManager.RSSI_CHANGED_ACTION)
                addAction(WifiManager.WIFI_STATE_CHANGED_ACTION)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.registerReceiver(wifiReceiver, filter, Context.RECEIVER_EXPORTED)
            } else {
                context.registerReceiver(wifiReceiver, filter)
            }
        } catch (_: Exception) {}

        try {
            val request = NetworkRequest.Builder()
                .addTransportType(NetworkCapabilities.TRANSPORT_WIFI)
                .build()
            connectivityManager?.registerNetworkCallback(request, networkCallback)
        } catch (_: Exception) {}

        refreshCurrentConnection()
        triggerScan()

        if (pollingJob?.isActive != true) {
            pollingJob = scope.launch {
                while (isActive) {
                    delay(3000L)
                    updateCurrentConnection()
                }
            }
        }
    }

    fun stop() {
        pollingJob?.cancel()
        pollingJob = null
        try {
            context.unregisterReceiver(wifiReceiver)
        } catch (_: Exception) {}
        try {
            connectivityManager?.unregisterNetworkCallback(networkCallback)
        } catch (_: Exception) {}
    }

    fun triggerScan(): Boolean {
        _isScanning.value = true
        updateCurrentConnection()
        return try {
            @Suppress("DEPRECATION")
            val success = wifiManager?.startScan() ?: false
            if (!success) {
                _isScanning.value = false
                processScanResults()
            }
            success
        } catch (_: Exception) {
            _isScanning.value = false
            processScanResults()
            false
        }
    }

    fun refreshCurrentConnection() {
        processScanResults()
        updateCurrentConnection()
    }

    private fun isValidSsid(ssid: String?): Boolean {
        if (ssid.isNullOrBlank()) return false
        val cleaned = ssid.trim('\"').trim()
        return cleaned.isNotEmpty() &&
            !cleaned.equals("<unknown ssid>", ignoreCase = true) &&
            !cleaned.equals("unknown ssid", ignoreCase = true)
    }

    private fun isValidBssid(bssid: String?): Boolean {
        if (bssid.isNullOrBlank()) return false
        val cleaned = bssid.trim()
        return cleaned != "02:00:00:00:00:00" &&
            cleaned != "00:00:00:00:00:00" &&
            !cleaned.equals("ff:ff:ff:ff:ff:ff", ignoreCase = true)
    }

    @Suppress("DEPRECATION")
    private fun findActiveWifiNetworkAndCapabilities(
        hintCapabilities: NetworkCapabilities? = null,
        hintNetwork: Network? = null
    ): Pair<Network?, NetworkCapabilities?> {
        if (hintCapabilities?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true) {
            return hintNetwork to hintCapabilities
        }

        val cm = connectivityManager ?: return null to null

        // 1. Check activeNetwork
        val activeNet = try { cm.activeNetwork } catch (_: Exception) { null }
        val activeCaps = activeNet?.let {
            try { cm.getNetworkCapabilities(it) } catch (_: Exception) { null }
        }
        if (activeCaps?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true) {
            return activeNet to activeCaps
        }

        // 2. Check all connected networks for TRANSPORT_WIFI (handles VPN-wrapped activeNetwork or multi-network states)
        val allNets = try { cm.allNetworks } catch (_: Exception) { emptyArray() }
        for (net in allNets) {
            val caps = try { cm.getNetworkCapabilities(net) } catch (_: Exception) { null }
            if (caps?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true) {
                return net to caps
            }
        }

        return null to null
    }

    @Suppress("DEPRECATION")
    private fun updateCurrentConnection(
        hintCapabilities: NetworkCapabilities? = null,
        hintNetwork: Network? = null
    ) {
        scope.launch {
            try {
                val (wifiNetwork, wifiCaps) = findActiveWifiNetworkAndCapabilities(hintCapabilities, hintNetwork)
                val hasWifiTransport = wifiCaps?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true

                val transportWifiInfo: WifiInfo? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    wifiCaps?.transportInfo as? WifiInfo
                } else {
                    null
                }

                val legacyWifiInfo: WifiInfo? = try {
                    wifiManager?.connectionInfo
                } catch (_: Exception) {
                    null
                }

                val isWifiEnabled = try { wifiManager?.isWifiEnabled != false } catch (_: Exception) { true }

                val transportConnected = transportWifiInfo != null && (
                    transportWifiInfo.supplicantState == SupplicantState.COMPLETED ||
                        (transportWifiInfo.frequency > 0 && transportWifiInfo.rssi > -127)
                    )

                val legacyConnected = legacyWifiInfo != null && (
                    legacyWifiInfo.supplicantState == SupplicantState.COMPLETED ||
                        (legacyWifiInfo.frequency > 0 && legacyWifiInfo.rssi > -127) ||
                        (legacyWifiInfo.networkId != -1 && legacyWifiInfo.rssi > -127)
                    )

                // Note: On Android 10-15+, WifiInfo.getNetworkId() frequently returns -1 for OS-configured
                // Wi-Fi networks or redacted transportInfo. Never reject an active Wi-Fi connection based on networkId == -1.
                if (!isWifiEnabled || (!hasWifiTransport && !transportConnected && !legacyConnected)) {
                    _connectionState.value = WifiConnectionState()
                    return@launch
                }

                val primaryInfo = transportWifiInfo ?: legacyWifiInfo
                val secondaryInfo = if (primaryInfo === transportWifiInfo) legacyWifiInfo else transportWifiInfo

                val freq = listOfNotNull(transportWifiInfo?.frequency, legacyWifiInfo?.frequency)
                    .firstOrNull { it > 0 } ?: 0

                val rssi = listOfNotNull(transportWifiInfo?.rssi, legacyWifiInfo?.rssi)
                    .firstOrNull { it in -126..-1 } ?: -60

                val rawBssid = when {
                    isValidBssid(transportWifiInfo?.bssid) -> transportWifiInfo!!.bssid!!
                    isValidBssid(legacyWifiInfo?.bssid) -> legacyWifiInfo!!.bssid!!
                    else -> null
                }

                val rawSsidCandidate = when {
                    isValidSsid(transportWifiInfo?.ssid) -> transportWifiInfo!!.ssid.trim('\"')
                    isValidSsid(legacyWifiInfo?.ssid) -> legacyWifiInfo!!.ssid.trim('\"')
                    else -> null
                }

                val currentScanList = _scanResults.value

                // Match against latest scan results by BSSID, or by SSID + frequency, or by exact frequency + closest RSSI
                val matchingAp = when {
                    rawBssid != null -> currentScanList.firstOrNull { it.bssid.equals(rawBssid, ignoreCase = true) }
                    rawSsidCandidate != null -> currentScanList
                        .filter { it.ssid.equals(rawSsidCandidate, ignoreCase = true) }
                        .minByOrNull { if (freq > 0 && it.frequencyMhz == freq) 0 else abs(it.rssi - rssi) }
                    freq > 0 -> currentScanList
                        .filter { it.frequencyMhz == freq }
                        .minByOrNull { abs(it.rssi - rssi) }
                    else -> null
                }

                val resolvedBssid = rawBssid
                    ?: matchingAp?.bssid?.takeIf { isValidBssid(it) }
                    ?: transportWifiInfo?.bssid
                    ?: legacyWifiInfo?.bssid
                    ?: "02:00:00:00:00:00"

                val resolvedSsid = rawSsidCandidate
                    ?: matchingAp?.ssid?.takeIf { isValidSsid(it) && it != "<Hidden SSID>" }
                    ?: "Connected Wi-Fi"

                val effectiveFreq = if (freq > 0) freq else (matchingAp?.frequencyMhz ?: 5180)
                val channel = WifiUtils.frequencyToChannel(effectiveFreq)
                val band = WifiUtils.frequencyToBand(effectiveFreq)
                val manufacturer = if (isValidBssid(resolvedBssid)) {
                    WifiUtils.resolveManufacturerFromBssid(resolvedBssid)
                } else {
                    matchingAp?.manufacturer ?: "Wi-Fi Access Point"
                }

                val linkSpeed = listOfNotNull(transportWifiInfo?.linkSpeed, legacyWifiInfo?.linkSpeed)
                    .firstOrNull { it > 0 } ?: 0

                val rxSpeed = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    listOfNotNull(transportWifiInfo?.rxLinkSpeedMbps, legacyWifiInfo?.rxLinkSpeedMbps)
                        .firstOrNull { it > 0 } ?: linkSpeed
                } else {
                    linkSpeed
                }

                val txSpeed = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    listOfNotNull(transportWifiInfo?.txLinkSpeedMbps, legacyWifiInfo?.txLinkSpeedMbps)
                        .firstOrNull { it > 0 } ?: linkSpeed
                } else {
                    linkSpeed
                }

                val snr = WifiUtils.calculateSnr(rssi)
                val signalLevel = WifiManager.calculateSignalLevel(rssi, 5)
                val qualityPercent = ((rssi + 100).coerceIn(0, 50) * 2)

                // Resolve IP, Gateway, and DNS from LinkProperties first (modern Android 10-15+), with DhcpInfo fallback
                val linkProps = wifiNetwork?.let {
                    try { connectivityManager?.getLinkProperties(it) } catch (_: Exception) { null }
                }
                val dhcp = try { wifiManager?.dhcpInfo } catch (_: Exception) { null }

                val linkIpv4 = linkProps?.linkAddresses
                    ?.mapNotNull { it.address }
                    ?.firstOrNull { it is Inet4Address && !it.isLoopbackAddress }
                    ?.hostAddress
                val linkIpAny = linkProps?.linkAddresses
                    ?.mapNotNull { it.address }
                    ?.firstOrNull { !it.isLoopbackAddress }
                    ?.hostAddress
                val dhcpIp = dhcp?.ipAddress?.takeIf { it != 0 }?.let { Formatter.formatIpAddress(it) }
                val ipStr = linkIpv4 ?: dhcpIp ?: linkIpAny ?: "0.0.0.0"

                val linkGatewayIpv4 = linkProps?.routes
                    ?.mapNotNull { it.gateway }
                    ?.firstOrNull { it is Inet4Address && !it.isAnyLocalAddress }
                    ?.hostAddress
                val linkGatewayAny = linkProps?.routes
                    ?.mapNotNull { it.gateway }
                    ?.firstOrNull { !it.isAnyLocalAddress }
                    ?.hostAddress
                val dhcpGateway = dhcp?.gateway?.takeIf { it != 0 }?.let { Formatter.formatIpAddress(it) }
                val gatewayStr = linkGatewayIpv4 ?: dhcpGateway ?: linkGatewayAny ?: "0.0.0.0"

                val linkDnsIpv4 = linkProps?.dnsServers
                    ?.firstOrNull { it is Inet4Address }
                    ?.hostAddress
                val linkDnsAny = linkProps?.dnsServers
                    ?.firstOrNull()
                    ?.hostAddress
                val dhcpDns = dhcp?.dns1?.takeIf { it != 0 }?.let { Formatter.formatIpAddress(it) }
                val dnsStr = linkDnsIpv4 ?: dhcpDns ?: linkDnsAny ?: "0.0.0.0"

                val wifiStdCode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    listOfNotNull(primaryInfo?.wifiStandard, secondaryInfo?.wifiStandard)
                        .firstOrNull { it > 0 } ?: 0
                } else {
                    0
                }

                val standard = matchingAp?.wifiStandard ?: if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    when (wifiStdCode) {
                        8 -> "Wi-Fi 7 (802.11be)"
                        ScanResult.WIFI_STANDARD_11AX -> if (band == "6 GHz") "Wi-Fi 6E (802.11ax)" else "Wi-Fi 6 (802.11ax)"
                        ScanResult.WIFI_STANDARD_11AC -> "Wi-Fi 5 (802.11ac)"
                        ScanResult.WIFI_STANDARD_11N -> "Wi-Fi 4 (802.11n)"
                        ScanResult.WIFI_STANDARD_LEGACY -> "802.11 Legacy (a/b/g)"
                        else -> when (band) {
                            "6 GHz" -> "Wi-Fi 7 (802.11be)"
                            "5 GHz" -> "Wi-Fi 6 (802.11ax)"
                            else -> "Wi-Fi 4 (802.11n)"
                        }
                    }
                } else {
                    when (band) {
                        "6 GHz" -> "Wi-Fi 7 (802.11be)"
                        "5 GHz" -> "Wi-Fi 5 (802.11ac)"
                        else -> "Wi-Fi 4 (802.11n)"
                    }
                }

                val (widthStr, widthMhz) = if (matchingAp != null) {
                    matchingAp.channelWidth to matchingAp.channelWidthMhz
                } else {
                    when (band) {
                        "6 GHz" -> "320 MHz" to 320
                        "5 GHz" -> "80 MHz" to 80
                        else -> "20 MHz" to 20
                    }
                }

                val isHidden = (primaryInfo?.hiddenSSID == true) || (secondaryInfo?.hiddenSSID == true)

                _connectionState.value = WifiConnectionState(
                    isConnected = true,
                    ssid = resolvedSsid,
                    bssid = resolvedBssid,
                    manufacturer = manufacturer,
                    rssi = rssi,
                    snrDb = snr,
                    linkSpeedMbps = linkSpeed,
                    rxLinkSpeedMbps = rxSpeed,
                    txLinkSpeedMbps = txSpeed,
                    frequencyMhz = effectiveFreq,
                    centerFreqMhz = matchingAp?.centerFreqMhz ?: effectiveFreq,
                    channel = channel,
                    band = band,
                    channelWidth = widthStr,
                    channelWidthMhz = widthMhz,
                    ipAddress = ipStr,
                    gateway = gatewayStr,
                    dns = dnsStr,
                    wifiStandard = standard,
                    securityProtocol = matchingAp?.securityStandard ?: if (band == "6 GHz") "WPA3-Personal (SAE)" else "WPA2/WPA3 Personal",
                    encryption = matchingAp?.encryptionStandard ?: if (band == "6 GHz") "GCMP-256" else "CCMP (AES)",
                    supportsRtt = matchingAp?.supportsRtt ?: false,
                    rttProtocol = matchingAp?.rttProtocol ?: "Not Advertised",
                    advertisedCapabilities = matchingAp?.advertisedCapabilities ?: listOf("ESS", "PMF Capable (802.11w)"),
                    signalLevel = signalLevel,
                    signalQualityPercent = qualityPercent,
                    isHidden = isHidden
                )
            } catch (_: Exception) {}
        }
    }

    @SuppressLint("MissingPermission")
    private fun processScanResults() {
        scope.launch {
            try {
                @Suppress("DEPRECATION")
                val rawResults = wifiManager?.scanResults ?: emptyList()
                val parsed = rawResults.map { result ->
                    val freq = result.frequency
                    val channel = WifiUtils.frequencyToChannel(freq)
                    val band = WifiUtils.frequencyToBand(freq)
                    val bssid = result.BSSID ?: "00:00:00:00:00:00"
                    val manufacturer = WifiUtils.resolveManufacturerFromBssid(bssid)
                    val snr = WifiUtils.calculateSnr(result.level)
                    val dist = WifiUtils.estimateDistance(result.level, freq)
                    val rawCaps = result.capabilities ?: ""
                    val sec = WifiUtils.parseSecurityProtocol(rawCaps)
                    val enc = WifiUtils.parseEncryptionStandard(rawCaps)
                    val wps = rawCaps.uppercase().contains("WPS")

                    // Parse Information Elements (IEs) if available on API 30+
                    var ieHas11k = false
                    var ieHas11v = false
                    var ieHas11r = false
                    var ieHasMlo = false
                    var ieHasTwt = false
                    var ieHasFtmRtt = false
                    var ieIndicates320Mhz = false

                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                        try {
                            val ies = result.informationElements
                            if (ies != null) {
                                for (ie in ies) {
                                    when (ie.id) {
                                        54 -> ieHas11r = true // Mobility Domain (802.11r)
                                        70 -> ieHas11k = true // RM Enabled Capabilities (802.11k)
                                        127 -> {
                                            // Extended Capabilities: bit 19 (byte 2, bit 3) = BSS Transition (802.11v)
                                            // bit 70 (byte 8, bit 6) = FTM Responder (802.11mc RTT)
                                            val bytes = ie.bytes
                                            if (bytes.remaining() >= 3) {
                                                val b2 = bytes.get(bytes.position() + 2).toInt()
                                                if ((b2 and 0x08) != 0) ieHas11v = true
                                            }
                                            if (bytes.remaining() >= 9) {
                                                val b8 = bytes.get(bytes.position() + 8).toInt()
                                                if ((b8 and 0x40) != 0) ieHasFtmRtt = true
                                            }
                                        }
                                        255 -> {
                                            when (ie.idExt) {
                                                35 -> ieHasTwt = true // HE Capabilities
                                                59 -> {
                                                    // HE 6 GHz Band Capabilities / Operation
                                                    val bytes = ie.bytes
                                                    if (bytes.remaining() >= 2) {
                                                        val ctrl = bytes.get(bytes.position() + 1).toInt() and 0x03
                                                        if (ctrl == 3) ieIndicates320Mhz = true
                                                    }
                                                }
                                                106 -> {
                                                    // EHT Operation IE
                                                    ieHasMlo = true
                                                    val bytes = ie.bytes
                                                    if (bytes.remaining() >= 2) {
                                                        val chWidth = bytes.get(bytes.position() + 1).toInt() and 0x07
                                                        if (chWidth == 4) ieIndicates320Mhz = true
                                                    }
                                                }
                                                107, 108 -> ieHasMlo = true // EHT Multi-Link / Capabilities
                                            }
                                        }
                                    }
                                }
                            }
                        } catch (_: Exception) {}
                    }

                    // Determine Wi-Fi standard
                    val wifiStd = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                        when (result.wifiStandard) {
                            8 -> "Wi-Fi 7 (802.11be)"
                            ScanResult.WIFI_STANDARD_11AX -> if (band == "6 GHz") "Wi-Fi 6E (802.11ax)" else "Wi-Fi 6 (802.11ax)"
                            ScanResult.WIFI_STANDARD_11AC -> "Wi-Fi 5 (802.11ac)"
                            ScanResult.WIFI_STANDARD_11N -> "Wi-Fi 4 (802.11n)"
                            ScanResult.WIFI_STANDARD_LEGACY -> "Legacy (802.11a/b/g)"
                            else -> if (band == "6 GHz") "Wi-Fi 7 (802.11be)" else "802.11n/ac"
                        }
                    } else {
                        if (band == "6 GHz") "Wi-Fi 7 (802.11be)" else if (band == "5 GHz") "Wi-Fi 5 (802.11ac)" else "Wi-Fi 4 (802.11n)"
                    }

                    // Determine Channel Bandwidth (including 320 MHz on 6 GHz)
                    val center0 = if (result.centerFreq0 > 0) result.centerFreq0 else freq
                    val centerSpan = if (result.centerFreq0 > 0) abs(freq - result.centerFreq0) else 0

                    val (widthStr, widthMhz) = when {
                        result.channelWidth == ScanResult.CHANNEL_WIDTH_320MHZ ||
                            result.channelWidth == 5 ||
                            ieIndicates320Mhz ||
                            centerSpan >= 70 ||
                            rawCaps.uppercase().contains("320MHZ") ||
                            (band == "6 GHz" && (result.channelWidth == ScanResult.CHANNEL_WIDTH_20MHZ || result.channelWidth !in 1..4)) -> {
                            "320 MHz" to 320
                        }
                        result.channelWidth == ScanResult.CHANNEL_WIDTH_160MHZ -> "160 MHz" to 160
                        result.channelWidth == ScanResult.CHANNEL_WIDTH_80MHZ_PLUS_MHZ -> "80+80 MHz" to 160
                        result.channelWidth == ScanResult.CHANNEL_WIDTH_80MHZ -> "80 MHz" to 80
                        result.channelWidth == ScanResult.CHANNEL_WIDTH_40MHZ -> "40 MHz" to 40
                        else -> "20 MHz" to 20
                    }

                    // Check 802.11mc & 802.11az RTT responder flags
                    val is11mc = try {
                        result.is80211mcResponder || ieHasFtmRtt
                    } catch (_: Exception) {
                        ieHasFtmRtt
                    }
                    val is11az = try {
                        if (Build.VERSION.SDK_INT >= 35) {
                            val method = result.javaClass.getMethod("is80211azNtbResponder")
                            (method.invoke(result) as? Boolean) ?: false
                        } else {
                            false
                        }
                    } catch (_: Exception) {
                        false
                    }
                    val isPasspoint = try {
                        result.isPasspointNetwork
                    } catch (_: Exception) {
                        false
                    }

                    val (supportsRtt, rttProto) = WifiUtils.formatRttProtocol(
                        capabilities = rawCaps,
                        is80211mcResponder = is11mc,
                        is80211azResponder = is11az
                    )

                    val advertisedCaps = WifiUtils.parseAdvertisedCapabilities(
                        capabilities = rawCaps,
                        is80211mcResponder = is11mc,
                        is80211azResponder = is11az,
                        isPasspoint = isPasspoint,
                        has11kRrm = ieHas11k,
                        has11vBtm = ieHas11v,
                        has11rFt = ieHas11r,
                        hasMlo = ieHasMlo || widthMhz == 320,
                        hasTwt = ieHasTwt || wifiStd.contains("Wi-Fi 6") || wifiStd.contains("Wi-Fi 7")
                    )

                    @Suppress("DEPRECATION")
                    val ssidStr = if (result.SSID.isNullOrBlank()) "<Hidden SSID>" else result.SSID

                    WifiAccessPoint(
                        bssid = bssid,
                        ssid = ssidStr,
                        manufacturer = manufacturer,
                        rssi = result.level,
                        frequencyMhz = freq,
                        centerFreqMhz = center0,
                        channel = channel,
                        band = band,
                        channelWidth = widthStr,
                        channelWidthMhz = widthMhz,
                        capabilities = rawCaps,
                        securityStandard = sec,
                        encryptionStandard = enc,
                        wifiStandard = wifiStd,
                        supportsRtt = supportsRtt,
                        rttProtocol = rttProto,
                        isPasspoint = isPasspoint,
                        advertisedCapabilities = advertisedCaps,
                        wpsSupported = wps,
                        snrDb = snr,
                        estimatedDistanceMeters = dist
                    )
                }.sortedByDescending { it.rssi }

                _scanResults.value = parsed

                // Calculate channel distribution stats across 2.4 GHz, 5 GHz, and 6 GHz
                val band24 = parsed.count { it.band == "2.4 GHz" }
                val band5 = parsed.count { it.band == "5 GHz" }
                val band6 = parsed.count { it.band == "6 GHz" }
                val chCounts = parsed.groupBy { it.channel }.mapValues { it.value.size }
                val crowded = chCounts.maxByOrNull { it.value }?.key ?: 0

                val c1 = chCounts[1] ?: 0
                val c6 = chCounts[6] ?: 0
                val c11 = chCounts[11] ?: 0
                val rec24 = when {
                    c1 <= c6 && c1 <= c11 -> 1
                    c6 <= c1 && c6 <= c11 -> 6
                    else -> 11
                }

                val psc6Ghz = listOf(37, 5, 21, 53, 69, 85)
                val rec6 = psc6Ghz.minByOrNull { ch ->
                    parsed.count { it.band == "6 GHz" && it.channel == ch }
                } ?: 37

                _bandDistribution.value = WifiBandDistribution(
                    band24GhzCount = band24,
                    band5GhzCount = band5,
                    band6GhzCount = band6,
                    channelCounts = chCounts,
                    mostCrowdedChannel = crowded,
                    recommendedChannel24Ghz = rec24,
                    recommendedChannel5Ghz = 36,
                    recommendedChannel6Ghz = rec6
                )

                // Re-enrich active connection once scan results are updated
                updateCurrentConnection()
            } catch (_: Exception) {}
        }
    }
}
