package com.example.data.repository

import android.content.Context
import com.example.data.kernel.AiWorld
import com.example.data.kernel.Blackboard
import com.example.data.kernel.BluetoothCommand
import com.example.data.kernel.CellularCommand
import com.example.data.kernel.CopeResult
import com.example.data.kernel.GnssCommand
import com.example.data.kernel.KernelDiagnosticsSnapshot
import com.example.data.kernel.SignalBbKeys
import com.example.data.kernel.SignalRfAgentFactory
import com.example.data.kernel.WifiCommand
import com.example.data.kernel.copeCatching
import com.example.data.local.SignalLogEntity
import com.example.data.local.SignalScopeDatabase
import com.example.data.model.BluetoothState
import com.example.data.model.CellTowerData
import com.example.data.model.CellularCarrierConfig
import com.example.data.model.CellularConnectionState
import com.example.data.model.GnssConnectionState
import com.example.data.model.GnssConstellation
import com.example.data.model.SignalType
import com.example.data.model.WifiAccessPoint
import com.example.data.model.WifiBandDistribution
import com.example.data.model.WifiConnectionState
import com.example.data.telemetry.BluetoothTelemetryProvider
import com.example.data.telemetry.CellularTelemetryProvider
import com.example.data.telemetry.GnssTelemetryProvider
import com.example.data.telemetry.WifiTelemetryProvider
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * SignalRepository backed by the native Kotlin Copeland & Dominatus runtime kernel.
 *
 * All four RF hardware providers operate behind strict Copeland boundaries,
 * orchestrated by autonomous Dominatus HFSM agents writing to a single versioned Blackboard.
 */
class SignalRepository(private val context: Context) {
    private val database = SignalScopeDatabase.getDatabase(context)
    private val logDao = database.signalLogDao()

    // Underlying Android hardware boundary adapters
    val wifiProvider = WifiTelemetryProvider(context)
    val cellularProvider = CellularTelemetryProvider(context)
    val gnssProvider = GnssTelemetryProvider(context)
    val bluetoothProvider = BluetoothTelemetryProvider(context)

    // Reactive UI projections populated deterministically from the Dominatus Blackboard
    private val _isDemoMode = MutableStateFlow(false)
    val isDemoMode: StateFlow<Boolean> = _isDemoMode.asStateFlow()

    private val _wifiConnection = MutableStateFlow(WifiConnectionState())
    val wifiConnection: StateFlow<WifiConnectionState> = _wifiConnection.asStateFlow()

    private val _wifiScanResults = MutableStateFlow<List<WifiAccessPoint>>(emptyList())
    val wifiScanResults: StateFlow<List<WifiAccessPoint>> = _wifiScanResults.asStateFlow()

    private val _wifiBandDistribution = MutableStateFlow(WifiBandDistribution())
    val wifiBandDistribution: StateFlow<WifiBandDistribution> = _wifiBandDistribution.asStateFlow()

    private val _cellularCarrierConfig = MutableStateFlow(CellularCarrierConfig())
    val cellularCarrierConfig: StateFlow<CellularCarrierConfig> = _cellularCarrierConfig.asStateFlow()

    private val _cellularState = MutableStateFlow(CellularConnectionState())
    val cellularState: StateFlow<CellularConnectionState> = _cellularState.asStateFlow()

    private val _cellTowers = MutableStateFlow<List<CellTowerData>>(emptyList())
    val cellTowers: StateFlow<List<CellTowerData>> = _cellTowers.asStateFlow()

    private val _enabledGnssConstellations = MutableStateFlow(GnssConstellation.DEFAULT_ENABLED_CONSTELLATIONS)
    val enabledGnssConstellations: StateFlow<Set<GnssConstellation>> = _enabledGnssConstellations.asStateFlow()

    private val _gnssState = MutableStateFlow(GnssConnectionState())
    val gnssState: StateFlow<GnssConnectionState> = _gnssState.asStateFlow()

    private val _bluetoothState = MutableStateFlow(BluetoothState())
    val bluetoothState: StateFlow<BluetoothState> = _bluetoothState.asStateFlow()

    // Dominatus runtime kernel (AiWorld + versioned Blackboard + 4 RF HFSM agents)
    val blackboard: Blackboard = Blackboard().also { SignalBbKeys.registerAll(it) }

    val kernelWorld: AiWorld = AiWorld(
        tickIntervalMs = 250L,
        blackboard = blackboard,
        onAfterTick = ::projectBlackboardToFlows
    ).apply {
        registerAgent(SignalRfAgentFactory.createWifiAgent(context, wifiProvider))
        registerAgent(SignalRfAgentFactory.createCellularAgent(context, cellularProvider))
        registerAgent(SignalRfAgentFactory.createGnssAgent(context, gnssProvider))
        registerAgent(SignalRfAgentFactory.createBluetoothAgent(context, bluetoothProvider))
    }

