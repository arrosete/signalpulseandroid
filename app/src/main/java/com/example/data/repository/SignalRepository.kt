package com.example.data.repository

import android.content.Context
import com.example.data.local.SignalLogEntity
import com.example.data.local.SignalScopeDatabase
import com.example.data.model.BluetoothState
import com.example.data.model.CellTowerData
import com.example.data.model.CellularConnectionState
import com.example.data.model.GnssConnectionState
import com.example.data.model.SignalType
import com.example.data.model.WifiAccessPoint
import com.example.data.model.WifiBandDistribution
import com.example.data.model.WifiConnectionState
import com.example.data.model.applyCarrierConfig
import com.example.data.telemetry.BluetoothTelemetryProvider
import com.example.data.telemetry.CellularTelemetryProvider
import com.example.data.telemetry.GnssTelemetryProvider
import com.example.data.telemetry.SimulationDataProvider
import com.example.data.telemetry.WifiTelemetryProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SignalRepository(private val context: Context) {
    private val database = SignalScopeDatabase.getDatabase(context)
    private val logDao = database.signalLogDao()

    val wifiProvider = WifiTelemetryProvider(context)
    val cellularProvider = CellularTelemetryProvider(context)
    val gnssProvider = GnssTelemetryProvider(context)
    val bluetoothProvider = BluetoothTelemetryProvider(context)

    private val scope = CoroutineScope(Dispatchers.Default)

    // Demo Mode: allows inspecting rich signals on emulators / virtualized test environments
    private val _isDemoMode = MutableStateFlow(false)
    val isDemoMode: StateFlow<Boolean> = _isDemoMode.asStateFlow()

    fun toggleDemoMode() {
        _isDemoMode.value = !_isDemoMode.value
    }

    fun setDemoMode(enabled: Boolean) {
        _isDemoMode.value = enabled
    }

    val wifiConnection: StateFlow<WifiConnectionState> = combine(
        wifiProvider.connectionState,
        _isDemoMode
    ) { live, demo ->
        if (demo) SimulationDataProvider.getSampleWifiConnection() else live
    }.stateIn(scope, SharingStarted.Eagerly, WifiConnectionState())

    val wifiScanResults: StateFlow<List<WifiAccessPoint>> = combine(
        wifiProvider.scanResults,
        _isDemoMode
    ) { live, demo ->
        if (demo || live.isEmpty()) {
            if (demo) SimulationDataProvider.getSampleWifiScanResults() else live
        } else {
            live
        }
    }.stateIn(scope, SharingStarted.Eagerly, emptyList())

    val wifiBandDistribution: StateFlow<WifiBandDistribution> = combine(
        wifiProvider.bandDistribution,
        wifiScanResults,
        _isDemoMode
    ) { liveDist, scanResults, demo ->
        if (demo) {
            SimulationDataProvider.getSampleBandDistribution(scanResults)
        } else if (liveDist.channelCounts.isEmpty() && scanResults.isNotEmpty()) {
            SimulationDataProvider.getSampleBandDistribution(scanResults)
        } else {
            liveDist
        }
    }.stateIn(scope, SharingStarted.Eagerly, WifiBandDistribution())

    val cellularCarrierConfig = cellularProvider.carrierConfig

    val cellularState: StateFlow<CellularConnectionState> = combine(
        cellularProvider.connectionState,
        _isDemoMode,
        cellularProvider.carrierConfig
    ) { live, demo, config ->
        val baseState = if (demo) SimulationDataProvider.getSampleCellular() else live
        baseState.applyCarrierConfig(config)
    }.stateIn(scope, SharingStarted.Eagerly, CellularConnectionState())

    val cellTowers: StateFlow<List<CellTowerData>> = combine(
        cellularProvider.cellTowers,
        _isDemoMode,
        cellularProvider.carrierConfig
    ) { live, demo, config ->
        val baseTowers = if (demo) SimulationDataProvider.getSampleCellTowers() else live
        baseTowers.applyCarrierConfig(config)
    }.stateIn(scope, SharingStarted.Eagerly, emptyList())

    val enabledGnssConstellations: StateFlow<Set<com.example.data.model.GnssConstellation>> =
        gnssProvider.enabledConstellations

    val gnssState: StateFlow<GnssConnectionState> = combine(
        gnssProvider.gnssState,
        _isDemoMode,
        gnssProvider.enabledConstellations
    ) { live, demo, enabledConsts ->
        if (demo) {
            SimulationDataProvider.getSampleGnss().applyConstellationFilter(enabledConsts)
        } else {
            live.applyConstellationFilter(enabledConsts)
        }
    }.stateIn(scope, SharingStarted.Eagerly, GnssConnectionState())

    val bluetoothState: StateFlow<BluetoothState> = combine(
        bluetoothProvider.bluetoothState,
        _isDemoMode
    ) { live, demo ->
        if (demo) SimulationDataProvider.getSampleBluetooth() else live
    }.stateIn(scope, SharingStarted.Eagerly, BluetoothState())

    val allLogs: Flow<List<SignalLogEntity>> = logDao.getAllLogs()

    fun getLogsByType(type: SignalType): Flow<List<SignalLogEntity>> =
        logDao.getLogsByType(type.name)

    fun startAllTelemetry() {
        wifiProvider.start()
        cellularProvider.start()
        gnssProvider.start()
        bluetoothProvider.start()
    }

    fun stopAllTelemetry() {
        wifiProvider.stop()
        cellularProvider.stop()
        gnssProvider.stop()
        bluetoothProvider.stop()
    }

    fun triggerWifiScan() = wifiProvider.triggerScan()
    fun triggerBluetoothScan() = bluetoothProvider.startScan()
    fun stopBluetoothScan() = bluetoothProvider.stopScan()
    fun toggleGnssConstellation(constellation: com.example.data.model.GnssConstellation) =
        gnssProvider.toggleConstellation(constellation)
    fun setGnssConstellations(constellations: Set<com.example.data.model.GnssConstellation>) =
        gnssProvider.setEnabledConstellations(constellations)
    fun refreshGnssReceiver(): Boolean = gnssProvider.refreshGnss()
    fun coldStartGnssReceiver(): Boolean = gnssProvider.coldStartAndReacquireGnss()
    fun setGnssFullTracking(enabled: Boolean) = gnssProvider.setFullTrackingEnabled(enabled)
    fun setGnssDebugLogPaused(paused: Boolean) = gnssProvider.setDebugLogPaused(paused)
    fun clearGnssDebugLog() = gnssProvider.clearDebugLog()
    fun updateCellularCarrierConfig(transform: (com.example.data.model.CellularCarrierConfig) -> com.example.data.model.CellularCarrierConfig) =
        cellularProvider.updateCarrierConfig(transform)
    fun resetCellularCarrierConfig() = cellularProvider.resetCarrierConfig()

    suspend fun recordAllCurrentSignals() {
        val currentWifi = wifiConnection.value
        val currentCell = cellularState.value
        val currentGnss = gnssState.value
        val currentBt = bluetoothState.value

        val logsToInsert = mutableListOf<SignalLogEntity>()

        // 1. Wi-Fi
        if (currentWifi.isConnected) {
            logsToInsert.add(
                SignalLogEntity(
                    signalType = SignalType.WIFI.name,
                    identifier = currentWifi.ssid,
                    secondaryId = "${currentWifi.bssid} (${currentWifi.manufacturer})",
                    signalMetric = currentWifi.rssi,
                    metricUnit = "dBm",
                    statusLabel = "Connected",
                    details = "Ch ${currentWifi.channel} (${currentWifi.frequencyMhz} MHz, ${currentWifi.band}, ${currentWifi.channelWidth}) | ${currentWifi.wifiStandard} | SNR ${currentWifi.snrDb} dB | ${currentWifi.securityProtocol} | RTT: ${currentWifi.rttProtocol} | Speed ${currentWifi.linkSpeedMbps} Mbps | IP ${currentWifi.ipAddress}"
                )
            )
        } else if (wifiScanResults.value.isNotEmpty()) {
            val topAp = wifiScanResults.value.first()
            logsToInsert.add(
                SignalLogEntity(
                    signalType = SignalType.WIFI.name,
                    identifier = topAp.ssid,
                    secondaryId = "${topAp.bssid} (${topAp.manufacturer})",
                    signalMetric = topAp.rssi,
                    metricUnit = "dBm",
                    statusLabel = "Top AP Scan",
                    details = "Ch ${topAp.channel} (${topAp.frequencyMhz} MHz, ${topAp.band}, ${topAp.channelWidth}) | ${topAp.securityStandard} | RTT: ${topAp.rttProtocol ?: "None"} | SNR ${topAp.snrDb} dB | Est. ${topAp.estimatedDistanceMeters}m"
                )
            )
        }

        // 2. Cellular
        if (currentCell.isAvailable) {
            val freqsStr = currentCell.activeFrequencies.joinToString(", ") {
                "${it.componentRole.substringBefore(" ")}:${it.bandNumber}@${it.frequencyMhz}MHz"
            }
            logsToInsert.add(
                SignalLogEntity(
                    signalType = SignalType.CELLULAR.name,
                    identifier = currentCell.carrierName,
                    secondaryId = "${currentCell.generation} ${currentCell.radioAccessTechnology} • PCI ${currentCell.pci ?: "N/A"}",
                    signalMetric = currentCell.signalDbm,
                    metricUnit = "dBm",
                    statusLabel = currentCell.networkType,
                    details = "Gen: ${currentCell.generation} | RAT: ${currentCell.radioAccessTechnology} | CA: ${currentCell.carrierAggregationSummary} | Freqs: [$freqsStr] | RSRP: ${currentCell.rsrp ?: "N/A"} dBm | RSRQ: ${currentCell.rsrq ?: "N/A"} dB | RSSNR: ${currentCell.rssnr ?: "N/A"} dB | TAC: ${currentCell.tac ?: "N/A"} | PLMN: ${currentCell.plmn ?: currentCell.simOperator}"
                )
            )
        }

        // 3. GNSS
        if (currentGnss.satellitesInView > 0 || currentGnss.hasFix) {
            val coordsStr = if (currentGnss.latitude != null && currentGnss.longitude != null) {
                String.format("%.4f, %.4f (±%.1fm)", currentGnss.latitude, currentGnss.longitude, currentGnss.accuracyMeters ?: 0f)
            } else {
                "Searching for Fix"
            }
            val bandsStr = currentGnss.bandDistributionCounts.entries.joinToString { "${it.key}:${it.value}" }
            logsToInsert.add(
                SignalLogEntity(
                    signalType = SignalType.GNSS.name,
                    identifier = "${currentGnss.satellitesUsedInFix}/${currentGnss.satellitesInView} Satellites",
                    secondaryId = coordsStr,
                    signalMetric = currentGnss.avgCn0DbHz.toInt(),
                    metricUnit = "dB-Hz",
                    statusLabel = if (currentGnss.hasFix) "3D Fix Acquired" else "Tracking",
                    details = "Constellations: ${currentGnss.constellationCounts.entries.joinToString { "${it.key.shortCode}:${it.value}" }} | Bands: [$bandsStr] | Max C/N0: ${currentGnss.maxCn0DbHz} dB-Hz | Alt: ${currentGnss.altitudeMeters?.toInt() ?: 0}m"
                )
            )
        }

        // 4. Bluetooth
        val allBt = currentBt.bondedDevices + currentBt.discoveredDevices
        if (allBt.isNotEmpty()) {
            val closest = allBt.maxByOrNull { it.rssi } ?: allBt.first()
            val battStr = closest.batteryLevel?.let { " | Batt: $it%" } ?: ""
            logsToInsert.add(
                SignalLogEntity(
                    signalType = SignalType.BLUETOOTH.name,
                    identifier = closest.name,
                    secondaryId = closest.address,
                    signalMetric = closest.rssi,
                    metricUnit = "dBm",
                    statusLabel = if (closest.isBonded) "Paired" else "Discovered",
                    details = "${closest.majorClass} | ${closest.deviceType}$battStr | Proximity: ${closest.proximityLabel} | Total active devices: ${allBt.size}"
                )
            )
        }

        if (logsToInsert.isNotEmpty()) {
            logDao.insertAll(logsToInsert)
        }
    }

    suspend fun clearAllLogs() = logDao.clearAll()
    suspend fun deleteLog(id: Long) = logDao.deleteById(id)
}