    val kernelDiagnostics: StateFlow<KernelDiagnosticsSnapshot> = kernelWorld.diagnostics

    val allLogs: Flow<List<SignalLogEntity>> = logDao.getAllLogs()

    fun getLogsByType(type: SignalType): Flow<List<SignalLogEntity>> =
        logDao.getLogsByType(type.name)

    private fun projectBlackboardToFlows(world: AiWorld) {
        val bb = world.blackboard
        _isDemoMode.value = bb.getOrDefault(SignalBbKeys.DemoMode, false)
        _wifiConnection.value = bb.getOrDefault(SignalBbKeys.WifiConnection, WifiConnectionState())
        _wifiScanResults.value = bb.getOrDefault(SignalBbKeys.WifiScanResults, emptyList())
        _wifiBandDistribution.value = bb.getOrDefault(SignalBbKeys.WifiBandDist, WifiBandDistribution())
        _cellularCarrierConfig.value = bb.getOrDefault(SignalBbKeys.CellularConfig, CellularCarrierConfig())
        _cellularState.value = bb.getOrDefault(SignalBbKeys.CellularConnection, CellularConnectionState())
        _cellTowers.value = bb.getOrDefault(SignalBbKeys.CellularTowers, emptyList())
        _enabledGnssConstellations.value = bb.getOrDefault(
            SignalBbKeys.GnssEnabledConstellations,
            GnssConstellation.DEFAULT_ENABLED_CONSTELLATIONS
        )
        _gnssState.value = bb.getOrDefault(SignalBbKeys.GnssTelemetry, GnssConnectionState())
        _bluetoothState.value = bb.getOrDefault(SignalBbKeys.BluetoothTelemetry, BluetoothState())
    }

    fun startAllTelemetry() {
        kernelWorld.startLoop()
    }

    fun stopAllTelemetry() {
        kernelWorld.stopLoop()
        wifiProvider.stop()
        cellularProvider.stop()
        gnssProvider.stop()
        bluetoothProvider.stop()
    }

    fun toggleDemoMode() {
        setDemoMode(!_isDemoMode.value)
    }

    fun setDemoMode(enabled: Boolean) {
        _isDemoMode.value = enabled
        kernelWorld.setDemoModeFlag(enabled)
        blackboard.set(SignalBbKeys.DemoMode, enabled, "Kernel")
        kernelWorld.requestImmediateTick()
    }

    // Kernel Inspector interactive time & diagnostic controls
    fun toggleKernelPaused(): Boolean = kernelWorld.togglePaused()

    fun stepKernelOnce() {
        kernelWorld.stepOnce()
    }

    fun resyncAllAgents() {
        kernelWorld.enqueueCommand(SignalRfAgentFactory.WIFI_AGENT_ID, WifiCommand.ForceResync)
        kernelWorld.enqueueCommand(SignalRfAgentFactory.CELLULAR_AGENT_ID, CellularCommand.RefreshNow)
        kernelWorld.enqueueCommand(SignalRfAgentFactory.GNSS_AGENT_ID, GnssCommand.ForceResync)
        kernelWorld.enqueueCommand(SignalRfAgentFactory.BLUETOOTH_AGENT_ID, BluetoothCommand.ForceResync)
        kernelWorld.requestImmediateTick()
    }

    fun clearKernelTransitions() {
        kernelWorld.clearTransitions()
    }

    fun clearKernelFaults() {
        kernelWorld.clearFaults()
    }

    // Wi-Fi commands routed through WifiAgent HFSM
    fun refreshWifi() {
        kernelWorld.enqueueCommand(SignalRfAgentFactory.WIFI_AGENT_ID, WifiCommand.RefreshNow)
        kernelWorld.requestImmediateTick()
    }

    fun triggerWifiScan(): Boolean {
        kernelWorld.enqueueCommand(SignalRfAgentFactory.WIFI_AGENT_ID, WifiCommand.RequestScan)
        kernelWorld.requestImmediateTick()
        return true
    }

    // Cellular commands routed through CellularAgent HFSM
    fun refreshCellular() {
        kernelWorld.enqueueCommand(SignalRfAgentFactory.CELLULAR_AGENT_ID, CellularCommand.RefreshNow)
        kernelWorld.requestImmediateTick()
    }

    fun updateCellularCarrierConfig(transform: (CellularCarrierConfig) -> CellularCarrierConfig) {
        kernelWorld.enqueueCommand(
            SignalRfAgentFactory.CELLULAR_AGENT_ID,
            CellularCommand.UpdateConfig(transform)
        )
        kernelWorld.requestImmediateTick()
    }

    fun resetCellularCarrierConfig() {
        kernelWorld.enqueueCommand(SignalRfAgentFactory.CELLULAR_AGENT_ID, CellularCommand.ResetConfig)
        kernelWorld.requestImmediateTick()
    }

    // GNSS commands routed through GnssAgent HFSM
    fun startOrRefreshGnssAgent() {
        kernelWorld.enqueueCommand(SignalRfAgentFactory.GNSS_AGENT_ID, GnssCommand.ForceResync)
        kernelWorld.requestImmediateTick()
    }

    fun toggleGnssConstellation(constellation: GnssConstellation) {
        kernelWorld.enqueueCommand(
            SignalRfAgentFactory.GNSS_AGENT_ID,
            GnssCommand.ToggleConstellation(constellation)
        )
        kernelWorld.requestImmediateTick()
    }

    fun setGnssConstellations(constellations: Set<GnssConstellation>) {
        kernelWorld.enqueueCommand(
            SignalRfAgentFactory.GNSS_AGENT_ID,
            GnssCommand.SetConstellations(constellations)
        )
        kernelWorld.requestImmediateTick()
    }

    fun refreshGnssReceiver(): Boolean {
        kernelWorld.enqueueCommand(SignalRfAgentFactory.GNSS_AGENT_ID, GnssCommand.RefreshXtra)
        kernelWorld.requestImmediateTick()
        return true
    }

    fun coldStartGnssReceiver(): Boolean {
        kernelWorld.enqueueCommand(SignalRfAgentFactory.GNSS_AGENT_ID, GnssCommand.ColdStartReset)
        kernelWorld.requestImmediateTick()
        return true
    }

    fun setGnssFullTracking(enabled: Boolean) {
        kernelWorld.enqueueCommand(SignalRfAgentFactory.GNSS_AGENT_ID, GnssCommand.SetFullTracking(enabled))
        kernelWorld.requestImmediateTick()
    }

    fun setGnssDebugLogPaused(paused: Boolean) {
        kernelWorld.enqueueCommand(SignalRfAgentFactory.GNSS_AGENT_ID, GnssCommand.SetDebugLogPaused(paused))
        kernelWorld.requestImmediateTick()
    }

    fun clearGnssDebugLog() {
        kernelWorld.enqueueCommand(SignalRfAgentFactory.GNSS_AGENT_ID, GnssCommand.ClearDebugLog)
        kernelWorld.requestImmediateTick()
    }

    // Bluetooth commands routed through BluetoothAgent HFSM
    fun triggerBluetoothScan(): Boolean {
        kernelWorld.enqueueCommand(SignalRfAgentFactory.BLUETOOTH_AGENT_ID, BluetoothCommand.StartDiscovery)
        kernelWorld.requestImmediateTick()
        return true
    }

    fun stopBluetoothScan() {
        kernelWorld.enqueueCommand(SignalRfAgentFactory.BLUETOOTH_AGENT_ID, BluetoothCommand.StopDiscovery)
        kernelWorld.requestImmediateTick()
    }

    // Room snapshot persistence behind Copeland strict boundary
    suspend fun recordAllCurrentSignals() {
        val currentWifi = blackboard.getOrDefault(SignalBbKeys.WifiConnection, WifiConnectionState())
        val currentWifiAps = blackboard.getOrDefault(SignalBbKeys.WifiScanResults, emptyList())
        val currentCell = blackboard.getOrDefault(SignalBbKeys.CellularConnection, CellularConnectionState())
        val currentGnss = blackboard.getOrDefault(SignalBbKeys.GnssTelemetry, GnssConnectionState())
        val currentBt = blackboard.getOrDefault(SignalBbKeys.BluetoothTelemetry, BluetoothState())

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
        } else if (currentWifiAps.isNotEmpty()) {
            val topAp = currentWifiAps.first()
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
            val persistRes = copeCatching("History", "ROOM_INSERT") {
                logDao.insertAll(logsToInsert)
            }
            when (persistRes) {
                is CopeResult.Ok -> {
                    blackboard.set(
                        SignalBbKeys.LastSnapshotSummary,
                        "Saved ${logsToInsert.size} RF records at tick #${kernelWorld.currentTickCount()}",
                        "HistoryBoundary"
                    )
                }
                is CopeResult.Err -> kernelWorld.recordFault(persistRes.error)
            }
        }
    }

    suspend fun clearAllLogs() = logDao.clearAll()
    suspend fun deleteLog(id: Long) = logDao.deleteById(id)
}
